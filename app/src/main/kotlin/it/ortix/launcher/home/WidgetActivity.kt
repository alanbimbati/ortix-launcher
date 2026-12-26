package it.ortix.launcher.home

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import it.ortix.launcher.impostazioni
import it.ortix.launcher.ui.PaginaActivity
import it.ortix.launcher.ui.Riga
import org.fossify.commons.extensions.toast
import org.fossify.home.R
import org.fossify.home.helpers.ITEM_TYPE_WIDGET
import org.fossify.home.models.HomeScreenGridItem

/** Il widget facoltativo sotto l'orologio: uno solo, scelto da una lista. */
class WidgetActivity : PaginaActivity() {
    override val titoloPagina = R.string.widget_in_alto
    private val gestore by lazy { AppWidgetManager.getInstance(this) }
    private val host by lazy { WidgetHost(this) }

    /** Il widget che Android sta facendo approvare o configurare. */
    private var inAttesa = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inAttesa = savedInstanceState?.getInt(ATTESA) ?: 0
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ATTESA, inAttesa)
    }

    override fun righe(): List<Riga> {
        val attuale = Preferiti.elementi?.let { Disposizione.widget(it) }
        val info = attuale?.let { gestore.getAppWidgetInfo(it.widgetId) }
        val inizio = if (info == null) listOf(Riga("", getString(R.string.widget_spiega))) else listOf(
            Riga(info.loadLabel(packageManager), getString(R.string.widget_messo), pulsante = getString(R.string.togli), suPulsante = ::togli),
            Riga(getString(R.string.widget_altezza), "${altezza(this, info)} dp", pulsante = getString(R.string.piu_alto), suPulsante = { cambiaAltezza(info, PASSO) }),
            Riga("", getString(R.string.widget_altezza_meno), pulsante = getString(R.string.piu_basso), suPulsante = { cambiaAltezza(info, -PASSO) }),
        )
        val disponibili = gestore.installedProviders.map { it to nomeApp(it) }
            .sortedWith(compareBy({ Alfabeto.piano(it.second) }, { it.first.loadLabel(packageManager) }))
        return inizio + Riga(getString(R.string.widget_scegli), sezione = true) + disponibili.map { (w, app) ->
            Riga(w.loadLabel(packageManager), app, runCatching { w.loadIcon(this, 0) }.getOrNull(), tocco = { scegli(w) })
        }
    }

    private fun nomeApp(w: AppWidgetProviderInfo) = try {
        packageManager.getApplicationInfo(w.provider.packageName, 0).loadLabel(packageManager).toString()
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        w.provider.packageName
    }

    private fun cambiaAltezza(info: AppWidgetProviderInfo, passo: Int) {
        impostazioni.altezzaWidget = (altezza(this, info) + passo).coerceIn(MINIMA, MASSIMA)
        aggiorna()
    }

    private fun togli() {
        impostazioni.altezzaWidget = 0
        Preferiti.cambia(this) { Disposizione.mettiWidget(it, null) }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun scegli(w: AppWidgetProviderInfo) {
        abbandona()
        inAttesa = host.allocateAppWidgetId()
        if (gestore.bindAppWidgetIdIfAllowed(inAttesa, w.provider)) return configura()
        startActivityForResult(
            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, inAttesa)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, w.provider), CONSENSO
        )
    }

    private fun configura() {
        val info = gestore.getAppWidgetInfo(inAttesa) ?: return abbandona()
        if (info.configure == null) return metti(info)
        try {
            host.startAppWidgetConfigureActivityForResult(this, inAttesa, 0, CONFIGURA, null)
        } catch (_: ActivityNotFoundException) {
            metti(info)
        } catch (_: SecurityException) {
            metti(info) // la pagina di configurazione non è aperta agli altri: il widget nasce com'è
        }
    }

    private fun metti(info: AppWidgetProviderInfo) {
        val nuovo = HomeScreenGridItem().apply {
            packageName = info.provider.packageName
            className = info.provider.className
            type = ITEM_TYPE_WIDGET
            widgetId = inAttesa
            top = 0
            left = 0
        }
        inAttesa = 0
        impostazioni.altezzaWidget = 0
        Preferiti.cambia(this) { Disposizione.mettiWidget(it, nuovo) }
        finish()
    }

    private fun abbandona() {
        if (inAttesa != 0) host.deleteAppWidgetId(inAttesa)
        inAttesa = 0
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode != CONSENSO && requestCode != CONFIGURA) return
        when {
            resultCode != Activity.RESULT_OK -> {
                abbandona()
                toast(R.string.widget_non_messo)
            }
            requestCode == CONSENSO -> configura()
            else -> gestore.getAppWidgetInfo(inAttesa)?.let(::metti)
        }
    }

    companion object {
        private const val ATTESA = "in_attesa"
        private const val CONSENSO = 61
        private const val CONFIGURA = 62
        private const val PASSO = 40
        private const val MINIMA = 60
        private const val MASSIMA = 420

        /** In dp: quella scelta, oppure quella che il widget chiede. */
        fun altezza(c: Context, info: AppWidgetProviderInfo): Int {
            val scelta = c.impostazioni.altezzaWidget
            val chiesta = (info.minHeight / c.resources.displayMetrics.density).toInt().coerceIn(MINIMA, 220)
            return if (scelta > 0) scelta else chiesta
        }
    }
}
