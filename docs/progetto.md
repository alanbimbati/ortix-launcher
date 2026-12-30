# Ortix Launcher: intento, criteri, decisioni

## Intento
- 25 dicembre 2026, Alan: «Crea anche un ortix Launcher minimalista e che suggerisce di scaricare le altre app ortix e che aiuti a eliminare le notifiche distrattive».
- 26 dicembre 2026, dopo la prova della 0.1.0 sul telefono: «Funziona ma non mi piace, perché ho sbagliato, lo volevo simile a Niagara Launcher, non Nova.» «Poi vorrei che suggerisse le app Ortix da installare.»

- 26 dicembre 2026, dopo la 0.2.0: «Ancora troppo diverso da Niagara». E: «Devo poter modificare le dimensione delle icone, togliere le lettere dell'alfabeto, cambiare font o addirittura togliere il nome alle app, poter scaricare le app ortix in un colpo solo e aggiungere una scorciatoia ortix, devono comparire dei widget in automatico durante la riproduzione musicale, o per eventi imminenti».

La 0.2.0 ha cambiato la Home da griglia a elenco; la 0.3.0 la avvicina a Niagara e aggiunge queste scelte. La raccolta delle notifiche resta quella della 0.1.0.

## Confronto con Niagara Launcher (26 dicembre 2026, per la 0.3.0)
Alan, dopo la prova della 0.2.0: «Ancora troppo diverso da Niagara». Da qui in poi somigliare a Niagara nell'uso e nell'aspetto è il criterio principale, e vale **senza toccare le impostazioni**. Si riprende il modo d'uso: nessun codice, icona, testo, nome o marchio; nessun APK scaricato o aperto.

Le misure in dp sono **ricavate da noi** dalle immagini, supponendo uno schermo largo 393 dp: valgono a ±3 dp, non sono dati dichiarati da Niagara. «Noi» è la 0.2.0.

