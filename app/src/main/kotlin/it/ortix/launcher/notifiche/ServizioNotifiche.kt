package it.ortix.launcher.notifiche

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.res.Resources
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import it.ortix.launcher.impostazioni
import java.util.concurrent.CopyOnWriteArraySet

/** Le app che hanno una notifica nella tendina, per i puntini sulle icone. */
object Puntini {
    @Volatile
    var app: Set<String> = emptySet()
        private set
    val ascoltatori = CopyOnWriteArraySet<() -> Unit>()

    fun imposta(nuove: Set<String>) {
        if (nuove == app) return
        app = nuove
        ascoltatori.forEach { it() }
    }
}

class ServizioNotifiche : NotificationListenerService() {

    override fun onListenerConnected() {
        attivo = this
        riesamina()
    }

    override fun onListenerDisconnected() {
        attivo = null
        Puntini.imposta(emptySet())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        esamina(sbn)
        aggiornaPuntini()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = aggiornaPuntini()

    /** Applica le regole a quello che c'è già nella tendina, per esempio appena acceso il filtro. */
    private fun riesamina() {
        presenti().forEach(::esamina)
        aggiornaPuntini()
    }

    private fun presenti(): List<StatusBarNotification> = try {
        activeNotifications?.toList().orEmpty()
    } catch (_: RuntimeException) {
        emptyList() // il collegamento con Android si è appena chiuso
    }

    private fun aggiornaPuntini() = Puntini.imposta(
        presenti().filter { it.isClearable && it.packageName != packageName }.map { it.packageName }.toSet()
    )

    private fun esamina(sbn: StatusBarNotification) {
        val n = sbn.notification
        val extra = n.extras
        val titolo = extra.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val testo = (extra.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extra.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val avviso = Avviso(
            app = sbn.packageName,
            categoria = n.category,
            inCorso = sbn.isOngoing,
            cancellabile = sbn.isClearable,
            conversazione = extra.containsKey(Notification.EXTRA_MESSAGES),
            aSchermoIntero = n.fullScreenIntent != null,
            testoNascostoDaAndroid = testo.isNotEmpty() && testo == testoNascosto,
        )
        val impostazioni = impostazioni
        val esito = Regole.decidi(
            avviso, impostazioni.filtroAcceso, impostazioni.scelta(sbn.packageName), packageName
        )
        if (esito == Esito.PASSA) return

        val raccolta = Raccolta(
            chiave = sbn.key,
            app = sbn.packageName,
            gruppo = n.group.orEmpty(),
            sommarioDiGruppo = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            titolo = titolo,
            testo = testo,
            quando = sbn.postTime,
        )
        // Prima si scrive nel riassunto, poi si toglie: se la scrittura fallisce resta nella tendina.
        if (Archivio.aggiungi(this, raccolta)) {
            n.contentIntent?.let { Archivio.aperture[sbn.key] = it }
            cancelNotification(sbn.key)
        } else {
            Log.w("OrtixLauncher", "Riassunto non scritto: la notifica resta nella tendina")
        }
    }

    companion object {
        private var attivo: ServizioNotifiche? = null

        fun riesamina() {
            attivo?.riesamina()
        }

        fun concesso(c: Context) =
            c.packageName in NotificationManagerCompat.getEnabledListenerPackages(c)

        fun componente(c: Context) = ComponentName(c, ServizioNotifiche::class.java)

        private val testoNascosto: String? by lazy {
            val r = Resources.getSystem()
            val id = r.getIdentifier("redacted_notification_message", "string", "android")
            if (id == 0) null else runCatching { r.getString(id) }.getOrNull()
        }
    }
}
