package it.ortix.launcher

import android.content.Context
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.notifiche.Scelta
import kotlin.reflect.KProperty

/** Le preferenze aggiunte da Ortix, separate da quelle di Fossify. */
class Impostazioni(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("ortix", Context.MODE_PRIVATE)

    /** I preferiti della 0.1.0 sono già diventati un elenco. */
    var elencoPronto by Acceso("elenco_pronto", false)

    /** L'utente ha visto la pagina dei preferiti, l'unica del primo avvio. */
    var preferitiScelti by Acceso("preferiti_scelti", false)

    /** Spento finché l'utente non lo accende: nessuna notifica viene toccata prima. */
    var filtroAcceso by Acceso("filtro_acceso", false)

    /** Alla proposta del filtro nella Home si risponde una volta sola; vale anche averlo toccato a mano. */
    var chiestoFiltro by Acceso("chiesto_filtro", false)
    var puntini by Acceso("puntini", true)

    /** Quante notifiche ha tolto il filtro da quando c'è questo conto: serve alla diagnosi. */
    var raccolteInTutto: Int
        get() = prefs.getInt("raccolte_in_tutto", 0)
        set(v) = prefs.edit().putInt("raccolte_in_tutto", v).apply()

    /** Quando Android ha collegato il servizio l'ultima volta, in millisecondi; 0 se mai. */
    var collegatoIl: Long
        get() = prefs.getLong("collegato_il", 0)
        set(v) = prefs.edit().putLong("collegato_il", v).apply()

    /** Il testo delle notifiche sotto i preferiti. */
    var anteprime by Acceso("anteprime", true)
    var musica by Acceso("musica", true)
    var alfabetoASinistra by Acceso("alfabeto_a_sinistra", false)
    var alfabeto by Acceso("alfabeto", true)
    var nomiNellaHome by Acceso("nomi_home", true)
    var nomiNellElenco by Acceso("nomi_elenco", true)

    /** Vale solo se Android lascia leggere il calendario. */
    var eventi by Acceso("eventi", true)

    /** Alle due domande della Home si risponde una volta sola. */
    var chiestoCalendario by Acceso("chiesto_calendario", false)
    var chiestaMusica by Acceso("chiesta_musica", false)
    var suggerimenti by Acceso("suggerimenti_ortix", true)

    /** La raccolta di sfondi si propone una volta sola. */
    var chiestoSfondo by Acceso("chiesto_sfondo", false)

    /** «id:numero»: il numero è quello che Android dà a ogni sfondo, e cambia se lo cambia qualcun altro. */
    var sfondoOrtix: String
        get() = prefs.getString("sfondo_ortix", "").orEmpty()
        set(v) = prefs.edit().putString("sfondo_ortix", v).apply()

    /** In dp. */
    var altezzaWidget: Int
        get() = prefs.getString("altezza_widget", null)?.toIntOrNull() ?: 0
        set(v) = prefs.edit().putString("altezza_widget", v.toString()).apply()

    /** Il testo si legge su qualunque foto, ma la foto quasi sparisce. */
    var sfondoCoperto by Acceso("sfondo_coperto", false)
    var iconeTonde by Acceso("icone_tonde", true)
    var vibrazione by Acceso("vibrazione_alfabeto", true)

    /** Dove comincia l'orologio, in centesimi dell'altezza. */
    var altezzaOrologio: Int
        get() = prefs.getString("altezza_orologio", null)?.toIntOrNull()?.coerceIn(0, 60) ?: 15
        set(v) = prefs.edit().putString("altezza_orologio", v.toString()).apply()

    /** Lato delle icone, in dp. */
    var icona: Int
        get() = prefs.getString("icona", null)?.toIntOrNull()?.coerceIn(ICONE.first(), ICONE.last()) ?: ICONA
        set(v) = prefs.edit().putString("icona", v.toString()).apply()

    /** Una famiglia di Android, [Carattere.FILE] oppure niente. */
    var carattere: String
        get() = prefs.getString("carattere", "").orEmpty()
        set(v) = prefs.edit().putString("carattere", v).apply()

    /** Quanti minuti prima compare un evento. */
    var anticipoEventi: Int
        get() = prefs.getString("anticipo_eventi", null)?.toIntOrNull() ?: 120
        set(v) = prefs.edit().putString("anticipo_eventi", v.toString()).apply()

    /** I gruppi del Feeder mostrati nel pannello; nessuno vuol dire tutti. */
    var gruppiFeeder: Set<String>
        get() = prefs.getString("gruppi_feeder", "").orEmpty().split('\u001e').filter { it.isNotEmpty() }.toSet()
        set(v) = prefs.edit().putString("gruppi_feeder", v.joinToString("\u001e")).apply()

    /** Le app Ortix che l'utente non vuole più vedersi suggerire. */
    val suggerimentiChiusi: Set<String>
        get() = prefs.all.filter { it.key.startsWith(CHIUSO) && it.value == true }.keys.map { it.removePrefix(CHIUSO) }.toSet()

    fun chiudiSuggerimento(app: String) = prefs.edit().putBoolean(CHIUSO + app, true).apply()

    fun riapriSuggerimenti() = prefs.edit().apply { suggerimentiChiusi.forEach { remove(CHIUSO + it) } }.apply()

    var pacchettoIcone: String
        get() = prefs.getString("pacchetto_icone", "").orEmpty()
        set(v) = prefs.edit().putString("pacchetto_icone", v).apply()

    fun azione(gesto: Gesto): Azione =
        Azione.entries.firstOrNull { it.name == prefs.getString("gesto_${gesto.name}", null) }
            ?: gesto.predefinita

    fun appDelGesto(gesto: Gesto): String = prefs.getString("gesto_app_${gesto.name}", "").orEmpty()

    fun impostaGesto(gesto: Gesto, azione: Azione, app: String = "") = prefs.edit()
        .putString("gesto_${gesto.name}", azione.name)
        .putString("gesto_app_${gesto.name}", app)
        .apply()

    fun scelta(app: String): Scelta? =
        Scelta.entries.firstOrNull { it.name == prefs.getString("scelta_$app", null) }

    fun impostaScelta(app: String, scelta: Scelta?) = prefs.edit().apply {
        if (scelta == null) remove("scelta_$app") else putString("scelta_$app", scelta.name)
    }.apply()

    /** Per la copia: tutto tranne il primo avvio e il filtro, che si riaccende a mano. */
    fun esporta(): Map<String, Any?> = prefs.all.filterKeys { it !in NON_COPIATE }

    fun importa(valori: Map<String, Any?>) {
        prefs.edit().apply {
            valori.forEach { (k, v) ->
                if (k in NON_COPIATE) return@forEach
                when (v) {
                    is Boolean -> putBoolean(k, v)
                    is String -> putString(k, v)
                }
            }
        }.apply()
    }

    private inner class Acceso(private val nome: String, private val allInizio: Boolean) {
        operator fun getValue(a: Any?, p: KProperty<*>) = prefs.getBoolean(nome, allInizio)
        operator fun setValue(a: Any?, p: KProperty<*>, v: Boolean) = prefs.edit().putBoolean(nome, v).apply()
    }

    companion object {
        const val ICONA = 40
        val ICONE = listOf(28, 34, ICONA, 50, 62, 76)
        private const val CHIUSO = "ortix_chiuso_"
        private val NON_COPIATE = setOf("sfondo_ortix", "chiesto_sfondo", "chiesto_calendario", "chiesta_musica", "chiesto_filtro", "benvenuto_visto", "elenco_pronto", "preferiti_scelti", "filtro_acceso", "raccolte_in_tutto", "collegato_il")
    }
}

val Context.impostazioni get() = Impostazioni(this)
