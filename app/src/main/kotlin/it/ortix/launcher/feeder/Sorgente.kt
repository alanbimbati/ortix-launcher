package it.ortix.launcher.feeder

import kotlin.math.abs

/** Il gesto del foglio, senza Android: si prova da solo. */
object Pannello {
    /** Uno scorrimento verso sinistra: abbastanza lungo e più orizzontale che verticale. */
    fun versoSinistra(dx: Float, dy: Float, vx: Float, soglia: Float) =
        dx < -soglia && vx < 0 && -dx > 2 * abs(dy)

    /** Lo stesso allo specchio. */
    fun versoDestra(dx: Float, dy: Float, vx: Float, soglia: Float) = versoSinistra(-dx, dy, -vx, soglia)

    /**
     * Il dito ha cominciato a trascinare il foglio: oltre il gioco del tocco, più di lato che in
     * verticale. Con il foglio che entra da destra, per aprire si va a sinistra e per chiudere a
     * destra; per quello che entra da sinistra si passano [dx] e velocità cambiati di segno.
     */
    fun parte(dx: Float, dy: Float, gioco: Float, apre: Boolean) =
        abs(dx) > gioco && abs(dx) > 2 * abs(dy) && (dx < 0) == apre

    /**
     * Al rilascio, quanto del foglio è dentro ([dentro], da 0 a 1) e la velocità del dito: uno
     * scatto decide da solo, altrimenti conta se si è passato un terzo. Vero se il foglio si apre.
     */
    fun siApre(dentro: Float, vx: Float, scatto: Float) = when {
        vx < -scatto -> true
        vx > scatto -> false
        else -> dentro > 1f / 3
    }
}
