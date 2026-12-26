package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.Passo
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.home.R
import org.fossify.home.databinding.OrtixAppBinding
import org.fossify.home.databinding.OrtixLetteraBinding
import org.fossify.home.databinding.OrtixSuggeritaBinding
import kotlin.math.abs

/** I colori della Home: quelli del tema, sopra un velo che copre lo sfondo quanto basta per leggere. */
class Tinte(c: Context) {
    val testo = c.getProperTextColor()
    val sfondo = c.getProperBackgroundColor()
    val velo = ColorUtils.setAlphaComponent(sfondo, 179) // 70%: contrasto oltre 4,5 anche su foto bianche o nere
    val veloElenco = ColorUtils.setAlphaComponent(sfondo, 200)
    val chiaro = ColorUtils.calculateLuminance(sfondo) > 0.5
    val tinta: ColorStateList = ColorStateList.valueOf(testo)
}

/** Toccare apre; tenere premuto o scorrere di lato apre il menu. */
@SuppressLint("ClickableViewAccessibility") // tocco e pressione lunga restano quelli di Android, anche per TalkBack
fun View.toccoEMenu(tocco: () -> Unit, menu: () -> Unit) {
    setOnClickListener { tocco() }
    setOnLongClickListener {
        menu()
        true
    }
    ViewCompat.replaceAccessibilityAction(this, AccessibilityActionCompat.ACTION_LONG_CLICK, context.getString(R.string.menu_app), null)
    val soglia = ViewConfiguration.get(context).scaledTouchSlop
    val arrivo = 64 * resources.displayMetrics.density
    var x0 = 0f
    var y0 = 0f
    var scorre = false
    var scattato = false
    setOnTouchListener { v, e ->
        val dx = e.rawX - x0
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                x0 = e.rawX
                y0 = e.rawY
                scorre = false
                scattato = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scorre && abs(dx) > soglia && abs(dx) > 2 * abs(e.rawY - y0)) {
                    scorre = true
                    v.parent.requestDisallowInterceptTouchEvent(true)
                    v.cancelLongPress()
                    v.isPressed = false
                }
                if (scorre) {
                    v.translationX = (dx * 0.5f).coerceIn(-arrivo, arrivo)
                    if (!scattato && abs(dx) > arrivo) {
                        scattato = true
                        v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (scorre) {
                v.animate().translationX(0f).setDuration(150).start()
                if (e.actionMasked == MotionEvent.ACTION_UP && abs(dx) > arrivo) menu()
            }
        }
        scorre
    }
}

fun OrtixAppBinding.colora(t: Tinte) {
    appNome.setTextColor(t.testo)
    appAvviso.setTextColor(t.testo)
    appFreccia.imageTintList = t.tinta
}

fun OrtixSuggeritaBinding.mostra(t: Tinte, titolo: String, app: AppOrtix, passo: Passo, su: ElencoAdapter.Su, breve: Boolean) {
    val c = root.context
    val densita = c.resources.displayMetrics.density
    val alto = ((if (breve) 0 else 8) * densita).toInt()
    // accanto a un'app sta sotto il suo nome, in fondo usa tutta la larghezza
    root.setPaddingRelative(((if (breve) 92 else 24) * densita).toInt(), alto, root.paddingEnd, alto)
    suggeritaNome.text = titolo
    suggeritaFrase.isVisible = !breve
    suggeritaFrase.text = if (passo == Passo.InArrivo) "${c.getString(R.string.in_arrivo)}. ${app.frase}" else app.frase
    suggeritaNome.alpha = if (breve) 0.85f else 1f
    listOf(suggeritaNome, suggeritaFrase, suggeritaScarica).forEach { it.setTextColor(t.testo) }
    suggeritaChiudi.imageTintList = t.tinta
    suggeritaChiudi.contentDescription = c.getString(R.string.non_suggerire, app.nome)
    suggeritaChiudi.setOnClickListener { su.chiudi(app) }
    val scarica = passo as? Passo.Scarica
    suggeritaScarica.isVisible = scarica != null && !breve
    suggeritaScarica.contentDescription = c.getString(R.string.scarica_app, app.nome)
    suggeritaScarica.setOnClickListener { scarica?.let { su.scarica(it) } }
    suggeritaTesti.setOnClickListener(if (scarica != null && breve) View.OnClickListener { su.scarica(scarica) } else null)
    suggeritaTesti.isClickable = scarica != null && breve
}

sealed interface Riga {
    val lettera: String

    data class Lettera(override val lettera: String) : Riga
    data class DiApp(val app: App, override val lettera: String) : Riga
    data class Accanto(val app: AppOrtix, val scarica: Passo.Scarica, override val lettera: String) : Riga
    data class Ortix(val app: AppOrtix, val passo: Passo, override val lettera: String = ORTIX) : Riga

