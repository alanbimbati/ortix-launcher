package it.ortix.launcher.home

import android.app.Activity
import android.app.ActivityOptions
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.View
import androidx.appcompat.widget.AppCompatEditText
import android.widget.FrameLayout
import androidx.core.net.toUri
import it.ortix.launcher.app.Passo
import org.fossify.commons.R as C
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.home.models.HomeScreenGridItem

/** Aprire app, collegamenti, notifiche e pagine: se non si può, lo si dice. */
fun Context.apri(intent: Intent) = try {
    startActivity(intent)
} catch (_: Exception) {
    toast(C.string.no_app_found)
}

private val Context.lanciatore get() = getSystemService(LauncherApps::class.java)

fun Activity.apriApp(pacchetto: String, attivita: String, da: View? = null) {
    val opzioni = da?.let { ActivityOptions.makeClipRevealAnimation(it, 0, 0, it.width, it.height).toBundle() }
    try {
        lanciatore.startMainActivity(ComponentName(pacchetto, attivita), Process.myUserHandle(), null, opzioni)
    } catch (_: Exception) {
        // l'app ha cambiato nome alla sua attività, o la base non l'aveva salvato
        packageManager.getLaunchIntentForPackage(pacchetto)?.let { apri(it) } ?: toast(C.string.no_app_found)
    }
}

fun Activity.apriCollegamento(e: HomeScreenGridItem) = try {
    lanciatore.startShortcut(e.packageName, e.shortcutId, null, null, Process.myUserHandle())
} catch (_: Exception) {
    toast(C.string.no_app_found) // l'app che l'aveva creato può averlo tolto
}

/** @return false se quella notifica non si può più aprire. */
fun Activity.apriAvviso(p: PendingIntent?): Boolean {
    val opzioni = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
        ).toBundle()
    } else {
        null
    }
    return try {
        p?.send(this, 0, null, null, null, null, opzioni) != null
    } catch (_: PendingIntent.CanceledException) {
        false
    }
}

fun Context.scarica(passo: Passo.Scarica) = apri(Intent(Intent.ACTION_VIEW, passo.indirizzo.toUri()))

fun Context.informazioni(app: String) =
    apri(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app, null)))

fun Context.disinstalla(app: String) = apri(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app, null)))

fun Context.siPuoDisinstallare(app: String) = app != packageName && try {
    packageManager.getApplicationInfo(app, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0
} catch (_: PackageManager.NameNotFoundException) {
    false
}

fun Activity.chiediNome(titolo: Int, attuale: String, su: (String) -> Unit) {
    val campo = AppCompatEditText(this).apply {
        setText(attuale)
        setSelection(attuale.length)
        setTextColor(getProperTextColor())
        inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        maxLines = 1
        contentDescription = getString(titolo)
    }
    val margine = (24 * resources.displayMetrics.density).toInt()
    val vista = FrameLayout(this).apply {
        setPadding(margine, margine / 3, margine, 0)
        addView(campo)
    }
    getAlertDialogBuilder().setPositiveButton(C.string.ok, null).setNegativeButton(C.string.cancel, null).apply {
        setupDialogStuff(vista, this, titolo) { d ->
            d.showKeyboard(campo)
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nome = campo.text.toString().trim()
                if (nome.isEmpty()) toast(C.string.value_cannot_be_empty) else {
                    d.dismiss()
                    su(nome)
                }
            }
        }
    }
}
