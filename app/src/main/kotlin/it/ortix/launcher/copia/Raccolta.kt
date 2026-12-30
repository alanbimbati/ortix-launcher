package it.ortix.launcher.copia

import java.security.MessageDigest

/** Una cartella dove stanno le copie: quella di Ortix, o una finta nelle prove. */
interface Deposito {
    /** I nomi dei file, senza le sottocartelle. */
    fun nomi(): List<String>
    fun leggi(nome: String): String?
    fun scrivi(nome: String, testo: String): Boolean
}

class CopiaTrovata(val nome: String, val contenuto: Contenuto) {
    /** Cambia quando l'altro telefono la riscrive: serve a sapere se è già stata vista. */
    val chiave get() = "$nome@${contenuto.salvata}"
}

enum class Esito { INVARIATA, SCRITTA, FALLITA }

/** Le copie nella cartella condivisa: una per telefono, e nessuna tocca quelle degli altri. */
object Raccolta {
    private const val PREFISSO = "ortix-launcher"

    fun nomeFile(modello: String, sigla: String): String {
        val pulito = modello.map { if (it.isLetterOrDigit() && it.code < 128) it else '-' }.joinToString("")
            .replace(Regex("-+"), "-").trim('-').take(30)
        return listOf(PREFISSO, pulito, sigla).filter { it.isNotEmpty() }.joinToString("-") + ".json"
    }

    fun sigla(caso: () -> Int): String = (1..4).map { 'a' + (caso() and 0x7fffffff) % 26 }.joinToString("")

    /** Uguale finché la disposizione è uguale: l'ora della copia non conta. */
    fun impronta(c: Contenuto): String = MessageDigest.getInstance("SHA-256")
        .digest(Copia.scrivi(c.copy(salvata = 0)).toByteArray()).joinToString("") { "%02x".format(it) }

    /** I file che possono essere copie; quelli in conflitto e quelli nascosti restano dove sono, non letti. */
    fun candidato(nome: String) = nome.endsWith(".json", ignoreCase = true) && !nome.startsWith(".") && ".sync-conflict" !in nome

    /** Scrive solo se serve, e conta come scritta solo la copia che riletta è uguale. */
    fun salva(d: Deposito, nome: String, c: Contenuto, ultima: String, comunque: Boolean = false): Esito = try {
        if (!comunque && impronta(c) == ultima && nome in d.nomi()) Esito.INVARIATA else {
            val testo = Copia.scrivi(c)
            if (d.scrivi(nome, testo) && d.leggi(nome) == testo) Esito.SCRITTA else Esito.FALLITA
        }
    } catch (_: Exception) {
        Esito.FALLITA
    }

    /** Le copie valide degli altri, dalla più recente. Tutto il resto si ignora. */
    fun altre(d: Deposito, mia: String): List<CopiaTrovata> = try {
        d.nomi().filter { candidato(it) && it != mia }.mapNotNull { nome ->
            try {
                d.leggi(nome)?.let { CopiaTrovata(nome, Copia.leggi(it)) }
            } catch (_: Exception) {
                null
            }
        }.sortedByDescending { it.contenuto.salvata }
    } catch (_: Exception) {
        emptyList()
    }
}
