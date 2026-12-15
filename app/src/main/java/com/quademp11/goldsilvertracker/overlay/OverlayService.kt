package com.quademp11.goldsilvertracker.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var expandedView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var expandedParams: WindowManager.LayoutParams? = null
    private var isObserving = false

    private val container: AppContainer by lazy {
        (applicationContext as com.quademp11.goldsilvertracker.GoldSilverApplication).container
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showOverlay()
        if (!isObserving) {
            isObserving = true
            observeData()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        removeViews()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val channelId = "overlay_service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Overlay", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Market overlay running")
            .setContentText("Tap to open app")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }

    private fun showOverlay() {
        val wm = windowManager ?: return
        removeViews()
        val mode = OverlayPrefs.mode(this)
        val (x, y) = OverlayPrefs.position(this)
        val alpha = OverlayPrefs.alpha(this)
        val scale = OverlayPrefs.size(this)

        if (mode == OverlayMode.BUBBLE || mode == OverlayMode.OFF) {
            if (mode == OverlayMode.OFF) return
            val view = LayoutInflater.from(this).inflate(R.layout.overlay_bubble, null)
            bubbleView = view
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.TOP or Gravity.START
            params.x = x
            params.y = y
            params.alpha = alpha
            bubbleParams = params
            setupBubbleDrag(view, params)
            view.setOnClickListener { switchToExpanded() }
            wm.addView(view, params)
        }

        if (mode == OverlayMode.EXPANDED) {
            val view = LayoutInflater.from(this).inflate(R.layout.overlay_expanded, null)
            expandedView = view
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.TOP or Gravity.START
            params.x = x
            params.y = y
            params.alpha = alpha
            expandedParams = params
            view.findViewById<View>(R.id.collapse_btn).setOnClickListener { switchToBubble() }
            view.findViewById<View>(R.id.close_btn).setOnClickListener { stopSelf() }
            wm.addView(view, params)
        }
    }

    private fun setupBubbleDrag(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    windowManager?.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    OverlayPrefs.setPosition(this, params.x, params.y)
                    true
                }
                else -> false
            }
        }
    }

    private fun switchToExpanded() {
        OverlayPrefs.setMode(this, OverlayMode.EXPANDED)
        showOverlay()
    }

    private fun switchToBubble() {
        OverlayPrefs.setMode(this, OverlayMode.BUBBLE)
        showOverlay()
    }

    private fun removeViews() {
        val wm = windowManager ?: return
        bubbleView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        expandedView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        bubbleView = null
        expandedView = null
    }

    private fun observeData() {
        scope.launch {
            container.marketPriceRepository.getCachedPrices(Market.PAKISTAN_LOCAL).let { updateViews(it, null) }
        }
        scope.launch {
            container.portfolioRepository.observeSummary().collectLatest { summary ->
                // update portfolio text if expanded view present
                expandedView?.let { v ->
                    val pt = v.findViewById<android.widget.TextView>(R.id.portfolio_text)
                    pt.text = "Investment: ${summary?.costByCurrency ?: emptyMap()}"
                }
            }
        }
        scope.launch {
            container.portfolioRepository.observeFinancialSummary().collectLatest { fs ->
                expandedView?.let { v ->
                    val pl = v.findViewById<android.widget.TextView>(R.id.pl_text)
                    pl.text = "P/L: ${fs?.combinedRealizedProfitLoss ?: "—"}"
                }
            }
        }
        // update rates periodically from cached
        scope.launch {
            while (true) {
                refreshRateTexts()
                kotlinx.coroutines.delay(30_000)
            }
        }
    }

    private suspend fun refreshRateTexts() {
        val pakistan = container.marketPriceRepository.getCachedPrices(Market.PAKISTAN_LOCAL)
        val intl = container.marketPriceRepository.getCachedPrices(Market.INTERNATIONAL)
        expandedView?.let { v ->
            val gold = v.findViewById<android.widget.TextView>(R.id.gold_text)
            val silver = v.findViewById<android.widget.TextView>(R.id.silver_text)
            val updated = v.findViewById<android.widget.TextView>(R.id.updated_text)
            val stale = v.findViewById<android.widget.TextView>(R.id.stale_text)
            val g = pakistan.firstOrNull { it.metal == MetalType.GOLD } ?: intl.firstOrNull { it.metal == MetalType.GOLD }
            val s = pakistan.firstOrNull { it.metal == MetalType.SILVER } ?: intl.firstOrNull { it.metal == MetalType.SILVER }
            gold.text = "Gold: ${g?.pricePerGram ?: "—"} ${g?.currencyCode ?: ""} ${if (g?.isStale == true) "(stale)" else ""}"
            silver.text = "Silver: ${s?.pricePerGram ?: "—"} ${s?.currencyCode ?: ""} ${if (s?.isStale == true) "(stale)" else ""}"
            updated.text = "Updated: ${g?.lastUpdatedEpochMillis ?: "—"}"
            stale.text = if (g?.isStale == true || s?.isStale == true) "Stale/offline" else ""
        }
        bubbleView?.let { v ->
            val bt = v.findViewById<android.widget.TextView>(R.id.bubble_text)
            val g = pakistan.firstOrNull { it.metal == MetalType.GOLD }
            bt.text = "Au ${g?.pricePerGram?.let { "%.0f".format(it) } ?: "—"}"
        }
    }

    private fun updateViews(pakistan: List<com.quademp11.goldsilvertracker.data.model.MetalPrice>, intl: List<com.quademp11.goldsilvertracker.data.model.MetalPrice>?) {
        // no-op placeholder
    }

    companion object {
        const val NOTIF_ID = 42
    }
}