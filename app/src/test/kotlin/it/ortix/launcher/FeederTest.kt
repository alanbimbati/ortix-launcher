package it.ortix.launcher

import it.ortix.launcher.feeder.Pannello
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import it.ortix.launcher.gesti.VersoFeeder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeederTest {
    @Test
    fun soloUnoScorrimentoVersoSinistraApre() {
        assertTrue(Pannello.versoSinistra(-200f, 30f, -900f, 100f))
        assertFalse(Pannello.versoSinistra(200f, 0f, 900f, 100f))
        assertFalse(Pannello.versoSinistra(-90f, 0f, -900f, 100f))
        assertFalse(Pannello.versoSinistra(-200f, 150f, -900f, 100f))
    }

    @Test
    fun diSuoIlFeederSiApreScorrendoADestra() {
        assertEquals(Azione.FEEDER, Gesto.DESTRA.predefinita)
        assertEquals(Azione.NESSUNA, Gesto.SINISTRA.predefinita)
        assertEquals(Gesto.DESTRA, VersoFeeder.scelto(Gesto.SINISTRA.predefinita, Gesto.DESTRA.predefinita))
    }

    @Test
    fun loScorrimentoADestraÈQuelloASinistraAlloSpecchio() {
        assertTrue(Pannello.versoDestra(200f, 30f, 900f, 100f))
        assertFalse(Pannello.versoDestra(-200f, 0f, -900f, 100f))
        assertFalse(Pannello.versoDestra(90f, 0f, 900f, 100f))
    }

    @Test
    fun chiAggiornaPassaADestraUnaVoltaERestaSpentoSeLoAvevaSpento() {
        // mai toccato: valgono i nuovi predefiniti
        assertEquals(null to null, VersoFeeder.passaADestra(null, null))
        // acceso a mano a sinistra: passa a destra
        assertEquals("NESSUNA" to "FEEDER", VersoFeeder.passaADestra("FEEDER", null))
        // spento: resta spento anche a destra
        assertEquals("NESSUNA" to "NESSUNA", VersoFeeder.passaADestra("NESSUNA", null))
        // a sinistra faceva altro: resta, e il Feeder non compare a destra
        assertEquals("APP" to "NESSUNA", VersoFeeder.passaADestra("APP", null))
        // la destra è già stata scelta: non si tocca nulla
        assertEquals("FEEDER" to "NESSUNA", VersoFeeder.passaADestra("FEEDER", "NESSUNA"))
    }

    @Test
    fun ilVersoSceltoÈQuelloCheApreIlFeeder() {
        assertEquals(Gesto.SINISTRA, VersoFeeder.scelto(Azione.FEEDER, Azione.NESSUNA))
        assertEquals(Gesto.DESTRA, VersoFeeder.scelto(Azione.FEEDER, Azione.FEEDER))
        assertEquals(null, VersoFeeder.scelto(Azione.CERCA, Azione.NESSUNA))
    }

    @Test
    fun ilFoglioParteSoloDiLatoEDallaParteGiusta() {
        assertTrue(Pannello.parte(-30f, 5f, 16f, apre = true))
        assertFalse("sotto il gioco del tocco", Pannello.parte(-10f, 0f, 16f, apre = true))
        assertFalse("quasi verticale: è lo scorrere della Home", Pannello.parte(-30f, 40f, 16f, apre = true))
        assertFalse("verso destra non apre", Pannello.parte(30f, 0f, 16f, apre = true))
        assertTrue("verso destra chiude", Pannello.parte(30f, 0f, 16f, apre = false))
        assertFalse(Pannello.parte(-30f, 0f, 16f, apre = false))
    }

    @Test
    fun alRilascioDecideLoScattoPoiIlTerzo() {
        assertTrue("oltre un terzo", Pannello.siApre(0.4f, 0f, 1000f))
        assertFalse("meno di un terzo", Pannello.siApre(0.2f, 0f, 1000f))
        assertTrue("scatto a sinistra anche da poco", Pannello.siApre(0.1f, -1500f, 1000f))
        assertFalse("scatto a destra anche da molto", Pannello.siApre(0.9f, 1500f, 1000f))
    }
}
