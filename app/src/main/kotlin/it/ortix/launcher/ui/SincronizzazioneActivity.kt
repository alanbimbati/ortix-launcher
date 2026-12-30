package it.ortix.launcher.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import it.ortix.centro.CentroOrtix
import it.ortix.centro.CentroOrtix.Codici
import it.ortix.launcher.copia.CartellaOrtix
import it.ortix.launcher.copia.CopiaTrovata
import it.ortix.launcher.copia.Esito
import it.ortix.launcher.copia.Raccolta
import it.ortix.launcher.copia.Trasferimento
import it.ortix.launcher.impostazioni
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.home.R
import java.text.DateFormat
import java.util.Date

/** La cartella che Ortix dà al launcher: stato, copia di questo telefono e copie arrivate dagli altri. */
class SincronizzazioneActivity : PaginaActivity() {
    override val titoloPagina = R.string.sincronizzazione

    private val centro by lazy { CentroOrtix(this) }
    private var osservatore: Any? = null
    private var davanti = false

    /** Una richiesta a Ortix non è partita: lo si dice finché la pagina resta aperta. */
    @Volatile
    private var nonAperto = false

    override fun onResume() {
        super.onResume()
        davanti = true
        ensureBackgroundThread {
            val nuovo = centro.osserva { aggiorna() }
            runOnUiThread {
                // un osservatore solo, e nessuno se nel frattempo la pagina è andata dietro
                if (davanti && osservatore == null) osservatore = nuovo else centro.smetti(nuovo)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        davanti = false
        centro.smetti(osservatore)
        osservatore = null
    }

    override fun righe(): List<Riga> = buildList {
        add(Riga(getString(R.string.sincronizzazione), sezione = true))
        if (!CartellaOrtix.installato(this@SincronizzazioneActivity)) {
            add(Riga("", getString(R.string.sinc_serve_ortix)))
            return@buildList
        }
        val apri = getString(R.string.sinc_apri_ortix)
        val stato = if (centro.contratto() == 0) null else centro.stato().takeIf { it.disponibile }
        if (stato == null) {
            add(Riga("", getString(R.string.sinc_non_risponde), pulsante = apri, suPulsante = { apriOrtix() }))
            return@buildList
        }
        // l'invito in cima alle impostazioni ha fatto il suo solo se qui la proposta si è vista davvero
        impostazioni.sincronizzazioneVista = true
        if (nonAperto) add(Riga("", getString(R.string.sinc_non_aperto), pulsante = apri, suPulsante = { apriOrtix() }))
        val titolo = getString(titolo(stato.codice))
        // Ortix 0.9.0 manda come spiegazione le parole del titolo, sempre in italiano: non si ripetono
        add(Riga(titolo, stato.spiegazione.takeIf { it != titolo && it != TITOLO_NON_COLLEGATA }.orEmpty()))
        if (!stato.assegnata) {
            add(
                Riga(
                    getString(R.string.sinc_usa_cartella), getString(R.string.sinc_usa_cartella_testo),
                    pulsante = getString(R.string.sinc_usa), suPulsante = { chiedi { centro.richiediCartella(this@SincronizzazioneActivity, null) } }
                )
            )
            return@buildList
        }
        val i = impostazioni
        i.cartellaUsata = true
        val deposito = CartellaOrtix.deposito(this@SincronizzazioneActivity, centro, stato)
        val percorso = stato.percorso.orEmpty().replace(Regex("^/storage/emulated/\\d+/"), "")
        if (deposito == null) {
            add(
                Riga(
                    percorso, getString(R.string.sinc_serve_accesso),
                    pulsante = getString(R.string.scegli), suPulsante = { runCatching { scegli.launch(centro.scelta(stato)) } }
                )
            )
        } else {
            val esito = CartellaOrtix.salva(this@SincronizzazioneActivity, dove = deposito)
            val copia = when {
                esito == Esito.FALLITA -> getString(R.string.sinc_copia_fallita)
                i.copiaIl > 0 -> getString(R.string.sinc_copia_il, quando(i.copiaIl))
                else -> ""
            }
            add(Riga(percorso, copia, pulsante = getString(R.string.sinc_salva), suPulsante = { salvaAdesso() }))
        }
        add(Riga(getString(R.string.sinc_condividi), getString(R.string.sinc_condividi_testo), tocco = {
            chiedi { centro.richiediCondivisione(this@SincronizzazioneActivity) }
        }))
        if (stato.codice != Codici.NON_COLLEGATA) add(Riga(getString(R.string.sinc_smetti), tocco = {
            chiedi { centro.richiediRevoca(this@SincronizzazioneActivity) }
        }))
        centro.dispositivi().forEach {
            val come = when {
                it.aggiornato -> R.string.sinc_allineato
                it.collegato -> R.string.sinc_collegato
                else -> R.string.sinc_scollegato
            }
            add(Riga(it.nome, getString(come)))
        }
        if (stato.conflitti > 0) add(
            Riga(
                resources.getQuantityString(R.plurals.sinc_conflitti, stato.conflitti, stato.conflitti),
                centro.conflitti().joinToString("\n") { "${it.copia} → ${it.originale}" }
            )
        )
        add(Riga("", getString(R.string.sinc_non_sicurezza)))

        add(Riga(getString(R.string.sinc_copie), sezione = true))
        val altre = deposito?.let { Raccolta.altre(it, CartellaOrtix.mioNome(this@SincronizzazioneActivity)) }.orEmpty()
        if (altre.isEmpty()) add(Riga("", getString(R.string.sinc_nessuna_copia)))
        altre.forEach { c ->
            val nome = c.contenuto.dispositivo.ifEmpty { c.nome }
            val data = if (c.contenuto.salvata > 0) getString(R.string.sinc_salvata_il, quando(c.contenuto.salvata)) else c.nome
            add(Riga(nome, data, pulsante = getString(R.string.ripristina), suPulsante = { ripristina(c) }))
        }
        if (altre.isNotEmpty()) i.copieViste = altre.map { it.chiave }.toSet()
    }

    private fun titolo(codice: String) = when (codice) {
        Codici.NON_ASSEGNATA -> R.string.sinc_non_assegnata
        Codici.NON_COLLEGATA -> R.string.sinc_non_collegata
        Codici.COLLEGATA -> R.string.sinc_collegata
        Codici.IN_CORSO -> R.string.sinc_in_corso
        Codici.AGGIORNATA -> R.string.sinc_aggiornata
        Codici.SPENTO -> R.string.sinc_spento
        Codici.ATTESA -> R.string.sinc_attesa
        Codici.ERRORE -> R.string.sinc_errore
        Codici.IGNORATA -> R.string.sinc_ignorata
        else -> R.string.sinc_sconosciuto
    }

    private fun quando(ms: Long) = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))

