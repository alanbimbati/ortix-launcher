package it.ortix.launcher.home

import java.text.Collator
import java.text.Normalizer

/** [nome] è quello che si mostra; [intero] quello che l'app dichiara, con «Ortix» anche quando non lo si mostra. */
data class App(val pacchetto: String, val attivita: String, val nome: String, val intero: String = nome) {
    val chiave get() = "$pacchetto/$attivita"
}

/** Lettere, ordine e ricerca. Tutto qui è puro e si prova senza telefono. */
object Alfabeto {
    const val ALTRO = "#"
    private val SEGNI = Regex("\\p{Mn}+")
    private val STACCHI = Regex("[^\\p{L}\\p{N}]+")

    fun piano(testo: String): String =
        SEGNI.replace(Normalizer.normalize(testo.trim(), Normalizer.Form.NFD), "").lowercase()

    /** «Èlite» sta sotto E; numeri e simboli stanno insieme in fondo. */
    fun lettera(nome: String): String {
        val prima = piano(nome).firstOrNull() ?: return ALTRO
        return if (prima.isLetter()) prima.uppercase().take(1) else ALTRO
    }

    fun ordina(app: List<App>): List<App> {
        val confronto = Collator.getInstance().apply { strength = Collator.SECONDARY }
        return app.map { it to lettera(it.nome) }
            .sortedWith(
                compareBy<Pair<App, String>> { it.second == ALTRO }.thenBy { it.second }
                    .thenComparing({ it.first.nome.trim() }, confronto).thenBy { it.first.chiave }
            ).map { it.first }
    }

    /** Prima i nomi che cominciano così, poi una parola dentro il nome, le iniziali, e infine il resto. */
    fun cerca(app: List<App>, domanda: String): List<App> {
        val d = piano(domanda)
        if (d.isEmpty()) return app
        val stretta = d.replace(STACCHI, "")
        fun posto(scritto: String): Int? {
            val nome = piano(scritto)
            val parole = nome.split(STACCHI).filter { it.isNotEmpty() }
            return when {
                nome.startsWith(d) -> 0
                parole.any { it.startsWith(d) } -> 1
                stretta.length > 1 && parole.joinToString("") { it.take(1) }.startsWith(stretta) -> 2
                d in nome || (stretta.isNotEmpty() && stretta in parole.joinToString("")) -> 3
                else -> null
            }
        }
        return app.mapNotNull { a ->
            // chi nasconde «Ortix» nei nomi trova lo stesso le sue app scrivendolo: dopo quelle trovate per nome
            val posto = posto(a.nome) ?: (if (a.intero != a.nome) posto(a.intero)?.let { it + 4 } else null) ?: return@mapNotNull null
            posto to a
        }.sortedBy { it.first }.map { it.second }
    }
}
