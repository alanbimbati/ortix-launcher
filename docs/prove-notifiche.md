# Prove del filtro delle notifiche, 0.5.1

29 dicembre 2026, emulatore Android 15 AOSP senza Google (1080×2340), cinque app finte di
`strumenti/prova-notifiche/` (Gioco, Negozio, Chat, Banca, Telefono), solo dati inventati.
**Non provato su un telefono vero, né su Android 16** (l'immagine non è installata e non l'ho scaricata).

APK provato: `OrtixLauncher-0.5.1.apk`, versionCode 6, SHA-256 `3e9ded935c5d24c87cb236893c64eae6e2da293b81bc13802c786cfdda8cd937`,
firmato con lo stesso certificato della 0.5.0 (`9b5685b6…38ee7c0e`).

## Il difetto, riprodotto sulla 0.5.0 pubblicata
| Prova | Esito |
| --- | --- |
| Installata, scelti i preferiti, 5 notifiche finte (promozione, senza categoria, chat, chiamata persa, errore) | Restano tutte e 5. Nessuna schermata nomina il filtro; l'accesso alle notifiche non è dato |
| Dato l'accesso da fuori, filtro mai acceso | Restano tutte e 5 |
| Filtro acceso a mano dalla pagina | Gioco e Negozio escono dalla tendina e sono nel riassunto: il filtro in sé funzionava |
| «Raccogli tutto» su Banca | Toglie anche l'avviso di errore (di sicurezza), senza dirlo |

## Automatiche
53 su 53 (`strumenti/compila.sh`), 11 in più: categorie urgenti che restano con «Raccogli», avvisi di emergenza
della rete, motivo di ogni decisione, app lasciate passare, stato del filtro, scelte sconosciute.

## Sulla 0.5.1
| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.5.0 con filtro acceso | Preferiti nello stesso ordine, scelte per app, stato del filtro e 3 notifiche raccolte conservati; servizio ricollegato da solo; nessuna domanda |
| Dopo l'aggiornamento: errore di Banca (su «Raccogli»), chiamata, sveglia | Restano nella tendina |
| Dopo l'aggiornamento: promozione di Banca, notifica senza categoria di Gioco | Raccolte |
| Aggiornamento dalla 0.5.0 con filtro spento | La Home chiede «Vuoi raccogliere le notifiche distrattive?» |
| «Accendi» senza accesso | Apre la schermata di Android di Ortix Launcher; tornando senza darlo la Home dice «Il filtro delle notifiche è fermo» con «Consenti» |
| Accesso dato dalla schermata di Android | Le due distrattive già presenti vengono raccolte; chiamata persa, sveglia, errore e chat restano; l'avviso sparisce |
| Accesso tolto e ridato con la Home aperta | L'avviso compare e scompare da solo entro 2 secondi |
| Filtro acceso senza accesso, dopo un riavvio dell'emulatore | L'avviso c'è ancora |
| Impostazioni, pagina del filtro, «Notifiche raccolte» senza accesso | Tutte dicono che è fermo, con «Consenti» |
| Pagina del filtro attiva | «Funziona: N notifiche raccolte»; «Nella tendina adesso» elenca Telefono, Banca, Chat e Negozio con il motivo |
| «Raccogli proprio tutto» su Chat | Chiede conferma; dopo, anche la chat viene raccolta |
| Installazione nuova | Dopo i preferiti la Home fa la domanda; «No, grazie» la chiude, non torna dopo la chiusura dell'app, tutte le notifiche restano |
| Launcher non predefinito (Home di Android) | Il filtro lavora lo stesso: promozione raccolta, chiamata rimasta |
| Chiusura forzata del launcher | Android ricollega subito il servizio |
| Servizio spento da fuori con l'accesso ancora dato | Prima «Si sta collegando…», dopo 8 secondi «Android non lo ha collegato… Togli e ridai l'accesso»; tolto e ridato l'accesso, riparte |
| Inglese | Testi nuovi tradotti |
| Arresti improvvisi nel registro | Nessuno |

Schermate: [domanda](schermate/notifiche-domanda.png), [fermo](schermate/notifiche-fermo.png),
[stato](schermate/notifiche-stato.png), [scollegato](schermate/notifiche-scollegato.png).

## Trovato durante le prove
- Android collega o scollega il servizio un attimo prima di scrivere chi ha l'accesso: l'avviso restava indietro di un
  passo. Ora si riguarda dopo un secondo e mezzo.
