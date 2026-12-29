package it.ortix.launcher.feeder

/** Un articolo da mostrare nel pannello. [gruppo] sono i nomi dei gruppi, dal più esterno. */
data class Articolo(
    val id: Long, val gruppo: List<String>, val titolo: String, val quando: Long,
    val letto: Boolean = false, val salvato: Boolean = false,
    /** Vuoti con una Libreria fino alla 1.0.14, che non li pubblica. */
    val sito: String = "", val anteprima: String = "", val immagine: Boolean = false
)

/** Quello che la sorgente dà in una lettura. */
data class Lettura(
    val stato: Stato,
    /** I gruppi che la persona ha scelto di mostrare, dentro Libreria. */
    val gruppi: List<List<String>> = emptyList(),
    val articoli: List<Articolo> = emptyList()
) {
    /** MANCA: niente Libreria autentica da leggere. SPENTA: «Mostra nel Launcher» non è acceso. */
    enum class Stato { MANCA, SPENTA, PRONTA }
}

/** La scelta dei gruppi e il gesto, senza Android: si provano da soli. */
object Pannello {
    /** Non vuota anche per i feed senza gruppo, così la scelta si salva. */
    fun chiave(gruppo: List<String>) = if (gruppo.isEmpty()) "\u001d" else gruppo.joinToString("\u001f")

    /** Nessun gruppo scelto vuol dire tutti; un gruppo comprende i suoi sottogruppi. */
    fun filtra(articoli: List<Articolo>, scelti: Set<String>): List<Articolo> {
        val ordinati = articoli.sortedByDescending { it.quando }
        if (scelti.isEmpty()) return ordinati
        return ordinati.filter { a ->
            if (a.gruppo.isEmpty()) chiave(a.gruppo) in scelti
            else (1..a.gruppo.size).any { chiave(a.gruppo.take(it)) in scelti }
        }
    }

    /** Uno scorrimento verso sinistra: abbastanza lungo e più orizzontale che verticale. */
    fun versoSinistra(dx: Float, dy: Float, vx: Float, soglia: Float) =
        dx < -soglia && vx < 0 && -dx > 2 * kotlin.math.abs(dy)
}
