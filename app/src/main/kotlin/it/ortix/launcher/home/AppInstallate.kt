package it.ortix.launcher.home

import android.os.Build
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import it.ortix.launcher.app.CatalogoOrtix
import it.ortix.launcher.app.Generi
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.impostazioni
import it.ortix.launcher.ui.RiassuntoActivity
import org.fossify.home.extensions.getDrawableForPackageName
import org.fossify.home.extensions.hiddenIconsDB
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/** Le app da mostrare, in ordine, e quello che serve per i suggerimenti. */
data class Presenti(
    val app: List<App>,
    /** Tutti i pacchetti, anche nascosti o senza icona: chi c'è non va suggerito. */
    val pacchetti: Set<String>,
    val generi: Map<String, List<String>>,
    val catalogo: List<AppOrtix>,
    /** Per `App.chiave`, la cartella a cui consigliarla; chi manca non ne ha. */
    val categorie: Map<String, Categoria> = emptyMap(),
)

object AppInstallate {
    private val fila = Executors.newSingleThreadExecutor()
    private val principale = Handler(Looper.getMainLooper())
    private var registrato = false

    @Volatile
    var presenti: Presenti? = null
        private set

    /** Chiamati sul filo dell'interfaccia. */
    val ascoltatori = CopyOnWriteArraySet<() -> Unit>()

    /** Da chiamare fuori dal filo dell'interfaccia. */
    fun leggi(c: Context, anchePrivate: Boolean = false): List<App> {
        val nascoste = if (anchePrivate) emptySet() else c.hiddenIconsDB.getHiddenIcons().map { it.getIconIdentifier() }.toSet()
        val conOrtix = c.impostazioni.ortixNeiNomi
        val app = c.getSystemService(LauncherApps::class.java).getActivityList(null, Process.myUserHandle()).map {
            val nome = it.label.toString()
            App(it.componentName.packageName, it.componentName.className, Nomi.mostra(nome, conOrtix), nome)
        }.filter {
            // di questo launcher si mostra solo l'icona delle notifiche raccolte
            val propria = it.pacchetto == c.packageName && it.attivita != RiassuntoActivity.icona(c).className
            !propria && it.pacchetto != MICROG && it.attivita != SENZA_ICONA && it.chiave !in nascoste
        }
        return Alfabeto.ordina(app)
    }

    /** [comunque]: avvisa anche a elenco uguale, perché un'icona può essere cambiata. */
    fun ricarica(c: Context, comunque: Boolean = false) {
        val contesto = c.applicationContext
        registra(contesto)
        // Un elenco che Android non riesce a dare non deve fermare il launcher né far sparire preferiti:
        // si tiene quello di prima e si riprova al prossimo giro.
        fila.execute { runCatching { leggiTutto(contesto, comunque) } }
    }

    private fun leggiTutto(contesto: Context, comunque: Boolean) {
        run {
            val app = leggi(contesto)
            val pacchetti = contesto.packageManager.getInstalledApplications(0).map { it.packageName }.toSet()
            // un elenco senza nemmeno questo launcher è una risposta rotta: non ci si tolgono preferiti sopra
            check(contesto.packageName in pacchetti)
            val generi = Generi.presenti(contesto, app.map { it.pacchetto }.toSet())
            val catalogo = CatalogoOrtix.tutte(contesto)
            val nuove = Presenti(app, pacchetti, generi, catalogo, categorie(contesto, app, catalogo, generi))
            val sparite = Preferiti.elementi.orEmpty().map { it.packageName }.filter { it.isNotEmpty() && it !in pacchetti }.toSet()
            if (sparite.isNotEmpty()) Preferiti.cambia(contesto) { Disposizione.togliApp(it, sparite) }
            if (comunque || nuove != presenti) {
                presenti = nuove
                principale.post { ascoltatori.forEach { it() } }
            }
            app.forEach { Icone.prepara(contesto, it.pacchetto, it.attivita) }
        }
    }

