package it.ortix.launcher.copia

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import it.ortix.centro.CentroOrtix
import it.ortix.launcher.impostazioni
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

/** La copia della disposizione nella cartella che Ortix ha assegnato al launcher. */
object CartellaOrtix {
    private const val MASSIMO = 2L * 1024 * 1024
    private val fila = Executors.newSingleThreadExecutor()

    fun installato(c: Context) = CentroOrtix.impronta(c, CentroOrtix.PACCHETTO) != null

    fun mioNome(c: Context): String {
        val i = c.impostazioni
        if (i.siglaCopia.isEmpty()) i.siglaCopia = Raccolta.sigla { Random.nextInt() }
        return Raccolta.nomeFile(Build.MODEL.orEmpty(), i.siglaCopia)
    }

    /** Null se non c'è modo di arrivare ai file: allora resta la scelta a mano della pagina. */
    fun deposito(c: Context, centro: CentroOrtix, stato: CentroOrtix.Stato): Deposito? {
        val accesso = centro.accesso(stato)
        accesso?.cartella?.let { return SuFile(it) }
        accesso?.uri?.let { return SuDocumenti(c, it) }
        val i = c.impostazioni
        if (i.cartellaScelta.isEmpty() || i.percorsoScelta != stato.percorso) return null
        val scelta = Uri.parse(i.cartellaScelta)
        return if (c.contentResolver.persistedUriPermissions.any { it.uri == scelta && it.isWritePermission }) SuDocumenti(c, scelta) else null
    }

    /** Parla con Ortix e con i file: mai dal filo dell'interfaccia. */
    @Synchronized
    fun salva(c: Context, comunque: Boolean = false, dove: Deposito? = null): Esito {
        val d = dove ?: CentroOrtix(c).let { centro ->
            val stato = centro.stato()
            if (!stato.disponibile || !stato.assegnata) return Esito.FALLITA
            deposito(c, centro, stato)
        } ?: return Esito.FALLITA
        val i = c.impostazioni
        val adesso = System.currentTimeMillis()
        val contenuto = Trasferimento.contenuto(c).copy(dispositivo = Build.MODEL.orEmpty(), salvata = adesso)
        return Raccolta.salva(d, mioNome(c), contenuto, i.improntaCopia, comunque).also {
            if (it == Esito.SCRITTA) {
                i.improntaCopia = Raccolta.impronta(contenuto)
                i.copiaIl = adesso
            }
        }
    }

    /** Uscendo dalla Home: Ortix si chiama solo se la cartella è in uso e c'è qualcosa di nuovo da scrivere. */
    fun dopoLaHome(contesto: Context) {
        val c = contesto.applicationContext
        if (!c.impostazioni.cartellaUsata) return
        fila.execute {
            runCatching {
                val adesso = Trasferimento.contenuto(c).copy(dispositivo = Build.MODEL.orEmpty())
                if (Raccolta.impronta(adesso) != c.impostazioni.improntaCopia) salva(c)
            }
        }
    }

    /** Che cosa dire in cima alle impostazioni. */
    sealed class Avviso {
        object Niente : Avviso()
        object Proponi : Avviso()
        class Arrivata(val dispositivo: String) : Avviso()
    }

    fun avviso(c: Context): Avviso = runCatching {
        if (!installato(c)) return Avviso.Niente
        val centro = CentroOrtix(c)
        val stato = centro.stato()
        val i = c.impostazioni
        when {
            !stato.disponibile -> Avviso.Niente
            !stato.assegnata -> if (i.sincronizzazioneVista) Avviso.Niente else Avviso.Proponi
            else -> {
                val d = deposito(c, centro, stato) ?: return Avviso.Niente
                val viste = i.copieViste
                Raccolta.altre(d, mioNome(c)).firstOrNull { it.chiave !in viste }
                    ?.let { Avviso.Arrivata(it.contenuto.dispositivo) } ?: Avviso.Niente
            }
        }
    }.getOrDefault(Avviso.Niente)

    private class SuFile(private val cartella: File) : Deposito {
        override fun nomi() = cartella.listFiles().orEmpty().filter { it.isFile }.map { it.name }
        override fun leggi(nome: String) = File(cartella, nome).takeIf { it.isFile && it.length() <= MASSIMO }?.readText()
        override fun scrivi(nome: String, testo: String): Boolean {
            File(cartella, nome).writeText(testo)
            return true
        }
    }

    /** La cartella come la dà Ortix: un albero di documenti, senza permessi sui file. */
    private class SuDocumenti(c: Context, private val albero: Uri) : Deposito {
        private val r = c.contentResolver
        private val radice = DocumentsContract.getTreeDocumentId(albero)

        private class Voce(val id: String, val nome: String, val cartella: Boolean, val peso: Long)

        private fun voci(): List<Voce> {
            val figli = DocumentsContract.buildChildDocumentsUriUsingTree(albero, radice)
            val colonne = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE)
            val trovate = mutableListOf<Voce>()
            r.query(figli, colonne, null, null, null)?.use { q ->
                while (q.moveToNext()) trovate += Voce(
                    q.getString(0), q.getString(1).orEmpty(), q.getString(2) == Document.MIME_TYPE_DIR, if (q.isNull(3)) 0 else q.getLong(3)
                )
            }
            return trovate
        }

        private fun documento(nome: String) = voci().firstOrNull { it.nome == nome && !it.cartella }

        override fun nomi() = voci().filter { !it.cartella }.map { it.nome }

        override fun leggi(nome: String): String? {
            val v = documento(nome)?.takeIf { it.peso <= MASSIMO } ?: return null
            return r.openInputStream(DocumentsContract.buildDocumentUriUsingTree(albero, v.id))?.use { it.readBytes().decodeToString() }
        }

        override fun scrivi(nome: String, testo: String): Boolean {
            val uri = documento(nome)?.let { DocumentsContract.buildDocumentUriUsingTree(albero, it.id) }
                ?: DocumentsContract.createDocument(r, DocumentsContract.buildDocumentUriUsingTree(albero, radice), "application/json", nome)
                ?: return false
            val uscita = try {
                r.openOutputStream(uri, "wt")
            } catch (_: Exception) {
                r.openOutputStream(uri, "w")
            } ?: return false
            uscita.use { it.write(testo.toByteArray()) }
            return true
        }
    }
}
