package it.ortix.launcher.feeder

import android.animation.ValueAnimator
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import it.ortix.launcher.app.CatalogoOrtix
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.home.Tinte
import it.ortix.launcher.impostazioni
import org.fossify.home.R

/**
 * Il foglio che entra da destra sotto il dito e porta nel Feeder di Ortix Libreria. Con la
 * Libreria è solo il passaggio: arrivato in fondo la apre e sparisce. Senza, resta aperto con la
 * scheda che spiega che cosa manca.
 *
 * [casa] è la Home, che si sposta appena mentre il foglio entra; [annulla] toglie il tocco a chi
 * sta sotto quando il trascinamento comincia; [chiuso] rimette le barre di sistema della Home.
 */
class Foglio(
    private val a: AppCompatActivity,
    private val casa: View,
    private val annulla: (MotionEvent) -> Unit,
    private val chiuso: () -> Unit
) {
    private val libreria = Libreria(a.applicationContext)
    private val vista = FrameLayout(a).apply {
        isVisible = false
        isClickable = true // i tocchi non passano alla Home
        elevation = 24 * a.resources.displayMetrics.density
    }
    private val gioco = ViewConfiguration.get(a).scaledTouchSlop.toFloat()
    private val scatto = 600 * a.resources.displayMetrics.density

    private var giuX = 0f
    private var giuY = 0f
    private var puo = false
    private var trascina = false
    private var velocita: VelocityTracker? = null
    private var corsa: ValueAnimator? = null
    private var vai: Intent? = null
    private var chiaro = false

    /** Da che lato entra: -1 da sinistra (il dito va a destra), 1 da destra. Si decide a ogni apertura. */
    private var lato = 1

    /** Vero dal primo movimento del foglio finché non è tornato fuori. */
    val visibile get() = vista.isVisible

    /** Fermo e tutto dentro, con la scheda: si chiude con Indietro. */
    var aperto = false
        private set

    init {
        a.addContentView(vista, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    /**
     * Da chiamare per ogni tocco della Home, prima di darlo alle viste. [libero] dice se da quel
     * punto il gesto può partire, e da che lato entra il foglio: -1 da sinistra, 1 da destra, null
     * se non può. Vero se il tocco è del foglio e nessun altro deve vederlo.
     */
    fun tocco(e: MotionEvent, libero: () -> Int?): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                giuX = e.rawX
                giuY = e.rawY
                trascina = false
                puo = corsa == null && when {
                    aperto -> true
                    visibile -> false
                    else -> libero()?.also { lato = it } != null
                }
                velocita?.recycle()
                velocita = VelocityTracker.obtain()
            }
            MotionEvent.ACTION_POINTER_DOWN -> if (!trascina) puo = false
        }
        // rawX: la Home si sposta sotto il dito e le coordinate locali la seguirebbero
        // tutto è scritto per il foglio che entra da destra: per l'altro si guarda allo specchio
        val dx = (e.rawX - giuX) * lato
        val dy = e.rawY - giuY
        MotionEvent.obtain(e).also {
            it.setLocation(e.rawX, e.rawY)
            velocita?.addMovement(it)
            it.recycle()
        }
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (!trascina && puo && Pannello.parte(dx, dy, gioco, apre = !aperto)) {
                    trascina = true
                    if (!aperto) prepara()
                    annulla(e)
                }
                if (trascina) sposta(if (aperto) dx else largo + dx)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (trascina) {
                trascina = false
                val vx = (velocita?.run { computeCurrentVelocity(1000); xVelocity } ?: 0f) * lato
                val apre = e.actionMasked == MotionEvent.ACTION_UP && Pannello.siApre(1 - fuoriDi / largo, vx, scatto)
                corri(apre)
                return true
            }
        }
        return trascina
    }

    /** Senza dito: da un altro gesto, o da chi non può trascinare. [daLato] come in [tocco]. */
    fun apri(daLato: Int) {
        if (visibile) return
        lato = daLato
        prepara()
        corri(true)
    }

    fun chiudi(subito: Boolean = false) {
        if (!visibile) return
        if (subito) {
            corsa?.cancel()
            fuori()
        } else corri(false)
    }

    private val largo get() = casa.width.coerceAtLeast(1).toFloat()

    /** Quanto del foglio è ancora fuori dallo schermo: da [largo] (tutto fuori) a 0 (tutto dentro). */
    private var fuoriDi = 0f

    private fun sposta(x: Float) {
        fuoriDi = x.coerceIn(0f, largo)
        vista.translationX = fuoriDi * lato
        casa.translationX = -(largo - fuoriDi) * 0.25f * lato
    }

    private fun corri(apre: Boolean) {
        corsa?.cancel()
        val fine = if (apre) 0f else largo
        val resta = kotlin.math.abs(fuoriDi - fine) / largo
        corsa = ValueAnimator.ofFloat(fuoriDi, fine).apply {
            duration = (60 + 190 * resta).toLong()
            interpolator = DecelerateInterpolator()
            addUpdateListener { sposta(it.animatedValue as Float) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                private var annullata = false
                override fun onAnimationCancel(animation: android.animation.Animator) { annullata = true }
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    corsa = null
                    if (annullata) return
                    if (apre) arrivato() else fuori()
                }
            })
            start()
        }
    }

    private fun arrivato() {
        val intent = vai
        if (intent == null) {
            aperto = true
            WindowCompat.getInsetsController(a.window, vista).run {
                isAppearanceLightStatusBars = chiaro
                isAppearanceLightNavigationBars = chiaro
            }
            vista.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
            return
        }
        try {
            // il foglio è già dentro: la Libreria gli compare sopra, senza un secondo scorrimento
            a.startActivity(intent, ActivityOptions.makeCustomAnimation(a, android.R.anim.fade_in, 0).toBundle())
            // di norma lo toglie onStop; se la Libreria non è arrivata, non si resta sul foglio
            vista.postDelayed({ if (visibile && !aperto && corsa == null) chiudi() }, 4000)
        } catch (_: Exception) {
            fuori()
        }
    }

    private fun fuori() {
        val era = aperto
        aperto = false
        vista.isVisible = false
        vista.removeAllViews()
        vista.translationX = 0f
        casa.translationX = 0f
        if (era) chiuso()
    }

    private fun dp(n: Int) = (n * a.resources.displayMetrics.density).toInt()

    private fun testo(cosa: CharSequence, grande: Float, colore: Int, grassetto: Boolean = false) = TextView(a).apply {
        text = cosa
        textSize = grande
        setTextColor(colore)
        if (grassetto) typeface = Typeface.DEFAULT_BOLD
    }

    private fun tasto(cosa: CharSequence, sfondo: Int, colore: Int, su: () -> Unit) = testo(cosa, 17f, colore, true).apply {
        gravity = Gravity.CENTER
        minHeight = dp(52)
        setPadding(dp(20), dp(12), dp(20), dp(12))
        val forma = GradientDrawable().apply { setColor(sfondo); cornerRadius = dp(26).toFloat() }
        background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(colore, 60)), forma, forma)
        isFocusable = true
        setOnClickListener { su() }
    }

    /** Si ridisegna a ogni apertura: la Libreria può essere arrivata o sparita nel frattempo. */
    private fun prepara() {
        chiaro = ColorUtils.calculateLuminance(Tinte.carta(a).sfondo) > 0.5
        val sfondo = Color.parseColor(if (chiaro) "#F4F6F1" else "#101210")
        val scheda = Color.parseColor(if (chiaro) "#FFFFFF" else "#1C1F1B")
        val colore = Color.parseColor(if (chiaro) "#18181B" else "#FAFAFA")
        val spento = Color.parseColor(if (chiaro) "#5F6360" else "#A1A8A0")
        val accento = Color.parseColor(if (chiaro) "#2E7D23" else "#8FD86E")
        val suAccento = Color.parseColor(if (chiaro) "#FFFFFF" else "#0B2A06")

        vai = libreria.apri()
        vista.removeAllViews()
        vista.setBackgroundColor(sfondo)
        val bordi = ViewCompat.getRootWindowInsets(casa)
            ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val colonna = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24) + (bordi?.left ?: 0), dp(24) + (bordi?.top ?: 0), dp(24) + (bordi?.right ?: 0), dp(24) + (bordi?.bottom ?: 0))
        }
        if (vai != null) {
            // solo il passaggio: l'icona della Libreria e il nome di dove si va
            // accostati al bordo da cui entra il foglio: si vedono già mentre il dito lo tira
            colonna.gravity = Gravity.CENTER_VERTICAL or if (lato > 0) Gravity.LEFT else Gravity.RIGHT
            colonna.setPadding(colonna.paddingLeft + dp(16), colonna.paddingTop, colonna.paddingRight + dp(16), colonna.paddingBottom)
            libreria.icona()?.let { colonna.addView(ImageView(a).apply { setImageDrawable(it) }, dp(72), dp(72)) }
            colonna.addView(testo(a.getString(R.string.feeder_titolo), 24f, colore).apply { setPadding(0, dp(16), 0, 0) })
            vista.addView(colonna, MATCH_PARENT, MATCH_PARENT)
        } else {
            val vecchia = libreria.stato() == Libreria.Stato.VECCHIA
            val carta = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(20), dp(20), dp(20))
                background = GradientDrawable().apply { setColor(scheda); cornerRadius = dp(20).toFloat() }
            }
            carta.addView(testo(a.getString(R.string.feeder_titolo), 28f, colore).apply {
                ViewCompat.setAccessibilityHeading(this, true)
            })
            carta.addView(testo(a.getString(if (vecchia) R.string.feeder_vecchia else R.string.feeder_manca), 17f, colore).apply {
                setPadding(0, dp(8), 0, dp(4))
                setLineSpacing(0f, 1.15f)
            })
            carta.addView(testo(a.getString(R.string.feeder_come), 15f, spento).apply { setPadding(0, dp(4), 0, dp(16)) })
            val app = CatalogoOrtix.tutte(a).firstOrNull { it.pacchetto == Libreria.PACCHETTO }
            (app?.apk ?: app?.indirizzo)?.let { indirizzo ->
                val nome = a.getString(if (vecchia) R.string.feeder_aggiorna else R.string.feeder_installa)
                carta.addView(tasto(nome, accento, suAccento) {
                    runCatching { a.startActivity(Intent(Intent.ACTION_VIEW, indirizzo.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }, MATCH_PARENT, WRAP_CONTENT)
            }
            carta.addView(tasto(a.getString(R.string.feeder_spegni), Color.TRANSPARENT, accento) {
                Gesto.entries.filter { a.impostazioni.azione(it) == Azione.FEEDER }
                    .forEach { a.impostazioni.impostaGesto(it, Azione.NESSUNA) }
                android.widget.Toast.makeText(a, R.string.feeder_spento_fatto, android.widget.Toast.LENGTH_LONG).show()
                chiudi()
            }, MATCH_PARENT, WRAP_CONTENT)
            carta.addView(tasto(a.getString(R.string.chiudi), Color.TRANSPARENT, colore) { chiudi() }, MATCH_PARENT, WRAP_CONTENT)
            colonna.addView(carta, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(32) })
            vista.addView(android.widget.ScrollView(a).apply { addView(colonna, MATCH_PARENT, WRAP_CONTENT) }, MATCH_PARENT, MATCH_PARENT)
        }
        sposta(largo)
        vista.isVisible = true
    }
}
