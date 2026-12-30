# Prove di Ortix Launcher 0.4.0

27 dicembre 2026, emulatore Android 15 AOSP senza Google, 1080×2340, 102 app finte oltre a quelle di Android. **Non provato su un telefono vero.**

APK: `consegna/OrtixLauncher-0.4.0.apk` (non nel commit), versionCode 4, SHA-256
`486f11dd34602447ecc1e9464990bea589686db86947e5398bd687cc704208af`.

## Automatiche
42 su 42 (`strumenti/compila.sh`). Nuovi: ogni app dell'elenco Ortix ha «Ortix» nel nome; ogni sfondo ha i suoi due file e nessun file avanza; la raccolta sta sotto 8 MB; la pianta ha l'altezza giusta in piedi e in orizzontale.

## Sull'APK finale

| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.3.0 | Preferiti conservati, nello stesso ordine; compare la proposta degli sfondi |
| Anteprima, scorrendo tutti e 17 avanti e indietro | Bene, nessuna chiusura improvvisa |
| Ramo Ortix in Home e blocco; Ramo Ortix, Primo germoglio e Pieno giorno nella Home | Bene, con l'avviso prima di sostituire |
| Onda dell'alfabeto su Ramo Ortix, notifica di un'app | Si leggono |
| Caratteri al doppio con musica, su uno sfondo scuro e uno chiaro | Si leggono: un velo copre tutta la Home |
| Memoria (PSS) | Circa 92 MB subito dopo l'anteprima, 41 MB dopo la pulizia di Android |

Alfabeto percorso in giù e in su, con Ramo Ortix: 3 fotogrammi lenti su 305 al primo giro, 0 su 306 al secondo; 99 su 100 entro 31 ms. L'emulatore usa la scheda grafica del computer: **su un telefono i numeri saranno diversi.**

## Sulle versioni subito prima
Rispetto a queste l'APK finale cambia nel velo con i caratteri grandi, nelle miniature e in un testo; con quelle della prima parte della giornata anche nei sette rami aggiunti e nei margini con l'alfabeto a sinistra.

| Prova | Esito |
| --- | --- |
| Prima installazione, in inglese | Bene |
| Gli altri quattro rami Ortix nella Home, onda su Filo su carta | Bene |
| Alfabeto a sinistra con musica, tema scuro, orizzontale, pagina App Ortix | Bene |
| Solo Home, solo blocco | L'altro sfondo resta com'era. Circa mezzo secondo per metterli tutti e due |
| Anteprima confrontata con lo sfondo messo | Coincidono: differenza media sotto 0,5 su 255 |
| Tablet 1600×2560, in piedi e in orizzontale | Bene |
| Sfondo cambiato da un'altra app | Riconosciuto: tornano i margini e il velo normali |
| Musica ed evento insieme | Bene |

## Contrasto
Calcolato da `strumenti/sfondi/misura.py` sull'immagine a 1080×2340, com'è e ingrandita come fa Android, contro la media di ciò che sta dietro ogni lettera. Vale il punto peggiore; l'ombra dei testi non è contata. L'obiettivo è 4,5.

| Sfondo | Orologio | Nomi | Notifiche | Alfabeto | Onda |
| --- | --- | --- | --- | --- | --- |
| Ramo Ortix | 8,1 | 8,1 | 8,1 | 4,7 | 5,3 |
| Primo germoglio | 5,3 | 5,4 | 5,4 | 4,6 | 5,5 |
| Piste | 12,6 | 12,1 | 12,1 | 5,4 | 4,7 |
| Filo di luce | 14,5 | 13,6 | 13,6 | 6,7 | 9,4 |
| Intreccio | 15,2 | 6,2 | 6,3 | 5,8 | 5,6 |
| Pieno giorno | 13,7 | 10,5 | 10,6 | 5,4 | 9,6 |
| Filo su carta | 14,4 | 13,6 | 13,7 | 8,9 | 10,7 |
| Passiflora | 8,0 | 7,7 | 7,7 | 4,7 | 8,3 |
| Edera | 8,3 | 8,7 | 8,7 | 4,6 | 7,9 |
| Glicine | 11,8 | 7,9 | 8,0 | 4,7 | 8,5 |
| Monstera | 7,2 | 7,5 | 7,0 | 7,1 | 10,5 |
| Felce | 6,9 | 5,4 | 5,4 | 4,7 | 9,6 |
| Gelsomino | 11,2 | 7,2 | 7,3 | 4,6 | 7,5 |
| Vite | 7,9 | 5,0 | 4,9 | 5,0 | 8,1 |
| Circuito | 11,9 | 6,6 | 6,1 | 4,8 | 6,3 |
| Campanule | 10,5 | 7,1 | 7,2 | 4,8 | 6,8 |
| Fino al cielo | 10,3 | 4,5 | 4,6 | 4,7 | 5,3 |

