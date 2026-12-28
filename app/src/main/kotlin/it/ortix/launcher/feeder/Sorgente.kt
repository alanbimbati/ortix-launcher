package it.ortix.launcher.feeder

/** Un articolo da mostrare nel pannello. [gruppo] sono i nomi dei gruppi, dal più esterno. */
data class Articolo(val id: Long, val gruppo: List<String>, val feed: String, val titolo: String, val quando: Long)

/**
 * Da dove arrivano gli articoli. Oggi c'è solo [Sintetica]: quella vera (Ortix Libreria) si
 * collega quando il contratto dei dati è approvato e verificato. Le notifiche di Android non
 * sono una sorgente.
 */
interface Sorgente {
    /** Vero se quello che si vede è inventato: il pannello lo scrive. */
    val diProva: Boolean
    fun gruppi(): List<List<String>>

    /** Da leggere, i più nuovi per primi. */
    fun daLeggere(): List<Articolo>
}

object Sintetica : Sorgente {
    override val diProva = true
    override fun gruppi() = listOf(listOf("Notizie"), listOf("Notizie", "Locali"), listOf("Tecnica"), listOf("Orto"))

    override fun daLeggere() = listOf(
        Articolo(1, listOf("Notizie"), "Gazzetta di prova", "Il ponte finto riapre lunedì", 6),
        Articolo(2, listOf("Notizie", "Locali"), "Voce del borgo inventato", "Mercato spostato in piazza Immaginaria", 5),
        Articolo(3, listOf("Tecnica"), "Bit di fantasia", "Un compilatore che non esiste, spiegato bene", 4),
        Articolo(4, listOf("Orto"), "L'orto che non c'è", "Quando seminare le fave finte", 3),
        Articolo(5, emptyList(), "Feed senza gruppo", "Un articolo sciolto, solo per prova", 2),
        Articolo(6, listOf("Tecnica"), "Bit di fantasia", "Secondo articolo tecnico inventato", 1),
    )
}

/** La scelta dei gruppi e il gesto, senza Android: si provano da soli. */
object Pannello {
    fun chiave(gruppo: List<String>) = gruppo.joinToString("\u001f")

    /** Nessun gruppo scelto vuol dire tutti; un gruppo comprende i suoi sottogruppi. */
    fun filtra(articoli: List<Articolo>, scelti: Set<String>): List<Articolo> {
        val ordinati = articoli.sortedByDescending { it.quando }
        if (scelti.isEmpty()) return ordinati
        return ordinati.filter { a -> (1..a.gruppo.size).any { chiave(a.gruppo.take(it)) in scelti } }
    }

    /** Uno scorrimento verso sinistra: abbastanza lungo e più orizzontale che verticale. */
    fun versoSinistra(dx: Float, dy: Float, vx: Float, soglia: Float) =
        dx < -soglia && vx < 0 && -dx > 2 * kotlin.math.abs(dy)
}
