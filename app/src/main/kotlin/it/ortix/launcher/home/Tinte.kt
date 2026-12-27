package it.ortix.launcher.home

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import it.ortix.launcher.impostazioni
import it.ortix.launcher.sfondi.SfondoOrtix
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.isDynamicTheme
import org.fossify.home.R

/** I colori di una superficie: la Home sopra lo sfondo, oppure una carta. */
class Tinte private constructor(c: Context, val testo: Int, val sfondo: Int, val ombra: Int, suaHome: Boolean, dominante: Int? = null, ortix: SfondoOrtix? = null) {
    val ortix = ortix != null
    private val coperto = c.impostazioni.sfondoCoperto

    /** Leggero nella Home, più denso dietro l'elenco: lo sfondo si vede e i nomi si leggono. */
    val velo = ColorUtils.setAlphaComponent(sfondo, if (coperto) 179 else if (ortix != null) (if (grandi(c)) 140 else 0) else dominante?.let { quanto(it, testo, sfondo) } ?: LEGGERO)
    val veloElenco = ColorUtils.setAlphaComponent(sfondo, if (coperto) 90 else 105)
    /** Sugli sfondi Ortix il resto della foto resta intatto: si copre un poco solo dietro l'alfabeto. */
    val veloAlfabeto = if (coperto || ortix == null) 0 else ortix.velo
    val chiaro = ColorUtils.calculateLuminance(sfondo) > 0.5
    val tinta: ColorStateList = ColorStateList.valueOf(testo)

    /** Il cerchio dell'alfabeto e la lettera dentro. Sopra lo sfondo il verde Ortix segue la foto, non il tema. */
    val accento: Pair<Int, Int> = when {
        !suaHome || !c.isDynamicTheme() -> c.getProperPrimaryColor().let { it to it.getContrastColor() }
        chiaro -> c.getColor(R.color.verde_su_chiaro) to Color.WHITE
        else -> c.getColor(R.color.verde_su_scuro) to c.getColor(R.color.testo_su_verde_chiaro)
    }

    companion object {
        private const val LEGGERO = 90
        private const val DENSO = 160
        private const val OMBRA = 0x73000000
        private val SCURO = Color.rgb(22, 24, 30)

        /** Il velo più leggero con cui il testo si legge (4,5 a 1) sul colore dominante della foto. */
        fun quanto(foto: Int, testo: Int, velo: Int) = (LEGGERO..DENSO step 5).firstOrNull {
            ColorUtils.calculateContrast(testo, ColorUtils.compositeColors(ColorUtils.setAlphaComponent(velo, it), foto)) >= 4.5
        } ?: DENSO

        /** Con i caratteri grandi i testi arrivano fin sopra la pianta. */
        fun grandi(c: Context) = c.resources.configuration.fontScale > 1.3f

        fun carta(c: Context) = Tinte(c, c.getProperTextColor(), c.getProperBackgroundColor(), 0, false)

        /** Testo chiaro o scuro secondo lo sfondo, come fa Android; se non lo sa dire, secondo il tema. */
        fun home(c: Context, ortix: SfondoOrtix? = null): Tinte {
            if (ortix != null) return if (ortix.chiaro) Tinte(c, SCURO, Color.WHITE, 0, true, ortix = ortix)
            else Tinte(c, Color.WHITE, Color.BLACK, OMBRA, true, ortix = ortix)
            val colori = coloriSfondo(c)
            val dominante = colori?.primaryColor?.toArgb()?.let { ColorUtils.setAlphaComponent(it, 255) }
            val scuro = when {
                colori == null -> ColorUtils.calculateLuminance(c.getProperBackgroundColor()) > 0.5
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colori.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
                else -> ColorUtils.calculateLuminance(dominante!!) > 0.5
            }
            return if (scuro) Tinte(c, SCURO, Color.WHITE, 0, true, dominante)
            else Tinte(c, Color.WHITE, Color.BLACK, OMBRA, true, dominante)
        }

        private fun coloriSfondo(c: Context): WallpaperColors? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
            return runCatching { WallpaperManager.getInstance(c).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
        }
    }
}

fun TextView.colora(t: Tinte) {
    setTextColor(t.testo)
    if (t.ombra == 0) setShadowLayer(0f, 0f, 0f, 0) else setShadowLayer(4 * resources.displayMetrics.density, 0f, resources.displayMetrics.density, t.ombra)
}
