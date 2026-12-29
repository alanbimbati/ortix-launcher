package it.ortix.launcher

import it.ortix.launcher.home.App
import it.ortix.launcher.home.Categoria
import it.ortix.launcher.home.Categorie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategorieTest {
    private val ortix = setOf("it.ortix.note")
    private val generi = mapOf("musica" to listOf("lettore"), "telefono" to listOf("telefono"), "note" to listOf("appunti"))
    private fun di(pacchetto: String, nome: String = pacchetto, android: Int = -1) =
        Categorie.di(App(pacchetto, "att", nome), ortix, android, generi)

    @Test
    fun `da dove viene la categoria`() {
        assertEquals("dal catalogo", Categoria.ORTIX, di("it.ortix.note", "Note"))
        assertEquals("dal nome", Categoria.ORTIX, di("altro", "Ortix Calendario"))
        assertNull("Ortix dentro un'altra parola non basta", di("altro", "Vortix"))
        assertEquals("un gioco Ortix sta con Ortix", Categoria.ORTIX, di("gioco", "Ortix Carte", android = 0))
        assertEquals("app nota", Categoria.SOCIAL, di("org.telegram.messenger"))
        assertEquals("l'elenco delle note vince su quello che dichiara", Categoria.MUSICA, di("org.schabi.newpipe", android = 7))
        assertEquals("dichiarata ad Android", Categoria.GIOCHI, di("gioco", android = 0))
        assertEquals(Categoria.MUSICA, di("video", android = 2))
        assertEquals("dal genere", Categoria.MUSICA, di("lettore"))
        assertEquals(Categoria.LAVORO, di("appunti"))
        assertNull("il telefono resta da solo", di("telefono"))
        assertNull("categoria che non conosciamo", di("x", android = 8))
        assertNull(di("x"))
    }

    @Test
    fun `quali cartelle si consigliano`() {
        val app = listOf("o1", "g1", "g2", "s1", "m1", "m2", "niente").map { App(it, "att", it) }
        val di = mapOf("o" to Categoria.ORTIX, "g" to Categoria.GIOCHI, "s" to Categoria.SOCIAL, "m" to Categoria.MUSICA)
        fun consigli(insieme: (List<App>) -> Boolean = { false }) =
            Categorie.consigli(app, { di[it.nome.take(1)] }, insieme).map { c -> c.categoria to c.app.map { it.nome } }
        assertEquals(
            "Ortix per prima e anche da sola, le altre da due app in su",
            listOf(Categoria.ORTIX to listOf("o1"), Categoria.GIOCHI to listOf("g1", "g2"), Categoria.MUSICA to listOf("m1", "m2")),
            consigli(),
        )
        assertEquals(
            "chi è già insieme non si consiglia",
            listOf(Categoria.ORTIX to listOf("o1"), Categoria.MUSICA to listOf("m1", "m2")),
            consigli { l -> l.first().nome == "g1" },
        )
    }
}
