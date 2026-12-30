# La disposizione nella cartella di Ortix (0.10.0)

## Intento

Regola di Alan: ogni app ha la sua cartella predefinita in Ortix e la si può condividere con un altro dispositivo.
Per il launcher i dati sono la disposizione (preferiti, cartelle, app nascoste) e le impostazioni. Restano nella
memoria privata, dove il launcher le usa; nella cartella assegnata da Ortix (`Ortix/Launcher`, ma il percorso si legge
sempre da Ortix) va la **copia JSON** che esisteva già come copia a mano, tenuta aggiornata da sola.

La Home non si sovrascrive mai da sola: sull'altro telefono la copia arrivata si vede e si rimette con «Ripristina»,
dopo una conferma.

## Scelte

- **Un file per telefono**: `ortix-launcher-<modello>-<4 lettere>.json`. Due telefoni nella stessa cartella non si
  scrivono addosso e Syncthing non crea conflitti. Le quattro lettere sono casuali, nate alla prima copia; non sono
  un'identità di Ortix né di Syncthing.
- La copia ha due campi in più, `dispositivo` (il modello) e `salvata` (quando): chi ha una versione vecchia li
  ignora. Il formato resta il 2.
- Si scrive solo se la disposizione è cambiata dall'ultima copia riuscita, o se il file non c'è più. Dopo la scrittura
  il file si rilegge: vale solo se è uguale.
- La Home chiama Ortix solo se la cartella è già stata usata una volta e c'è qualcosa di nuovo da scrivere: non lo
  sveglia a ogni uscita.
- Nella cartella si leggono solo i file `.json` che sono copie valide; il resto (file di altri, copie in conflitto,
  file a metà) si ignora senza toccarlo. Niente viene cancellato.
- Nessun permesso nuovo: si scrive con l'accesso che dà Ortix. Nel manifest solo `<queries>` per `it.ortix.file`.
- La copia a mano su file («Salva la disposizione in un file», «Ripristina da un file») resta com'è.
- Il client `it/ortix/centro/CentroOrtix.kt` è copiato senza modifiche (somma nel contratto).

## Che cosa si vede

Impostazioni → «Sincronizzazione» (pagina nuova), con i testi del contratto 2:

- senza Ortix: «Per tenere questi dati uguali sui tuoi dispositivi serve l'app Ortix.»;
- Ortix che non risponde: il suo testo e «Apri Ortix»;
- nessuna cartella: «Nessuna cartella» e «Usa la cartella di Ortix»;
- cartella assegnata: titolo dello stato, spiegazione di Ortix, percorso, quando è stata scritta la copia di questo
  telefono, «Salva adesso», «Condividi», «Smetti di condividere» (solo se condivisa), dispositivi, conflitti,
  «Non è una copia di sicurezza…»;
- «Copie nella cartella»: una riga per ogni copia di un altro telefono, con «Ripristina».

In cima alle Impostazioni, finché serve: «Tieni la disposizione in Ortix» (Ortix c'è, cartella non ancora assegnata;
sparisce dopo aver aperto la pagina una volta) e «È arrivata la disposizione di <modello>» (copia di un altro telefono
mai vista).

## Criteri di accettazione

1. Senza Ortix il launcher va come prima; la pagina dice che serve Ortix; nessun arresto.
2. Ortix installato che non risponde: testo del contratto e «Apri Ortix»; nessun arresto.
3. «Usa la cartella di Ortix» → conferma in Ortix → al ritorno lo stato si aggiorna da solo e nella cartella compare
   la copia di questo telefono, uguale alla disposizione. Annullando non cambia niente.
4. **Aggiornamento sopra dati esistenti**: chi aveva già preferiti, cartelle e impostazioni li ritrova tutti dopo
   l'aggiornamento e dopo la conferma; nella cartella c'è una copia sola, completa.
5. Cambiando la Home (un preferito in più, una cartella) e uscendo, la copia si aggiorna; senza cambiamenti il file
   non viene riscritto.
6. «Condividi» e «Smetti di condividere» aprono Ortix; se non si apre lo si dice, con «Apri Ortix».
7. Secondo telefono: con la cartella assegnata e la copia dell'altro dentro, la Home **non cambia**; la pagina mostra
   la copia con modello e data; «Ripristina» chiede conferma dicendo che cosa manca, poi mette la disposizione.
   La copia dell'altro telefono resta intatta, e questo telefono scrive la sua.
8. File estranei, vuoti o rotti nella cartella: ignorati, nessun arresto, niente cancellato.
9. Nessuna chiamata al client sul filo principale; un solo osservatore, tolto in pausa; rotazione senza danni.
10. Android 7 (API 25): tutto il codice nuovo regge; nessun permesso nuovo nel manifest.
11. Testi in italiano e in inglese.

Fuori da questa versione: il conflitto fra il gesto del Feeder e le righe dei preferiti.
