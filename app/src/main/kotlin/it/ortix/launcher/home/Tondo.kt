package it.ortix.launcher.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap

/** Tutte le icone nello stesso cerchio, anche quelle disegnate prima che Android desse una forma comune. */
object Tondo {
    fun icona(d: Drawable, lato: Int): Bitmap {
        // su Android 7 le icone adattive non esistono, e nemmeno la classe
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && d is AdaptiveIconDrawable) {
            val piena = createBitmap(lato, lato)
            val tela = Canvas(piena)
            // i due strati sono più larghi della forma visibile: 108 parti contro 72
            val oltre = lato / 4
            listOfNotNull(d.background, d.foreground).forEach {
                it.setBounds(-oltre, -oltre, lato + oltre, lato + oltre)
                it.draw(tela)
            }
            return ritaglia(piena)
        }
        val b = d.toBitmap(lato, lato, Bitmap.Config.ARGB_8888)
        fun piena(x: Float, y: Float) = Color.alpha(b.getPixel((x * (lato - 1)).toInt(), (y * (lato - 1)).toInt())) > 200
        val angoli = piena(.1f, .1f) && piena(.9f, .1f) && piena(.1f, .9f) && piena(.9f, .9f)
        if (angoli) return ritaglia(b)
        // già tonda: tocca i quattro lati ma non gli angoli
        val lati = piena(.5f, .05f) && piena(.05f, .5f) && piena(.95f, .5f) && piena(.5f, .95f)
        if (lati) return b
        val fondo = createBitmap(lato, lato)
        val tela = Canvas(fondo)
        tela.drawColor(FONDO)
        val dentro = (lato * 0.2f).toInt()
        d.setBounds(dentro, dentro, lato - dentro, lato - dentro)
        d.draw(tela)
        return ritaglia(fondo)
    }

    private fun ritaglia(b: Bitmap): Bitmap {
        val esce = createBitmap(b.width, b.height)
        val penna = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
        val r = b.width / 2f
        Canvas(esce).drawCircle(r, r, r, penna)
        return esce
    }

    /** Un nostro simbolo nello stesso cerchio: cartelle e voci del launcher. */
    fun simbolo(c: Context, id: Int, colore: Int, lato: Int): Drawable {
        val cerchio = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ColorUtils.setAlphaComponent(colore, 46))
        }
        val segno = ContextCompat.getDrawable(c, id)!!.mutate().apply { setTint(colore) }
        return LayerDrawable(arrayOf(cerchio, InsetDrawable(segno, lato / 4)))
    }

    private val FONDO = Color.rgb(244, 244, 246)
}
