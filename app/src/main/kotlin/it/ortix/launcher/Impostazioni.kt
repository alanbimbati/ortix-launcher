package it.ortix.launcher

import android.content.Context
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.gesti.VersoFeeder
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

    /** «Ortix Note» oppure «Note»: vale dove il launcher scrive il nome di un'app. */
    var ortixNeiNomi by Acceso("ortix_nei_nomi", true)

    /** La domanda nella Home sulle cartelle suggerite è già stata fatta. */
    var chiesteCartelle by Acceso("chieste_cartelle", false)

    /** I nomi delle [it.ortix.launcher.home.Categoria] che la persona non vuole vedersi proporre. */
    var cartelleScartate: Set<String>
        get() = prefs.getString("cartelle_scartate", "").orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
        set(v) = prefs.edit().putString("cartelle_scartate", v.joinToString(",")).apply()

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
            // Ortix Libreria parte da Android 8: sotto, il gesto del Feeder nasce spento (si accende da Gesti)
            ?: gesto.predefinita.takeUnless { it == Azione.FEEDER && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O }
            ?: Azione.NESSUNA

    /** Il gesto di lato scelto per il Feeder; null se spento. */
    var versoFeeder: Gesto?
        get() = VersoFeeder.scelto(azione(Gesto.SINISTRA), azione(Gesto.DESTRA))
        set(v) {
            listOf(Gesto.SINISTRA, Gesto.DESTRA).forEach {
                if (it == v) impostaGesto(it, Azione.FEEDER) else if (azione(it) == Azione.FEEDER) impostaGesto(it, Azione.NESSUNA)
            }
        }

    /** Una volta sola, dalla 0.8.1: vedi [VersoFeeder.passaADestra]. */
    fun passaFeederADestra() {
        if (prefs.getBoolean("feeder_a_destra", false)) return
        val (sinistra, destra) = VersoFeeder.passaADestra(
            prefs.getString("gesto_${Gesto.SINISTRA.name}", null), prefs.getString("gesto_${Gesto.DESTRA.name}", null)
        )
        prefs.edit().apply {
            if (sinistra != null) putString("gesto_${Gesto.SINISTRA.name}", sinistra)
            if (destra != null) putString("gesto_${Gesto.DESTRA.name}", destra)
            putBoolean("feeder_a_destra", true)
        }.apply()
    }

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
    fun esporta(): Map<String, Any?> = prefs.all.filterKeys { !nonCopiata(it) }

    private fun nonCopiata(chiave: String) = chiave in NON_COPIATE || chiave.startsWith(CARTELLA)

    private fun testo(nome: String) = prefs.getString(CARTELLA + nome, "").orEmpty()
    private fun testo(nome: String, v: String) = prefs.edit().putString(CARTELLA + nome, v).apply()

    /** Quattro lettere a caso che distinguono la copia di questo telefono da quella di uno uguale. */
    var siglaCopia: String
        get() = testo("sigla")
        set(v) = testo("sigla", v)

    /** L'impronta dell'ultima copia scritta nella cartella di Ortix, e quando. */
    var improntaCopia: String
        get() = testo("impronta")
        set(v) = testo("impronta", v)
    var copiaIl: Long
        get() = prefs.getLong(CARTELLA + "il", 0)
        set(v) = prefs.edit().putLong(CARTELLA + "il", v).apply()

    /** La cartella di Ortix è stata assegnata almeno una volta: solo allora la Home ci scrive da sola. */
    var cartellaUsata by Acceso(CARTELLA + "usata", false)

    /** La pagina «Sincronizzazione» è stata aperta: la proposta in cima alle impostazioni non serve più. */
    var sincronizzazioneVista by Acceso(CARTELLA + "vista", false)

    /** Le copie degli altri telefoni già mostrate. */
    var copieViste: Set<String>
        get() = testo("copie_viste").split('\n').filter { it.isNotEmpty() }.toSet()
        set(v) = testo("copie_viste", v.joinToString("\n"))

    /** Ripiego: la cartella scelta a mano quando Ortix non dà l'accesso, e per quale percorso vale. */
    var cartellaScelta: String
        get() = testo("scelta")
        set(v) = testo("scelta", v)
    var percorsoScelta: String
        get() = testo("percorso_scelta")
        set(v) = testo("percorso_scelta", v)

    fun importa(valori: Map<String, Any?>) {
        prefs.edit().apply {
            valori.forEach { (k, v) ->
                if (nonCopiata(k)) return@forEach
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
        private const val CARTELLA = "cartella_ortix_"
        private val NON_COPIATE = setOf("sfondo_ortix", "chiesto_sfondo", "chieste_cartelle", "chiesto_calendario", "chiesta_musica", "chiesto_filtro", "benvenuto_visto", "elenco_pronto", "preferiti_scelti", "filtro_acceso", "raccolte_in_tutto", "collegato_il")
    }
}

val Context.impostazioni get() = Impostazioni(this)
