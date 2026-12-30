# Modifiche

## Ortix Launcher 0.10.0 — dicembre 2026
La disposizione ha la sua cartella in Ortix e si può condividere con un altro telefono. Si aggiorna sopra la 0.9.1 senza perdere niente; nessun permesso nuovo. Dettagli in [docs/ortix-cartella.md](docs/ortix-cartella.md).

### Aggiunto
- Impostazioni → «Sincronizzazione»: con «Usa la cartella di Ortix» (si conferma in Ortix) preferiti, cartelle, app nascoste e impostazioni vengono copiati nella cartella del launcher, di solito `Ortix/Launcher`, e la copia si aggiorna da sola quando cambi qualcosa. La Home continua a vivere sul telefono.
- «Condividi» e «Smetti di condividere» aprono Ortix; la pagina mostra lo stato, i dispositivi e i conflitti con le parole di Ortix.
- Sull'altro telefono la disposizione arrivata compare in «Copie nella cartella» con modello e data: la Home non cambia da sola, si rimette con «Ripristina» dopo una conferma. Ogni telefono scrive un file suo, così nessuno sovrascrive l'altro.
- In cima alle impostazioni un invito a usare la cartella (finché non hai aperto la pagina) e un avviso quando arriva la disposizione di un altro telefono.
- Senza Ortix il launcher va come prima; «Salva la disposizione in un file» e «Ripristina da un file» restano.

## Ortix Launcher 0.9.1 — dicembre 2026
### Corretto
- Android 7: il launcher si arrestava a ogni apertura della Home e delle impostazioni sui telefoni con moltissime «attività preferite» (visto su un telefono con Android 7.1.2). Per sapere se è il launcher predefinito ora chiede ad Android chi risponde al tasto Home, invece dell'elenco di tutti i pacchetti. Gli altri elenchi chiesti al sistema sono protetti: se Android non risponde il launcher resta in piedi con quello che aveva.

## Ortix Launcher 0.9.0 — dicembre 2026
Il gesto del Feeder si sceglie, più app si selezionano da qualsiasi app, il launcher propone le cartelle e «Ortix» nei nomi si può nascondere. Si aggiorna sopra la 0.8.0 e la 0.7.0 senza perdere niente. Dettagli in [docs/cartelle.md](docs/cartelle.md) e [docs/feeder.md](docs/feeder.md).

### Aggiunto
- «Seleziona più app» tenendo premuta un'app, nella Home o nell'elenco: si toccano le altre e in basso ci sono «Crea la cartella» (con il nome già proposto), «Aggiungi a cartella…» e «Annulla».
- «Cartelle suggerite» (impostazioni, menu della Home, e un avviso nella Home una volta sola): il launcher propone cartelle per tipo di app e una «Ortix»; ogni proposta si accetta, si cambia o si scarta. Tutto calcolato sul telefono, niente nasce senza conferma, le cartelle già fatte non si toccano.
- Impostazioni → «Mostra “Ortix” nei nomi»: spento, «Ortix Note» si legge «Note» in Home, elenco, ricerca e cartelle. Cercando «ortix» le app si trovano lo stesso.
- «Scorri verso destra» è un gesto nuovo anche per le altre azioni.
- Android 7.1: il launcher ora si installa da Android 7.1 (prima da Android 8). Lì mancano le categorie dichiarate dalle app, i colori presi dallo sfondo e i collegamenti fissati da altre app; il gesto del Feeder nasce spento perché Ortix Libreria chiede Android 8. Dettagli in [docs/progetto.md](docs/progetto.md).

### Cambiato
- Impostazioni → Gesti, riga «Feeder di Ortix Libreria»: «Scorri verso destra», «Scorri verso sinistra» o «Spento». Il foglio entra dal lato giusto e segue il dito in tutti e due i versi.
- Di suo il Feeder ora si apre scorrendo verso destra. Chi aveva il gesto a sinistra passa a destra una volta sola; chi l'aveva spento lo ritrova spento.

## Ortix Launcher 0.8.0 — dicembre 2026
Lo scorrimento a sinistra apre direttamente il Feeder di Ortix Libreria. Si aggiorna sopra la 0.7.0 senza perdere niente; filtro delle notifiche e cartelle non cambiano. Dettagli in [docs/feeder.md](docs/feeder.md).

### Cambiato
- Dalla Home, trascinando verso sinistra da un punto vuoto, un foglio segue il dito e porta nel Feeder di Ortix Libreria (serve la 1.0.16 o più nuova). «Indietro» riporta alla Home.
- Il pannello delle notizie dentro il Launcher non c'è più, con la sua scelta dei gruppi: le notizie si leggono nel Feeder.
- Elenco delle app Ortix: Libreria 1.0.16.

### Corretto
- Filtro delle notifiche fermo dopo un aggiornamento («Android non lo ha collegato»): su alcuni telefoni il sistema rifiuta il primo avvio del servizio. Ora, da Android 14, dopo tre secondi il launcher chiede ad Android di riprovare, e il filtro riparte da solo.

