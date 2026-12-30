package it.ortix.launcher.copia

import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.helpers.ITEM_TYPE_SHORTCUT
import org.fossify.home.helpers.ITEM_TYPE_WIDGET
import org.fossify.home.models.HiddenIcon
import org.fossify.home.models.HomeScreenGridItem
import org.json.JSONArray
import org.json.JSONObject

data class Contenuto(
    val elementi: List<HomeScreenGridItem>,
    val nascoste: List<HiddenIcon>,
    val ortix: Map<String, Any?>,
    /** Il modello del telefono che l'ha scritta; vuoto nelle copie a mano e in quelle vecchie. */
    val dispositivo: String = "",
    /** Quando, in millisecondi; 0 se non si sa. */
    val salvata: Long = 0,
)

data class Ripristino(val elementi: List<HomeScreenGridItem>, val widgetSaltati: Int, val appMancanti: Int, val collegamentiSaltati: Int)

class CopiaNonValida(motivo: String) : Exception(motivo)

/** La disposizione in un file leggibile. Le immagini dei collegamenti restano sul telefono. */
object Copia {
    private const val TIPO = "ortix-launcher"

    // 1 = griglia della 0.1.0, 2 = elenco. Si leggono tutte e due: a metterle in ordine pensa Disposizione
    private const val VERSIONE = 2

    fun scrivi(c: Contenuto): String = JSONObject()
        .put("tipo", TIPO).put("versione", VERSIONE)
        .put("elementi", JSONArray(c.elementi.map { e ->
            JSONObject().put("id", e.id).put("left", e.left).put("top", e.top).put("right", e.right)
                .put("bottom", e.bottom).put("page", e.page).put("app", e.packageName)
                .put("activity", e.activityName).put("title", e.title).put("type", e.type)
                .put("class", e.className).put("shortcut", e.shortcutId).put("docked", e.docked)
                .put("parent", e.parentId ?: JSONObject.NULL)
        }))
        .put("nascoste", JSONArray(c.nascoste.map {
            JSONObject().put("app", it.packageName).put("activity", it.activityName).put("title", it.title)
        }))
        .put("ortix", JSONObject(c.ortix))
        .apply { if (c.dispositivo.isNotEmpty()) put("dispositivo", c.dispositivo) }
        .apply { if (c.salvata > 0) put("salvata", c.salvata) }
        .toString(2)

    fun leggi(testo: String): Contenuto = try {
        val o = JSONObject(testo)
        if (o.optString("tipo") != TIPO) throw CopiaNonValida("tipo")
        if (o.getInt("versione") > VERSIONE) throw CopiaNonValida("versione")
        Contenuto(
            elementi = o.getJSONArray("elementi").oggetti().map {
                HomeScreenGridItem(
                    id = it.getLong("id"), left = it.getInt("left"), top = it.getInt("top"),
                    right = it.getInt("right"), bottom = it.getInt("bottom"), page = it.getInt("page"),
                    packageName = it.getString("app"), activityName = it.getString("activity"),
                    title = it.getString("title"), type = it.getInt("type"), className = it.getString("class"),
                    widgetId = -1, shortcutId = it.getString("shortcut"), docked = it.getBoolean("docked"),
                    parentId = if (it.isNull("parent")) null else it.getLong("parent"),
                )
            },
            nascoste = o.getJSONArray("nascoste").oggetti().map {
                HiddenIcon(null, it.getString("app"), it.getString("activity"), it.getString("title"))
            },
            ortix = o.getJSONObject("ortix").let { n -> n.keys().asSequence().associateWith { n.get(it) } },
            dispositivo = o.optString("dispositivo"),
            salvata = o.optLong("salvata"),
        )
    } catch (e: org.json.JSONException) {
        throw CopiaNonValida(e.message.orEmpty())
    }

    private fun JSONArray.oggetti() = (0 until length()).map { getJSONObject(it) }

    /** Che cosa si può rimettere su questo telefono, contando quello che manca. */
    fun prepara(
        elementi: List<HomeScreenGridItem>,
        installata: (String) -> Boolean,
        collegamento: (HomeScreenGridItem) -> Boolean,
    ): Ripristino {
        var widget = 0
        var mancanti = 0
        var collegamenti = 0
        val buoni = elementi.filter {
            when (it.type) {
                ITEM_TYPE_WIDGET -> false.also { widget++ }
                ITEM_TYPE_ICON -> installata(it.packageName).also { ok -> if (!ok) mancanti++ }
                ITEM_TYPE_SHORTCUT -> collegamento(it).also { ok -> if (!ok) collegamenti++ }
                ITEM_TYPE_FOLDER -> true
                else -> false
            }
        }
        val cartelle = buoni.filter { it.type == ITEM_TYPE_FOLDER }.map { it.id }.toSet()
        val pieni = buoni.mapNotNull { it.parentId }.toSet()
        val validi = buoni.filter {
            // via le cartelle rimaste vuote e quello che stava in una cartella che non c'è
            if (it.type == ITEM_TYPE_FOLDER) it.id in pieni else it.parentId == null || it.parentId in cartelle
        }
        return Ripristino(validi, widget, mancanti, collegamenti)
    }
}