La misura è una media: un puntino bianco del disegno può capitare accanto a una lettera chiara. Non vale per i caratteri oltre 1,3 volte, dove interviene il velo.

## Difetti trovati e corretti
- Le miniature a volte restavano vuote.
- L'anteprima era un po' meno larga dello sfondo vero, perché Android lo ingrandisce del 10%.
- Il pannello degli sfondi copriva la domanda «Dove vuoi usarlo?».
- Con l'alfabeto a sinistra si tagliavano nomi e pulsante del brano successivo.
- Con i caratteri al doppio i testi finivano sulle foglie chiare.

## Da guardare su un telefono vero
- Sfondi: ritaglio, ingrandimento e schermata di blocco cambiano da un produttore all'altro.
- TalkBack acceso: nomi e descrizioni («Ramo Ortix, sfondo 1 di 17») sono stati letti con uiautomator, i suoi gesti no.
- Vibrazione dell'alfabeto e gesto Indietro sullo stesso bordo.
- «Scarica tutte», scorciatoie, lettori di musica, calendari e app di messaggi veri.

Le altre funzioni sono state provate sulla 0.3.0 (vedi la storia di questo file) e non sono cambiate.

## 0.8.0: lo scorrimento a sinistra apre il Feeder (30/12/2026)
APK release firmato, 60 prove automatiche passate. Provato sul telefono di Alan (Android 16,
Libreria 1.0.16 con il suo server, aggiornando sopra la 0.7.0) e su emulatore Android 15 in italiano.

| Prova | Dove | Esito |
|---|---|---|
| Aggiornamento sopra la 0.7.0: preferiti e impostazioni restano | telefono | sì |
| Trascinamento lento: il foglio segue il dito, la Home si sposta appena | telefono, emulatore | sì ([schermata](schermate/feeder-foglio.png)) |
| Rilascio prima di un terzo: il foglio torna fuori, non si apre nulla | telefono, emulatore | sì |
| Rilascio oltre un terzo: si apre il Feeder (lo scatto veloce è provato in emulatore con la scheda) | telefono | sì, 3 volte su 3 |
| «Indietro» dal Feeder riporta alla Home, senza foglio | telefono | 2 volte su 3: la prima volta la Libreria ha risposto «Premi due volte indietro…» (vedi feeder.md) |
| Scorrimento da una riga di preferito: resta la carta dell'app | telefono, emulatore | sì |
| Libreria assente: scheda con «Installa», «Spegni questo gesto», «Chiudi» | emulatore | sì ([schermata](schermate/feeder-scheda-manca.png)) |
| La scheda si chiude con «Chiudi», «indietro» e trascinando a destra | emulatore | sì |
| «Installa Ortix Libreria» affida al browser l'indirizzo del catalogo | emulatore | sì (l'intent parte; il file non è stato scaricato) |
| «Spegni questo gesto»: poi lo scorrimento non fa nulla; da Gesti si riaccende | emulatore | sì ([schermata](schermate/feeder-gesti.png)) |
| Libreria installata ma senza server: si apre la scelta del server | emulatore | sì; «indietro» lì non torna al Launcher (Libreria) |
| Feeder da un altro gesto (tasto Home dalla Home) | emulatore | sì |
| Pagina del filtro, «Nuova cartella», scorrimento in su | emulatore | aprono come prima |
| Arresti anomali nel registro | telefono, emulatore | nessuno |

