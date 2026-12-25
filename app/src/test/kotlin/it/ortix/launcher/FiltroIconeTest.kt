package it.ortix.launcher

import it.ortix.launcher.icone.FiltroIcone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.xmlpull.v1.XmlPullParserFactory

class FiltroIconeTest {
    private fun leggi(x: String) =
        FiltroIcone.leggi(XmlPullParserFactory.newInstance().newPullParser().apply { setInput(x.reader()) })

    @Test
    fun `legge icone e cornice`() {
        val f = leggi(
            """<resources><iconback img1="b1" img2="b2"/><iconmask img1="m"/><iconupon img1="s"/><scale factor="0.8"/>
            <item component="ComponentInfo{a.b/a.b.Main}" drawable="uno"/>
            <item component="ComponentInfo{c.d/.Main}" drawable="due"/>
            <item component=":BROWSER" drawable="x"/><item component="ComponentInfo{e/f}"/></resources>"""
        )
        assertEquals("uno", f.disegno("a.b", "a.b.Main"))
        assertEquals("due", f.disegno("c.d", "c.d.Main"))
        assertEquals("uno", f.disegno("a.b", ""))
        assertNull(f.disegno("a.b", "a.b.Altra"))
        assertNull(f.disegno("e", "f"))
        assertEquals(listOf("b1", "b2"), f.sfondi)
        assertEquals("m", f.maschera)
        assertEquals("s", f.sopra)
        assertEquals(0.8f, f.scala)
    }

    @Test
    fun `una scala assurda non vale`() = assertEquals(1f, leggi("""<r><scale factor="90"/></r>""").scala)
}
