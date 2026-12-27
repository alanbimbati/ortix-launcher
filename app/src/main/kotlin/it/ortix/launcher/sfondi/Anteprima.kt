package it.ortix.launcher.sfondi

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import it.ortix.launcher.home.Aspetto
import it.ortix.launcher.home.Tinte
import it.ortix.launcher.home.scrivi
import org.fossify.home.R
import org.fossify.home.databinding.OrtixSfondiBinding
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * La scelta dello sfondo avviene nella Home vera: l'immagine sta sotto l'orologio, i preferiti e l'alfabeto, che si può provare
 * col dito. Finché non si tocca «Usa» lo sfondo del telefono non cambia.
 */
class Anteprima(
    private val a: Activity, private val radice: FrameLayout, private val sottoElenco: View,
    private val vesti: () -> Unit, private val chiedi: (SfondoOrtix) -> Unit,
) {
    private val sfondi by lazy { Sfondi.tutti(a) }
    private val pronti = LruCache<String, Bitmap>(3)
    private val fila = Executors.newSingleThreadExecutor()
    private val filaMiniature = Executors.newSingleThreadExecutor()
    private var immagine: ImageView? = null
    private var presa: View? = null
    @Volatile private var pannello: OrtixSfondiBinding? = null
    @Volatile private var quale = -1

    val aperta get() = pannello != null
    val scelto: SfondoOrtix? get() = if (aperta) sfondi.getOrNull(quale) else null

    fun apri(aspetto: Aspetto, inizio: Int = -1) {
        if (aperta) return
        val t = Tinte.carta(a)
        val p = OrtixSfondiBinding.inflate(a.layoutInflater, radice, false)
        p.root.background = GradientDrawable().apply {
            cornerRadius = 24 * aspetto.densita
            setColor(t.sfondo)
        }
        listOf(p.sfondiNome, p.sfondiAnnulla, p.sfondiUsa).forEach { it.setTextColor(t.testo) }
        p.sfondiNome.scrivi(aspetto.carattere)
        p.sfondiUsa.setTextColor(t.accento.second)
        p.sfondiUsa.background = GradientDrawable().apply {
            cornerRadius = 24 * aspetto.densita
            setColor(t.accento.first)
        }
        p.sfondiAnnulla.setOnClickListener { chiudi() }
        p.sfondiUsa.setOnClickListener { scelto?.let(chiedi) }
        ViewCompat.setAccessibilityPaneTitle(p.root, a.getString(R.string.sfondi_ortix))
        radice.addView(presa(aspetto).also { presa = it }, radice.indexOfChild(sottoElenco), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        radice.addView(p.root)
        pannello = p // prima delle miniature: si disegnano solo a pannello aperto
        sfondi.forEachIndexed { i, s -> p.sfondiFila.addView(piccola(s, i, aspetto)) }
        val adesso = Sfondi.attuale(a)
        mostra(if (inizio >= 0) inizio else sfondi.indexOfFirst { it.id == adesso?.id }.coerceAtLeast(0))
    }

    /** Il pannello lascia libero l'alfabeto. */
    @SuppressLint("RtlHardcoded")
    fun misure(sotto: Int, fascia: Int, sinistra: Boolean, margine: Int, largo: Int) {
        pannello?.root?.updateLayoutParams<FrameLayout.LayoutParams> {
            gravity = Gravity.BOTTOM or if (sinistra) Gravity.RIGHT else Gravity.LEFT
            width = minOf(radice.width - fascia - 2 * margine, largo)
            setMargins(margine, margine, margine, sotto + margine)
        }
    }

    fun mostraPannello(si: Boolean) {
        pannello?.root?.isVisible = si
    }

    val numero get() = quale

    private fun mostra(i: Int) {
        if (i !in sfondi.indices || i == quale) return
        quale = i
        val s = sfondi[i]
        pannello?.run {
            sfondiNome.text = s.nome
            sfondiNome.contentDescription = a.getString(R.string.sfondo_n, s.nome, i + 1, sfondi.size)
            for (k in 0 until sfondiFila.childCount) sfondiFila.getChildAt(k).run {
                isSelected = k == i
                foreground = if (k == i) bordo() else null
            }
            sfondiFila.getChildAt(i)?.let { sfondiScorri.smoothScrollTo(it.left - (sfondiScorri.width - it.width) / 2, 0) }
        }
        vesti()
        radice.post { listOf(i, i + 1, i - 1).forEach(::prepara) }
    }

    private fun bordo() = GradientDrawable().apply {
        cornerRadius = 10 * a.resources.displayMetrics.density
        setStroke((3 * a.resources.displayMetrics.density).toInt(), Tinte.carta(a).accento.first)
    }

    private fun prepara(i: Int) {
        val s = sfondi.getOrNull(i) ?: return
        val w = radice.width
        val h = radice.height
        fila.execute {
            // chi scorre veloce non aspetta quelli già passati
            if (!aperta || abs(i - quale) > 1 || w == 0) return@execute
            val b = pronti[s.id] ?: Sfondi.disegna(a, s, w, h).also { pronti.put(s.id, it) }
            if (i == quale) radice.post { if (i == quale && aperta) posa(b) }
        }
    }

    private fun posa(b: Bitmap) {
        val prima = immagine
        val nuova = ImageView(a).apply {
            setImageBitmap(b)
            scaleType = ImageView.ScaleType.CENTER_CROP
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            foreground = ColorDrawable(Tinte.home(a, scelto).velo)
            // come apparirà una volta messo: né più largo né più stretto
            scaleX = Sfondi.ingrandito
            scaleY = Sfondi.ingrandito
            alpha = 0f
        }
        immagine = nuova
        radice.addView(nuova, if (prima == null) 0 else radice.indexOfChild(prima) + 1, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        nuova.animate().alpha(1f).setDuration(DURATA).withEndAction { prima?.let(radice::removeView) }.start()
    }

    private fun piccola(s: SfondoOrtix, i: Int, aspetto: Aspetto) = ImageView(a).apply {
        val w = aspetto.dp(44)
        val h = aspetto.dp(64)
        layoutParams = android.widget.LinearLayout.LayoutParams(w, h).apply { marginEnd = aspetto.dp(8) }
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, 10 * aspetto.densita)
        }
        background = ColorDrawable(ColorUtils.setAlphaComponent(s.velo, 255))
        contentDescription = s.nome
        setOnClickListener { mostra(i) }
        filaMiniature.execute {
            if (!aperta) return@execute
            val b = Sfondi.disegna(a, s, w * 3 / 2, h * 3 / 2)
            post { setImageBitmap(b) }
        }
    }

    /** Copre i preferiti: qui un tocco non apre app. Di lato si passa allo sfondo vicino, un tocco nasconde il pannello. */
    @SuppressLint("ClickableViewAccessibility") // con TalkBack si usano le miniature
    private fun presa(aspetto: Aspetto) = View(a).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        val g = GestureDetector(a, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                mostraPannello(pannello?.root?.isVisible == false)
                return true
            }

            override fun onFling(da: MotionEvent?, e: MotionEvent, vx: Float, vy: Float): Boolean {
                if (da == null || abs(e.x - da.x) < 40 * aspetto.densita || abs(vx) < abs(vy)) return false
                mostra(quale + if (vx < 0) 1 else -1)
                return true
            }
        })
        setOnTouchListener { _, e -> g.onTouchEvent(e) }
    }

    /** [dopo]: millisecondi in cui l'immagine resta mentre Android cambia lo sfondo vero. */
    fun chiudi(dopo: Long = 0) {
        val p = pannello ?: return
        pannello = null
        quale = -1
        radice.removeView(p.root)
        radice.removeView(presa)
        presa = null
        val im = immagine
        immagine = null
        im?.animate()?.setStartDelay(dopo)?.alpha(0f)?.setDuration(DURATA)?.withEndAction { radice.removeView(im) }?.start()
        pronti.evictAll()
        vesti()
    }

    private companion object {
        const val DURATA = 220L
    }
}
