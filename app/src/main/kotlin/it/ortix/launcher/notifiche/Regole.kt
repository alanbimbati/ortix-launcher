package it.ortix.launcher.notifiche

/** Che cosa l'utente ha deciso per un'app. Nessuna scelta = regole generali. */
enum class Scelta { PASSA, RACCOGLI }

enum class Esito { PASSA, RACCOGLI }

/** Quello che serve sapere di una notifica per decidere, senza dipendere da Android. */
data class Avviso(
    val app: String,
    val categoria: String? = null,
    val inCorso: Boolean = false,
    val cancellabile: Boolean = true,
    val conversazione: Boolean = false,
    val aSchermoIntero: Boolean = false,
    val testoNascostoDaAndroid: Boolean = false,
    // l'app scelta in Android per telefonare o per gli SMS: non sempre etichetta le sue notifiche
    val telefonoOSms: Boolean = false,
)

object Regole {
    /** Categorie che non sono distrazioni: qualcuno o qualcosa aspetta una risposta adesso. */
    val PROTETTE = setOf(
        "call", "missed_call", "voicemail", "alarm", "msg", "reminder", "event",
        "navigation", "transport", "stopwatch", "location_sharing", "sys", "err", "car_emergency",
        "car_warning",
    )
    private val DI_SISTEMA = setOf("android", "com.android.systemui")

    fun decidi(a: Avviso, acceso: Boolean, scelta: Scelta?, appPropria: String): Esito = when {
        !acceso || a.app == appPropria || a.app in DI_SISTEMA -> Esito.PASSA
        // Chiamata in corso, musica, navigazione: Android non le lascia togliere, e servono.
        a.inCorso || !a.cancellabile -> Esito.PASSA
        // Android 15 nasconde agli altri i codici di accesso: toglierla farebbe perdere il codice.
        a.testoNascostoDaAndroid -> Esito.PASSA
        scelta == Scelta.PASSA -> Esito.PASSA
        scelta == Scelta.RACCOGLI -> Esito.RACCOGLI
        a.categoria in PROTETTE || a.conversazione || a.aSchermoIntero || a.telefonoOSms -> Esito.PASSA
        else -> Esito.RACCOGLI
    }

    /**
     * Togliere il sommario di un gruppo toglie anche le notifiche che contiene, comprese quelle che
     * devono restare. Si può toccare solo quando sotto non c'è più niente, e mai quello che Android
     * crea da solo: lo toglie Android.
     */
    fun sommarioLibero(gruppo: String, creatoDaAndroid: Boolean, gruppiDelleAltre: Collection<String>) =
        !creatoDaAndroid && gruppo !in gruppiDelleAltre
}
