package com.quademp11.goldsilvertracker.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.GoldSilverApplication
import com.quademp11.goldsilvertracker.MainActivity
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.remote.NetworkConnectivity
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single floating dashboard service. It owns one overlay window (bubble or
 * expanded card), reads saved holdings from Room and prices from the existing
 * market repository, and runs as a foreground service so it stays above other
 * apps.
 */
class OverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private val container: AppContainer by lazy {
        (applicationContext as GoldSilverApplication).container
    }

    private var rootView: View? = null
    private var rootParams: WindowManager.LayoutParams? = null
    private var currentMode: OverlayMode = OverlayMode.OFF

    private lateinit var selectedMarket: MutableStateFlow<Market>
    private val purchases = MutableStateFlow<List<Purchase>>(emptyList())
    private val sales = MutableStateFlow<List<Sale>>(emptyList())
    private val prices = MutableStateFlow<List<MetalPrice>>(emptyList())
    private val exchangeRate = MutableStateFlow<ExchangeRateSnapshot?>(null)
    private val status = MutableStateFlow(OverlayRateStatus.UNAVAILABLE)
    private val isRefreshing = MutableStateFlow(false)

    private var collectorsStarted = false
    private var refreshJob: Job? = null
    private var priceFlowJob: Job? = null
    private var tickerJob: Job? = null
    private var lastRefreshAt = 0L
    private var prefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var suppressPrefsEvents = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        selectedMarket = MutableStateFlow(OverlayPrefs.market(this))
        createNotificationChannel()
        startForegroundCompat(buildNotification())
        registerPrefsListener()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            hideOverlay(showToast = false)
            return START_NOT_STICKY
        }
        if (!OverlayPrefs.isEnabled(this) || !OverlayController.hasPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        selectedMarket.value = OverlayPrefs.market(this)
        showOrUpdateOverlay()
        startObserving()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        rootView?.post {
            val view = rootView ?: return@post
            val params = rootParams ?: return@post
            if (currentMode == OverlayMode.EXPANDED) {
                val bounds = screenBounds()
                val insets = overlayInsets(view)
                val availableHeight = (bounds.height() - insets.top - insets.bottom).coerceAtLeast(1)
                params.height = if (view.height > availableHeight) {
                    availableHeight
                } else {
                    WindowManager.LayoutParams.WRAP_CONTENT
                }
            }
            clampParams(view, params, persist = false)
            updateLayoutSafely(view, params)
            recomputeAndBind()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        unregisterPrefsListener()
        scope.cancel()
        removeRootView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---- Notification ----

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.overlay_notif_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.overlay_notif_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        } ?: Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hideIntent = Intent(this, OverlayService::class.java).setAction(ACTION_HIDE)
        val hidePending = PendingIntent.getService(
            this,
            2,
            hideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.overlay_notif_hide), hidePending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    // ---- Overlay window ----

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun showOrUpdateOverlay() {
        if (!OverlayPrefs.isEnabled(this)) {
            stopSelf()
            return
        }
        if (!OverlayController.hasPermission(this)) {
            stopSelf()
            return
        }
        val prefMode = OverlayPrefs.mode(this)
        val targetMode = if (prefMode == OverlayMode.OFF) {
            val fallback = if (OverlayPrefs.defaultExpanded(this)) {
                OverlayMode.EXPANDED
            } else {
                OverlayMode.BUBBLE
            }
            setModeInternal(fallback)
            fallback
        } else {
            prefMode
        }

        if (rootView != null && currentMode == targetMode) {
            applyWindowAlpha()
            applyWindowSize()
            recomputeAndBind()
            return
        }

        removeRootView()
        val scale = OverlayPrefs.size(this)
        val (savedX, savedY) = OverlayPrefs.position(this)
        val width = if (targetMode == OverlayMode.EXPANDED) {
            windowWidthPx(scale)
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
            alpha = OverlayPrefs.alpha(this@OverlayService)
            title = if (targetMode == OverlayMode.BUBBLE) {
                "GoldSilverOverlayBubble"
            } else {
                "GoldSilverOverlayDashboard"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }

        val layoutId = if (targetMode == OverlayMode.BUBBLE) {
            R.layout.overlay_bubble
        } else {
            R.layout.overlay_expanded
        }
        val view = LayoutInflater.from(this).inflate(layoutId, null)
        currentMode = targetMode
        rootView = view
        rootParams = params
        if (targetMode == OverlayMode.BUBBLE) {
            setupBubble(view)
        } else {
            setupExpanded(view)
        }

        val added = try {
            windowManager.addView(view, params)
            true
        } catch (e: Exception) {
            false
        }
        if (!added) {
            rootView = null
            rootParams = null
            currentMode = OverlayMode.OFF
            stopSelf()
            return
        }

        view.post {
            if (rootView !== view) return@post
            if (currentMode == OverlayMode.EXPANDED) {
                val bounds = screenBounds()
                val insets = overlayInsets(view)
                val availableHeight = (bounds.height() - insets.top - insets.bottom).coerceAtLeast(1)
                if (view.height > availableHeight) {
                    params.height = availableHeight
                    updateLayoutSafely(view, params)
                }
            }
            clampParams(view, params, persist = false)
            updateLayoutSafely(view, params)
            recomputeAndBind()
            if (currentMode == OverlayMode.EXPANDED &&
                System.currentTimeMillis() - lastRefreshAt > EXPAND_REFRESH_MS
            ) {
                startRefresh(showCacheFirst = false)
            }
        }
    }

    private fun setupBubble(view: View) {
        view.isClickable = true
        view.setOnClickListener { expandOverlay() }
        view.setOnTouchListener(
            DragTouchListener(
                onTap = { view.performClick() },
                onLongPress = { hideOverlay(showToast = true) }
            )
        )
    }

    private fun setupExpanded(view: View) {
        view.findViewById<View>(R.id.btn_minimize).setOnClickListener { collapseToBubble() }
        view.findViewById<View>(R.id.btn_close).setOnClickListener { hideOverlay(showToast = true) }
        view.findViewById<View>(R.id.btn_refresh).setOnClickListener {
            startRefresh(showCacheFirst = false)
        }
        view.findViewById<View>(R.id.btn_open_app).setOnClickListener {
            OverlayController.openApp(this)
        }
        view.findViewById<View>(R.id.market_local).setOnClickListener {
            selectMarket(Market.PAKISTAN_LOCAL)
        }
        view.findViewById<View>(R.id.market_intl).setOnClickListener {
            selectMarket(Market.INTERNATIONAL)
        }
        val handle = view.findViewById<View>(R.id.overlay_drag_handle)
        handle.setOnClickListener { OverlayController.openApp(this) }
        handle.setOnTouchListener(
            DragTouchListener(onTap = { handle.performClick() })
        )
    }

    private fun expandOverlay() {
        if (!OverlayPrefs.isEnabled(this)) return
        setModeInternal(OverlayMode.EXPANDED)
        showOrUpdateOverlay()
    }

    private fun collapseToBubble() {
        if (!OverlayPrefs.isEnabled(this)) return
        setModeInternal(OverlayMode.BUBBLE)
        showOrUpdateOverlay()
    }

    private fun hideOverlay(showToast: Boolean) {
        suppressPrefsEvents = true
        OverlayPrefs.setEnabled(this, false)
        OverlayPrefs.setMode(this, OverlayMode.OFF)
        suppressPrefsEvents = false
        removeRootView()
        if (showToast) {
            Toast.makeText(applicationContext, R.string.overlay_hidden_hint, Toast.LENGTH_SHORT)
                .show()
        }
        stopSelf()
    }

    private fun setModeInternal(mode: OverlayMode) {
        suppressPrefsEvents = true
        OverlayPrefs.setMode(this, mode)
        suppressPrefsEvents = false
    }

    private fun removeRootView() {
        val view = rootView
        rootView = null
        rootParams = null
        currentMode = OverlayMode.OFF
        if (view != null) {
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                // The view may already be detached.
            }
        }
    }

    private fun applyWindowAlpha() {
        val view = rootView ?: return
        val params = rootParams ?: return
        val alpha = OverlayPrefs.alpha(this)
        if (params.alpha != alpha) {
            params.alpha = alpha
            updateLayoutSafely(view, params)
        }
    }

    private fun applyWindowSize() {
        if (currentMode != OverlayMode.EXPANDED) return
        val view = rootView ?: return
        val params = rootParams ?: return
        val width = windowWidthPx(OverlayPrefs.size(this))
        if (params.width != width) {
            params.width = width
            updateLayoutSafely(view, params)
            view.post {
                if (rootView === view) {
                    clampParams(view, params, persist = false)
                    updateLayoutSafely(view, params)
                }
            }
        }
    }

    private fun windowWidthPx(scale: Float): Int {
        val density = resources.displayMetrics.density
        return ((BASE_CARD_WIDTH_DP * scale) * density + SHADOW_PADDING_DP * 2f * density).roundToInt()
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).roundToInt()

    // ---- Drag, tap, long press, clamping ----

    private inner class DragTouchListener(
        private val onTap: (() -> Unit)? = null,
        private val onLongPress: (() -> Unit)? = null
    ) : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var downRawX = 0f
        private var downRawY = 0f
        private var dragging = false
        private var longPressFired = false
        private val touchSlop = ViewConfiguration.get(this@OverlayService).scaledTouchSlop

        private val longPressRunnable = Runnable {
            if (!dragging && !longPressFired) {
                longPressFired = true
                onLongPress?.invoke()
            }
        }

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val params = rootParams ?: return false
            val root = rootView
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    longPressFired = false
                    if (onLongPress != null) {
                        mainHandler.postDelayed(longPressRunnable, LONG_PRESS_MS)
                    }
                    v.isPressed = true
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        v.isPressed = false
                    }
                    if (dragging && !longPressFired && root != null) {
                        params.x = (startX + dx).roundToInt()
                        params.y = (startY + dy).roundToInt()
                        clampParams(root, params, persist = false)
                        updateLayoutSafely(root, params)
                    }
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    v.isPressed = false
                    if (dragging && root != null && !longPressFired) {
                        clampParams(root, params, persist = true)
                        updateLayoutSafely(root, params)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP && !longPressFired) {
                        onTap?.invoke()
                    }
                    dragging = false
                    return true
                }
            }
            return false
        }
    }

    private data class EdgeInsets(val left: Int, val top: Int, val right: Int, val bottom: Int)

    private fun screenBounds(): Rect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return windowManager.currentWindowMetrics.bounds
        }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
    }

    private fun overlayInsets(view: View): EdgeInsets {
        val rootInsets = view.rootWindowInsets
        if (rootInsets != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val insets = rootInsets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                return EdgeInsets(insets.left, insets.top, insets.right, insets.bottom)
            } else {
                @Suppress("DEPRECATION")
                return EdgeInsets(
                    rootInsets.systemWindowInsetLeft,
                    rootInsets.systemWindowInsetTop,
                    rootInsets.systemWindowInsetRight,
                    rootInsets.systemWindowInsetBottom
                )
            }
        }
        val res = resources
        val topId = res.getIdentifier("status_bar_height", "dimen", "android")
        val top = if (topId > 0) res.getDimensionPixelSize(topId) else dp(24f)
        val bottomId = res.getIdentifier("navigation_bar_height", "dimen", "android")
        val bottom = if (bottomId > 0) res.getDimensionPixelSize(bottomId) else 0
        return EdgeInsets(0, top, 0, bottom)
    }

    private fun clampParams(
        view: View,
        params: WindowManager.LayoutParams,
        persist: Boolean
    ) {
        val bounds = screenBounds()
        val insets = overlayInsets(view)
        val width = if (view.width > 0) view.width else params.width.coerceAtLeast(0)
        val height = if (view.height > 0) view.height else params.height.coerceAtLeast(0)
        val minX = insets.left
        val minY = insets.top
        val maxX = (bounds.width() - width - insets.right).coerceAtLeast(minX)
        val maxY = (bounds.height() - height - insets.bottom).coerceAtLeast(minY)
        params.x = params.x.coerceIn(minX, maxX)
        params.y = params.y.coerceIn(minY, maxY)
        if (persist) {
            OverlayPrefs.setPosition(this, params.x, params.y)
        }
    }

    private fun updateLayoutSafely(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            // The window may have been removed during a configuration change.
        }
    }

    // ---- Data observation and refresh ----

    private fun startObserving() {
        if (collectorsStarted) return
        collectorsStarted = true

        scope.launch {
            container.purchaseRepository.observePurchases()
                .catch { }
                .collect { list ->
                    purchases.value = list
                    recomputeAndBind()
                }
        }
        scope.launch {
            container.saleRepository.observeSales()
                .catch { }
                .collect { list ->
                    sales.value = list
                    recomputeAndBind()
                }
        }

        observeMarketPrices()
        startRefresh(showCacheFirst = true)

        tickerJob = scope.launch {
            while (isActive) {
                delay(REFRESH_INTERVAL_MS)
                if (OverlayPrefs.isEnabled(this@OverlayService)) {
                    startRefresh(showCacheFirst = false)
                }
            }
        }
    }

    private fun observeMarketPrices() {
        priceFlowJob?.cancel()
        val market = selectedMarket.value
        priceFlowJob = scope.launch {
            container.marketPriceRepository.observeCachedPrices(market)
                .catch { }
                .collect { list ->
                    if (selectedMarket.value != market) return@collect
                    if (list.isNotEmpty()) {
                        prices.value = list.distinctBy { it.metal }
                        recomputeAndBind()
                    }
                }
        }
    }

    private fun startRefresh(showCacheFirst: Boolean) {
        val market = selectedMarket.value
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val online = NetworkConnectivity.isOnline(this@OverlayService)

            if (showCacheFirst) {
                val cached = runCatching {
                    container.marketPriceRepository.getCachedPrices(market)
                }.getOrDefault(emptyList())
                if (selectedMarket.value != market) return@launch
                if (cached.isNotEmpty()) {
                    prices.value = cached.map { it.copy(isStale = true) }
                }
                status.value = when {
                    !online -> OverlayRateStatus.OFFLINE
                    cached.isNotEmpty() -> OverlayRateStatus.CACHED
                    else -> OverlayRateStatus.UNAVAILABLE
                }
                recomputeAndBind()
            }

            isRefreshing.value = true
            recomputeAndBind()

            if (!online) {
                val cached = runCatching {
                    container.marketPriceRepository.getCachedPrices(market)
                }.getOrDefault(emptyList())
                if (selectedMarket.value != market) return@launch
                if (cached.isNotEmpty()) {
                    prices.value = cached.map { it.copy(isStale = true) }
                }
                status.value = OverlayRateStatus.OFFLINE
                lastRefreshAt = System.currentTimeMillis()
                isRefreshing.value = false
                recomputeAndBind()
                return@launch
            }

            val report = runCatching {
                container.marketPriceRepository.refreshMarket(market)
            }.getOrNull()
            if (selectedMarket.value != market) return@launch

            if (report != null) {
                prices.value = report.prices
                report.exchangeRate?.let { exchangeRate.value = it }
                status.value = when {
                    report.isOffline -> OverlayRateStatus.OFFLINE
                    report.prices.isEmpty() -> OverlayRateStatus.UNAVAILABLE
                    report.prices.none { it.hasRate } -> OverlayRateStatus.UNAVAILABLE
                    report.prices.any { it.isStale } -> OverlayRateStatus.CACHED
                    else -> OverlayRateStatus.LIVE
                }
            } else {
                val cached = runCatching {
                    container.marketPriceRepository.getCachedPrices(market)
                }.getOrDefault(emptyList())
                if (cached.isNotEmpty()) {
                    prices.value = cached.map { it.copy(isStale = true) }
                    status.value = OverlayRateStatus.CACHED
                } else {
                    status.value = OverlayRateStatus.UNAVAILABLE
                }
            }

            if (exchangeRate.value == null) {
                exchangeRate.value = runCatching {
                    container.exchangeRateRepository.getLatest()
                }.getOrNull()
            }

            lastRefreshAt = System.currentTimeMillis()
            isRefreshing.value = false
            recomputeAndBind()
        }
    }

    private fun applyMarketChange(market: Market) {
        selectedMarket.value = market
        prices.value = emptyList()
        status.value = OverlayRateStatus.UNAVAILABLE
        observeMarketPrices()
        recomputeAndBind()
        startRefresh(showCacheFirst = true)
    }

    private fun selectMarket(market: Market) {
        if (OverlayPrefs.market(this) == market && selectedMarket.value == market) return
        suppressPrefsEvents = true
        OverlayPrefs.setMarket(this, market)
        suppressPrefsEvents = false
        applyMarketChange(market)
    }

    private fun recomputeAndBind() {
        val view = rootView ?: return
        if (currentMode == OverlayMode.OFF) return
        val state = OverlayDataBuilder.build(
            purchases = purchases.value,
            sales = sales.value,
            prices = prices.value,
            market = selectedMarket.value,
            displayCurrency = OverlayPrefs.displayCurrency(this),
            exchangeRate = exchangeRate.value,
            status = status.value,
            isOffline = status.value == OverlayRateStatus.OFFLINE
        )
        val prefs = OverlayViewPrefs(
            showGold = OverlayPrefs.showGold(this),
            showSilver = OverlayPrefs.showSilver(this),
            showPortfolio = OverlayPrefs.showPortfolio(this),
            showPl = OverlayPrefs.showPl(this),
            scale = OverlayPrefs.size(this),
            isRefreshing = isRefreshing.value
        )
        if (currentMode == OverlayMode.BUBBLE) {
            OverlayBinder.bindBubble(view, state, prefs)
        } else {
            OverlayBinder.bindExpanded(view, state, prefs)
        }
    }

    // ---- Preferences ----

    private fun registerPrefsListener() {
        val prefs = getSharedPreferences(OverlayPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null ||
                key == OverlayPrefs.KEY_X ||
                key == OverlayPrefs.KEY_Y ||
                suppressPrefsEvents
            ) {
                return@OnSharedPreferenceChangeListener
            }
            mainHandler.post {
                if (!suppressPrefsEvents) handlePrefChange(key)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        prefsListener = listener
    }

    private fun unregisterPrefsListener() {
        prefsListener?.let { listener ->
            getSharedPreferences(OverlayPrefs.PREFS_NAME, Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(listener)
        }
        prefsListener = null
    }

    private fun handlePrefChange(key: String) {
        if (!OverlayPrefs.isEnabled(this)) {
            stopSelf()
            return
        }
        when (key) {
            OverlayPrefs.KEY_ENABLED -> {
                if (currentMode == OverlayMode.OFF) showOrUpdateOverlay() else recomputeAndBind()
            }
            OverlayPrefs.KEY_MODE -> {
                val mode = OverlayPrefs.mode(this)
                if (mode == OverlayMode.OFF) {
                    stopSelf()
                    return
                }
                if (mode != currentMode) showOrUpdateOverlay() else recomputeAndBind()
            }
            OverlayPrefs.KEY_ALPHA -> applyWindowAlpha()
            OverlayPrefs.KEY_SIZE -> {
                applyWindowSize()
                recomputeAndBind()
            }
            OverlayPrefs.KEY_MARKET -> {
                val market = OverlayPrefs.market(this)
                if (market != selectedMarket.value) applyMarketChange(market)
            }
            else -> recomputeAndBind()
        }
    }

    companion object {
        const val NOTIF_ID = 42
        const val CHANNEL_ID = "floating_overlay"
        const val ACTION_HIDE = "com.quademp11.goldsilvertracker.overlay.ACTION_HIDE"

        private const val BASE_CARD_WIDTH_DP = 304f
        private const val SHADOW_PADDING_DP = 4f
        private const val LONG_PRESS_MS = 550L
        private const val REFRESH_INTERVAL_MS = 5 * 60_000L
        private const val EXPAND_REFRESH_MS = 2 * 60_000L
    }
}