### Filtro fermo dopo un aggiornamento, sul telefono
Appena installata la 0.8.0 la Home diceva «Il filtro delle notifiche è fermo». Nel registro del
telefono: il sistema del produttore (`AppBootManager`) ha rifiutato l'avvio del servizio
(`Result[false]`, poi «Unable to bind notification listener service»), e la riconnessione della 0.7.0
(`requestRebind` da solo) non faceva riprovare Android. Con la correzione (dopo 3 secondi
`requestUnbind` + `requestRebind`, Android 14+) alla prova successiva: rifiuto alle 15:31:13, avvio
accettato alle 15:31:17, servizio collegato. Spegnere e riaccendere il componente, provato prima,
in emulatore toglie il servizio dai collegati e non lo rimette: scartato.

### Non provato
- Animazione vista da una persona: le schermate a metà corsa dicono che il foglio segue il dito, non quanto è fluido.
- Feeder dentro la Libreria in emulatore (serve un server): fatto solo sul telefono.
- TalkBack, inglese sullo schermo, schermo in orizzontale, Android 8–14.
- Durante le prove sul telefono è arrivata una chiamata vera: uno scorrimento di prova è finito
  sull'avviso della chiamata (né risposta né rifiuto) e le prove sul telefono si sono fermate lì.

## 0.9.0: gesto del Feeder a scelta, selezione, cartelle suggerite, nomi (30/12/2026)
Automatiche: 68 su 68 (`NomiTest` nuovo: nomi con e senza «Ortix», ricerca, proposte, aggiunta a una
cartella, nome proposto; `FeederTest` con i due versi e il passaggio a destra).

Sul telefono di prova (Android 16), installando sopra la 0.8.0 che aveva il gesto a sinistra:

| Prova | Esito |
| --- | --- |
| Aggiornamento sopra la 0.8.0 | Riuscito; preferiti e ordine come prima |
| Passaggio a destra | Gesti mostra «Feeder di Ortix Libreria: Scorri verso destra», «Scorri verso sinistra: Niente» |
| Trascinamento lungo verso destra dall'orologio | Il foglio entra da sinistra seguendo il dito; al rilascio si apre il Feeder; «indietro» riporta alla Home |
| Trascinamento corto verso destra | Il foglio torna indietro, si resta nella Home |
| Trascinamento verso sinistra | Niente, come scelto |
| Scorrimento di lato su una riga dei preferiti | Resta della riga, il Feeder non si apre |
| Tenere premuto un preferito → «Seleziona più app» | Pagina «Seleziona le app» con quell'app segnata; in basso «Crea la cartella con N app», «Aggiungi a cartella…», «Annulla» |
| Seconda app segnata, «Crea la cartella» | Nome proposto «Ortix» (due app Ortix), cambiato in «PROVA ORTIX»; cartella al posto della prima app, ritorno alla Home |
| Terza app → «Aggiungi a cartella…» → «PROVA ORTIX» | Entra nella cartella, le altre due restano |
| Rotazione dello schermo a selezione aperta | I segni restano |
| «Cartelle suggerite» | Cinque proposte; le tre app già in «PROVA ORTIX» non vengono riproposte |
| «Non propormela più», poi «Rivedi le proposte scartate» | La proposta sparisce e torna |
| «Scegli tu le app e il nome» | Selezione con le app della proposta segnate e il suo nome già scritto; «Annulla» non crea niente |
| Avviso nella Home «Vuoi un po' d'ordine?» | Compare con il numero delle proposte (lasciato lì, non toccato) |
| «Mostra “Ortix” nei nomi» spento | Home, cartella ed elenco con i nomi corti; l'app che si chiama solo «Ortix» e il nome della cartella restano; cercando «ortix» escono le app Ortix, cercando «not» esce «Note» |
| Alla fine | Interruttore di nuovo acceso, «Sciogli la cartella» su «PROVA ORTIX»: la Home è nell'ordine di prima. Nessun arresto nel registro |

