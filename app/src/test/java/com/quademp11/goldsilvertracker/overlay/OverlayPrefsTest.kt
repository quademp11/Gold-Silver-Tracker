package com.quademp11.goldsilvertracker.overlay

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayPrefsTest {
    @Test
    fun `prefs round trip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        OverlayPrefs.setEnabled(context, true)
        OverlayPrefs.setMode(context, OverlayMode.EXPANDED)
        OverlayPrefs.setPosition(context, 10, 20)
        OverlayPrefs.setAlpha(context, 0.5f)
        assertTrue(OverlayPrefs.isEnabled(context))
        assertEquals(OverlayMode.EXPANDED, OverlayPrefs.mode(context))
        assertEquals(10 to 20, OverlayPrefs.position(context))
        assertEquals(0.5f, OverlayPrefs.alpha(context), 0.001f)
    }

    @Test
    fun `size presets market currency and visibility round trip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        OverlayPrefs.setSizePreset(context, OverlaySize.LARGE)
        OverlayPrefs.setDefaultExpanded(context, true)
        OverlayPrefs.setMarket(context, Market.INTERNATIONAL)
        OverlayPrefs.setDisplayCurrency(context, Currency.USD)
        OverlayPrefs.setShowGold(context, false)
        OverlayPrefs.setShowSilver(context, false)
        OverlayPrefs.setShowPortfolio(context, false)
        OverlayPrefs.setShowPl(context, false)

        assertEquals(OverlaySize.LARGE, OverlayPrefs.sizePreset(context))
        assertEquals(1.18f, OverlayPrefs.size(context), 0.001f)
        assertTrue(OverlayPrefs.defaultExpanded(context))
        assertEquals(Market.INTERNATIONAL, OverlayPrefs.market(context))
        assertEquals(Currency.USD, OverlayPrefs.displayCurrency(context))
        assertFalse(OverlayPrefs.showGold(context))
        assertFalse(OverlayPrefs.showSilver(context))
        assertFalse(OverlayPrefs.showPortfolio(context))
        assertFalse(OverlayPrefs.showPl(context))

        OverlayPrefs.setSizePreset(context, OverlaySize.SMALL)
        assertEquals(OverlaySize.SMALL, OverlayPrefs.sizePreset(context))
        assertEquals(0.86f, OverlayPrefs.size(context), 0.001f)
    }

    @Test
    fun `alpha is kept inside a readable range`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        OverlayPrefs.setAlpha(context, 0.1f)
        assertEquals(0.3f, OverlayPrefs.alpha(context), 0.001f)
        OverlayPrefs.setAlpha(context, 2.0f)
        assertEquals(1.0f, OverlayPrefs.alpha(context), 0.001f)
    }
}
