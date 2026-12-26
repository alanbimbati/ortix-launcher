package it.ortix.launcher.home

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import it.ortix.launcher.notifiche.ServizioNotifiche

/** La musica in corso. Android la mostra a chi può già leggere le notifiche: nessun permesso in più. */
class Musica(private val c: Context, private val su: (Brano?) -> Unit) {
    data class Brano(
        val app: String, val titolo: String, val artista: String, val suona: Boolean,
        val comandi: MediaController.TransportControls, val apre: PendingIntent?,
        val copertina: Bitmap?,
    )

    private val gestore = c.getSystemService(MediaSessionManager::class.java)
    private val principale = Handler(Looper.getMainLooper())
    private var controlli = emptyList<MediaController>()
    private var attiva = false

    private val sessioni = MediaSessionManager.OnActiveSessionsChangedListener { ascolta(it.orEmpty()) }
    private val cambi = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = mostra()
        override fun onMetadataChanged(metadata: MediaMetadata?) = mostra()
        override fun onSessionDestroyed() = mostra()
    }

    fun avvia() {
        if (attiva || !ServizioNotifiche.concesso(c)) return su(null)
        try {
            val componente = ServizioNotifiche.componente(c)
            gestore.addOnActiveSessionsChangedListener(sessioni, componente, principale)
            attiva = true
            ascolta(gestore.getActiveSessions(componente))
        } catch (_: SecurityException) {
            su(null) // consenso tolto proprio adesso
        }
    }

    fun ferma() {
        if (attiva) gestore.removeOnActiveSessionsChangedListener(sessioni)
        attiva = false
        controlli.forEach { it.unregisterCallback(cambi) }
        controlli = emptyList()
    }

    private fun ascolta(nuovi: List<MediaController>) {
        controlli.forEach { it.unregisterCallback(cambi) }
        controlli = nuovi
        nuovi.forEach { it.registerCallback(cambi, principale) }
        mostra()
    }

    private fun mostra() {
        val brani = controlli.mapNotNull(::brano)
        su(brani.firstOrNull { it.suona } ?: brani.firstOrNull())
    }

    private fun brano(m: MediaController): Brano? {
        val stato = m.playbackState ?: return null
        val suona = stato.state == PlaybackState.STATE_PLAYING || stato.state == PlaybackState.STATE_BUFFERING
        // in pausa resta per un po', poi la Home torna pulita
        val inPausa = stato.state == PlaybackState.STATE_PAUSED &&
            SystemClock.elapsedRealtime() - stato.lastPositionUpdateTime < PAUSA
        val titolo = m.metadata?.description?.title?.toString().orEmpty()
        if ((!suona && !inPausa) || titolo.isEmpty()) return null
        return Brano(
            m.packageName, titolo, m.metadata?.description?.subtitle?.toString().orEmpty(), suona, m.transportControls, m.sessionActivity,
            m.metadata?.run { getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: getBitmap(MediaMetadata.METADATA_KEY_ART) ?: description.iconBitmap }
        )
    }

    private companion object {
        const val PAUSA = 10 * 60 * 1000L
    }
}
