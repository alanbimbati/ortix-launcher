package it.ortix.launcher.home

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup

/** Righe intere una sotto l'altra; quello che è più stretto si mette in fila e va a capo. */
class FilaView @JvmOverloads constructor(c: Context, a: AttributeSet? = null) : ViewGroup(c, a) {
    /** Quanto spazio lasciare prima della prima di ogni fila. */
    var rientro = 0
        set(v) {
            field = v
            requestLayout()
        }

    override fun generateDefaultLayoutParams() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    override fun generateLayoutParams(a: AttributeSet?) = LayoutParams(context, a)

    override fun onMeasure(w: Int, h: Int) {
        val largo = MeasureSpec.getSize(w)
        for (i in 0 until childCount) measureChild(getChildAt(i), w, h)
        setMeasuredDimension(largo, resolveSize(disponi(largo, null), h))
    }

    override fun onLayout(cambiato: Boolean, l: Int, t: Int, r: Int, b: Int) {
        disponi(r - l) { v, x, y -> v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight) }
    }

    /** @return l'altezza di tutto. */
    private fun disponi(largo: Int, metti: ((View, Int, Int) -> Unit)?): Int {
        val rovescio = layoutDirection == LAYOUT_DIRECTION_RTL
        var x = 0 // 0 = a capo
        var y = 0
        var alta = 0
        for (i in 0 until childCount) {
            val v = getChildAt(i)
            if (v.visibility == GONE) continue
            if (x > 0 && x + v.measuredWidth > largo) {
                x = 0
                y += alta
                alta = 0
            }
            if (x == 0 && v.measuredWidth < largo) x = rientro
            metti?.invoke(v, if (rovescio) largo - x - v.measuredWidth else x, y)
            x += v.measuredWidth
            alta = maxOf(alta, v.measuredHeight)
        }
        return y + alta
    }
}
