package it.ortix.launcher.feeder

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.LruCache
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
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
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

/**
 * Il pannello del Feeder sopra la Home, a tutto sfondo: entra da destra, si chiude scorrendo al
 * contrario o con Indietro. L'aspetto segue quello dell'app Feeder: schede con immagine grande,
 * titolo, sito e data, comandi a icona.
 */
class FeederActivity : AppCompatActivity() {
    /** I colori pieni del pannello: chiaro o scuro come la Home. */
    private class Colori(val chiaro: Boolean) {
        val sfondo = Color.parseColor(if (chiaro) "#F4F6F1" else "#101210")
        val scheda = Color.parseColor(if (chiaro) "#FFFFFF" else "#1C1F1B")
        val testo = Color.parseColor(if (chiaro) "#18181B" else "#FAFAFA")
        val spento = Color.parseColor(if (chiaro) "#5F6360" else "#A1A8A0")
        val accento = Color.parseColor(if (chiaro) "#2E7D23" else "#8FD86E")
        val suAccento = Color.parseColor(if (chiaro) "#FFFFFF" else "#0B2A06")
    }

    private val libreria by lazy { Libreria(applicationContext) }
    /** Null finché la prima lettura non è tornata. */
    private var lettura: Lettura? = null
    private lateinit var colori: Colori
    private lateinit var colonna: LinearLayout
    private lateinit var scorri: ScrollView
    private lateinit var chiusura: GestureDetector
    private var strisciaGruppi: View? = null

    /** Quello che si guarda ora: tutti i gruppi o uno, tutti gli articoli, i non letti o i salvati. */
    private var gruppo: String? = null
    private var soloNonLetti = false
    private var soloSalvati = false

