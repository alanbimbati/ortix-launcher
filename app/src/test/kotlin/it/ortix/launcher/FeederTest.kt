package it.ortix.launcher

import it.ortix.launcher.feeder.Pannello
import it.ortix.launcher.feeder.Sintetica
import it.ortix.launcher.gesti.Azione
import it.ortix.launcher.gesti.Gesto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeederTest {
    private val tutti = Sintetica.daLeggere()
    private fun ids(vararg gruppi: List<String>) = Pannello.filtra(tutti, gruppi.map(Pannello::chiave).toSet()).map { it.id }

    @Test
    fun senzaScelteSiVedeTuttoDalPiuNuovo() = assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), ids())

    @Test
    fun unGruppoComprendeISottogruppi() {
        assertEquals(listOf(1L, 2L), ids(listOf("Notizie")))
        assertEquals(listOf(2L), ids(listOf("Notizie", "Locali")))
        assertEquals(listOf(3L, 4L, 6L), ids(listOf("Tecnica"), listOf("Orto")))
        assertEquals(emptyList<Long>(), ids(listOf("Sparito")))
    }

    @Test
    fun soloUnoScorrimentoVersoSinistraApre() {
        assertTrue(Pannello.versoSinistra(-200f, 30f, -900f, 100f))
        assertFalse(Pannello.versoSinistra(200f, 0f, 900f, 100f))
        assertFalse(Pannello.versoSinistra(-90f, 0f, -900f, 100f))
        assertFalse(Pannello.versoSinistra(-200f, 150f, -900f, 100f))
    }

    @Test
    fun ilGestoNuovoApreIlFeeder() = assertEquals(Azione.FEEDER, Gesto.SINISTRA.predefinita)

    @Test
    fun laSorgenteDiProvaSiDichiara() = assertTrue(Sintetica.diProva)
}
