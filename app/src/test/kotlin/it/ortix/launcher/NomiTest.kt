package it.ortix.launcher

import it.ortix.launcher.home.Alfabeto
import it.ortix.launcher.home.App
import it.ortix.launcher.home.Categoria
import it.ortix.launcher.home.Categorie
import it.ortix.launcher.home.Disposizione
import it.ortix.launcher.home.Nomi
import it.ortix.launcher.home.Suggerite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class NomiTest {
    @Test
    fun `Ortix nei nomi si mostra o no`() {
        assertEquals("acceso: com'è", "Ortix Note", Nomi.mostra("Ortix Note", true))
        assertEquals("Note", Nomi.mostra("Ortix Note", false))
        assertEquals("in fondo", "Wallet", Nomi.mostra("Wallet Ortix", false))
        assertEquals("maiuscole e spazi", "Foto", Nomi.mostra(" ORTIX  foto", false))
        assertEquals("con un segno in mezzo", "Mappe", Nomi.mostra("Ortix - Mappe", false))
        assertEquals("solo Ortix resta", "Ortix", Nomi.mostra("Ortix", false))
        assertEquals("dentro un'altra parola non si tocca", "Ortixia", Nomi.mostra("Ortixia", false))
        assertEquals("in mezzo non si tocca", "Il mio Ortix preferito", Nomi.mostra("Il mio Ortix preferito", false))
        assertEquals("le altre app restano", "Telegram", Nomi.mostra("Telegram", false))
    }

    @Test
    fun `cercando ortix si trovano anche con il nome corto`() {
        val app = listOf(App("a", "x", "Note", "Ortix Note"), App("b", "x", "Orto", "Orto"), App("c", "x", "Telegram", "Telegram"))
        assertEquals(listOf("Note"), Alfabeto.cerca(app, "ortix").map { it.nome })
        assertEquals("prima chi si chiama così, poi le Ortix", listOf("Orto", "Note"), Alfabeto.cerca(app, "ort").map { it.nome })
        assertEquals("il nome corto si trova come prima", listOf("Note"), Alfabeto.cerca(app, "not").map { it.nome })
    }

    private fun app(vararg nomi: String) = nomi.map { App(it, "att", it) }
    private fun elenco(vararg nomi: String) = nomi.fold(emptyList<org.fossify.home.models.HomeScreenGridItem>()) { l, n ->
        Disposizione.aggiungi(l, Disposizione.icona(App(n, "att", n)))
    }
    private fun List<org.fossify.home.models.HomeScreenGridItem>.nomi() = Disposizione.voci(this).map { v ->
        v.elemento.title + if (v.cartella) v.dentro.map { it.title } else ""
    }

    @Test
    fun `le cartelle suggerite lasciano stare quelle fatte`() {
        val tutte = app("o1", "g1", "g2", "g3", "s1", "s2", "m1")
        val di = mapOf("o" to Categoria.ORTIX, "g" to Categoria.GIOCHI, "s" to Categoria.SOCIAL, "m" to Categoria.MUSICA)
        val nomi = mapOf(Categoria.ORTIX to "Ortix", Categoria.GIOCHI to "Giochi", Categoria.SOCIAL to "Social", Categoria.MUSICA to "Musica")
        fun proposte(l: List<org.fossify.home.models.HomeScreenGridItem>, scartate: Set<String> = emptySet()) =
            Suggerite.proposte(l, tutte, { di[it.nome.take(1)] }, { nomi.getValue(it) }, scartate)
                .map { p -> Triple(p.nome, p.app.map { it.nome }, p.cartella != null) }

        var l = elenco("o1", "g1", "s1")
        assertEquals(
            "anche le app che non sono nella Home; una sola di musica non basta",
            listOf(Triple("Ortix", listOf("o1"), false), Triple("Social", listOf("s1", "s2"), false), Triple("Giochi", listOf("g1", "g2", "g3"), false)),
            proposte(l),
        )
        assertEquals("scartata non torna", listOf("Ortix", "Social"), proposte(l, setOf("GIOCHI")).map { it.first })

        l = Disposizione.cartella(l, null, "Svago", app("g1", "s1", "s2"))
        assertEquals(
            "chi è già in una cartella non si propone di spostarlo",
            listOf(Triple("Ortix", listOf("o1"), false), Triple("Giochi", listOf("g2", "g3"), false)),
            proposte(l),
        )
        l = Disposizione.cartella(l, null, "giochi", app("g2"))
        assertEquals("una sola rimasta: niente", listOf("Ortix"), proposte(l).map { it.first })
        l = Disposizione.rinomina(l, l.first { it.title == "Svago" }.id!!, "ortix")
        assertEquals("stesso nome di una cartella che c'è: si propone di aggiungere", listOf(Triple("Ortix", listOf("o1"), true)), proposte(l))
    }

    @Test
    fun `aggiungere a una cartella non toglie niente`() {
        var l = Disposizione.cartella(elenco("a", "b", "c", "d"), null, "F", app("a", "b"))
        val f = l.first { it.title == "F" }.id!!
        l = Suggerite.aggiungi(l, f, app("d", "b", "nuova"))
        assertEquals(listOf("F[a, b, d, nuova]", "c"), l.nomi())
        assertSame("già tutte dentro", l, Suggerite.aggiungi(l, f, app("a")))
        assertSame("cartella che non c'è", l, Suggerite.aggiungi(l, 777, app("c")))
    }

    @Test
    fun `il nome proposto per una selezione`() {
        assertEquals(Categoria.GIOCHI, Categorie.comune(listOf(Categoria.GIOCHI, Categoria.GIOCHI)))
        assertNull("categorie diverse", Categorie.comune(listOf(Categoria.GIOCHI, Categoria.SOCIAL)))
        assertNull("una senza categoria", Categorie.comune(listOf(Categoria.GIOCHI, null)))
        assertNull("una sola app", Categorie.comune(listOf(Categoria.GIOCHI)))
        assertEquals("Ortix anche da sola", Categoria.ORTIX, Categorie.comune(listOf(Categoria.ORTIX)))
        assertNull(Categorie.comune(emptyList()))
    }
}
