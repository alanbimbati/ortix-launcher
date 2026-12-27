package it.ortix.launcher.sfondi

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.WindowManager
import androidx.core.graphics.createBitmap
import it.ortix.launcher.impostazioni
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Uno sfondo della raccolta. La pianta è un'immagine con la trasparenza, il fondo una piccola mappa di colori: insieme
 * riempiono qualunque schermo, con la pianta sempre a destra. Le immagini nascono da strumenti/sfondi.
 */
data class SfondoOrtix(
    val id: String,
    val nome: String,
    /** Fondo chiaro: i testi della Home diventano scuri. */
    val chiaro: Boolean,
    /** Il colore, con la sua trasparenza, che si stende solo dietro l'alfabeto. */
    val velo: Int,
    /** Quale altezza della pianta resta visibile quando lo schermo è largo: 0 = cima, 1 = fondo. */
    val fuoco: Float,
)

object Sfondi {
    const val FILE = "sfondi/sfondi.json"
    private var letti: List<SfondoOrtix>? = null

    fun leggi(testo: String, lingua: String): List<SfondoOrtix> {
        val s = JSONObject(testo).getJSONArray("sfondi")
        return (0 until s.length()).map { i ->
            val o = s.getJSONObject(i)
            SfondoOrtix(
                o.getString("id"), if (lingua == "it") o.getString("nome") else o.getString("nome_en"),
                o.getBoolean("chiaro"), o.getString("velo").coloreEsadecimale(), o.getDouble("fuoco").toFloat()
            )
        }
    }

    private fun String.coloreEsadecimale() = removePrefix("#").toLong(16).toInt()

    fun tutti(c: Context): List<SfondoOrtix> = letti
        ?: leggi(c.assets.open(FILE).use { it.readBytes().decodeToString() }, Locale.getDefault().language).also { letti = it }

    /** Quello della Home adesso, se è uno dei nostri e nessuno l'ha cambiato dopo. */
    fun attuale(c: Context): SfondoOrtix? {
        val (id, numero) = c.impostazioni.sfondoOrtix.split(':').takeIf { it.size == 2 } ?: return null
        if (WallpaperManager.getInstance(c).getWallpaperId(WallpaperManager.FLAG_SYSTEM).toString() != numero) return null
        return tutti(c).firstOrNull { it.id == id }
    }

    /** Nella Home Android ingrandisce ogni sfondo, dal centro, per il movimento con cui apre le app: di solito del 10%. */
    @get:SuppressLint("DiscouragedApi")
    val ingrandito: Float by lazy {
        val r = Resources.getSystem()
        val id = r.getIdentifier("config_wallpaperMaxScale", "dimen", "android")
        runCatching { if (id == 0) 1f else TypedValue().also { r.getValue(id, it, true) }.float }.getOrDefault(1f).coerceIn(1f, 1.3f)
    }

    fun permesso(c: Context) = WallpaperManager.getInstance(c).run { isWallpaperSupported && isSetWallpaperAllowed }

    /** Quanti pixel è alta tutta la scena: in piedi quanto lo schermo, in orizzontale di più, perché la pianta non diventi piccola. */
    fun altaScena(largo: Int, alto: Int) = maxOf(alto, (largo * LARGA_IN_ORIZZONTALE / LARGA).roundToInt())

    /** Disegna lo sfondo alla misura giusta. Da chiamare fuori dal filo dell'interfaccia. */
    fun disegna(c: Context, s: SfondoOrtix, largo: Int, alto: Int): Bitmap {
        val scena = altaScena(largo, alto)
        val sopra = (scena - alto) * s.fuoco
        val b = createBitmap(largo, alto)
        fondo(c, s, b, scena, sopra)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        fun apri() = c.assets.open("sfondi/${s.id}.webp").use { BitmapFactory.decodeStream(it, null, o) }
        apri()
        o.inJustDecodeBounds = false
        while (o.outHeight / (o.inSampleSize.coerceAtLeast(1) * 2) >= scena) o.inSampleSize = o.inSampleSize.coerceAtLeast(1) * 2
        val pianta = apri() ?: return b
        val w = scena * pianta.width.toFloat() / pianta.height
        Canvas(b).drawBitmap(pianta, null, RectF(largo - w, -sopra, largo.toFloat(), scena - sopra), Paint(Paint.FILTER_BITMAP_FLAG))
        pianta.recycle()
        return b
    }

