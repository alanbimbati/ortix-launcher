package org.fossify.home.activities

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import it.ortix.launcher.Impostazioni
import it.ortix.launcher.copia.CartellaOrtix
import it.ortix.launcher.copia.Copia
import it.ortix.launcher.copia.Trasferimento
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.Carattere
import it.ortix.launcher.home.Eventi
import it.ortix.launcher.home.Icone
import it.ortix.launcher.home.CartellaActivity
import it.ortix.launcher.home.SuggeriteActivity
import it.ortix.launcher.home.PreferitiActivity
import it.ortix.launcher.home.WidgetActivity
import it.ortix.launcher.home.apri
import it.ortix.launcher.home.durata
import it.ortix.launcher.icone.PacchettoIcone
import it.ortix.launcher.impostazioni
import it.ortix.launcher.notifiche.ServizioNotifiche
import it.ortix.launcher.notifiche.Stato
import it.ortix.launcher.ui.chiediAccessoNotifiche
import it.ortix.launcher.ui.AppOrtixActivity
import it.ortix.launcher.ui.FiltroActivity
import it.ortix.launcher.ui.GestiActivity
import it.ortix.launcher.ui.InformazioniActivity
import it.ortix.launcher.ui.NascosteActivity
import it.ortix.launcher.ui.PaginaActivity
import it.ortix.launcher.ui.Riga
import it.ortix.launcher.ui.SincronizzazioneActivity
import org.fossify.commons.R as C
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.commons.models.RadioItem
import org.fossify.home.R
import org.fossify.home.extensions.isDefaultLauncher
import java.util.Locale

/** Resta con il nome della base: Android la apre da «Informazioni app». */
class SettingsActivity : PaginaActivity() {
    override val titoloPagina = R.string.launcher_settings

