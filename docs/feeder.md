# Pannello del Feeder (attività 107)

- **Gesto:** dalla Home, scorrere verso **sinistra** su un punto vuoto. Sulle righe dei preferiti lo scorrimento
  di lato apre già la carta dell'app, e il widget e la musica tengono i loro tocchi. Il gesto si cambia o si
  spegne da «Gesti».
- **Pannello:** entra da destra sopra la Home; si chiude con Indietro, «Chiudi» o scorrendo a destra.
  «Gruppi» sceglie quali mostrare (nessuno = tutti; un gruppo comprende i sottogruppi). Ogni scheda apre il
  Feeder dentro Ortix Libreria (`dev.ortix.libreria.action.FEEDER`).
- **Sorgente:** solo **dati inventati**, e il pannello lo dice. Non legge le notifiche di Android e non chiede
  permessi nuovi.
- **Collegamento vero:** da fare dopo l'approvazione del contratto proposto in `docs/feeder.md` di Ortix Libreria
  (`ContentProvider` in sola lettura, chiamante controllato per pacchetto e certificato). Con dati inventati non si
  passano articolo né gruppo a Libreria.
- **Non è una release:** finché la sorgente è di prova, non va distribuito.
