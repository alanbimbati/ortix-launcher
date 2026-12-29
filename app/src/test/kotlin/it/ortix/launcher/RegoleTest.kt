package it.ortix.launcher

import it.ortix.launcher.notifiche.Avviso
import it.ortix.launcher.notifiche.Elenco
import it.ortix.launcher.notifiche.Esito
import it.ortix.launcher.notifiche.Motivo
import it.ortix.launcher.notifiche.Raccolta
import it.ortix.launcher.notifiche.Regole
import it.ortix.launcher.notifiche.Scelta
import it.ortix.launcher.notifiche.Stato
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
    fun `le app di telefono e SMS passano anche senza categoria, salvo la scelta piu forte`() {
        assertEquals(Esito.PASSA, decidi(Avviso("telefono", telefonoOSms = true)))
        assertEquals(Esito.PASSA, decidi(Avviso("telefono", telefonoOSms = true), Scelta.RACCOGLI))
        assertEquals(Esito.RACCOGLI, decidi(Avviso("telefono", telefonoOSms = true), Scelta.TUTTO))
    }

    @Test
    fun `chiamate sveglie e avvisi di sicurezza restano anche con Raccogli`() {
        Regole.URGENTI.forEach {
            assertEquals(it, Esito.PASSA, decidi(Avviso("app", categoria = it), Scelta.RACCOGLI))
            assertEquals(it, Motivo.URGENTE, Regole.motivo(Avviso("app", categoria = it), true, Scelta.RACCOGLI, "noi"))
            // solo la scelta in più, confermata a parte, le toglie
            assertEquals(it, Esito.RACCOGLI, decidi(Avviso("app", categoria = it), Scelta.TUTTO))
        }
        assertEquals(Esito.PASSA, decidi(Avviso("sveglia", aSchermoIntero = true), Scelta.RACCOGLI))
        listOf("call", "missed_call", "voicemail", "alarm", "sys", "err", "car_emergency").forEach {
            assertTrue(it, it in Regole.URGENTI)
        }
    }

    @Test
    fun `gli avvisi di emergenza della rete non si toccano mai`() {
        listOf("com.android.cellbroadcastreceiver", "com.google.android.cellbroadcastreceiver.module").forEach {
            assertEquals(it, Esito.PASSA, decidi(Avviso(it), Scelta.TUTTO))
        }
    }

    @Test
    fun `il motivo dice perche`() {
        fun m(a: Avviso, s: Scelta? = null, acceso: Boolean = true) = Regole.motivo(a, acceso, s, "noi")
        assertEquals(Motivo.SPENTO, m(Avviso("gioco"), acceso = false))
        assertEquals(Motivo.DISTRATTIVA, m(Avviso("gioco")))
        assertEquals(Motivo.MESSAGGI, m(Avviso("chat", conversazione = true)))
        assertEquals(Motivo.MESSAGGI, m(Avviso("chat", categoria = "msg")))
        assertEquals(Motivo.IMPEGNI, m(Avviso("agenda", categoria = "reminder")))
        assertEquals(Motivo.SCELTA_PASSA, m(Avviso("gioco"), Scelta.PASSA))
        assertEquals(Motivo.SCELTA_RACCOGLI, m(Avviso("chat", conversazione = true), Scelta.RACCOGLI))
        assertEquals(Motivo.IN_CORSO, m(Avviso("musica", inCorso = true), Scelta.TUTTO))
        assertEquals(Motivo.CODICE, m(Avviso("banca", testoNascostoDaAndroid = true), Scelta.TUTTO))
        assertEquals(Motivo.DI_SISTEMA, m(Avviso("android"), Scelta.TUTTO))
        // ogni motivo porta al suo esito, e decidi non dice altro
        Motivo.entries.forEach { assertEquals(it.esito == Esito.RACCOGLI, it in setOf(Motivo.DISTRATTIVA, Motivo.SCELTA_RACCOGLI)) }
    }

    @Test
    fun `le app rimaste nella tendina, con il motivo piu importante e il numero`() {
        val rimaste = listOf(
            "chat" to Motivo.MESSAGGI, "chat" to Motivo.MESSAGGI, "chat" to Motivo.URGENTE,
            "agenda" to Motivo.IMPEGNI, "gioco" to Motivo.DISTRATTIVA, "android" to Motivo.DI_SISTEMA,
        )
        assertEquals(
            listOf(Triple("chat", Motivo.URGENTE, 3), Triple("agenda", Motivo.IMPEGNI, 1)),
            Regole.passate(rimaste),
        )
        assertEquals(emptyList<Triple<String, Motivo, Int>>(), Regole.passate(emptyList()))
    }

    @Test
    fun `lo stato dice se il filtro lavora davvero`() {
        assertEquals(Stato.SPENTO, Stato.di(acceso = false, concesso = true, collegato = true))
        assertEquals(Stato.SPENTO, Stato.di(acceso = false, concesso = false, collegato = false))
        assertEquals(Stato.SENZA_ACCESSO, Stato.di(acceso = true, concesso = false, collegato = false))
        assertEquals(Stato.SCOLLEGATO, Stato.di(acceso = true, concesso = true, collegato = false))
        assertEquals(Stato.ATTIVO, Stato.di(acceso = true, concesso = true, collegato = true))
        assertEquals(Stato.RISTRETTO, Stato.di(acceso = true, concesso = false, collegato = false, ristretto = true))
        // Android 13 e 14: lo dice il modo; da Android 15 la provenienza
        assertEquals(false, Regole.ristretto(api = 32, modo = 2, provenienza = 3))
        assertEquals(true, Regole.ristretto(api = 34, modo = 2, provenienza = null))
        assertEquals(false, Regole.ristretto(api = 34, modo = 3, provenienza = 3))
        assertEquals(listOf(true, false, false, true, true), (0..4).map { Regole.ristretto(api = 35, modo = 3, provenienza = it) })
        assertEquals(false, Regole.ristretto(api = 36, modo = 3, provenienza = null))
        assertEquals("sbloccato dall'utente", false, Regole.ristretto(api = 36, modo = 0, provenienza = 3))
        assertEquals("spento vince: è il primo passo", Stato.SPENTO, Stato.di(acceso = false, concesso = false, collegato = false, ristretto = true))
        assertEquals("con l'accesso dato le restrizioni non contano più", Stato.ATTIVO, Stato.di(acceso = true, concesso = true, collegato = true, ristretto = true))
        assertEquals(listOf(Stato.SENZA_ACCESSO, Stato.RISTRETTO, Stato.SCOLLEGATO), Stato.entries.filter { it.fermo })
    }

    @Test
    fun `una scelta scritta da una versione piu nuova o rovinata vale come nessuna scelta`() {
        assertEquals(null, Scelta.entries.firstOrNull { it.name == "ALTRO" })
        assertEquals(listOf("PASSA", "RACCOGLI", "TUTTO"), Scelta.entries.map { it.name })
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
        assertEquals(Esito.PASSA, decidi(Avviso("telefono", inCorso = true), Scelta.TUTTO))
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
