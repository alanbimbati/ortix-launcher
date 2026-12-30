package it.ortix.launcher.feeder

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import org.fossify.home.BuildConfig
import java.security.MessageDigest

/**
 * Ortix Libreria, dove vive il Feeder. Il Launcher non ha la rete e non legge nulla: sa solo
 * aprire il Feeder dentro la Libreria.
 *
 * Il nome di un fornitore lo può prendere qualunque app dove Libreria manca: si apre solo il
 * pacchetto che ha il certificato di Libreria.
 */
class Libreria(private val context: Context) {

    /** Il pacchetto da aprire, se la Libreria autentica c'è. */
    fun pacchetto(): String? = candidati().firstOrNull(::autentica)

    /** Come sta la Libreria: per la scheda che spiega che cosa manca. */
    fun stato(): Stato = when {
        apri() != null -> Stato.PRONTA
        candidati().any(::installata) -> Stato.VECCHIA
        else -> Stato.MANCA
    }

    /** L'intent che apre il Feeder nella Libreria autentica; null se non c'è o è troppo vecchia. */
    fun apri(): Intent? {
        val vai = Intent(AZIONE_FEEDER).setPackage(pacchetto() ?: return null)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return vai.takeIf { context.packageManager.resolveActivity(it, 0) != null }
    }

    fun icona(): Drawable? = pacchetto()?.let { runCatching { context.packageManager.getApplicationIcon(it) }.getOrNull() }

    private fun installata(pacchetto: String) = runCatching { context.packageManager.getApplicationInfo(pacchetto, 0) }.isSuccess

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

    /** MANCA: non installata. VECCHIA: c'è ma non è autentica o non sa aprire il Feeder. */
    enum class Stato { MANCA, VECCHIA, PRONTA }

    companion object {
        const val PACCHETTO = "dev.ortix.libreria"
        const val AZIONE_FEEDER = "dev.ortix.libreria.action.FEEDER"
        private const val IMPRONTA = "bce7f2281cd956907824ab3061d07e11e8f6517b2f49527f8865b9503e09775c"
    }
}
