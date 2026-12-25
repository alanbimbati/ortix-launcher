package it.ortix.launcher.notifiche

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.res.Resources
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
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
    private val principale = Handler(Looper.getMainLooper())
    private val esaminaSommari = Runnable(::sommari)

    override fun onListenerConnected() {
        attivo = this
        riesamina()
    }

    override fun onListenerDisconnected() {
        attivo = null
        principale.removeCallbacks(esaminaSommari)
        Puntini.imposta(emptySet())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.sommario) rimandaSommari() else esamina(sbn)
        aggiornaPuntini()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        rimandaSommari()
        aggiornaPuntini()
    }

    /** Applica le regole a quello che c'è già nella tendina, per esempio appena acceso il filtro. */
    private fun riesamina() {
        presenti().filterNot { it.sommario }.forEach(::esamina)
        rimandaSommari()
        aggiornaPuntini()
    }

    // Le notifiche di un gruppo arrivano una dopo l'altra: il sommario si guarda quando sono ferme.
    private fun rimandaSommari() {
        principale.removeCallbacks(esaminaSommari)
        principale.postDelayed(esaminaSommari, ATTESA_SOMMARI)
    }

    private fun sommari() {
        val (sommari, altre) = presenti().partition { it.sommario }
        val gruppi = altre.map { it.groupKey }.toSet()
        sommari.filter {
            Regole.sommarioLibero(it.groupKey, it.notification.flags and CREATO_DA_ANDROID != 0, gruppi)
        }.forEach(::esamina)
    }

    private val StatusBarNotification.sommario get() = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0

    private fun presenti(): List<StatusBarNotification> = try {
        activeNotifications?.toList().orEmpty()
    } catch (_: RuntimeException) {
        emptyList() // il collegamento con Android si è appena chiuso
    }

    private fun aggiornaPuntini() = Puntini.imposta(
        presenti().filter { it.isClearable && it.packageName != packageName }.map { it.packageName }.toSet()
    )

    private fun telefonoOSms() = listOfNotNull(
        runCatching { getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull(),
        runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull(),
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
            telefonoOSms = sbn.packageName in telefonoOSms(),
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
            sommarioDiGruppo = sbn.sommario,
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
        private const val ATTESA_SOMMARI = 1500L

        // Notification.FLAG_AUTOGROUP_SUMMARY, che Android non rende pubblico
        private const val CREATO_DA_ANDROID = 0x400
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