Non provato: lo scatto veloce e corto verso destra (con i comandi di prova non apre: a mano va
riguardato), «Crea» su una proposta e «Aggiungi» a una cartella con lo stesso nome (avrebbero cambiato
la Home vera: coperti solo dalle prove automatiche), il verso «sinistra» scelto a mano (provato nella
0.8.0), chi aveva spento il gesto nella 0.8.0 (solo in automatico), TalkBack, inglese a schermo,
emulatore (non usato: batteria e regola del telefono vero).

Da sapere: «Lavoro e studio» sul telefono di prova raccoglie decine di app, perché molte app
dichiarano ad Android la categoria «produttività». Si può scartare o cambiare; una soglia massima è
una scelta da fare.

Schermate: [gesti](schermate/gesti-feeder-090.png), [selezione](schermate/seleziona-app.png).

Dopo queste prove la build è stata rifatta con tre cose in più: «Nuova cartella» dal menu resta aperta
dopo aver creato una cartella (com'era prima), `minSdk` 25 con i controlli di versione, le icone PNG di
riserva. Prove automatiche 68 su 68, firma e codice controllati sull'APK. Questa build finale **non** è
stata riprovata sul telefono di prova (non era più collegato) e **non** è stata provata su Android 7:
installazione, icona, Home, elenco, filtro delle notifiche e cartelle su Android 7.1 sono da fare sul
telefono con Android 7.

## 0.9.1: arresto su Android 7 (30/12/2026)
La 0.9.0 sul telefono di prova con Android 7.1.2 si arrestava a ogni apertura di Home e impostazioni:
`getPreferredActivities` per tutti i pacchetti dava una risposta oltre il limite di una chiamata al
sistema. Corretto in `Context.isDefaultLauncher` (era l'unico uso); gli altri elenchi chiesti al
sistema passano già a pezzi e fuori dal filo dell'interfaccia, ora sono anche protetti.

Automatiche: 68 su 68. Sul telefono con Android 7.1.2, profilo di prova, installata sopra la 0.9.0,
senza farla launcher predefinito e senza dare l'accesso alle notifiche:

| Prova | Esito |
| --- | --- |
| Apertura della Home | Si apre («Scegli i preferiti» al primo avvio, poi la Home); icona PNG giusta; riga «Usa come Home» presente |
| Elenco dall'alfabeto | Si apre con tutte le app |
| Tenere premuto un preferito → «Seleziona più app» → seconda app → «PROVA ORTIX» | Cartella creata nella Home |
| «Cartelle suggerite» | Propone «Ortix» (13 app; le altre categorie no, perché Android 7 non le dichiara); «Crea» la fa e la proposta sparisce |
| Cartella «Ortix» aperta con «Mostra “Ortix” nei nomi» spento | Nomi corti, icone tonde giuste |
| Impostazioni e Gesti | Si aprono; il Feeder nasce «Spento» |
| Feeder acceso a destra, scorrimento dall'orologio | Scheda «Ortix Libreria non è installata» con «Chiudi» |
| Ricerca «ortix» | Risponde |
| Registro | Nessun arresto in tutta la prova |

Alla fine i dati di prova del profilo di prova sono stati azzerati. Nel profilo di Alan (bloccato dal
suo PIN) la Home è stata solo avviata una volta dietro il blocco, senza arresti e senza tocchi, e poi
chiusa: lì non si è potuto guardare lo schermo. Non provato su Android 7: filtro delle notifiche
(serve l'accesso), launcher predefinito, widget, sfondi, aggiornamento con preferiti già scelti.
Sul telefono con Android 16 la 0.9.1 non è stata provata (non collegato).

Schermate: [Home](schermate/android7-home.png), [cartella](schermate/android7-cartella.png).

## 0.10.0: la disposizione nella cartella di Ortix (30/12/2026)

Criteri in [ortix-cartella.md](ortix-cartella.md). Solo dati finti.

**Automatiche**: 75 prove su 75 (7 nuove in `RaccoltaTest`: nome del file, campi nuovi della copia, impronta, una sola
scrittura finché niente cambia, file sparito, scrittura a metà, copie degli altri e file estranei).

**APK**: firma di rilascio, codice 12, minSdk 25, permessi identici alla 0.9.1 (confronto con `aapt2`), nel manifest
solo `<queries>` in più. `CentroOrtix.kt` ha la somma del contratto. Riferimenti ad API oltre la 25 nel codice nuovo:
solo quelli del client, già protetti dai suoi controlli di versione.

**Emulatore (Android 15, italiano) con l'Ortix di prova 0.9.1 per x86_64**

| Prova | Esito |
|---|---|
| 0.9.1 con sei preferiti e la cartella «PROVA», poi 0.10.0 sopra, senza Ortix | disposizione identica (confronto del database); pagina: «…serve l'app Ortix.» |
| Ortix installato e mai aperto | nessun arresto; «Nessuna cartella» e «Usa la cartella di Ortix» |
| «Usa» → indietro senza confermare | non cambia niente, nessuna cartella creata |
| «Usa» → «Conferma» | al ritorno «Non collegata» senza riavviare; in `Ortix/Launcher` un file solo con i nove elementi di prima |
| Home e ritorno senza cambiare niente | file non riscritto (stessa ora) |
| Un preferito in più, poi fuori dalla Home | la copia si aggiorna da sola |
| Copia finta di un altro telefono, file rotto, file vuoto, file di testo e una copia in conflitto messi nella cartella | Home invariata; in cima alle impostazioni «È arrivata la disposizione di Telefono Finto B»; la pagina mostra quella copia sola e «1 conflitto» |
| Rotazione sulla pagina | resta com'è |
| «Ripristina» → «No» | niente cambia |
| «Ripristina» → «Ripristina» | la conferma dice 5 elementi e 1 app non installata; Home sostituita; gli altri file hanno le stesse somme di prima; la copia di questo telefono si aggiorna |
| «Condividi» | si apre Ortix su «Condividi «Launcher»», cartella `Ortix/Launcher` |
| Ortix disattivato | «Ortix non risponde…» e «Apri Ortix» |
| Installazione nuova, Ortix senza cartella | in cima alle impostazioni «Tieni la disposizione in Ortix»; sparisce dopo aver visto la pagina |
| Installazione nuova con la cartella già piena | Ortix dice «C'è già: i suoi file restano.»; le copie di prima compaiono con «Ripristina», la Home resta vuota finché non si sceglie |

Nessun arresto nel registro.

**Telefono di prova con Android 7.1.2, utente di prova, Ortix 0.9.0 pubblicato, interfaccia in inglese**

- 0.9.1 con tre preferiti, poi 0.10.0 sopra: i preferiti ci sono tutti.
- Con Ortix fermo: «Ortix is not answering…» e «Open Ortix» (su questo telefono il sistema non lascia avviare Ortix
  da un'altra app); dopo averlo aperto e tornati indietro lo stato compare da solo.
- «Use» → conferma in Ortix → la copia è nella cartella, scritta con l'accesso dato da Ortix (nessun permesso ai file).
- Copia finta di un altro telefono: avviso in cima alle impostazioni, «Restore» con conferma, Home sostituita; il file
  dell'altro telefono resta identico. «Share» apre Ortix sulla cartella.
- Build finale, dopo aver cancellato i dati del launcher: la copia scritta prima dallo stesso telefono compare fra
  le copie con «Restore» (è il caso di chi reinstalla); con Ortix 0.9.0 il titolo «Not connected» non è ripetuto.
- Nessun arresto.

**Non provato**

- Due dispositivi veri collegati: gli stati «in attesa» → «in corso» → «✓ Sincronizzata», l'elenco dei dispositivi e
  «Smetti di condividere» si sono visti solo nel codice. Il conflitto contato viene da un file finto.
- Ortix 0.9.2 (non ancora consegnato): la sola ricezione e la cartella riconosciuta dal nome sull'altro telefono.
- Il telefono principale con Android 16.
