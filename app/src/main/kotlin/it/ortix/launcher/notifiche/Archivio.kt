package it.ortix.launcher.notifiche

import android.app.PendingIntent
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

data class Raccolta(
    val chiave: String,
    val app: String,
    val gruppo: String,
    val sommarioDiGruppo: Boolean,
    val titolo: String,
    val testo: String,
    val quando: Long,
    val letta: Boolean = false,
)

/** L'elenco delle notifiche raccolte. Tutto qui è puro e si prova senza telefono. */
object Elenco {
    const val MASSIMO = 300
    const val DURATA = 7L * 24 * 60 * 60 * 1000

    fun aggiungi(elenco: List<Raccolta>, nuova: Raccolta): List<Raccolta> {
        val stessoGruppo = { r: Raccolta ->
            nuova.gruppo.isNotEmpty() && r.app == nuova.app && r.gruppo == nuova.gruppo
        }
        // Il titolo generale di un gruppo ripete le notifiche che contiene: conta solo se è da solo.
        if (nuova.sommarioDiGruppo && elenco.any { stessoGruppo(it) && !it.sommarioDiGruppo && !it.letta }) {
            return elenco
        }
        val resto = elenco.filterNot {
            // un aggiornamento prende il posto della precedente, se non era già stata letta
            (it.chiave == nuova.chiave && !it.letta) ||
                (!nuova.sommarioDiGruppo && it.sommarioDiGruppo && stessoGruppo(it))
        }
        return pulisci(listOf(nuova) + resto, nuova.quando)
    }

    fun pulisci(elenco: List<Raccolta>, adesso: Long) =
        elenco.filter { adesso - it.quando < DURATA }.sortedByDescending { it.quando }.take(MASSIMO)

    /** App con più notifiche per prima, dentro ognuna la più recente per prima. */
    fun perApp(elenco: List<Raccolta>): List<Pair<String, List<Raccolta>>> =
        elenco.groupBy { it.app }.toList()
            .sortedWith(compareByDescending<Pair<String, List<Raccolta>>> { it.second.size }.thenBy { it.first })

    fun scrivi(elenco: List<Raccolta>): String = JSONArray().apply {
        elenco.forEach {
            put(
                JSONObject().put("k", it.chiave).put("a", it.app).put("g", it.gruppo)
                    .put("s", it.sommarioDiGruppo).put("t", it.titolo).put("x", it.testo)
                    .put("q", it.quando).put("l", it.letta)
            )
        }
    }.toString()

    fun leggi(testo: String): List<Raccolta> = try {
        val a = JSONArray(testo)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Raccolta(
                o.getString("k"), o.getString("a"), o.optString("g"), o.optBoolean("s"),
                o.optString("t"), o.optString("x"), o.getLong("q"), o.optBoolean("l")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

/** Conserva le notifiche raccolte sul telefono, fuori dalle copie di Android. */
object Archivio {
    private var elenco: List<Raccolta>? = null

    /** Per aprire la notifica come avrebbe fatto la tendina. Vale finché il launcher resta acceso. */
    val aperture = ConcurrentHashMap<String, PendingIntent>()
    val ascoltatori = CopyOnWriteArraySet<() -> Unit>()

    private fun file(c: Context) = File(c.noBackupFilesDir, "notifiche.json")

    @Synchronized
    fun tutte(c: Context): List<Raccolta> {
        val letto = elenco ?: file(c).let { if (it.exists()) Elenco.leggi(it.readText()) else emptyList() }
        return Elenco.pulisci(letto, System.currentTimeMillis()).also { elenco = it }
    }

    fun nonLette(c: Context) = tutte(c).count { !it.letta }

    fun aggiungi(c: Context, r: Raccolta): Boolean = cambia(c) { Elenco.aggiungi(it, r) }
    fun segnaLette(c: Context) = cambia(c) { e -> e.map { it.copy(letta = true) } }
    fun togli(c: Context, r: Raccolta) = cambia(c) { e -> e - r }
    fun svuota(c: Context) = cambia(c) { emptyList() }

    /** @return false se la scrittura non è riuscita: chi chiama non deve togliere la notifica. */
    @Synchronized
    private fun cambia(c: Context, f: (List<Raccolta>) -> List<Raccolta>): Boolean {
        val prima = tutte(c)
        val dopo = f(prima)
        if (dopo == prima) return true
        try {
            val destinazione = file(c)
            val provvisorio = File(destinazione.path + ".tmp")
            provvisorio.writeText(Elenco.scrivi(dopo))
            if (!provvisorio.renameTo(destinazione)) return false
        } catch (_: java.io.IOException) {
            return false
        }
        elenco = dopo
        aperture.keys.retainAll(dopo.map { it.chiave }.toSet())
        ascoltatori.forEach { it() }
        return true
    }
}
