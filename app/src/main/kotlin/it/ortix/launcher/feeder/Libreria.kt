package it.ortix.launcher.feeder

import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import org.fossify.home.BuildConfig
import org.json.JSONArray
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * La sorgente vera: l'elenco che Ortix Libreria pubblica in sola lettura. Il Launcher non ha la
 * rete e non legge le notifiche: vede solo quello che la persona ha scelto in Libreria, cioè
 * identificativo, titolo, sito, data, prime parole, immagine ridotta, stato e gruppo.
 *
 * Il nome di un fornitore lo può prendere qualunque app dove Libreria manca: si legge solo da
 * quello il cui pacchetto ha il certificato di Libreria. Le letture parlano con un altro
 * processo: fuori dal thread principale.
 */
class Libreria(private val context: Context) {

    /** Il pacchetto da aprire, se la Libreria autentica c'è. */
    fun pacchetto(): String? = candidati().firstOrNull(::autentica)

    fun leggi(): Lettura {
        val pacchetto = pacchetto() ?: return Lettura(Lettura.Stato.MANCA)
        return try {
            val base = Uri.parse("content://$pacchetto.feeder/v1")
            var accesa = false
            val gruppi = righe(Uri.withAppendedPath(base, "gruppi"), { accesa = it }) { percorso(it.getString(0)) }
            val articoli = righe(Uri.withAppendedPath(base, "articoli"), {}) {
                // le colonne dopo «quando» ci sono solo dalle Libreria più nuove
                fun testo(nome: String) = it.getColumnIndex(nome).let { i -> if (i < 0) "" else it.getString(i).orEmpty() }
                val foto = it.getColumnIndex("immagine")
                Articolo(
                    id = it.getLong(0), titolo = it.getString(1).orEmpty().take(300),
                    gruppo = percorso(it.getString(2)), letto = it.getInt(3) == 1,
                    salvato = it.getInt(4) == 1, quando = it.getLong(5),
                    sito = testo("sito").take(120), anteprima = testo("anteprima").take(200),
                    immagine = foto >= 0 && it.getInt(foto) == 1
                )
            }
            if (accesa) Lettura(Lettura.Stato.PRONTA, gruppi, articoli) else Lettura(Lettura.Stato.SPENTA)
        } catch (_: Exception) {
            // Libreria vecchia, che rifiuta o che risponde male: per il pannello è uguale.
            Lettura(Lettura.Stato.MANCA)
        }
    }

    /**
     * L'immagine ridotta di un articolo, dalla sola Libreria autentica. Il file è di un altro
     * processo: si controllano peso e misure prima di aprirlo per intero.
     */
    fun immagine(id: Long): Bitmap? {
        val pacchetto = pacchetto() ?: return null
        return try {
            val uri = Uri.parse("content://$pacchetto.feeder/v1/immagine/$id")
            val byte = context.contentResolver.openFileDescriptor(uri, "r")?.use { file ->
                if (file.statSize !in 1..PESO_IMMAGINE) return null
                FileInputStream(file.fileDescriptor).readBytes()
            } ?: return null
            val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(byte, 0, byte.size, misure)
            if (misure.outWidth !in 1..LATO || misure.outHeight !in 1..LATO * 2) return null
            BitmapFactory.decodeByteArray(byte, 0, byte.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun <T> righe(uri: Uri, accesa: (Boolean) -> Unit, riga: (Cursor) -> T): List<T> =
        context.contentResolver.query(uri, null, null, null, null)!!.use { cursore ->
            accesa(cursore.extras.getBoolean("attivo"))
            val tutte = mutableListOf<T>()
            while (tutte.size < MASSIMO && cursore.moveToNext()) tutte += riga(cursore)
            tutte
        }

    private fun percorso(json: String?): List<String> {
        val nomi = JSONArray(json ?: "[]")
        return List(minOf(nomi.length(), 12)) { nomi.getString(it).take(200) }
    }

    private fun candidati() = listOf(PACCHETTO) + if (BuildConfig.DEBUG) listOf("$PACCHETTO.debug") else emptyList()

    private fun autentica(pacchetto: String): Boolean {
        val fornitore = context.packageManager.resolveContentProvider("$pacchetto.feeder", 0) ?: return false
        if (fornitore.packageName != pacchetto) return false
        val impronta = impronta(pacchetto) ?: return false
        // La build di prova è accettata solo da un Launcher di prova firmato come lei.
        return if (pacchetto == PACCHETTO) impronta == IMPRONTA else impronta == impronta(context.packageName)
    }

    private fun impronta(pacchetto: String): String? = try {
        val firme = if (Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(pacchetto, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pacchetto, PackageManager.GET_SIGNATURES).signatures
        }
        firme?.singleOrNull()?.let { firma ->
            MessageDigest.getInstance("SHA-256").digest(firma.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private companion object {
        const val PACCHETTO = "dev.ortix.libreria"
        const val IMPRONTA = "bce7f2281cd956907824ab3061d07e11e8f6517b2f49527f8865b9503e09775c"
        const val MASSIMO = 500
        const val PESO_IMMAGINE = 128 * 1024L
        const val LATO = 640
    }
}
