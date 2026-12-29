package it.ortix.launcher

import it.ortix.launcher.home.Alfabeto
import it.ortix.launcher.home.App
import it.ortix.launcher.home.Disposizione
import it.ortix.launcher.notifiche.Viva
import it.ortix.launcher.notifiche.Vive
import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.helpers.ITEM_TYPE_SHORTCUT
import org.fossify.home.helpers.ITEM_TYPE_WIDGET
import org.fossify.home.models.HomeScreenGridItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class DisposizioneTest {
    private fun e(
        id: Long, app: String, x: Int = 0, y: Int = 0, pagina: Int = 0, dock: Boolean = false, tipo: Int = ITEM_TYPE_ICON, padre: Long? = null,
    ) = HomeScreenGridItem(id, x, y, x, y, pagina, app, "att", app, tipo, "", if (tipo == ITEM_TYPE_WIDGET) 5 else -1, "", null, dock, padre)

    private fun List<HomeScreenGridItem>.nomi() = Disposizione.voci(this).map { v ->
        v.elemento.title + if (v.cartella) v.dentro.map { it.title } else ""
    }

    private fun elenco(vararg app: String) =
        app.fold(emptyList<HomeScreenGridItem>()) { l, a -> Disposizione.aggiungi(l, Disposizione.icona(App(a, "att", a))) }

    @Test
    fun `dalla griglia della 0_1_0 all'elenco`() {
        val griglia = listOf(
            e(1, "pagina2", pagina = 1), e(2, "sotto", y = 3), e(3, "sopraDestra", x = 2), e(4, "sopra"),
            e(5, "dock2", x = 1, y = 5, dock = true), e(6, "dock1", y = 5, dock = true), e(7, "sopra", x = 3, y = 4),
            e(8, "Cartella", x = 1, tipo = ITEM_TYPE_FOLDER), e(9, "c2", x = 1, padre = 8), e(10, "c1", padre = 8),
            e(11, "Vuota", y = 2, tipo = ITEM_TYPE_FOLDER), e(12, "w1", y = 1, tipo = ITEM_TYPE_WIDGET),
            e(13, "w2", pagina = 1, tipo = ITEM_TYPE_WIDGET),
        )
        val dopo = Disposizione.ordina(griglia)
        assertEquals(listOf("dock1", "dock2", "sopra", "Cartella[c1, c2]", "sopraDestra", "sotto", "pagina2"), dopo.nomi())
        assertEquals("w1", Disposizione.widget(dopo)?.packageName)
        assertEquals(1, dopo.count { it.type == ITEM_TYPE_WIDGET })
        assertEquals("a ogni avvio resta com'è", dopo, Disposizione.ordina(dopo))
    }

    @Test
    fun `aggiungere togliere e riordinare`() {
        val l = elenco("a", "b", "c")
        assertEquals(listOf("a", "b", "c"), l.nomi())
        assertSame("già presente", l, Disposizione.aggiungi(l, Disposizione.icona(App("b", "att", "b"))))
        val id = Disposizione.voci(l).map { it.id }
        assertEquals(listOf("c", "a", "b"), Disposizione.riordina(l, listOf(id[2], id[0], id[1])).nomi())
        assertEquals(listOf("a", "c"), Disposizione.togli(l, id[1]).nomi())
        assertEquals(listOf("b"), Disposizione.togliApp(l, setOf("a", "c")).nomi())
    }

    @Test
    fun `cartelle`() {
        var l = elenco("a", "b", "c", "d")
        fun id(nome: String) = l.first { it.title == nome }.id!!
        l = Disposizione.nuovaCartella(l, id("b"), "F")
        assertEquals(listOf("a", "F[b]", "c", "d"), l.nomi())
        l = Disposizione.mettiInCartella(l, id("d"), id("F"))
        assertEquals(listOf("a", "F[b, d]", "c"), l.nomi())
        assertEquals(listOf("a", "F[d]", "b", "c"), Disposizione.togliDallaCartella(l, id("b")).nomi())
        assertEquals(listOf("a", "b", "d", "c"), Disposizione.sciogli(l, id("F")).nomi())
        assertEquals(listOf("a", "G[b, d]", "c"), Disposizione.rinomina(l, id("F"), "G").nomi())
        assertEquals(listOf("a", "c"), Disposizione.togli(l, id("F")).nomi())
        assertEquals("vuota sparisce", listOf("a", "c"), Disposizione.togliApp(l, setOf("b", "d")).nomi())
        assertEquals("da cartella a cartella", listOf("a", "F[d]", "H[b]", "c"), Disposizione.nuovaCartella(l, id("b"), "H").nomi())
    }

    @Test
    fun `una cartella con più app in un colpo`() {
        fun app(vararg nomi: String) = nomi.map { App(it, "att", it) }
        var l = elenco("a", "b", "c", "d")
        assertSame("niente app, niente cartella", l, Disposizione.cartella(l, null, "F", emptyList()))
        l = Disposizione.cartella(l, null, "F", app("x", "c", "y"))
        assertEquals("al posto della prima che era nella Home, anche con app nuove", listOf("a", "b", "F[x, c, y]", "d"), l.nomi())
        assertEquals("solo app nuove: in fondo", listOf("a", "b", "F[x, c, y]", "d", "G[z, w]"), Disposizione.cartella(l, null, "G", app("z", "w")).nomi())
        l = Disposizione.cartella(l, null, "G", app("a", "c", "d"))
        assertEquals("presa da un'altra cartella, una volta sola", listOf("G[a, c, d]", "b", "F[x, y]"), l.nomi())
        assertEquals("la cartella svuotata sparisce", listOf("G[a, c, d]", "b", "H[x, y]"), Disposizione.cartella(l, null, "H", app("x", "y")).nomi())
        assertEquals(l.size, l.map { it.id }.toSet().size)
        assertEquals("a ogni avvio resta com'è", l, Disposizione.ordina(l))
    }

    @Test
    fun `cambiare le app di una cartella`() {
        fun app(vararg nomi: String) = nomi.map { App(it, "att", it) }
        var l = Disposizione.cartella(elenco("a", "b", "c", "d"), null, "F", app("b", "c"))
        val f = l.first { it.title == "F" }.id!!
        l = l + e(90, "scorciatoia", x = 9, tipo = ITEM_TYPE_SHORTCUT, padre = f)
        assertEquals(listOf("a", "F[b, c, scorciatoia]", "d"), l.nomi())
        val dopo = Disposizione.cartella(l, f, "F", app("d", "c", "nuova"))
        assertEquals("chi esce va sotto, chi entra in fondo, la scorciatoia resta", listOf("a", "F[c, scorciatoia, d, nuova]", "b"), dopo.nomi())
        assertEquals("stessa cartella", f, dopo.first { it.title == "F" }.id)
        assertSame("una cartella che non c'è", l, Disposizione.cartella(l, 777, "F", app("a")))
        assertSame("un'app non è una cartella", l, Disposizione.cartella(l, l.first { it.title == "a" }.id, "F", app("d")))
    }

    @Test
    fun `app già insieme`() {
        fun app(vararg nomi: String) = nomi.map { App(it, "att", it) }
        val l = Disposizione.cartella(elenco("a", "b", "c"), null, "F", app("a", "b"))
        assertEquals(true, Disposizione.insieme(l, app("a", "b")))
        assertEquals(true, Disposizione.insieme(l, app("b")))
        assertEquals("una è fuori", false, Disposizione.insieme(l, app("a", "c")))
        assertEquals("una non è tra i preferiti", false, Disposizione.insieme(l, app("a", "x")))
        assertEquals("nessuna in cartella", false, Disposizione.insieme(l, app("c")))
        assertEquals(false, Disposizione.insieme(l, emptyList()))
    }

    @Test
    fun `un widget solo e niente id doppi`() {
        var l = Disposizione.mettiWidget(elenco("a", "b"), e(0, "w1", tipo = ITEM_TYPE_WIDGET))
        l = Disposizione.mettiWidget(l, e(0, "w2", tipo = ITEM_TYPE_WIDGET))
        assertEquals("w2", Disposizione.widget(l)?.packageName)
        assertEquals(l.size, l.map { it.id }.toSet().size)
        assertNull(Disposizione.widget(Disposizione.mettiWidget(l, null)))
        assertEquals(listOf("a", "b"), l.nomi())
    }
}

