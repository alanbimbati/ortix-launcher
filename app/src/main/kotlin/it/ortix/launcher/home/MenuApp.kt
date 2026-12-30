package it.ortix.launcher.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.Process
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.Menu
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.MenuCompat
import it.ortix.launcher.notifiche.ServizioNotifiche
import it.ortix.launcher.ui.FiltroActivity
import it.ortix.launcher.ui.scegliFiltro
import org.fossify.commons.R as C
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getPopupMenuTheme
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.home.R
import org.fossify.home.extensions.getLabel
import org.fossify.home.extensions.hiddenIconsDB
import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.models.HiddenIcon
import org.fossify.home.models.HomeScreenGridItem

/** Il menu di un'app o di una cartella, nella Home e nell'elenco. */
class MenuApp(private val a: Activity, private val dopo: () -> Unit) {
    private val apps = a.getSystemService(LauncherApps::class.java)
    private var aperto: PopupMenu? = null

    fun chiudi() = aperto?.dismiss()

    fun apri(app: App, ancora: View) = mostra(ancora) {
        scorciatoie(app.pacchetto)
        val preferito = Preferiti.elementi?.let { Disposizione.cerca(it, app) }
        if (preferito == null) {
            voce(R.string.aggiungi_preferiti) { cambia { Disposizione.aggiungi(it, Disposizione.icona(app)) } }
        } else {
            voce(R.string.togli_preferiti) { cambia { Disposizione.togli(it, preferito.id!!) } }
        }
        voce(R.string.seleziona_app) { CartellaActivity.seleziona(a, app.chiave) }
        comuni(app.pacchetto, app.nome)
        voce(R.string.hide_icon) { nascondi(app) }
        disinstalla(app.pacchetto)
    }

    fun apri(e: HomeScreenGridItem, ancora: View) = mostra(ancora) {
        val id = e.id!!
        if (e.type == ITEM_TYPE_FOLDER) {
            voce(R.string.scegli_app) { CartellaActivity.cambia(a, id) }
            voce(C.string.rename) { rinomina(e) }
            voce(R.string.sciogli_cartella) { cambia { Disposizione.sciogli(it, id) } }
            voce(R.string.ordina_preferiti) { a.startActivity(Intent(a, PreferitiActivity::class.java)) }
            return@mostra
        }
        if (e.type == ITEM_TYPE_ICON) scorciatoie(e.packageName)
        voce(R.string.togli_preferiti) { cambia { Disposizione.togli(it, id) } }
        if (e.type == ITEM_TYPE_ICON) voce(R.string.seleziona_app) { CartellaActivity.nuova(a, id) }
        if (e.parentId == null) voce(R.string.metti_in_cartella) { scegliCartella(e) }
        else voce(R.string.togli_da_cartella) { cambia { Disposizione.togliDallaCartella(it, id) } }
        voce(C.string.rename) { rinomina(e) }
        voce(R.string.ordina_preferiti) { a.startActivity(Intent(a, PreferitiActivity::class.java)) }
        comuni(e.packageName, e.title)
        if (e.type == ITEM_TYPE_ICON) disinstalla(e.packageName)
    }

    private fun mostra(ancora: View, riempi: Menu.() -> Unit) {
        aperto?.dismiss()
        aperto = PopupMenu(ContextThemeWrapper(a, a.getPopupMenuTheme()), ancora, Gravity.END).apply {
            setForceShowIcon(true)
            MenuCompat.setGroupDividerEnabled(menu, true)
            menu.riempi()
            setOnDismissListener { aperto = null }
            show()
        }
    }

    private fun Menu.voce(nome: Int, su: () -> Unit) {
        add(VOCI, Menu.NONE, Menu.NONE, nome).setOnMenuItemClickListener {
            su()
            true
        }
    }

    private fun Menu.comuni(app: String, nome: String) {
        if (app != a.packageName) voce(R.string.notifiche_app) {
            if (ServizioNotifiche.concesso(a)) a.scegliFiltro(app, nome, dopo) else a.startActivity(Intent(a, FiltroActivity::class.java))
        }
        voce(R.string.app_info) { a.informazioni(app) }
    }

    private fun Menu.disinstalla(app: String) {
        if (a.siPuoDisinstallare(app)) voce(R.string.uninstall) { a.disinstalla(app) }
    }

    fun icona(s: ShortcutInfo): Drawable? = apps.getShortcutIconDrawable(s, a.resources.displayMetrics.densityDpi)

    fun avvia(s: ShortcutInfo) {
        runCatching { apps.startShortcut(s.`package`, s.id, null, null, Process.myUserHandle()) }
    }

    private fun Menu.scorciatoie(app: String) {
        val lato = a.resources.getDimensionPixelSize(R.dimen.menu_icon_size)
        scorciatoieDi(app).forEach { s ->
            add(SCORCIATOIE, Menu.NONE, Menu.NONE, s.getLabel()).setIcon(icona(s)?.toBitmap(lato, lato)?.toDrawable(a.resources))
                .setOnMenuItemClickListener {
                    avvia(s)
                    true
                }
        }
    }

    /** Vuoto se non siamo l'app Home: Android le mostra solo a quella. */
    fun scorciatoieDi(app: String): List<ShortcutInfo> = try {
        val q = LauncherApps.ShortcutQuery().setPackage(app).setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        )
        apps.getShortcuts(q, Process.myUserHandle()).orEmpty().filter { it.isEnabled }
            .sortedWith(compareBy({ it.isDynamic }, { it.rank })).take(QUANTE)
    } catch (_: Exception) {
        emptyList()
    }

    private fun cambia(f: (List<HomeScreenGridItem>) -> List<HomeScreenGridItem>) = Preferiti.cambia(a, f)

    private fun rinomina(e: HomeScreenGridItem) =
        a.chiediNome(C.string.rename, e.title) { nome -> cambia { Disposizione.rinomina(it, e.id!!, nome) } }

    private fun scegliCartella(e: HomeScreenGridItem) {
        val cartelle = Disposizione.voci(Preferiti.elementi.orEmpty()).filter { it.cartella }
        // un'app sceglie le compagne nella pagina; una scorciatoia non è nell'elenco delle app e fa da sé
        fun nuova() = if (e.type == ITEM_TYPE_ICON) CartellaActivity.nuova(a, e.id!!) else
            a.chiediNome(R.string.nuova_cartella, "") { nome -> cambia { Disposizione.nuovaCartella(it, e.id!!, nome) } }
        if (cartelle.isEmpty()) return nuova()
        val voci = cartelle.mapIndexed { i, v -> RadioItem(i, v.elemento.title) } + RadioItem(cartelle.size, a.getString(R.string.nuova_cartella))
        RadioGroupDialog(a, ArrayList(voci), titleId = R.string.metti_in_cartella) {
            val cartella = cartelle.getOrNull(it as Int)
            if (cartella == null) nuova() else cambia { tutti -> Disposizione.mettiInCartella(tutti, e.id!!, cartella.id) }
        }
    }

    private fun nascondi(app: App) {
        val c: Context = a.applicationContext
        ensureBackgroundThread {
            c.hiddenIconsDB.insert(HiddenIcon(null, app.pacchetto, app.attivita, app.intero))
            AppInstallate.ricarica(c)
        }
    }

    private companion object {
        const val SCORCIATOIE = 1
        const val VOCI = 2
        const val QUANTE = 5
    }
}
