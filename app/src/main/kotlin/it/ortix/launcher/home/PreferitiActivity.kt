package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import it.ortix.launcher.impostazioni
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.home.R
import org.fossify.home.activities.SimpleActivity
import org.fossify.home.databinding.OrtixPreferitiBinding
import org.fossify.home.databinding.OrtixSceltaBinding

/** L'unica pagina del primo avvio: si toccano le app da tenere nella Home e si mettono in ordine. */
class PreferitiActivity : SimpleActivity() {
    private val v by viewBinding(OrtixPreferitiBinding::inflate)
    private val adattatore = Adattatore()
    private val trascina = ItemTouchHelper(Trascina())
    private val cambiato: () -> Unit = { adattatore.componi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(v.root)
        setupEdgeToEdge(padBottomSystem = listOf(v.root))
        v.preferitiRighe.adapter = adattatore
        v.preferitiRighe.itemAnimator = null
        trascina.attachToRecyclerView(v.preferitiRighe)
        v.preferitiFatto.setOnClickListener { finish() }
        v.preferitiAlfabeto.suLettera = { l ->
            val posto = adattatore.righe.indexOfFirst { it is Scelta.DaElenco && Alfabeto.lettera(it.app.nome) == l }
            if (posto >= 0) (v.preferitiRighe.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(posto, 0)
        }
        impostazioni.preferitiScelti = true
    }

    override fun onStart() {
        super.onStart()
        val sinistra = impostazioni.alfabetoASinistra
        val fascia = resources.getDimensionPixelSize(R.dimen.alfabeto_fascia)
        v.preferitiAlfabeto.aSinistra = sinistra
        v.preferitiAlfabeto.colore = getProperTextColor()
        v.preferitiAlfabeto.accento = getProperPrimaryColor().let { it to it.getContrastColor() }
        v.preferitiAlfabeto.vibra = impostazioni.vibrazione
        v.preferitiAlfabeto.updateLayoutParams<FrameLayout.LayoutParams> { gravity = if (sinistra) Gravity.LEFT else Gravity.RIGHT }
        v.preferitiRighe.updatePadding(left = if (sinistra) fascia else 0, right = if (sinistra) 0 else fascia)
        Preferiti.ascoltatori.add(cambiato)
        AppInstallate.ascoltatori.add(cambiato)
        Preferiti.carica(this)
        AppInstallate.ricarica(this)
        adattatore.componi()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(v.preferitiBarra, NavigationIcon.Arrow)
        val colore = getProperPrimaryColor()
        v.preferitiFatto.backgroundTintList = ColorStateList.valueOf(colore)
        v.preferitiFatto.setTextColor(colore.getContrastColor())
    }

    override fun onStop() {
        super.onStop()
        Preferiti.ascoltatori.remove(cambiato)
        AppInstallate.ascoltatori.remove(cambiato)
    }

    private sealed interface Scelta {
        data class Testo(val testo: String, val titolo: Boolean) : Scelta
        data class NellaHome(val voce: Voce) : Scelta
        data class DaElenco(val app: App, val scelta: Long?) : Scelta
    }

    private class Posto(val r: OrtixSceltaBinding) : RecyclerView.ViewHolder(r.root)

    private inner class Adattatore : RecyclerView.Adapter<Posto>() {
        var righe = emptyList<Scelta>()

        @SuppressLint("NotifyDataSetChanged")
        fun componi() {
            val elementi = Preferiti.elementi ?: return
            val app = AppInstallate.presenti?.app.orEmpty()
            val voci = Disposizione.voci(elementi)
            righe = buildList {
                add(Scelta.Testo(getString(R.string.preferiti_spiega), titolo = false))
                if (voci.isNotEmpty()) add(Scelta.Testo(getString(R.string.nella_home), titolo = true))
                voci.forEach { add(Scelta.NellaHome(it)) }
                add(Scelta.Testo(getString(R.string.tutte_le_app), titolo = true))
                app.forEach { add(Scelta.DaElenco(it, Disposizione.cerca(elementi, it)?.id)) }
            }
            v.preferitiAlfabeto.lettere = app.map { Alfabeto.lettera(it.nome) }.distinct()
            notifyDataSetChanged()
        }

        override fun getItemCount() = righe.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Posto(OrtixSceltaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Posto, position: Int) = with(holder.r) {
            val s = righe[position]
            val colore = getProperTextColor()
            sceltaNome.setTextColor(colore)
            sceltaIcona.isVisible = s !is Scelta.Testo
            sceltaSegno.isVisible = s is Scelta.DaElenco
            sceltaManiglia.isVisible = s is Scelta.NellaHome
            sceltaManiglia.imageTintList = ColorStateList.valueOf(colore)
            sceltaIcona.imageTintList = null
            sceltaIcona.tag = null
            sceltaNome.textSize = if (s is Scelta.Testo && s.titolo) 14f else 16f
            sceltaNome.typeface = if (s is Scelta.Testo && s.titolo) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            root.setOnClickListener(null)
            root.isClickable = false
            ViewCompat.setAccessibilityHeading(root, s is Scelta.Testo && s.titolo)
            listOf(R.id.sposta_su, R.id.sposta_giu).forEach { ViewCompat.removeAccessibilityAction(root, it) }
            when (s) {
                is Scelta.Testo -> {
                    sceltaNome.text = s.testo
                }
                is Scelta.NellaHome -> nellaHome(holder, s.voce, colore)
                is Scelta.DaElenco -> {
                    sceltaNome.text = s.app.nome
                    sceltaSegno.isChecked = s.scelta != null
                    Icone.mostra(sceltaIcona, s.app.pacchetto, s.app.attivita)
                    root.setOnClickListener {
                        Preferiti.cambia(this@PreferitiActivity) { tutti ->
                            if (s.scelta == null) Disposizione.aggiungi(tutti, Disposizione.icona(s.app)) else Disposizione.togli(tutti, s.scelta)
                        }
                    }
                }
            }
        }

        @SuppressLint("ClickableViewAccessibility") // per TalkBack ci sono «sposta su» e «sposta giù»
        private fun nellaHome(posto: Posto, voce: Voce, colore: Int) = with(posto.r) {
            val e = voce.elemento
            if (voce.cartella) {
                sceltaNome.text = resources.getQuantityString(R.plurals.cartella_con, voce.dentro.size, e.title, voce.dentro.size)
                sceltaIcona.setImageResource(org.fossify.commons.R.drawable.ic_folder_vector)
                sceltaIcona.imageTintList = ColorStateList.valueOf(colore)
            } else {
                sceltaNome.text = nomeDi(e)
                if (e.icon != null) sceltaIcona.setImageBitmap(e.icon) else Icone.mostra(sceltaIcona, e.packageName, e.activityName)
            }
            sceltaManiglia.setOnTouchListener { _, m ->
                if (m.actionMasked == MotionEvent.ACTION_DOWN) trascina.startDrag(posto)
                false
            }
            azione(this, R.id.sposta_su, R.string.sposta_su, voce, -1)
            azione(this, R.id.sposta_giu, R.string.sposta_giu, voce, 1)
        }

        private fun azione(r: OrtixSceltaBinding, id: Int, nome: Int, voce: Voce, passo: Int) = ViewCompat.replaceAccessibilityAction(
            r.root, AccessibilityActionCompat(id, getString(nome)), getString(nome)
        ) { _, _ ->
            Preferiti.cambia(this@PreferitiActivity) { tutti ->
                val ordine = Disposizione.voci(tutti).map { it.id }.toMutableList()
                val da = ordine.indexOf(voce.id)
                if (da + passo in ordine.indices) ordine.add(da + passo, ordine.removeAt(da))
                Disposizione.riordina(tutti, ordine)
            }
            true
        }
    }

    private inner class Trascina : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
        override fun isLongPressDragEnabled() = false

        override fun canDropOver(r: RecyclerView, da: RecyclerView.ViewHolder, a: RecyclerView.ViewHolder) =
            adattatore.righe.getOrNull(a.bindingAdapterPosition) is Scelta.NellaHome

        override fun onMove(r: RecyclerView, da: RecyclerView.ViewHolder, a: RecyclerView.ViewHolder): Boolean {
            val i = da.bindingAdapterPosition
            val j = a.bindingAdapterPosition
            adattatore.righe = adattatore.righe.toMutableList().apply { add(j, removeAt(i)) }
            adattatore.notifyItemMoved(i, j)
            return true
        }

        override fun onSwiped(v: RecyclerView.ViewHolder, direzione: Int) = Unit

        override fun clearView(r: RecyclerView, posto: RecyclerView.ViewHolder) {
            super.clearView(r, posto)
            val ordine = adattatore.righe.filterIsInstance<Scelta.NellaHome>().map { it.voce.id }
            Preferiti.cambia(this@PreferitiActivity) { Disposizione.riordina(it, ordine) }
        }
    }
}
