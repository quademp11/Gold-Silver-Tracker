package com.quademp11.goldsilvertracker.overlay

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import androidx.core.widget.TextViewCompat
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Market
import kotlin.math.roundToInt

/** User display choices needed while binding the overlay views. */
data class OverlayViewPrefs(
    val showGold: Boolean,
    val showSilver: Boolean,
    val showPortfolio: Boolean,
    val showPl: Boolean,
    val scale: Float,
    val isRefreshing: Boolean
)

/** Binds computed overlay state to the compact bubble and dashboard card. */
object OverlayBinder {

    fun bindBubble(root: View, state: OverlayUiState, prefs: OverlayViewPrefs) {
        val ctx = root.context
        val density = ctx.resources.displayMetrics.density
        val s = prefs.scale
        fun dp(value: Float) = (value * s * density).roundToInt()

        val icon = root.findViewById<ImageView>(R.id.bubble_icon)
        icon.updateLayoutParams {
            width = dp(58f)
            height = dp(58f)
        }
        val iconPad = dp(12f)
        icon.setPadding(iconPad, iconPad, iconPad, iconPad)

        val dot = root.findViewById<View>(R.id.bubble_status_dot)
        dot.updateLayoutParams {
            width = dp(10f)
            height = dp(10f)
        }
        val dotColor = when (state.status) {
            OverlayRateStatus.LIVE -> ContextCompat.getColor(ctx, R.color.brand_profit)
            OverlayRateStatus.CACHED -> ContextCompat.getColor(ctx, R.color.brand_light_gold)
            OverlayRateStatus.OFFLINE -> ContextCompat.getColor(ctx, R.color.brand_loss)
            OverlayRateStatus.UNAVAILABLE -> ContextCompat.getColor(ctx, R.color.brand_silver)
        }
        dot.backgroundTintList = ColorStateList.valueOf(dotColor)

        val indicator = root.findViewById<TextView>(R.id.bubble_pl)
        indicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f * s)
        val padH = dp(7f)
        val padV = dp(1.5f)
        indicator.setPadding(padH, padV, padH, padV)

