package it.ortix.launcher.home

import android.content.Context
import org.fossify.home.R
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.models.HomeScreenGridItem

/** Una cartella che il launcher propone: [cartella] è quella con lo stesso nome che c'è già, se c'è. */
data class Proposta(val categoria: Categoria, val nome: String, val app: List<App>, val cartella: Long?)

/** Le cartelle da proporre. Tutto qui è puro e si prova senza telefono: niente rete, niente scritture. */
object Suggerite {
    /**
     * Si guardano solo le app che non stanno già in una cartella: quelle messe a posto dalla persona
     * non si toccano. [scartate]: i nomi delle categorie che non vuole più vedersi proporre.
     */
    fun proposte(
        elementi: List<HomeScreenGridItem>,
        app: List<App>,
        categoria: (App) -> Categoria?,
        nome: (Categoria) -> String,
        scartate: Set<String>,
    ): List<Proposta> {
        val libere = app.filter { Disposizione.cerca(elementi, it)?.parentId == null }
        val cartelle = Disposizione.voci(elementi).filter { it.cartella }
        return Categorie.consigli(libere, categoria) { false }.filter { it.categoria.name !in scartate }.map { c ->
            val suo = nome(c.categoria)
            Proposta(c.categoria, suo, c.app, cartelle.firstOrNull { it.elemento.title.trim().equals(suo, ignoreCase = true) }?.id)
        }
    }

    /** Le app che una cartella ha già, come le vuole [Disposizione.cartella]. */
    fun dentro(elementi: List<HomeScreenGridItem>, cartella: Long): List<App> =
        elementi.filter { it.parentId == cartella && it.type == ITEM_TYPE_ICON }.map { App(it.packageName, it.activityName, it.title) }

    /** [app] entrano nella cartella [id] accanto a quelle che ha già: nessuna esce. */
    fun aggiungi(elementi: List<HomeScreenGridItem>, id: Long, app: List<App>): List<HomeScreenGridItem> {
        val cartella = elementi.firstOrNull { it.id == id } ?: return elementi
        val gia = dentro(elementi, id)
        val nuove = app.filter { a -> gia.none { it.chiave == a.chiave } }
        if (nuove.isEmpty()) return elementi
        return Disposizione.cartella(elementi, id, cartella.title, gia + nuove)
    }
}

fun Context.nomeCartella(c: Categoria): String = getString(
    when (c) {
        Categoria.ORTIX -> R.string.cartella_ortix
        Categoria.SOCIAL -> R.string.cartella_social
        Categoria.GIOCHI -> R.string.cartella_giochi
        Categoria.MUSICA -> R.string.cartella_musica
        Categoria.FOTO -> R.string.cartella_foto
        Categoria.NOTIZIE -> R.string.cartella_notizie
        Categoria.MAPPE -> R.string.cartella_mappe
        Categoria.LAVORO -> R.string.cartella_lavoro
        Categoria.SOLDI -> R.string.cartella_soldi
        Categoria.LIBRI -> R.string.cartella_libri
    }
)

/** Le proposte di adesso, o niente finché app e preferiti non sono stati letti. */
fun Context.proposteCartelle(scartate: Set<String>): List<Proposta>? {
    val elementi = Preferiti.elementi ?: return null
    val presenti = AppInstallate.presenti ?: return null
    return Suggerite.proposte(elementi, presenti.app, { presenti.categorie[it.chiave] }, ::nomeCartella, scartate)
}
