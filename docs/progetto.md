# Ortix Launcher: intento, criteri, decisioni

## Intento
- 25 dicembre 2026, Alan: «Crea anche un ortix Launcher minimalista e che suggerisce di scaricare le altre app ortix e che aiuti a eliminare le notifiche distrattive».
- 26 dicembre 2026, dopo la prova della 0.1.0 sul telefono: «Funziona ma non mi piace, perché ho sbagliato, lo volevo simile a Niagara Launcher, non Nova.» «Poi vorrei che suggerisse le app Ortix da installare.»

La 0.2.0 cambia quindi la Home. Quello che la 0.1.0 faceva bene con le notifiche resta com'è.

## Criteri di accettazione
1. **Elenco, non griglia**: orologio e data in alto, pochi preferiti con icona e nome grandi in basso, vicino al pollice. Niente griglia, pagine o dock.
2. **Alfabeto sul bordo**, a destra o a sinistra: il dito scorre, la lettera si allarga, l'elenco arriva accanto al dito con una vibrazione leggera.
3. **Notifiche**: quelle che passano il filtro si leggono sotto il nome del preferito e si aprono con un tocco. Quelle distrattive restano raccolte, con un numero in basso.
4. **Per ogni app**, tenendo premuto o scorrendo di lato: scorciatoie, preferiti, informazioni, notifiche, disinstalla.
5. **Facoltativi**: cartelle che si aprono sul posto, un widget in alto, i comandi della musica in corso.
6. **Ricerca** in basso; Invio apre il primo risultato.
7. **Primo avvio**: una pagina sola, scegli i preferiti.
8. **App Ortix**: in fondo all'elenco delle app, più una riga accanto all'app dello stesso genere. Ogni suggerimento si chiude per sempre; un interruttore li spegne tutti. Chi è installata sparisce. Mai sopra le app dell'utente, mai a schermo intero, mai a pagamento.
9. **Nessun pulsante senza indirizzo**: dove manca c'è scritto «In arrivo».
10. **Riservatezza**: nessun permesso di rete. Le notifiche lette nella Home restano solo in memoria; quelle raccolte in un file escluso dalle copie di Android, 7 giorni e 300 voci al massimo.
11. **Accessibilità**: TalkBack, caratteri grandi, mano sinistra, testo leggibile su qualunque sfondo.
12. **Aggiornamento dalla 0.1.0** senza perdere le scelte sulle notifiche.

## Adattare la base o sostituire la Home
**Sostituita.** In Fossify la Home è una griglia disegnata a mano (`HomeScreenGrid`, 2.500 righe) legata a pagine, dock, trascinamento e pannelli che salgono dal basso. Per farne un elenco bisognava disattivare quasi tutto e portarsi dietro i suoi difetti. La nuova Home usa viste normali di Android: più corta, letta da TalkBack senza aggiunte.

| Resta dalla 0.1.0 | Cambia | Esce |
| --- | --- | --- |
| Regole, raccolta e puntini delle notifiche | `MainActivity`: riscritta, stesso nome, così resta l'app Home scelta | Griglia, pagine, dock |
| Pacchetti di icone, gesti, app nascoste | Impostazioni: una lista di righe | Cassetto a colonne |
| Archivio `apps.db`, senza cambiare schema | Significato di `home_screen_grid_items`: l'ordine sta in `top` | Pannello dei widget da trascinare |
| Copia della disposizione, che legge anche i file della 0.1.0 | Pagina App Ortix | Benvenuto a più voci |

## Decisioni
- **Passaggio dalla 0.1.0**: prima le icone del dock, poi quelle delle pagine nell'ordine di lettura. Le cartelle restano. Di più widget resta il primo. Alla prima apertura si vede la scelta dei preferiti, già compilata.
- **Un'app sta una volta sola tra i preferiti**, da sola o in una cartella.
- **Velo sullo sfondo**, chiaro o scuro secondo il tema: abbastanza denso perché il testo si legga su qualunque foto.
- **L'alfabeto è un comando solo per TalkBack**, che si regola come un volume, non 26 pulsanti.
- **Catalogo Ortix** in `app/src/main/assets/app-ortix.json`: nome, pacchetto, frase, indirizzo. Per pubblicare un'app basta riempire `indirizzo`.
- **Il suggerimento accanto a un'app compare solo se si può scaricare**: «Prova» detto di un'app che non c'è ancora sarebbe una presa in giro. Le altre stanno in fondo, con «In arrivo».
- **Fuori dal catalogo**: VelociTrack, perché la versione completa si paga; Mappa Germinale, sostituita da Salute Ortix con lo stesso pacchetto.
- **Niagara è un riferimento d'uso**: non ne sono stati presi codice, testi, icone o marchio.
- **Base**: Fossify Launcher 1.10.0 e Commons 6.1.5, GPL-3.0. Il codice loro sta in `org.fossify`, il nostro in `it.ortix.launcher`. `applicationId` e chiave non cambiano.

## Limiti scelti
- Una notifica può suonare un istante prima di essere raccolta: Android avvisa il launcher solo dopo averla pubblicata.
- Android chiede di nuovo il consenso per ogni widget: una copia ripristinata lo dice e non lo rimette.
- Le app del profilo di lavoro non compaiono, come nella base.
