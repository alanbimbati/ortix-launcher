package it.ortix.launcher

import it.ortix.launcher.notifiche.Diagnosi
import it.ortix.launcher.notifiche.Stato
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosiTest {
    private val base = Diagnosi(
        versione = "0.7.0", codice = 8, android = "16", api = 36, telefono = "Marca Modello", installatoDa = "com.esempio.installa", provenienza = 3,
        home = true, filtroAcceso = true, accesso = false, ristretto = true, collegato = false, minutiDalCollegamento = null,
        batteriaSenzaLimiti = false, raccolteOra = 0, raccolteInTutto = 0, nellaTendina = 0,
    )

    @Test
    fun `il testo che si copia`() {
        assertEquals(
            """
            Ortix Launcher 0.7.0 (8), diagnosi del filtro
            Android 16 (API 36), Marca Modello
            Installato da: com.esempio.installa (file locale)
            Launcher predefinito: sì
            Filtro acceso: sì
            Accesso alle notifiche: no
            Impostazioni con restrizioni: sì
            Servizio collegato: no (mai collegato)
            Batteria senza limiti: no
            Notifiche raccolte: 0 adesso, 0 in tutto
            Rimaste nella tendina: 0
            Passo che manca: consentire le impostazioni con restrizioni, poi dare l'accesso alle notifiche
            """.trimIndent(),
            base.testo(),
        )
    }

    @Test
    fun `un passo per ogni stato`() {
        fun ultima(d: Diagnosi) = d.testo().lines().last()
        assertEquals(Stato.RISTRETTO, base.stato)
        assertTrue(ultima(base.copy(filtroAcceso = false)).endsWith("accendere il filtro nel launcher"))
        assertTrue(ultima(base.copy(ristretto = null)).endsWith("dare l'accesso alle notifiche"))
        assertTrue(ultima(base.copy(ristretto = false)).endsWith("dare l'accesso alle notifiche"))
        val dato = base.copy(accesso = true, ristretto = false)
        assertTrue(ultima(dato).endsWith("Android non ha collegato il servizio"))
        assertTrue(ultima(dato.copy(collegato = true)).endsWith("nessuno, il filtro lavora"))
    }

    @Test
    fun `quello che non si sa si dice`() {
        val t = base.copy(installatoDa = "", provenienza = null, ristretto = null, accesso = true, minutiDalCollegamento = 12).testo()
        assertTrue(t, "Installato da: non si sa (provenienza non nota)" in t)
        assertTrue(t, "Impostazioni con restrizioni: non si sa" in t)
        assertTrue(t, "Servizio collegato: no (ultima volta 12 min fa)" in t)
        assertTrue("collegato: niente da aggiungere", "Servizio collegato: sì\n" in base.copy(accesso = true, collegato = true).testo())
    }
}
