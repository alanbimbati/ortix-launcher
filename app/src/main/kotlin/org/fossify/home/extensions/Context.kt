package org.fossify.home.extensions

import it.ortix.launcher.icone.PacchettoIcone
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import androidx.annotation.RequiresApi
import org.fossify.commons.helpers.isQPlus
import org.fossify.home.databases.AppsDatabase
import org.fossify.home.interfaces.HiddenIconsDao
import org.fossify.home.interfaces.HomeScreenGridItemsDao

val Context.homeScreenGridItemsDB: HomeScreenGridItemsDao
    get() = AppsDatabase.getInstance(
        applicationContext
    ).HomeScreenGridItemsDao()

val Context.hiddenIconsDB: HiddenIconsDao
    get() = AppsDatabase.getInstance(applicationContext).HiddenIconsDao()

@get:RequiresApi(Build.VERSION_CODES.Q)
val Context.roleManager: RoleManager
    get() = getSystemService(RoleManager::class.java)

fun Context.getDrawableForPackageName(packageName: String, activityName: String = ""): Drawable? {
    var drawable: Drawable? = null
    try {
        // try getting the properly colored launcher icons
        val launcher = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val activities = launcher.getActivityList(packageName, Process.myUserHandle())
        val activity = activities.firstOrNull { it.name == activityName } ?: activities[0]
        drawable = activity.getBadgedIcon(0)
    } catch (e: Exception) {
    } catch (e: Error) {
    }

    if (drawable == null) {
        drawable = try {
            packageManager.getApplicationIcon(packageName)
        } catch (ignored: Exception) {
            null
        }
    }

    return PacchettoIcone.applica(this, ComponentName(packageName, activityName), drawable)
}

fun Context.isDefaultLauncher(): Boolean {
    return if (isQPlus()) {
        with(roleManager) {
            isRoleAvailable(RoleManager.ROLE_HOME) && isRoleHeld(RoleManager.ROLE_HOME)
        }
    } else {
        // Si chiede ad Android chi risponde al tasto Home, e non l'elenco delle attività preferite di
        // tutti i pacchetti: su un telefono con migliaia di voci quella risposta supera il limite di una
        // chiamata al sistema e su Android 7 l'app si arresta (visto con la 0.9.0).
        runCatching {
            val casa = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            packageManager.resolveActivity(casa, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
        }.getOrDefault(false)
    }
}