        if (!prefs.showPortfolio || !prefs.showPl) {
            indicator.visibility = View.GONE
        } else {
            indicator.visibility = View.VISIBLE
            val pct = state.portfolio.profitLossPercent
            val pl = state.portfolio.profitLoss
            indicator.text = OverlayFormat.percent(pct)
            indicator.setTextColor(
                when {
                    pct == null || pl == null -> ContextCompat.getColor(ctx, R.color.brand_silver)
                    pl > 0.0 -> ContextCompat.getColor(ctx, R.color.brand_profit)
                    pl < 0.0 -> ContextCompat.getColor(ctx, R.color.brand_loss)
                    else -> ContextCompat.getColor(ctx, R.color.brand_ivory)
                }
            )
        }
    }

    fun bindExpanded(root: View, state: OverlayUiState, prefs: OverlayViewPrefs) {
        val ctx = root.context
        val density = ctx.resources.displayMetrics.density
        val s = prefs.scale
        fun dp(value: Float) = (value * s * density).roundToInt()

        val ivory = ContextCompat.getColor(ctx, R.color.brand_ivory)
        val silver = ContextCompat.getColor(ctx, R.color.brand_silver)
        val silverMuted = ContextCompat.getColor(ctx, R.color.brand_silver_muted)
        val lightGold = ContextCompat.getColor(ctx, R.color.brand_light_gold)
        val profit = ContextCompat.getColor(ctx, R.color.brand_profit)
        val loss = ContextCompat.getColor(ctx, R.color.brand_loss)
        val emerald = ContextCompat.getColor(ctx, R.color.brand_emerald)

        // Sizes
        root.findViewById<View>(R.id.overlay_brand_icon).apply {
            updateLayoutParams {
                width = dp(30f)
                height = dp(30f)
            }
            setPadding(dp(5f), dp(5f), dp(5f), dp(5f))
        }
        listOf(R.id.btn_minimize, R.id.btn_close).forEach { id ->
            root.findViewById<View>(id).apply {
                updateLayoutParams {
                    width = dp(28f)
                    height = dp(28f)
                }
                setPadding(dp(7f), dp(7f), dp(7f), dp(7f))
            }
        }
        root.findViewById<TextView>(R.id.overlay_title).setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * s)
        root.findViewById<TextView>(R.id.overlay_updated).setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f * s)

        // Header status and last updated
        val statusView = root.findViewById<TextView>(R.id.overlay_status)
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f * s)
        statusView.setPadding(dp(6f), dp(1.5f), dp(6f), dp(1.5f))
        val statusText: String
        val statusBg: Int
        val statusColor: Int
        when (state.status) {
            OverlayRateStatus.LIVE -> {
                statusText = ctx.getString(R.string.overlay_status_live)
                statusBg = R.drawable.bg_status_live
                statusColor = profit
            }
            OverlayRateStatus.CACHED -> {
                statusText = ctx.getString(R.string.overlay_status_cached)
                statusBg = R.drawable.bg_status_cached
                statusColor = lightGold
            }
            OverlayRateStatus.OFFLINE -> {
                statusText = ctx.getString(R.string.overlay_status_offline)
                statusBg = R.drawable.bg_status_offline
                statusColor = loss
            }
            OverlayRateStatus.UNAVAILABLE -> {
                statusText = ctx.getString(R.string.overlay_status_unavailable)
                statusBg = R.drawable.bg_status_unavailable
                statusColor = silver
            }
        }
        statusView.text = statusText
        statusView.setBackgroundResource(statusBg)
        statusView.setTextColor(statusColor)

        val updatedView = root.findViewById<TextView>(R.id.overlay_updated)
        val time = OverlayFormat.updatedTime(state.lastUpdatedMillis)
        updatedView.text = when (state.status) {
            OverlayRateStatus.LIVE ->
                if (time != null) "Updated $time" else ctx.getString(R.string.overlay_status_live)
            OverlayRateStatus.CACHED ->
                if (time != null) "Cached \u00b7 $time" else ctx.getString(R.string.overlay_status_cached)
            OverlayRateStatus.OFFLINE ->
                if (state.hasStaleRates && time != null) "Offline \u00b7 cached $time"
                else ctx.getString(R.string.overlay_status_offline)
            OverlayRateStatus.UNAVAILABLE -> ctx.getString(R.string.overlay_no_saved_rates)
        }
        updatedView.setTextColor(
            when (state.status) {
                OverlayRateStatus.LIVE -> silverMuted
                OverlayRateStatus.OFFLINE -> loss
                else -> lightGold
            }
        )

        // Portfolio
        root.findViewById<View>(R.id.portfolio_block).visibility =
            if (prefs.showPortfolio) View.VISIBLE else View.GONE

        root.findViewById<TextView>(R.id.currency_chip).apply {
            text = state.portfolio.currencyCode
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f * s)
            setPadding(dp(7f), dp(2f), dp(7f), dp(2f))
        }
        root.findViewById<TextView>(R.id.portfolio_value).apply {
            text = OverlayFormat.money(state.portfolio.totalValue, state.portfolio.currencyCode)
            setTextColor(if (state.portfolio.totalValue == null) silver else ivory)
            autoSize(12f * s, 22f * s)
        }
        root.findViewById<TextView>(R.id.investment_value).apply {
            text = OverlayFormat.money(state.portfolio.totalInvestment, state.portfolio.currencyCode)
            setTextColor(ivory)
            autoSize(8f * s, 12f * s)
        }

        val plColor = when {
            state.portfolio.profitLoss == null -> silver
            state.portfolio.profitLoss > 0.0 -> profit
            state.portfolio.profitLoss < 0.0 -> loss
            else -> ivory
        }
        root.findViewById<TextView>(R.id.pl_amount).apply {
            text = OverlayFormat.signedMoney(state.portfolio.profitLoss, state.portfolio.currencyCode)
            setTextColor(plColor)
            autoSize(8f * s, 12f * s)
        }
        root.findViewById<TextView>(R.id.pl_percent).apply {
            text = OverlayFormat.percent(state.portfolio.profitLossPercent)
            setTextColor(if (state.portfolio.profitLossPercent == null) silver else plColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f * s)
        }
        root.findViewById<View>(R.id.pl_column).visibility =
            if (prefs.showPortfolio && prefs.showPl) View.VISIBLE else View.GONE

        val note = root.findViewById<TextView>(R.id.portfolio_note)
        note.visibility = if (state.portfolio.mixedCurrenciesUnavailable) View.VISIBLE else View.GONE
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f * s)

        // Metals
        bindMetal(
            root = root,
            sectionId = R.id.gold_section,
            qtyId = R.id.gold_qty,
            rateId = R.id.gold_rate,
            valueId = R.id.gold_value,
            plId = R.id.gold_pl,
            plColumnId = R.id.gold_pl_column,
            metalUi = state.gold,
            visible = prefs.showGold,
            showPl = prefs.showPl,
            state = state,
            prefs = prefs,
            ivory = ivory,
            silver = silver,
            profit = profit,
            loss = loss
        )
        bindMetal(
            root = root,
            sectionId = R.id.silver_section,
            qtyId = R.id.silver_qty,
            rateId = R.id.silver_rate,
            valueId = R.id.silver_value,
            plId = R.id.silver_pl,
            plColumnId = R.id.silver_pl_column,
            metalUi = state.silver,
            visible = prefs.showSilver,
            showPl = prefs.showPl,
            state = state,
            prefs = prefs,
            ivory = ivory,
            silver = silver,
            profit = profit,
            loss = loss
        )

        root.findViewById<View>(R.id.divider_portfolio).visibility =
            if (prefs.showPortfolio) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.divider_metals).visibility =
            if (prefs.showGold || prefs.showSilver) View.VISIBLE else View.GONE

        // Market selector
        val local = root.findViewById<TextView>(R.id.market_local)
        val intl = root.findViewById<TextView>(R.id.market_intl)
        val isLocal = state.market == Market.PAKISTAN_LOCAL
        listOf(local to isLocal, intl to !isLocal).forEach { (view, selected) ->
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f * s)
            view.setPadding(0, dp(6f), 0, dp(6f))
            view.setTypeface(Typeface.DEFAULT, if (selected) Typeface.BOLD else Typeface.NORMAL)
            if (selected) {
                view.setBackgroundResource(R.drawable.bg_segment_selected)
                view.setTextColor(emerald)
            } else {
                view.background = null
                view.setTextColor(silver)
            }
        }

        root.findViewById<TextView>(R.id.market_gold_rate).apply {
            text = if (state.goldRatePerTola != null) {
                OverlayFormat.money(state.goldRatePerTola, state.marketCurrencyCode)
            } else {
                ctx.getString(R.string.overlay_rate_unavailable)
            }
            setTextColor(if (state.goldRatePerTola == null) silver else ivory)
            autoSize(7f * s, 10f * s)
        }
        root.findViewById<TextView>(R.id.market_silver_rate).apply {
            text = if (state.silverRatePerTola != null) {
                OverlayFormat.money(state.silverRatePerTola, state.marketCurrencyCode)
            } else {
                ctx.getString(R.string.overlay_rate_unavailable)
            }
            setTextColor(if (state.silverRatePerTola == null) silver else ivory)
            autoSize(7f * s, 10f * s)
        }

        // Actions
        root.findViewById<TextView>(R.id.btn_refresh).apply {
            text = ctx.getString(
                if (prefs.isRefreshing) R.string.overlay_refreshing else R.string.overlay_refresh
            )
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * s)
            setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
            isEnabled = !prefs.isRefreshing
            alpha = if (prefs.isRefreshing) 0.6f else 1f
        }
        root.findViewById<TextView>(R.id.btn_open_app).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * s)
            setPadding(dp(14f), dp(7f), dp(14f), dp(7f))
        }
    }

    private fun bindMetal(
        root: View,
        sectionId: Int,
        qtyId: Int,
        rateId: Int,
        valueId: Int,
        plId: Int,
        plColumnId: Int,
        metalUi: OverlayMetalUi,
        visible: Boolean,
        showPl: Boolean,
        state: OverlayUiState,
        prefs: OverlayViewPrefs,
        ivory: Int,
        silver: Int,
        profit: Int,
        loss: Int
    ) {
        val ctx = root.context
        val s = prefs.scale
        root.findViewById<View>(sectionId).visibility = if (visible) View.VISIBLE else View.GONE

        root.findViewById<TextView>(qtyId).apply {
            text = "${OverlayFormat.grams(metalUi.heldGrams)} \u00b7 ${OverlayFormat.tola(metalUi.heldGrams)}"
            setTextColor(silver)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f * s)
        }

        val rateCode = metalUi.rateCurrencyCode ?: state.marketCurrencyCode
        root.findViewById<TextView>(rateId).apply {
            text = if (metalUi.ratePerTola != null) {
                OverlayFormat.money(metalUi.ratePerTola, rateCode)
            } else {
                ctx.getString(R.string.overlay_rate_unavailable)
            }
            setTextColor(if (metalUi.ratePerTola == null) silver else ivory)
            autoSize(7f * s, 10.5f * s)
        }
        root.findViewById<TextView>(valueId).apply {
            text = OverlayFormat.money(metalUi.marketValue, state.portfolio.currencyCode)
            setTextColor(if (metalUi.marketValue == null) silver else ivory)
            autoSize(7f * s, 10.5f * s)
        }
        val plColor = when {
            metalUi.profitLoss == null -> silver
            metalUi.profitLoss > 0.0 -> profit
            metalUi.profitLoss < 0.0 -> loss
            else -> ivory
        }
        root.findViewById<TextView>(plId).apply {
            text = OverlayFormat.signedMoney(metalUi.profitLoss, state.portfolio.currencyCode)
            setTextColor(plColor)
            autoSize(7f * s, 10.5f * s)
        }
        root.findViewById<View>(plColumnId).visibility = if (showPl) View.VISIBLE else View.GONE
    }

    private fun TextView.autoSize(minSp: Float, maxSp: Float) {
        val min = minSp.roundToInt().coerceAtLeast(6)
        val max = maxSp.roundToInt().coerceAtLeast(min + 1)
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            this,
            min,
            max,
            1,
            TypedValue.COMPLEX_UNIT_SP
        )
        setTextSize(TypedValue.COMPLEX_UNIT_SP, maxSp)
    }
}
