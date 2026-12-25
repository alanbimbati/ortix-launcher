package it.ortix.launcher.app

import androidx.annotation.StringRes
import org.fossify.home.R

/** [indirizzo] è null finché non esiste una pubblicazione vera: mai un collegamento inventato. */
data class AppOrtix(val id: String, val nome: String, @StringRes val descrizione: Int, val indirizzo: String? = null)

enum class Stato { INSTALLATA, SCARICABILE, NON_PUBBLICATA }

object CatalogoOrtix {
    val APP = listOf(
        AppOrtix("it.ortix.foto", "Ortix Foto", R.string.ortix_foto),
        AppOrtix("it.ortix.file", "Ortix File", R.string.ortix_file),
        AppOrtix("it.ortix.note", "Ortix Note", R.string.ortix_note),
        AppOrtix("it.ortix.calendario", "Ortix Calendario", R.string.ortix_calendario),
        AppOrtix("it.ortix.telefono", "Ortix Telefono", R.string.ortix_telefono),
        AppOrtix(
            "dev.ortix.scrobbler", "Ortix Scrobbler", R.string.ortix_scrobbler,
            "https://github.com/alanbimbati/ortix-scrobbler/releases/latest"
        ),
        AppOrtix(
            "dev.ortix.libreria", "Libreria Ortix", R.string.ortix_libreria,
            "https://github.com/alanbimbati/libreria-ortix/releases/latest"
        ),
    )

    fun stato(app: AppOrtix, installata: Boolean) = when {
        installata -> Stato.INSTALLATA
        app.indirizzo != null -> Stato.SCARICABILE
        else -> Stato.NON_PUBBLICATA
    }

    /** Prima quello che si può scaricare, poi quello che c'è, in fondo quello che manca. */
    fun ordinate(installata: (String) -> Boolean): List<Pair<AppOrtix, Stato>> =
        APP.map { it to stato(it, installata(it.id)) }.sortedBy {
            when (it.second) {
                Stato.SCARICABILE -> 0
                Stato.INSTALLATA -> 1
                Stato.NON_PUBBLICATA -> 2
            }
        }
}
