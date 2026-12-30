# Il filtro delle notifiche che «non filtra» (0.5.1)

Segnalazione di Alan, 29 dicembre 2026: «Ortix Launcher dovrebbe filtrare le notifiche, invece continuo a
vederle tutte». TCL T702D, Android 16, Ortix Launcher 0.5.0.

## Che cosa promette oggi il filtro
- Si imposta in **Impostazioni del launcher → Notifiche → Notifiche distrattive** (`FiltroActivity`), con una
  scelta per ogni app; la stessa scelta sta nel menu di ogni app («Notifiche di questa app»).
- Quando è acceso toglie le notifiche distrattive dalla **tendina di Android** (`cancelNotification`) e le
  conserva 7 giorni nell'elenco interno «Notifiche raccolte». Puntini e testi sotto i preferiti mostrano
  solo quelle rimaste nella tendina.
- Regole di partenza, non vuote: passano chiamate, chiamate perse, segreteria, sveglie, messaggi e
  conversazioni, promemoria, eventi, navigazione, avvisi di sistema ed errori, tutto ciò che è in corso o
  non si può togliere, i codici che Android nasconde, le app di telefono e SMS. **Il resto si raccoglie.**
- Non può impedire a una notifica di suonare o di comparire un istante: Android avvisa il launcher solo dopo
  averla pubblicata.

## Che cosa ho trovato
1. **Il filtro nasce spento e dalla 0.2.0 nessuna schermata lo propone.** La 0.1.0 aveva una pagina di
   benvenuto con la voce del filtro; la 0.2.0 l'ha tolta (`benvenuto_visto` non si usa più). Chi installa
   oggi vede la Home, e il filtro resta spento finché non lo trova da solo, tre schermate dentro le
   impostazioni. In più lo stato non entra nella copia delle impostazioni, quindi non torna con un ripristino.
2. **Quando non può lavorare non lo dice.** Senza accesso alle notifiche la Home non mostra niente (chiede
   l'accesso solo per la musica, e solo mentre suona); «Notifiche raccolte» dice «La raccolta è spenta» anche
   quando è accesa ma l'accesso manca o è stato tolto. Se Android non collega il servizio (dopo un
   aggiornamento, o perché il risparmio energetico lo ha chiuso) l'interruttore resta acceso e nulla avvisa.
3. **Anche acceso, le app di messaggi passano tutte**: ogni notifica in stile conversazione (Telegram,
   WhatsApp, gruppi e canali compresi) è protetta dalle regole. È voluto, ma la pagina non mostra che cosa
   passa e perché: chi riceve soprattutto chat vede «tutto come prima».
4. **«Raccogli tutto» per un'app toglieva anche chiamate perse e sveglie di quell'app**, senza dirlo.
5. Non sono la causa: `cancelNotification` viene chiamata davvero; il filtro lavora anche se il launcher non
   è la Home predefinita; le notifiche in corso o non cancellabili restano per regola.

Tutti e cinque i punti sono confermati dalle prove in emulatore: [prove-notifiche.md](prove-notifiche.md).

Sul telefono di Alan la causa più probabile è la 1 (con la 2 che la nasconde); la 3 può sommarsi. Per
saperlo con certezza basta la riga «Stato» della nuova pagina, oppure, sulla 0.5.0:
- Impostazioni del launcher → Notifiche → Notifiche distrattive: l'interruttore in alto è acceso? Compare
  la riga «Manca l'accesso alle notifiche»?
- Impostazioni di Android → App → Accesso speciale per le app → Notifiche dispositivo e app: Ortix Launcher
  è fra le consentite?
- Quali app continuano a comparire nella tendina (se sono solo chat, è il punto 3).

## Criteri di accettazione
1. **Proposta esplicita.** Finché non è stata data una risposta, la Home chiede una volta «Vuoi raccogliere
   le notifiche distrattive?», a chi installa e a chi aggiorna con il filtro spento. «Accendi» lo accende e,
   se serve, porta alla schermata di Android dell'accesso alle notifiche; la crocetta lo lascia spento e la
   domanda non torna. Il filtro non si accende mai da solo.
2. **Funziona davvero.** Con filtro acceso e accesso dato, una notifica promozionale o senza categoria di
   un'app di prova sparisce dalla tendina e compare in «Notifiche raccolte»; vale anche per quelle già
   presenti quando lo si accende.
3. **Dice quando non può.** Se il filtro è acceso ma manca l'accesso, o Android non ha collegato il
   servizio, lo dicono la Home (riga con «Consenti», che apre la schermata di Android di Ortix Launcher), la
   pagina del filtro (riga «Stato») e «Notifiche raccolte». L'interruttore non risulta mai acceso mentre il
   filtro è fermo senza che accanto sia scritto. Se il servizio è solo scollegato l'app chiede ad Android di
   ricollegarlo e, se dopo 8 secondi non è successo, dice di togliere e ridare l'accesso (l'unico rimedio
   che in prova ha funzionato).
