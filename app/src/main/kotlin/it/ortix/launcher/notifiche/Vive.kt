package it.ortix.launcher.notifiche

import android.app.PendingIntent
import java.util.concurrent.CopyOnWriteArraySet

/** Una notifica che è nella tendina, letta in breve dalla Home. */
data class Viva(
    val chiave: String,
    val app: String,
    val gruppo: String,
    val sommario: Boolean,
    val titolo: String,
    val testo: String,
    val quando: Long,
    val quante: Int = 1,
) {
    val inBreve get() = listOf(titolo, testo).filter { it.isNotEmpty() }.joinToString(": ").replace(SPAZI, " ")

    private companion object {
        val SPAZI = Regex("\\s+")
    }
}

/** Le notifiche nella tendina, app per app. Solo in memoria: spento il launcher non ne resta traccia. */
object Vive {
    @Volatile
    var app: Map<String, Viva> = emptyMap()
        private set

    @Volatile
    var aperture: Map<String, PendingIntent> = emptyMap()
        private set
    val ascoltatori = CopyOnWriteArraySet<() -> Unit>()

    fun imposta(nuove: Map<String, Viva>, apre: Map<String, PendingIntent>) {
        aperture = apre
        if (nuove == app) return
        app = nuove
        ascoltatori.forEach { it() }
    }

    /** La più recente di ogni app. Il sommario di un gruppo conta solo se è l'unica traccia. */
    fun perApp(tutte: List<Viva>): Map<String, Viva> {
        val conFigli = tutte.filterNot { it.sommario }.map { it.gruppo }.toSet()
        return tutte.filterNot { it.sommario && it.gruppo in conFigli }.groupBy { it.app }
            .mapValues { (_, sue) -> sue.maxBy { it.quando }.copy(quante = sue.size) }
    }
}