| | Niagara | Noi (0.2.0) | Correzione nella 0.3.0 |
| --- | --- | --- | --- |
| **Home** | Orologio, data e 4–8 preferiti; il resto è sfondo. Nessuna barra o pulsante fisso (il pulsante in basso a destra è facoltativo) [P1, P2, G1, G2] | Barra fissa con tre punti, «notifiche raccolte» e lente | Barra tolta. Menu tenendo premuto lo sfondo o l'orologio, ricerca scorrendo in su |
| **Spaziature e margini** | Contenuto a sinistra, icone a ~45 dp dal bordo, una riga ogni 51–58 dp, nome a ~24 dp dall'icona [G1, G3, P2] | Margine 24 dp, righe da 64–88 dp ancorate in basso che riempiono lo schermo | Margine 40 dp, righe da 56 dp, nome a 22 dp; i preferiti seguono l'orologio e sotto resta vuoto |
| **Icone e testo** | Icone ~38–40 dp, tutte della stessa forma; nomi ~16–17 sp [G1, G3] | 50 dp, ognuna con la forma sua; nomi 22 sp | 40 dp, tutte tonde, anche quelle vecchie; nomi 17 sp. Dimensione e forma si cambiano |
| **Orologio e data** | Ora sottile di ~50 sp, al 20–30% dell'altezza, data corta sotto a ~16 sp; tutto il blocco si può spostare [G1, G3] | 64 sp, in cima | 54 sp sottile al 15% sotto la barra di stato; data 16 sp; altezza regolabile |
| **Sfondo** | Si vede pieno nella Home; una tinta leggera compare solo dietro l'elenco [G4, P1, P2] | Velo al 70% sempre, che ingrigisce tutto | Velo dal 35% nella Home e dal 60% nell'elenco, più fitto solo se la foto lo richiede; testo chiaro o scuro secondo lo sfondo, con ombra. «Sfondo più coperto» riporta il 70% |
| **Alfabeto a riposo** | Sempre visibile, lettere piccole (passo ~19 dp), dal 40% all'82% dell'altezza, a ~28 dp dal bordo; stella in cima e cerchietto in fondo [G1, P2]. *Quindi non sparisce: è solo più leggero del nostro* | Lettere marcate, dal 28% in giù | Peso normale, più tenue, stessa fascia; in cima una casetta (torna ai preferiti), in fondo un punto (voci del launcher) |
| **Alfabeto in uso** | Le lettere **non** si ingrandiscono: si spostano di ~50–95 dp in un'onda larga ±7 lettere; accanto al pollice un cerchio di ~48 dp con la lettera [P3, G5]. La striscia sale o scende verso il dito [G5] | Lettere ingrandite di 2,1 volte, onda stretta di 40 dp | Onda larga che segue il pollice anche in orizzontale, cerchio con la lettera, striscia che va incontro al dito, vibrazione leggera |
| **Elenco app** | Col dito sull'alfabeto si vedono **solo** le app di quella lettera, sempre alla stessa altezza; alzato il dito torna l'elenco intero [G5]. In fondo «Impostazioni» e «Sfondi» [G5] | Le altre lettere si attenuavano; il gruppo inseguiva il dito | Si vede solo la lettera scelta, sempre alla stessa altezza; in fondo la sezione del launcher. Righe identiche alla Home |
| **Ordine nel gruppo** | Per uso, si può spegnere [G6] | Alfabetico | **Resta alfabetico**: servirebbe il permesso di leggere l'uso delle app |
| **Notifiche in riga** | Il testo sta accanto all'icona, sotto il nome, al posto del puntino [G7, G8] | Riga in più sotto il nome, staccata | Nome e testo accanto all'icona, nella stessa riga |
| **Risposta dalla Home** | Carta con risposta e azioni [P4] | Manca | **Resta fuori**: scorrendo l'app si apre la carta con la notifica; per rispondere si apre l'app |
| **Musica** | Copertina ~80 dp, titolo, artista e tre comandi sottili, pausa cerchiata, senza riquadro; compare da sola e se ne va [G9, P5] | Comandi pieni e grandi, niente copertina | Stessa disposizione, comandi disegnati da noi |
| **Prossimo evento** | Una riga sola sotto la data: titolo, fra quanto, quanti altri [G1, G10] | Mancava | Una riga sola sotto la data |
| **Cartelle e scorrimento** | Scorrendo a destra su un'app o una cartella si apre una carta chiara con scorciatoie, notifiche o app; il resto si scurisce [G8, G11] | Cartella aperta sul posto, scorrimento = menu | Carta per cartelle e app, che cresce dalla riga toccata |
| **Ricerca** | Scorrimento verso l'alto; campo arrotondato in cima, tastiera aperta, Home vuota sotto [G2]. In basso a destra nell'elenco c'è una lente [G5] | Campo in basso, sempre presente nell'elenco | Campo in cima, solo quando si cerca; lente in basso a destra nell'elenco |
| **Menu** | Tenendo premuto un preferito: «Edit favorites» [G12]; tenendo premuto l'orologio, foglio con le opzioni [G3] | Tre punti fissi | Come loro: pressione lunga su app, orologio e sfondo |
| **Animazioni** | Home ed elenco si scambiano con una dissolvenza; carte che crescono dalla riga [G5, G11]. *Durate esatte non verificabili dalle GIF (20–25 immagini al secondo)* | Dissolvenza 130 ms | Dissolvenza 130 ms, carta 170 ms, ritorno dell'onda 260 ms |
| **Ritorno rapido** | Tornando entro 3 secondi da un'app si ritrova l'elenco dov'era [G13] | Sempre la Home | Ripreso |

**Non verificato**: comportamento su un telefono vero (non lo abbiamo installato), i video del canale YouTube ufficiale (solo consultati i titoli), se il tocco sul testo della notifica apre la notifica o l'app, la curva esatta dell'onda.

**Differenza voluta**: tenere il bordo sinistro per l'alfabeto [G5] non c'è; chi usa la sinistra sposta l'alfabeto dalle impostazioni.

Fonti, consultate il 26 dicembre 2026. *Play Store*, https://play.google.com/store/apps/details?id=bitpit.launcher: **P1** «Organize Your Apps in a List», **P2** «Upgrade Your Home Screen», **P3** «Find Your Apps Faster», **P4** «Reply From Home Screen», **P5** «Your best choice for a tall or folding phone». *Guida*, https://help.niagaralauncher.app/article/…: **G1** e **G2** 90-mastering-the-search-gesture (animazione e testo), **G3** 156-move-clock, **G4** 64-blur-wallpaper, **G5** 39-left-hand-mode (animazione, è la più utile sull'alfabeto; mostra una versione meno recente), **G6** 171-alphabet-settings, **G7** 131-enabling-notification-dots, **G8** 115-pop-ups, **G9** 11-media-widget, **G10** 76-calendar-faq, **G11** animazione di 115-pop-ups, **G12** 127-edit-favorites, **G13** 86-pressing-home-doesnt-show-favorites. Sito https://niagaralauncher.com: elenco delle funzioni; i suoi video mostrano solo il telefono da fuori.

