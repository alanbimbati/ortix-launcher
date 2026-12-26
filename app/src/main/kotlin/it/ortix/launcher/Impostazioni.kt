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
    var puntini by Acceso("puntini", true)

    /** Il testo delle notifiche sotto i preferiti. */
    var anteprime by Acceso("anteprime", true)
    var musica by Acceso("musica", true)
    var alfabetoASinistra by Acceso("alfabeto_a_sinistra", false)
    var suggerimenti by Acceso("suggerimenti_ortix", true)

    /** In dp. */
    var altezzaWidget: Int
        get() = prefs.getString("altezza_widget", null)?.toIntOrNull() ?: 0
        set(v) = prefs.edit().putString("altezza_widget", v.toString()).apply()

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

    private companion object {
        const val CHIUSO = "ortix_chiuso_"
        val NON_COPIATE = setOf("benvenuto_visto", "elenco_pronto", "preferiti_scelti", "filtro_acceso")
    }
}

val Context.impostazioni get() = Impostazioni(this)
