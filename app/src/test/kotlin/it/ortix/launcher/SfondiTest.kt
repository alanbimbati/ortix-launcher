package it.ortix.launcher

import it.ortix.launcher.sfondi.Sfondi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SfondiTest {
    private val cartella = File("src/main/assets/sfondi")
    private val sfondi = Sfondi.leggi(File("src/main/assets/${Sfondi.FILE}").readText(), "it")

    @Test
    fun `ogni sfondo ha la sua pianta e il suo fondo, e nessun file avanza`() {
        assertTrue(sfondi.size >= 8)
        assertEquals(sfondi.size, sfondi.map { it.id }.toSet().size)
        assertTrue(sfondi.any { it.chiaro } && sfondi.any { !it.chiaro })
        val attesi = sfondi.flatMap { listOf("${it.id}.webp", "${it.id}.png") } + "sfondi.json"
        assertEquals(attesi.toSortedSet(), cartella.list()!!.toSortedSet())
        assertTrue(sfondi.all { it.nome.isNotBlank() && it.fuoco in 0f..1f })
    }

    @Test
    fun `la raccolta pesa al massimo otto megabyte`() {
        assertTrue(cartella.listFiles()!!.sumOf { it.length() } <= 8_000_000)
    }

    @Test
    fun `in piedi la pianta e alta quanto lo schermo, in orizzontale ne occupa meta`() {
        assertEquals(3200, Sfondi.altaScena(1440, 3200))
        assertEquals(2560, Sfondi.altaScena(1600, 2560))
        assertEquals(2844, Sfondi.altaScena(2560, 1600))
    }
}
