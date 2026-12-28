package it.ortix.launcher.feeder

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import it.ortix.launcher.home.Tinte
import it.ortix.launcher.impostazioni
import org.fossify.home.R

/** Il pannello del Feeder sopra la Home: entra da destra, si chiude scorrendo al contrario o con Indietro. */
class FeederActivity : AppCompatActivity() {
    private val libreria by lazy { Libreria(applicationContext) }
    /** Null finché la prima lettura non è tornata. */
    private var lettura: Lettura? = null
    private lateinit var tinte: Tinte
    private lateinit var colonna: LinearLayout
    private lateinit var chiusura: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tinte = Tinte.carta(this)
        colonna = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        val scorri = ScrollView(this).apply {
            setBackgroundColor(ColorUtils.setAlphaComponent(tinte.sfondo, 250))
            addView(colonna, MATCH_PARENT, WRAP_CONTENT)
        }
        setContentView(scorri)
        // le icone delle barre di sistema seguono il colore del pannello
        WindowCompat.getInsetsController(window, scorri).run {
            isAppearanceLightStatusBars = ColorUtils.calculateLuminance(tinte.sfondo) > 0.5
            isAppearanceLightNavigationBars = isAppearanceLightStatusBars
        }
        ViewCompat.setOnApplyWindowInsetsListener(scorri) { v, tutti ->
            val b = tutti.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(b.left, b.top, b.right, b.bottom)
            tutti
        }
        val soglia = 72 * resources.displayMetrics.density
        chiusura = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(da: MotionEvent?, a: MotionEvent, vx: Float, vy: Float): Boolean {
                // lo stesso gesto allo specchio
                if (da != null && Pannello.versoSinistra(da.x - a.x, a.y - da.y, -vx, soglia)) chiudi()
                return false
            }
        })
        mostra()
    }

    /** Si rilegge a ogni ritorno: in Libreria la scelta può essere cambiata. */
    override fun onResume() {
        super.onResume()
        Thread {
            val nuova = libreria.leggi()
            runOnUiThread {
                if (!isDestroyed) {
                    lettura = nuova
                    mostra()
                }
            }
        }.start()
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        chiusura.onTouchEvent(e)
        return super.dispatchTouchEvent(e)
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, R.anim.ortix_esce_a_destra)
    }

    private fun chiudi() = finish()

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun testo(cosa: CharSequence, grande: Float, grassetto: Boolean = false) = TextView(this).apply {
        text = cosa
        textSize = grande
        setTextColor(tinte.testo)
        if (grassetto) typeface = Typeface.DEFAULT_BOLD
    }

    private fun pulsante(cosa: Int, su: () -> Unit) = testo(getString(cosa), 15f, true).apply {
        minHeight = dp(48)
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), 0, dp(8), 0)
        isClickable = true
        isFocusable = true
        setOnClickListener { su() }
    }

    private fun scheda(su: () -> Unit, vararg dentro: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(12))
        background = GradientDrawable().apply {
            setColor(ColorUtils.setAlphaComponent(tinte.testo, 20))
            cornerRadius = dp(16).toFloat()
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { su() }
        dentro.forEach { addView(it) }
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) }
    }

    private fun nota(cosa: Int) = testo(getString(cosa), 13f).apply { alpha = 0.8f }

    private fun mostra() {
        colonna.removeAllViews()
        val ora = lettura
        colonna.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(testo(getString(R.string.feeder_titolo), 26f, true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            if (ora?.stato == Lettura.Stato.PRONTA) addView(pulsante(R.string.feeder_gruppi) { scegliGruppi(ora.gruppi) })
            addView(pulsante(R.string.feeder_chiudi, ::chiudi))
        })
        when (ora?.stato) {
            null -> {}
            Lettura.Stato.MANCA -> colonna.addView(nota(R.string.feeder_manca_libreria))
            Lettura.Stato.SPENTA -> colonna.addView(nota(R.string.feeder_spento))
            Lettura.Stato.PRONTA -> {
                colonna.addView(nota(R.string.feeder_ultima_apertura))
                val articoli = Pannello.filtra(ora.articoli, impostazioni.gruppiFeeder)
                if (articoli.isEmpty()) {
                    colonna.addView(testo(getString(R.string.feeder_vuoto), 16f).apply { setPadding(0, dp(24), 0, dp(12)) })
                }
                articoli.forEach { a ->
                    val titolo = testo((if (a.salvato) "★ " else "") + a.titolo, 17f, !a.letto)
                    val dove = testo(nomeGruppo(a.gruppo), 13f).apply { alpha = 0.8f }
                    colonna.addView(scheda({ apriLibreria(a) }, titolo, dove))
                }
            }
        }
        colonna.addView(scheda({ apriLibreria(null) }, testo(getString(R.string.feeder_apri), 16f, true)))
    }

    private fun nomeGruppo(gruppo: List<String>) =
        if (gruppo.isEmpty()) getString(R.string.feeder_senza_gruppo) else gruppo.joinToString(" / ")

    private fun scegliGruppi(gruppi: List<List<String>>) {
        val scelti = impostazioni.gruppiFeeder.toMutableSet()
        val elenco = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
        }
        gruppi.forEach { gruppo ->
            val chiave = Pannello.chiave(gruppo)
            elenco.addView(CheckBox(this).apply {
                text = nomeGruppo(gruppo)
                minHeight = dp(48)
                isChecked = chiave in scelti
                setOnCheckedChangeListener { _, si -> if (si) scelti.add(chiave) else scelti.remove(chiave) }
                layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            })
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.feeder_scegli_gruppi)
            .setView(ScrollView(this).apply { addView(elenco) })
            .setPositiveButton(android.R.string.ok) { _, _ ->
                // un gruppo non più mostrato da Libreria non deve restare scelto e nascondere tutto
                impostazioni.gruppiFeeder = scelti intersect gruppi.map(Pannello::chiave).toSet()
                mostra()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Apre il Feeder dentro la Libreria autentica, sull'articolo toccato. */
    private fun apriLibreria(articolo: Articolo?) {
        val pacchetto = libreria.pacchetto()
        val vai = Intent(AZIONE_FEEDER).setPackage(pacchetto)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (articolo != null) vai.putExtra("item", articolo.id)
        try {
            if (pacchetto == null) throw ActivityNotFoundException()
            startActivity(vai)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.feeder_manca_libreria, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val AZIONE_FEEDER = "dev.ortix.libreria.action.FEEDER"
    }
}
