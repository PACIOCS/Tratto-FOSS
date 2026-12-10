# Tratto (versione libera)

<!-- avviso-build-esterna -->
> **Build non ufficiale.** Questa repository pubblica contiene una versione di Tratto compilata e distribuita esternamente: non è la versione originale. La versione ufficiale è mantenuta in un repository separato.
<!-- /avviso-build-esterna -->

App Android per prendere appunti a mano su tablet con la penna: quaderni, lavagna infinita, testo, forme, audio e PDF.

Questa è la **versione libera** di [Tratto](https://github.com/PACIOCS/Tratto), pensata per F-Droid: contiene solo codice libero, nessuna libreria proprietaria e non usa internet. Rispetto alla versione completa:
- non c'è la conversione della scrittura a mano in testo, e la ricerca trova solo il testo scritto da tastiera;
- al posto della scansione dei documenti c'è la foto dalla fotocamera, raddrizzata e inserita come pagina.

Le due versioni si possono installare insieme: hanno identificativi diversi (`dev.paciocs.tratto.foss` per questa) e note separate. Per spostare le note da una all'altra usa il backup ZIP.

**Versione attuale: 0.6.** Scarica l'APK dalle [Release](../../releases). Le novità di ogni versione sono in [CHANGELOG.md](CHANGELOG.md).

## Funzioni

### Scrittura
- **Penne:** 10 tipi (biro, stilografica, pennello, pennarello, matita, gesso, arcobaleno, galassia, glitter, neon), tavolozza completa, spessori regolabili, penne preferite, sensibilità alla pressione.
- **Palm rejection:** con la penna attiva il dito serve solo a scorrere e zoomare, e il palmo appoggiato viene ignorato. Il tasto laterale della penna fa da gomma.
- **Evidenziatore** sotto l'inchiostro, con linea dritta automatica.
- **Gomme:** parziale, tratto intero o solo evidenziatore.
- **Forme precise:** linee, frecce, rettangoli, triangoli, cerchi, ellissi e poligoni riconosciuti a fine tratto.
- **Lazo:** sposta, ridimensiona, ruota, copia, duplica, ricolora ed elimina la selezione.
- **Righello** spostabile e ruotabile, con scala in centimetri e angolo.
- **Puntatore laser**, **finestra di zoom** per scrivere ingrandito, annulla e ripeti anche con tocco a due o tre dita.

### Testo
- Caselle di testo ridimensionabili, allineate da sole alle righe e ai quadretti del foglio.
- Barra di formattazione sopra la tastiera: font, grandezza, colore, grassetto, corsivo, sottolineato, barrato, evidenziatore, liste (di controllo, puntate, numerate), rientri e allineamento.

### Fogli
- **56 modelli** in 9 categorie: righe, quadretti, puntini, quaderni di scuola, lavagne da gesso, planner, verbali, habit tracker, pentagramma, tablatura, storyboard, fumetti e altro.
- **Lavagna infinita** che si allarga in tutte le direzioni.
- 12 colori di carta e 5 formati di pagina, modello predefinito e apertura rapida delle nuove note.
- Scorrimento verticale o orizzontale delle pagine, due note affiancate.

### Note e libreria
- Materie e divisori per organizzare le note, con selezione multipla e trascinamento.
- Ricerca nel titolo e nel testo scritto da tastiera.
- Registrazione audio sincronizzata con la scrittura.
- Foto dei documenti dalla fotocamera, importazione ed esportazione PDF, condivisione come immagine.
- Backup e ripristino di tutte le note in un file ZIP.

### Aspetto
- Modalità chiara o scura, con inversione dei colori dei fogli che mantiene le tinte.
- Barra degli strumenti spostabile, con 8 posizioni di aggancio.
- Impostazioni complete per penna, forme, gesti, pagine e audio.

## Installazione

1. Scarica l'ultimo `Tratto-X.Y.apk` dalle [Release](../../releases).
2. Aprilo sul tablet e consenti "Installa app sconosciute" quando Android lo chiede.
3. Le nuove versioni si installano sopra le vecchie e le note restano.

Requisiti: Android 10 o successivo. Non servono i servizi Google Play.

## Compilare dal codice

Serve il JDK 21 e l'Android SDK (compileSdk 37). Il percorso dell'SDK va in `local.properties`:

```properties
sdk.dir=C:/Users/<utente>/AppData/Local/Android/Sdk
```

Poi:

```sh
./gradlew assembleRelease                  # APK senza firma, come lo compila F-Droid
./gradlew assembleRelease -PsignWithDebug  # APK firmato con la chiave di debug, installabile
```

L'APK esce in `app/build/outputs/apk/release/`.

### Struttura

- Java puro, senza AndroidX. Package `dev.paciocs.tratto`, minSdk 29.
- Una sola dipendenza, libera: androidx.graphics (Apache 2.0) per l'inchiostro a bassa latenza. Niente servizi Google Play.
- Il codice è in `app/src/main/java/dev/paciocs/tratto/`. I file principali:
  - `CanvasView` e `Renderer`: la tela e il disegno;
  - `EditorActivity`: l'editor;
  - `MainActivity`: la libreria;
  - `Templates`: i modelli di carta;
  - `NoteStore`: il salvataggio;
  - `DocScanner`: la foto dalla fotocamera;
  - `Ink`: l'indice per la ricerca.
- I testi per F-Droid sono in `fastlane/metadata/android/`, la ricetta di compilazione in `fdroid/`.

## Licenza

Rilasciato con licenza [MIT](LICENSE).
