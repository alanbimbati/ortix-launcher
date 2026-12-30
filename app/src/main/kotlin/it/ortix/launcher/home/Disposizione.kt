package it.ortix.launcher.home

import org.fossify.home.helpers.ITEM_TYPE_FOLDER
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.helpers.ITEM_TYPE_SHORTCUT
import org.fossify.home.helpers.ITEM_TYPE_WIDGET
import org.fossify.home.models.HomeScreenGridItem

/** Un preferito della Home; [dentro] è pieno solo per le cartelle. */
data class Voce(val elemento: HomeScreenGridItem, val dentro: List<HomeScreenGridItem> = emptyList()) {
    val id get() = elemento.id!!
    val cartella get() = elemento.type == ITEM_TYPE_FOLDER
}

/**
 * L'ordine dei preferiti sulla tabella della vecchia griglia: `top` è il posto nell'elenco, `left` il
 * posto dentro la cartella. Ogni funzione riceve gli elementi e ne restituisce di nuovi, già in ordine.
 */
object Disposizione {
    fun voci(elementi: List<HomeScreenGridItem>): List<Voce> = elementi
        .filter { it.parentId == null && it.type != ITEM_TYPE_WIDGET }.sortedBy { it.top }
        .map { e -> Voce(e, elementi.filter { it.parentId == e.id }.sortedBy { it.left }) }

    fun widget(elementi: List<HomeScreenGridItem>) = elementi.firstOrNull { it.type == ITEM_TYPE_WIDGET }

    /**
     * Anche il passaggio dalla 0.1.0: prima il dock, poi le pagine come si leggono. Un'app resta una
     * volta sola, un widget solo, nessuna cartella vuota. Su un elenco già in ordine non cambia niente.
     */
    fun ordina(elementi: List<HomeScreenGridItem>): List<HomeScreenGridItem> {
        val inOrdine = elementi.filter { it.parentId == null }
            .sortedWith(compareBy({ !it.docked }, { it.page }, { it.top }, { it.left }))
        val visti = mutableListOf<HomeScreenGridItem>()
        fun nuovo(e: HomeScreenGridItem) = visti.none { it.stessa(e) }.also { if (it) visti += e }
        val voci = inOrdine.filter { it.type != ITEM_TYPE_WIDGET }.mapNotNull { e ->
            if (e.type != ITEM_TYPE_FOLDER) return@mapNotNull if (nuovo(e)) Voce(e) else null
            val dentro = elementi.filter { it.parentId == e.id && it.lanciabile }.sortedBy { it.left }.filter(::nuovo)
            if (dentro.isEmpty()) null else Voce(e, dentro)
        }
        return scrivi(voci) + listOfNotNull(widget(inOrdine)?.copy(page = 0, docked = false, top = 0, left = 0))
    }

    private fun scrivi(voci: List<Voce>) = voci.flatMapIndexed { posto, v ->
        listOf(v.elemento.al(posto, 0, null)) + v.dentro.mapIndexed { i, e -> e.al(0, i, v.id) }
    }

    private fun HomeScreenGridItem.al(sopra: Int, sinistra: Int, cartella: Long?) = copy(
        top = sopra, bottom = sopra, left = sinistra, right = sinistra, page = 0, docked = false, parentId = cartella
    )

    private val HomeScreenGridItem.lanciabile get() = type == ITEM_TYPE_ICON || type == ITEM_TYPE_SHORTCUT

    /** La base a volte non salvava l'attività: in quel caso conta il pacchetto. */
    fun HomeScreenGridItem.stessa(e: HomeScreenGridItem) = type == e.type && packageName == e.packageName &&
        when (type) {
            ITEM_TYPE_ICON -> activityName == e.activityName || activityName.isEmpty() || e.activityName.isEmpty()
            ITEM_TYPE_SHORTCUT -> shortcutId == e.shortcutId
            else -> id == e.id
        }

    fun icona(app: App) = HomeScreenGridItem().apply {
        packageName = app.pacchetto
        activityName = app.attivita
        title = app.intero
        type = ITEM_TYPE_ICON
    }

    fun cerca(elementi: List<HomeScreenGridItem>, app: App) = icona(app).let { i -> elementi.firstOrNull { it.stessa(i) } }

    private fun nuovoId(elementi: List<HomeScreenGridItem>) = (elementi.mapNotNull { it.id }.maxOrNull() ?: 0L) + 1

    fun aggiungi(elementi: List<HomeScreenGridItem>, nuovo: HomeScreenGridItem): List<HomeScreenGridItem> {
        if (elementi.any { it.stessa(nuovo) }) return elementi
        return ordina(elementi + nuovo.copy(id = nuovoId(elementi)).al(Int.MAX_VALUE, 0, null))
    }

    /** Un solo widget: il nuovo prende il posto di quello che c'era. */
    fun mettiWidget(elementi: List<HomeScreenGridItem>, nuovo: HomeScreenGridItem?) =
        elementi.filter { it.type != ITEM_TYPE_WIDGET } + listOfNotNull(nuovo?.copy(id = nuovoId(elementi)))