    override fun righe(): List<Riga> = buildList {
        val i = impostazioni
        fun titolo(nome: Int) = add(Riga(getString(nome), sezione = true))
        fun pagina(nome: Int, spiega: Int, dove: Class<*>) =
            add(Riga(getString(nome), if (spiega == 0) "" else getString(spiega), tocco = { startActivity(Intent(this@SettingsActivity, dove)) }))
        fun acceso(nome: Int, spiega: Int, valore: Boolean, cambia: (Boolean) -> Unit) = add(
            Riga(getString(nome), if (spiega == 0) "" else getString(spiega), acceso = valore, tocco = {
                cambia(!valore)
                aggiorna()
            })
        )

        fun scelta(nome: Int, voci: List<String>, attuale: Int, su: (Int) -> Unit) = add(
            Riga(getString(nome), voci.getOrElse(attuale) { "" }, tocco = {
                RadioGroupDialog(this@SettingsActivity, ArrayList(voci.mapIndexed { n, v -> RadioItem(n, v) }), attuale) {
                    su(it as Int)
                    aggiorna()
                }
            })
        )

        // il filtro acceso ma senza accesso non sta facendo niente: va detto in cima
        val filtro = ServizioNotifiche.stato(this@SettingsActivity)
        if (filtro == Stato.SENZA_ACCESSO) add(
            Riga(
                getString(R.string.filtro_fermo), getString(R.string.filtro_fermo_accesso),
                pulsante = getString(R.string.consenti), suPulsante = { chiediAccessoNotifiche() }
            )
        )
        // qui i passi sono due: si spiegano nella pagina del filtro
        if (filtro == Stato.RISTRETTO) add(
            Riga(
                getString(R.string.filtro_fermo), getString(R.string.filtro_fermo_ristretto_breve),
                pulsante = getString(R.string.vedi), suPulsante = { startActivity(Intent(this@SettingsActivity, FiltroActivity::class.java)) }
            )
        )
        // la cartella di Ortix: si propone una volta, e si dice quando arriva la disposizione di un altro telefono
        val vediCartella = { startActivity(Intent(this@SettingsActivity, SincronizzazioneActivity::class.java)) }
        when (val avviso = CartellaOrtix.avviso(this@SettingsActivity)) {
            is CartellaOrtix.Avviso.Proponi -> add(
                Riga(getString(R.string.sinc_proposta), getString(R.string.sinc_proposta_testo), pulsante = getString(R.string.vedi), suPulsante = vediCartella)
            )
            is CartellaOrtix.Avviso.Arrivata -> add(
                Riga(
                    getString(R.string.sinc_arrivata, avviso.dispositivo.ifEmpty { getString(R.string.sinc_altro_telefono) }),
                    getString(R.string.sinc_arrivata_testo), pulsante = getString(R.string.vedi), suPulsante = vediCartella
                )
            )
            else -> Unit
        }
        // ORTIX-103: in alto quello che si usa spesso o serve al primo avvio, sotto il resto.
        titolo(R.string.principale)
        if (!isDefaultLauncher()) add(
            Riga(
                getString(R.string.usa_come_home), getString(R.string.usa_come_home_testo),
                pulsante = getString(R.string.scegli), suPulsante = { apri(Intent(Settings.ACTION_HOME_SETTINGS)) }
            )
        )
        pagina(R.string.scegli_preferiti, R.string.scegli_preferiti_testo, PreferitiActivity::class.java)
        pagina(R.string.nuova_cartella, R.string.nuova_cartella_testo, CartellaActivity::class.java)
        pagina(R.string.cartelle_suggerite, R.string.cartelle_suggerite_testo, SuggeriteActivity::class.java)
        acceso(R.string.ortix_nei_nomi, R.string.ortix_nei_nomi_testo, i.ortixNeiNomi) {
            i.ortixNeiNomi = it
            AppInstallate.ricarica(this@SettingsActivity, comunque = true)
        }
        pagina(R.string.gesti, 0, GestiActivity::class.java)
        pagina(R.string.widget_in_alto, 0, WidgetActivity::class.java)
        add(
            Riga(
                getString(R.string.filtro_titolo),
                getString(
                    when (filtro) {
                        Stato.SPENTO -> R.string.stato_spento
                        Stato.SENZA_ACCESSO -> R.string.filtro_fermo_accesso
                        Stato.RISTRETTO -> R.string.filtro_fermo_ristretto_breve
                        else -> R.string.stato_acceso
                    }
                ),
                tocco = { startActivity(Intent(this@SettingsActivity, FiltroActivity::class.java)) }
            )
        )
        scelta(R.string.icone_misura, MISURE.map(::getString), Impostazioni.ICONE.indexOf(i.icona)) {
            i.icona = Impostazioni.ICONE[it]
            rifaiIcone()
        }
        val suo = if (i.carattere == Carattere.FILE) R.string.carattere_tuo else null
        val nome = suo ?: Carattere.FAMIGLIE.firstOrNull { it.first == i.carattere }?.second ?: R.string.carattere_sistema
        add(Riga(getString(R.string.carattere), getString(nome), tocco = ::scegliCarattere))
        acceso(R.string.sfondo_coperto, R.string.sfondo_coperto_testo, i.sfondoCoperto) { i.sfondoCoperto = it }
        add(Riga(getString(C.string.customize_colors), tocco = ::startCustomizationActivity))
        if (isTiramisuPlus()) {
            add(Riga(getString(C.string.language), Locale.getDefault().displayLanguage, tocco = { launchChangeAppLanguageIntent() }))
        }
        pagina(R.string.app_ortix, R.string.app_ortix_testo, AppOrtixActivity::class.java)

        titolo(R.string.avanzate)
        acceso(R.string.nomi_home, R.string.nomi_home_testo, i.nomiNellaHome) { i.nomiNellaHome = it }
        acceso(R.string.nomi_elenco, R.string.nomi_elenco_testo, i.nomiNellElenco) { i.nomiNellElenco = it }
        scelta(R.string.alfabeto, LATI.map(::getString), if (!i.alfabeto) 2 else if (i.alfabetoASinistra) 1 else 0) {
            i.alfabeto = it != 2
            if (it != 2) i.alfabetoASinistra = it == 1
        }
        if (i.alfabeto) acceso(R.string.vibrazione, R.string.vibrazione_testo, i.vibrazione) { i.vibrazione = it }
        scelta(R.string.orologio_altezza, OROLOGIO.map { getString(it.second) }, OROLOGIO.indexOfFirst { it.first == i.altezzaOrologio }) {
            i.altezzaOrologio = OROLOGIO[it].first
        }
        acceso(R.string.musica, R.string.musica_testo, i.musica) { i.musica = it }
        val eventi = i.eventi && Eventi.concesso(this@SettingsActivity)
        acceso(R.string.eventi, R.string.eventi_testo, eventi) {
            i.eventi = it
            if (it && !Eventi.concesso(this@SettingsActivity)) chiediCalendario.launch(Manifest.permission.READ_CALENDAR)
        }
        if (eventi) scelta(R.string.eventi_anticipo, ANTICIPI.map { durata(this@SettingsActivity, it) }, ANTICIPI.indexOf(i.anticipoEventi)) {
            i.anticipoEventi = ANTICIPI[it]
        }
        val pacchetti = PacchettoIcone.disponibili(this@SettingsActivity)
        val scelto = pacchetti.firstOrNull { it.first == i.pacchettoIcone }?.second ?: getString(R.string.icone_sistema)
        add(Riga(getString(R.string.pacchetto_icone), scelto, tocco = { scegliIcone(pacchetti) }))
        if (i.pacchettoIcone.isEmpty()) acceso(R.string.icone_tonde, R.string.icone_tonde_testo, i.iconeTonde) {
            i.iconeTonde = it
            rifaiIcone()
        }
        pagina(R.string.hidden_icons, 0, NascosteActivity::class.java)
        pagina(R.string.sincronizzazione, R.string.sincronizzazione_testo, SincronizzazioneActivity::class.java)
        add(Riga(getString(R.string.copia_salva), tocco = { salvaCopia.launch("ortix-launcher.json") }))
        add(Riga(getString(R.string.copia_ripristina), tocco = {
            apriCopia.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
        }))
        pagina(C.string.about, 0, InformazioniActivity::class.java)
    }

