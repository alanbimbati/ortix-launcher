package it.ortix.launcher.home

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import org.fossify.home.R
import org.fossify.home.databinding.OrtixAppBinding
import org.fossify.home.databinding.OrtixLetteraBinding

/** Una carta sopra la Home, che si scurisce: una cartella, le scorciatoie di un'app o il menu. */
class Carta(private val a: Activity, private val radice: FrameLayout) {
    class Voce(
        val nome: String, val testo: String = "", val icona: Drawable? = null, val app: Pair<String, String>? = null,
        val puntino: Boolean = false, val menu: ((View) -> Unit)? = null, val su: (View) -> Unit,
    )

    private var sopra: FrameLayout? = null
    val aperta get() = sopra != null

    /** [da]: la riga da cui cresce. Senza, la carta sale dal basso. */
    fun apri(titolo: String, voci: List<Voce>, aspetto: Aspetto, da: View? = null, suTitolo: (() -> Unit)? = null) {
        chiudi(subito = true)
        val t = Tinte.carta(a)
        val i = LayoutInflater.from(a)
        val righe = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            updatePadding(top = aspetto.dp(10), bottom = aspetto.dp(10))
        }
        OrtixLetteraBinding.inflate(i, righe, true).root.apply {
            text = titolo
            setTextColor(t.testo)
            scrivi(aspetto.carattere, grassetto = true)
            updatePadding(left = aspetto.dp(20), bottom = aspetto.dp(8))
            if (suTitolo != null) {
                minimumHeight = aspetto.dp(48)
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener {
                    chiudi(subito = true)
                    suTitolo()
                }
            }
        }
        voci.forEach { v ->
            OrtixAppBinding.inflate(i, righe, true).apply {
                vesti(aspetto)
                root.updatePadding(left = aspetto.dp(20))
                appNome.setTextColor(t.testo)
                appAvviso.setTextColor(t.testo)
                appNome.text = v.nome
                appAvviso.text = v.testo
                appAvviso.maxLines = 6
                appAvviso.isVisible = v.testo.isNotEmpty()
                appPuntino.isVisible = v.puntino
                appQuadro.isVisible = v.icona != null || v.app != null
                if (!appQuadro.isVisible) appTesti.updateLayoutParams<LinearLayout.LayoutParams> { marginStart = 0 }
                if (v.app != null) Icone.mostra(appIcona, v.app.first, v.app.second) else appIcona.setImageDrawable(v.icona)
                if (v.puntino) root.contentDescription = a.getString(R.string.con_notifica, v.nome)
                root.setOnClickListener {
                    v.su(appIcona)
                    chiudi()
                }
                v.menu?.let { menu ->
                    root.setOnLongClickListener {
                        menu(root)
                        true
                    }
                }
            }
        }
        val scorre = NestedScrollView(a).apply {
            addView(righe)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = 24f * aspetto.densita
                setColor(t.sfondo)
            }
            elevation = 12 * aspetto.densita
            isClickable = true
            ViewCompat.setAccessibilityPaneTitle(this, titolo)
        }
        val velo = object : FrameLayout(a) {
            // mentre svanisce non deve più rispondere: il dito sta già toccando quello che c'è sotto
            override fun dispatchTouchEvent(e: MotionEvent) = sopra === this && super.dispatchTouchEvent(e)
        }.apply {
            setBackgroundColor(Color.argb(120, 0, 0, 0))
            elevation = 16 * aspetto.densita // sopra il pannello degli sfondi, che ha la sua ombra
            outlineProvider = null
            contentDescription = a.getString(R.string.chiudi)
            setOnClickListener { chiudi() }
        }
        sopra = velo
        coperti(false)
        radice.addView(velo, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        val bordi = ViewCompat.getRootWindowInsets(radice)?.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        val sotto = (bordi?.bottom ?: 0) + aspetto.dp(16)
        val cima = (bordi?.top ?: 0) + aspetto.dp(16)
        val largo = minOf(radice.width - aspetto.dp(48), aspetto.dp(420))
        velo.addView(scorre, FrameLayout.LayoutParams(largo, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL or if (da == null) Gravity.BOTTOM else Gravity.TOP).apply {
            topMargin = cima
            bottomMargin = sotto
        })
        velo.alpha = 0f
        scorre.alpha = 0f
        scorre.post {
            if (da != null) {
                val dove = IntArray(2)
                val qui = IntArray(2)
                da.getLocationInWindow(dove)
                radice.getLocationInWindow(qui)
                val y = dove[1] - qui[1]
                scorre.translationY = (y - cima - aspetto.dp(8)).toFloat().coerceIn(0f, (radice.height - sotto - cima - scorre.height).toFloat().coerceAtLeast(0f))
                scorre.pivotX = aspetto.dp(40).toFloat()
                scorre.pivotY = (y + da.height / 2f - cima - scorre.translationY).coerceIn(0f, scorre.height.toFloat())
                scorre.scaleX = 0.86f
                scorre.scaleY = 0.86f
            } else {
                scorre.translationY = 48 * aspetto.densita
            }
            velo.animate().alpha(1f).setDuration(DURATA).start()
            scorre.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(DURATA).setInterpolator(DecelerateInterpolator(2f)).apply {
                if (da == null) translationY(0f)
            }.start()
            righe.getChildAt(if (suTitolo == null) 1 else 0)?.performAccessibilityAction(
                android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null
            )
        }
    }

    fun chiudi(subito: Boolean = false) {
        val v = sopra ?: return
        sopra = null
        coperti(true)
        if (subito) return radice.removeView(v)
        v.animate().alpha(0f).setDuration(DURATA - 50).withEndAction { radice.removeView(v) }.start()
    }

    /** Sotto una carta TalkBack non deve trovare la Home. */
    private fun coperti(visibili: Boolean) {
        for (i in 0 until radice.childCount) {
            val f = radice.getChildAt(i)
            if (f is AlfabetoView) {
                f.importantForAccessibility = if (visibili) View.IMPORTANT_FOR_ACCESSIBILITY_YES else View.IMPORTANT_FOR_ACCESSIBILITY_NO
            } else {
                f.importantForAccessibility = if (visibili) View.IMPORTANT_FOR_ACCESSIBILITY_AUTO else View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        }
    }

    private companion object {
        const val DURATA = 170L
    }
}