class AlfabetoTest {
    private fun app(vararg nomi: String) = nomi.map { App(it, "", it) }

    @Test
    fun `lettere con accenti numeri ed emoji`() {
        assertEquals(listOf("E", "A", "#", "#", "#", "Я"), listOf("Èlite", " àncora", "7zip", "🎵 Musica", "", "яндекс").map(Alfabeto::lettera))
    }

    @Test
    fun `ordine`() {
        assertEquals(
            listOf("àncora", "Banca", "Èlite", "email", "Zaino", "7zip"),
            Alfabeto.ordina(app("Zaino", "7zip", "email", "Banca", "Èlite", "àncora")).map { it.nome }.let { l ->
                // tra «Èlite» ed «email» decide la lingua del computer: conta che siano vicine
                if (l.indexOf("email") < l.indexOf("Èlite")) l.toMutableList().apply { add(2, removeAt(3)) } else l
            }
        )
    }

    @Test
    fun `ricerca`() {
        val tutte = app("Google Maps", "Mappe", "Posta", "F-Droid", "Città")
        fun cerca(d: String) = Alfabeto.cerca(tutte, d).map { it.nome }
        assertEquals(listOf("Mappe", "Google Maps"), cerca("ma"))
        assertEquals(listOf("Google Maps"), cerca("gm"))
        assertEquals(listOf("F-Droid"), cerca("fdroid"))
        assertEquals(listOf("Città"), cerca("CITTA"))
        assertEquals(emptyList<String>(), cerca("xyz"))
        assertEquals(tutte.size, cerca("  ").size)
    }
}

class ViveTest {
    private fun n(chiave: String, app: String, quando: Long, gruppo: String = chiave, sommario: Boolean = false, testo: String = "t") =
        Viva(chiave, app, gruppo, sommario, chiave, testo, quando)

    @Test
    fun `la piu recente di ogni app, senza contare i sommari`() {
        val v = Vive.perApp(
            listOf(n("1", "chat", 10, "g"), n("2", "chat", 20, "g"), n("s", "chat", 30, "g", true), n("solo", "posta", 5, "h", true))
        )
        assertEquals("2", v.getValue("chat").chiave)
        assertEquals(2, v.getValue("chat").quante)
        assertEquals("solo", v.getValue("posta").chiave)
    }

    @Test
    fun `in breve su una riga`() {
        assertEquals("Ada: ciao come va", n("Ada", "chat", 1, testo = "ciao\n  come va").inBreve)
        assertEquals("Ada", n("Ada", "chat", 1, testo = "").inBreve)
    }
}
