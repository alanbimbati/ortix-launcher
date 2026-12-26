package org.fossify.home.activities

import android.content.Intent
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import it.ortix.launcher.copia.Copia
import it.ortix.launcher.copia.Trasferimento
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.Icone
import it.ortix.launcher.home.PreferitiActivity
import it.ortix.launcher.home.WidgetActivity
import it.ortix.launcher.home.apri
import it.ortix.launcher.icone.PacchettoIcone
import it.ortix.launcher.impostazioni
import it.ortix.launcher.ui.AppOrtixActivity
import it.ortix.launcher.ui.FiltroActivity
import it.ortix.launcher.ui.GestiActivity
import it.ortix.launcher.ui.InformazioniActivity
import it.ortix.launcher.ui.NascosteActivity
import it.ortix.launcher.ui.PaginaActivity
import it.ortix.launcher.ui.Riga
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

        if (!isDefaultLauncher()) add(
            Riga(
                getString(R.string.usa_come_home), getString(R.string.usa_come_home_testo),
                pulsante = getString(R.string.scegli), suPulsante = { apri(Intent(Settings.ACTION_HOME_SETTINGS)) }
            )
        )
        titolo(R.string.home_screen_settings)
        pagina(R.string.scegli_preferiti, R.string.scegli_preferiti_testo, PreferitiActivity::class.java)
        acceso(R.string.alfabeto_sinistra, R.string.alfabeto_sinistra_testo, i.alfabetoASinistra) { i.alfabetoASinistra = it }
        pagina(R.string.widget_in_alto, 0, WidgetActivity::class.java)
        acceso(R.string.musica, R.string.musica_testo, i.musica) { i.musica = it }
        pagina(R.string.gesti, 0, GestiActivity::class.java)

        titolo(R.string.notifiche)
        pagina(R.string.filtro_titolo, 0, FiltroActivity::class.java)

        titolo(R.string.app_ortix)
        pagina(R.string.app_ortix, R.string.app_ortix_testo, AppOrtixActivity::class.java)

        titolo(R.string.aspetto)
        add(Riga(getString(C.string.customize_colors), tocco = ::startCustomizationActivity))
        val pacchetti = PacchettoIcone.disponibili(this@SettingsActivity)
        val scelto = pacchetti.firstOrNull { it.first == i.pacchettoIcone }?.second ?: getString(R.string.icone_sistema)
        add(Riga(getString(R.string.pacchetto_icone), scelto, tocco = { scegliIcone(pacchetti) }))
        if (isTiramisuPlus()) {
            add(Riga(getString(C.string.language), Locale.getDefault().displayLanguage, tocco = { launchChangeAppLanguageIntent() }))
        }
        pagina(R.string.hidden_icons, 0, NascosteActivity::class.java)

        titolo(R.string.copia)
        add(Riga(getString(R.string.copia_salva), tocco = { salvaCopia.launch("ortix-launcher.json") }))
        add(Riga(getString(R.string.copia_ripristina), tocco = {
            apriCopia.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
        }))
        pagina(C.string.about, 0, InformazioniActivity::class.java)
    }

    private fun scegliIcone(pacchetti: List<Pair<String, String>>) {
        if (pacchetti.isEmpty()) return toast(R.string.nessun_pacchetto)
        val scelte = listOf("" to getString(R.string.icone_sistema)) + pacchetti
        val voci = ArrayList(scelte.mapIndexed { i, p -> RadioItem(i, p.second) })
        RadioGroupDialog(this, voci, scelte.indexOfFirst { it.first == impostazioni.pacchettoIcone }) {
            impostazioni.pacchettoIcone = scelte[it as Int].first
            Icone.svuota()
            AppInstallate.ricarica(this, comunque = true)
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
                            aggiorna()
                        }
                    }
                }
            } catch (_: Exception) {
                toast(R.string.copia_non_valida)
            }
        }
    }
}
