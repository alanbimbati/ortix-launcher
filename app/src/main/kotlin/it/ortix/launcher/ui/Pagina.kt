package it.ortix.launcher.ui

import android.graphics.drawable.Drawable
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.home.activities.SimpleActivity
import org.fossify.home.databinding.OrtixPaginaBinding
import org.fossify.home.databinding.OrtixRigaBinding

data class Riga(
    val titolo: CharSequence,
    val testo: CharSequence = "",
    val icona: Drawable? = null,
    val sezione: Boolean = false,
    val acceso: Boolean? = null,
    val pulsante: CharSequence = "",
    val suPulsante: (() -> Unit)? = null,
    val tocco: (() -> Unit)? = null,
)

/** Una pagina fatta di righe: chi la estende dice solo quali. */
abstract class PaginaActivity : SimpleActivity() {
    protected val vista by viewBinding(OrtixPaginaBinding::inflate)
    private val adattatore = Adattatore()

    abstract val titoloPagina: Int

    /** Chiamata fuori dal filo dell'interfaccia: può leggere icone, file e database. */
    abstract fun righe(): List<Riga>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(vista.root)
        setupEdgeToEdge(padBottomSystem = listOf(vista.paginaRighe))
        setupMaterialScrollListener(vista.paginaRighe, vista.paginaBarra)
        vista.paginaRighe.adapter = adattatore
        vista.paginaRighe.itemAnimator = null
    }

    override fun onResume() {
        super.onResume()
        vista.paginaToolbar.setTitle(titoloPagina)
        setupTopAppBar(vista.paginaBarra, NavigationIcon.Arrow)
        aggiorna()
    }

    fun aggiorna() = ensureBackgroundThread {
        val nuove = righe()
        runOnUiThread { adattatore.mostra(nuove) }
    }

    private inner class Adattatore : RecyclerView.Adapter<Adattatore.Posto>() {
        private var righe = emptyList<Riga>()

        inner class Posto(val v: OrtixRigaBinding) : RecyclerView.ViewHolder(v.root)

        @Suppress("NotifyDataSetChanged")
        fun mostra(nuove: List<Riga>) {
            righe = nuove
            notifyDataSetChanged()
        }

        override fun getItemCount() = righe.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Posto(OrtixRigaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Posto, position: Int) = with(holder.v) {
            val r = righe[position]
            val colore = getProperTextColor()
            val principale = getProperPrimaryColor()
            rigaTitolo.text = r.titolo
            rigaTitolo.isVisible = r.titolo.isNotEmpty()
            rigaTitolo.setTextColor(colore)
            rigaTitolo.typeface = if (r.sezione) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            rigaTitolo.textSize = if (r.sezione) 14f else 16f
            rigaTesto.text = r.testo
            rigaTesto.isVisible = r.testo.isNotEmpty()
            rigaTesto.setTextColor(colore)
            rigaTesto.alpha = 0.8f
            rigaIcona.isVisible = r.icona != null
            rigaIcona.setImageDrawable(r.icona)
            rigaInterruttore.isVisible = r.acceso != null
            rigaInterruttore.isChecked = r.acceso == true
            rigaPulsante.isVisible = r.pulsante.isNotEmpty()
            rigaPulsante.text = r.pulsante
            rigaPulsante.setTextColor(principale)
            rigaPulsante.setOnClickListener { r.suPulsante?.invoke() }
            root.setOnClickListener { r.tocco?.invoke() }
            root.isClickable = r.tocco != null
        }
    }
}