- Con il servizio morto e l'accesso ancora dato, Android 15 non lo ricollega né riavviando l'app né spegnendo e
  riaccendendo il componente: serve togliere e ridare l'accesso. Il tasto «Ricollega» che avevo previsto non
  serviva ed è stato tolto; la pagina dice che cosa fare.

## Non provato
- Telefono vero, TCL e Android 16; risparmio energetico del produttore.
- «Impostazione con limitazioni» di Android per le app installate da file (l'emulatore non la applica con adb).
- App vere di messaggi, banca e telefono; avvisi di emergenza veri della rete (solo la regola, in automatico).
- Il tasto «Apri» della riga «scollegato» (è la stessa funzione di «Consenti», che è provata).
- TalkBack, tablet, orizzontale per le righe nuove.

# Prove della 0.7.0: «non riesco ad attivarlo» (29 dicembre 2026, sera)
Emulatore Android 15 (AOSP, API 35), in italiano. Il launcher è stato installato **con una sessione di installazione**
dall'app finta `strumenti/prova-notifiche/installatore.sh`, che dichiara la provenienza come farebbe un gestore di file
o un negozio. Prove automatiche: 61 su 61.

## Riprodotto
| Installato come | Schermata di Android «Consenti l'accesso alle notifiche» |
| --- | --- |
| sessione, «file locale» (3) | «Gestita tramite impostazioni con restrizioni», interruttore fermo |
| sessione, «file scaricato» (4) | come sopra |
| sessione, provenienza non dichiarata (0) | come sopra |
| sessione, «negozio» (2) | libera |
| `adb install` | libera: per questo le prove della 0.5.1 non l'avevano visto |

Con la **0.6.0** installata da file scaricato: la Home propone il filtro, «Accendi» porta alla schermata di Android con
l'interruttore fermo; toccandolo Android dice «All'app è stato negato l'accesso». Il launcher diceva solo «Manca
l'accesso alle notifiche» con il tasto «Consenti», che riporta allo stesso interruttore fermo: un giro senza uscita.
È quello che descrive Alan.

## Passato con la 0.7.0
| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.6.0 (da file, filtro acceso, senza accesso) | Filtro ancora acceso; Home, impostazioni e pagina del filtro dicono «Android blocca l'accesso alle notifiche: si sblocca in due passi» |
| Pagina del filtro | Riga 1 con «Consenti», riga 2 «Poi sblocca l'accesso» con «Apri» |
| Seguendo i passi a mano | «Consenti» → interruttore fermo e avviso di Android; «Apri» → informazioni dell'app → ⋮ → «Consenti impostazioni con limitazioni»; di nuovo «Consenti» → l'interruttore si accende, Android chiede conferma |
| Dopo l'accesso | «Funziona: N notifiche raccolte»; due promozioni raccolte; chat, errore della banca e chiamata persa restano |
| «Copia diagnosi» | Copiato e incollato in un campo: dodici righe, con «Installato da: … (file locale)» e «Passo che manca» |
| Chiusura forzata del launcher | Il servizio torna da solo: la promozione dopo viene raccolta |
| Riavvio dell'emulatore | Il filtro lavora senza aprire il launcher |
| Arresti improvvisi nel registro | Nessuno |

Schermate: [Home](schermate/notifiche-home-ristretto.png), [i due passi](schermate/notifiche-ristretto.png),
[avviso di Android](schermate/notifiche-avviso-android.png), [stato e diagnosi](schermate/notifiche-diagnosi.png).

## Trovato durante le prove
- Da Android 15 l'app **non può leggere** se le restrizioni sono attive o già tolte (errore di sicurezza). Si decide
  dalla provenienza dell'installazione, che invece si legge. Dopo lo sblocco e prima dell'accesso il launcher mostra
  ancora i due passi: per questo il primo dice «Se si accende hai finito».
- Nel menu Android scrive «Consenti impostazioni con limitazioni», nella schermata dell'accesso «impostazioni con
  restrizioni»: i testi del launcher li nominano tutti e due.

## Non provato
- Telefono vero, TCL, Android 16: se lì il blocco ha un altro nome o un'altra strada, la diagnosi lo dirà.
- Android 13 e 14, dove il blocco si legge in un altro modo (solo la regola, in automatico).
- Zapstore vero: provata una sessione senza provenienza dichiarata e una da «negozio»; quale delle due usi Zapstore non lo so.
- Risparmio energetico e avvio automatico del produttore.