    /** Una cartella tolta porta via quello che contiene. */
    fun togli(elementi: List<HomeScreenGridItem>, id: Long) = ordina(elementi.filter { it.id != id && it.parentId != id })

    fun togliApp(elementi: List<HomeScreenGridItem>, pacchetti: Set<String>) =
        ordina(elementi.filter { it.type == ITEM_TYPE_FOLDER || it.packageName !in pacchetti })

    fun rinomina(elementi: List<HomeScreenGridItem>, id: Long, nome: String) =
        elementi.map { if (it.id == id) it.copy(title = nome) else it }

    /** [id] sono le voci della Home nell'ordine voluto. */
    fun riordina(elementi: List<HomeScreenGridItem>, id: List<Long>) = ordina(
        elementi.map { e ->
            val posto = id.indexOf(e.id)
            if (e.parentId == null && posto >= 0) e.copy(top = posto) else e
        }
    )

    /** La cartella nasce al posto dell'app. */
    fun nuovaCartella(elementi: List<HomeScreenGridItem>, id: Long, nome: String): List<HomeScreenGridItem> {
        val fuori = togliDallaCartella(elementi, id)
        val e = fuori.firstOrNull { it.id == id } ?: return elementi
        val cartella = HomeScreenGridItem().apply {
            this.id = nuovoId(elementi)
            title = nome
            type = ITEM_TYPE_FOLDER
        }.al(e.top, 0, null)
        return ordina(fuori.map { if (it.id == id) it.al(0, 0, cartella.id) else it } + cartella)
    }

    /**
     * Una cartella con più app in un colpo. Senza [id] nasce al posto della prima app scelta che era nella
     * Home, o in fondo. Con [id] cambia quella: chi esce torna nell'elenco subito sotto, chi entra va in
     * fondo, le scorciatoie restano. Un'app presa da un'altra cartella la lascia.
     */
    fun cartella(elementi: List<HomeScreenGridItem>, id: Long?, nome: String, app: List<App>): List<HomeScreenGridItem> {
        if (app.isEmpty()) return elementi
        val voci = voci(elementi)
        val vecchia = voci.firstOrNull { it.id == id && it.cartella }
        if (id != null && vecchia == null) return elementi
        var libero = nuovoId(elementi)
        val scelte = app.map { cerca(elementi, it) ?: icona(it).copy(id = libero++) }
        fun scelta(e: HomeScreenGridItem) = scelte.any { it.id == e.id }
        val restano = vecchia?.dentro.orEmpty().filter { it.type != ITEM_TYPE_ICON || scelta(it) }
        val dentro = restano + scelte.filter { s -> restano.none { it.id == s.id } }
        val testa = vecchia?.elemento?.copy(title = nome) ?: HomeScreenGridItem().apply {
            this.id = libero
            title = nome
            type = ITEM_TYPE_FOLDER
        }
        val nuova = Voce(testa, dentro)
        var messa = vecchia != null
        val dopo = voci.flatMap { v ->
            when {
                v.id == vecchia?.id -> listOf(nuova) + v.dentro.filter { it !in dentro }.map { Voce(it) }
                v.cartella -> listOf(v.copy(dentro = v.dentro.filterNot(::scelta)))
                !scelta(v.elemento) -> listOf(v)
                messa -> emptyList()
                else -> listOf(nuova).also { messa = true }
            }
        }
        return ordina(scrivi(if (messa) dopo else dopo + nuova) + listOfNotNull(widget(elementi)))
    }

    /** Vero se [app] stanno tutte nella stessa cartella. */
    fun insieme(elementi: List<HomeScreenGridItem>, app: List<App>): Boolean {
        val dove = app.map { cerca(elementi, it)?.parentId }
        return dove.isNotEmpty() && dove.first() != null && dove.distinct().size == 1
    }

    fun mettiInCartella(elementi: List<HomeScreenGridItem>, id: Long, cartella: Long) =
        ordina(elementi.map { if (it.id == id) it.al(0, Int.MAX_VALUE, cartella) else it })

    /** L'app torna nell'elenco, subito sotto la cartella dov'era. */
    fun togliDallaCartella(elementi: List<HomeScreenGridItem>, id: Long): List<HomeScreenGridItem> {
        val cartella = elementi.firstOrNull { it.id == id }?.parentId ?: return elementi
        return disponi(elementi, cartella) { v ->
            listOf(v.copy(dentro = v.dentro.filter { it.id != id }), Voce(v.dentro.first { it.id == id }))
        }
    }

    /** Le app della cartella tornano nell'elenco al suo posto. */
    fun sciogli(elementi: List<HomeScreenGridItem>, cartella: Long) =
        disponi(elementi, cartella) { v -> v.dentro.map { Voce(it) } }

    private fun disponi(elementi: List<HomeScreenGridItem>, id: Long, f: (Voce) -> List<Voce>): List<HomeScreenGridItem> {
        val voci = voci(elementi).flatMap { if (it.id == id) f(it) else listOf(it) }
        return ordina(scrivi(voci) + listOfNotNull(widget(elementi)))
    }
}
