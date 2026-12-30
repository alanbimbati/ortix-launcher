package it.ortix.launcher.home

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import it.ortix.launcher.impostazioni
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.fossify.home.R
import org.fossify.home.activities.SimpleActivity
import org.fossify.home.databinding.OrtixPreferitiBinding
import org.fossify.home.databinding.OrtixSceltaBinding

/**
 * Più app in una cartella con un colpo solo: in alto le cartelle consigliate, sotto tutte le app.
 * Con [CARTELLA] cambia le app di una cartella che c'è già.
 */
class CartellaActivity : SimpleActivity() {
    private val v by viewBinding(OrtixPreferitiBinding::inflate)
    private val adattatore = Adattatore()
    private val cambiato: () -> Unit = { adattatore.componi() }
    private val cartella by lazy { intent.getLongExtra(CARTELLA, 0).takeIf { it > 0 } }

    /** Le `App.chiave` segnate, nell'ordine in cui sono state toccate. */
    private val scelte = LinkedHashSet<String>()
    /** Il consiglio toccato per ultimo, con le sue app: il nome vale finché restano tutte segnate. */
    private var proposta: Pair<Categoria, Set<String>>? = null
    private var lette = false

    /** Si arriva da «Seleziona» su un'app o da una proposta: fatta la cartella si torna indietro. */
    private val daSelezione by lazy { intent.getLongExtra(ELEMENTO, 0) > 0 || intent.hasExtra(APP) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(v.root)
        setupEdgeToEdge(padBottomSystem = listOf(v.root))
        v.preferitiToolbar.setTitle(
            when {
                cartella != null -> R.string.scegli_app
                daSelezione -> R.string.seleziona_titolo
                else -> R.string.nuova_cartella
            }
        )
        v.preferitiAltri.isVisible = cartella == null
        v.preferitiAggiungi.setOnClickListener { aggiungi() }
        v.preferitiAnnulla.setOnClickListener { finish() }
        v.preferitiRighe.adapter = adattatore
        v.preferitiRighe.itemAnimator = null
        v.preferitiFatto.setOnClickListener { conferma() }
        v.preferitiAlfabeto.suLettera = { l ->
            val posto = adattatore.righe.indexOfFirst { it is Riga.DaElenco && Alfabeto.lettera(it.app.nome) == l }
            if (posto >= 0) (v.preferitiRighe.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(posto, 0)
        }
        savedInstanceState?.getStringArrayList(SCELTE)?.let {
            scelte += it
            lette = true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (lette) outState.putStringArrayList(SCELTE, ArrayList(scelte))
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
        pulsante()
    }

    override fun onStop() {
        super.onStop()
        Preferiti.ascoltatori.remove(cambiato)
        AppInstallate.ascoltatori.remove(cambiato)
    }

    private fun pulsante() = with(v.preferitiFatto) {
        val colore = getProperPrimaryColor()
        text = when {
            cartella != null -> getString(R.string.fatto)
            scelte.isEmpty() -> getString(R.string.crea_cartella)
            else -> resources.getQuantityString(R.plurals.crea_cartella_con, scelte.size, scelte.size)
        }
        isEnabled = scelte.isNotEmpty()
        alpha = if (isEnabled) 1f else SPENTO
        backgroundTintList = ColorStateList.valueOf(colore)
        setTextColor(colore.getContrastColor())
        val testo = getProperTextColor()
        v.preferitiAggiungi.isEnabled = scelte.isNotEmpty() && cartelle().isNotEmpty()
        v.preferitiAggiungi.alpha = if (v.preferitiAggiungi.isEnabled) 1f else SPENTO
        v.preferitiAggiungi.setTextColor(testo)
        v.preferitiAnnulla.setTextColor(testo)
    }

    private fun cartelle() = Disposizione.voci(Preferiti.elementi.orEmpty()).filter { it.cartella }

    private fun segnate(): List<App> {
        val tutte = AppInstallate.presenti?.app.orEmpty().associateBy { it.chiave }
        return scelte.mapNotNull { tutte[it] }
    }

    /** Le app segnate entrano in una cartella che c'è già, accanto a quelle che ha. */
    private fun aggiungi() {
        val app = segnate()
        val cartelle = cartelle()
        if (app.isEmpty() || cartelle.isEmpty()) return
        val voci = ArrayList(cartelle.mapIndexed { i, c -> RadioItem(i, c.elemento.title) })
        RadioGroupDialog(this, voci, titleId = R.string.aggiungi_a_cartella) {
            val c = cartelle[it as Int]
            Preferiti.cambia(this) { tutti -> Suggerite.aggiungi(tutti, c.id, app) }
            toast(getString(R.string.aggiunte_a, c.elemento.title))
            fatta()
        }
    }

    private fun fatta() {
        if (daSelezione) return finish()
        scelte.clear()
        proposta = null
        adattatore.componi()
        v.preferitiRighe.scrollToPosition(0)
    }

    private fun nome(c: Categoria) = nomeCartella(c)

    private fun conferma() {
        val app = segnate()
        if (app.isEmpty()) return
        val id = cartella
        if (id != null) {
            val titolo = Preferiti.elementi.orEmpty().firstOrNull { it.id == id }?.title.orEmpty()
            Preferiti.cambia(this) { Disposizione.cartella(it, id, titolo, app) }
            return finish()
        }
        chiediNome(R.string.nome_cartella, nomeProposto(app)) { nome ->
            Preferiti.cambia(this) { Disposizione.cartella(it, null, nome, app) }
            toast(getString(R.string.cartella_creata, nome))
            fatta()
        }
    }

    /**
     * Il nome già scritto nella domanda, che si può cambiare: quello del consiglio toccato, quello con cui si
     * arriva da «Cartelle suggerite», oppure la categoria che le app segnate hanno tutte in comune.
     */
    private fun nomeProposto(app: List<App>): String {
        proposta?.takeIf { scelte.containsAll(it.second) }?.let { return nome(it.first) }
        intent.getStringExtra(NOME)?.takeIf { arrivate.isNotEmpty() && scelte.containsAll(arrivate) }?.let { return it }
        val categorie = AppInstallate.presenti?.categorie.orEmpty()
        return Categorie.comune(app.map { categorie[it.chiave] })?.let(::nome).orEmpty()
    }

    /** Le app con cui si è arrivati da una proposta. */
    private val arrivate by lazy { intent.getStringArrayListExtra(APP).orEmpty().toSet() }

    private sealed interface Riga {
        data class Testo(val testo: String, val titolo: Boolean) : Riga
        data class Consigliata(val consiglio: Consiglio) : Riga
        data class DaElenco(val app: App, val dove: String?) : Riga
    }

    private class Posto(val r: OrtixSceltaBinding) : RecyclerView.ViewHolder(r.root)

    private inner class Adattatore : RecyclerView.Adapter<Posto>() {
        var righe = emptyList<Riga>()

        @SuppressLint("NotifyDataSetChanged")
        fun componi() {
            val elementi = Preferiti.elementi ?: return
            val presenti = AppInstallate.presenti ?: return
            val app = presenti.app
            leggi(elementi, app)
            val consigli = if (cartella != null) emptyList() else
                Categorie.consigli(app, { presenti.categorie[it.chiave] }) { Disposizione.insieme(elementi, it) }
            val cartelle = elementi.associateBy { it.id }
            righe = buildList {
                add(Riga.Testo(getString(if (cartella == null) R.string.cartella_spiega else R.string.scegli_app_spiega), titolo = false))
                if (consigli.isNotEmpty()) add(Riga.Testo(getString(R.string.cartelle_consigliate), titolo = true))
                consigli.forEach { add(Riga.Consigliata(it)) }
                add(Riga.Testo(getString(R.string.tutte_le_app), titolo = true))
                app.forEach { a ->
                    val dentro = Disposizione.cerca(elementi, a)?.parentId?.takeIf { it != cartella }
                    add(Riga.DaElenco(a, dentro?.let { cartelle[it]?.title }))
                }
            }
            v.preferitiAlfabeto.lettere = app.map { Alfabeto.lettera(it.nome) }.distinct()
            // un'app disinstallata intanto non resta segnata
            scelte.retainAll(app.map { it.chiave }.toSet())
            notifyDataSetChanged()
            pulsante()
        }

        /** Una volta sola: l'app da cui si arriva, oppure quelle già nella cartella da cambiare. */
        private fun leggi(elementi: List<org.fossify.home.models.HomeScreenGridItem>, app: List<App>) {
            if (lette) return
            lette = true
            val da = intent.getLongExtra(ELEMENTO, 0)
            scelte += app.filter { da > 0 && Disposizione.cerca(elementi, it)?.id == da }.map { it.chiave }
            scelte += app.map { it.chiave }.filter { it in arrivate }
            val id = cartella ?: return
            scelte += app.filter { Disposizione.cerca(elementi, it)?.parentId == id }.map { it.chiave }
        }

        override fun getItemCount() = righe.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Posto(OrtixSceltaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Posto, position: Int) = with(holder.r) {
            val r = righe[position]
            val colore = getProperTextColor()
            val titolo = r is Riga.Testo && r.titolo
            sceltaNome.setTextColor(colore)
            sceltaIcona.isVisible = r !is Riga.Testo
            sceltaSegno.isVisible = r !is Riga.Testo
            sceltaManiglia.isVisible = false
            sceltaIcona.imageTintList = null
            sceltaIcona.tag = null
            sceltaNome.textSize = if (titolo) 14f else 16f
            sceltaNome.typeface = if (titolo) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            root.setOnClickListener(null)
            root.isClickable = false
            ViewCompat.setAccessibilityHeading(root, titolo)
            ViewCompat.setStateDescription(root, null)
            when (r) {
                is Riga.Testo -> {
                    sceltaNome.text = r.testo
                }
                is Riga.Consigliata -> {
                    val sue = r.consiglio.app
                    val tutte = sue.all { it.chiave in scelte }
                    sceltaNome.text = dueRighe(
                        resources.getQuantityString(R.plurals.cartella_con, sue.size, nome(r.consiglio.categoria), sue.size),
                        sue.joinToString(", ") { it.nome },
                    )
                    sceltaIcona.setImageResource(org.fossify.commons.R.drawable.ic_folder_vector)
                    sceltaIcona.imageTintList = ColorStateList.valueOf(colore)
                    segna(this, tutte)
                    root.setOnClickListener {
                        val chiavi = sue.map { it.chiave }.toSet()
                        if (tutte) scelte -= chiavi else scelte += chiavi
                        proposta = if (tutte) null else r.consiglio.categoria to chiavi
                        ridisegna()
                    }
                }
                is Riga.DaElenco -> {
                    val segnata = r.app.chiave in scelte
                    sceltaNome.text = if (r.dove == null) r.app.nome else dueRighe(r.app.nome, getString(R.string.nella_cartella, r.dove))
                    Icone.mostra(sceltaIcona, r.app.pacchetto, r.app.attivita)
                    segna(this, segnata)
                    root.setOnClickListener {
                        if (segnata) scelte -= r.app.chiave else scelte += r.app.chiave
                        ridisegna()
                    }
                }
            }
        }

        private fun segna(r: OrtixSceltaBinding, segnata: Boolean) {
            r.sceltaSegno.isChecked = segnata
            ViewCompat.setStateDescription(r.root, getString(if (segnata) R.string.segnata else R.string.non_segnata))
        }

        @SuppressLint("NotifyDataSetChanged")
        private fun ridisegna() {
            notifyDataSetChanged()
            pulsante()
        }

        private fun dueRighe(sopra: String, sotto: String) = SpannableString("$sopra\n$sotto").apply {
            setSpan(RelativeSizeSpan(PICCOLO), sopra.length + 1, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    companion object {
        private const val CARTELLA = "cartella"
        private const val ELEMENTO = "elemento"
        private const val SCELTE = "scelte"
        private const val APP = "app"
        private const val NOME = "nome"
        private const val PICCOLO = 0.8f
        private const val SPENTO = 0.4f

        /** [elemento]: il preferito da cui si parte, già segnato. */
        fun nuova(a: Activity, elemento: Long = 0) =
            a.startActivity(Intent(a, CartellaActivity::class.java).putExtra(ELEMENTO, elemento))

        /** Da «Seleziona» su un'app dell'elenco: [chiave] è già segnata e si toccano le altre. */
        fun seleziona(a: Activity, chiave: String) =
            a.startActivity(Intent(a, CartellaActivity::class.java).putStringArrayListExtra(APP, arrayListOf(chiave)))

        /** Una proposta da cambiare: le sue app già segnate e il suo nome già scritto. */
        fun proposta(a: Activity, nome: String, chiavi: List<String>) =
            a.startActivity(Intent(a, CartellaActivity::class.java).putStringArrayListExtra(APP, ArrayList(chiavi)).putExtra(NOME, nome))

        fun cambia(a: Activity, cartella: Long) =
            a.startActivity(Intent(a, CartellaActivity::class.java).putExtra(CARTELLA, cartella))
    }
}
