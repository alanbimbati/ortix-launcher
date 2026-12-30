package it.ortix.launcher.ui

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateUtils
import androidx.core.net.toUri
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.CatalogoOrtix
import it.ortix.launcher.app.Passo
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.apri
import it.ortix.launcher.home.apriAvviso
import it.ortix.launcher.home.scarica
import it.ortix.launcher.impostazioni
import it.ortix.launcher.notifiche.Archivio
import it.ortix.launcher.notifiche.Diagnosi
import it.ortix.launcher.notifiche.Elenco
import it.ortix.launcher.notifiche.Motivo
import it.ortix.launcher.notifiche.Raccolta
import it.ortix.launcher.notifiche.Scelta
import it.ortix.launcher.notifiche.ServizioNotifiche
import it.ortix.launcher.notifiche.Stato
import it.ortix.launcher.notifiche.Vive
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.isPackageInstalled
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.home.BuildConfig
import org.fossify.home.R
import org.fossify.home.extensions.hiddenIconsDB

private data class AppNota(val id: String, val nome: String, val icona: Drawable?)

/** Le app con un'icona nell'elenco, in ordine alfabetico. */
private fun Context.appAvviabili(): List<AppNota> = runCatching {
    packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
}.getOrDefault(emptyList())
    .distinctBy { it.activityInfo.packageName }
    .filter { it.activityInfo.packageName != packageName }
    .map { AppNota(it.activityInfo.packageName, it.loadLabel(packageManager).toString(), it.loadIcon(packageManager)) }
    .sortedBy { it.nome.lowercase() }

private fun Context.appNota(id: String): AppNota = try {
    val info = packageManager.getApplicationInfo(id, 0)
    AppNota(id, info.loadLabel(packageManager).toString(), info.loadIcon(packageManager))
} catch (_: PackageManager.NameNotFoundException) {
    AppNota(id, id, null)
}

/** Quali app Ortix ci sono, quali si possono scaricare, quali devono arrivare. */
class AppOrtixActivity : PaginaActivity() {
    override val titoloPagina = R.string.app_ortix