    companion object {
        const val ORTIX = "ortix"

        /** Le app dell'utente prima di tutto; i suggerimenti accanto a loro e in fondo. */
        fun componi(app: List<App>, accanto: Map<String, AppOrtix>, inFondo: List<Pair<AppOrtix, Passo>>): List<Riga> = buildList {
            var corrente = ""
            val messi = mutableSetOf<String>()
            app.forEach { a ->
                val l = Alfabeto.lettera(a.nome)
                if (l != corrente) add(Lettera(l))
                corrente = l
                add(DiApp(a, l))
                val ortix = accanto[a.pacchetto]
                if (ortix?.indirizzo != null && messi.add(a.pacchetto)) add(Accanto(ortix, Passo.Scarica(ortix.indirizzo), l))
            }
            if (inFondo.isNotEmpty()) add(Lettera(ORTIX))
            inFondo.forEach { (o, passo) -> add(Ortix(o, passo)) }
        }
    }
}

class ElencoAdapter(private val su: Su) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    interface Su {
        fun apri(app: App, da: View)
        fun menu(app: App, da: View)
        fun scarica(passo: Passo.Scarica)
        fun chiudi(app: AppOrtix)
    }

    private class Posto(val v: Any, radice: View) : RecyclerView.ViewHolder(radice)

    var tinte: Tinte? = null
    var puntini: Set<String> = emptySet()
        set(v) {
            if (field == v) return
            val cambiati = (field - v) + (v - field)
            field = v
            righe.forEachIndexed { i, r -> if (r is Riga.DiApp && r.app.pacchetto in cambiati) notifyItemChanged(i, Unit) }
        }
    var righe: List<Riga> = emptyList()
        private set

    /** Mentre il dito è sull'alfabeto le altre lettere si attenuano. */
    var inLuce: String? = null
        private set

    @SuppressLint("NotifyDataSetChanged")
    fun mostra(nuove: List<Riga>) {
        righe = nuove
        notifyDataSetChanged()
    }

    fun illumina(lettera: String?, elenco: RecyclerView) {
        if (inLuce == lettera) return
        inLuce = lettera
        for (i in 0 until elenco.childCount) {
            val v = elenco.getChildAt(i)
            righe.getOrNull(elenco.getChildAdapterPosition(v))?.let { v.alpha = luce(it) }
        }
    }

    /** Una riga tenuta da parte torna sullo schermo senza passare da onBindViewHolder. */
    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        righe.getOrNull(holder.bindingAdapterPosition)?.let { holder.itemView.alpha = luce(it) }
    }

    private fun luce(r: Riga) = if (inLuce == null || inLuce == r.lettera) 1f else 0.25f

    override fun getItemCount() = righe.size

    override fun getItemViewType(position: Int) = when (righe[position]) {
        is Riga.Lettera -> 0
        is Riga.DiApp -> 1
        is Riga.Accanto, is Riga.Ortix -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val i = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> OrtixLetteraBinding.inflate(i, parent, false).let { Posto(it, it.root) }
            1 -> OrtixAppBinding.inflate(i, parent, false).let {
                it.appNome.textSize = 18f
                it.appRiga.minimumHeight = (60 * parent.resources.displayMetrics.density).toInt()
                Posto(it, it.root)
            }
            else -> OrtixSuggeritaBinding.inflate(i, parent, false).let { Posto(it, it.root) }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val t = tinte ?: return
        val v = (holder as Posto).v
        val r = righe[position]
        holder.itemView.alpha = luce(r)
        when (r) {
            is Riga.Lettera -> (v as OrtixLetteraBinding).root.apply {
                setTextColor(t.testo)
                text = if (r.lettera == Riga.ORTIX) context.getString(R.string.ortix_da_installare) else r.lettera
            }
            is Riga.DiApp -> (v as OrtixAppBinding).apply {
                colora(t)
                appNome.text = r.app.nome
                Icone.mostra(appIcona, r.app.pacchetto, r.app.attivita)
                val puntino = r.app.pacchetto in puntini
                appPuntino.isVisible = puntino
                appRiga.contentDescription =
                    if (puntino) root.context.getString(R.string.con_notifica, r.app.nome) else null
                appRiga.toccoEMenu({ su.apri(r.app, appIcona) }, { su.menu(r.app, appRiga) })
            }
            is Riga.Accanto -> (v as OrtixSuggeritaBinding)
                .mostra(t, root(v).getString(R.string.prova_app, r.app.nome), r.app, r.scarica, su, breve = true)
            is Riga.Ortix -> (v as OrtixSuggeritaBinding).mostra(t, r.app.nome, r.app, r.passo, su, breve = false)
        }
    }

    private fun root(v: Any) = (v as OrtixSuggeritaBinding).root.context
}
