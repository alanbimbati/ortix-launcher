# Prove di Ortix Launcher 0.4.0

27 dicembre 2026, emulatore Android 15 AOSP senza Google, 1080×2340, 102 app finte oltre a quelle di Android. **Non provato su un telefono vero.**

APK: `consegna/OrtixLauncher-0.4.0.apk` (non nel commit), versionCode 4, SHA-256
`486f11dd34602447ecc1e9464990bea589686db86947e5398bd687cc704208af`.

## Automatiche
42 su 42 (`strumenti/compila.sh`). Nuovi: ogni app dell'elenco Ortix ha «Ortix» nel nome; ogni sfondo ha i suoi due file e nessun file avanza; la raccolta sta sotto 8 MB; la pianta ha l'altezza giusta in piedi e in orizzontale.

## Sull'APK finale

| Prova | Esito |
| --- | --- |
| Aggiornamento dalla 0.3.0 | Preferiti conservati, nello stesso ordine; compare la proposta degli sfondi |
| Anteprima, scorrendo tutti e 17 avanti e indietro | Bene, nessuna chiusura improvvisa |
| Ramo Ortix in Home e blocco; Ramo Ortix, Primo germoglio e Pieno giorno nella Home | Bene, con l'avviso prima di sostituire |
| Onda dell'alfabeto su Ramo Ortix, notifica di un'app | Si leggono |
| Caratteri al doppio con musica, su uno sfondo scuro e uno chiaro | Si leggono: un velo copre tutta la Home |
| Memoria (PSS) | Circa 92 MB subito dopo l'anteprima, 41 MB dopo la pulizia di Android |

Alfabeto percorso in giù e in su, con Ramo Ortix: 3 fotogrammi lenti su 305 al primo giro, 0 su 306 al secondo; 99 su 100 entro 31 ms. L'emulatore usa la scheda grafica del computer: **su un telefono i numeri saranno diversi.**

## Sulle versioni subito prima
Rispetto a queste l'APK finale cambia nel velo con i caratteri grandi, nelle miniature e in un testo; con quelle della prima parte della giornata anche nei sette rami aggiunti e nei margini con l'alfabeto a sinistra.

| Prova | Esito |
| --- | --- |
| Prima installazione, in inglese | Bene |
| Gli altri quattro rami Ortix nella Home, onda su Filo su carta | Bene |
| Alfabeto a sinistra con musica, tema scuro, orizzontale, pagina App Ortix | Bene |
| Solo Home, solo blocco | L'altro sfondo resta com'era. Circa mezzo secondo per metterli tutti e due |
| Anteprima confrontata con lo sfondo messo | Coincidono: differenza media sotto 0,5 su 255 |
| Tablet 1600×2560, in piedi e in orizzontale | Bene |
| Sfondo cambiato da un'altra app | Riconosciuto: tornano i margini e il velo normali |
| Musica ed evento insieme | Bene |

## Contrasto
Calcolato da `strumenti/sfondi/misura.py` sull'immagine a 1080×2340, com'è e ingrandita come fa Android, contro la media di ciò che sta dietro ogni lettera. Vale il punto peggiore; l'ombra dei testi non è contata. L'obiettivo è 4,5.

| Sfondo | Orologio | Nomi | Notifiche | Alfabeto | Onda |
| --- | --- | --- | --- | --- | --- |
| Ramo Ortix | 8,1 | 8,1 | 8,1 | 4,7 | 5,3 |
| Primo germoglio | 5,3 | 5,4 | 5,4 | 4,6 | 5,5 |
| Piste | 12,6 | 12,1 | 12,1 | 5,4 | 4,7 |
| Filo di luce | 14,5 | 13,6 | 13,6 | 6,7 | 9,4 |
| Intreccio | 15,2 | 6,2 | 6,3 | 5,8 | 5,6 |
| Pieno giorno | 13,7 | 10,5 | 10,6 | 5,4 | 9,6 |
| Filo su carta | 14,4 | 13,6 | 13,7 | 8,9 | 10,7 |
| Passiflora | 8,0 | 7,7 | 7,7 | 4,7 | 8,3 |
| Edera | 8,3 | 8,7 | 8,7 | 4,6 | 7,9 |
| Glicine | 11,8 | 7,9 | 8,0 | 4,7 | 8,5 |
| Monstera | 7,2 | 7,5 | 7,0 | 7,1 | 10,5 |
| Felce | 6,9 | 5,4 | 5,4 | 4,7 | 9,6 |
| Gelsomino | 11,2 | 7,2 | 7,3 | 4,6 | 7,5 |
| Vite | 7,9 | 5,0 | 4,9 | 5,0 | 8,1 |
| Circuito | 11,9 | 6,6 | 6,1 | 4,8 | 6,3 |
| Campanule | 10,5 | 7,1 | 7,2 | 4,8 | 6,8 |
| Fino al cielo | 10,3 | 4,5 | 4,6 | 4,7 | 5,3 |

La misura è una media: un puntino bianco del disegno può capitare accanto a una lettera chiara. Non vale per i caratteri oltre 1,3 volte, dove interviene il velo.

## Difetti trovati e corretti
- Le miniature a volte restavano vuote.
- L'anteprima era un po' meno larga dello sfondo vero, perché Android lo ingrandisce del 10%.
- Il pannello degli sfondi copriva la domanda «Dove vuoi usarlo?».
- Con l'alfabeto a sinistra si tagliavano nomi e pulsante del brano successivo.
- Con i caratteri al doppio i testi finivano sulle foglie chiare.

## Da guardare su un telefono vero
- Sfondi: ritaglio, ingrandimento e schermata di blocco cambiano da un produttore all'altro.
- TalkBack acceso: nomi e descrizioni («Ramo Ortix, sfondo 1 di 17») sono stati letti con uiautomator, i suoi gesti no.
- Vibrazione dell'alfabeto e gesto Indietro sullo stesso bordo.
- «Scarica tutte», scorciatoie, lettori di musica, calendari e app di messaggi veri.

Le altre funzioni sono state provate sulla 0.3.0 (vedi la storia di questo file) e non sono cambiate.
