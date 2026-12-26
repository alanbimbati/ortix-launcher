package it.ortix.launcher

import it.ortix.launcher.home.Evento
import it.ortix.launcher.home.Eventi
import org.junit.Assert.assertEquals
import org.junit.Test

class EventiTest {
    private val m = Eventi.MINUTO
    private val adesso = 1_000 * m

    private fun e(titolo: String, tra: Long, dura: Long = 60) = Evento(1, titolo, adesso + tra * m, adesso + (tra + dura) * m)
    private fun nomi(vararg e: Evento) = Eventi.imminenti(e.toList(), adesso, 120 * m).map { it.titolo }

    @Test
    fun `solo quelli vicini, dal primo`() =
        assertEquals(listOf("a", "b"), nomi(e("b", 100), e("a", 20), e("lontano", 121)))

    @Test
    fun `resta dieci minuti dopo l'inizio, non oltre la fine`() =
        assertEquals(listOf("in ritardo"), nomi(e("in ritardo", -9), e("vecchio", -10), e("finito", -5, 5)))

    @Test
    fun `uno solo se sta in due calendari`() =
        assertEquals(listOf("a", "b", "c"), nomi(e("a", 1), e("a", 1), e("b", 2), e("c", 3)))
}
