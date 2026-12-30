package it.ortix.launcher.gesti

import androidx.annotation.StringRes
import org.fossify.home.R

enum class Azione(@StringRes val nome: Int) {
    NESSUNA(R.string.azione_nessuna),
    CASSETTO(R.string.azione_cassetto),
    CERCA(R.string.azione_cerca),
    NOTIFICHE(R.string.azione_notifiche),
    RAPIDE(R.string.azione_rapide),
    RIASSUNTO(R.string.azione_riassunto),
    BLOCCA(R.string.azione_blocca),
    IMPOSTAZIONI(R.string.azione_impostazioni),
    ORTIX(R.string.app_ortix_apri),
    APP(R.string.azione_app),

    // in fondo: le preferenze salvano il nome, la pagina dei gesti usa la posizione solo mentre è aperta
    FEEDER(R.string.azione_feeder);

    val apreCassetto get() = this == CASSETTO || this == CERCA
}

enum class Gesto(@StringRes val nome: Int, val predefinita: Azione) {
    SU(R.string.gesto_su, Azione.CERCA),
    GIU(R.string.gesto_giu, Azione.NOTIFICHE),
    DOPPIO(R.string.gesto_doppio, Azione.ORTIX),
    HOME(R.string.gesto_home, Azione.NESSUNA),
    SINISTRA(R.string.gesto_sinistra, Azione.NESSUNA),

    // dalla 0.8.1 il Feeder sta a destra: il foglio entra da sinistra
    DESTRA(R.string.gesto_destra, Azione.FEEDER),
}

/** Da che parte si scorre per il Feeder, senza Android: si prova da solo. */
object VersoFeeder {
    /**
     * Il passaggio a destra, una volta sola, per chi arriva da una versione con il solo «Scorri a
     * sinistra» (che allora apriva il Feeder se nessuno l'aveva cambiato). [sinistra] e [destra] sono
     * le azioni salvate, null se mai toccate; torna quelle da salvare. Chi aveva spento il gesto, o
     * gli aveva dato altro da fare, non si ritrova il Feeder dall'altra parte.
     */
    fun passaADestra(sinistra: String?, destra: String?): Pair<String?, String?> = when {
        destra != null || sinistra == null -> sinistra to destra
        sinistra == Azione.FEEDER.name -> Azione.NESSUNA.name to Azione.FEEDER.name
        else -> sinistra to Azione.NESSUNA.name
    }

    /** Il gesto di lato che apre il Feeder; null se è spento. Se lo fanno tutti e due, vale la destra. */
    fun scelto(sinistra: Azione, destra: Azione): Gesto? = when (Azione.FEEDER) {
        destra -> Gesto.DESTRA
        sinistra -> Gesto.SINISTRA
        else -> null
    }
}
