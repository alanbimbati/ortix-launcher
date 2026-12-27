package it.ortix.launcher.app

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/** [indirizzo] è null finché non esiste una pubblicazione vera: mai un collegamento inventato. */
data class AppOrtix(
    val pacchetto: String,
    val nome: String,
    val frase: String,
    val accanto: String = "",
    val indirizzo: String? = null,
    /** Il file da scaricare, per «Scarica tutte». */
    val apk: String? = null,
    val mb: Int = 0,
)

/** Che cosa si può fare con un'app Ortix. L'interfaccia mostra un pulsante solo per i primi due. */
sealed interface Passo {
    data object Apri : Passo
    data class Scarica(val indirizzo: String) : Passo
    data object InArrivo : Passo
}

/** L'elenco sta tutto in assets/app-ortix.json. */
object CatalogoOrtix {
    const val FILE = "app-ortix.json"

    fun leggi(testo: String, lingua: String): List<AppOrtix> {
        val app = JSONObject(testo).getJSONArray("app")
        return (0 until app.length()).map { app.getJSONObject(it) }.filter { eOrtix(it.getString("nome")) }.map { o ->
            val italiana = o.getString("frase")
            AppOrtix(
                pacchetto = o.getString("pacchetto"),
                nome = o.getString("nome"),
                frase = if (lingua == "it") italiana else o.optString("frase_en").ifEmpty { italiana },
                accanto = o.optString("accanto"),
                indirizzo = o.optString("indirizzo").trim().takeIf(::valido),
                apk = o.optString("apk").trim().takeIf(::valido),
                mb = o.optInt("mb"),
            )
        }
    }

    /** La regola: è un'app Ortix solo se lo dice il suo nome. */
    fun eOrtix(nome: String) = Regex("""\bOrtix\b""").containsMatchIn(nome)

    /** Aggiunge le app Ortix già sul telefono che il catalogo non conosce ancora. */
    fun conInstallate(catalogo: List<AppOrtix>, installate: List<Pair<String, String>>): List<AppOrtix> {
        val note = catalogo.map { it.pacchetto }.toSet()
        return catalogo + installate.filter { (p, nome) -> p !in note && eOrtix(nome) }.map { (p, nome) -> AppOrtix(p, nome, "") }
    }

    /** Un indirizzo vuoto o scritto a metà vale come mancante. */
    private fun valido(indirizzo: String) = Regex("""https://[^\s/]+\.[^\s/]+(/\S*)?""").matches(indirizzo)

    fun tutte(c: Context): List<AppOrtix> =
        leggi(c.assets.open(FILE).use { it.readBytes().decodeToString() }, Locale.getDefault().language)

    fun passo(app: AppOrtix, installata: Boolean): Passo = when {
        installata -> Passo.Apri
        app.indirizzo != null -> Passo.Scarica(app.indirizzo)
        else -> Passo.InArrivo
    }

    /** Quelle che mancano e hanno un file pronto. */
    fun daScaricare(app: List<AppOrtix>, installata: (String) -> Boolean) = app.filter { it.apk != null && !installata(it.pacchetto) }

    /** Prima quello che si può scaricare, poi quello che c'è, in fondo quello che deve arrivare. */
    fun ordinate(app: List<AppOrtix>, installata: (String) -> Boolean): List<Pair<AppOrtix, Passo>> =
        app.map { it to passo(it, installata(it.pacchetto)) }.sortedBy {
            when (it.second) {
                is Passo.Scarica -> 0
                Passo.Apri -> 1
                Passo.InArrivo -> 2
            }
        }
}

/** Che cosa suggerire e dove. Chi è installata o è stata chiusa non compare più. */
class Suggerimenti(catalogo: List<AppOrtix>, installate: Set<String>, chiuse: Set<String>, accesi: Boolean) {
    private val candidate =
        if (accesi) catalogo.filter { it.pacchetto !in installate && it.pacchetto !in chiuse } else emptyList()

    /** In fondo all'elenco delle app. */
    val inFondo: List<Pair<AppOrtix, Passo>> = CatalogoOrtix.ordinate(candidate) { false }

    /**
     * Accanto a un'app dello stesso genere, una sola per app e solo se si può scaricare davvero.
     * [generi]: per ogni genere i pacchetti presenti, per primo quello che Android usa di solito.
     */
    fun accanto(generi: Map<String, List<String>>): Map<String, AppOrtix> {
        val posti = LinkedHashMap<String, AppOrtix>()
        candidate.filter { it.indirizzo != null }.forEach { app ->
            generi[app.accanto]?.firstOrNull { it !in posti }?.let { posti[it] = app }
        }
        return posti
    }
}
