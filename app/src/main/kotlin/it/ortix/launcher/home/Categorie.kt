package it.ortix.launcher.home

import it.ortix.launcher.app.CatalogoOrtix

/** Le cartelle che si possono consigliare, nell'ordine in cui si mostrano. */
enum class Categoria { ORTIX, SOCIAL, GIOCHI, MUSICA, FOTO, NOTIZIE, MAPPE, LAVORO, SOLDI, LIBRI }

data class Consiglio(val categoria: Categoria, val app: List<App>)

/** A quale cartella consigliare un'app. Tutto qui è puro e si prova senza telefono. */
object Categorie {
    /** I numeri di `ApplicationInfo.category`, scritti qui per non dipendere da Android. */
    private val DI_ANDROID = mapOf(
        0 to Categoria.GIOCHI, 1 to Categoria.MUSICA, 2 to Categoria.MUSICA, 3 to Categoria.FOTO, 4 to Categoria.SOCIAL,
        5 to Categoria.NOTIZIE, 6 to Categoria.MAPPE, 7 to Categoria.LAVORO,
    )

    /** I generi di [it.ortix.launcher.app.Generi]; il telefono resta fuori: sta bene da solo nella Home. */
    private val DEI_GENERI = mapOf(
        "musica" to Categoria.MUSICA, "foto" to Categoria.FOTO, "libri" to Categoria.LIBRI, "soldi" to Categoria.SOLDI,
        "calendario" to Categoria.LAVORO, "note" to Categoria.LAVORO, "file" to Categoria.LAVORO,
    )

    /** Poche app diffuse che spesso non dichiarano niente. Si allarga quando serve. */
    val NOTE = mapOf(
        Categoria.SOCIAL to listOf(
            "org.telegram.messenger", "org.telegram.messenger.web", "com.whatsapp", "com.whatsapp.w4b", "org.thoughtcrime.securesms",
            "im.vector.app", "com.instagram.android", "com.facebook.katana", "com.facebook.orca", "com.facebook.lite",
            "com.twitter.android", "com.zhiliaoapp.musically", "org.joinmastodon.android", "com.vitorpamplona.amethyst",
            "com.discord", "com.reddit.frontpage", "com.linkedin.android", "com.snapchat.android",
        ),
        Categoria.MUSICA to listOf("com.google.android.youtube", "org.schabi.newpipe", "com.netflix.mediaclient", "org.videolan.vlc"),
        Categoria.MAPPE to listOf("com.google.android.apps.maps", "net.osmand", "net.osmand.plus", "app.organicmaps", "com.waze"),
    ).flatMap { (c, app) -> app.map { it to c } }.toMap()

    /**
     * [ortix]: i pacchetti del catalogo. [android]: la categoria dichiarata, -1 se manca.
     * [generi]: per ogni genere i pacchetti presenti.
     */
    fun di(app: App, ortix: Set<String>, android: Int, generi: Map<String, List<String>>): Categoria? = when {
        app.pacchetto in ortix || CatalogoOrtix.eOrtix(app.intero) -> Categoria.ORTIX
        else -> NOTE[app.pacchetto] ?: DI_ANDROID[android]
            ?: DEI_GENERI.entries.firstOrNull { (genere, _) -> app.pacchetto in generi[genere].orEmpty() }?.value
    }

    /**
     * Ortix anche con un'app sola, le altre da due in su. [insieme] dice se quelle app stanno già
     * tutte nella stessa cartella: in quel caso non c'è niente da consigliare.
     */
    fun consigli(app: List<App>, categoria: (App) -> Categoria?, insieme: (List<App>) -> Boolean): List<Consiglio> =
        app.mapNotNull { a -> categoria(a)?.let { it to a } }.groupBy({ it.first }, { it.second })
            .filter { (c, sue) -> (c == Categoria.ORTIX || sue.size >= MINIMO) && !insieme(sue) }
            .map { (c, sue) -> Consiglio(c, sue) }.sortedBy { it.categoria }

    /** La categoria che hanno tutte, per proporre il nome di una cartella; con una sola app non si indovina. */
    fun comune(categorie: List<Categoria?>): Categoria? =
        categorie.distinct().singleOrNull()?.takeIf { categorie.size >= MINIMO || it == Categoria.ORTIX }

    private const val MINIMO = 2
}