    private val lettore = Executors.newSingleThreadExecutor()
    private val immagini = object : LruCache<Long, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        colori = Colori(ColorUtils.calculateLuminance(Tinte.carta(this).sfondo) > 0.5)
        savedInstanceState?.run {
            gruppo = getString("gruppo")
            soloNonLetti = getBoolean("nonLetti")
            soloSalvati = getBoolean("salvati")
        }
        colonna = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(32))
        }
        scorri = ScrollView(this).apply {
            setBackgroundColor(colori.sfondo)
            addView(colonna, MATCH_PARENT, WRAP_CONTENT)
        }
        setContentView(scorri)
        window.decorView.setBackgroundColor(colori.sfondo)
        // le icone delle barre di sistema seguono il colore del pannello
        WindowCompat.getInsetsController(window, scorri).run {
            isAppearanceLightStatusBars = colori.chiaro
            isAppearanceLightNavigationBars = colori.chiaro
        }
        ViewCompat.setOnApplyWindowInsetsListener(scorri) { v, tutti ->
            val b = tutti.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(b.left, b.top, b.right, b.bottom)
            tutti
        }
        val soglia = 72 * resources.displayMetrics.density
        chiusura = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(da: MotionEvent?, a: MotionEvent, vx: Float, vy: Float): Boolean {
                // lo stesso gesto allo specchio, ma non sopra la striscia dei gruppi che scorre
                if (da != null && !suiGruppi(da) && Pannello.versoSinistra(da.x - a.x, a.y - da.y, -vx, soglia)) chiudi()
                return false
            }
        })
        mostra()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("gruppo", gruppo)
        outState.putBoolean("nonLetti", soloNonLetti)
        outState.putBoolean("salvati", soloSalvati)
    }

    /** Si rilegge a ogni ritorno: in Libreria la scelta può essere cambiata. */
    override fun onResume() {
        super.onResume()
        lettore.execute {
            val nuova = libreria.leggi()
            runOnUiThread {
                if (!isDestroyed) {
                    immagini.evictAll()
                    lettura = nuova
                    mostra()
                }
            }
        }
    }

    override fun onDestroy() {
        lettore.shutdownNow()
        super.onDestroy()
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

    private fun suiGruppi(tocco: MotionEvent): Boolean {
        val striscia = strisciaGruppi ?: return false
        val dove = IntArray(2)
        striscia.getLocationOnScreen(dove)
        return tocco.rawY >= dove[1] && tocco.rawY <= dove[1] + striscia.height
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun testo(cosa: CharSequence, grande: Float, colore: Int = colori.testo, grassetto: Boolean = false) =
        TextView(this).apply {
            text = cosa
            textSize = grande
            setTextColor(colore)
            if (grassetto) typeface = Typeface.DEFAULT_BOLD
        }

    private fun tondo(colore: Int, raggio: Int) = GradientDrawable().apply {
        setColor(colore)
        cornerRadius = dp(raggio).toFloat()
    }

    private fun premibile(sotto: GradientDrawable) =
        RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(colori.testo, 40)), sotto, null)

    private fun icona(disegno: Int, nome: Int, accesa: Boolean = false, su: () -> Unit) = ImageButton(this).apply {
        setImageResource(disegno)
        imageTintList = ColorStateList.valueOf(if (accesa) colori.accento else colori.testo)
        background = premibile(tondo(Color.TRANSPARENT, 24))
        contentDescription = getString(nome)
        isSelected = accesa
        tooltipText = contentDescription
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        setOnClickListener { su() }
    }

    private fun barra(pronta: Lettura?) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(6), 0, dp(6))
        addView(icona(R.drawable.ic_feeder_indietro, R.string.feeder_chiudi, su = ::chiudi))
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        if (pronta != null) {
            addView(icona(R.drawable.ic_feeder_occhio, R.string.feeder_non_letti, soloNonLetti) {
                soloNonLetti = !soloNonLetti
                mostra()
            })
            addView(icona(
                if (soloSalvati) R.drawable.ic_feeder_salvati_pieno else R.drawable.ic_feeder_salvati,
                R.string.feeder_salvati, soloSalvati
            ) {
                soloSalvati = !soloSalvati
                mostra()
            })
            addView(icona(R.drawable.ic_feeder_gruppi, R.string.feeder_scegli_gruppi) { scegliGruppi(pronta.gruppi) })
        }
        addView(icona(R.drawable.ic_feeder_apri, R.string.feeder_apri) { apriLibreria(null) })
    }

    /** I gruppi da toccare: quelli scelti, o tutti quelli che Libreria mostra. */
    private fun striscia(gruppi: List<List<String>>): View {
        val riga = LinearLayout(this).apply { setPadding(dp(16), dp(4), dp(8), dp(12)) }
        (listOf(null) + gruppi).forEach { g ->
            val chiave = g?.let(Pannello::chiave)
            val scelto = chiave == gruppo
            riga.addView(testo(
                g?.let(::nomeGruppo) ?: getString(R.string.feeder_tutti), 16f,
                if (scelto) colori.suAccento else colori.testo, scelto
            ).apply {
                gravity = Gravity.CENTER
                minHeight = dp(44)
                setPadding(dp(18), 0, dp(18), 0)
                background = premibile(tondo(if (scelto) colori.accento else colori.scheda, 22))
                isSelected = scelto
                setOnClickListener {
                    gruppo = chiave
                    mostra()
                }
            }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(44)).apply { marginEnd = dp(8) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(riga)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                marginStart = -dp(16)
                marginEnd = -dp(16)
            }
        }
    }

    private fun scheda(a: Articolo): View {
        val dentro = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val titolo = (if (a.salvato) "★ " else "") + a.titolo
        dentro.addView(testo(titolo, 19f, if (a.letto) colori.spento else colori.testo, !a.letto))
        if (a.anteprima.isNotEmpty()) {
            dentro.addView(testo(a.anteprima, 15f, colori.spento).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(6), 0, 0)
            })
        }
        val data = if (a.quando > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(a.quando)) else ""
        val dove = a.sito.ifEmpty { nomeGruppo(a.gruppo) }
        dentro.addView(testo(listOf(data, dove).filter { it.isNotEmpty() }.joinToString(" · "), 14f, colori.spento)
            .apply { setPadding(0, dp(8), 0, 0) })

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = tondo(colori.scheda, 16)
            // l'immagine prende gli angoli della scheda
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, dp(16).toFloat())
            }
            clipToOutline = true
            elevation = if (a.letto) 0f else dp(1).toFloat()
            foreground = premibile(tondo(Color.TRANSPARENT, 16))
            isClickable = true
            isFocusable = true
            setOnClickListener { apriLibreria(a) }
            contentDescription = "$titolo, $dove" + if (a.letto) ", " + getString(R.string.feeder_letto) else ""
            if (a.immagine) addView(figura(a), MATCH_PARENT, dp(184))
            addView(dentro)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
    }

    /** L'immagine si legge da parte; se non c'è il posto si toglie. */
    private fun figura(a: Articolo) = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setBackgroundColor(ColorUtils.setAlphaComponent(colori.testo, 16))
        alpha = if (a.letto) 0.6f else 1f
        val pronta = immagini[a.id]
        if (pronta != null) {
            setImageBitmap(pronta)
        } else {
            lettore.execute {
                val nuova = libreria.immagine(a.id)
                runOnUiThread {
                    if (nuova == null) visibility = View.GONE
                    else {
                        immagini.put(a.id, nuova)
                        setImageBitmap(nuova)
                    }
                }
            }
        }
    }

    private fun mostra() {
        val posizione = scorri.scrollY
        colonna.removeAllViews()
        strisciaGruppi = null
        val ora = lettura
        val pronta = ora?.takeIf { it.stato == Lettura.Stato.PRONTA }
        colonna.addView(barra(pronta))
        colonna.addView(testo(getString(R.string.feeder_titolo), 32f).apply { setPadding(0, dp(4), 0, dp(8)) })
        when (ora?.stato) {
            null -> {}
            Lettura.Stato.MANCA -> colonna.addView(testo(getString(R.string.feeder_manca_libreria), 17f, colori.spento))
            Lettura.Stato.SPENTA -> colonna.addView(testo(getString(R.string.feeder_spento), 17f, colori.spento))
            Lettura.Stato.PRONTA -> {
                val scelti = impostazioni.gruppiFeeder
                val gruppi = ora.gruppi.filter { scelti.isEmpty() || Pannello.chiave(it) in scelti }
                if (gruppi.none { Pannello.chiave(it) == gruppo }) gruppo = null
                if (gruppi.size > 1) striscia(gruppi).also { strisciaGruppi = it; colonna.addView(it) }
                val articoli = Pannello.filtra(ora.articoli, gruppo?.let(::setOf) ?: scelti)
                    .filter { (!soloNonLetti || !it.letto) && (!soloSalvati || it.salvato) }
                if (articoli.isEmpty()) {
                    colonna.addView(testo(getString(R.string.feeder_vuoto), 17f, colori.spento)
                        .apply { setPadding(0, dp(24), 0, dp(12)) })
                }
                articoli.forEach { colonna.addView(scheda(it)) }
                colonna.addView(testo(getString(R.string.feeder_ultima_apertura), 13f, colori.spento))
            }
        }
        scorri.post { scorri.scrollTo(0, posizione) }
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
                textSize = 17f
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