    override fun righe(): List<Riga> {
        val chiusi = impostazioni.suggerimentiChiusi.size
        val inizio = mutableListOf(
            Riga(getString(R.string.suggerimenti), getString(R.string.suggerimenti_testo), acceso = impostazioni.suggerimenti, tocco = {
                impostazioni.suggerimenti = !impostazioni.suggerimenti
                aggiorna()
            })
        )
        if (chiusi > 0) inizio += Riga(
            resources.getQuantityString(R.plurals.suggerimenti_chiusi, chiusi, chiusi),
            pulsante = getString(R.string.mostra_di_nuovo), suPulsante = {
                impostazioni.riapriSuggerimenti()
                aggiorna()
            }
        )
        inizio += Riga("", getString(R.string.app_ortix_spiega))
        val presenti = AppInstallate.presenti?.app ?: AppInstallate.leggi(this)
        val catalogo = CatalogoOrtix.conInstallate(CatalogoOrtix.tutte(this), presenti.filter { it.pacchetto != packageName }.map { it.pacchetto to it.intero })
        val mancano = CatalogoOrtix.daScaricare(catalogo) { isPackageInstalled(it) }
        if (mancano.isNotEmpty()) inizio += Riga(
            getString(R.string.scarica_tutte), resources.getQuantityString(R.plurals.scarica_tutte_testo, mancano.size, mancano.size, mancano.sumOf { it.mb }),
            pulsante = getString(R.string.scarica), suPulsante = { scaricaTutte(mancano) }
        )
        if (richieste) inizio += Riga(
            getString(R.string.download_aperti), getString(R.string.download_aperti_testo),
            pulsante = getString(R.string.vedi), suPulsante = { apri(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
        )
        return inizio + CatalogoOrtix.ordinate(catalogo) { isPackageInstalled(it) }.map { (app, passo) ->
            when (passo) {
                Passo.Apri -> Riga(
                    app.nome, app.frase, appNota(app.pacchetto).icona, pulsante = getString(R.string.apri_app),
                    suPulsante = { packageManager.getLaunchIntentForPackage(app.pacchetto)?.let { apri(it) } }
                )
                is Passo.Scarica -> Riga(app.nome, app.frase, pulsante = getString(R.string.scarica), suPulsante = { scarica(passo) })
                Passo.InArrivo -> Riga(app.nome, app.frase + "\n" + getString(R.string.in_arrivo))
            }
        }
    }

    /** «Scarica tutte» è già partito: si mostra dove trovare i file. */
    private var richieste = false

    /** Il launcher non ha la rete: affida al browser un file dopo l'altro. */
    private fun scaricaTutte(app: List<AppOrtix>) {
        val nomi = app.joinToString("\n") { "• ${it.nome} (${it.mb} MB)" }
        ConfirmationDialog(this, getString(R.string.scarica_tutte_conferma, nomi), positive = R.string.scarica) {
            richieste = true
            aggiorna()
            app.forEachIndexed { i, a ->
                // tutti insieme, alcuni browser ne perderebbero qualcuno
                vista.root.postDelayed({ apri(Intent(Intent.ACTION_VIEW, a.apk!!.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, i * PAUSA)
            }
        }
    }

    private companion object {
        const val PAUSA = 900L
    }
}

/** Che cosa fare delle notifiche di un'app: dalla pagina del filtro e dal menu nella Home. */
fun Activity.scegliFiltro(app: String, nome: String, dopo: () -> Unit) {
    val scelte = listOf(null, Scelta.PASSA, Scelta.RACCOGLI, Scelta.TUTTO)
    val voci = ArrayList(scelte.mapIndexed { i, s -> RadioItem(i, nomeScelta(s)) })
    if (!impostazioni.filtroAcceso) toast(getString(R.string.filtro_spento_per, nome))
    fun imposta(s: Scelta?) {
        impostazioni.impostaScelta(app, s)
        ServizioNotifiche.riesamina()
        dopo()
    }
    RadioGroupDialog(this, voci, scelte.indexOf(impostazioni.scelta(app)), R.string.notifiche_app) {
        val scelta = scelte[it as Int]
        // Togliere anche chiamate e sveglie si fa solo dopo averlo letto e confermato.
        if (scelta == Scelta.TUTTO && impostazioni.scelta(app) != Scelta.TUTTO) {
            ConfirmationDialog(this, getString(R.string.scelta_tutto_conferma, nome), positive = R.string.scelta_tutto_si) { imposta(scelta) }
        } else {
            imposta(scelta)
        }
    }
}

private fun Context.nomeScelta(s: Scelta?) = getString(
    when (s) {
        null -> R.string.scelta_regole
        Scelta.PASSA -> R.string.scelta_passa
        Scelta.RACCOGLI -> R.string.scelta_raccogli
        Scelta.TUTTO -> R.string.scelta_tutto
    }
)

private fun Context.nomeMotivo(m: Motivo) = getString(
    when (m) {
        Motivo.SPENTO -> R.string.stato_spento
        Motivo.DI_SISTEMA -> R.string.motivo_sistema
        Motivo.IN_CORSO -> R.string.motivo_in_corso
        Motivo.CODICE -> R.string.motivo_codice
        Motivo.SCELTA_PASSA -> R.string.motivo_scelta
        Motivo.URGENTE -> R.string.motivo_urgente
        Motivo.MESSAGGI -> R.string.motivo_messaggi
        Motivo.IMPEGNI -> R.string.motivo_impegni
        Motivo.SCELTA_RACCOGLI, Motivo.DISTRATTIVA -> R.string.motivo_raccolta
    }
)

/** Il filtro acceso ma fermo: la stessa riga, con il tasto giusto, ovunque se ne parli. */
fun PaginaActivity.rigaFermo(stato: Stato): Riga? = when (stato) {
    Stato.SENZA_ACCESSO -> Riga(
        getString(R.string.filtro_fermo), getString(R.string.filtro_fermo_accesso),
        pulsante = getString(R.string.consenti), suPulsante = { chiediAccessoNotifiche() }
    )
    // due tasti per due schermate diverse: questa riga porta alla prima, [rigaSblocca] alla seconda
    Stato.RISTRETTO -> Riga(
        getString(R.string.filtro_fermo), getString(R.string.filtro_fermo_ristretto),
        pulsante = getString(R.string.consenti), suPulsante = { chiediAccessoNotifiche() }
    )
    Stato.SCOLLEGATO -> Riga(
        getString(R.string.filtro_fermo), getString(R.string.filtro_fermo_scollegato),
        pulsante = getString(R.string.apri_app), suPulsante = { chiediAccessoNotifiche() }
    )
    else -> null
}

/** Il secondo passo quando Android blocca l'accesso: le informazioni dell'app, dove sta la voce che lo sblocca. */
fun PaginaActivity.rigaSblocca() = Riga(
    getString(R.string.sblocca), getString(R.string.sblocca_testo),
    pulsante = getString(R.string.apri_app), suPulsante = { informazioniApp() }
)

fun Context.informazioniApp() = apri(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

/** Tutto quello che si può sapere dal telefono sul filtro, senza niente di personale. */
fun Context.diagnosi(): Diagnosi {
    val installatore = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) packageManager.getInstallSourceInfo(packageName).installingPackageName
        else @Suppress("DEPRECATION") packageManager.getInstallerPackageName(packageName)
    }.getOrNull().orEmpty()
    val home = runCatching {
        packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == packageName
    }.getOrDefault(false)
    val collegatoIl = impostazioni.collegatoIl
    return Diagnosi(
        versione = BuildConfig.VERSION_NAME,
        codice = BuildConfig.VERSION_CODE,
        android = Build.VERSION.RELEASE.orEmpty(),
        api = Build.VERSION.SDK_INT,
        telefono = "${Build.MANUFACTURER} ${Build.MODEL}",
        installatoDa = installatore,
        provenienza = ServizioNotifiche.provenienza(this),
        home = home,
        filtroAcceso = impostazioni.filtroAcceso,
        accesso = ServizioNotifiche.concesso(this),
        ristretto = ServizioNotifiche.ristretto(this),
        collegato = ServizioNotifiche.collegato,
        minutiDalCollegamento = if (collegatoIl == 0L) null else (System.currentTimeMillis() - collegatoIl).coerceAtLeast(0) / 60_000,
        batteriaSenzaLimiti = runCatching { getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName) }.getOrDefault(false),
        raccolteOra = Archivio.tutte(this).size,
        raccolteInTutto = impostazioni.raccolteInTutto,
        nellaTendina = ServizioNotifiche.rimaste(),
    )
}

fun Context.copiaDiagnosi() {
    val testo = diagnosi().testo()
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(getString(R.string.diagnosi), testo))
    // da Android 13 è Android a dire che il testo è stato copiato
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(R.string.diagnosi_copiata)
}

/** Porta alla pagina di Android dove si dà l'accesso alle notifiche. */
fun Context.chiediAccessoNotifiche() {
    val dettaglio = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ServizioNotifiche.componente(this).flattenToString()
        )
    } else {
        null
    }
    if (dettaglio?.resolveActivity(packageManager) != null) {
        apri(dettaglio)
    } else {
        apri(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

class FiltroActivity : PaginaActivity() {
    override val titoloPagina = R.string.filtro_titolo
    private val riguarda = Runnable { aggiorna() }

    // Android collega o scollega il servizio un attimo prima di scrivere chi ha l'accesso: si riguarda poco dopo.
    private val cambiato: () -> Unit = {
        aggiorna()
        vista.root.postDelayed({ aggiorna() }, DOPO_IL_CAMBIO)
    }

    override fun onStart() {
        super.onStart()
        ServizioNotifiche.ascoltatoriStato.add(cambiato)
        Vive.ascoltatori.add(cambiato)
    }

    override fun onStop() {
        super.onStop()
        ServizioNotifiche.ascoltatoriStato.remove(cambiato)
        Vive.ascoltatori.remove(cambiato)
        vista.root.removeCallbacks(riguarda)
    }

    override fun righe(): List<Riga> {
        val concesso = ServizioNotifiche.concesso(this)
        val stato = ServizioNotifiche.stato(this)
        var inAttesa = false
        if (stato == Stato.SCOLLEGATO) {
            ServizioNotifiche.ricollega(this)
            vista.root.removeCallbacks(riguarda)
            // finché Android può ancora collegarlo da solo non lo si chiama fermo
            inAttesa = !ServizioNotifiche.scollegatoDavvero(this)
            if (inAttesa) vista.root.postDelayed(riguarda, RIGUARDA)
        }
        val raccolte = Archivio.tutte(this).size
        // L'interruttore dice la scelta dell'utente; se il filtro è fermo lo dice la riga subito sotto.
        val inizio = mutableListOf(
            Riga(getString(R.string.filtro_accendi), getString(R.string.filtro_spiega), acceso = impostazioni.filtroAcceso, tocco = ::cambia)
        )
        inizio += rigaFermo(stato).takeIf { !inAttesa } ?: Riga(
            getString(R.string.stato),
            when {
                inAttesa -> getString(R.string.stato_collega)
                stato == Stato.ATTIVO -> resources.getQuantityString(R.plurals.stato_attivo, raccolte, raccolte)
                else -> getString(R.string.stato_spento)
            },
            pulsante = if (stato == Stato.SPENTO) getString(R.string.accendi) else "",
            suPulsante = if (stato == Stato.SPENTO) ::cambia else null,
        )
        val ristretto = ServizioNotifiche.ristretto(this)
        if (stato == Stato.RISTRETTO) inizio += rigaSblocca()
        if (!concesso && !stato.fermo) {
            // filtro spento: l'accesso serve comunque a puntini, anteprime e musica
            if (ristretto == true) {
                inizio += Riga(
                    getString(R.string.accesso_manca), getString(R.string.filtro_fermo_ristretto),
                    pulsante = getString(R.string.consenti), suPulsante = ::chiediAccessoNotifiche
                )
                inizio += rigaSblocca()
            } else {
                inizio += Riga(
                    getString(R.string.accesso_manca), getString(R.string.accesso_spiega),
                    pulsante = getString(R.string.consenti), suPulsante = ::chiediAccessoNotifiche
                )
            }
        }
        // dove Android non lascia sapere se l'accesso è bloccato, lo si spiega comunque
        if (!concesso && ristretto == null) inizio += Riga(
            getString(R.string.accesso_bloccato), getString(R.string.accesso_bloccato_testo),
            pulsante = getString(R.string.apri_app), suPulsante = { informazioniApp() }
        )
        inizio += Riga(
            getString(R.string.diagnosi), getString(R.string.diagnosi_testo),
            pulsante = getString(R.string.copia_testo), suPulsante = { copiaDiagnosi() }
        )
        inizio += Riga(
            getString(R.string.puntini), getString(R.string.puntini_testo),
            acceso = impostazioni.puntini && concesso, tocco = {
                if (concesso) impostazioni.puntini = !impostazioni.puntini else chiediAccessoNotifiche()
                aggiorna()
            }
        )
        inizio += Riga(
            getString(R.string.anteprime), getString(R.string.anteprime_testo),
            acceso = impostazioni.anteprime && concesso, tocco = {
                if (concesso) impostazioni.anteprime = !impostazioni.anteprime else chiediAccessoNotifiche()
                aggiorna()
            }
        )
        inizio += Riga(
            getString(R.string.riassunto),
            resources.getQuantityString(R.plurals.raccolte, Archivio.tutte(this).size, Archivio.tutte(this).size),
            pulsante = getString(R.string.vedi),
            suPulsante = { startActivity(Intent(this, RiassuntoActivity::class.java)) }
        )
        if (stato == Stato.ATTIVO) {
            val passate = ServizioNotifiche.passate()
            inizio += Riga(
                getString(R.string.passano), getString(if (passate.isEmpty()) R.string.passano_niente else R.string.passano_spiega), sezione = true
            )
            inizio += passate.map { (id, motivo, quante) ->
                val app = appNota(id)
                Riga(
                    app.nome, resources.getQuantityString(R.plurals.raccolte, quante, quante) + " · " + nomeMotivo(motivo), app.icona,
                    tocco = { scegliFiltro(id, app.nome, ::aggiorna) }
                )
            }
        }
        inizio += Riga(getString(R.string.filtro_app), getString(R.string.filtro_app_spiega), sezione = true)
        return inizio + appAvviabili().map { a ->
            val scelta = impostazioni.scelta(a.id)
            Riga(a.nome, nomeScelta(scelta), a.icona, tocco = { scegliFiltro(a.id, a.nome, ::aggiorna) })
        }
    }

    private fun cambia() {
        impostazioni.chiestoFiltro = true
        impostazioni.filtroAcceso = !impostazioni.filtroAcceso
        if (impostazioni.filtroAcceso) {
            if (ServizioNotifiche.concesso(this)) ServizioNotifiche.riesamina() else chiediAccessoNotifiche()
        }
        aggiorna()
    }

    private companion object {
        const val RIGUARDA = 9000L
        const val DOPO_IL_CAMBIO = 1500L
    }
}

class RiassuntoActivity : PaginaActivity() {
    override val titoloPagina = R.string.riassunto
    private val cambiato = { aggiorna() }

    override fun onStart() {
        super.onStart()
        Archivio.ascoltatori.add(cambiato)
    }

    override fun onStop() {
        super.onStop()
        Archivio.ascoltatori.remove(cambiato)
        Archivio.segnaLette(this)
    }

    override fun righe(): List<Riga> {
        val tutte = Archivio.tutte(this)
        val stato = ServizioNotifiche.stato(this)
        // qui non si aspetta: chi apre il riassunto e non trova niente deve sapere subito perché
        if (stato == Stato.SCOLLEGATO) ServizioNotifiche.ricollega(this)
        val fermo = listOfNotNull(
            rigaFermo(stato).takeIf { stato != Stato.SCOLLEGATO || ServizioNotifiche.scollegatoDavvero(this) },
            rigaSblocca().takeIf { stato == Stato.RISTRETTO },
        )
        if (tutte.isEmpty()) {
            return fermo.ifEmpty {
                listOf(
                    if (stato == Stato.SPENTO) Riga(
                        getString(R.string.filtro_spento), pulsante = getString(R.string.vedi),
                        suPulsante = { startActivity(Intent(this, FiltroActivity::class.java)) }
                    ) else Riga(getString(R.string.riassunto_vuoto))
                )
            }
        }
        return fermo + listOf(
            Riga(
                resources.getQuantityString(R.plurals.raccolte, tutte.size, tutte.size),
                getString(R.string.riassunto_spiega), pulsante = getString(R.string.svuota), suPulsante = ::svuota
            )
        ) + Elenco.perApp(tutte).flatMap { (id, sue) ->
            val app = appNota(id)
            listOf(
                Riga(
                    app.nome, resources.getQuantityString(R.plurals.raccolte, sue.size, sue.size), app.icona,
                    pulsante = getString(R.string.alla_fonte), suPulsante = { allaFonte(id) }
                )
            ) + sue.map { r ->
                val quando = DateUtils.getRelativeTimeSpanString(r.quando).toString()
                Riga(
                    r.titolo.ifEmpty { app.nome }, listOf(r.testo, quando).filter { it.isNotEmpty() }.joinToString("\n"),
                    tocco = { apriRaccolta(r) }
                )
            }
        }
    }

    private fun allaFonte(app: String) =
        apri(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app))

    private fun apriRaccolta(r: Raccolta) {
        val aperta = apriAvviso(Archivio.aperture[r.chiave])
        // Dopo un riavvio il collegamento preciso non c'è più: si apre l'app.
        if (!aperta) packageManager.getLaunchIntentForPackage(r.app)?.let { apri(it) }
        Archivio.togli(this, r)
    }

    private fun svuota() {
        ConfirmationDialog(this, getString(R.string.svuota_conferma), positive = R.string.svuota) {
            Archivio.svuota(this)
        }
    }

    companion object {
        /** L'icona «Notifiche raccolte» nell'elenco delle app, da trascinare dove si vuole. */
        fun icona(c: Context) = ComponentName(c, "it.ortix.launcher.ui.Riassunto")
    }
}

class GestiActivity : PaginaActivity() {
    override val titoloPagina = R.string.gesti

    override fun righe() = listOf(
        Riga(getString(R.string.azione_feeder), getString(impostazioni.versoFeeder?.nome ?: R.string.feeder_gesto_spento) +
            "\n" + getString(R.string.feeder_gesto_testo), tocco = ::scegliFeeder)
    ) + Gesto.entries.map { g ->
        val azione = impostazioni.azione(g)
        val app = impostazioni.appDelGesto(g)
        val valore = if (azione == Azione.APP && app.isNotEmpty()) appNota(app).nome else getString(azione.nome)
        Riga(getString(g.nome), valore, tocco = { scegli(g, azione) })
    } + Riga("", getString(R.string.gesti_nota))

    /** Il Feeder ha la sua riga: da che parte si scorre, o spento. */
    private fun scegliFeeder() {
        val versi = listOf(Gesto.DESTRA, Gesto.SINISTRA, null)
        val voci = ArrayList(versi.mapIndexed { i, g -> RadioItem(i, getString(g?.nome ?: R.string.feeder_gesto_spento)) })
        RadioGroupDialog(this, voci, versi.indexOf(impostazioni.versoFeeder)) {
            impostazioni.versoFeeder = versi[it as Int]
            aggiorna()
        }
    }

    private fun scegli(g: Gesto, attuale: Azione) {
        val voci = ArrayList(Azione.entries.map { RadioItem(it.ordinal, getString(it.nome)) })
        RadioGroupDialog(this, voci, attuale.ordinal) {
            val azione = Azione.entries[it as Int]
            if (azione == Azione.APP) scegliApp(g) else {
                impostazioni.impostaGesto(g, azione)
                aggiorna()
            }
        }
    }

    private fun scegliApp(g: Gesto) {
        val app = appAvviabili()
        val voci = ArrayList(app.mapIndexed { i, a -> RadioItem(i, a.nome) })
        RadioGroupDialog(this, voci, app.indexOfFirst { it.id == impostazioni.appDelGesto(g) }) {
            impostazioni.impostaGesto(g, Azione.APP, app[it as Int].id)
            aggiorna()
        }
    }
}

class NascosteActivity : PaginaActivity() {
    override val titoloPagina = R.string.hidden_icons

    override fun righe(): List<Riga> {
        val nascoste = hiddenIconsDB.getHiddenIcons().distinctBy { it.getIconIdentifier() }.filter { isPackageInstalled(it.packageName) }
        if (nascoste.isEmpty()) return listOf(Riga("", getString(R.string.nascoste_vuoto)))
        return nascoste.sortedBy { it.title.lowercase() }.map { n ->
            Riga(n.title, icona = appNota(n.packageName).icona, pulsante = getString(R.string.mostra_di_nuovo), suPulsante = {
                ensureBackgroundThread {
                    hiddenIconsDB.removeHiddenIcons(hiddenIconsDB.getHiddenIcons().filter { it.getIconIdentifier() == n.getIconIdentifier() })
                    AppInstallate.ricarica(this)
                    aggiorna()
                }
            })
        }
    }
}

class InformazioniActivity : PaginaActivity() {
    override val titoloPagina = org.fossify.commons.R.string.about

    override fun righe() = listOf(
        Riga(getString(R.string.app_name), getString(R.string.info_versione, BuildConfig.VERSION_NAME)),
        Riga(getString(R.string.info_riservatezza), getString(R.string.info_riservatezza_testo)),
        Riga(
            getString(R.string.info_origine), getString(R.string.info_origine_testo),
            pulsante = getString(R.string.apri_app),
            suPulsante = { apri(Intent(Intent.ACTION_VIEW, "https://github.com/FossifyOrg/Launcher".toUri())) }
        ),
        Riga(
            getString(R.string.info_licenza), getString(R.string.info_licenza_testo),
            pulsante = getString(R.string.apri_app),
            suPulsante = { apri(Intent(Intent.ACTION_VIEW, "https://www.gnu.org/licenses/gpl-3.0.html".toUri())) }
        ),
    )
}
