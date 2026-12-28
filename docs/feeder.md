# Pannello del Feeder (attività 107)

- **Gesto:** dalla Home, scorrere verso **sinistra** su un punto vuoto. Sulle righe dei preferiti lo scorrimento
  di lato apre già la carta dell'app, e il widget e la musica tengono i loro tocchi. Il gesto si cambia o si
  spegne da «Gesti».
- **Pannello:** entra da destra sopra la Home; si chiude con Indietro, «Chiudi» o scorrendo a destra.
  «Gruppi» sceglie quali mostrare (nessuno = tutti; un gruppo comprende i sottogruppi). Ogni scheda apre il
  Feeder dentro Ortix Libreria (`dev.ortix.libreria.action.FEEDER`).
- **Sorgente:** l'elenco in sola lettura di Ortix Libreria (`content://dev.ortix.libreria.feeder/v1`), solo
  identificativo, titolo, stato e gruppo di ciò che la persona ha scelto in Libreria (Feeder → Ortix → «Mostra
  nel Launcher»). Il Launcher legge soltanto se il fornitore appartiene a `dev.ortix.libreria` firmata con il suo
  certificato; Libreria risponde soltanto al Launcher firmato con il suo. Niente rete, niente notifiche di
  Android, nessun permesso nuovo.
- **Stati:** Libreria assente, vecchia o non autentica; elenco spento; elenco pronto (i titoli sono quelli
  dell'ultima apertura del Feeder in Libreria, e il pannello lo scrive).
- **Build di prova:** un Launcher di prova accetta anche `dev.ortix.libreria.debug` firmata come lui.
- **Provato su emulatore** (Android 15, APK release firmati, dati inventati): gesto, pannello, lettura
  dalla Libreria firmata, finta Libreria ignorata, apertura sull'articolo, preferiti conservati
  nell'aggiornamento da 0.4.0. Non ancora su un telefono.
