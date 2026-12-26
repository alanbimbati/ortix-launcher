package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import org.fossify.home.helpers.WIDGET_HOST_ID
import kotlin.math.abs

class WidgetHost(context: Context) : AppWidgetHost(context.applicationContext, WIDGET_HOST_ID) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        VistaWidget(context)
}

/** Un widget che si può tenere premuto anche dove ha i suoi pulsanti. */
class VistaWidget(context: Context) : AppWidgetHostView(context) {
    var suPressione: (() -> Unit)? = null
    private var x0 = 0f
    private var y0 = 0f
    private var premuto = false
    private val scatta = Runnable {
        premuto = true
        suPressione?.invoke()
    }

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        segui(e)
        return premuto
    }

    // qui arrivano i tocchi che nessun pulsante del widget ha voluto
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) segui(e)
        return true
    }

    private fun segui(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                premuto = false
                x0 = e.x
                y0 = e.y
                postDelayed(scatta, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                val soglia = ViewConfiguration.get(context).scaledTouchSlop
                if (abs(e.x - x0) > soglia || abs(e.y - y0) > soglia) removeCallbacks(scatta)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(scatta)
        }
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(scatta)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(scatta)
    }
}
