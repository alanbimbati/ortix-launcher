package it.ortix.launcher

import it.ortix.launcher.copia.Contenuto
import it.ortix.launcher.copia.Copia
import it.ortix.launcher.copia.CopiaNonValida
import it.ortix.launcher.home.Disposizione
import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.helpers.ITEM_TYPE_SHORTCUT
import org.fossify.home.helpers.ITEM_TYPE_WIDGET
import org.fossify.home.models.HiddenIcon
import org.fossify.home.models.HomeScreenGridItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CopiaTest {
    private fun e(id: Long, tipo: Int, app: String = "app", padre: Long? = null, dock: Boolean = false) = HomeScreenGridItem(
        id, 1, 2, 1, 2, 0, app, "att", "Titolo «$id»", tipo, "", 7, if (tipo == ITEM_TYPE_SHORTCUT) "s$id" else "", null, dock, padre
    )

    private fun contenuto(vararg e: HomeScreenGridItem) = Contenuto(
        e.toList(), listOf(HiddenIcon(null, "nascosta", "att", "N")), mapOf("puntini" to false, "scelta_x" to "PASSA")
    )

    @Test
    fun `andata e ritorno`() {
        val c = contenuto(e(1, ITEM_TYPE_ICON, dock = true), e(2, ITEM_TYPE_FOLDER), e(3, ITEM_TYPE_ICON, padre = 2))
        val d = Copia.leggi(Copia.scrivi(c))
        assertEquals(c.elementi.map { it.copy(widgetId = -1) }, d.elementi)
        assertEquals("nascosta", d.nascoste.single().packageName)
        assertEquals(c.ortix, d.ortix)
        assertNull(d.elementi[0].parentId)
    }

    @Test
    fun `un file qualsiasi viene rifiutato`() {
        listOf("", "ciao", "{}", """{"tipo":"altro","versione":1}""", """{"tipo":"ortix-launcher","versione":99}""", """{"tipo":"ortix-launcher","versione":1}""")
            .forEach { assertThrows(it, CopiaNonValida::class.java) { Copia.leggi(it) } }
    }

    @Test
    fun `conta quello che non si puo rimettere`() {
        val r = Copia.prepara(
            listOf(
                e(1, ITEM_TYPE_ICON), e(2, ITEM_TYPE_ICON, "manca"), e(3, ITEM_TYPE_WIDGET), e(4, ITEM_TYPE_SHORTCUT),
                e(5, ITEM_TYPE_FOLDER), e(6, ITEM_TYPE_ICON, "manca", padre = 5),
                e(7, ITEM_TYPE_FOLDER), e(8, ITEM_TYPE_ICON, padre = 7),
            ),
            { it == "app" }, { false }
        )
        // la cartella 5 resterebbe vuota
        assertEquals(listOf(1L, 7L, 8L), r.elementi.map { it.id })
        assertEquals(1, r.widgetSaltati)
        assertEquals(2, r.appMancanti)
        assertEquals(1, r.collegamentiSaltati)
    }

    @Test
    fun `si legge ancora la copia della griglia`() {
        val vecchia = """{"tipo":"ortix-launcher","versione":1,"numeri":{"righe":6},"opzioni":{"ricerca":true},"nascoste":[],
            "ortix":{"filtro":true,"scelta_x":"PASSA"},"elementi":[
            {"id":1,"left":2,"top":0,"right":2,"bottom":0,"page":0,"app":"a","activity":"x","title":"A","type":0,"class":"","shortcut":"","docked":false,"parent":null},
            {"id":2,"left":0,"top":5,"right":0,"bottom":5,"page":0,"app":"b","activity":"x","title":"B","type":0,"class":"","shortcut":"","docked":true,"parent":null}]}"""
        val c = Copia.leggi(vecchia)
        assertEquals("PASSA", c.ortix["scelta_x"])
        assertEquals(listOf("b", "a"), Disposizione.voci(Disposizione.ordina(c.elementi)).map { it.elemento.packageName })
    }
}
