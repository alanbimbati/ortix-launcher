package it.ortix.launcher.home

import android.content.Context
import it.ortix.launcher.impostazioni
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.models.HomeScreenGridItem

/** Il nome con cui si mostra un'app. Tutto qui è puro e si prova senza telefono. */
object Nomi {
    private val DAVANTI = Regex("""^\s*Ortix\b[\s·:–-]*""", RegexOption.IGNORE_CASE)
    private val IN_FONDO = Regex("""[\s·:–-]*\bOrtix\s*$""", RegexOption.IGNORE_CASE)

    /**
     * Con [conOrtix] spento «Ortix Note» diventa «Note» e «Wallet Ortix» diventa «Wallet». Un nome che
     * è solo «Ortix» resta com'è, e «Ortix» in mezzo a un nome non si tocca.
     */
    fun mostra(nome: String, conOrtix: Boolean): String {
        if (conOrtix) return nome
        val senza = nome.replace(DAVANTI, "").replace(IN_FONDO, "").trim()
        return if (senza.isEmpty()) nome else senza.replaceFirstChar { it.uppercase() }
    }
}

/** Il nome di un preferito come va scritto: solo le app seguono la scelta su «Ortix», cartelle e scorciatoie no. */
fun Context.nomeDi(e: HomeScreenGridItem): String =
    if (e.type == ITEM_TYPE_ICON) Nomi.mostra(e.title, impostazioni.ortixNeiNomi) else e.title
