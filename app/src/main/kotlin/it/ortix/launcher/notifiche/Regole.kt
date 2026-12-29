package it.ortix.launcher.notifiche

/**
 * Che cosa l'utente ha deciso per un'app. Nessuna scelta = regole generali.
 * [RACCOGLI] lascia comunque chiamate, sveglie e avvisi di sicurezza; solo [TUTTO] li toglie.
 */
enum class Scelta { PASSA, RACCOGLI, TUTTO }

enum class Esito { PASSA, RACCOGLI }

/** Perché una notifica passa o viene raccolta: lo si mostra nella pagina del filtro. */
enum class Motivo(val esito: Esito) {
    SPENTO(Esito.PASSA),
    DI_SISTEMA(Esito.PASSA),
    IN_CORSO(Esito.PASSA),
    CODICE(Esito.PASSA),
    SCELTA_PASSA(Esito.PASSA),
    URGENTE(Esito.PASSA),
    MESSAGGI(Esito.PASSA),
    IMPEGNI(Esito.PASSA),
    SCELTA_RACCOGLI(Esito.RACCOGLI),
    DISTRATTIVA(Esito.RACCOGLI),
}

/** Come sta il filtro: non basta che l'interruttore sia acceso. */
enum class Stato {
    SPENTO, ATTIVO,

    /** Acceso, ma Android non lascia leggere le notifiche. */
    SENZA_ACCESSO,

    /** Acceso, ma Android blocca l'accesso perché l'app viene da un file: «impostazioni con restrizioni». */
    RISTRETTO,

    /** Acceso e con l'accesso, ma Android non ha collegato il servizio. */
    SCOLLEGATO;

    val fermo get() = this == SENZA_ACCESSO || this == RISTRETTO || this == SCOLLEGATO

    companion object {
        fun di(acceso: Boolean, concesso: Boolean, collegato: Boolean, ristretto: Boolean = false) = when {
            !acceso -> SPENTO
            !concesso && ristretto -> RISTRETTO
            !concesso -> SENZA_ACCESSO
            !collegato -> SCOLLEGATO
            else -> ATTIVO
        }
    }
}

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
    /** Chiamate, sveglie e avvisi di sicurezza: restano anche con «Raccogli» sull'app. */
    val URGENTI = setOf(
        "call", "missed_call", "voicemail", "alarm", "sys", "err", "car_emergency", "car_warning",
    )

    /** Messaggi: qualcuno aspetta una risposta. */
    val MESSAGGI = setOf("msg")

    /** Cose da fare adesso. */
    val IMPEGNI = setOf("reminder", "event", "navigation", "transport", "stopwatch", "location_sharing")

    /** Categorie che non sono distrazioni. */
    val PROTETTE = URGENTI + MESSAGGI + IMPEGNI
    private val DI_SISTEMA = setOf("android", "com.android.systemui")

    // gli avvisi di emergenza della rete (terremoti, allerte): il nome cambia con il produttore
    private fun emergenze(app: String) = "cellbroadcast" in app

    fun motivo(a: Avviso, acceso: Boolean, scelta: Scelta?, appPropria: String): Motivo = when {
        !acceso -> Motivo.SPENTO
        a.app == appPropria || a.app in DI_SISTEMA || emergenze(a.app) -> Motivo.DI_SISTEMA
        // Chiamata in corso, musica, navigazione: Android non le lascia togliere, e servono.
        a.inCorso || !a.cancellabile -> Motivo.IN_CORSO
        // Android 15 nasconde agli altri i codici di accesso: toglierla farebbe perdere il codice.
        a.testoNascostoDaAndroid -> Motivo.CODICE
        scelta == Scelta.PASSA -> Motivo.SCELTA_PASSA
        scelta == Scelta.TUTTO -> Motivo.SCELTA_RACCOGLI
        // Qui non basta «Raccogli»: perdere una chiamata o una sveglia costa più di una distrazione.
        a.categoria in URGENTI || a.aSchermoIntero || a.telefonoOSms -> Motivo.URGENTE
        scelta == Scelta.RACCOGLI -> Motivo.SCELTA_RACCOGLI
        a.categoria in MESSAGGI || a.conversazione -> Motivo.MESSAGGI
        a.categoria in IMPEGNI -> Motivo.IMPEGNI
        else -> Motivo.DISTRATTIVA
    }

    fun decidi(a: Avviso, acceso: Boolean, scelta: Scelta?, appPropria: String): Esito =
        motivo(a, acceso, scelta, appPropria).esito

    /**
     * Per ogni app il motivo che conta di più fra quelli delle sue notifiche rimaste, e quante sono.
     * Quelle di sistema non si elencano: lì non c'è niente da scegliere.
     */
    fun passate(rimaste: List<Pair<String, Motivo>>): List<Triple<String, Motivo, Int>> =
        rimaste.filter { it.second.esito == Esito.PASSA && it.second != Motivo.DI_SISTEMA }.groupBy { it.first }
            .map { (app, sue) -> Triple(app, sue.minOf { it.second }, sue.size) }
            .sortedWith(compareByDescending<Triple<String, Motivo, Int>> { it.third }.thenBy { it.first })

    /**
     * Android blocca l'accesso alle notifiche («impostazioni con restrizioni»)? [modo] è quello di
     * `AppOpsManager` per le restrizioni: 0 consentito (l'utente ha già sbloccato), 1 ignorato, 2 errore,
     * 3 non deciso. Fino ad Android 14 chi è bloccato ha «errore». Da Android 15 resta «non deciso» e conta
     * la [provenienza] dichiarata da chi ha installato: provato sull'emulatore, sono bloccati il file locale (3),
     * il file scaricato (4) e chi non dichiara niente (0); passano il negozio (2) e adb (1).
     */
    fun ristretto(api: Int, modo: Int, provenienza: Int?): Boolean = when {
        api < 33 || modo == 0 -> false
        modo == 1 || modo == 2 -> true
        else -> api >= 35 && provenienza in setOf(0, 3, 4)
    }

    /**
     * Togliere il sommario di un gruppo toglie anche le notifiche che contiene, comprese quelle che
     * devono restare. Si può toccare solo quando sotto non c'è più niente, e mai quello che Android
     * crea da solo: lo toglie Android.
     */
    fun sommarioLibero(gruppo: String, creatoDaAndroid: Boolean, gruppiDelleAltre: Collection<String>) =
        !creatoDaAndroid && gruppo !in gruppiDelleAltre
}
