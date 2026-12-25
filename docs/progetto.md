# Ortix Launcher: intento, criteri, decisioni

## Intento
Richiesta di Alan (25 dicembre 2026): «Crea anche un ortix Launcher minimalista e che suggerisce di scaricare le altre app ortix e che aiuti a eliminare le notifiche distrattive», «Deve essere simile a Nova Launcher per dire».

## Criteri di accettazione
1. **Come Nova**: pagine con griglia regolabile, dock, elenco delle app con ricerca, cartelle, widget ridimensionabili, pacchetti di icone (formato ADW/Nova), gesti configurabili, puntini di notifica, app nascoste, copia e ripristino della disposizione.
2. **Minimalista**: al primo avvio c'è solo il dock; niente pannelli, consigli continui o pubblicità.
3. **App Ortix**: una pagina dice quali sono installate e quali mancano. «Scarica» compare solo dove esiste davvero un indirizzo pubblico; altrimenti c'è scritto che non è ancora pubblicata. Il suggerimento compare una volta sola, nella pagina di benvenuto, poi resta nel menu.
4. **Notifiche distrattive**: funzione spenta finché l'utente non l'accende. Accesa, toglie dalla tendina le notifiche delle app non scelte e le conserva in un riassunto. Chiamate, sveglie, messaggi, promemoria, navigazione e notifiche in corso restano, salvo scelta diversa per la singola app. Nulla si perde senza finire nel riassunto.
5. **Riservatezza**: nessun permesso di rete, nessun tracciamento. Il testo delle notifiche resta in una cartella esclusa dalle copie di Android, per 7 giorni e 300 voci al massimo.
6. Italiano e inglese, tema chiaro e scuro, icona propria.

## Decisioni
- **Base: Fossify Launcher 1.10.0** (GPL-3.0), già senza rete e senza Google, con pagine, dock, cartelle e widget funzionanti. Nova è chiuso e non si può derivare. Anche Ortix Launcher è quindi GPL-3.0.
- `fossify-commons` 6.1.5 è inclusa nel progetto (`commons/`), come in Ortix Telefono, perché la versione originale mostra a caso l'avviso «You are using a fake version of the app» nelle app derivate. Licenza e crediti restano.
- Il codice di partenza resta nel pacchetto `org.fossify.home`; quello nuovo è in `it.ortix.launcher`. Così gli aggiornamenti di Fossify restano confrontabili.
- `applicationId` `it.ortix.launcher`, un'icona sola (tolte le 19 varianti colorate).

## Limiti scelti
- Una notifica tolta può fare suono o vibrare un istante prima di sparire: Android avvisa il launcher solo dopo averla pubblicata. Per zittire del tutto un'app, dal riassunto si aprono le sue impostazioni di notifica.
- I widget non si possono ripristinare da una copia senza il consenso di Android per ognuno: la copia lo dice e li conta.
- Le cartelle non stanno nel dock (limite della base).
