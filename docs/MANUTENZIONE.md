# Manutenzione di Ortix Launcher

## Compilare e provare
    strumenti/compila.sh        # prove automatiche e APK firmato in app/build/outputs/apk/release/

Aspetta da solo il turno del blocco condiviso, 8 GB liberi e la batteria. JDK 21 (`~/Android/jdk-21`), Android SDK 36 (`~/Android/Sdk`), Gradle 9.3.1 dal wrapper; l'APK parte da Android 8 (SDK 26).

**Firma**: la chiave e la sua password stanno in `~/.config/ortix-launcher/`, mai nel repository. Senza quella chiave nessuno può più aggiornare l'app: va tenuta in una copia sicura.

## Versioni
Librerie e strumenti hanno una versione fissa in `gradle/libs.versions.toml`, e solo lì. Quello che non passa da Gradle è in [componenti.json](componenti.json). Per alzarne una: cambiarla, lanciare `compila.sh`, rifare in emulatore l'aggiornamento dalla versione precedente.

## Riportare le novità di Fossify
- `upstream` è `FossifyOrg/Launcher`, in sola lettura (`git remote set-url --push upstream vietato`). La nostra partenza è il commit `f077a17`, cioè il tag 1.10.0 (`2191e640`) senza i file di pubblicazione. Le due storie non sono collegate: niente `merge`, si riporta la singola correzione.
- Launcher: `git fetch upstream --tags`, poi `git diff 1.10.0 <nuovo tag> -- <file>` e si applica a mano ciò che serve.
- Commons sta in `commons/`, copiata dal tag 6.1.5 di `FossifyOrg/commons`: stesso metodo, da una copia a parte.
- Contano soprattutto le correzioni a `commons/`, archivio, widget e permessi. Quelle alla griglia, al dock e alle pagine non ci riguardano: la nostra Home è un'altra.

## Dove sta che cosa
Codice nostro in `it.ortix.launcher`. Nel codice di Fossify abbiamo riscritto `MainActivity` e `SettingsActivity`, che tengono il nome per non far scegliere di nuovo l'app Home, e cambiato colori e tema in `commons/`. Tutto il resto: `git diff f077a17 -- commons app/src/main/kotlin/org`.

App Ortix, nomi, indirizzi e APK stanno in `app/src/main/assets/app-ortix.json`.

## Punti fragili
- **Archivio `apps.db`, schema 5**: se cambia serve una migrazione, altrimenti si perdono preferiti e cartelle. L'ordine dei preferiti sta nella colonna `top`.
- **Copia della disposizione**: il file ha un numero di versione; quelli vecchi si devono sempre leggere (`CopiaTest`).
- **Indirizzi degli APK** nel catalogo: contengono la versione. A ogni uscita di un'app Ortix vanno aggiornati, o «Scarica tutte» prende quella vecchia.
- **Tendina con un gesto**: usa un comando non documentato di Android, alcuni produttori lo tolgono.
- **Musica e notifiche** dipendono dall'accesso alle notifiche; un'app installata da file può richiedere «Consenti impostazioni con limitazioni».
- **`applicationId`, chiave di firma e nome di `MainActivity`** non si cambiano mai.
