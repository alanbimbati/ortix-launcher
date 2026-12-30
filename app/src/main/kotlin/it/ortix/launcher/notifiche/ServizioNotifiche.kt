package it.ortix.launcher.notifiche

import android.app.AppOpsManager
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import it.ortix.launcher.impostazioni
import java.util.concurrent.CopyOnWriteArraySet

class ServizioNotifiche : NotificationListenerService() {
    private val principale = Handler(Looper.getMainLooper())
    private val esaminaSommari = Runnable(::sommari)
    private val leggiVive = Runnable(::vive)

    override fun onListenerConnected() {
        attivo = this
        richiesto = 0
        riprovato = false
        impostazioni.collegatoIl = System.currentTimeMillis()
        riesamina()
        ascoltatoriStato.forEach { it() }
    }

    override fun onListenerDisconnected() {
        attivo = null
        ascoltatoriStato.forEach { it() }
        principale.removeCallbacks(esaminaSommari)
        principale.removeCallbacks(leggiVive)
        Vive.imposta(emptyMap(), emptyMap())
        // Android può scollegarlo dopo un aggiornamento o per risparmiare: se l'accesso c'è ancora lo si richiede
        val c = applicationContext
        principale.postDelayed({ ricollega(c) }, ATTESA_RICHIESTA)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.sommario) rimandaSommari() else esamina(sbn)
        rimandaVive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        rimandaSommari()
        rimandaVive()
    }

    /** Applica le regole a quello che c'è già nella tendina, per esempio appena acceso il filtro. */
    private fun riesamina() {
        presenti().filterNot { it.sommario }.forEach(::esamina)
        rimandaSommari()
        rimandaVive()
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

    // a raffica la Home si aggiorna una volta sola
    private fun rimandaVive() {
        principale.removeCallbacks(leggiVive)
        principale.postDelayed(leggiVive, ATTESA_VIVE)
    }

    /** Quello che resta nella tendina, per la Home. Una notifica che sta per essere raccolta non conta. */
    private fun vive() {
        val dialerESms = telefonoOSms()
        val buone = presenti().filter { it.isClearable && it.packageName != packageName && motivo(it, dialerESms).esito == Esito.PASSA }
        Vive.imposta(
            Vive.perApp(
                buone.map {
                    val extra = it.notification.extras
                    Viva(
                        chiave = it.key, app = it.packageName, gruppo = it.groupKey, sommario = it.sommario,
                        titolo = extra.testo(Notification.EXTRA_TITLE), testo = extra.testo(Notification.EXTRA_TEXT),
                        quando = it.postTime,
                    )
                }
            ),
            buone.mapNotNull { n -> n.notification.contentIntent?.let { n.key to it } }.toMap(),
        )
    }

    private fun Bundle.testo(nome: String) = getCharSequence(nome)?.toString().orEmpty().trim()

    private fun telefonoOSms() = listOfNotNull(
        runCatching { getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull(),
        runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull(),
    )

    private fun testo(sbn: StatusBarNotification) = with(sbn.notification.extras) {
        testo(Notification.EXTRA_BIG_TEXT).ifEmpty { testo(Notification.EXTRA_TEXT) }
    }

    private fun motivo(sbn: StatusBarNotification, dialerESms: List<String>): Motivo {
        val n = sbn.notification
        val testo = testo(sbn)
        val avviso = Avviso(
            app = sbn.packageName,
            categoria = n.category,
            inCorso = sbn.isOngoing,
            cancellabile = sbn.isClearable,
            conversazione = n.extras.containsKey(Notification.EXTRA_MESSAGES),
            aSchermoIntero = n.fullScreenIntent != null,
            testoNascostoDaAndroid = testo.isNotEmpty() && testo == testoNascosto,
            telefonoOSms = sbn.packageName in dialerESms,
        )
        return Regole.motivo(avviso, impostazioni.filtroAcceso, impostazioni.scelta(sbn.packageName), packageName)
    }

    private fun passate(): List<Triple<String, Motivo, Int>> {
        val dialerESms = telefonoOSms()
        return Regole.passate(
            presenti().filter { it.isClearable && !it.sommario && it.packageName != packageName }
                .map { it.packageName to motivo(it, dialerESms) }
        )
    }

    private fun esamina(sbn: StatusBarNotification) {
        if (motivo(sbn, telefonoOSms()).esito == Esito.PASSA) return
        val n = sbn.notification
        val raccolta = Raccolta(
            chiave = sbn.key,
            app = sbn.packageName,
            gruppo = n.group.orEmpty(),
            sommarioDiGruppo = sbn.sommario,
            titolo = n.extras.testo(Notification.EXTRA_TITLE),
            testo = testo(sbn),
            quando = sbn.postTime,
        )
        // Prima si scrive nel riassunto, poi si toglie: se la scrittura fallisce resta nella tendina.
        if (Archivio.aggiungi(this, raccolta)) {
            n.contentIntent?.let { Archivio.aperture[sbn.key] = it }
            impostazioni.raccolteInTutto++
            cancelNotification(sbn.key)
        } else {
            Log.w("OrtixLauncher", "Riassunto non scritto: la notifica resta nella tendina")
        }
    }

    companion object {
        private const val ATTESA_SOMMARI = 1500L
        private const val ATTESA_VIVE = 120L

        // Notification.FLAG_AUTOGROUP_SUMMARY, che Android non rende pubblico
        private const val CREATO_DA_ANDROID = 0x400
        private const val ATTESA_COLLEGAMENTO = 8000L
        private const val ATTESA_RICHIESTA = 2000L
        private const val ATTESA_RIPROVA = 3000L

        // AppOpsManager.OPSTR_ACCESS_RESTRICTED_SETTINGS, che Android non rende pubblico
        private const val RESTRIZIONI = "android:access_restricted_settings"

        @Volatile
        private var attivo: ServizioNotifiche? = null

        /** Quando si è chiesto ad Android di ricollegare il servizio; 0 se non serve. */
        @Volatile
        private var richiesto = 0L

        /** Si è già chiesto di scollegare e ricollegare da quando il servizio manca. */
        @Volatile
        private var riprovato = false

        /** Chi vuole sapere quando Android collega o scollega il servizio. */
        val ascoltatoriStato = CopyOnWriteArraySet<() -> Unit>()

        fun riesamina() {
            attivo?.riesamina()
        }

        fun stato(c: Context) = Stato.di(c.impostazioni.filtroAcceso, concesso(c), attivo != null, ristretto(c) == true)

        val collegato get() = attivo != null

        /**
         * Da Android 13 un'app installata da un file non può avere l'accesso alle notifiche finché l'utente
         * non tocca «Consenti impostazioni con restrizioni» nelle informazioni dell'app.
         * null: questo Android non lo lascia leggere.
         */
        fun ristretto(c: Context): Boolean? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
            if (concesso(c)) return false
            // dove Android non lascia leggere il modo vale «non deciso»: resta la provenienza
            val modo = runCatching {
                c.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(RESTRIZIONI, Process.myUid(), c.packageName)
            }.getOrDefault(AppOpsManager.MODE_DEFAULT) // Android 15 risponde con un errore di sicurezza
            val provenienza = provenienza(c)
            if (modo == AppOpsManager.MODE_DEFAULT && provenienza == null) return null
            return Regole.ristretto(Build.VERSION.SDK_INT, modo, provenienza)
        }

        /** `PackageInstaller.PACKAGE_SOURCE_*`: come è arrivata l'app sul telefono; null se non si sa. */
        fun provenienza(c: Context): Int? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) c.packageManager.getInstallSourceInfo(c.packageName).packageSource else null
        }.getOrNull()

        /** Quante notifiche che si potrebbero togliere sono rimaste nella tendina. */
        fun rimaste(): Int = attivo?.run { presenti().count { it.isClearable && !it.sommario && it.packageName != packageName } } ?: 0

        /**
         * Android collega il servizio da solo, ma può metterci qualche secondo o non riuscirci: lo si
         * chiede, e si ricorda da quando. Da solo `requestRebind` vale soltanto dopo un `requestUnbind`:
         * se dopo qualche secondo il servizio non c'è ancora, da Android 14 si chiedono tutti e due, e
         * Android riprova davvero. Serve quando il sistema ha rifiutato il primo avvio (visto su un TCL
         * con Android 16 subito dopo un aggiornamento: «Unable to bind notification listener service»).
         * Spegnere e riaccendere il componente invece non serve, anzi lo lascia scollegato (provato su
         * Android 15). Se non basta resta togliere e ridare l'accesso, e lo si dice all'utente.
         */
        fun ricollega(c: Context) {
            if (attivo != null || !concesso(c)) return
            val ora = SystemClock.elapsedRealtime()
            val app = c.applicationContext
            if (richiesto == 0L) {
                richiesto = ora
                Handler(Looper.getMainLooper()).postDelayed({ ricollega(app) }, ATTESA_RIPROVA + 200)
            }
            if (!riprovato && ora - richiesto >= ATTESA_RIPROVA && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                riprovato = true
                runCatching { NotificationListenerService.requestUnbind(componente(c)) }
            }
            runCatching { NotificationListenerService.requestRebind(componente(c)) }
        }

        /** Chiesto e passato il tempo di attesa: non è un ritardo, il filtro è fermo. */
        fun scollegatoDavvero(c: Context) = stato(c) == Stato.SCOLLEGATO && richiesto != 0L &&
            SystemClock.elapsedRealtime() - richiesto > ATTESA_COLLEGAMENTO

        /** Le app con notifiche rimaste nella tendina, il perché e quante: solo quelle che si potrebbero togliere. */
        fun passate(): List<Triple<String, Motivo, Int>> = attivo?.passate().orEmpty()

        /** Dopo averla aperta dalla Home: Android la toglierebbe da solo solo se aperta dalla tendina. */
        fun letta(chiave: String) {
            val servizio = attivo ?: return
            servizio.presenti().firstOrNull { it.key == chiave }
                ?.takeIf { it.notification.flags and Notification.FLAG_AUTO_CANCEL != 0 }
                ?.let { servizio.cancelNotification(chiave) }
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
