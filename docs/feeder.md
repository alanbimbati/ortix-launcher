# Scorrimento a sinistra: il Feeder di Ortix Libreria (0.8.0)

## Intento
Alan ha deciso (30/12/2026): «Lo scorrimento a sinistra apre direttamente il Feeder della Libreria».
Dalla 0.8.0 il Launcher non ha più un suo pannello con l'elenco degli articoli: lo scorrimento porta
dentro la sezione Feeder di Ortix Libreria (`dev.ortix.libreria`), che dalla 1.0.16 si apre subito.

## Come si apre il Feeder (verificato nella Libreria 1.0.16 pubblicata)
- `MainActivity` della Libreria è esportata e ha il filtro `dev.ortix.libreria.action.FEEDER`
  (categoria DEFAULT). Il Launcher manda quell'azione al solo pacchetto autentico, con
  `NEW_TASK | CLEAR_TOP | SINGLE_TOP`.
- Aperta così, la Libreria mostra l'elenco del Feeder prima di avviare la pagina, e «indietro»
  dall'elenco fa `moveTaskToBack`: si torna al Launcher. Non serve nulla di nuovo nella Libreria.
- Il Launcher apre solo la Libreria firmata con il suo certificato (controllo già presente dalla 0.6.0).

## Criteri di accettazione
1. Dalla Home, trascinando verso sinistra da un punto vuoto, un foglio entra da destra **seguendo il
   dito**; la Home si sposta appena. Rilasciando oltre un terzo dello schermo, o con uno scatto, il
   foglio completa la corsa e si apre il Feeder; rilasciando prima, torna indietro e non succede nulla.
2. Con la Libreria installata il foglio è solo il passaggio (icona e «Feeder»): non ci si ferma su
   un pannello intermedio. «Indietro» dal Feeder riporta alla Home, senza foglio.
3. Senza la Libreria (o con una vecchia, o non autentica) il foglio resta aperto e mostra una scheda
   che lo spiega, con il tasto per scaricarla dal catalogo, «Spegni questo gesto» e «Chiudi». Si chiude
   anche con «indietro» e trascinando verso destra.
4. Il gesto si spegne o si cambia da Impostazioni → Gesti («Scorri a sinistra» → «Niente»).
   Spento, lo scorrimento non fa nulla.
5. Sulle righe dei preferiti, sul widget e sulla musica lo scorrimento di lato resta loro. Con
   l'elenco delle app o una carta aperti il gesto non parte.
6. Chi usa un altro gesto per il Feeder (per esempio il doppio tocco) ottiene lo stesso foglio, animato.
7. Filtro delle notifiche e cartelle della 0.7.0 restano come sono.
8. Il Launcher resta senza rete; nessun permesso nuovo.

## 0.8.1: da che parte si scorre
Alan, provata la 0.8.0: «permetti dalle impostazioni se attivarlo e con che gesto (io preferisco
swipe a destra)».
1. Impostazioni → Gesti ha in cima la riga «Feeder di Ortix Libreria»: «Scorri verso destra»,
   «Scorri verso sinistra», «Spento».
2. Scorrendo a destra il foglio entra da sinistra, scorrendo a sinistra entra da destra; in tutti e
   due i versi segue il dito, e la scheda si chiude trascinandola indietro.
3. Chi installa da zero ha «verso destra». Chi aggiorna passa a destra una volta sola
   (`VersoFeeder.passaADestra`): se a sinistra aveva il Feeder va a destra; se l'aveva spento o dato
   ad altro, il Feeder resta spento.
4. «Scorri verso destra» è anche un gesto come gli altri: gli si può dare un'altra azione.
5. Conflitti: sulle righe dei preferiti, sul widget e sulla musica lo scorrimento di lato (in tutti e
   due i versi) resta loro, come prima; l'elenco delle app non ha gesti di lato. Con la navigazione a
   gesti di Android, il bordo sinistro dello schermo è del gesto «indietro» del sistema: lo
   scorrimento a destra va cominciato più dentro.

## Che cosa sparisce
Il pannello con le schede degli articoli (`FeederActivity`), la lettura dell'elenco dalla Libreria e
la scelta dei gruppi nel Launcher. In Libreria «Mostra nel Launcher» non serve più a questo Launcher.

## Che cosa andrebbe aggiunto nella Libreria (non l'ho toccata)
L'ingresso diretto c'è già. Restano due casi in cui «indietro» non riporta al Launcher:
1. **Elenco del Feeder non pronto** (`showFeeder` torna falso: visto una volta su quattro sul
   telefono, alla prima apertura dopo l'aggiornamento del Launcher). La Libreria mostra la pagina
   web del Feeder e «indietro» dà «Premi due volte indietro per modificare l'URL del server»; due
   pressioni aprono la scelta del server. Richiesta: se l'attività è stata aperta con
   `ACTION_FEEDER`, ricordarlo anche quando l'elenco nativo non c'è (`feederFromOutside = true`
   prima del `return false`) e in `onBackCallback`, sulla pagina `/feeder.html`, fare
   `moveTaskToBack(true)` invece del doppio «indietro».
2. **Server non ancora scelto**: l'azione apre `ServerSelectActivity` e «indietro» lì non fa nulla.
   Richiesta: se si è arrivati con `ACTION_FEEDER`, «indietro» chiude e torna a chi ha chiamato.
Facoltativo: un'animazione d'ingresso senza scorrimento proprio (il foglio è già entrato).

## Prove
Vedi `docs/prove.md`, sezione 0.8.0.
