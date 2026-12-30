package it.ortix.launcher.icone

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import it.ortix.launcher.impostazioni
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Il contenuto di appfilter.xml: quale disegno per quale app, e la cornice per le altre. */
data class FiltroIcone(
    val icone: Map<String, String>,
    val sfondi: List<String> = emptyList(),
    val maschera: String? = null,
    val sopra: String? = null,
    val scala: Float = 1f,
) {
    fun disegno(app: String, attivita: String): String? =
        icone["$app/$attivita"] ?: icone.entries.firstOrNull { it.key.startsWith("$app/") }?.value
            ?.takeIf { attivita.isEmpty() }

    companion object {
        private val COMPONENTE = Regex("""ComponentInfo\{([^/}]+)/([^}]+)\}""")

        fun leggi(p: XmlPullParser): FiltroIcone {
            val icone = HashMap<String, String>()
            var sfondi = emptyList<String>()
            var maschera: String? = null
            var sopra: String? = null
            var scala = 1f
            fun immagini() = (0 until p.attributeCount)
                .filter { p.getAttributeName(it).startsWith("img") }.map { p.getAttributeValue(it) }
            while (true) {
                when (p.next()) {
                    XmlPullParser.END_DOCUMENT -> break
                    XmlPullParser.START_TAG -> when (p.name) {
                        "item" -> {
                            val c = COMPONENTE.find(p.getAttributeValue(null, "component").orEmpty())
                            val d = p.getAttributeValue(null, "drawable")
                            if (c != null && !d.isNullOrEmpty()) {
                                val (app, att) = c.destructured
                                icone.putIfAbsent("$app/${if (att.startsWith(".")) app + att else att}", d)
                            }
                        }
                        "iconback" -> sfondi = immagini()
                        "iconmask" -> maschera = immagini().firstOrNull()
                        "iconupon" -> sopra = immagini().firstOrNull()
                        "scale" -> scala = p.getAttributeValue(null, "factor")?.toFloatOrNull()
                            ?.takeIf { it in 0.1f..1.5f } ?: 1f
                    }
                }
            }
            return FiltroIcone(icone, sfondi, maschera, sopra, scala)
        }
    }
}

class PacchettoIcone private constructor(val nome: String, private val res: Resources, private val filtro: FiltroIcone) {

    fun icona(app: String, attivita: String, originale: Drawable?): Drawable? {
        filtro.disegno(app, attivita)?.let { disegno(it) }?.let { return it }
        return originale?.let(::incornicia)
    }

    @SuppressLint("DiscouragedApi")
    private fun disegno(n: String): Drawable? {
        val id = res.getIdentifier(n, "drawable", nome)
        return if (id == 0) null else try {
            ResourcesCompat.getDrawable(res, id, null)
        } catch (_: Exception) {
            null
        }
    }

    /** Le app che il pacchetto non conosce prendono la sua cornice, se ne ha una. */
    private fun incornicia(d: Drawable): Drawable {
        if (filtro.sfondi.isEmpty() && filtro.maschera == null && filtro.sopra == null) return d
        val lato = LATO
        val finale = createBitmap(lato, lato)
        val tela = Canvas(finale)
        val dentro = (lato * filtro.scala).toInt().coerceAtLeast(1)
        val margine = (lato - dentro) / 2f
        val solaIcona = createBitmap(lato, lato)
        Canvas(solaIcona).apply {
            drawBitmap(d.toBitmap(dentro, dentro), margine, margine, null)
            filtro.maschera?.let(::disegno)?.let {
                val fuori = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
                drawBitmap(it.toBitmap(lato, lato, Bitmap.Config.ARGB_8888), 0f, 0f, fuori)
            }
        }
        filtro.sfondi.firstOrNull()?.let(::disegno)?.let {
            tela.drawBitmap(it.toBitmap(lato, lato), 0f, 0f, null)
        }
        tela.drawBitmap(solaIcona, 0f, 0f, null)
        filtro.sopra?.let(::disegno)?.let { tela.drawBitmap(it.toBitmap(lato, lato), 0f, 0f, null) }
        return finale.toDrawable(Resources.getSystem())
    }

    companion object {
        private const val LATO = 192
        private val AZIONI = listOf(
            "org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme"
        )

        @Volatile
        private var corrente: PacchettoIcone? = null

        fun disponibili(c: Context): List<Pair<String, String>> = AZIONI
            .flatMap { runCatching { c.packageManager.queryIntentActivities(Intent(it), 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.packageName }.distinct()
            .map { it to nomeApp(c, it) }.sortedBy { it.second.lowercase() }

        private fun nomeApp(c: Context, app: String) = try {
            c.packageManager.getApplicationInfo(app, 0).loadLabel(c.packageManager).toString()
        } catch (_: Exception) {
            app
        }

        fun corrente(c: Context): PacchettoIcone? {
            val voluto = c.impostazioni.pacchettoIcone
            if (voluto.isEmpty()) return null
            corrente?.takeIf { it.nome == voluto }?.let { return it }
            return synchronized(this) {
                corrente?.takeIf { it.nome == voluto } ?: apri(c, voluto)?.also { corrente = it }
            }
        }

        /** null se il pacchetto non c'è più o non si legge: si torna alle icone normali. */
        @SuppressLint("DiscouragedApi")
        fun apri(c: Context, app: String): PacchettoIcone? = try {
            val res = c.packageManager.getResourcesForApplication(app)
            val id = res.getIdentifier("appfilter", "xml", app)
            val filtro = if (id != 0) {
                res.getXml(id).use { FiltroIcone.leggi(it) }
            } else {
                res.assets.open("appfilter.xml").use { f ->
                    FiltroIcone.leggi(XmlPullParserFactory.newInstance().newPullParser().apply { setInput(f, null) })
                }
            }
            PacchettoIcone(app, res, filtro)
        } catch (_: Exception) {
            null
        }

        fun applica(c: Context, componente: ComponentName, originale: Drawable?): Drawable? =
            corrente(c)?.icona(componente.packageName, componente.className, originale) ?: originale
    }
}
