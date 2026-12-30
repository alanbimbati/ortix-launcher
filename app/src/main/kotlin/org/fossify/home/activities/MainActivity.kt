package org.fossify.home.activities

import android.os.Build
import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.text.format.DateFormat
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import android.view.ViewOutlineProvider
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import it.ortix.launcher.Impostazioni
import it.ortix.launcher.feeder.Foglio
import it.ortix.launcher.feeder.Pannello
import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.Passo
import it.ortix.launcher.app.Suggerimenti
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.home.Alfabeto
import it.ortix.launcher.home.AlfabetoView
import it.ortix.launcher.home.App
import it.ortix.launcher.home.AppInstallate
import it.ortix.launcher.home.Aspetto
import it.ortix.launcher.home.Carta
import it.ortix.launcher.home.Disposizione
import it.ortix.launcher.home.ElencoAdapter
import it.ortix.launcher.home.Eventi
import it.ortix.launcher.home.Evento
import it.ortix.launcher.home.Icone
import it.ortix.launcher.home.CartellaActivity
import it.ortix.launcher.home.SuggeriteActivity
import it.ortix.launcher.home.nomeDi
import it.ortix.launcher.home.proposteCartelle
import it.ortix.launcher.home.MenuApp
import it.ortix.launcher.home.Musica
import it.ortix.launcher.home.Preferiti
import it.ortix.launcher.home.PreferitiActivity
import it.ortix.launcher.home.Riga
import it.ortix.launcher.home.Tinte
import it.ortix.launcher.home.Tondo
import it.ortix.launcher.home.VistaWidget
import it.ortix.launcher.home.Voce
import it.ortix.launcher.home.WidgetActivity
import it.ortix.launcher.home.WidgetHost
import it.ortix.launcher.home.apri
import it.ortix.launcher.home.apriApp
import it.ortix.launcher.home.apriAvviso
import it.ortix.launcher.home.apriCollegamento
import it.ortix.launcher.home.colora
import it.ortix.launcher.home.inBreve
import it.ortix.launcher.home.scarica
import it.ortix.launcher.home.scrivi
import it.ortix.launcher.home.soloIcona
import it.ortix.launcher.home.toccoEMenu
import it.ortix.launcher.home.vesti
import it.ortix.launcher.impostazioni
import it.ortix.launcher.notifiche.Archivio
import it.ortix.launcher.notifiche.ServizioNotifiche
import it.ortix.launcher.notifiche.Stato
import it.ortix.launcher.notifiche.Viva
import it.ortix.launcher.notifiche.Vive
import it.ortix.launcher.sfondi.Anteprima
import it.ortix.launcher.sfondi.Sfondi
import it.ortix.launcher.sfondi.SfondoOrtix
import it.ortix.launcher.ui.AppOrtixActivity
import it.ortix.launcher.ui.FiltroActivity
import it.ortix.launcher.ui.RiassuntoActivity
import it.ortix.launcher.ui.chiediAccessoNotifiche
import java.util.Locale
import kotlin.math.abs
import org.fossify.commons.R as C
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

/**
 * La Home: l'ora, pochi preferiti e, sul bordo, l'alfabeto che apre l'elenco di tutte le app.
 * Il resto sta in una carta: tenendo premuto lo sfondo, oppure scorrendo un'app di lato.
 * Il nome è quello della base, così chi aggiorna dalla 0.1.0 non deve scegliere di nuovo l'app Home.
 */
