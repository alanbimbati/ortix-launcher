# Cartelle: più app insieme e cartelle consigliate

## Intento
29 dicembre 2026, Alan: «Devo poter selezionare più app insieme per creare una cartella e magari avere già dei consigli quali cartelle creare per categoria e ovviamente la cartella Ortix».

## Com'era (0.6.0)
- Una cartella nasce da una sola app: tenere premuto un preferito, «Metti in una cartella», «Nuova cartella», scrivere il nome. Ogni altra app va aggiunta allo stesso modo, una alla volta, e solo se è già tra i preferiti.
- Nessuna pagina propone cartelle. Le app Ortix installate non hanno un posto loro nella Home.

## Che cosa cambia
Una pagina sola, «Nuova cartella»:
- si apre dal menu della Home (tenendo premuto lo sfondo), dalle impostazioni e da «Metti in una cartella» → «Nuova cartella»;
- in alto le **cartelle consigliate**, Ortix per prima; toccarne una segna le sue app e propone il nome;
- sotto, tutte le app con il segno di spunta: se ne toccano quante si vuole, anche se non sono tra i preferiti;
- «Crea la cartella» chiede il nome, già scritto se viene da un consiglio; dopo si resta nella pagina per farne un'altra.

La stessa pagina, aperta dal menu di una cartella con «Scegli le app», ne cambia il contenuto.

### Da dove vengono i consigli
Nell'ordine, vince il primo che risponde:
1. **Ortix**: le app con «Ortix» nel nome o nel catalogo `app-ortix.json`. Basta una sola app.
2. Un elenco breve di app note (`Categorie.NOTE`), per quelle che non dichiarano niente.
3. La categoria che l'app dichiara ad Android (giochi, social, audio, video, immagini, notizie, mappe, produttività).
4. I generi che il launcher già riconosce per i suggerimenti (musica, foto, libri, soldi, calendario, note, file).

Le altre categorie compaiono con almeno due app. Un consiglio non compare se le sue app stanno già tutte insieme in una cartella. Niente rete, niente Google Play: senza il Play Store molte app non dichiarano la categoria e restano fuori dai consigli; si scelgono a mano.

## Criteri di accettazione
1. Dalla pagina si segnano tre app non preferite e si crea una cartella: compare nella Home con quelle tre, in fondo ai preferiti.
2. Un'app già nella Home o in un'altra cartella si sposta nella nuova: resta una volta sola. Una cartella rimasta vuota sparisce. La cartella nuova prende il posto della prima app scelta che era nella Home.
3. Con almeno un'app Ortix installata il primo consiglio è «Ortix». Toccarlo segna le sue app; «Crea la cartella» propone il nome «Ortix».
4. Una categoria con una sola app non viene consigliata. Creata la cartella di un consiglio, quel consiglio non torna.
5. Niente si crea da solo: senza «Crea la cartella» la Home resta com'è. Senza app segnate il pulsante è spento.
6. «Scegli le app» su una cartella: le sue app sono segnate; quelle tolte tornano nell'elenco subito sotto la cartella, quelle aggiunte entrano in fondo. Nome, posto e scorciatoie della cartella restano.
7. Si aggiorna sopra la 0.6.0: preferiti, cartelle e scelte restano; l'archivio non cambia schema.
8. Italiano e inglese; ogni riga dice a TalkBack se è segnata.

## Decisioni
- Il nome si chiede alla fine, non in un campo della pagina: una cosa alla volta, come nel resto del launcher.
- Togliere il segno a un'app di una cartella la rimette nell'elenco dei preferiti, non la toglie dalla Home: è quello che già fa «Togli dalla cartella».
- La cartella Ortix si propone e non si crea da sola: la Home la decide chi la usa. Se Alan la vuole già pronta al primo avvio, è una riga in `Preferiti.diPartenza`.

## Prove (29 dicembre 2026, emulatore Android 15)
App finte con nome e categoria a scelta (`strumenti/prova-notifiche/costruisci.sh`): due «Ortix», due giochi, due social, una di notizie, una senza categoria.