    private fun rifaiIcone() {
        Icone.svuota()
        AppInstallate.ricarica(this, comunque = true)
    }

    private fun scegliCarattere() {
        val voci = Carattere.FAMIGLIE.map { getString(it.second) } + getString(R.string.carattere_file)
        val attuale = Carattere.FAMIGLIE.indexOfFirst { it.first == impostazioni.carattere }.takeIf { it >= 0 } ?: voci.lastIndex
        RadioGroupDialog(this, ArrayList(voci.mapIndexed { n, v -> RadioItem(n, v) }), attuale) {
            val f = Carattere.FAMIGLIE.getOrNull(it as Int)
            if (f == null) apriCarattere.launch(arrayOf("*/*")) else {
                impostazioni.carattere = f.first
                aggiorna()
            }
        }
    }

    private val apriCarattere = registerForActivityResult(ActivityResultContracts.OpenDocument()) { da ->
        if (da != null) ensureBackgroundThread {
            if (!Carattere.importa(this, da)) toast(R.string.carattere_non_valido)
            aggiorna()
        }
    }

    private val chiediCalendario = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concesso ->
        impostazioni.chiestoCalendario = true
        // dopo due rifiuti Android non lo chiede più: resta la sua pagina
        if (!concesso && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            apri(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
        aggiorna()
    }

    private fun scegliIcone(pacchetti: List<Pair<String, String>>) {
        if (pacchetti.isEmpty()) return toast(R.string.nessun_pacchetto)
        val scelte = listOf("" to getString(R.string.icone_sistema)) + pacchetti
        val voci = ArrayList(scelte.mapIndexed { i, p -> RadioItem(i, p.second) })
        RadioGroupDialog(this, voci, scelte.indexOfFirst { it.first == impostazioni.pacchettoIcone }) {
            impostazioni.pacchettoIcone = scelte[it as Int].first
            rifaiIcone()
            aggiorna()
        }
    }

    private val salvaCopia = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { dove ->
        if (dove != null) ensureBackgroundThread {
            val riuscita = try {
                val testo = Trasferimento.testo(this)
                contentResolver.openOutputStream(dove, "wt")!!.use { it.write(testo.toByteArray()) }
                contentResolver.openInputStream(dove)!!.use { it.readBytes().decodeToString() } == testo
            } catch (_: Exception) {
                false
            }
            toast(if (riuscita) R.string.copia_salvata else R.string.copia_non_salvata)
        }
    }

    private val apriCopia = registerForActivityResult(ActivityResultContracts.OpenDocument()) { da ->
        if (da != null) ensureBackgroundThread {
            try {
                val copia = Copia.leggi(contentResolver.openInputStream(da)!!.use { it.readBytes().decodeToString() })
                val r = Trasferimento.prepara(this, copia)
                runOnUiThread {
                    val domanda = getString(
                        R.string.ripristina_conferma, r.elementi.size, r.widgetSaltati, r.appMancanti, r.collegamentiSaltati
                    )
                    ConfirmationDialog(this, domanda, positive = R.string.ripristina) {
                        ensureBackgroundThread {
                            Trasferimento.ripristina(this, copia, r)
                            rifaiIcone()
                            aggiorna()
                        }
                    }
                }
            } catch (_: Exception) {
                toast(R.string.copia_non_valida)
            }
        }
    }

    private companion object {
        val LATI = listOf(R.string.alfabeto_destra, R.string.alfabeto_a_sinistra, R.string.alfabeto_nascosto)
        val OROLOGIO = listOf(6 to R.string.orologio_1, 15 to R.string.orologio_2, 32 to R.string.orologio_3)
        val ANTICIPI = listOf(15, 30, 60, 120, 240, 720)
        val MISURE = listOf(R.string.icone_1, R.string.icone_2, R.string.icone_3, R.string.icone_4, R.string.icone_5, R.string.icone_6)
    }
}
