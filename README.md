# Ortix Launcher

Schermata iniziale per Android, essenziale e senza rete, con quello che serve di Nova: pagine, dock, cartelle, widget, ricerca,
pacchetti di icone, gesti da configurare, puntini di notifica, copia della disposizione. In più raccoglie le notifiche che
distraggono in un riassunto, e mostra quali app Ortix ci sono e quali mancano.

- [Intento, criteri e decisioni](docs/progetto.md)
- [Prove e limiti](docs/prove.md)

## Origine e licenza
Versione modificata e indipendente di [Fossify Launcher](https://github.com/FossifyOrg/Launcher) 1.10.0, con
[Fossify Commons](https://github.com/FossifyOrg/commons) 6.1.5 inclusa in `commons/`, di FossifyOrg e collaboratori (che derivano da
Simple Launcher di Tibor Kaputa). Licenza [GNU GPL 3.0](LICENSE), anche per le modifiche: chi riceve l'APK ha diritto al sorgente
corrispondente. Per i difetti di Ortix Launcher non rivolgersi a loro. Le modifiche sono di dicembre 2026 ed elencate in
[CHANGELOG.md](CHANGELOG.md).

## Compilare
    strumenti/compila.sh                 # prove e APK di rilascio (firmato se c'è ~/.config/ortix-launcher/firma.env)
