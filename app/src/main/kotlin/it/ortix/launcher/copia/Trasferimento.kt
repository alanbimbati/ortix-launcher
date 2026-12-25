package it.ortix.launcher.copia

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import it.ortix.launcher.impostazioni
import org.fossify.commons.extensions.isPackageInstalled
import org.fossify.home.extensions.config
import org.fossify.home.extensions.hiddenIconsDB
import org.fossify.home.extensions.homeScreenGridItemsDB
import org.fossify.home.helpers.IconCache
import org.fossify.home.helpers.MAX_COLUMN_COUNT
import org.fossify.home.helpers.MAX_ROW_COUNT
import org.fossify.home.helpers.MIN_COLUMN_COUNT
import org.fossify.home.helpers.MIN_ROW_COUNT

/** Porta la disposizione dal telefono al file e dal file al telefono. */
object Trasferimento {
    fun testo(c: Context): String = Copia.scrivi(
        Contenuto(
            elementi = c.homeScreenGridItemsDB.getAllItems(),
            nascoste = c.hiddenIconsDB.getHiddenIcons(),
            numeri = mapOf(
                "righe" to c.config.homeRowCount, "colonne" to c.config.homeColumnCount,
                "colonne_elenco" to c.config.drawerColumnCount,
            ),
            opzioni = mapOf(
                "ricerca" to c.config.showSearchBar, "chiudi_elenco" to c.config.closeAppDrawer,
                "tastiera" to c.config.autoShowKeyboardInAppDrawer,
                "nomi_elenco" to c.config.showDrawerAppLabels, "nomi_home" to c.config.showHomeAppLabels,
            ),
            ortix = c.impostazioni.esporta(),
        )
    )

    fun prepara(c: Context, copia: Contenuto): Ripristino {
        val apps = c.getSystemService(LauncherApps::class.java)
        val attuali = c.homeScreenGridItemsDB.getAllItems()
        fun fissati(app: String): Set<String> = try {
            val q = LauncherApps.ShortcutQuery().setPackage(app)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            apps.getShortcuts(q, Process.myUserHandle()).orEmpty().map { it.id }.toSet()
        } catch (_: Exception) {
            emptySet() // non siamo l'app Home: niente collegamenti
        }
        val pronto = Copia.prepara(copia.elementi, { c.isPackageInstalled(it) || it == c.packageName }) { e ->
            // l'immagine sta solo sul telefono dove il collegamento era stato creato
            val noto = attuali.firstOrNull { it.shortcutId == e.shortcutId && it.packageName == e.packageName }
            e.icon = noto?.icon
            e.icon != null && e.shortcutId in fissati(e.packageName)
        }
        return pronto
    }

    fun ripristina(c: Context, copia: Contenuto, pronto: Ripristino) {
        c.homeScreenGridItemsDB.sostituisci(pronto.elementi)
        c.hiddenIconsDB.removeHiddenIcons(c.hiddenIconsDB.getHiddenIcons())
        copia.nascoste.forEach { c.hiddenIconsDB.insert(it) }
        with(c.config) {
            copia.numeri["righe"]?.let { homeRowCount = it.coerceIn(MIN_ROW_COUNT, MAX_ROW_COUNT) }
            copia.numeri["colonne"]?.let { homeColumnCount = it.coerceIn(MIN_COLUMN_COUNT, MAX_COLUMN_COUNT) }
            copia.numeri["colonne_elenco"]?.let { drawerColumnCount = it.coerceIn(1, MAX_COLUMN_COUNT) }
            copia.opzioni["ricerca"]?.let { showSearchBar = it }
            copia.opzioni["chiudi_elenco"]?.let { closeAppDrawer = it }
            copia.opzioni["tastiera"]?.let { autoShowKeyboardInAppDrawer = it }
            copia.opzioni["nomi_elenco"]?.let { showDrawerAppLabels = it }
            copia.opzioni["nomi_home"]?.let { showHomeAppLabels = it }
            wasHomeScreenInit = true
        }
        c.impostazioni.importa(copia.ortix)
        IconCache.clear()
    }
}
