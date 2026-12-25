# Prove di Ortix Launcher 0.1.0

25 dicembre 2026, emulatore Android 15 AOSP senza Google, 1080×2340, tre tasti di navigazione. **Non provato su un telefono vero.**

APK: `consegna/OrtixLauncher-0.1.0.apk` (non nel commit), 4.543.382 byte, versionCode 1.
SHA-256 `1654d210f77337d09682a9706bb26a0ce733a2824fac616ca8ca2a7b0cb58a18`.

## Automatiche

19 su 19 (`strumenti/compila.sh`): regole delle notifiche, riassunto, copia della disposizione, lettura dei pacchetti di icone.

## Sull'emulatore

| Prova | Esito |
| --- | --- |
| Benvenuto, elenco delle app, ricerca, menu | Bene |
| Icona trascinata nella home, cartella, widget del calendario | Bene |
| Indietro e Home chiudono una cartella aperta | Corretto durante le prove |
| Filtro: tre promozioni raccolte, due messaggi e una chiamata persa restano nella tendina | Corretto durante le prove |
| Scelta «Raccogli tutto» per un'app | Bene |
| Notifica raccolta: tocco, apre l'app giusta ed esce dal riassunto; «Svuota» chiede conferma | Bene |
| Puntino sull'icona | Bene |
| Pacchetto di icone finto, applicato e tolto | Corretto durante le prove |
| Doppio tocco impostato su «Notifiche raccolte»; scorrere in giù apre la tendina | Bene |
| Disposizione salvata, un'icona tolta, ripristino | Bene |
| Riavvio: disposizione, notifiche raccolte e filtro restano | Bene |
| Tema scuro, inglese | Bene |
| Permessi: nessun accesso alla rete | Bene |

Due difetti trovati qui erano seri: togliendo il sommario di un gruppo Android toglieva anche i messaggi che dovevano restare, e le chiamate perse finivano nel riassunto perché l'app Telefono di Android non le etichetta. Ora il sommario si tocca solo quando sotto non c'è più niente, e le app scelte per telefonate e SMS passano sempre.

## Da guardare su un telefono vero

- Consenso «Impostazione con limitazioni» di Android per le app installate da file: sull'emulatore l'accesso alle notifiche è stato dato da comando.
- WhatsApp, Telegram e simili: le regole contano sul fatto che si dichiarino messaggi. Se un'app non lo fa, va messa su «Lascia passare tutto».
- Colore dei tre tasti in basso: sull'emulatore a volte restano bianchi su sfondo chiaro. L'app chiede il colore giusto e Android lo registra, ma non li ridisegna.
- Navigazione a gesti, schermi pieghevoli, profilo di lavoro, blocco dello schermo con il doppio tocco: non provati.
- Pacchetti di icone veri.

## Limiti

- Una notifica può suonare un istante prima di essere raccolta.
- I widget vanno rimessi a mano dopo un ripristino. Un widget non si posa sopra altre icone.
- Le cartelle non stanno nel dock.
