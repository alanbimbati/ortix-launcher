# Prove di Ortix Launcher 0.3.0

26 dicembre 2026, emulatore Android 15 AOSP senza Google, 1080×2340, navigazione a gesti, 102 app finte oltre a quelle di Android. **Non provato su un telefono vero.**

APK: `consegna/OrtixLauncher-0.3.0.apk` (non nel commit), versionCode 3, SHA-256
`a46cf712016b820640797be16ed85be4098bb4d7fca7e7d1ffc60cf719681b90`.

## Automatiche
38 su 38 (`strumenti/compila.sh`): notifiche, copia della disposizione, passaggio dalla griglia, cartelle, alfabeto, ricerca, icone, eventi, catalogo Ortix. `OrtixTest` fallisce se un pulsante «Scarica» o «Scarica tutte» porta a un indirizzo vuoto o scritto male.

## Sull'APK finale

| Prova | Esito |
| --- | --- |
| Prima installazione, scelta dei preferiti, richiesta del calendario | Bene |
| Aggiornamento dalla 0.2.0 con un tema scelto dall'utente | Il tema resta |
| Sfondo scuro, medio e quasi bianco | Testo chiaro o scuro secondo la foto; il velo cresce solo sugli sfondi medi |
| Tema chiaro e scuro, orizzontale, senza nomi | Bene |
| Musica con copertina, pausa dalla Home; evento «tra 26 min · +1» | Bene |
| Doppio tocco | Apre App Ortix, 3 volte su 3 |
| Dimensione delle icone dalle impostazioni, carattere da un file TTF | Bene |
| Salva la disposizione, togli un preferito, ripristina | Il preferito torna |
| Notifiche raccolte, con il numero nel menu | Bene |
| Widget del calendario | Bene |

## Sulla versione subito prima
Da questa l'APK finale cambia solo nella densità del velo sullo sfondo, e in piccole correzioni di aspetto.

| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.2.0 con cinque preferiti e una cartella | Restano tutti, nello stesso ordine; si vede subito il nuovo aspetto |
| «Scarica tutte» | Gli 8 indirizzi arrivano al browser, nell'ordine. Browser finto: nessun file scaricato davvero |
| Carta di un'app e di una cartella, menu, ricerca | Bene |
| Ritorno da un'app dopo 1 e dopo 4 secondi | Elenco dov'era; Home |
| Alfabeto a sinistra e nascosto, icone originali, sfondo più coperto, orologio a metà | Bene |
| Caratteri al doppio, inglese | Bene |

## Fluidità e memoria
Emulatore con la scheda grafica del computer, 60 Hz. **Su un telefono i numeri saranno diversi.** Il dito scorre tutto l'alfabeto in giù e in su in 5 secondi.

| | Fotogrammi | Lenti | 99 su 100 entro |
| --- | --- | --- | --- |
| Primo passaggio dopo l'installazione (versione subito prima) | 297 | 5 | 73 ms |
| APK finale, primo giro | 303 | 2 | 31 ms |
| APK finale, secondo giro | 303 | 1 | 17 ms |

Memoria (PSS): circa 48 MB dopo aver scorso tutto l'alfabeto.

## Difetti trovati e corretti
- Una carta che si stava chiudendo riceveva ancora i tocchi, e poteva aprire un'app per sbaglio.
- Su sfondi di media luminosità il testo bianco si leggeva poco.
- Le righe dell'elenco passavano sotto la barra di stato; nella griglia le lettere non erano in fila con le icone.

## Da guardare su un telefono vero
- La vibrazione dell'alfabeto e il gesto Indietro sullo stesso bordo.
- TalkBack acceso: nomi e descrizioni sono stati letti con uiautomator, i suoi gesti no.
- «Scarica tutte» con Chrome, Firefox e Brave: alcuni chiedono il permesso per più file.
- Scorciatoie delle app nella carta, lettori di musica, calendari, app di messaggi e pacchetti di icone veri.
- Trascinamento dei preferiti, blocco dello schermo con un gesto, collegamenti aggiunti da altre app.
