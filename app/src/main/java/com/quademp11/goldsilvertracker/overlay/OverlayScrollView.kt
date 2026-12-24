package com.quademp11.goldsilvertracker.overlay

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView
import com.quademp11.goldsilvertracker.R

/**
 * ScrollView that never steals drags which start on the overlay header, so the
 * floating card can still be moved when its content needs scrolling.
 */
class OverlayScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ScrollView(context, attrs) {

    private var startedInHeader = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val header = findViewById<View>(R.id.overlay_header)
                startedInHeader = header != null &&
                    ev.y <= header.bottom + paddingTop + 2f
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasHeader = startedInHeader
                startedInHeader = false
                if (wasHeader) return false
            }
        }
        if (startedInHeader) return false
        return super.onInterceptTouchEvent(ev)
    }
}
