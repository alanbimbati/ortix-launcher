# Ortix Launcher

Schermata iniziale per Android quasi vuota: l'ora, pochi preferiti e, sul bordo, l'alfabeto per arrivare a tutte le altre app con un
pollice. Le notifiche si leggono accanto alle app; quelle che distraggono restano raccolte in un riassunto. Musica e prossimo evento
compaiono da soli quando servono. Diciassette sfondi di rami Ortix e piante rampicanti,
disegnati per lasciare liberi i testi. Non ha il permesso di usare la rete.

- [Intento, criteri e decisioni](docs/progetto.md)
- [Prove e limiti](docs/prove.md)
- [Manutenzione](docs/MANUTENZIONE.md)

## Origine e licenza
Versione modificata e indipendente di [Fossify Launcher](https://github.com/FossifyOrg/Launcher) 1.10.0, con
[Fossify Commons](https://github.com/FossifyOrg/commons) 6.1.5 inclusa in `commons/`, di FossifyOrg e collaboratori (che derivano da
Simple Launcher di Tibor Kaputa). Licenza [GNU GPL 3.0](LICENSE), anche per le modifiche: chi riceve l'APK ha diritto al sorgente
corrispondente. Per i difetti di Ortix Launcher non rivolgersi a loro. Le modifiche sono di dicembre 2026 ed elencate in
[CHANGELOG.md](CHANGELOG.md).

## Le app Ortix
L'elenco sta in un solo file, [app-ortix.json](app/src/main/assets/app-ortix.json). Per pubblicarne una basta riempire `indirizzo`, `apk` e `mb`:
finché è vuoto l'app compare come «In arrivo», senza pulsante. Un test controlla che nessun pulsante porti a un indirizzo vuoto
e che ogni nome contenga «Ortix».

## Gli sfondi
Opere originali fatte con il codice: i rami Ortix disegnati con la foglia dei loghi, le altre piante modellate e rese in 3D. Tutto in [strumenti/sfondi](strumenti/sfondi). Come rifarli: [manutenzione](docs/MANUTENZIONE.md#sfondi).

## Compilare
    strumenti/compila.sh                 # prove e APK di rilascio (firmato se c'è ~/.config/ortix-launcher/firma.env)
