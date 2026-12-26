package org.fossify.home.activities

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.text.format.DateFormat
import android.view.ContextThemeWrapper
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.appcompat.widget.PopupMenu
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.AutoTransition
import androidx.transition.Transition
import androidx.transition.TransitionListenerAdapter
import androidx.transition.TransitionManager
import androidx.transition.TransitionSet
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.Passo
import it.ortix.launcher.app.Suggerimenti
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.home.Alfabeto
import it.ortix.launcher.home.App
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.Disposizione
import it.ortix.launcher.home.ElencoAdapter
import it.ortix.launcher.home.Icone
import it.ortix.launcher.home.MenuApp
import it.ortix.launcher.home.Musica
import it.ortix.launcher.home.PreferitiActivity
import it.ortix.launcher.home.Preferiti
import it.ortix.launcher.home.Riga
import it.ortix.launcher.home.Tinte
import it.ortix.launcher.home.VistaWidget
import it.ortix.launcher.home.Voce
import it.ortix.launcher.home.WidgetActivity
import it.ortix.launcher.home.WidgetHost
import it.ortix.launcher.home.apri
import it.ortix.launcher.home.apriApp
import it.ortix.launcher.home.apriAvviso
import it.ortix.launcher.home.apriCollegamento
import it.ortix.launcher.home.colora
import it.ortix.launcher.home.scarica
import it.ortix.launcher.home.toccoEMenu
import it.ortix.launcher.impostazioni
import it.ortix.launcher.notifiche.Archivio
import it.ortix.launcher.notifiche.ServizioNotifiche
import it.ortix.launcher.notifiche.Viva
import it.ortix.launcher.notifiche.Vive
import it.ortix.launcher.ui.AppOrtixActivity
import it.ortix.launcher.ui.RiassuntoActivity
import org.fossify.commons.extensions.getPopupMenuTheme
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.isQPlus
import org.fossify.home.R
import org.fossify.home.databinding.ActivityMainBinding
import org.fossify.home.databinding.OrtixAppBinding
import org.fossify.home.extensions.getLabel
import org.fossify.home.extensions.isDefaultLauncher
import org.fossify.home.extensions.roleManager
import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_SHORTCUT
import org.fossify.home.models.HomeScreenGridItem
import org.fossify.home.receivers.LockDeviceAdminReceiver
import java.util.Locale
import kotlin.math.abs

/**
 * La Home: in alto l'ora, in basso i preferiti, sul bordo l'alfabeto che apre l'elenco di tutte le app.
 * Il nome è quello della base, così chi aggiorna dalla 0.1.0 non deve scegliere di nuovo l'app Home.
 */
class MainActivity : SimpleActivity(), ElencoAdapter.Su {
    private val v by viewBinding(ActivityMainBinding::inflate)
    private lateinit var tinte: Tinte
    private lateinit var gesti: GestureDetector
    private lateinit var widgetHost: WidgetHost
    private val elenco = ElencoAdapter(this)
    private val menu by lazy { MenuApp(this) { mostraPreferiti() } }
    private val musica by lazy { Musica(this, ::mostraMusica) }

    private var elencoAperto = false
    private var cartellaAperta: Long? = null
    private var inPrimoPiano = false
    private var widgetMostrato = 0

    /** Le righe dei preferiti già sullo schermo, per cambiare solo gli avvisi quando arriva una notifica. */
    private var righe: List<Pair<HomeScreenGridItem, OrtixAppBinding>> = emptyList()
    private var disegnati: Any? = null