    /** La mappa si allarga con una curva continua (B cubica) e una grana di un solo livello: nessun gradino nelle sfumature. */
    private fun fondo(c: Context, s: SfondoOrtix, b: Bitmap, scena: Int, sopra: Float) {
        val m = c.assets.open("sfondi/${s.id}.png").use { BitmapFactory.decodeStream(it) }
        val n = m.width
        val colori = IntArray(n * n).also { m.getPixels(it, 0, n, 0, 0, n, n) }
        m.recycle()
        val largo = b.width
        val alto = b.height
        val px = IntArray(largo)
        val pesi = FloatArray(largo * 4)
        for (x in 0 until largo) {
            val p = n - (largo - x - 0.5f) / scena * n - 0.5f
            val i = floor(p).toInt()
            px[x] = i
            curva(p - i, pesi, x * 4)
        }
        val fili = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        val pezzo = (alto + fili - 1) / fili
        val tutte = IntArray(largo * alto)
        (0 until fili).map { f ->
            lavoro.submit {
                val riga = FloatArray(n * 3)
                val q = FloatArray(4)
                var caso = 0x9E3779B9.toInt() * (f + 1)
                for (y in f * pezzo until minOf(alto, (f + 1) * pezzo)) {
                    val p = (sopra + y + 0.5f) / scena * n - 0.5f
                    val i = floor(p).toInt()
                    curva(p - i, q, 0)
                    riga.fill(0f)
                    for (k in 0..3) {
                        val r = (i + k - 1).coerceIn(0, n - 1) * n
                        for (x in 0 until n) {
                            val col = colori[r + x]
                            riga[x * 3] += q[k] * (col shr 16 and 255)
                            riga[x * 3 + 1] += q[k] * (col shr 8 and 255)
                            riga[x * 3 + 2] += q[k] * (col and 255)
                        }
                    }
                    var a = y * largo
                    for (x in 0 until largo) {
                        var rosso = 0f
                        var verde = 0f
                        var blu = 0f
                        for (k in 0..3) {
                            val w = pesi[x * 4 + k]
                            val j = (px[x] + k - 1).coerceIn(0, n - 1) * 3
                            rosso += w * riga[j]
                            verde += w * riga[j + 1]
                            blu += w * riga[j + 2]
                        }
                        caso = caso xor (caso shl 13)
                        caso = caso xor (caso ushr 17)
                        caso = caso xor (caso shl 5)
                        val grana = ((caso and 1023) + (caso ushr 10 and 1023)) / 1023f - 1f + 0.5f
                        tutte[a++] = Color.rgb(livello(rosso + grana), livello(verde + grana), livello(blu + grana))
                    }
                }
            }
        }.forEach { it.get() }
        b.setPixels(tutte, 0, largo, 0, 0, largo, alto)
    }

    private fun livello(v: Float) = v.toInt().coerceIn(0, 255)

    private fun curva(f: Float, w: FloatArray, da: Int) {
        val g = 1 - f
        w[da] = g * g * g / 6
        w[da + 1] = (3 * f * f * f - 6 * f * f + 4) / 6
        w[da + 2] = (3 * g * g * g - 6 * g * g + 4) / 6
        w[da + 3] = f * f * f / 6
    }

    /**
     * Mette lo sfondo in [dove] (FLAG_SYSTEM, FLAG_LOCK o tutti e due). Solo dopo un tocco dell'utente, e fuori dal filo dell'interfaccia.
     * @return false se Android ha rifiutato.
     */
    fun applica(c: Context, s: SfondoOrtix, dove: Int): Boolean = runCatching {
        val (largo, alto) = schermo(c)
        val b = disegna(c, s, largo, alto)
        // a questa qualità la grana resta, e il file si scrive in un attimo
        val dati = ByteArrayOutputStream(4 shl 20).also { b.compress(Bitmap.CompressFormat.JPEG, 97, it) }.toByteArray()
        b.recycle()
        val w = WallpaperManager.getInstance(c)
        val numero = w.setStream(ByteArrayInputStream(dati), null, true, dove)
        if (numero != 0 && dove and WallpaperManager.FLAG_SYSTEM != 0) {
            c.impostazioni.sfondoOrtix = "${s.id}:${w.getWallpaperId(WallpaperManager.FLAG_SYSTEM)}"
        }
        numero != 0
    }.getOrDefault(false)

    /** Su un telefono sempre in piedi, anche se adesso è girato; su un tablet com'è adesso. */
    @Suppress("DEPRECATION")
    private fun schermo(c: Context): Pair<Int, Int> {
        val p = android.graphics.Point()
        (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealSize(p)
        return if (c.resources.configuration.smallestScreenWidthDp < 600) minOf(p.x, p.y) to maxOf(p.x, p.y) else p.x to p.y
    }

    private const val LARGA = 0.45f
    private const val LARGA_IN_ORIZZONTALE = 0.5f
    private val lavoro = Executors.newFixedThreadPool(4) { Thread(it, "sfondi").apply { isDaemon = true } }
}
