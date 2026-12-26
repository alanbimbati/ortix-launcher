package it.ortix.launcher.home

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Bundle
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import org.fossify.home.R
import kotlin.math.abs
import kotlin.math.exp

/**
 * Le lettere sul bordo. Sotto il dito si allargano e si staccano dal bordo, così non restano coperte.
 * Per TalkBack è un comando solo, che si regola come un volume.
 */
class AlfabetoView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    var lettere: List<String> = emptyList()
        set(v) {
            if (field == v) return
            field = v
            scelta = scelta.coerceAtMost(v.lastIndex)
            invalidate()
        }
    var aSinistra = false
        set(v) {
            field = v
            escludiGestoIndietro()
            invalidate()
        }
    var colore: Int
        get() = penna.color
        set(v) {
            penna.color = v
            invalidate()
        }

    /** La lettera e l'altezza del dito in questa vista. */
    var suLettera: ((String, Float) -> Unit)? = null
    var suRilascio: (() -> Unit)? = null

    private val densita = resources.displayMetrics.density
    private val fascia = resources.getDimension(R.dimen.alfabeto_fascia)
    private val penna = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private var scelta = -1
    private var ditoY = 0f
    private var forza = 0f
    private var animazione: ValueAnimator? = null

    init {
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private val passo get() = if (lettere.isEmpty()) 0f else (height - paddingTop - paddingBottom).toFloat() / lettere.size
    private fun centro(i: Int) = paddingTop + passo * (i + 0.5f)

    override fun onDraw(canvas: Canvas) {
        if (lettere.isEmpty()) return
        val base = (passo * 0.72f).coerceIn(8 * densita, 14 * densita)
        // con troppe lettere se ne scrive una ogni tanto: scorrendo si raggiungono tutte
        val ogni = if (passo >= 9 * densita) 1 else (9 * densita / passo).toInt() + 1
        val bordo = if (aSinistra) fascia / 2 else width - fascia / 2
        val verso = if (aSinistra) 1 else -1
        lettere.forEachIndexed { i, l ->
            val d = (centro(i) - ditoY) / (36 * densita)
            val onda = forza * exp(-d * d)
            if (i % ogni != 0 && onda < 0.4f) return@forEachIndexed
            penna.textSize = base * (1 + 1.1f * onda)
            penna.alpha = if (forza > 0f && i == scelta) 255 else (205 - 60 * forza).toInt()
            val y = centro(i) - (penna.ascent() + penna.descent()) / 2
            canvas.drawText(l, bordo + verso * onda * 40 * densita, y, penna)
        }
    }

    @SuppressLint("ClickableViewAccessibility") // da TalkBack si passa per performAccessibilityAction
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val margine = 12 * densita
                // sopra e sotto le lettere il bordo resta degli altri, per primo il pulsante di ricerca
                val dentro = (if (aSinistra) e.x <= fascia else e.x >= width - fascia) &&
                    e.y >= paddingTop - margine && e.y <= height - paddingBottom + margine
                if (!dentro || lettere.isEmpty()) return false
                parent.requestDisallowInterceptTouchEvent(true)
                scelta = -1
                anima(1f)
                segui(e.y)
            }
            MotionEvent.ACTION_MOVE -> segui(e.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                anima(0f)
                suRilascio?.invoke()
            }
        }
        return true
    }

    private fun segui(y: Float) {
        ditoY = y.coerceIn(paddingTop.toFloat(), (height - paddingBottom).toFloat())
        val i = ((ditoY - paddingTop) / passo).toInt().coerceIn(0, lettere.lastIndex)
        if (i != scelta) {
            scelta = i
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            suLettera?.invoke(lettere[i], ditoY)
        }
        invalidate()
    }

    private fun anima(a: Float) {
        animazione?.cancel()
        animazione = ValueAnimator.ofFloat(forza, a).apply {
            duration = if (a > 0) 120 else 220
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                forza = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        escludiGestoIndietro()
    }

    private fun escludiGestoIndietro() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q || width == 0) return
        val largo = fascia.toInt()
        systemGestureExclusionRects = listOf(if (aSinistra) Rect(0, 0, largo, height) else Rect(width - largo, 0, width, height))
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.SeekBar"
        info.contentDescription = context.getString(R.string.alfabeto)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0f, lettere.lastIndex.coerceAtLeast(0).toFloat(), scelta.coerceAtLeast(0).toFloat()
        )
        info.text = lettere.getOrNull(scelta).orEmpty()
        if (scelta < lettere.lastIndex) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (scelta > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        val i = when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> scelta + 1
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> scelta - 1
            else -> return super.performAccessibilityAction(action, arguments)
        }
        if (i !in lettere.indices) return false
        scelta = i
        suLettera?.invoke(lettere[i], centro(i))
        suRilascio?.invoke()
        @Suppress("DEPRECATION")
        announceForAccessibility(lettere[i])
        return true
    }

    /** L'elenco è stato scorso a mano: TalkBack riparte da lì. */
    fun segna(lettera: String) {
        if (abs(forza) < 0.01f) scelta = lettere.indexOf(lettera)
    }
}
