package it.ortix.launcher

import android.content.Context
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.notifiche.Scelta

/** Le preferenze aggiunte da Ortix, separate da quelle di Fossify. */
class Impostazioni(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("ortix", Context.MODE_PRIVATE)

    var benvenutoVisto: Boolean
        get() = prefs.getBoolean("benvenuto_visto", false)
        set(v) = prefs.edit().putBoolean("benvenuto_visto", v).apply()

    /** Spento finché l'utente non lo accende: nessuna notifica viene toccata prima. */
    var filtroAcceso: Boolean
        get() = prefs.getBoolean("filtro_acceso", false)
        set(v) = prefs.edit().putBoolean("filtro_acceso", v).apply()

    var puntini: Boolean
        get() = prefs.getBoolean("puntini", true)
        set(v) = prefs.edit().putBoolean("puntini", v).apply()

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

    /** Per la copia: tutto tranne il benvenuto e il filtro, che si riaccende a mano. */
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

    private companion object {
        val NON_COPIATE = setOf("benvenuto_visto", "filtro_acceso")
    }
}

val Context.impostazioni get() = Impostazioni(this)
