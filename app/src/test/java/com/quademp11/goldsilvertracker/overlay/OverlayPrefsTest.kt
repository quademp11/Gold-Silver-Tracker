package com.quademp11.goldsilvertracker.overlay

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
}