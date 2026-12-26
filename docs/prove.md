# Prove di Ortix Launcher 0.2.0

26 dicembre 2026, emulatore Android 15 AOSP senza Google, 1080×2340, navigazione a gesti, 129 app finte. **Non provato su un telefono vero.**

APK: `consegna/OrtixLauncher-0.2.0.apk` (non nel commit), 4.422.555 byte, versionCode 2.
SHA-256 `09504745695d8801d0b6b34dcc80a862e460e84390ef11f86ab91df0b7e20920`.

## Automatiche
33 su 33 (`strumenti/compila.sh`): regole delle notifiche, riassunto, copia della disposizione, passaggio dalla griglia, cartelle, alfabeto, ricerca, pacchetti di icone, catalogo Ortix. `OrtixTest` ricava dal file vero tutti i pulsanti «Scarica» e fallisce se uno porta a un indirizzo vuoto o scritto male.

## Sull'APK finale

| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.1.0 con filtro acceso e due app scelte | Resta l'app Home; filtro, scelte e notifiche raccolte ci sono tutti. Il dock viene prima, poi le pagine; la cartella resta, il doppione no |
| Alfabeto, ricerca, menu, cartella, tasto Home | Bene |
| Notifiche: due sotto i preferiti, tre raccolte | Bene |
| Tema scuro, orizzontale, caratteri al doppio, inglese | Bene |
| Permessi: nessun accesso alla rete | Bene |

## Su versioni di poco precedenti, non ripetute sull'APK finale

| Prova | Esito |
| --- | --- |
| Primo avvio da zero, richiesta di diventare la Home | Bene; prima apertura in 407 ms |
| Notifica toccata dalla Home | Apre il contenuto giusto e sparisce |
| Suggerimento chiuso, poi riavvio | Resta chiuso |
| App Ortix installata (finta) | Il suggerimento sparisce subito, e torna se la si toglie |
| «Scarica» | Apre l'indirizzo nel browser |
| Widget del calendario, anche dopo il riavvio | Bene |
| Musica: pausa e brano successivo | Bene |
| Alfabeto a sinistra | Bene |
| Aggiungi e togli preferiti, rinomina, sciogli cartella, disinstalla, scorciatoie | Bene |
| Ripristino di una copia fatta con la 0.1.0 | Bene; dice quali app mancano |
| Icona adattiva e icona a tema, chiara e scura | Bene |

## Fluidità e memoria
Emulatore con la scheda grafica del computer, 60 Hz. Su un telefono i numeri saranno diversi.

| | Fotogrammi | Lenti | 99 su 100 entro |
| --- | --- | --- | --- |
| Dito sull'alfabeto, da A a # | 150 | 1 | 17 ms (31 al primo passaggio) |
| Elenco di 150 app scorso in fretta | 347 | 6 | 17 ms |
| Elenco app di Android, per confronto | 714 | 0 | 17 ms |

Memoria (PSS): circa 45 MB ferma sulla Home, 85 MB dopo aver scorso tutto l'elenco.

## Difetti trovati e corretti
- La Home si chiudeva all'avvio.
- L'alfabeto prendeva i tocchi anche sul pulsante di ricerca.
- Le finestre sulla Home avevano testo scuro su fondo scuro.
- Una cartella in fondo si apriva fuori dallo schermo.
- Qualche riga dell'elenco restava attenuata dopo l'uso dell'alfabeto.

## Da guardare su un telefono vero
- La vibrazione dell'alfabeto: l'emulatore non la fa sentire.
- TalkBack: non c'è nell'immagine AOSP. Nomi e descrizioni sono stati letti con uiautomator, i gesti di TalkBack no.
- Gesto Indietro di Android sul bordo dell'alfabeto.
- Consenso «Impostazione con limitazioni» per le app installate da file.
- WhatsApp, Telegram e simili; lettori di musica veri; pacchetti di icone veri; pieghevoli.
- Blocco dello schermo con un gesto, trascinamento per riordinare i preferiti, collegamenti aggiunti da altre app.
