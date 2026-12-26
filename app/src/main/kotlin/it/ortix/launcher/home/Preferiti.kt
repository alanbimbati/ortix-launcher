package it.ortix.launcher.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Telephony
import android.telecom.TelecomManager
import it.ortix.launcher.impostazioni
import org.fossify.home.extensions.homeScreenGridItemsDB
import org.fossify.home.models.HomeScreenGridItem
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/** I preferiti in memoria e nell'archivio. Si legge da qualunque filo, si cambia sempre in fila. */
object Preferiti {
    private val fila = Executors.newSingleThreadExecutor()
    private val principale = Handler(Looper.getMainLooper())

    /** null finché l'archivio non è stato letto. */
    @Volatile
    var elementi: List<HomeScreenGridItem>? = null
        private set

    /** Chiamati sul filo dell'interfaccia. */
    val ascoltatori = CopyOnWriteArraySet<() -> Unit>()

    fun carica(c: Context) = cambia(c) { it }

    fun cambia(c: Context, f: (List<HomeScreenGridItem>) -> List<HomeScreenGridItem>) {
        val app = c.applicationContext
        fila.execute { cambiaSubito(app, f) }
    }

    /** Da chiamare fuori dal filo dell'interfaccia. */
    @Synchronized
    fun cambiaSubito(c: Context, f: (List<HomeScreenGridItem>) -> List<HomeScreenGridItem>) {
        val prima = elementi ?: leggi(c)
        val dopo = f(prima)
        if (dopo != prima) c.homeScreenGridItemsDB.sostituisci(dopo)
        // un widget tolto va reso ad Android, altrimenti continua ad aggiornarsi
        prima.filter { v -> v.widgetId > 0 && dopo.none { it.widgetId == v.widgetId } }
            .forEach { WidgetHost(c).deleteAppWidgetId(it.widgetId) }
        if (elementi != null && dopo == prima) return
        elementi = dopo
        principale.post { ascoltatori.forEach { it() } }
    }

    /** La prima volta: dalla griglia della 0.1.0, oppure con le app che servono a tutti. */
    private fun leggi(c: Context): List<HomeScreenGridItem> {
        val salvati = c.homeScreenGridItemsDB.getAllItems()
        if (c.impostazioni.elencoPronto) return salvati
        val nuovi = Disposizione.ordina(salvati).ifEmpty { diPartenza(c) }
        salvati.filter { v -> v.widgetId > 0 && nuovi.none { it.widgetId == v.widgetId } }
            .forEach { WidgetHost(c).deleteAppWidgetId(it.widgetId) }
        c.homeScreenGridItemsDB.sostituisci(nuovi)
        c.impostazioni.elencoPronto = true
        return nuovi
    }

    private fun diPartenza(c: Context): List<HomeScreenGridItem> {
        val pm = c.packageManager
        fun perIntento(i: Intent) = runCatching { pm.resolveActivity(i, 0)?.activityInfo?.packageName }.getOrNull()
        val app = AppInstallate.leggi(c)
        return listOfNotNull(
            runCatching { c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull(),
            runCatching { Telephony.Sms.getDefaultSmsPackage(c) }.getOrNull(),
            perIntento(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org"))),
            perIntento(Intent(MediaStore.ACTION_IMAGE_CAPTURE)),
        ).mapNotNull { p -> app.firstOrNull { it.pacchetto == p } }
            .fold(emptyList()) { elenco, a -> Disposizione.aggiungi(elenco, Disposizione.icona(a)) }
    }
}
