package it.ortix.launcher

import it.ortix.launcher.app.AppOrtix
import it.ortix.launcher.app.CatalogoOrtix
import it.ortix.launcher.app.Passo
import it.ortix.launcher.app.Suggerimenti
import it.ortix.launcher.home.App
import it.ortix.launcher.home.Riga
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URI

class OrtixTest {
    private val testo = File("src/main/assets/${CatalogoOrtix.FILE}").readText()
    private val vero = CatalogoOrtix.leggi(testo, "it")

    private fun o(p: String, accanto: String = "", indirizzo: String? = "https://esempio.it/$p") = AppOrtix(p, p, "f", accanto, indirizzo)

    /** Ogni pulsante «Scarica» nasce da un Passo.Scarica: qui si guardano tutti quelli del file vero. */
    @Test
    fun `nessun pulsante porta a un indirizzo vuoto`() {
        val tutti = CatalogoOrtix.ordinate(vero) { false }
        assertEquals(vero.size, tutti.size)
        val righe = Riga.componi(
            vero.map { App("vicino.${it.pacchetto}", "", it.nome) },
            vero.associateBy { "vicino.${it.pacchetto}" },
            Suggerimenti(vero, emptySet(), emptySet(), true).inFondo
        )
        val pulsanti = tutti.mapNotNull { it.second as? Passo.Scarica } +
            righe.mapNotNull { (it as? Riga.Accanto)?.scarica ?: (it as? Riga.Ortix)?.passo as? Passo.Scarica }
        assertTrue(pulsanti.isNotEmpty())
        pulsanti.forEach {
            val u = URI(it.indirizzo)
            assertEquals(it.indirizzo, "https", u.scheme)
            assertTrue(it.indirizzo, u.host.contains('.') && u.path.length > 1)
        }
    }

    @Test
    fun `quello che nel file e vuoto o scritto male e in arrivo`() {
        val app = JSONObject(testo).getJSONArray("app")
        (0 until app.length()).map { app.getJSONObject(it) }.forEach { voce ->
            val passo = CatalogoOrtix.passo(vero.first { it.pacchetto == voce.getString("pacchetto") }, false)
            // un indirizzo riempito ma sbagliato non deve sparire in silenzio
            assertEquals(voce.getString("nome"), voce.getString("indirizzo").isBlank(), passo == Passo.InArrivo)
        }
        listOf("", "  ", "https://", "https:///x", "http://a.it/x", "da fare", "https://a.it/x y").forEach {
            val finto = """{"app":[{"nome":"Ortix N","pacchetto":"p","frase":"f","indirizzo":"$it"}]}"""
            assertEquals(it, Passo.InArrivo, CatalogoOrtix.passo(CatalogoOrtix.leggi(finto, "it").single(), false))
        }
    }

    /** Si guarda il file, non quello che ne resta dopo il filtro: una voce sbagliata non deve sparire in silenzio. */
    @Test
    fun `nell elenco ci sono solo app con Ortix nel nome`() {
        val app = JSONObject(testo).getJSONArray("app")
        val nomi = (0 until app.length()).map { app.getJSONObject(it).getString("nome") }
        assertEquals(emptyList<String>(), nomi.filterNot { Regex("""(^| )Ortix( |$)""").containsMatchIn(it) })
        assertEquals(nomi, vero.map { it.nome })
        // e chi ci finisse per sbaglio non si vede comunque: né da scaricare né già installata
        val finto = """{"app":[{"nome":"Nsync","pacchetto":"a","frase":"f"},{"nome":"Vortixal","pacchetto":"b","frase":"f"},{"nome":"Ortix Note","pacchetto":"c","frase":"f"}]}"""
        val letto = CatalogoOrtix.leggi(finto, "it")
        assertEquals(listOf("c"), letto.map { it.pacchetto })
        val tutte = CatalogoOrtix.conInstallate(letto, listOf("c" to "Ortix Note", "d" to "Ortix Tastiera", "e" to "Nuova Cronologia"))
        assertEquals(listOf("c", "d"), tutte.map { it.pacchetto })
    }

    @Test
    fun `il file dice tutto quello che serve una volta sola`() {
        assertEquals(vero.size, vero.map { it.pacchetto }.toSet().size)
        assertTrue(vero.all { it.nome.isNotBlank() && it.frase.isNotBlank() })
        assertFalse(vero.any { it.pacchetto == "it.ortix.launcher" })
    }

    @Test
    fun `chi e installata o chiusa non si suggerisce piu`() {
        val c = listOf(o("a", "musica"), o("b", "musica"), o("d", "note", null))
        val generi = mapOf("musica" to listOf("lettore"), "note" to listOf("quaderno"))
        fun s(installate: Set<String> = emptySet(), chiuse: Set<String> = emptySet(), accesi: Boolean = true) =
            Suggerimenti(c, installate, chiuse, accesi)
        assertEquals(listOf("a", "b", "d"), s().inFondo.map { it.first.pacchetto })
        // una sola accanto a ogni app, e mai una che non si può ancora scaricare
        assertEquals(mapOf("lettore" to "a"), s().accanto(generi).mapValues { it.value.pacchetto })
        assertEquals(mapOf("lettore" to "b"), s(chiuse = setOf("a")).accanto(generi).mapValues { it.value.pacchetto })
        assertEquals(listOf("d"), s(installate = setOf("a"), chiuse = setOf("b")).inFondo.map { it.first.pacchetto })
        assertTrue(s(accesi = false).inFondo.isEmpty() && s(accesi = false).accanto(generi).isEmpty())
    }

    @Test
    fun `le app dell'utente vengono sempre prima`() {
        val app = listOf(App("m", "", "Musica"), App("m", "2", "Musica 2"), App("z", "", "Zaino"))
        val righe = Riga.componi(app, mapOf("m" to o("a")), listOf(o("b") to Passo.InArrivo))
        assertEquals(
            listOf("Lettera", "DiApp", "Accanto", "DiApp", "Lettera", "DiApp", "Lettera", "Ortix"),
            righe.map { it.javaClass.simpleName }
        )
        assertEquals(app, Riga.componi(app, emptyMap(), emptyList()).filterIsInstance<Riga.DiApp>().map { it.app })
    }

    @Test
    fun `scarica tutte chiede solo file veri di app che mancano`() {
        // chi ha il pulsante «Scarica» ha anche il file, e viceversa
        vero.forEach { assertEquals(it.nome, it.indirizzo == null, it.apk == null) }
        val file = CatalogoOrtix.daScaricare(vero) { false }
        assertEquals(vero.count { it.indirizzo != null }, file.size)
        file.forEach {
            val u = URI(it.apk!!)
            assertTrue(it.nome, u.scheme == "https" && u.host.contains('.') && u.path.endsWith(".apk") && it.mb > 0)
        }
        assertEquals(file.size, file.map { it.apk }.toSet().size)
        assertEquals(file.drop(1), CatalogoOrtix.daScaricare(vero) { it == file.first().pacchetto })
    }

    @Test
    fun `senza alfabeto restano tutte le app e nessuna lettera`() {
        val app = listOf(App("m", "", "Musica"), App("z", "", "Zaino"))
        assertEquals(app.size, Riga.componi(app, emptyMap(), emptyList(), lettere = false).size)
    }
}