## Criteri di accettazione
1. **Home quasi vuota**: ora, data e pochi preferiti con icone tonde uguali. Nessuna barra e nessun pulsante fisso: il menu si apre tenendo premuto lo sfondo o l'orologio.
2. **Alfabeto** a destra, a sinistra o nascosto: un'onda larga segue il pollice, le app di ogni lettera compaiono sempre alla stessa altezza, vibrazione leggera che si può spegnere.
3. **Notifiche**: quelle che passano il filtro si leggono accanto all'icona del preferito e si aprono con un tocco. Quelle distrattive restano raccolte.
4. **Per ogni app**: tenendola premuta il menu; scorrendola di lato una carta con notifica e scorciatoie. Le cartelle si aprono nella stessa carta.
5. **Compaiono da soli** sotto l'orologio la musica che suona e il prossimo evento, dopo un consenso chiesto una volta sola.
6. **Ricerca** scorrendo in su; Invio apre il primo risultato.
7. **Aspetto regolabile**: dimensione e forma delle icone, nomi sì o no nella Home e nell'elenco, carattere anche da un file, altezza dell'orologio, sfondo più coperto. Senza toccare niente l'aspetto è quello della tabella qui sopra.
8. **App Ortix**: suggerite in fondo all'elenco e accanto a un'app dello stesso genere; «Scarica tutte» apre nel browser gli APK che mancano, uno dopo l'altro; un gesto (all'inizio il doppio tocco) apre la pagina. Ogni suggerimento si chiude per sempre. Mai sopra le app dell'utente, mai a schermo intero, mai a pagamento.
9. **Nessun pulsante senza indirizzo**: dove manca c'è scritto «In arrivo».
10. **Riservatezza**: nessun permesso di rete. Notifiche della Home ed eventi restano solo in memoria; le notifiche raccolte in un file escluso dalle copie di Android, 7 giorni e 300 voci al massimo.
11. **Accessibilità**: TalkBack, caratteri grandi, mano sinistra, testo leggibile su qualunque sfondo.
12. **Aggiornamento dalla 0.2.0**: si vede il nuovo aspetto e restano preferiti, cartelle e scelte.
13. **Sfondi Ortix** (0.4.0): almeno otto sfondi originali, prima i rami Ortix e poi le altre rampicanti, sulla destra e con vuoto a sinistra. Orologio, nomi, notifiche e alfabeto hanno un contrasto di almeno 4,5 a 1 su ognuno. Lo sfondo del telefono cambia solo dopo un tocco dell'utente e un avviso.
14. **Solo app con «Ortix» nel nome** nella pagina, nei suggerimenti e in «Scarica tutte».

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
- **Velo leggero e testo secondo la foto**: chiaro su sfondi scuri e viceversa, con un'ombra. Il velo cresce da solo finché il testo ha un contrasto di 4,5 a 1 sul colore dominante. Chi ha una foto difficile accende «Sfondo più coperto».
- **Senza rete**, deciso da Alan: «Scarica tutte» passa dal browser, e ogni installazione la conferma Android.
- **Scorciatoia Ortix**, decisa da Alan: è un gesto, non un'icona in più nella Home.
- **Colori comuni Ortix** al posto di quelli presi dallo sfondo; chi aveva scelto un tema suo lo tiene. Sulla Home il testo resta bianco o quasi nero secondo la foto, e il verde sta nel cerchio dell'alfabeto e nei puntini.
- **Solo nomi con «Ortix»** (0.4.0), deciso da Alan. La regola è nel codice, non solo nell'elenco: vale anche se qualcuno rimette una voce, e per il nome con cui un'app è installata.
- **Sfondi modellati, non disegnati a mano**: foglie, fiori e fusti sono geometria con luce vera, resi con Blender dal codice in `strumenti/sfondi`. I primi tentativi in piano sembravano grafica generica.
- **Pianta e fondo separati**: il fondo si calcola sul telefono alla misura dello schermo, con una grana sottile. Niente bande nelle sfumature, niente ritagli su tablet e schermi larghi, pochi megabyte. Dopo averlo messo è un'immagine ferma: non disegna e non consuma niente.
- **Rami Ortix**: ad Alan le piante in 3D non sembravano Ortix. Restano, ma dopo sette sfondi disegnati con la foglia, i puntini e i verdi dei loghi (`strumenti/sfondi/rami.py`).
- **Leggibilità dalla composizione**: dove il contrasto non bastava si è spostata la pianta o abbassata la luce. L'unico velo sta dietro l'alfabeto, il più leggero che arriva a 4,5. Con uno sfondo Ortix i testi si fermano al 58% della larghezza.
- **Nessuna copia dello sfondo attuale**: Android fa leggere lo sfondo in uso solo con permessi in più. L'app avvisa che verrà sostituito.
- **Ortix Casa non esiste più**, tolta dal catalogo su richiesta di Alan. I nomi delle altre si cambiano nel catalogo senza toccare il codice: conta il pacchetto.
- **L'alfabeto è un comando solo per TalkBack**, che si regola come un volume, non 26 pulsanti.
- **Catalogo Ortix** in `app/src/main/assets/app-ortix.json`: nome, pacchetto, frase, indirizzo, APK e dimensione. Per pubblicare un'app basta riempire `indirizzo`.
- **Il suggerimento accanto a un'app compare solo se si può scaricare**: «Prova» detto di un'app che non c'è ancora sarebbe una presa in giro. Le altre stanno in fondo, con «In arrivo».
- **Fuori dal catalogo**: Nuova Cronologia, Cronache del d20 e Nsync, finché non avranno Ortix nel nome; VelociTrack, perché la versione completa si paga; Mappa Germinale, sostituita da Salute Ortix con lo stesso pacchetto.
- **Niagara è un riferimento d'uso**: non ne sono stati presi codice, testi, icone o marchio.
- **Base**: Fossify Launcher 1.10.0 e Commons 6.1.5, GPL-3.0. Il codice loro sta in `org.fossify`, il nostro in `it.ortix.launcher`. `applicationId` e chiave non cambiano.

