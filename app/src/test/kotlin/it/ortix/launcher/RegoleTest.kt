package it.ortix.launcher

import it.ortix.launcher.notifiche.Avviso
import it.ortix.launcher.notifiche.Elenco
import it.ortix.launcher.notifiche.Esito
import it.ortix.launcher.notifiche.Raccolta
import it.ortix.launcher.notifiche.Regole
import it.ortix.launcher.notifiche.Scelta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegoleTest {
    private fun decidi(a: Avviso, scelta: Scelta? = null, acceso: Boolean = true) =
        Regole.decidi(a, acceso, scelta, "it.ortix.launcher")

    @Test
    fun `spento non tocca niente`() {
        assertEquals(Esito.PASSA, decidi(Avviso("gioco"), acceso = false))
        assertEquals(Esito.PASSA, decidi(Avviso("gioco"), Scelta.RACCOGLI, acceso = false))
    }

    @Test
    fun `chiamate sveglie e messaggi passano`() {
        listOf("call", "alarm", "msg", "reminder", "event", "navigation", "missed_call").forEach {
            assertEquals(it, Esito.PASSA, decidi(Avviso("app", categoria = it)))
        }
        assertEquals(Esito.PASSA, decidi(Avviso("chat", conversazione = true)))
        assertEquals(Esito.PASSA, decidi(Avviso("sveglia", aSchermoIntero = true)))
    }

    @Test
    fun `le app di telefono e SMS passano anche senza categoria, salvo scelta`() {
        assertEquals(Esito.PASSA, decidi(Avviso("telefono", telefonoOSms = true)))
        assertEquals(Esito.RACCOGLI, decidi(Avviso("telefono", telefonoOSms = true), Scelta.RACCOGLI))
    }

    @Test
    fun `il resto si raccoglie`() {
        assertEquals(Esito.RACCOGLI, decidi(Avviso("gioco")))
        listOf("promo", "social", "recommendation", "email", "status").forEach {
            assertEquals(it, Esito.RACCOGLI, decidi(Avviso("app", categoria = it)))
        }
    }

    @Test
    fun `la scelta dell'utente vince sulle regole`() {
        assertEquals(Esito.PASSA, decidi(Avviso("banca"), Scelta.PASSA))
        assertEquals(Esito.RACCOGLI, decidi(Avviso("chat", categoria = "msg"), Scelta.RACCOGLI))
    }

    @Test
    fun `non si toglie quello che e in corso o di sistema o nostro`() {
        val r = Scelta.RACCOGLI
        assertEquals(Esito.PASSA, decidi(Avviso("telefono", inCorso = true), r))
        assertEquals(Esito.PASSA, decidi(Avviso("musica", cancellabile = false), r))
        assertEquals(Esito.PASSA, decidi(Avviso("android"), r))
        assertEquals(Esito.PASSA, decidi(Avviso("it.ortix.launcher"), r))
    }

    @Test
    fun `un codice nascosto da Android resta nella tendina`() {
        assertEquals(Esito.PASSA, decidi(Avviso("banca", testoNascostoDaAndroid = true), Scelta.RACCOGLI))
    }

    @Test
    fun `il sommario non si toglie se sotto resta un messaggio`() {
        assertEquals(false, Regole.sommarioLibero("g", creatoDaAndroid = false, listOf("g", "h")))
        assertEquals(true, Regole.sommarioLibero("g", creatoDaAndroid = false, listOf("h")))
        assertEquals(false, Regole.sommarioLibero("g", creatoDaAndroid = true, emptyList()))
    }
}

class ElencoTest {
    private fun r(k: String, quando: Long = 1000, app: String = "a", gruppo: String = "", sommario: Boolean = false, letta: Boolean = false) =
        Raccolta(k, app, gruppo, sommario, "t$k", "x", quando, letta)

    private fun tante(vararg v: Raccolta) = v.fold(emptyList(), Elenco::aggiungi)

    @Test
    fun `un aggiornamento sostituisce, una nuova dopo la lettura si aggiunge`() {
        assertEquals(1, tante(r("1"), r("1", 2000)).size)
        assertEquals(2, tante(r("1", letta = true), r("1", 2000)).size)
    }

    @Test
    fun `il sommario di un gruppo non si conta due volte`() {
        assertEquals(listOf("1"), tante(r("s", gruppo = "g", sommario = true), r("1", gruppo = "g")).map { it.chiave })
        assertEquals(listOf("1"), tante(r("1", gruppo = "g"), r("s", gruppo = "g", sommario = true)).map { it.chiave })
        // da solo invece è l'unica traccia della notifica
        assertEquals(1, tante(r("s", gruppo = "g", sommario = true)).size)
        // il gruppo con lo stesso nome di un'altra app non c'entra
        assertEquals(2, tante(r("1", app = "b", gruppo = "g"), r("s", gruppo = "g", sommario = true)).size)
    }

    @Test
    fun `durata e numero massimo`() {
        val vecchia = r("v", quando = 0)
        assertTrue(Elenco.pulisci(listOf(vecchia), Elenco.DURATA).isEmpty())
        val molte = (1..400).map { r("$it", quando = it.toLong()) }
        val rimaste = Elenco.pulisci(molte, 400)
        assertEquals(Elenco.MASSIMO, rimaste.size)
        assertEquals("400", rimaste.first().chiave)
    }

    @Test
    fun `scritto e riletto è uguale, un file rovinato non blocca`() {
        val e = tante(r("1"), Raccolta("2", "b", "g", true, "«Titolo»\n", "\"x\" 😀", 5, true))
        assertEquals(e, Elenco.leggi(Elenco.scrivi(e)))
        assertEquals(emptyList<Raccolta>(), Elenco.leggi("[{rotto"))
    }

    @Test
    fun `prima l'app che disturba di piu`() {
        assertEquals(listOf("b", "a"), Elenco.perApp(tante(r("1"), r("2", app = "b"), r("3", app = "b"))).map { it.first })
    }
}
