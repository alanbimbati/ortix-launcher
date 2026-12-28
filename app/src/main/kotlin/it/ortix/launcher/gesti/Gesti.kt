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
    SINISTRA(R.string.gesto_sinistra, Azione.FEEDER),
}
