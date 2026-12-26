package it.ortix.launcher.home

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import it.ortix.launcher.impostazioni
import org.fossify.home.R
import java.util.concurrent.Executors

data class Evento(val id: Long, val titolo: String, val inizio: Long, val fine: Long) {
    fun intento(): Intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, inizio).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, fine)
}

/** Gli eventi che stanno per cominciare, letti dal calendario di Android solo mentre si guarda la Home. */
class Eventi(private val c: Context, private val su: (List<Evento>) -> Unit) {
    private val principale = Handler(Looper.getMainLooper())
    private var attivo = false
    private val giro = Runnable { leggi() }
    private val cambi = object : ContentObserver(principale) {
        override fun onChange(selfChange: Boolean) = leggi()
    }

    fun avvia() {
        if (!c.impostazioni.eventi || !concesso(c)) return su(emptyList())
        if (!attivo) c.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, cambi)
        attivo = true
        leggi()
    }

    fun ferma() {
        if (attivo) c.contentResolver.unregisterContentObserver(cambi)
        attivo = false
        principale.removeCallbacks(giro)
    }

    private fun leggi() {
        principale.removeCallbacks(giro)
        if (!attivo) return
        val adesso = System.currentTimeMillis()
        principale.postDelayed(giro, MINUTO - adesso % MINUTO)
        val anticipo = c.impostazioni.anticipoEventi * MINUTO
        fila.execute {
            val trovati = runCatching { imminenti(interroga(adesso, adesso + anticipo), adesso, anticipo) }.getOrDefault(emptyList())
            principale.post { if (attivo) su(trovati) }
        }
    }

    private fun interroga(da: Long, a: Long): List<Evento> {
        val colonne = arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END)
        val dove = "${Instances.VISIBLE}=1 AND ${Instances.ALL_DAY}=0" +
            " AND (${Instances.STATUS} IS NULL OR ${Instances.STATUS}<>${Instances.STATUS_CANCELED})" +
            " AND (${Instances.SELF_ATTENDEE_STATUS} IS NULL OR ${Instances.SELF_ATTENDEE_STATUS}<>${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED})"
        val uri = Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, da) }.also { ContentUris.appendId(it, a) }.build()
        return c.contentResolver.query(uri, colonne, dove, null, Instances.BEGIN)?.use { r ->
            buildList {
                while (r.moveToNext()) add(Evento(r.getLong(0), r.getString(1).orEmpty().trim(), r.getLong(2), r.getLong(3)))
            }
        }.orEmpty()
    }

    companion object {
        private val fila = Executors.newSingleThreadExecutor()
        const val MINUTO = 60_000L
        private const val GIA_COMINCIATO = 10 * MINUTO

        fun concesso(c: Context) = c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

        /** Restano ancora dieci minuti dopo l'inizio, per chi è in ritardo. */
        fun imminenti(tutti: List<Evento>, adesso: Long, anticipo: Long): List<Evento> = tutti
            .filter { it.inizio <= adesso + anticipo && it.inizio > adesso - GIA_COMINCIATO && it.fine > adesso }
            .sortedBy { it.inizio }.distinctBy { it.titolo to it.inizio }
    }
}

/** «Dentista · tra 25 min», su una riga sola; con quanti altri seguono. */
fun List<Evento>.inBreve(c: Context, adesso: Long = System.currentTimeMillis()): String {
    val e = first()
    // i minuti dell'orologio, non quelli trascorsi: alle 14:35:40 un evento delle 15:00 è «tra 25 min»
    val mancano = (e.inizio / Eventi.MINUTO - adesso / Eventi.MINUTO).toInt()
    val fra = when {
        mancano > 0 -> c.getString(R.string.evento_tra, durata(c, mancano))
        mancano == 0 -> c.getString(R.string.evento_adesso)
        else -> c.getString(R.string.evento_da, durata(c, -mancano))
    }
    return listOf(e.titolo.ifEmpty { c.getString(R.string.evento_senza_nome) }, fra, if (size > 1) "+${size - 1}" else "")
        .filter { it.isNotEmpty() }.joinToString(" · ")
}

fun durata(c: Context, minuti: Int): String = when {
    minuti < 60 -> c.getString(R.string.durata_min, minuti)
    minuti % 60 == 0 -> c.getString(R.string.durata_ore, minuti / 60)
    else -> c.getString(R.string.durata_ore_min, minuti / 60, minuti % 60)
}