## Limiti scelti
- Una notifica può suonare un istante prima di essere raccolta: Android avvisa il launcher solo dopo averla pubblicata.
- Android chiede di nuovo il consenso per ogni widget: una copia ripristinata lo dice e non lo rimette.
- Le app del profilo di lavoro non compaiono, come nella base.

## Android 7 (dalla 0.9.0)
Alan passa a un telefono con Android 7.1.2 senza Google e vuole il launcher lì sopra: `minSdk` scende a 25,
senza togliere niente ai telefoni nuovi.

Criteri: l'APK si installa su Android 7.1; ogni chiamata ad Android 8 o più nuovo è dietro un controllo
di versione o ha un'alternativa; su Android 8+ non cambia niente.

Cosa cambia su Android 7:
- Icona: quelle adattive non esistono, quindi ci sono PNG di riserva in `mipmap-*dpi` (launcher, tonda,
  «Notifiche raccolte»). Su Android 8+ vince ancora `mipmap-anydpi-v26`.
- `Tondo.icona`: le icone delle altre app non sono adattive, si ritagliano a cerchio com'erano.
- Categorie dichiarate dalle app (`ApplicationInfo.category`): non esistono. Le cartelle suggerite usano
  solo il catalogo Ortix, l'elenco delle app note e i generi; saranno meno.
- Carattere scelto da file: `Typeface.createFromFile` al posto di `Typeface.Builder`.
- Collegamenti fissati da altre app (`PinItemRequest`): Android 7 non li ha.
- Colori presi dallo sfondo (`WallpaperColors`, da Android 8.1): si usano quelli del tema, come già
  succedeva su Android 8.0.
- Gesto del Feeder: Ortix Libreria 1.0.16 chiede Android 8, quindi lì il gesto nasce spento; si accende
  da Gesti e, senza Libreria, mostra la scheda che lo spiega.
- Filtro delle notifiche: la riprova del collegamento (`requestUnbind`) è da Android 14 e la diagnosi
  delle «impostazioni con restrizioni» da Android 13; sotto non servono.

Come si è controllato senza lint (non è in cache e la rete è su SIM): uno script legge il bytecode
compilato di `app` e `commons` e cerca nell'elenco `api-versions.xml` dell'SDK ogni chiamata nata dopo
il livello 25; le 15 trovate in `app` sono state guardate una per una (5 corrette, le altre già dietro
un controllo), le 34 di `commons` sono dietro controlli o in funzioni che il launcher non usa (file,
contatti, telefono). Non guardati dallo script: attributi nei file XML e comportamenti diversi del
sistema. Va provato su un telefono con Android 7.