### Aggiunto
- Se Ortix Libreria manca o è vecchia, il foglio mostra una scheda che lo spiega, con il tasto per scaricarla e «Spegni questo gesto».
- Il gesto si spegne o si cambia, come prima, da Impostazioni → Gesti.

## Ortix Launcher 0.7.0 — dicembre 2026
Il filtro delle notifiche dice quale passo manca per farlo partire, e le cartelle si fanno con più app insieme. Si aggiorna sopra la 0.6.0 senza perdere niente. Dettagli in [docs/notifiche.md](docs/notifiche.md) e [docs/cartelle.md](docs/cartelle.md).

### Corretto
- Su Android 13 e successivi un'app installata da un file ha l'accesso alle notifiche bloccato («impostazioni con restrizioni»): il launcher ora lo riconosce e spiega i due passi per sbloccarlo, con i tasti che portano alle due schermate di Android.
- La riga «Stato» nomina un solo passo mancante: filtro spento, accesso bloccato, accesso non dato, servizio non collegato. Home e impostazioni dicono lo stesso.
- Con l'accesso dato il servizio si ricollega da solo all'apertura della Home e quando Android lo scollega.

### Aggiunto
- «Copia diagnosi» nella pagina del filtro: un testo breve con versione, telefono e stato del filtro, senza nomi di app né testi di notifiche.
- «Nuova cartella», nel menu della Home e nelle impostazioni: si segnano quante app si vuole, anche non preferite, e la cartella nasce in un colpo.
- Cartelle consigliate in cima alla pagina, Ortix per prima, poi social e chat, giochi, musica e video, foto, notizie, mappe, lavoro, soldi, libri. Un tocco segna le app e propone il nome; niente si crea da solo.
- «Scegli le app» nel menu di una cartella, per cambiarne il contenuto.

### Cambiato
- «Metti in una cartella» → «Nuova cartella» apre la stessa pagina, con l'app già segnata.
- Elenco delle app Ortix: Libreria 1.0.15, Salute 3.0, Scrobbler 1.2, Bilancio 1.17, Wallet 8.0.9, Chitarra 1.4.0; ora si scaricano anche Calendario, Telefono, Ortix (file), Note e Foto.

## Ortix Launcher 0.6.0 — dicembre 2026
Il pannello delle notizie ridisegnato sul modello dell'app Feeder. Si aggiorna sopra la 0.5.0 e la 0.5.1 senza perdere niente; contiene tutte le correzioni al filtro delle notifiche della 0.5.1.

### Cambiato
- Pannello delle notizie: sfondo pieno, chiaro o scuro come il launcher; per ogni articolo immagine, titolo, anteprima, data e nome del sito; letti in grigio; comandi a icona; gruppi a pulsante in alto.
- Le immagini le passa Ortix Libreria 1.0.15, piccole e con un limite di spazio: il launcher continua a non usare la rete. Con la Libreria 1.0.14 il pannello mostra titoli, date e gruppi.
- Impostazioni divise in «Principale» e «Avanzate»; valori e scelte restano quelli di prima.
- Nell'elenco delle app: Ortix Libreria, Ortix Wallet, Ortix Chitarra, Ortix Salute, Ortix Bilancio.

## Ortix Launcher 0.5.1 — dicembre 2026
Il filtro delle notifiche si fa trovare e dice quando non sta lavorando. Si aggiorna sopra la 0.5.0: preferiti, scelte e notifiche raccolte restano. Dettagli in [docs/notifiche.md](docs/notifiche.md).

### Corretto
- Il filtro nasceva spento e, dalla 0.2.0, nessuna schermata lo proponeva: chi installava continuava a vedere tutte le notifiche. Ora la Home lo chiede una volta; non si accende mai da solo.
- Con il filtro acceso ma senza accesso alle notifiche non compariva nessun avviso. Ora lo dicono la Home, le impostazioni, la pagina del filtro e «Notifiche raccolte», con il tasto che porta alla schermata di Android.
- Se Android non collega il servizio, il launcher chiede di ricollegarlo e, se non basta, lo scrive.

### Aggiunto
- Nella pagina del filtro: la riga «Stato» e «Nella tendina adesso», con le app lasciate passare e il motivo.
- La scelta «Raccogli proprio tutto, anche chiamate e sveglie», con una conferma.

### Cambiato
- «Raccogli» su un'app non toglie più chiamate, chiamate perse, sveglie e avvisi di sicurezza di quell'app, né le notifiche dell'app di telefono e SMS. Gli avvisi di emergenza della rete non si toccano mai.

## Ortix Launcher 0.4.0 — dicembre 2026
Diciassette sfondi: sette con il ramo dei loghi Ortix e dieci piante rampicanti. Home e alfabeto restano quelli della 0.3.0. Si aggiorna sopra la 0.3.0 senza perdere niente.