    /** Le richieste parlano con Ortix: fuori dal filo dell'interfaccia. */
    private fun chiedi(richiesta: () -> Boolean) = ensureBackgroundThread {
        nonAperto = !richiesta()
        if (nonAperto) aggiorna()
    }

    private fun apriOrtix() {
        nonAperto = false
        runCatching { startActivity(packageManager.getLaunchIntentForPackage(CentroOrtix.PACCHETTO)!!) }
            .onFailure { toast(R.string.sinc_non_aperto) }
    }

    private fun salvaAdesso() = ensureBackgroundThread {
        val esito = CartellaOrtix.salva(this, comunque = true)
        toast(if (esito == Esito.SCRITTA) R.string.copia_salvata else R.string.copia_non_salvata)
        aggiorna()
    }

    /** Mai da soli: prima si dice che cosa cambia, poi si aspetta il sì. */
    private fun ripristina(c: CopiaTrovata) = ensureBackgroundThread {
        val pronto = Trasferimento.prepara(this, c.contenuto)
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            val domanda = getString(
                R.string.ripristina_conferma, pronto.elementi.size, pronto.widgetSaltati, pronto.appMancanti, pronto.collegamentiSaltati
            )
            ConfirmationDialog(this, domanda, positive = R.string.ripristina) {
                ensureBackgroundThread {
                    Trasferimento.ripristina(this, c.contenuto, pronto)
                    toast(R.string.sinc_ripristinata)
                    aggiorna()
                }
            }
        }
    }

    private val scegli = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data
        if (r.resultCode == Activity.RESULT_OK && uri != null) ensureBackgroundThread {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                impostazioni.cartellaScelta = uri.toString()
                impostazioni.percorsoScelta = centro.stato().percorso.orEmpty()
            }
            aggiorna()
        }
    }

    private companion object {
        const val TITOLO_NON_COLLEGATA = "Non collegata"
    }
}