| Prova | Esito |
| --- | --- |
| Consigli | Ortix (2), Social e chat (2), Giochi (2), Lavoro e studio (Calendario, File); le notizie, da sole, no |
| Tocco su «Ortix», «Crea la cartella con 2 app» | Il nome proposto è «Ortix»; la cartella è nella Home e il consiglio non torna |
| Tre app non preferite segnate a mano | Cartella «Prova» in fondo ai preferiti, con le tre app |
| «Scegli le app» sulla cartella | Le tre app sono segnate; tolta una, torna subito sotto la cartella; un preferito aggiunto lascia la Home ed entra in fondo |
| Archivio | Ogni app una volta sola, posti in ordine |

Non provato: aggiornamento con cartelle già fatte sul telefono vero, TalkBack, inglese a schermo, «Metti in una cartella» → «Nuova cartella» dal menu di un preferito (stessa pagina, con l'app già segnata: solo in automatico la regola).

Schermate: [consigli](schermate/cartelle-consigliate.png), [Home](schermate/cartelle-home.png).

## 0.9.0: selezione che si trova, cartelle suggerite, «Ortix» nei nomi
Alan, con la 0.8.0: «ancora non riesco selezionare più app insieme per farne una cartella e poi voglio
che suggerisca da solo le cartelle e per le app ortix scegli se leggere il nome ortix o no».

Perché non ci riusciva: la selezione di più app c'era dalla 0.7.0, ma solo dentro la pagina «Nuova
cartella», a cui si arriva dal menu della Home (tenendo premuto un punto vuoto), dalle impostazioni o
da «Metti in una cartella» → «Nuova cartella». Con la Home piena di preferiti il punto vuoto quasi non
c'è, e sulla singola app niente diceva «da qui ne scegli più d'una».

### Intento
1. **Selezione**: tenendo premuta un'app (nella Home o nell'elenco) c'è «Seleziona più app». Si apre
   l'elenco con quell'app già segnata; si toccano le altre. In basso: «Crea la cartella con N app» (il
   nome è già proposto quando le app hanno lo stesso tipo, e si cambia), «Aggiungi a cartella…» (in
   una che c'è già, senza togliere quelle che ha), «Annulla».
2. **Cartelle suggerite**: una pagina che propone cartelle guardando il tipo dichiarato da ogni app
   (più le app Ortix insieme in «Ortix»). Ogni proposta si accetta («Crea»), si cambia («Scegli tu le
   app e il nome») o si scarta («Non propormela più»).
3. **«Mostra “Ortix” nei nomi»**: acceso «Ortix Note», spento «Note».

### Criteri di accettazione
- «Seleziona più app» è nel menu di ogni app, nella Home e nell'elenco; fatta la cartella si torna dove si era.
- «Aggiungi a cartella…» non toglie niente alla cartella scelta (`Suggerite.aggiungi`).
- Le proposte si calcolano sul telefono, senza rete (`Suggerite.proposte`), e solo con le app che non
  stanno già in una cartella: le cartelle fatte dalla persona non vengono toccate né svuotate.
- Niente nasce senza un tocco: «Crea» è la conferma; se una cartella con quel nome c'è già la proposta
  diventa «Aggiungi» e chiede ancora «Aggiungo N app alla cartella…?».
- Una proposta scartata non torna; «Rivedi le proposte scartate» la fa tornare.
- Alla pagina si arriva dalle impostazioni, dal menu della Home e da un avviso nella Home che compare
  una volta sola, e solo se c'è qualcosa da proporre.
- L'interruttore vale in Home, elenco, ricerca, cartelle e pagine di scelta; cercando «ortix» le app
  si trovano anche a nome corto (`Alfabeto.cerca` guarda anche il nome intero). Cartelle e scorciatoie
  non cambiano nome; un'app che si chiama solo «Ortix» resta così. Nel database resta il nome intero.