    private fun categorie(c: Context, app: List<App>, catalogo: List<AppOrtix>, generi: Map<String, List<String>>): Map<String, Categoria> {
        val ortix = catalogo.map { it.pacchetto }.toSet()
        // la nostra icona delle notifiche raccolte non è un'app da mettere in cartella con le altre
        return app.filter { it.pacchetto != c.packageName }.mapNotNull { a ->
            // Android 7 non conosce le categorie: lì restano il catalogo Ortix, le app note e i generi
            val dichiarata = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) -1 else
                runCatching { c.packageManager.getApplicationInfo(a.pacchetto, 0).category }.getOrDefault(-1)
            Categorie.di(a, ortix, dichiarata, generi)?.let { a.chiave to it }
        }.toMap()
    }

    @Synchronized
    private fun registra(c: Context) {
        if (registrato) return
        registrato = true
        c.getSystemService(LauncherApps::class.java).registerCallback(object : LauncherApps.Callback() {
            override fun onPackageAdded(p: String, u: UserHandle) = cambiato(p)
            override fun onPackageRemoved(p: String, u: UserHandle) = cambiato(p)
            override fun onPackageChanged(p: String, u: UserHandle) = cambiato(p)
            override fun onPackagesAvailable(p: Array<String>, u: UserHandle, r: Boolean) = p.forEach(::cambiato)
            override fun onPackagesUnavailable(p: Array<String>, u: UserHandle, r: Boolean) = p.forEach(::cambiato)

            private fun cambiato(p: String) {
                Icone.dimentica(p)
                ricarica(c, comunque = true)
            }
        }, principale)
    }

    private const val MICROG = "com.google.android.gms"

    // la voce che Android inventa per le app senza icona: apre solo le informazioni
    private const val SENZA_ICONA = "android.app.AppDetailsActivity"
}

/** Le icone già disegnate alla misura giusta: scorrendo l'alfabeto non si legge più niente dal disco. */
object Icone {
    private val fila = Executors.newSingleThreadExecutor { r -> Thread(r, "icone").apply { priority = Thread.MIN_PRIORITY } }
    private val principale = Handler(Looper.getMainLooper())
    private val pronte = object : LruCache<String, Bitmap>(40 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    @Volatile
    private var giro = 0

    fun lato(c: Context) = (c.impostazioni.icona * c.resources.displayMetrics.density).toInt()

    private fun chiave(app: String, attivita: String) = "$app/$attivita"

    private fun disegna(c: Context, app: String, attivita: String): Bitmap? {
        val k = chiave(app, attivita)
        pronte.get(k)?.let { return it }
        val iniziato = giro
        val lato = lato(c)
        val d = c.getDrawableForPackageName(app, attivita) ?: return null
        // chi sceglie un pacchetto di icone vuole le sue forme
        val tonda = c.impostazioni.iconeTonde && c.impostazioni.pacchettoIcone.isEmpty()
        val b = if (tonda) Tondo.icona(d, lato) else d.toBitmap(lato, lato)
        if (iniziato == giro) pronte.put(k, b)
        return b
    }

    fun prepara(c: Context, app: String, attivita: String) = fila.execute { disegna(c, app, attivita) }

    fun mostra(v: ImageView, app: String, attivita: String) {
        val k = chiave(app, attivita)
        v.tag = k
        val pronta = pronte.get(k)
        v.setImageBitmap(pronta)
        if (pronta != null) return
        val c = v.context.applicationContext
        // davanti a tutte quelle preparate in anticipo
        subito.execute {
            val b = disegna(c, app, attivita)
            principale.post { if (v.tag == k) v.setImageBitmap(b) }
        }
    }

    private val subito = Executors.newSingleThreadExecutor()

    fun dimentica(app: String) = pronte.snapshot().keys.filter { it.startsWith("$app/") }.forEach { pronte.remove(it) }

    fun svuota() {
        giro++
        pronte.evictAll()
    }
}
