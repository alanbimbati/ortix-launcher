package it.ortix.launcher

import it.ortix.launcher.copia.Contenuto
import it.ortix.launcher.copia.Copia
import it.ortix.launcher.copia.Deposito
import it.ortix.launcher.copia.Esito
import it.ortix.launcher.copia.Raccolta
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.models.HiddenIcon
import org.fossify.home.models.HomeScreenGridItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RaccoltaTest {
    private class Finto(val file: MutableMap<String, String> = mutableMapOf(), val rotto: Boolean = false) : Deposito {
        var scritture = 0
        override fun nomi() = file.keys.toList()
        override fun leggi(nome: String) = file[nome]
        override fun scrivi(nome: String, testo: String): Boolean {
            scritture++
            file[nome] = if (rotto) testo.take(10) else testo
            return true
        }
    }

    private fun contenuto(titolo: String = "Uno", telefono: String = "Telefono A", quando: Long = 1000) = Contenuto(
        listOf(HomeScreenGridItem(1, 0, 0, 0, 0, 0, "app", "att", titolo, ITEM_TYPE_ICON, "", -1, "", null, false, null)),
        listOf(HiddenIcon(null, "nascosta", "att", "N")), mapOf("puntini" to false), telefono, quando
    )

    @Test
    fun `il nome del file dice il telefono e non ha segni strani`() {
        assertEquals("ortix-launcher-Pixel-6-abcd.json", Raccolta.nomeFile("Pixel 6", "abcd"))
        assertEquals("ortix-launcher-AB-12-X-zzzz.json", Raccolta.nomeFile("../AB/12 X ", "zzzz"))
        assertEquals("ortix-launcher-abcd.json", Raccolta.nomeFile("", "abcd"))
        assertTrue(Raccolta.candidato(Raccolta.nomeFile("Telefono è", "abcd")))
        var n = 0
        assertEquals("abcd", Raccolta.sigla { n++ })
        assertEquals(4, Raccolta.sigla { -7 }.count { it in 'a'..'z' })
    }

    @Test
    fun `la copia porta telefono e ora, e una vecchia si legge lo stesso`() {
        val letta = Copia.leggi(Copia.scrivi(contenuto()))
        assertEquals("Telefono A", letta.dispositivo)
        assertEquals(1000L, letta.salvata)
        val vecchia = Copia.leggi(Copia.scrivi(contenuto(telefono = "", quando = 0)))
        assertEquals("", vecchia.dispositivo)
        assertEquals(0L, vecchia.salvata)
    }

    @Test
    fun `l'impronta non cambia con l'ora ma cambia con la disposizione`() {
        assertEquals(Raccolta.impronta(contenuto(quando = 1)), Raccolta.impronta(contenuto(quando = 2)))
        assertNotEquals(Raccolta.impronta(contenuto()), Raccolta.impronta(contenuto(titolo = "Due")))
    }

    @Test
    fun `si scrive una volta sola finché niente cambia`() {
        val d = Finto()
        val c = contenuto()
        assertEquals(Esito.SCRITTA, Raccolta.salva(d, "mia.json", c, ""))
        assertEquals(c.elementi, Copia.leggi(d.file.getValue("mia.json")).elementi)
        val impronta = Raccolta.impronta(c)
        assertEquals(Esito.INVARIATA, Raccolta.salva(d, "mia.json", c.copy(salvata = 5000), impronta))
        assertEquals(1, d.scritture)
        assertEquals(Esito.SCRITTA, Raccolta.salva(d, "mia.json", contenuto(titolo = "Due"), impronta))
        assertEquals(Esito.SCRITTA, Raccolta.salva(d, "mia.json", c, impronta, comunque = true))
        assertEquals(1, d.file.size)
    }

    @Test
    fun `se il file è sparito si riscrive`() {
        val d = Finto()
        val c = contenuto()
        Raccolta.salva(d, "mia.json", c, "")
        d.file.clear()
        assertEquals(Esito.SCRITTA, Raccolta.salva(d, "mia.json", c, Raccolta.impronta(c)))
    }

    @Test
    fun `una scrittura a metà non conta`() {
        assertEquals(Esito.FALLITA, Raccolta.salva(Finto(rotto = true), "mia.json", contenuto(), ""))
    }

    @Test
    fun `la copia degli altri non viene toccata e i file estranei si ignorano`() {
        val altra = Copia.scrivi(contenuto("Altra", "Telefono B", 2000))
        val d = Finto(
            mutableMapOf(
                "ortix-launcher-B-qqqq.json" to altra,
                "ortix-launcher.json" to Copia.scrivi(contenuto("A mano", "", 0)),
                "ortix-launcher-B-qqqq.sync-conflict-20261230-101010-ABCDEFG.json" to altra,
                ".nascosto.json" to altra,
                "appunti.txt" to "ciao",
                "rotto.json" to "{",
                "vuoto.json" to "",
                "altro.json" to """{"tipo":"altro"}""",
            )
        )
        val prima = d.file.toMap()
        assertEquals(Esito.SCRITTA, Raccolta.salva(d, "ortix-launcher-A-aaaa.json", contenuto(), ""))
        assertEquals(prima, d.file - "ortix-launcher-A-aaaa.json")
        val altre = Raccolta.altre(d, "ortix-launcher-A-aaaa.json")
        assertEquals(listOf("ortix-launcher-B-qqqq.json", "ortix-launcher.json"), altre.map { it.nome })
        assertEquals("Telefono B", altre[0].contenuto.dispositivo)
        assertEquals("ortix-launcher-B-qqqq.json@2000", altre[0].chiave)
        assertFalse(Raccolta.candidato("x.sync-conflict-1.json"))
    }
}
