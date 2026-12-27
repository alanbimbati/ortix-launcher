package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.Passo
import org.fossify.home.R
import org.fossify.home.databinding.OrtixAppBinding
import org.fossify.home.databinding.OrtixLetteraBinding
import org.fossify.home.databinding.OrtixSuggeritaBinding
import kotlin.math.abs

/** Toccare apre, tenere premuto apre il menu, scorrere di lato la carta. */
@SuppressLint("ClickableViewAccessibility") // tocco e pressione lunga restano quelli di Android, anche per TalkBack
fun View.toccoEMenu(tocco: () -> Unit, menu: () -> Unit, lato: () -> Unit = menu) {
    setOnClickListener { tocco() }
    setOnLongClickListener {
        menu()
        true
    }
    ViewCompat.replaceAccessibilityAction(this, AccessibilityActionCompat.ACTION_LONG_CLICK, context.getString(R.string.menu_app), null)
    ViewCompat.replaceAccessibilityAction(this, AccessibilityActionCompat(R.id.carta, context.getString(R.string.carta_app)), null) { _, _ ->
        lato()
        true
    }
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
                if (e.actionMasked == MotionEvent.ACTION_UP && abs(dx) > arrivo) lato()
            }
        }
        scorre
    }
}

fun OrtixAppBinding.colora(t: Tinte) {
    appNome.colora(t)
    appAvviso.colora(t)
    appAvviso.alpha = if (t.ortix) 1f else 0.85f
}

