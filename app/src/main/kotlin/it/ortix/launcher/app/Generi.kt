package it.ortix.launcher.app

import android.content.Context
import android.content.Intent
import android.telecom.TelecomManager

/** Riconosce il genere delle app presenti: prima quello che dice Android, poi qualche nome noto. */
object Generi {
    private val CATEGORIE = mapOf(
        "calendario" to Intent.CATEGORY_APP_CALENDAR,
        "musica" to Intent.CATEGORY_APP_MUSIC,
        "foto" to Intent.CATEGORY_APP_GALLERY,
        "file" to "android.intent.category.APP_FILES",
    )
    private val NOTI = mapOf(
        "calendario" to listOf("com.google.android.calendar", "com.samsung.android.calendar"),
        "telefono" to listOf("com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer"),
        "file" to listOf("com.google.android.apps.nbu.files", "com.sec.android.app.myfiles", "com.android.documentsui"),
        "note" to listOf("com.google.android.keep", "com.samsung.android.app.notes", "md.obsidian", "com.microsoft.office.onenote"),
        "foto" to listOf("com.google.android.apps.photos", "com.sec.android.gallery3d"),
        "musica" to listOf("com.spotify.music", "com.google.android.apps.youtube.music"),
        "libri" to listOf("com.amazon.kindle", "com.google.android.apps.books", "org.koreader.launcher", "org.readera"),
        "soldi" to listOf("com.google.android.apps.walletnfcrel", "com.paypal.android.p2pmobile", "com.revolut.revolut"),
        "casa" to listOf("io.homeassistant.companion.android", "com.google.android.apps.chromecast.app"),
    )

    fun presenti(c: Context, installate: Set<String>): Map<String, List<String>> {
        val trovate = NOTI.mapValues { it.value.toMutableList() }
        CATEGORIE.forEach { (genere, categoria) ->
            val intento = Intent(Intent.ACTION_MAIN).addCategory(categoria)
            val nomi = c.packageManager.queryIntentActivities(intento, 0).map { it.activityInfo.packageName }
            trovate.getValue(genere).addAll(0, nomi)
        }
        runCatching { c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
            ?.let { trovate.getValue("telefono").add(0, it) }
        return trovate.mapValues { (_, app) -> app.distinct().filter { it in installate } }
    }
}
