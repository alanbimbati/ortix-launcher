# Manutenzione di Ortix Launcher

## Compilare e provare
    strumenti/compila.sh        # prove automatiche e APK firmato in app/build/outputs/apk/release/

Aspetta da solo il turno del blocco condiviso, 10 GiB liberi e la batteria. JDK 21 (`~/Android/jdk-21`), Android SDK 36 (`~/Android/Sdk`), Gradle 9.3.1 dal wrapper; l'APK parte da Android 7.1 (SDK 25) dalla 0.9.0; vedi «Android 7» in [progetto.md](progetto.md).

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

## Cartella di Ortix
`app/src/main/java/it/ortix/centro/CentroOrtix.kt` è il client del contratto 2, copiato **senza modifiche** dal repo di Ortix: si aggiorna ricopiandolo e controllando la somma scritta in `stile-ortix/CONTRATTO-ORTIX-2.md`. Il resto sta in `copia/`: `Raccolta.kt` (regole, con prove), `CartellaOrtix.kt` (file e Ortix), `ui/SincronizzazioneActivity.kt` (pagina). Le preferenze che cominciano con `cartella_ortix_` non entrano nella copia. Intento e criteri in [ortix-cartella.md](ortix-cartella.md).

## Sfondi
I rami Ortix sono disegni vettoriali, le altre piante modelli in tre dimensioni resi con Blender; tutto scritto in Python, nessuna immagine di altri. Servono circa 1,2 GB, fuori dal repository:

    python3.13 -m venv ~/.cache/ortix-launcher/blender/v
    ~/.cache/ortix-launcher/blender/v/bin/pip install bpy==5.3.1 pillow==13.0.0 cairosvg==2.9.1
    strumenti/sfondi/rendi_tutte.sh cartella [nomi]                         # rese a 1440x3200, circa 3 minuti l'una con 4 thread
    python strumenti/sfondi/rami.py cartella [nomi]                        # i rami Ortix, disegnati: pochi secondi
    python strumenti/sfondi/componi.py cartella uscita [nomi] --app         # i due file per l'app e l'immagine finita
    python strumenti/sfondi/misura.py uscita app/src/main/assets/sfondi/sfondi.json --scrivi   # contrasti e velo dell'alfabeto

- `rami.py` ha i rami Ortix: a sinistra di 855 pixel su 1440 non deve arrivare niente, lì stanno i testi. `piante.py` ha una scena per pianta, `fondi.py` colori e luci del fondo, `base.py` ciò che è comune. Per una prova veloce: `genera.py pianta cartella 900 12 2`.
- Nell'app va la pianta (`.webp`, con la trasparenza) e una mappa del fondo di 160x160 (`.png`), che il telefono allarga alla misura dello schermo. L'immagine finita non va negli asset: `SfondiTest` fallisce se avanzano file o se la raccolta supera 8 MB.
- Per aggiungerne uno: la scena, il fondo, una voce in `sfondi.json`, poi i comandi qui sopra. Sotto 4,5 di contrasto si sposta la pianta o si abbassa la luce del fondo, non si scurisce tutto.

## Punti fragili
- **Sfondo in uso**: l'app riconosce il suo dal numero che Android dà a ogni sfondo. Se un produttore cambia quel numero da sé, i testi tornano a regolarsi come su una foto qualunque.
- **Archivio `apps.db`, schema 5**: se cambia serve una migrazione, altrimenti si perdono preferiti e cartelle. L'ordine dei preferiti sta nella colonna `top`.
- **Copia della disposizione**: il file ha un numero di versione; quelli vecchi si devono sempre leggere (`CopiaTest`).
- **Indirizzi degli APK** nel catalogo: contengono la versione. A ogni uscita di un'app Ortix vanno aggiornati, o «Scarica tutte» prende quella vecchia.
- **Tendina con un gesto**: usa un comando non documentato di Android, alcuni produttori lo tolgono.
- **Musica e notifiche** dipendono dall'accesso alle notifiche; un'app installata da file può richiedere «Consenti impostazioni con limitazioni».
- **Filtro delle notifiche**: regole e stato sono in `notifiche/Regole.kt`, senza Android, e si provano con `RegoleTest`. Sul telefono si prova con le app finte di `strumenti/prova-notifiche/` (vedi [notifiche.md](notifiche.md)). Le categorie di `Regole.URGENTI` non si tolgono mai senza la scelta «Raccogli proprio tutto».
- **Cartelle consigliate**: le regole sono in `home/Categorie.kt`, senza Android (`CategorieTest`). Senza Play Store molte app non dichiarano la categoria: per farle riconoscere si aggiunge il pacchetto a `Categorie.NOTE`. Vedi [cartelle.md](cartelle.md).
- **Feeder**: lo scorrimento di lato (a destra di suo, si sceglie in Gesti: `VersoFeeder`) apre Ortix Libreria con l'azione `dev.ortix.libreria.action.FEEDER` (`feeder/Libreria.kt`, solo il pacchetto con il certificato della Libreria). Il foglio che segue il dito è `feeder/Foglio.kt`; quando parte e quando si apre lo decide `Pannello` (`FeederTest`). Se la Libreria cambia azione o firma, il foglio mostra la scheda «manca». Vedi [feeder.md](feeder.md).
- **`applicationId`, chiave di firma e nome di `MainActivity`** non si cambiano mai.