fun OrtixSuggeritaBinding.mostra(t: Tinte, titolo: String, app: AppOrtix, passo: Passo, su: ElencoAdapter.Su, breve: Boolean, a: Aspetto) {
    val c = root.context
    val alto = a.dp(if (breve) 0 else 8)
    // accanto a un'app sta sotto il suo nome, in fondo usa tutta la larghezza
    root.setPaddingRelative(if (breve) a.rientro else a.dp(Aspetto.MARGINE), alto, root.paddingEnd, alto)
    suggeritaNome.scrivi(a.carattere)
    suggeritaFrase.scrivi(a.carattere)
    suggeritaScarica.scrivi(a.carattere, grassetto = true)
    suggeritaNome.text = titolo
    suggeritaFrase.isVisible = !breve
    suggeritaFrase.text = if (passo == Passo.InArrivo) "${c.getString(R.string.in_arrivo)}. ${app.frase}" else app.frase
    suggeritaNome.alpha = if (breve) 0.85f else 1f
    listOf(suggeritaNome, suggeritaFrase, suggeritaScarica).forEach { it.colora(t) }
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

    /** Una voce del launcher, in fondo a tutto. */
    data class Comando(val nome: Int, val icona: Int, override val lettera: String = AlfabetoView.FINE) : Riga

    companion object {
        const val ORTIX = "ortix"

        /** Le app dell'utente prima di tutto; i suggerimenti accanto a loro e in fondo. */
        fun componi(app: List<App>, accanto: Map<String, AppOrtix>, inFondo: List<Pair<AppOrtix, Passo>>, lettere: Boolean = true): List<Riga> = buildList {
            var corrente = ""
            val messi = mutableSetOf<String>()
            app.forEach { a ->
                val l = Alfabeto.lettera(a.nome)
                if (lettere && l != corrente) add(Lettera(l))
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
        fun lato(app: App, da: View)
        fun comando(c: Riga.Comando)
    }

    private class Posto(val v: Any, radice: View) : RecyclerView.ViewHolder(radice)

    var tinte: Tinte? = null

    var aspetto: Aspetto? = null
        @SuppressLint("NotifyDataSetChanged")
        set(v) {
            if (field == v) return
            field = v
            notifyDataSetChanged()
        }

    /** Solo icone, in più colonne. */
    var griglia = false
        @SuppressLint("NotifyDataSetChanged")
        set(v) {
            if (field == v) return
            field = v
            notifyDataSetChanged()
        }
    var puntini: Set<String> = emptySet()
        set(v) {
            if (field == v) return
            val cambiati = (field - v) + (v - field)
            field = v
            righe.forEachIndexed { i, r -> if (r is Riga.DiApp && r.app.pacchetto in cambiati) notifyItemChanged(i, Unit) }
        }
    var righe: List<Riga> = emptyList()
        private set

    /** Mentre il dito è sull'alfabeto le altre lettere si nascondono. */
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
            val luce = luce(righe.getOrNull(elenco.getChildAdapterPosition(v)) ?: continue)
            v.animate().cancel()
            if (lettera == null && v.alpha < luce) v.animate().alpha(luce).setDuration(160).start() else v.alpha = luce
        }
    }

    /** Una riga tenuta da parte torna sullo schermo senza passare da onBindViewHolder. */
    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        righe.getOrNull(holder.bindingAdapterPosition)?.let { holder.itemView.run {
            animate().cancel()
            alpha = luce(it)
        } }
    }

    private fun luce(r: Riga) = if (inLuce == null || inLuce == r.lettera) 1f else 0f

    override fun getItemCount() = righe.size

    override fun getItemViewType(position: Int) = when (righe[position]) {
        is Riga.Lettera -> 0
        is Riga.Comando -> 4
        is Riga.DiApp -> if (griglia) 3 else 1
        is Riga.Accanto, is Riga.Ortix -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val i = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> OrtixLetteraBinding.inflate(i, parent, false).let { Posto(it, it.root) }
            1, 3, 4 -> OrtixAppBinding.inflate(i, parent, false).let { Posto(it, it.root) }
            else -> OrtixSuggeritaBinding.inflate(i, parent, false).let { Posto(it, it.root) }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val t = tinte ?: return
        val a = aspetto ?: return
        val v = (holder as Posto).v
        val r = righe[position]
        holder.itemView.alpha = luce(r)
        when (r) {
            is Riga.Lettera -> (v as OrtixLetteraBinding).root.apply {
                colora(t)
                scrivi(a.carattere)
                // sopra la griglia sta in fila con le icone
                updatePadding(left = a.dp(if (griglia && r.lettera != Riga.ORTIX && r.lettera != AlfabetoView.FINE) 12 else Aspetto.MARGINE))
                text = when (r.lettera) {
                    Riga.ORTIX -> context.getString(R.string.ortix_da_installare)
                    AlfabetoView.FINE -> context.getString(R.string.app_launcher_name)
                    else -> r.lettera
                }
            }
            is Riga.DiApp -> (v as OrtixAppBinding).apply {
                colora(t)
                vesti(a)
                appTesti.isVisible = !griglia
                root.gravity = if (griglia) Gravity.CENTER else Gravity.CENTER_VERTICAL
                val lato = if (griglia) 0 else a.dp(Aspetto.MARGINE)
                root.updatePadding(left = lato, right = lato)
                appNome.text = r.app.nome
                Icone.mostra(appIcona, r.app.pacchetto, r.app.attivita)
                val puntino = r.app.pacchetto in puntini
                appPuntino.isVisible = puntino
                root.contentDescription =
                    if (puntino) root.context.getString(R.string.con_notifica, r.app.nome) else r.app.nome.takeIf { griglia }
                root.toccoEMenu({ su.apri(r.app, appIcona) }, { su.menu(r.app, root) }, { su.lato(r.app, root) })
            }
            is Riga.Comando -> (v as OrtixAppBinding).apply {
                colora(t)
                vesti(a)
                appNome.setText(r.nome)
                appIcona.setImageDrawable(Tondo.simbolo(root.context, r.icona, t.testo, a.icona))
                root.setOnClickListener { su.comando(r) }
            }
            is Riga.Accanto -> (v as OrtixSuggeritaBinding)
                .mostra(t, root(v).getString(R.string.prova_app, r.app.nome), r.app, r.scarica, su, breve = true, a)
            is Riga.Ortix -> (v as OrtixSuggeritaBinding).mostra(t, r.app.nome, r.app, r.passo, su, breve = false, a)
        }
    }

    private fun root(v: Any) = (v as OrtixSuggeritaBinding).root.context
}
