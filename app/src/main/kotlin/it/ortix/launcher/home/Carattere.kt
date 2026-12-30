package it.ortix.launcher.home

import android.os.Build
import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.widget.TextView
import it.ortix.launcher.impostazioni
import org.fossify.home.R
import java.io.File

/** Il carattere dei testi della Home: uno di Android oppure un file dell'utente. */
object Carattere {
    const val FILE = "file"
    private const val MASSIMO = 20 * 1024 * 1024

    val FAMIGLIE = listOf(
        "" to R.string.carattere_sistema, "sans-serif-light" to R.string.carattere_leggero, "sans-serif-condensed" to R.string.carattere_stretto,
        "serif" to R.string.carattere_grazie, "monospace" to R.string.carattere_macchina, "casual" to R.string.carattere_mano,
    )

    private var letto: Pair<String, Typeface?>? = null

    private fun file(c: Context) = File(c.filesDir, "carattere")

    /** null = quello di Android. Un file sparito o rovinato vale come nessuna scelta. */
    fun scelto(c: Context): Typeface? {
        val nome = c.impostazioni.carattere
        letto?.let { if (it.first == nome) return it.second }
        val t = when (nome) {
            "" -> null
            FILE -> leggi(file(c))
            else -> Typeface.create(nome, Typeface.NORMAL)
        }
        letto = nome to t
        return t
    }

    private fun leggi(f: File): Typeface? = if (!f.exists()) null else runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Typeface.Builder(f).build() else Typeface.createFromFile(f)
    }.getOrNull()

    /** Prova il file prima di tenerlo. Da chiamare fuori dal filo dell'interfaccia. */
    fun importa(c: Context, da: Uri): Boolean {
        val prova = File(c.cacheDir, "carattere")
        return try {
            c.contentResolver.openInputStream(da)!!.use { i ->
                prova.outputStream().use { o ->
                    val pezzo = ByteArray(64 * 1024)
                    var tutto = 0
                    while (true) {
                        val n = i.read(pezzo)
                        if (n < 0) break
                        tutto += n
                        if (tutto > MASSIMO) return false
                        o.write(pezzo, 0, n)
                    }
                }
            }
            if (leggi(prova) == null) return false
            prova.copyTo(file(c), overwrite = true)
            c.impostazioni.carattere = FILE
            letto = null
            true
        } catch (_: Exception) {
            false
        } finally {
            prova.delete()
        }
    }
}

fun TextView.scrivi(t: Typeface?, grassetto: Boolean = false) {
    typeface = if (grassetto) Typeface.create(t ?: Typeface.DEFAULT, Typeface.BOLD) else t ?: Typeface.DEFAULT
}
