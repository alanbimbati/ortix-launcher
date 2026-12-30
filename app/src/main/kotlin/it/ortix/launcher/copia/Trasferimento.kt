package it.ortix.launcher.copia

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.Disposizione
import it.ortix.launcher.home.Icone
import it.ortix.launcher.home.Preferiti
import it.ortix.launcher.impostazioni
import org.fossify.commons.extensions.isPackageInstalled
import org.fossify.home.extensions.hiddenIconsDB
import org.fossify.home.extensions.homeScreenGridItemsDB

/** Porta la disposizione dal telefono al file e dal file al telefono. */
object Trasferimento {
    fun testo(c: Context): String = Copia.scrivi(contenuto(c))

    fun contenuto(c: Context) = Contenuto(
        elementi = c.homeScreenGridItemsDB.getAllItems(),
        nascoste = c.hiddenIconsDB.getHiddenIcons(),
        ortix = c.impostazioni.esporta(),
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

    /** Il widget che c'è adesso resta al suo posto: la copia non potrebbe rimetterlo. */
    fun ripristina(c: Context, copia: Contenuto, pronto: Ripristino) {
        Preferiti.cambiaSubito(c) { attuali ->
            Disposizione.mettiWidget(Disposizione.ordina(pronto.elementi), Disposizione.widget(attuali))
        }
        c.hiddenIconsDB.removeHiddenIcons(c.hiddenIconsDB.getHiddenIcons())
        copia.nascoste.forEach { c.hiddenIconsDB.insert(it) }
        c.impostazioni.importa(copia.ortix)
        Icone.svuota()
        AppInstallate.ricarica(c, comunque = true)
    }
}