### Aggiunto
- «Sfondi Ortix», nel menu che si apre tenendo premuto lo sfondo: sette rami Ortix, con la foglia dei loghi, e dieci piante rampicanti, sempre lungo il lato destro; undici scuri e sei chiari. Si provano a schermo intero sotto l'orologio, i preferiti e l'alfabeto veri, poi si mettono nella Home, nella schermata di blocco o in tutte e due.
- Una proposta al primo avvio, che si chiude con un tocco e non torna.
- Con uno sfondo Ortix i nomi si fermano prima della pianta e dietro l'alfabeto, solo dove serve, c'è una sfumatura leggera.
- Con i caratteri molto grandi e uno sfondo Ortix, un velo copre tutta la Home.

### Cambiato
- App Ortix, suggerimenti e «Scarica tutte» mostrano solo le app con «Ortix» nel nome.

### Tolto
- Dall'elenco delle app Ortix: Nuova Cronologia, Cronache del d20 e Nsync. Rientreranno se cambieranno nome.

## Ortix Launcher 0.3.0 — dicembre 2026
Home più vuota, alfabeto rifatto e aspetto da regolare. Si aggiorna sopra la 0.2.0: preferiti, cartelle e scelte restano.

### Aggiunto
- Dimensione e forma delle icone, carattere (anche da un file), nomi delle app da togliere nella Home o nell'elenco, alfabeto da nascondere, altezza dell'orologio, sfondo più coperto.
- La musica che suona, con la copertina, e il prossimo evento del calendario compaiono da soli sotto l'orologio. Per gli eventi serve il permesso di leggere il calendario, chiesto una volta.
- «Scarica tutte» nella pagina App Ortix: apre nel browser i download che mancano, uno dopo l'altro.
- Il doppio tocco sulla Home apre le app Ortix. Si cambia tra i gesti.
- Scorrendo un'app di lato, una carta con la notifica intera e le scorciatoie.
- Tornando entro tre secondi da un'app si ritrova l'elenco dov'era.

### Cambiato
- Niente più barra in basso: il menu si apre tenendo premuto lo sfondo o l'orologio, la ricerca scorrendo in su.
- Icone tutte tonde e più piccole, sfondo più visibile, testo chiaro o scuro secondo la foto.
- L'alfabeto si muove con un'onda che segue il pollice; le app di ogni lettera compaiono sempre alla stessa altezza.
- Le cartelle si aprono in una carta sopra la Home.
- Colori Ortix al posto di quelli presi dallo sfondo. Chi aveva scelto un tema lo tiene.

### Tolto
- Ortix Casa dall'elenco delle app.

## Ortix Launcher 0.2.0 — dicembre 2026
La Home è rifatta: un elenco al posto della griglia. Si aggiorna sopra la 0.1.0 senza perdere le scelte sulle notifiche.

### Aggiunto
- Preferiti in verticale, con icona e nome grandi, sotto l'ora e la data.
- Alfabeto sul bordo destro o sinistro: si scorre col pollice, con una vibrazione leggera a ogni lettera.
- L'ultima notifica in breve sotto il nome del preferito: un tocco la apre.
- Menu di ogni app, tenendo premuto o scorrendo di lato: scorciatoie, preferiti, cartelle, informazioni, disinstalla.
- Comandi della musica che sta suonando, con il permesso già dato per le notifiche.
- Suggerimenti delle app Ortix mancanti, in fondo all'elenco e accanto a un'app dello stesso genere. Si chiudono una per una o tutti insieme.
- Scelta dei preferiti al primo avvio.

### Cambiato
- Dalla 0.1.0 le app del dock diventano i primi preferiti, poi vengono quelle delle pagine. Le cartelle restano; dei widget resta il primo.
- Si legge ancora la copia della disposizione fatta con la 0.1.0.
- Nuova icona, anche nella versione a tema di Android 13.

### Tolto
- Griglia, pagine, dock e le loro impostazioni.

## Ortix Launcher 0.1.0 — dicembre 2026
Partendo da Fossify Launcher 1.10.0 (le sue modifiche sono in [CHANGELOG-Fossify.md](CHANGELOG-Fossify.md)).

### Aggiunto
- Raccolta delle notifiche distrattive in un riassunto, con regole generali e scelta per ogni app. Spenta all'inizio.
- Puntini sulle icone delle app che hanno una notifica, anche sulle cartelle.
- Pacchetti di icone nel formato ADW/Nova.
- Gesti da configurare: scorri su, scorri giù, tocca due volte, tasto Home.
- Copia e ripristino della disposizione in un file.
- Pagina delle app Ortix e pagina di benvenuto.

### Cambiato
- Nome, icona, colori e `applicationId`. Un'icona sola al posto di 19 varianti colorate.
- Restano italiano e inglese.
- Un collegamento non più valido mostra un errore invece di chiudere il launcher.

### Tolto
- L'avviso casuale «fake version» di Fossify Commons, i collegamenti a donazioni, negozio e altre app Fossify. Crediti e licenza restano.
- I permessi per impronta digitale e impostazioni condivise fra app Fossify, che qui non servono.