4. **Dice che cosa passa.** La pagina del filtro elenca le app che hanno ora notifiche nella tendina, con il
   motivo («Messaggi», «Chiamata o sveglia», «Scelta tua», «In corso»…); toccandole si sceglie.
5. **Mai senza scelta esplicita:** chiamate, chiamate perse, segreteria, sveglie, avvisi di sistema, errori,
   emergenze, notifiche a schermo intero, quelle in corso e gli avvisi di emergenza della rete passano
   sempre, anche con «Raccogli tutto» sull'app, che ora dice che cosa lascia. Per toglierle serve la scelta
   in più «Raccogli proprio tutto», con il suo avviso. Chi aveva già scelto «Raccogli tutto» conserva la
   raccolta di messaggi e promemoria di quell'app, ma riceve di nuovo chiamate e sveglie.
6. **Aggiornamento dalla 0.5.0:** preferiti, scelte per app, stato del filtro e notifiche raccolte restano.
   Chi aveva il filtro acceso non riceve la domanda.
7. Nessun permesso nuovo, niente rete, nessun testo di notifica nei registri. Prove automatiche sulle regole
   e sullo stato.

## Limiti che restano
- Una notifica può suonare o affacciarsi un istante prima di essere tolta.
- Su telefoni con risparmio energetico aggressivo (Xiaomi…) Android può chiudere il launcher se non è la
  Home: il filtro riparte quando Android lo ricollega; la riga «Stato» lo segnala.

## 29 dicembre 2026, sera: «non riesco ad attivarlo»
Alan, dopo la 0.5.1 e la 0.6.0 sul TCL con Android 16: «Non riesco attivare la questione delle notifiche anche se ho tutte le impostazioni attivate».

### Che cosa può essere
1. **Impostazioni con restrizioni.** Da Android 13 un'app installata da un file ha l'accesso alle notifiche bloccato: l'interruttore di Android è grigio finché, nelle informazioni dell'app, non si tocca ⋮ e «Consenti impostazioni con restrizioni». Da Android 15 quella voce compare solo dopo aver toccato una volta l'interruttore grigio. La 0.5.1 lo spiegava in una riga generica, in fondo e solo nella pagina del filtro.
2. **Servizio non collegato** pur con l'accesso dato (produttore, risparmio energetico).
3. **Accesso dato ma filtro spento nel launcher**: la pagina diceva solo «Spento».

Non si può sapere quale dal PC: per questo la pagina deve dire da sola quale passo manca, e dare un testo da incollare.

### Criteri di accettazione (0.7.0)
1. La riga «Stato» nomina **un solo passo mancante**, con il tasto che porta nel posto giusto:
   - filtro spento → «Accendi»;
   - accesso bloccato dalle restrizioni → i passi in parole semplici, «Consenti» (schermata dell'accesso) e «Apri» (informazioni dell'app);
   - accesso non dato → «Consenti»;
   - servizio non collegato → prima «Si sta collegando…», poi il rimedio;
   - tutto a posto → «Funziona», con il numero di raccolte.
2. Le restrizioni si riconoscono da sole dove Android lo lascia leggere; dove non si può resta la riga generica.
3. Con l'accesso dato il servizio si ricollega da solo: all'apertura della Home e ogni volta che Android lo scollega.
4. «Copia diagnosi» copia un testo breve: versione, Android, modello, da chi è stata installata, launcher predefinito, filtro acceso, accesso, restrizioni, servizio collegato e da quando, batteria senza limiti, raccolte adesso e in tutto, rimaste nella tendina, passo che manca. **Nessun nome di app dell'utente, nessun testo di notifica.**
5. Home e impostazioni dicono lo stesso passo della pagina.
6. Provato installando da file (non con `adb install`, che non mette restrizioni) e con un installatore di sessione.

## 0.8.0: riconnessione che riprova davvero
Sul telefono di Alan (Android 16) dopo un aggiornamento il sistema ha rifiutato l'avvio del
servizio e `requestRebind` da solo non bastava: Android lo ignora se prima non c'è stato un
`requestUnbind`. `ServizioNotifiche.ricollega` ora, se dopo 3 secondi il servizio manca ancora e
Android è 14 o più nuovo, chiede `requestUnbind` e subito `requestRebind`. Provato sul telefono
(vedi prove.md). Non spegnere e riaccendere il componente: fa perdere il collegamento.
