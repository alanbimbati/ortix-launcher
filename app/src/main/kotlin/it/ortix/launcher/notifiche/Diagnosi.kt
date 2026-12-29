package it.ortix.launcher.notifiche

/**
 * Quello che serve per capire da lontano perché il filtro non lavora. Si copia e si incolla a chi aiuta:
 * per questo è in italiano in ogni lingua, e dentro non ci sono nomi di app dell'utente né testi di notifiche.
 */
data class Diagnosi(
    val versione: String,
    val codice: Int,
    val android: String,
    val api: Int,
    val telefono: String,
    /** Il pacchetto di chi ha installato il launcher; vuoto se Android non lo dice. */
    val installatoDa: String,
    /** `PackageInstaller.PACKAGE_SOURCE_*`; null se Android non lo dice. */
    val provenienza: Int? = null,
    val home: Boolean,
    val filtroAcceso: Boolean,
    val accesso: Boolean,
    /** null: Android non lo lascia leggere. */
    val ristretto: Boolean?,
    val collegato: Boolean,
    /** Da quanti minuti il servizio si è collegato l'ultima volta; null se mai. */
    val minutiDalCollegamento: Long?,
    val batteriaSenzaLimiti: Boolean,
    val raccolteOra: Int,
    val raccolteInTutto: Int,
    val nellaTendina: Int,
) {
    val stato get() = Stato.di(filtroAcceso, accesso, collegato, ristretto == true)

    private val passo
        get() = when (stato) {
            Stato.SPENTO -> "accendere il filtro nel launcher"
            Stato.RISTRETTO -> "consentire le impostazioni con restrizioni, poi dare l'accesso alle notifiche"
            Stato.SENZA_ACCESSO -> "dare l'accesso alle notifiche"
            Stato.SCOLLEGATO -> "Android non ha collegato il servizio"
            Stato.ATTIVO -> "nessuno, il filtro lavora"
        }

    private companion object {
        val PROVENIENZE = mapOf(0 to "provenienza non dichiarata", 1 to "altro", 2 to "negozio", 3 to "file locale", 4 to "file scaricato")
    }

    fun testo(): String {
        fun si(v: Boolean) = if (v) "sì" else "no"
        val quando = when {
            collegato -> ""
            minutiDalCollegamento == null -> " (mai collegato)"
            else -> " (ultima volta $minutiDalCollegamento min fa)"
        }
        return listOf(
            "Ortix Launcher $versione ($codice), diagnosi del filtro",
            "Android $android (API $api), $telefono",
            "Installato da: ${installatoDa.ifEmpty { "non si sa" }} (${PROVENIENZE[provenienza] ?: "provenienza non nota"})",
            "Launcher predefinito: ${si(home)}",
            "Filtro acceso: ${si(filtroAcceso)}",
            "Accesso alle notifiche: ${si(accesso)}",
            "Impostazioni con restrizioni: ${ristretto?.let(::si) ?: "non si sa"}",
            "Servizio collegato: ${si(collegato)}$quando",
            "Batteria senza limiti: ${si(batteriaSenzaLimiti)}",
            "Notifiche raccolte: $raccolteOra adesso, $raccolteInTutto in tutto",
            "Rimaste nella tendina: $nellaTendina",
            "Passo che manca: $passo",
        ).joinToString("\n")
    }
}
