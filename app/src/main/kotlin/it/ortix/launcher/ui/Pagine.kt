package it.ortix.launcher.ui

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import androidx.core.net.toUri
import it.ortix.launcher.app.CatalogoOrtix
import it.ortix.launcher.app.Stato
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.impostazioni
import it.ortix.launcher.notifiche.Archivio
import it.ortix.launcher.notifiche.Elenco
import it.ortix.launcher.notifiche.Raccolta
import it.ortix.launcher.notifiche.Scelta
import it.ortix.launcher.notifiche.ServizioNotifiche
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.isPackageInstalled
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem
import org.fossify.home.BuildConfig
import org.fossify.home.R

private data class AppNota(val id: String, val nome: String, val icona: Drawable?)

/** Le app con un'icona nell'elenco, in ordine alfabetico. */
private fun Context.appAvviabili(): List<AppNota> = packageManager
    .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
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

private fun Context.apri(intent: Intent) = try {
    startActivity(intent)
} catch (_: Exception) {
    toast(org.fossify.commons.R.string.no_app_found)
}

class BenvenutoActivity : PaginaActivity() {
    override val titoloPagina = R.string.app_launcher_name

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        impostazioni.benvenutoVisto = true
    }

    override fun righe() = listOf(
        Riga(getString(R.string.benvenuto_gesti), getString(R.string.benvenuto_gesti_testo)),
        Riga(
            getString(R.string.benvenuto_predefinito), getString(R.string.benvenuto_predefinito_testo),
            pulsante = getString(R.string.scegli), suPulsante = { apri(Intent(Settings.ACTION_HOME_SETTINGS)) }
        ),
        Riga(
            getString(R.string.filtro_titolo), getString(R.string.benvenuto_filtro_testo),
            pulsante = getString(R.string.vedi),
            suPulsante = { startActivity(Intent(this, FiltroActivity::class.java)) }
        ),
        Riga(
            getString(R.string.app_ortix), getString(R.string.benvenuto_app_testo),
            pulsante = getString(R.string.vedi),
            suPulsante = { startActivity(Intent(this, AppOrtixActivity::class.java)) }
        ),
        Riga(getString(R.string.benvenuto_dopo), pulsante = getString(R.string.inizia), suPulsante = ::finish),
    )
}

class AppOrtixActivity : PaginaActivity() {
    override val titoloPagina = R.string.app_ortix

    override fun righe() = listOf(Riga("", getString(R.string.app_ortix_spiega))) +
        CatalogoOrtix.ordinate { isPackageInstalled(it) }.map { (app, stato) ->
            val icona = if (stato == Stato.INSTALLATA) appNota(app.id).icona else null
            val descrizione = getString(app.descrizione)
            when (stato) {
                Stato.INSTALLATA -> Riga(
                    app.nome, descrizione, icona, pulsante = getString(R.string.apri_app),
                    suPulsante = { packageManager.getLaunchIntentForPackage(app.id)?.let { apri(it) } }
                )
                Stato.SCARICABILE -> Riga(
                    app.nome, descrizione, icona, pulsante = getString(R.string.scarica),
                    suPulsante = { apri(Intent(Intent.ACTION_VIEW, app.indirizzo!!.toUri())) }
                )
                Stato.NON_PUBBLICATA -> Riga(app.nome, descrizione + "\n" + getString(R.string.non_pubblicata), icona)
            }
        }
}

class FiltroActivity : PaginaActivity() {
    override val titoloPagina = R.string.filtro_titolo

    override fun righe(): List<Riga> {
        val concesso = ServizioNotifiche.concesso(this)
        val acceso = impostazioni.filtroAcceso && concesso
        val inizio = mutableListOf(
            Riga(getString(R.string.filtro_accendi), getString(R.string.filtro_spiega), acceso = acceso, tocco = ::cambia)
        )
        if (!concesso) {
            inizio += Riga(
                getString(R.string.accesso_manca), getString(R.string.accesso_spiega),
                pulsante = getString(R.string.consenti), suPulsante = ::chiediAccesso
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                inizio += Riga(
                    getString(R.string.accesso_bloccato), getString(R.string.accesso_bloccato_testo),
                    pulsante = getString(R.string.apri_app), suPulsante = {
                        apri(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
                    }
                )
            }
        }
        inizio += Riga(
            getString(R.string.puntini), getString(R.string.puntini_testo),
            acceso = impostazioni.puntini && concesso, tocco = {
                if (concesso) impostazioni.puntini = !impostazioni.puntini else chiediAccesso()
                aggiorna()
            }
        )
        inizio += Riga(
            getString(R.string.riassunto),
            resources.getQuantityString(R.plurals.raccolte, Archivio.tutte(this).size, Archivio.tutte(this).size),
            pulsante = getString(R.string.vedi),
            suPulsante = { startActivity(Intent(this, RiassuntoActivity::class.java)) }
        )
        inizio += Riga(getString(R.string.filtro_app), getString(R.string.filtro_app_spiega), sezione = true)
        return inizio + appAvviabili().map { a ->
            val scelta = impostazioni.scelta(a.id)
            Riga(a.nome, nome(scelta), a.icona, tocco = { scegli(a, scelta) })
        }
    }

    private fun nome(s: Scelta?) = getString(
        when (s) {
            null -> R.string.scelta_regole
            Scelta.PASSA -> R.string.scelta_passa
            Scelta.RACCOGLI -> R.string.scelta_raccogli
        }
    )

    private fun scegli(a: AppNota, attuale: Scelta?) {
        val scelte = listOf(null, Scelta.PASSA, Scelta.RACCOGLI)
        val voci = ArrayList(scelte.mapIndexed { i, s -> RadioItem(i, nome(s)) })
        RadioGroupDialog(this, voci, scelte.indexOf(attuale)) {
            impostazioni.impostaScelta(a.id, scelte[it as Int])
            ServizioNotifiche.riesamina()
            aggiorna()
        }
    }

    private fun cambia() {
        val concesso = ServizioNotifiche.concesso(this)
        impostazioni.filtroAcceso = !(impostazioni.filtroAcceso && concesso)
        if (impostazioni.filtroAcceso) {
            if (concesso) ServizioNotifiche.riesamina() else chiediAccesso()
        }
        aggiorna()
    }

    private fun chiediAccesso() {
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
        if (tutte.isEmpty()) {
            val attivo = impostazioni.filtroAcceso && ServizioNotifiche.concesso(this)
            return listOf(
                if (attivo) Riga(getString(R.string.riassunto_vuoto))
                else Riga(
                    getString(R.string.filtro_spento), pulsante = getString(R.string.vedi),
                    suPulsante = { startActivity(Intent(this, FiltroActivity::class.java)) }
                )
            )
        }
        return listOf(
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
        val opzioni = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            ).toBundle()
        } else {
            null
        }
        val aperta = try {
            Archivio.aperture[r.chiave]?.let { it.send(this, 0, null, null, null, null, opzioni) } != null
        } catch (_: android.app.PendingIntent.CanceledException) {
            false
        }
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

    override fun righe() = Gesto.entries.map { g ->
        val azione = impostazioni.azione(g)
        val app = impostazioni.appDelGesto(g)
        val valore = if (azione == Azione.APP && app.isNotEmpty()) appNota(app).nome else getString(azione.nome)
        Riga(getString(g.nome), valore, tocco = { scegli(g, azione) })
    } + Riga("", getString(R.string.gesti_nota))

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
