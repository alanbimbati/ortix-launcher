package it.ortix.launcher.home

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup.LayoutParams
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import it.ortix.launcher.impostazioni
import org.fossify.home.databinding.OrtixAppBinding

/** Come l'utente vuole le righe: letto una volta quando la Home torna davanti. */
data class Aspetto(val icona: Int, val carattere: Typeface?, val nomiHome: Boolean, val nomiElenco: Boolean, val densita: Float) {
    constructor(c: Context) : this(
        Icone.lato(c), Carattere.scelto(c), c.impostazioni.nomiNellaHome, c.impostazioni.nomiNellElenco, c.resources.displayMetrics.density
    )

    fun dp(n: Int) = (n * densita).toInt()

    /** Dove cominciano i nomi, dopo l'icona. */
    val rientro get() = dp(MARGINE + 22) + icona
    val casella get() = icona + dp(24)
    val riga get() = maxOf(dp(56), icona + dp(16))

    companion object {
        const val MARGINE = 40
    }
}

fun OrtixAppBinding.vesti(a: Aspetto) {
    if (appQuadro.layoutParams.width != a.icona) appQuadro.updateLayoutParams {
        width = a.icona
        height = a.icona
    }
    root.minimumHeight = a.riga
    appNome.scrivi(a.carattere)
    appAvviso.scrivi(a.carattere)
}

/** Senza testo la riga si stringe attorno all'icona. */
fun OrtixAppBinding.soloIcona(si: Boolean, a: Aspetto) {
    appTesti.isVisible = !si
    val largo = if (si) LayoutParams.WRAP_CONTENT else LayoutParams.MATCH_PARENT
    if (root.layoutParams.width != largo) root.updateLayoutParams<LayoutParams> { width = largo }
    (root as View).updatePadding(left = a.dp(if (si) 12 else Aspetto.MARGINE), right = a.dp(12))
}