    private val preferitiCambiati: () -> Unit = {
        mostraPreferiti()
        mostraWidget()
    }
    private val appCambiate: () -> Unit = {
        disegnati = null
        mostraPreferiti()
        mostraElenco()
    }
    private val avvisiCambiati: () -> Unit = { runOnUiThread { mostraAvvisi() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        useDynamicTheme = false
        super.onCreate(savedInstanceState)
        setContentView(v.root)
        tinte = Tinte(this)
        widgetHost = WidgetHost(this)
        gesti = GestureDetector(this, Scorrimenti())
        preparaTestata()
        preparaBarra()
        preparaElenco()
        preparaBordi()
        savedInstanceState?.let {
            cartellaAperta = it.getLong(CARTELLA, -1).takeIf { id -> id >= 0 }
            if (it.getBoolean(APERTO)) apriElenco(subito = true)
        }
        if (savedInstanceState == null) {
            collegamentoDaFissare(intent)
            if (!impostazioni.preferitiScelti) startActivity(Intent(this, PreferitiActivity::class.java))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        menu.chiudi()
        when {
            elencoAperto -> chiudiElenco()
            cartellaAperta != null -> cartella(null)
            v.scorri.scrollY > 0 && inPrimoPiano -> v.scorri.smoothScrollTo(0, 0)
            inPrimoPiano && intent.hasCategory(Intent.CATEGORY_HOME) -> esegui(Gesto.HOME)
        }
        collegamentoDaFissare(intent)
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
        Preferiti.ascoltatori.add(preferitiCambiati)
        AppInstallate.ascoltatori.add(appCambiate)
        Vive.ascoltatori.add(avvisiCambiati)
        Archivio.ascoltatori.add(avvisiCambiati)
        Preferiti.carica(this)
        AppInstallate.ricarica(this)
        applicaTinte()
        mostraLato()
        disegnati = null
        mostraPreferiti()
        mostraElenco()
        mostraWidget()
        if (impostazioni.musica) musica.avvia() else mostraMusica(null)
    }

    override fun onResume() {
        super.onResume()
        inPrimoPiano = true
        barreDiSistema()
    }

    override fun onPause() {
        super.onPause()
        // il tasto Home dalla Home manda onPause un istante prima di onNewIntent
        v.root.postDelayed({ if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) inPrimoPiano = false }, 300)
    }

    override fun onStop() {
        super.onStop()
        inPrimoPiano = false
        Preferiti.ascoltatori.remove(preferitiCambiati)
        AppInstallate.ascoltatori.remove(appCambiate)
        Vive.ascoltatori.remove(avvisiCambiati)
        Archivio.ascoltatori.remove(avvisiCambiati)
        musica.ferma()
        runCatching { widgetHost.stopListening() }
        // al ritorno da un'app si trova la Home, non l'elenco dov'era
        if (!isChangingConfigurations) {
            chiudiElenco(subito = true)
            v.scorri.scrollTo(0, 0)
        }
    }

    override fun onDestroy() {
        menu.chiudi()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(APERTO, elencoAperto)
        outState.putLong(CARTELLA, cartellaAperta ?: -1)
    }

    override fun onBackPressedCompat(): Boolean {
        when {
            elencoAperto && v.elencoTesto.text.isNotEmpty() -> v.elencoTesto.text.clear()
            elencoAperto -> chiudiElenco()
            cartellaAperta != null -> cartella(null)
        }
        return true // dalla schermata iniziale non si esce
    }

    // ---- aspetto ----

    private fun applicaTinte() {
        val nuove = Tinte(this)
        tinte = nuove
        v.root.setBackgroundColor(nuove.velo)
        v.elenco.setBackgroundColor(nuove.veloElenco)
        v.alfabeto.colore = nuove.testo
        with(v.testata) {
            listOf(ora, data, musicaTitolo, musicaArtista).forEach { it.setTextColor(nuove.testo) }
            listOf(musicaPrima, musicaSuona, musicaDopo).forEach { it.imageTintList = nuove.tinta }
        }
        listOf(v.barraRaccolte, v.elencoTesto, v.elencoVuoto).forEach { it.setTextColor(nuove.testo) }
        v.elencoTesto.setHintTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(nuove.testo, 200))
        listOf(v.barraMenu, v.barraCerca, v.elencoChiudi).forEach { it.imageTintList = nuove.tinta }
        v.elencoRicerca.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = 26 * resources.displayMetrics.density
            setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(nuove.testo, 28))
        }
        elenco.tinte = nuove
        barreDiSistema()
    }

    private fun barreDiSistema() = WindowCompat.getInsetsController(window, window.decorView).run {
        isAppearanceLightStatusBars = tinte.chiaro
        isAppearanceLightNavigationBars = tinte.chiaro
    }

    /** Alfabeto a destra o a sinistra: i testi gli lasciano sempre il posto. */
    private fun mostraLato() {
        val sinistra = impostazioni.alfabetoASinistra
        val fascia = resources.getDimensionPixelSize(R.dimen.alfabeto_fascia)
        v.alfabeto.aSinistra = sinistra
        v.alfabeto.updateLayoutParams<FrameLayout.LayoutParams> { gravity = if (sinistra) Gravity.LEFT else Gravity.RIGHT }
        listOf(v.scorri, v.elencoApp).forEach { it.updatePadding(left = if (sinistra) fascia else 0, right = if (sinistra) 0 else fascia) }
        // ricerca dalla parte del pollice
        val verso = if (sinistra) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        v.barra.layoutDirection = verso
    }

    private fun preparaBordi() {
        val contenuto = v.root.findViewById<View>(R.id.affiancati) ?: v.scorri
        val densita = resources.displayMetrics.density
        val inPiedi = contenuto === v.scorri
        ViewCompat.setOnApplyWindowInsetsListener(v.root) { _, tutti ->
            val s = tutti.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val tastiera = tutti.getInsets(WindowInsetsCompat.Type.ime()).bottom
            contenuto.updateLayoutParams<MarginLayoutParams> { setMargins(s.left, s.top, s.right, bottomMargin) }
            v.barra.updateLayoutParams<MarginLayoutParams> { setMargins(s.left, 0, s.right, s.bottom) }
            v.elenco.updatePadding(left = s.left, right = s.right, bottom = maxOf(s.bottom, tastiera))
            val alto = resources.displayMetrics.heightPixels
            v.elencoApp.updateLayoutParams<MarginLayoutParams> { topMargin = s.top }
            v.elencoApp.updatePadding(top = if (inPiedi && tastiera == 0) (alto * 0.28f).toInt() else 0, bottom = (12 * densita).toInt())
            v.alfabeto.updateLayoutParams<MarginLayoutParams> { setMargins(s.left, 0, s.right, 0) }
            v.alfabeto.updatePadding(
                top = s.top + if (inPiedi) (alto * 0.28f).toInt() else (8 * densita).toInt(),
                bottom = s.bottom + ((if (inPiedi) 84 else 64) * densita).toInt()
            )
            v.alfabeto.isVisible = tastiera == 0
            tutti
        }
        v.barra.addOnLayoutChangeListener { _, _, sopra, _, _, _, primaSopra, _, _ ->
            if (sopra != primaSopra) contenuto.post {
                contenuto.updateLayoutParams<MarginLayoutParams> { bottomMargin = v.root.height - v.barra.top }
            }
        }
    }

    // ---- in alto ----

    private fun preparaTestata() = with(v.testata) {
        ora.format12Hour = "h:mm"
        ora.format24Hour = "HH:mm"
        val giorno = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
        data.format12Hour = giorno
        data.format24Hour = giorno
        ora.setOnClickListener { apri(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        data.setOnClickListener {
            val oggi = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(System.currentTimeMillis().toString()).build()
            apri(Intent(Intent.ACTION_VIEW, oggi))
        }
    }

    private fun mostraMusica(b: Musica.Brano?) = with(v.testata) {
        musica.isVisible = b != null
        if (b == null) return@with
        musicaTitolo.text = b.titolo
        musicaArtista.text = b.artista
        musicaArtista.isVisible = b.artista.isNotEmpty()
        musicaSuona.setImageResource(
            if (b.suona) org.fossify.commons.R.drawable.ic_pause_vector else org.fossify.commons.R.drawable.ic_play_vector
        )
        musicaSuona.contentDescription = getString(if (b.suona) R.string.musica_pausa else R.string.musica_suona)
        musicaSuona.setOnClickListener { if (b.suona) b.comandi.pause() else b.comandi.play() }
        musicaPrima.setOnClickListener { b.comandi.skipToPrevious() }
        musicaDopo.setOnClickListener { b.comandi.skipToNext() }
        musicaBrano.setOnClickListener { if (!apriAvviso(b.apre)) apriApp(b.app, "") }
    }

    private fun mostraWidget() {
        val e = Preferiti.elementi?.let { Disposizione.widget(it) }
        val posto = v.testata.widget
        val info = e?.let { AppWidgetManager.getInstance(this).getAppWidgetInfo(it.widgetId) }
        posto.isVisible = info != null
        if (e == null || info == null) {
            posto.removeAllViews()
            widgetMostrato = 0
            return
        }
        if (widgetMostrato != e.widgetId) {
            posto.removeAllViews()
            posto.addView(widgetHost.createView(applicationContext, e.widgetId, info))
            widgetMostrato = e.widgetId
        }
        (posto.getChildAt(0) as? VistaWidget)?.suPressione = { startActivity(Intent(this, WidgetActivity::class.java)) }
        val altezza = WidgetActivity.altezza(this, info)
        posto.updateLayoutParams { height = (altezza * resources.displayMetrics.density).toInt() }
        posto.post {
            val largo = (posto.width / resources.displayMetrics.density).toInt()
            AppWidgetManager.getInstance(this).updateAppWidgetOptions(
                e.widgetId, Bundle().apply {
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, largo)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, largo)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, altezza)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, altezza)
                }
            )
        }
    }

    // ---- preferiti ----

    private fun mostraPreferiti() {
        val elementi = Preferiti.elementi ?: return
        val voci = Disposizione.voci(elementi)
        if (voci.none { it.id == cartellaAperta }) cartellaAperta = null
        val predefinita = isDefaultLauncher()
        val chiave = listOf(voci, cartellaAperta, predefinita)
        if (chiave != disegnati) {
            disegnati = chiave
            v.preferiti.removeAllViews()
            righe = voci.flatMap { voce ->
                listOf(riga(voce)) + if (voce.id == cartellaAperta) voce.dentro.map { riga(Voce(it), dentro = true) } else emptyList()
            }
            if (voci.isEmpty()) invito(R.string.scegli_preferiti) { startActivity(Intent(this, PreferitiActivity::class.java)) }
            if (!predefinita) invito(R.string.usa_come_home, ::chiediHome)
        }
        mostraAvvisi()
    }

    private fun riga(voce: Voce, dentro: Boolean = false): Pair<HomeScreenGridItem, OrtixAppBinding> {
        val e = voce.elemento
        val r = OrtixAppBinding.inflate(LayoutInflater.from(this), v.preferiti, true)
        r.colora(tinte)
        r.appNome.text = e.title
        if (dentro) r.root.updatePadding(left = (28 * resources.displayMetrics.density).toInt())
        when (e.type) {
            ITEM_TYPE_FOLDER -> {
                r.appIcona.setImageResource(org.fossify.commons.R.drawable.ic_folder_vector)
                r.appIcona.imageTintList = tinte.tinta
                r.appIcona.alpha = 0.85f
                r.appFreccia.isVisible = true
                r.appFreccia.rotation = if (voce.id == cartellaAperta) 180f else 0f
                ViewCompat.setStateDescription(
                    r.appRiga, getString(if (voce.id == cartellaAperta) R.string.cartella_aperta else R.string.cartella_chiusa)
                )
            }
            ITEM_TYPE_SHORTCUT -> r.appIcona.setImageBitmap(e.icon)
            else -> Icone.mostra(r.appIcona, e.packageName, e.activityName)
        }
        r.appRiga.toccoEMenu({
            when (e.type) {
                ITEM_TYPE_FOLDER -> cartella(if (cartellaAperta == e.id) null else e.id)
                ITEM_TYPE_SHORTCUT -> apriCollegamento(e)
                else -> apriApp(e.packageName, e.activityName, r.appIcona)
            }
        }, { menu.apri(e, r.appRiga) })
        return e to r
    }

    private fun invito(testo: Int, su: () -> Unit) = OrtixAppBinding.inflate(LayoutInflater.from(this), v.preferiti, true).run {
        colora(tinte)
        appNome.setText(testo)
        appNome.textSize = 16f
        appIcona.setImageResource(R.mipmap.ic_launcher)
        appRiga.setOnClickListener { su() }
    }

    private fun cartella(id: Long?) {
        cartellaAperta = id
        val passaggio = AutoTransition().setOrdering(TransitionSet.ORDERING_TOGETHER).setDuration(140)
        // le misure sono quelle vere solo ad animazione finita
        passaggio.addListener(object : TransitionListenerAdapter() {
            override fun onTransitionEnd(transition: Transition) {
                if (id != null) v.scorri.post { mostraDentro(id) }
            }
        })
        TransitionManager.beginDelayedTransition(v.colonna, passaggio)
        mostraPreferiti()
    }

    /** Una cartella vicina al fondo si aprirebbe fuori dallo schermo: si scorre quanto basta per vederne le app. */
    private fun mostraDentro(id: Long) {
        val sue = righe.filter { (e, _) -> e.id == id || e.parentId == id }.map { it.second.root }
        if (sue.size < 2 || cartellaAperta != id) return
        val cima = v.preferiti.top + sue.first().top
        val fondo = v.preferiti.top + sue.last().bottom - v.scorri.height
        if (fondo > v.scorri.scrollY) v.scorri.smoothScrollTo(0, minOf(fondo, cima))
    }

    /** Sotto ogni preferito la sua notifica più recente; una cartella mostra la più recente delle sue app. */
    private fun mostraAvvisi() {
        val concesso = ServizioNotifiche.concesso(this)
        val vive = if (concesso) Vive.app else emptyMap()
        val propria = if (concesso && Archivio.nonLette(this) > 0) setOf(packageName) else emptySet()
        val puntini = if (impostazioni.puntini) vive.keys + propria else emptySet()
        val leggibili = if (impostazioni.anteprime) vive else emptyMap()
        val tutti = Preferiti.elementi.orEmpty()
        righe.forEach { (e, r) ->
            val app = when (e.type) {
                ITEM_TYPE_FOLDER -> if (e.id == cartellaAperta) emptyList() else tutti.filter { it.parentId == e.id }
                ITEM_TYPE_SHORTCUT -> emptyList()
                else -> listOf(e)
            }.map { it.packageName }
            val viva = app.mapNotNull { leggibili[it] }.maxByOrNull { it.quando }?.takeIf { it.inBreve.isNotEmpty() }
            r.appAvviso.isVisible = viva != null
            r.appPuntino.isVisible = viva == null && app.any { it in puntini }
            r.appRiga.contentDescription = if (r.appPuntino.isVisible) getString(R.string.con_notifica, e.title) else null
            if (viva != null) {
                val nome = if (e.type == ITEM_TYPE_FOLDER) tutti.firstOrNull { it.packageName == viva.app }?.title.orEmpty() + ": " else ""
                val altre = if (viva.quante > 1) " (+${viva.quante - 1})" else ""
                r.appAvviso.text = nome + viva.inBreve + altre
                r.appAvviso.setOnClickListener { apriViva(viva) }
            }
        }
        elenco.puntini = puntini
        val raccolte = if (concesso) Archivio.nonLette(this) else 0
        v.barraRaccolte.text = if (raccolte == 0) "" else resources.getQuantityString(R.plurals.raccolte_home, raccolte, raccolte)
        v.barraRaccolte.visibility = if (raccolte == 0) View.INVISIBLE else View.VISIBLE
    }

    private fun apriViva(viva: Viva) {
        if (apriAvviso(Vive.aperture[viva.chiave])) ServizioNotifiche.letta(viva.chiave) else apriApp(viva.app, "")
    }

    // ---- in basso ----

    private fun preparaBarra() {
        v.barraCerca.setOnClickListener { apriElenco(cerca = true) }
        v.barraRaccolte.setOnClickListener { startActivity(Intent(this, RiassuntoActivity::class.java)) }
        v.barraMenu.setOnClickListener { menuHome() }
        v.colonna.setOnLongClickListener {
            menuHome()
            true
        }
        ViewCompat.setAccessibilityDelegate(v.colonna, object : androidx.core.view.AccessibilityDelegateCompat() {
            // il menu ha già il suo pulsante: TalkBack non deve fermarsi sullo sfondo
            override fun onInitializeAccessibilityNodeInfo(host: View, info: androidx.core.view.accessibility.AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.isLongClickable = false
            }
        })
        val doppio = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                esegui(Gesto.DOPPIO)
                return true
            }
        })
        @SuppressLint("ClickableViewAccessibility")
        v.colonna.setOnTouchListener { _, e ->
            doppio.onTouchEvent(e)
            false
        }
    }

    private fun menuHome() {
        PopupMenu(ContextThemeWrapper(this, getPopupMenuTheme()), v.barraMenu, Gravity.TOP).apply {
            fun voce(nome: Int, su: () -> Unit) = menu.add(nome).setOnMenuItemClickListener {
                su()
                true
            }
            fun <T> pagina(c: Class<T>) = startActivity(Intent(this@MainActivity, c))
            voce(R.string.tutte_le_app) { apriElenco() }
            voce(R.string.scegli_preferiti) { pagina(PreferitiActivity::class.java) }
            voce(R.string.widget_in_alto) { pagina(WidgetActivity::class.java) }
            voce(org.fossify.commons.R.string.wallpapers) { apri(Intent(Intent.ACTION_SET_WALLPAPER)) }
            voce(R.string.riassunto) { pagina(RiassuntoActivity::class.java) }
            voce(R.string.app_ortix) { pagina(AppOrtixActivity::class.java) }
            voce(R.string.launcher_settings) { pagina(SettingsActivity::class.java) }
            if (!isDefaultLauncher()) voce(R.string.usa_come_home, ::chiediHome)
            show()
        }
    }

    private fun chiediHome() {
        if (isQPlus() && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            @Suppress("DEPRECATION")
            startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
        } else {
            apri(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    // ---- elenco e alfabeto ----

    private fun preparaElenco() {
        v.elenco.alpha = 0f
        v.elencoApp.adapter = elenco
        v.elencoApp.itemAnimator = null
        v.elencoApp.setHasFixedSize(true)
        v.elencoApp.setItemViewCacheSize(8)
        v.elencoApp.recycledViewPool.setMaxRecycledViews(1, 24)
        v.elencoApp.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(r: RecyclerView, stato: Int) {
                if (stato == RecyclerView.SCROLL_STATE_DRAGGING) hideKeyboard(v.elencoTesto)
                if (stato == RecyclerView.SCROLL_STATE_IDLE) {
                    elenco.righe.getOrNull(gestoreElenco.findFirstVisibleItemPosition())?.let { v.alfabeto.segna(it.lettera) }
                }
            }
        })
        v.elencoTesto.doAfterTextChanged { mostraElenco() }
        v.elencoTesto.setOnEditorActionListener { _, azione, evento ->
            val invio = azione == EditorInfo.IME_ACTION_GO || evento?.action == android.view.KeyEvent.ACTION_DOWN
            if (invio && v.elencoTesto.text.isNotBlank()) {
                (elenco.righe.firstOrNull { it is Riga.DiApp } as? Riga.DiApp)?.let { apriApp(it.app.pacchetto, it.app.attivita) }
            }
            true
        }
        v.elencoChiudi.setOnClickListener { chiudiElenco() }
        v.alfabeto.suLettera = ::allaLettera
        v.alfabeto.suRilascio = { elenco.illumina(null, v.elencoApp) }
    }

    private val gestoreElenco get() = v.elencoApp.layoutManager as LinearLayoutManager

    private fun mostraElenco() {
        val p = AppInstallate.presenti ?: return
        val domanda = v.elencoTesto.text.toString()
        val nuove = if (domanda.isBlank()) {
            val s = Suggerimenti(p.catalogo, p.pacchetti, impostazioni.suggerimentiChiusi, impostazioni.suggerimenti)
            Riga.componi(p.app, s.accanto(p.generi), s.inFondo)
        } else {
            Alfabeto.cerca(p.app, domanda).map { Riga.DiApp(it, "") }
        }
        v.alfabeto.lettere = p.app.map { Alfabeto.lettera(it.nome) }.distinct()
        // i risultati stanno in basso, sopra la tastiera
        gestoreElenco.stackFromEnd = domanda.isNotBlank()
        v.elencoVuoto.isVisible = nuove.isEmpty()
        if (nuove == elenco.righe) return
        elenco.mostra(nuove)
        if (domanda.isNotBlank()) v.elencoApp.scrollToPosition(0)
    }

    /** La lettera arriva accanto al dito, purché le sue app stiano tutte sullo schermo. */
    private fun allaLettera(lettera: String, y: Float) {
        if (v.elencoTesto.text.isNotEmpty()) v.elencoTesto.text.clear()
        apriElenco()
        val posto = elenco.righe.indexOfFirst { it is Riga.Lettera && it.lettera == lettera }
        if (posto < 0) return
        val densita = resources.displayMetrics.density * resources.configuration.fontScale.coerceAtLeast(1f)
        val alta = (elenco.righe.count { it.lettera == lettera } * 62 * densita).toInt()
        val altezza = v.elencoApp.height.takeIf { it > 0 } ?: (v.root.height * 0.9f).toInt()
        // lo spostamento si conta da sotto il margine superiore dell'elenco
        val cima = minOf(y - v.elencoApp.top - 56 * densita, (altezza - v.elencoApp.paddingBottom - alta).toFloat()).coerceAtLeast(v.elencoApp.paddingTop * 0.3f)
        elenco.illumina(lettera, v.elencoApp)
        gestoreElenco.scrollToPositionWithOffset(posto, cima.toInt() - v.elencoApp.paddingTop)
    }

    private fun apriElenco(cerca: Boolean = false, subito: Boolean = false) {
        if (!elencoAperto) {
            elencoAperto = true
            val casa = v.root.findViewById<View>(R.id.affiancati) ?: v.scorri
            v.elenco.isVisible = true
            if (subito) {
                v.elenco.alpha = 1f
                casa.visibility = View.INVISIBLE
                v.barra.visibility = View.INVISIBLE
            } else {
                v.elenco.animate().alpha(1f).setDuration(DURATA).withEndAction(null).start()
                listOf(casa, v.barra).forEach { b ->
                    b.animate().alpha(0f).setDuration(DURATA).withEndAction { b.visibility = View.INVISIBLE }.start()
                }
            }
        }
        if (cerca) {
            v.elencoTesto.requestFocus()
            showKeyboard(v.elencoTesto)
        }
    }

    private fun chiudiElenco(subito: Boolean = false) {
        if (!elencoAperto) return
        elencoAperto = false
        val casa = v.root.findViewById<View>(R.id.affiancati) ?: v.scorri
        hideKeyboard(v.elencoTesto)
        v.elencoTesto.clearFocus()
        elenco.illumina(null, v.elencoApp)
        val fine = {
            v.elenco.isVisible = false
            v.elencoTesto.text.clear()
            v.elencoApp.scrollToPosition(0)
        }
        listOf(casa, v.barra).forEach { b ->
            b.animate().cancel()
            b.visibility = View.VISIBLE
            if (subito) b.alpha = 1f else b.animate().alpha(1f).setDuration(DURATA).withEndAction(null).start()
        }
        v.elenco.animate().cancel()
        if (subito) {
            v.elenco.alpha = 0f
            fine()
        } else {
            v.elenco.animate().alpha(0f).setDuration(DURATA).withEndAction { if (!elencoAperto) fine() }.start()
        }
    }

    override fun apri(app: App, da: View) = apriApp(app.pacchetto, app.attivita, da)

    override fun menu(app: App, da: View) {
        hideKeyboard(v.elencoTesto)
        menu.apri(app, da)
    }

    override fun scarica(passo: Passo.Scarica) = (this as android.content.Context).scarica(passo)

    override fun chiudi(app: AppOrtix) {
        impostazioni.chiudiSuggerimento(app.pacchetto)
        toast(getString(R.string.suggerimento_chiuso, app.nome))
        mostraElenco()
    }

    // ---- gesti ----

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        gesti.onTouchEvent(e)
        return super.dispatchTouchEvent(e)
    }

    /** Si scorre l'elenco finché c'è da scorrere; solo dai bordi parte il gesto. */
    private inner class Scorrimenti : GestureDetector.SimpleOnGestureListener() {
        private var suAlFondo = false
        private var giuInCima = false
        private var valido = false

        override fun onDown(e: MotionEvent): Boolean {
            val scorre: View = if (elencoAperto) v.elencoApp else v.scorri
            suAlFondo = !scorre.canScrollVertically(1)
            giuInCima = !scorre.canScrollVertically(-1)
            val fascia = resources.getDimension(R.dimen.alfabeto_fascia)
            val sulBordo = if (v.alfabeto.aSinistra) e.x < fascia else e.x > v.root.width - fascia
            valido = !(sulBordo && v.alfabeto.isVisible)
            return false
        }

        override fun onFling(da: MotionEvent?, a: MotionEvent, vx: Float, vy: Float): Boolean {
            if (!valido || da == null || abs(vy) < 2 * abs(vx) || abs(a.y - da.y) < 48 * resources.displayMetrics.density) return false
            when {
                elencoAperto -> if (vy > 0 && giuInCima) chiudiElenco()
                vy < 0 && suAlFondo -> esegui(Gesto.SU)
                vy > 0 && giuInCima -> esegui(Gesto.GIU)
            }
            return false
        }
    }

    private fun esegui(gesto: Gesto) {
        when (impostazioni.azione(gesto)) {
            Azione.NESSUNA -> Unit
            Azione.CASSETTO -> apriElenco()
            Azione.CERCA -> apriElenco(cerca = true)
            Azione.NOTIFICHE -> apriTendina("expandNotificationsPanel")
            Azione.RAPIDE -> apriTendina("expandSettingsPanel")
            Azione.RIASSUNTO -> startActivity(Intent(this, RiassuntoActivity::class.java))
            Azione.BLOCCA -> blocca()
            Azione.IMPOSTAZIONI -> startActivity(Intent(this, SettingsActivity::class.java))
            Azione.APP -> impostazioni.appDelGesto(gesto).takeIf { it.isNotEmpty() }?.let { apriApp(it, "") }
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun apriTendina(metodo: String) {
        try {
            Class.forName("android.app.StatusBarManager").getMethod(metodo).invoke(getSystemService("statusbar"))
        } catch (_: Exception) {
            // alcuni produttori non lo permettono
        }
    }

    private fun blocca() {
        val componente = ComponentName(this, LockDeviceAdminReceiver::class.java)
        val amministratore = getSystemService(DevicePolicyManager::class.java)
        if (amministratore.isAdminActive(componente)) {
            amministratore.lockNow()
        } else {
            apri(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componente)
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.lock_device_admin_hint))
            )
        }
    }

    /** «Aggiungi alla schermata Home» da un'altra app: il collegamento diventa un preferito. */
    private fun collegamentoDaFissare(intent: Intent) {
        if (intent.action != LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT) return
        val apps = getSystemService(LauncherApps::class.java)
        val richiesta = apps.getPinItemRequest(intent) ?: return
        val info = richiesta.shortcutInfo ?: return
        val icona = apps.getShortcutBadgedIconDrawable(info, resources.displayMetrics.densityDpi)
        val lato = resources.getDimensionPixelSize(R.dimen.icona_app)
        val nuovo = HomeScreenGridItem().apply {
            packageName = info.`package`
            title = info.getLabel()
            type = ITEM_TYPE_SHORTCUT
            shortcutId = info.id
            icon = (icona ?: android.graphics.Color.TRANSPARENT.toDrawable()).toBitmap(lato, lato)
        }
        if (runCatching { richiesta.isValid && richiesta.accept() }.getOrDefault(false)) {
            Preferiti.cambia(this) { Disposizione.aggiungi(it, nuovo) }
        }
    }

    private companion object {
        const val APERTO = "elenco_aperto"
        const val CARTELLA = "cartella_aperta"
        const val DURATA = 130L
    }
}
