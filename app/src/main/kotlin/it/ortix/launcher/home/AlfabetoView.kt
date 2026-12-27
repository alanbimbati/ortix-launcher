package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import org.fossify.home.R
import kotlin.math.abs
import kotlin.math.exp

/**
 * L'alfabeto sul bordo. Il dito scorre, le lettere gli fanno posto con un'onda larga e quella scelta compare in un
 * cerchio accanto al pollice. L'onda insegue il dito fotogramma per fotogramma, così resta morbida anche quando
 * il tocco arriva a scatti. Per TalkBack è un comando solo, che si regola come un volume.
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
    var colore = Color.WHITE
        set(v) {
            field = v
            invalidate()
        }

    /** Il cerchio con la lettera, e la lettera dentro. */
    var accento = Color.WHITE to Color.BLACK

    /** 0 = nessuna: serve sopra uno sfondo che non si conosce. */
    var ombra = 0
        set(v) {
            field = v
            if (v == 0) penna.clearShadowLayer() else penna.setShadowLayer(3 * densita, 0f, densita, v)
            invalidate()
        }
    /** Una sfumatura dietro le lettere, dal bordo verso l'interno. 0 = nessuna. */
    var velo = 0
        set(v) {
            field = v
            invalidate()
        }
    private val macchia by lazy { sfumatura() }
    private val stesa = RectF()
    private val pennaVelo = Paint(Paint.FILTER_BITMAP_FLAG)
    var vibra = true
    var carattere: Typeface?
        get() = penna.typeface
        set(v) {
            penna.typeface = v ?: Typeface.DEFAULT
            invalidate()
        }

    var suLettera: ((String) -> Unit)? = null
    var suRilascio: (() -> Unit)? = null

    private val densita = resources.displayMetrics.density
    private val fascia = resources.getDimension(R.dimen.alfabeto_fascia)
    private val penna = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val tondo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val casetta = Path()
    private var scelta = -1

    /** Un valore che insegue il suo arrivo; [inerzia] in millisecondi. */
    private class Molle(var ora: Float, var arrivo: Float, val inerzia: Float) {
        fun avanza(ms: Float, vicino: Float): Boolean {
            ora += (arrivo - ora) * (1 - exp(-ms / inerzia))
            if (abs(arrivo - ora) < vicino) ora = arrivo
            return ora != arrivo
        }
    }

    private val forza = Molle(0f, 0f, 55f)
    private val ditoY = Molle(0f, 0f, 18f)
    private val ampiezza = Molle(0f, 0f, 45f)
    private val scarto = Molle(0f, 0f, 70f)
    private var ultimo = 0L
    private var premuto = false

    init {
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private val passo get() = if (lettere.isEmpty()) 0f else (height - paddingTop - paddingBottom).toFloat() / lettere.size
    private fun centro(i: Int) = paddingTop + passo * (i + 0.5f)

    override fun onDraw(canvas: Canvas) {
        if (lettere.isEmpty()) return
        val adesso = drawingTime
        val ms = if (ultimo == 0L) 8f else (adesso - ultimo).toFloat().coerceIn(1f, 40f)
        var ancora = forza.avanza(ms, 0.004f)
        ancora = ditoY.avanza(ms, 0.3f) or ancora
        ancora = ampiezza.avanza(ms, 0.3f) or ancora
        ancora = scarto.avanza(ms, 0.3f) or ancora
        ultimo = if (ancora) adesso else 0L

        if (velo != 0) stendiVelo(canvas)
        val base = (passo * 0.74f).coerceIn(7 * densita, 13 * densita)
        // con troppe lettere se ne scrive una ogni tanto: scorrendo si raggiungono tutte
        val ogni = if (passo >= 9 * densita) 1 else (9 * densita / passo).toInt() + 1
        val bordo = if (aSinistra) fascia / 2 else width - fascia / 2
        val verso = if (aSinistra) 1 else -1
        val largo = maxOf(68 * densita, 3.4f * passo)
        penna.textSize = base
        penna.color = colore
        penna.alpha = (if (velo != 0) 230 + 25 * forza.ora else 190 + 65 * forza.ora).toInt()
        val scende = (penna.ascent() + penna.descent()) / 2
        lettere.forEachIndexed { i, l ->
            val y = centro(i) + scarto.ora
            val d = (y - ditoY.ora) / largo
            val onda = forza.ora * exp(-d * d)
            if (i % ogni != 0 && onda < 0.4f) return@forEachIndexed
            val x = bordo + verso * onda * ampiezza.ora
            if (l == CASA) casetta(canvas, x, y, base) else canvas.drawText(l, x, y - scende, penna)
        }
        if (forza.ora > 0.02f) lettere.getOrNull(scelta)?.let { l ->
            val x = bordo + verso * forza.ora * (ampiezza.ora + 42 * densita)
            tondo.color = accento.first
            tondo.alpha = (255 * forza.ora).toInt()
            canvas.drawCircle(x, ditoY.ora, 24 * densita * forza.ora, tondo)
            penna.textSize = 24 * densita * forza.ora
            penna.color = accento.second
            if (l == CASA) casetta(canvas, x, ditoY.ora, penna.textSize)
            else canvas.drawText(l, x, ditoY.ora - (penna.ascent() + penna.descent()) / 2, penna)
        }
        if (ancora) postInvalidateOnAnimation()
    }

    private fun stendiVelo(canvas: Canvas) {
        val oltre = SFUMA * densita
        stesa.set(width - LARGO_VELO * fascia, paddingTop - oltre, width.toFloat(), height - paddingBottom + oltre)
        pennaVelo.color = velo
        if (aSinistra) canvas.scale(-1f, 1f, width / 2f, 0f)
        canvas.drawBitmap(macchia, null, stesa, pennaVelo)
        if (aSinistra) canvas.scale(-1f, 1f, width / 2f, 0f)
    }

    /** Piena dietro le lettere, poi svanisce: un disegno piccolo, allargato quando serve. */
    private fun sfumatura(): Bitmap {
        val b = Bitmap.createBitmap(32, 64, Bitmap.Config.ALPHA_8)
        val dentro = java.nio.ByteBuffer.allocate(b.rowBytes * b.height)
        fun dolce(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        for (y in 0 until b.height) for (x in 0 until b.width) {
            val lato = dolce(x / (b.width * (1 - 0.8f / LARGO_VELO)))
            val alto = dolce(minOf(y, b.height - 1 - y) / 9f)
            dentro.put(y * b.rowBytes + x, (255 * lato * alto).toInt().toByte())
        }
        b.copyPixelsFromBuffer(dentro)
        return b
    }

    /** In cima, per tornare ai preferiti. */
    private fun casetta(canvas: Canvas, x: Float, y: Float, alta: Float) {
        val m = alta * 0.42f
        casetta.rewind()
        casetta.moveTo(x - m * 1.15f, y)
        casetta.lineTo(x, y - m)
        casetta.lineTo(x + m * 1.15f, y)
        casetta.moveTo(x - m * 0.72f, y - m * 0.2f)
        casetta.lineTo(x - m * 0.72f, y + m)
        casetta.lineTo(x + m * 0.72f, y + m)
        casetta.lineTo(x + m * 0.72f, y - m * 0.2f)
        penna.style = Paint.Style.STROKE
        penna.strokeWidth = alta * 0.1f
        penna.strokeCap = Paint.Cap.ROUND
        canvas.drawPath(casetta, penna)
        penna.style = Paint.Style.FILL
    }

    @SuppressLint("ClickableViewAccessibility") // da TalkBack si passa per performAccessibilityAction
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val oltre = OLTRE * densita
                // un po' sopra e sotto va bene: è la striscia ad andare incontro al dito
                val dentro = (if (aSinistra) e.x <= fascia else e.x >= width - fascia) &&
                    e.y >= paddingTop - oltre && e.y <= height - paddingBottom + oltre
                if (!dentro || lettere.isEmpty()) return false
                parent.requestDisallowInterceptTouchEvent(true)
                scelta = -1
                premuto = true
                forza.arrivo = 1f
                ditoY.ora = e.y
                ampiezza.ora = MINIMA * densita
                segui(e)
            }
            MotionEvent.ACTION_MOVE -> segui(e)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                premuto = false
                forza.arrivo = 0f
                scarto.arrivo = 0f
                postInvalidateOnAnimation()
                suRilascio?.invoke()
            }
        }
        return true
    }

    private fun segui(e: MotionEvent) {
        val dalBordo = (if (aSinistra) e.x else width - e.x) - fascia / 2
        // la cima dell'onda sta sempre un po' oltre il pollice, che altrimenti la coprirebbe
        ampiezza.arrivo = (dalBordo + 44 * densita).coerceIn(MINIMA * densita, MASSIMA * densita)
        val alto = centro(0)
        val basso = centro(lettere.lastIndex)
        val oltre = OLTRE * densita
        val y = e.y.coerceIn(alto - oltre, basso + oltre)
        scarto.arrivo = if (y < alto) y - alto else if (y > basso) y - basso else 0f
        ditoY.arrivo = y
        val i = ((y - scarto.arrivo - paddingTop) / passo).toInt().coerceIn(0, lettere.lastIndex)
        if (i != scelta) {
            scelta = i
            if (vibra) performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                else HapticFeedbackConstants.CLOCK_TICK
            )
            suLettera?.invoke(lettere[i])
        }
        postInvalidateOnAnimation()
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        escludiGestoIndietro()
    }

    private fun escludiGestoIndietro() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || width == 0) return
        val largo = fascia.toInt()
        systemGestureExclusionRects = listOf(if (aSinistra) Rect(0, 0, largo, height) else Rect(width - largo, 0, width, height))
    }

    private fun parola(i: Int) = when (val l = lettere.getOrNull(i)) {
        null -> ""
        CASA -> context.getString(R.string.torna_ai_preferiti)
        FINE -> context.getString(R.string.app_launcher_name)
        else -> l
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.SeekBar"
        info.contentDescription = context.getString(R.string.alfabeto)
        @Suppress("DEPRECATION")
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0f, lettere.lastIndex.coerceAtLeast(0).toFloat(), scelta.coerceAtLeast(0).toFloat()
        )
        info.text = parola(scelta)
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
        suLettera?.invoke(lettere[i])
        suRilascio?.invoke()
        @Suppress("DEPRECATION")
        announceForAccessibility(parola(i))
        return true
    }

    /** L'elenco è stato scorso a mano: TalkBack riparte da lì. */
    fun segna(lettera: String) {
        if (!premuto) scelta = lettere.indexOf(lettera)
    }

    companion object {
        const val CASA = "casa"
        const val FINE = "•"

        /** In dp: quanto si scosta l'onda, e quanto sopra e sotto le lettere si può toccare. */
        private const val MINIMA = 60
        private const val MASSIMA = 112
        private const val OLTRE = 72

        /** Il velo: quante volte la fascia, e in dp quanto sfuma sopra e sotto. */
        private const val LARGO_VELO = 2.2f
        private const val SFUMA = 56
    }
}
