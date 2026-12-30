package it.ortix.launcher.home

import it.ortix.launcher.impostazioni
import it.ortix.launcher.ui.PaginaActivity
import it.ortix.launcher.ui.Riga
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem
import org.fossify.home.R
import org.fossify.commons.R as C

/**
 * «Cartelle suggerite»: il launcher propone, la persona decide. Ogni proposta si accetta, si cambia o si
 * scarta; niente nasce senza un tocco e le cartelle che ci sono già restano come sono.
 */
class SuggeriteActivity : PaginaActivity() {
    override val titoloPagina = R.string.cartelle_suggerite
    private val cambiato: () -> Unit = { aggiorna() }

    override fun onStart() {
        super.onStart()
        Preferiti.ascoltatori.add(cambiato)
        AppInstallate.ascoltatori.add(cambiato)
        Preferiti.carica(this)
        AppInstallate.ricarica(this)
    }

    override fun onStop() {
        super.onStop()
        Preferiti.ascoltatori.remove(cambiato)
        AppInstallate.ascoltatori.remove(cambiato)
    }

    override fun righe(): List<Riga> {
        val scartate = impostazioni.cartelleScartate
        val proposte = proposteCartelle(scartate) ?: return emptyList()
        val icona = resources.getColoredDrawableWithColor(C.drawable.ic_folder_outline_vector, getProperTextColor())
        return buildList {
            add(Riga("", getString(if (proposte.isEmpty()) R.string.cartelle_suggerite_niente else R.string.cartelle_suggerite_spiega)))
            proposte.forEach { p ->
                val titolo = resources.getQuantityString(R.plurals.cartella_con, p.app.size, p.nome, p.app.size)
                val gia = if (p.cartella != null) getString(R.string.suggerita_gia, p.nome) + "\n" else ""
                add(
                    Riga(
                        titolo,
                        gia + p.app.joinToString(", ") { it.nome } + "\n" + getString(R.string.suggerita_tocca),
                        icona = icona,
                        pulsante = getString(if (p.cartella == null) R.string.suggerita_crea else R.string.suggerita_aggiungi),
                        suPulsante = { accetta(p) },
                        tocco = { scegli(p) },
                    )
                )
            }
            if (scartate.isNotEmpty()) add(
                Riga(getString(R.string.suggerite_scartate), getString(R.string.suggerite_scartate_testo), tocco = {
                    impostazioni.cartelleScartate = emptySet()
                    aggiorna()
                })
            )
            add(Riga(getString(R.string.nuova_cartella), getString(R.string.nuova_cartella_testo), tocco = { CartellaActivity.nuova(this@SuggeriteActivity) }))
        }
    }

    private fun scegli(p: Proposta) {
        val voci = arrayListOf(
            RadioItem(0, getString(if (p.cartella == null) R.string.crea_cartella else R.string.suggerita_aggiungi_a, p.nome)),
            RadioItem(1, getString(R.string.suggerita_cambia)),
            RadioItem(2, getString(R.string.suggerita_scarta)),
        )
        RadioGroupDialog(this, voci, titleId = R.string.cartelle_suggerite) {
            when (it as Int) {
                0 -> accetta(p)
                1 -> CartellaActivity.proposta(this, p.nome, p.app.map { a -> a.chiave })
                else -> {
                    impostazioni.cartelleScartate += p.categoria.name
                    aggiorna()
                }
            }
        }
    }

    /** Il tocco su «Crea» è la conferma; per entrare in una cartella che c'è già si chiede una volta in più. */
    private fun accetta(p: Proposta) {
        val id = p.cartella
        if (id == null) {
            Preferiti.cambia(this) { Disposizione.cartella(it, null, p.nome, p.app) }
            return toast(getString(R.string.cartella_creata, p.nome))
        }
        val domanda = resources.getQuantityString(R.plurals.suggerita_aggiungi_domanda, p.app.size, p.app.size, p.nome)
        ConfirmationDialog(this, domanda, positive = R.string.suggerita_aggiungi) {
            Preferiti.cambia(this) { Suggerite.aggiungi(it, id, p.app) }
            toast(getString(R.string.aggiunte_a, p.nome))
        }
    }
}