class MainActivity : SimpleActivity(), ElencoAdapter.Su {
    private val v by viewBinding(ActivityMainBinding::inflate)
    private lateinit var tinte: Tinte
    private lateinit var gesti: GestureDetector
    private lateinit var widgetHost: WidgetHost
    private val elenco = ElencoAdapter(this)
    private val carta by lazy { Carta(this, v.radice) }
    private val menu by lazy { MenuApp(this) { mostraPreferiti() } }
    private val musica by lazy { Musica(this, ::mostraMusica) }
    private val eventi by lazy { Eventi(this, ::mostraEventi) }
    private val anteprima by lazy { Anteprima(this, v.radice, v.elenco, ::rivesti, ::chiediSfondo) }
    private lateinit var aspetto: Aspetto
    private var brano: Musica.Brano? = null
    private val chiediCalendario = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        impostazioni.chiestoCalendario = true
        impostazioni.eventi = it
        eventi.avvia()
        mostraDomanda()
    }

    private var elencoAperto = false
    private var cercando = false
    private var ultimaLettera = ""

    /** Quando si è usciti dall'elenco: chi torna subito lo ritrova dov'era. */
    private var uscita = 0L
    private var bordi = Insets.NONE
    private var tastiera = 0
    private var inPrimoPiano = false
    private var widgetMostrato = 0

    /** Le righe dei preferiti già sullo schermo, per cambiare solo gli avvisi quando arriva una notifica. */
    private var righe: List<Pair<HomeScreenGridItem, OrtixAppBinding>> = emptyList()
    private var disegnati: Any? = null

    private val preferitiCambiati: () -> Unit = {
        carta.chiudi()
        mostraPreferiti()
        mostraWidget()
        mostraDomanda()
    }
    private val appCambiate: () -> Unit = {
        disegnati = null
        mostraPreferiti()
        mostraElenco()
        mostraDomanda()
    }
    private val avvisiCambiati: () -> Unit = { runOnUiThread { mostraAvvisi() } }
    // Android collega o scollega il servizio un attimo prima di scrivere chi ha l'accesso: si riguarda poco dopo.
    private val statoFiltroCambiato: () -> Unit = {
        runOnUiThread {
            mostraDomanda()
            v.root.postDelayed({ mostraDomanda() }, DOPO_IL_CAMBIO)
        }
    }
    private val riguardaFiltro = Runnable { mostraDomanda() }

    /** L'avviso «il filtro non è collegato» chiuso con la crocetta: non torna finché il launcher resta acceso. */
    private var scollegatoVisto = false

    override fun onCreate(savedInstanceState: Bundle?) {
        useDynamicTheme = false
        super.onCreate(savedInstanceState)
        setContentView(v.root)
        impostazioni.passaFeederADestra()
        tinte = Tinte.home(this)
        aspetto = Aspetto(this)
        widgetHost = WidgetHost(this)
        gesti = GestureDetector(this, Scorrimenti())
        preparaTestata()
        preparaSfondo()
        preparaElenco()
        preparaBordi()
        savedInstanceState?.let {
            if (it.getBoolean(APERTO)) apriElenco(subito = true)
            if (it.getInt(SFONDO, -1) >= 0) v.root.post { apriSfondi(it.getInt(SFONDO)) }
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
        // chi arriva da un'altra app trova la Home come la decide onStart
        if (inPrimoPiano) when {
            foglio.visibile -> foglio.chiudi()
            carta.aperta -> carta.chiudi()
            elencoAperto -> chiudiElenco()
            anteprima.aperta -> anteprima.chiudi()
            v.scorri.scrollY > 0 -> v.scorri.smoothScrollTo(0, 0)
            intent.hasCategory(Intent.CATEGORY_HOME) -> esegui(Gesto.HOME)
        }
        collegamentoDaFissare(intent)
    }

    override fun onStart() {
        super.onStart()
        if (uscita > 0 && SystemClock.elapsedRealtime() - uscita > RITORNO) chiudiElenco(subito = true)
        uscita = 0
        widgetHost.startListening()
        Preferiti.ascoltatori.add(preferitiCambiati)
        AppInstallate.ascoltatori.add(appCambiate)
        Vive.ascoltatori.add(avvisiCambiati)
        Archivio.ascoltatori.add(avvisiCambiati)
        ServizioNotifiche.ascoltatoriStato.add(statoFiltroCambiato)
        Preferiti.carica(this)
        AppInstallate.ricarica(this)
        applicaTinte()
        applicaAspetto()
        mostraLato()
        disegnati = null
        mostraPreferiti()
        mostraElenco()
        mostraWidget()
        if (impostazioni.musica) musica.avvia() else mostraMusica(null)
        eventi.avvia()
        mostraDomanda()
    }

    override fun onResume() {
        super.onResume()
        inPrimoPiano = true
        barreDiSistema()
        // tornando dalla schermata di Android dell'accesso la Home non sempre riparte da onStart
        mostraDomanda()
    }

    override fun onPause() {
        super.onPause()
        // il tasto Home dalla Home manda onPause un istante prima di onNewIntent
        v.root.postDelayed({ if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) inPrimoPiano = false }, 300)
    }

    override fun onStop() {
        super.onStop()
        inPrimoPiano = false
        it.ortix.launcher.copia.CartellaOrtix.dopoLaHome(this)
        Preferiti.ascoltatori.remove(preferitiCambiati)
        AppInstallate.ascoltatori.remove(appCambiate)
        Vive.ascoltatori.remove(avvisiCambiati)
        Archivio.ascoltatori.remove(avvisiCambiati)
        ServizioNotifiche.ascoltatoriStato.remove(statoFiltroCambiato)
        v.root.removeCallbacks(riguardaFiltro)
        musica.ferma()
        eventi.ferma()
        runCatching { widgetHost.stopListening() }
        if (!isChangingConfigurations) {
            foglio.chiudi(subito = true)
            carta.chiudi(subito = true)
            anteprima.chiudi()
            if (cercando) chiudiElenco(subito = true) else elenco.illumina(null, v.elencoApp)
            uscita = SystemClock.elapsedRealtime()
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
        if (anteprima.aperta) outState.putInt(SFONDO, anteprima.numero)
    }

    override fun onBackPressedCompat(): Boolean {
        when {
            foglio.visibile -> foglio.chiudi()
            carta.aperta -> carta.chiudi()
            elencoAperto && v.elencoTesto.text.isNotEmpty() -> v.elencoTesto.text.clear()
            elencoAperto -> chiudiElenco()
            anteprima.aperta -> anteprima.chiudi()
        }
        return true // dalla schermata iniziale non si esce
    }

    // ---- aspetto ----

    private fun applicaTinte() {
        val nuove = Tinte.home(this, anteprima.scelto ?: Sfondi.attuale(this))
        tinte = nuove
        v.root.setBackgroundColor(nuove.velo)
        v.elenco.setBackgroundColor(nuove.veloElenco)
        v.alfabeto.colore = nuove.testo
        v.alfabeto.ombra = nuove.ombra
        v.alfabeto.velo = nuove.veloAlfabeto
        v.alfabeto.accento = nuove.accento
        with(v.testata) {
            listOf(ora, data, evento, musicaTitolo, musicaArtista, domanda.suggeritaNome, domanda.suggeritaFrase, domanda.suggeritaScarica)
                .forEach { it.colora(nuove) }
            listOf(musicaPrima, musicaSuona, musicaDopo, domanda.suggeritaChiudi).forEach { it.imageTintList = nuove.tinta }
            musicaCerchio.backgroundTintList = nuove.tinta
            domanda.root.background = scheda(nuove.testo, 20)
        }
        listOf(v.elencoTesto, v.elencoVuoto).forEach { it.colora(nuove) }
        v.elencoTesto.setHintTextColor(ColorUtils.setAlphaComponent(nuove.testo, 200))
        listOf(v.elencoCerca, v.elencoChiudi).forEach { it.imageTintList = nuove.tinta }
        v.elencoRicerca.background = scheda(nuove.testo, 26)
        elenco.tinte = nuove
        // la scheda della domanda può stare sopra la pianta: le serve un fondo suo
        if (nuove.ortix) v.testata.domanda.root.background = scheda(nuove.sfondo, 20, 170)
        fermaTesti()
        barreDiSistema()
    }

    /** Con uno sfondo Ortix i testi della Home si fermano prima della pianta. Con i caratteri molto grandi conta di più leggerli interi. */
    private fun fermaTesti() {
        val largo = v.root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val libero = if (Tinte.grandi(this)) 0.80f else 0.58f
        val sinistra = impostazioni.alfabetoASinistra
        val fascia = if (sinistra) 0 else fasciaAlfabeto()
        val resta = if (tinte.ortix) (largo * (1 - libero)).toInt().coerceAtLeast(fascia) else fascia
        val prima = if (sinistra) (fasciaAlfabeto() - if (tinte.ortix) aspetto.dp(20) else 0).coerceAtLeast(0) else 0
        contenuto.updatePadding(
            // fra l'alfabeto a sinistra e la pianta a destra lo spazio è poco: ci si accosta alle lettere
            left = prima,
            right = if (inPiedi) fascia else resta
        )
        val fine = if (inPiedi) resta - fascia else 0
        listOf(v.preferiti, v.testata.data, v.testata.evento).forEach { t ->
            t.updateLayoutParams<MarginLayoutParams> { marginEnd = fine }
        }
        // la copertina cede il posto ai tre comandi, che devono starci sempre
        val oltre = (fine - largo / 25).coerceAtLeast(0)
        val copertina = if (oltre == 0) aspetto.dp(84) else minOf(aspetto.dp(84), largo - prima - fascia - oltre - aspetto.dp(COMANDI))
        with(v.testata) {
            musica.updateLayoutParams<MarginLayoutParams> { marginEnd = oltre }
            musicaCopertina.updateLayoutParams<MarginLayoutParams> {
                width = copertina.coerceAtLeast(0)
                height = width
            }
            musicaCopertina.isVisible = copertina >= aspetto.dp(36)
            musicaArtista.alpha = if (tinte.ortix) 1f else 0.85f
        }
    }

    private fun scheda(colore: Int, raggio: Int, quanto: Int = 36) = android.graphics.drawable.GradientDrawable().apply {
        cornerRadius = raggio * resources.displayMetrics.density
        setColor(ColorUtils.setAlphaComponent(colore, quanto))
    }

    /** Misura delle icone, carattere e nomi. */
    private fun applicaAspetto() {
        aspetto = Aspetto(this)
        val t = aspetto.carattere
        with(v.testata) {
            ora.typeface = t ?: Typeface.create("sans-serif-light", Typeface.NORMAL)
            listOf(data, evento, musicaTitolo, musicaArtista, domanda.suggeritaNome, domanda.suggeritaFrase).forEach { it.scrivi(t) }
            domanda.suggeritaScarica.scrivi(t, grassetto = true)
        }
        listOf(v.elencoTesto, v.elencoVuoto).forEach { it.scrivi(t) }
        v.alfabeto.carattere = t
        v.alfabeto.vibra = impostazioni.vibrazione
        v.preferiti.rientro = if (aspetto.nomiHome) 0 else aspetto.dp(Aspetto.MARGINE - 12)
        elenco.aspetto = aspetto
    }

    private fun barreDiSistema() = WindowCompat.getInsetsController(window, window.decorView).run {
        isAppearanceLightStatusBars = tinte.chiaro
        isAppearanceLightNavigationBars = tinte.chiaro
    }

    private val contenuto get() = v.root.findViewById<View>(R.id.affiancati) ?: v.scorri
    private val inPiedi get() = contenuto === v.scorri

    /** Alfabeto a destra, a sinistra o nascosto: i testi gli lasciano sempre il posto. */
    @SuppressLint("RtlHardcoded") // la mano non cambia con la lingua
    private fun mostraLato() {
        val sinistra = impostazioni.alfabetoASinistra
        val fascia = fasciaAlfabeto()
        val lato = if (sinistra) Gravity.LEFT else Gravity.RIGHT
        v.alfabeto.aSinistra = sinistra
        v.alfabeto.updateLayoutParams<FrameLayout.LayoutParams> { gravity = lato }
        v.elencoCerca.updateLayoutParams<FrameLayout.LayoutParams> { gravity = lato or Gravity.BOTTOM }
        listOf(contenuto, v.elencoApp).forEach { it.updatePadding(left = if (sinistra) fascia else 0, right = if (sinistra) 0 else fascia) }
        fermaTesti()
        misure()
    }

    private fun fasciaAlfabeto() = if (impostazioni.alfabeto) resources.getDimensionPixelSize(R.dimen.alfabeto_fascia) else 0

    private fun preparaBordi(): Unit = ViewCompat.setOnApplyWindowInsetsListener(v.root) { _, tutti ->
        bordi = tutti.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        tastiera = tutti.getInsets(WindowInsetsCompat.Type.ime()).bottom
        misure()
        tutti
    }

    private fun altezza() = v.root.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels

    private fun misure() {
        val s = bordi
        val alto = altezza()
        fun dp(n: Int) = aspetto.dp(n)
        contenuto.updateLayoutParams<MarginLayoutParams> { setMargins(s.left, 0, s.right, 0) }
        v.testata.root.updatePadding(top = s.top + if (inPiedi) alto * impostazioni.altezzaOrologio / 100 else dp(16))
        v.colonna.updatePadding(top = if (inPiedi) 0 else s.top + dp(16), bottom = s.bottom + dp(24))
        v.elenco.updatePadding(left = s.left, right = s.right, bottom = if (tastiera > 0) tastiera else 0)
        v.elencoRicerca.updateLayoutParams<MarginLayoutParams> { topMargin = s.top + dp(12) }
        v.elencoCerca.updateLayoutParams<MarginLayoutParams> { bottomMargin = s.bottom + dp(10) }
        v.elencoApp.updateLayoutParams<MarginLayoutParams> { topMargin = s.top }
        // anche l'ultima lettera deve poter salire dove si guardano tutte le altre
        if (cercando) v.elencoApp.updatePadding(top = dp(76), bottom = (if (tastiera > 0) 0 else s.bottom) + dp(12))
        else v.elencoApp.updatePadding(top = if (inPiedi) alto * 24 / 100 - s.top else dp(16), bottom = s.bottom + if (inPiedi) alto * 40 / 100 else dp(72))
        v.alfabeto.updateLayoutParams<MarginLayoutParams> { setMargins(s.left, 0, s.right, 0) }
        v.alfabeto.updatePadding(top = if (inPiedi) alto * 38 / 100 else s.top + dp(8), bottom = s.bottom + if (inPiedi) alto * 14 / 100 else dp(64))
        v.alfabeto.isVisible = impostazioni.alfabeto && !cercando && tastiera == 0
        anteprima.misure(s.bottom, fasciaAlfabeto(), impostazioni.alfabetoASinistra, dp(10), dp(420))
    }

    // ---- in alto ----

    private fun preparaTestata() = with(v.testata) {
        ora.format12Hour = "h:mm"
        ora.format24Hour = "HH:mm"
        val giorno = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMMM")
        data.format12Hour = giorno
        data.format24Hour = giorno
        musicaCopertina.clipToOutline = true
        musicaCopertina.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, 10 * resources.displayMetrics.density)
        }
        (8 * resources.displayMetrics.density).toInt().let { domanda.root.setPaddingRelative(2 * it, it, 0, it) }
        ora.setOnLongClickListener {
            menuHome()
            true
        }
        ViewCompat.replaceAccessibilityAction(ora, AccessibilityActionCompat.ACTION_LONG_CLICK, getString(R.string.menu_home), null)
        ora.setOnClickListener { apri(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        data.setOnClickListener {
            val oggi = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(System.currentTimeMillis().toString()).build()
            apri(Intent(Intent.ACTION_VIEW, oggi))
        }
    }

    private fun mostraMusica(b: Musica.Brano?): Unit = with(v.testata) {
        val primaDi = brano
        brano = b
        musica.isVisible = b != null
        mostraDomanda()
        if (b == null) return@with
        if (b.copertina != null) {
            musicaCopertina.setImageBitmap(b.copertina)
        } else if (primaDi?.app != b.app || primaDi.copertina != null) {
            musicaCopertina.setImageDrawable(runCatching { packageManager.getApplicationIcon(b.app) }.getOrNull())
        }
        musicaTitolo.text = b.titolo
        musicaArtista.text = b.artista
        musicaArtista.isVisible = b.artista.isNotEmpty()
        musicaSuona.setImageResource(
            if (b.suona) R.drawable.ic_brano_pausa else R.drawable.ic_brano_suona
        )
        musicaSuona.contentDescription = getString(if (b.suona) R.string.musica_pausa else R.string.musica_suona)
        musicaSuona.setOnClickListener { if (b.suona) b.comandi.pause() else b.comandi.play() }
        musicaPrima.setOnClickListener { b.comandi.skipToPrevious() }
        musicaDopo.setOnClickListener { b.comandi.skipToNext() }
        musicaBrano.setOnClickListener { if (!apriAvviso(b.apre)) apriApp(b.app, "") }
    }

    private fun mostraEventi(prossimi: List<Evento>): Unit = with(v.testata.evento) {
        isVisible = prossimi.isNotEmpty()
        if (prossimi.isEmpty()) return@with
        text = prossimi.inBreve(context)
        contentDescription = prossimi.joinToString(". ") { listOf(it).inBreve(context) }
        setOnClickListener { apri(prossimi.first().intento()) }
    }

    /**
     * Il filtro acceso ma fermo si dice sempre, prima di ogni altra cosa. Poi le domande: filtro, sfondi,
     * musica ed eventi, una volta ciascuna e solo quando servirebbe.
     */
    private fun mostraDomanda(): Unit = with(v.testata.domanda) {
        val i = impostazioni
        // anche a filtro spento: l'accesso serve a puntini, anteprime e musica
        ServizioNotifiche.ricollega(this@MainActivity)
        val stato = ServizioNotifiche.stato(this@MainActivity)
        if (stato == Stato.SCOLLEGATO) {
            // Android di solito lo collega da solo in pochi secondi: lo si chiede e si riguarda dopo.
            ServizioNotifiche.ricollega(this@MainActivity)
            v.root.removeCallbacks(riguardaFiltro)
            if (!ServizioNotifiche.scollegatoDavvero(this@MainActivity)) v.root.postDelayed(riguardaFiltro, RIGUARDA_FILTRO)
        }
        val ristretto = stato == Stato.RISTRETTO
        val senzaAccesso = stato == Stato.SENZA_ACCESSO || ristretto
        val scollegato = !scollegatoVisto && ServizioNotifiche.scollegatoDavvero(this@MainActivity)
        val proposta = !i.filtroAcceso && !i.chiestoFiltro
        if (i.preferitiScelti && !anteprima.aperta && (senzaAccesso || scollegato || proposta)) {
            root.isVisible = true
            suggeritaNome.setText(if (proposta) R.string.filtro_domanda else R.string.filtro_fermo)
            suggeritaFrase.setText(
                when {
                    ristretto -> R.string.filtro_fermo_ristretto_breve
                    senzaAccesso -> R.string.filtro_fermo_accesso
                    scollegato -> R.string.filtro_fermo_scollegato
                    else -> R.string.filtro_domanda_testo
                }
            )
            suggeritaScarica.setText(
                when {
                    ristretto -> R.string.vedi
                    senzaAccesso -> R.string.consenti
                    scollegato -> R.string.vedi
                    else -> R.string.accendi
                }
            )
            suggeritaChiudi.contentDescription = getString(
                when {
                    senzaAccesso -> R.string.filtro_spegni
                    scollegato -> C.string.close
                    else -> R.string.no_grazie
                }
            )
            suggeritaScarica.setOnClickListener {
                when {
                    ristretto -> pagina(FiltroActivity::class.java)
                    senzaAccesso -> chiediAccessoNotifiche()
                    scollegato -> pagina(FiltroActivity::class.java)
                    else -> {
                        i.chiestoFiltro = true
                        i.filtroAcceso = true
                        if (ServizioNotifiche.concesso(this@MainActivity)) ServizioNotifiche.riesamina() else chiediAccessoNotifiche()
                        mostraDomanda()
                    }
                }
            }
            suggeritaChiudi.setOnClickListener {
                when {
                    // spegnerlo è l'unico modo onesto di togliere l'avviso senza dare l'accesso
                    senzaAccesso -> i.filtroAcceso = false
                    scollegato -> scollegatoVisto = true
                    else -> i.chiestoFiltro = true
                }
                mostraDomanda()
            }
            return@with
        }
        val musica = i.musica && !i.chiestaMusica && !ServizioNotifiche.concesso(this@MainActivity) &&
            getSystemService(AudioManager::class.java).isMusicActive
        val sfondi = !i.chiestoSfondo && Sfondi.permesso(this@MainActivity)
        val calendario = i.eventi && !i.chiestoCalendario && !Eventi.concesso(this@MainActivity)
        // una volta sola, e solo se c'è davvero qualcosa da proporre
        val cartelle = if (i.chiesteCartelle) 0 else proposteCartelle(i.cartelleScartate)?.size ?: 0
        root.isVisible = i.preferitiScelti && !anteprima.aperta && (sfondi || musica || calendario || cartelle > 0)
        if (!root.isVisible) return@with
        if (cartelle > 0) {
            suggeritaNome.setText(R.string.cartelle_domanda)
            suggeritaFrase.text = resources.getQuantityString(R.plurals.cartelle_domanda_testo, cartelle, cartelle)
            suggeritaScarica.setText(R.string.guarda)
            suggeritaChiudi.contentDescription = getString(R.string.no_grazie)
            suggeritaScarica.setOnClickListener {
                i.chiesteCartelle = true
                pagina(SuggeriteActivity::class.java)
            }
            suggeritaChiudi.setOnClickListener {
                i.chiesteCartelle = true
                mostraDomanda()
            }
            return@with
        }
        if (sfondi) {
            suggeritaNome.setText(R.string.sfondi_domanda)
            suggeritaFrase.setText(R.string.sfondi_domanda_testo)
            suggeritaScarica.setText(R.string.guarda)
            suggeritaChiudi.contentDescription = getString(R.string.no_grazie)
            suggeritaScarica.setOnClickListener { apriSfondi() }
            suggeritaChiudi.setOnClickListener {
                i.chiestoSfondo = true
                mostraDomanda()
            }
            return@with
        }
        suggeritaNome.setText(if (musica) R.string.musica_domanda else R.string.eventi_domanda)
        suggeritaFrase.setText(if (musica) R.string.musica_domanda_testo else R.string.eventi_domanda_testo)
        suggeritaScarica.setText(R.string.consenti)
        suggeritaChiudi.contentDescription = getString(R.string.no_grazie)
        suggeritaScarica.setOnClickListener {
            if (musica) {
                i.chiestaMusica = true
                chiediAccessoNotifiche()
            } else {
                chiediCalendario.launch(Manifest.permission.READ_CALENDAR)
            }
        }
        suggeritaChiudi.setOnClickListener {
            if (musica) i.chiestaMusica = true else i.chiestoCalendario = true
            mostraDomanda()
        }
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
        val predefinita = isDefaultLauncher()
        val chiave = voci to predefinita
        if (chiave != disegnati) {
            disegnati = chiave
            v.preferiti.removeAllViews()
            righe = voci.map(::riga)
            if (voci.isEmpty()) invito(R.string.scegli_preferiti) { startActivity(Intent(this, PreferitiActivity::class.java)) }
            if (!predefinita) invito(R.string.usa_come_home, ::chiediHome)
        }
        mostraAvvisi()
    }

    private fun riga(voce: Voce): Pair<HomeScreenGridItem, OrtixAppBinding> {
        val e = voce.elemento
        val r = OrtixAppBinding.inflate(layoutInflater, v.preferiti, true)
        r.colora(tinte)
        r.vesti(aspetto)
        r.appNome.text = nomeDi(e)
        r.soloIcona(!aspetto.nomiHome && e.type != ITEM_TYPE_FOLDER, aspetto)
        when (e.type) {
            ITEM_TYPE_FOLDER -> r.appIcona.setImageDrawable(
                Tondo.simbolo(this, C.drawable.ic_folder_outline_vector, tinte.testo, aspetto.icona)
            )
            ITEM_TYPE_SHORTCUT -> r.appIcona.setImageDrawable(iconaCollegamento(e))
            else -> Icone.mostra(r.appIcona, e.packageName, e.activityName)
        }
        val menuSuo = { menu.apri(e, r.root) }
        r.root.toccoEMenu({
            when (e.type) {
                ITEM_TYPE_FOLDER -> apriCartella(voce, r.root)
                ITEM_TYPE_SHORTCUT -> apriCollegamento(e)
                else -> apriApp(e.packageName, e.activityName, r.appIcona)
            }
        }, menuSuo, {
            when (e.type) {
                ITEM_TYPE_FOLDER -> apriCartella(voce, r.root)
                ITEM_TYPE_SHORTCUT -> menuSuo()
                else -> cartaApp(e.packageName, e.activityName, nomeDi(e), r.root, menuSuo)
            }
        })
        return e to r
    }

    private fun iconaCollegamento(e: HomeScreenGridItem): Drawable? {
        val d = e.icon?.toDrawable(resources) ?: return null
        return if (impostazioni.iconeTonde) Tondo.icona(d, aspetto.icona).toDrawable(resources) else d
    }

    private fun apriCartella(voce: Voce, da: View) {
        val vive = if (ServizioNotifiche.concesso(this)) Vive.app else emptyMap()
        carta.apri(voce.elemento.title, voce.dentro.map { e ->
            val viva = vive[e.packageName].takeIf { e.type != ITEM_TYPE_SHORTCUT }
            Carta.Voce(
                nomeDi(e),
                testo = viva?.inBreve?.takeIf { impostazioni.anteprime }.orEmpty(),
                icona = if (e.type == ITEM_TYPE_SHORTCUT) iconaCollegamento(e) else null,
                app = if (e.type == ITEM_TYPE_SHORTCUT) null else e.packageName to e.activityName,
                puntino = viva != null && impostazioni.puntini,
                menu = { menu.apri(e, it) },
            ) { if (e.type == ITEM_TYPE_SHORTCUT) apriCollegamento(e) else apriApp(e.packageName, e.activityName, it) }
        }, aspetto, da)
    }

    /** La notifica per intero e le scorciatoie; se non c'è niente da mostrare, direttamente il menu. */
    private fun cartaApp(app: String, attivita: String, nome: String, da: View, menuSuo: () -> Unit) {
        hideKeyboard(v.elencoTesto)
        val viva = if (ServizioNotifiche.concesso(this)) Vive.app[app] else null
        val voci = buildList {
            if (viva != null && viva.inBreve.isNotEmpty()) {
                add(Carta.Voce(viva.titolo.ifEmpty { viva.testo }, testo = if (viva.titolo.isEmpty()) "" else viva.testo) { apriViva(viva) })
            }
            menu.scorciatoieDi(app).forEach { s -> add(Carta.Voce(s.getLabel(), icona = menu.icona(s)) { menu.avvia(s) }) }
        }
        if (voci.isEmpty()) return menuSuo()
        val altro = Carta.Voce(getString(R.string.altro_app)) { menuSuo() }
        carta.apri(nome, voci + altro, aspetto, da) { apriApp(app, attivita, da) }
    }

    private fun invito(testo: Int, su: () -> Unit) = OrtixAppBinding.inflate(LayoutInflater.from(this), v.preferiti, true).run {
        colora(tinte)
        vesti(aspetto)
        appNome.setText(testo)
        appIcona.setImageResource(R.mipmap.ic_launcher)
        root.setOnClickListener { su() }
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
                ITEM_TYPE_FOLDER -> tutti.filter { it.parentId == e.id }
                ITEM_TYPE_SHORTCUT -> emptyList()
                else -> listOf(e)
            }.map { it.packageName }
            val viva = app.mapNotNull { leggibili[it] }.maxByOrNull { it.quando }?.takeIf { it.inBreve.isNotEmpty() }
            val nomi = aspetto.nomiHome || e.type == ITEM_TYPE_FOLDER
            r.appAvviso.isVisible = viva != null && nomi
            r.appPuntino.isVisible = viva == null && app.any { it in puntini }
            r.root.contentDescription = if (r.appPuntino.isVisible) getString(R.string.con_notifica, nomeDi(e)) else nomeDi(e).takeIf { !nomi }
            // senza nome, al suo posto si legge la notifica
            if (!nomi) r.soloIcona(viva == null, aspetto)
            if (viva != null) {
                val nome = if (e.type == ITEM_TYPE_FOLDER) tutti.firstOrNull { it.packageName == viva.app }?.let(::nomeDi).orEmpty() + ": " else ""
                val altre = if (viva.quante > 1) " (+${viva.quante - 1})" else ""
                val dove = if (nomi) r.appAvviso else r.appNome.apply {
                    textSize = 15f
                    minimumHeight = aspetto.dp(48)
                    gravity = Gravity.CENTER_VERTICAL
                }
                dove.text = nome + viva.inBreve + altre
                dove.setOnClickListener { apriViva(viva) }
            }
        }
        elenco.puntini = puntini
    }

    private fun apriViva(viva: Viva) {
        if (apriAvviso(Vive.aperture[viva.chiave])) ServizioNotifiche.letta(viva.chiave) else apriApp(viva.app, "")
    }

    // ---- lo sfondo e il menu ----

    /** Nessun pulsante: si tiene premuto un punto vuoto, o si tocca due volte. */
    private fun preparaSfondo(): Unit = listOf(v.colonna, v.testata.root).forEach { vuoto ->
        vuoto.setOnLongClickListener {
            menuHome()
            true
        }
        ViewCompat.setAccessibilityDelegate(vuoto, object : AccessibilityDelegateCompat() {
            // TalkBack trova il menu sull'orologio: non deve fermarsi sullo sfondo
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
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
        vuoto.setOnTouchListener { _, e ->
            doppio.onTouchEvent(e)
            false
        }
    }

    private fun menuHome() {
        val t = Tinte.carta(this)
        fun voce(nome: String, icona: Int, su: () -> Unit) = Carta.Voce(nome, icona = Tondo.simbolo(this, icona, t.testo, aspetto.icona)) { su() }
        val raccolte = if (ServizioNotifiche.concesso(this)) Archivio.nonLette(this) else 0
        carta.apri(getString(R.string.app_launcher_name), buildList {
            if (!isDefaultLauncher()) add(voce(getString(R.string.usa_come_home), C.drawable.ic_star_vector, ::chiediHome))
            add(voce(getString(R.string.tutte_le_app), R.drawable.ic_voce_tutte) { apriElenco() })
            add(voce(getString(R.string.cerca_app), C.drawable.ic_search_vector) { apriElenco(cerca = true) })
            add(voce(if (raccolte > 0) getString(R.string.raccolte_n, raccolte) else getString(R.string.riassunto), R.drawable.ic_voce_raccolte) {
                pagina(RiassuntoActivity::class.java)
            })
            add(voce(getString(R.string.widget_in_alto), R.drawable.ic_voce_widget) { pagina(WidgetActivity::class.java) })
            VOCI.forEach { c -> add(voce(getString(c.nome), c.icona) { comando(c) }) }
        }, aspetto)
    }

    // ---- sfondi Ortix ----

    private fun apriSfondi(quale: Int = -1) {
        impostazioni.chiestoSfondo = true
        chiudiElenco(subito = true)
        v.scorri.scrollTo(0, 0)
        anteprima.apri(aspetto, quale)
        misure()
        mostraDomanda()
    }

    /** I testi seguono lo sfondo mostrato, prima ancora che lo diventi davvero. */
    private fun rivesti() {
        applicaTinte()
        disegnati = null
        mostraPreferiti()
        mostraDomanda()
    }

    /** L'unico punto da cui parte il cambio: una scelta dell'utente, dopo l'avviso. */
    private fun chiediSfondo(s: SfondoOrtix) {
        fun voce(nome: Int, dove: Int) = Carta.Voce(getString(nome)) { usaSfondo(s, dove) }
        carta.apri(getString(R.string.usa_sfondo_dove, s.nome), listOf(
            Carta.Voce(getString(R.string.sfondo_sostituito), testo = getString(R.string.sfondo_sostituito_testo)) {},
            voce(R.string.sfondo_home, WallpaperManager.FLAG_SYSTEM),
            voce(R.string.sfondo_blocco, WallpaperManager.FLAG_LOCK),
            voce(R.string.sfondo_entrambi, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
        ), aspetto)
    }

    private fun usaSfondo(s: SfondoOrtix, dove: Int) {
        anteprima.mostraPannello(false)
        kotlin.concurrent.thread(name = "sfondo") {
            val fatto = Sfondi.applica(applicationContext, s, dove)
            runOnUiThread {
                toast(if (fatto) R.string.sfondo_fatto else R.string.sfondo_no)
                if (fatto) anteprima.chiudi(dopo = 700) else anteprima.mostraPannello(true)
            }
        }
    }

    private fun pagina(c: Class<*>) = startActivity(Intent(this, c))

    override fun comando(c: Riga.Comando) = when (c.nome) {
        R.string.scegli_preferiti -> pagina(PreferitiActivity::class.java)
        R.string.nuova_cartella -> pagina(CartellaActivity::class.java)
        R.string.cartelle_suggerite -> pagina(SuggeriteActivity::class.java)
        R.string.sfondi_ortix -> apriSfondi()
        R.string.sfondo -> apri(Intent(Intent.ACTION_SET_WALLPAPER))
        R.string.app_ortix -> pagina(AppOrtixActivity::class.java)
        else -> pagina(SettingsActivity::class.java)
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
        v.elencoApp.recycledViewPool.setMaxRecycledViews(3, 60)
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
        v.elencoCerca.setOnClickListener { apriElenco(cerca = true) }
        v.alfabeto.suLettera = ::allaLettera
        v.alfabeto.suRilascio = {
            ultimaLettera = ""
            elenco.illumina(null, v.elencoApp)
        }
    }

    private val gestoreElenco get() = v.elencoApp.layoutManager as LinearLayoutManager

    /** Una colonna sola con i nomi, più colonne senza. */
    private fun disponiElenco(griglia: Boolean) {
        val largo = resources.displayMetrics.widthPixels - fasciaAlfabeto()
        val colonne = if (griglia) (largo / aspetto.casella).coerceAtLeast(3) else 1
        elenco.griglia = griglia
        val attuale = v.elencoApp.layoutManager
        if (((attuale as? GridLayoutManager)?.spanCount ?: 1) == colonne) return
        v.elencoApp.layoutManager = if (!griglia) LinearLayoutManager(this) else GridLayoutManager(this, colonne).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) = if (elenco.righe.getOrNull(position) is Riga.DiApp) 1 else colonne
            }
        }
    }

    private fun mostraElenco() {
        val p = AppInstallate.presenti ?: return
        val domanda = v.elencoTesto.text.toString()
        val griglia = !aspetto.nomiElenco && domanda.isBlank()
        disponiElenco(griglia)
        val nuove = if (domanda.isBlank()) {
            val s = Suggerimenti(p.catalogo, p.pacchetti, impostazioni.suggerimentiChiusi, impostazioni.suggerimenti)
            // con l'alfabeto la ricerca parte da una pagina vuota; senza, è anche il modo di sfogliare
            if (cercando && impostazioni.alfabeto) emptyList()
            else Riga.componi(p.app, if (griglia) emptyMap() else s.accanto(p.generi), s.inFondo, lettere = impostazioni.alfabeto) +
                Riga.Lettera(AlfabetoView.FINE) + VOCI
        } else {
            Alfabeto.cerca(p.app, domanda).map { Riga.DiApp(it, "") }
        }
        v.alfabeto.lettere = listOf(AlfabetoView.CASA) + p.app.map { Alfabeto.lettera(it.nome) }.distinct() + AlfabetoView.FINE
        v.elencoVuoto.isVisible = nuove.isEmpty() && domanda.isNotBlank()
        if (nuove == elenco.righe) return
        elenco.mostra(nuove)
        if (domanda.isNotBlank()) v.elencoApp.scrollToPosition(0)
    }

    /** Le app di ogni lettera compaiono sempre alla stessa altezza: l'occhio resta fermo mentre il pollice scorre. */
    private fun allaLettera(lettera: String) {
        carta.chiudi(subito = true)
        val prima = v.alfabeto.lettere.indexOf(ultimaLettera)
        ultimaLettera = lettera
        if (lettera == AlfabetoView.CASA) return chiudiElenco()
        apriElenco()
        val posto = elenco.righe.indexOfFirst { it is Riga.Lettera && it.lettera == lettera }
        if (posto < 0) return
        elenco.illumina(lettera, v.elencoApp)
        val sue = elenco.righe.count { it is Riga.DiApp && it.lettera == lettera }
        val colonne = (gestoreElenco as? GridLayoutManager)?.spanCount ?: 1
        val alta = ((sue + colonne - 1) / colonne) * aspetto.riga + aspetto.dp(56)
        // un gruppo troppo lungo comincia più in alto, quanto basta per vederlo tutto
        val manca = v.elencoApp.top + v.elencoApp.paddingTop + alta - (altezza() - bordi.bottom - aspetto.dp(12))
        gestoreElenco.scrollToPositionWithOffset(posto, -manca.coerceIn(0, v.elencoApp.paddingTop))
        if (prima >= 0) {
            v.elencoApp.translationY = aspetto.dp(if (v.alfabeto.lettere.indexOf(lettera) > prima) 14 else -14).toFloat()
            v.elencoApp.animate().translationY(0f).setDuration(DURATA).start()
        }
    }

    private fun apriElenco(cerca: Boolean = false, subito: Boolean = false) {
        if (!elencoAperto) {
            elencoAperto = true
            anteprima.mostraPannello(false)
            val casa = contenuto
            v.elenco.isVisible = true
            v.elenco.animate().cancel()
            casa.animate().cancel()
            if (subito) {
                v.elenco.alpha = 1f
                casa.visibility = View.INVISIBLE
            } else {
                v.elenco.animate().alpha(1f).setDuration(DURATA).withEndAction(null).start()
                casa.animate().alpha(0f).setDuration(DURATA).withEndAction { casa.visibility = View.INVISIBLE }.start()
            }
        }
        if (cerca) {
            cerca(true)
            v.elencoTesto.requestFocus()
            showKeyboard(v.elencoTesto)
        }
    }

    private fun cerca(si: Boolean) {
        cercando = si
        v.elencoRicerca.isVisible = si
        v.elencoCerca.isVisible = !si
        misure()
        mostraElenco()
    }

    private fun chiudiElenco(subito: Boolean = false) {
        if (!elencoAperto) return
        elencoAperto = false
        anteprima.mostraPannello(true)
        val casa = contenuto
        hideKeyboard(v.elencoTesto)
        v.elencoTesto.clearFocus()
        elenco.illumina(null, v.elencoApp)
        val fine = {
            v.elenco.isVisible = false
            v.elencoTesto.text.clear()
            if (cercando) cerca(false)
            v.elencoApp.scrollToPosition(0)
        }
        casa.animate().cancel()
        casa.visibility = View.VISIBLE
        if (subito) casa.alpha = 1f else casa.animate().alpha(1f).setDuration(DURATA).withEndAction(null).start()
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

    override fun lato(app: App, da: View) = cartaApp(app.pacchetto, app.attivita, app.nome, da) { menu(app, da) }

    override fun scarica(passo: Passo.Scarica) = (this as android.content.Context).scarica(passo)

    override fun chiudi(app: AppOrtix) {
        impostazioni.chiudiSuggerimento(app.pacchetto)
        toast(getString(R.string.suggerimento_chiuso, app.nome))
        mostraElenco()
    }

    // ---- gesti ----

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        gesti.onTouchEvent(e)
        // il foglio del Feeder segue il dito: quando parte, il tocco è solo suo
        if (foglio.tocco(e) { if (partenzaLibera && !elencoAperto) latoFeeder() else null }) return true
        return super.dispatchTouchEvent(e)
    }

    /** Il foglio che porta nel Feeder di Ortix Libreria. */
    private val foglio by lazy {
        Foglio(this, v.root, annulla = { e ->
            val via = MotionEvent.obtain(e).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(via)
            via.recycle()
        }, chiuso = ::barreDiSistema)
    }

    /** Da che lato entra il foglio del Feeder: -1 da sinistra (scorrendo a destra), 1 da destra; null se il gesto è spento. */
    private fun latoFeeder(): Int? = when (impostazioni.versoFeeder) {
        Gesto.DESTRA -> -1
        Gesto.SINISTRA -> 1
        else -> null
    }

    /** L'ultimo tocco è partito da un punto vuoto, senza carte o pannelli aperti. */
    private var partenzaLibera = false

    /** Si scorre l'elenco finché c'è da scorrere; solo dai bordi parte il gesto. */
    private inner class Scorrimenti : GestureDetector.SimpleOnGestureListener() {
        private var suAlFondo = false
        private var giuInCima = false
        private var valido = false
        private var daOccupato = false

        override fun onDown(e: MotionEvent): Boolean {
            // si guarda adesso: scorrendo, la riga si sposta da sotto il punto di partenza
            daOccupato = occupato(e)
            val scorre: View = if (elencoAperto) v.elencoApp else v.scorri
            suAlFondo = !scorre.canScrollVertically(1)
            giuInCima = !scorre.canScrollVertically(-1)
            val fascia = resources.getDimension(R.dimen.alfabeto_fascia)
            val sulBordo = if (v.alfabeto.aSinistra) e.x < fascia else e.x > v.root.width - fascia
            valido = !carta.aperta && !(anteprima.aperta && !elencoAperto) && !(sulBordo && v.alfabeto.isVisible) && !foglio.visibile
            partenzaLibera = valido && !daOccupato
            return false
        }

        override fun onFling(da: MotionEvent?, a: MotionEvent, vx: Float, vy: Float): Boolean {
            if (!valido || da == null) return false
            val densita = resources.displayMetrics.density
            // A sinistra solo dal vuoto della Home: sulle righe, sul widget e sulla musica il lato è già loro.
            if (!elencoAperto) {
                val soglia = 72 * densita
                val lato = when {
                    Pannello.versoSinistra(a.x - da.x, a.y - da.y, vx, soglia) -> Gesto.SINISTRA
                    Pannello.versoDestra(a.x - da.x, a.y - da.y, vx, soglia) -> Gesto.DESTRA
                    else -> null
                }
                if (lato != null) {
                    // il Feeder lo apre il foglio trascinato; qui restano le altre azioni
                    if (!daOccupato && lato != impostazioni.versoFeeder) esegui(lato)
                    return false
                }
            }
            if (abs(vy) < 2 * abs(vx) || abs(a.y - da.y) < 48 * densita) return false
            when {
                elencoAperto -> if (vy > 0 && giuInCima) chiudiElenco()
                vy < 0 && suAlFondo -> esegui(Gesto.SU)
                vy > 0 && giuInCima -> esegui(Gesto.GIU)
            }
            return false
        }
    }

    /** Vero se il dito è partito da qualcosa che usa lo scorrimento di lato. */
    private fun occupato(e: MotionEvent): Boolean {
        val suoi = (0 until v.preferiti.childCount).map { v.preferiti.getChildAt(it) } + v.testata.widget + v.testata.musica
        val area = android.graphics.Rect()
        return suoi.any { it.isShown && it.getGlobalVisibleRect(area) && area.contains(e.rawX.toInt(), e.rawY.toInt()) }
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
            Azione.ORTIX -> startActivity(Intent(this, AppOrtixActivity::class.java))
            Azione.FEEDER -> foglio.apri(latoFeeder() ?: -1)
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
        // i collegamenti fissati da un'altra app arrivano da Android 8
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || intent.action != LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT) return
        val apps = getSystemService(LauncherApps::class.java)
        val richiesta = apps.getPinItemRequest(intent) ?: return
        val info = richiesta.shortcutInfo ?: return
        val icona = apps.getShortcutBadgedIconDrawable(info, resources.displayMetrics.densityDpi)
        val lato = (Impostazioni.ICONE.last() * resources.displayMetrics.density).toInt() // va bene per ogni misura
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
        const val SFONDO = "sfondo_in_prova"

        /** In dp: i tre comandi della musica e i margini intorno. */
        const val COMANDI = 40 + 10 + 3 * 48
        const val DURATA = 130L
        const val RITORNO = 3000L
        const val RIGUARDA_FILTRO = 9000L
        const val DOPO_IL_CAMBIO = 1500L

        /** In fondo a tutte le app, e nel menu della Home. */
        val VOCI = listOf(
            Riga.Comando(R.string.app_ortix, C.drawable.ic_star_outline_vector),
            Riga.Comando(R.string.scegli_preferiti, R.drawable.ic_voce_preferiti),
            Riga.Comando(R.string.nuova_cartella, C.drawable.ic_folder_outline_vector),
            Riga.Comando(R.string.cartelle_suggerite, C.drawable.ic_folder_outline_vector),
            Riga.Comando(R.string.sfondi_ortix, R.drawable.ic_voce_foglia),
            Riga.Comando(R.string.sfondo, R.drawable.ic_voce_sfondo),
            Riga.Comando(R.string.impostazioni_launcher, R.drawable.ic_voce_regola),
        )
    }
}
