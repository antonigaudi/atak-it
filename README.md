<div align="center">

# atak-it

**ATAK in italiano: un plugin che traduce l'interfaccia di ATAK-CIV.<br>
Descrizioni, impostazioni, avvisi e finestre di dialogo in italiano. Bloodhound, Geofence e compagnia mantengono il loro nome.**

🇮🇹 Italiano · [🇬🇧 English](README.en.md)

![Licenza: GPL-3.0](https://img.shields.io/badge/licenza-GPL--3.0--or--later-blue?style=for-the-badge)
![Stato: da provare in ATAK](https://img.shields.io/badge/stato-da_provare-orange?style=for-the-badge)

![ATAK-CIV 4.6](https://img.shields.io/badge/ATAK--CIV-4.6-6b7d2b?style=flat-square)
![Testi tradotti](https://img.shields.io/badge/testi-3878-555?style=flat-square)
![Senza Gradle](https://img.shields.io/badge/compila-senza_Gradle-555?style=flat-square)

[Screenshot](docs/CAPTURAS.md) · [Glossario](GLOSARIO.md) · [Come funziona](#come-funziona) · [Compilare](#compilare) · [Limitazioni](#limitazioni)

<img src="docs/img/capturas/ajustes-bloodhound.png" width="100%" alt="Impostazioni di Bloodhound in ATAK-CIV tradotte in italiano da atak-it">

<img src="docs/img/capturas/menu-herramientas.jpg" width="100%" alt="Menu strumenti di ATAK-CIV in italiano">

</div>

## L'idea

ATAK-CIV non include l'italiano: con Android in italiano si vede in inglese. **atak-it** aggiunge una traduzione fatta a mano:

- **3878 testi e 39 elenchi di opzioni** tradotti: impostazioni, descrizioni, avvisi, finestre di dialogo e menu.
- **I nomi degli strumenti non si traducono**: Bloodhound, Geofence, GeoChat, Data Package, Point Dropper,
  Range & Bearing, Red X, Quick Pic, Lasso, 9-Line, CASEVAC… I termini generici sì: *Contacts → Contatti*,
  *Routes → Percorsi*, *Settings → Impostazioni*. I criteri sono nel [glossario](GLOSARIO.md).
- **Funziona con Android in italiano, in inglese o in qualsiasi altra lingua.** Il plugin riconosce sia il testo
  originale sia l'eventuale traduzione automatica inclusa in ATAK, e in entrambi i casi mette la sua.
- **Non modifica ATAK.** È un plugin normale; si carica o si scarica da *Impostazioni → Plugin*.

È il fratello italiano di [atak-es](https://github.com/antonigaudi/atak-es) e usa lo stesso codice. **Non installare
i due insieme**: ognuno cercherebbe di imporre la propria lingua.

## Come funziona

Un plugin di ATAK non può sostituire le risorse dell'applicazione, quindi il plugin traduce ciò che appare sullo schermo:

1. Al caricamento legge `assets/it.json` (la traduzione per nome di risorsa) e chiede ad ATAK quale testo ha ogni
   risorsa in inglese e nella lingua del dispositivo. Con questo costruisce un dizionario *testo visibile → italiano*.
2. I testi con segnaposto (`Delete %s?`, `Downloading %1$s from %2$s`) diventano modelli, così vengono tradotti
   anche i messaggi che contengono nomi di file, nominativi o numeri.
3. Percorre tutte le finestre di ATAK (la principale, le impostazioni, le finestre di dialogo e i menu a comparsa) e
   sostituisce ogni testo che ha una traduzione **subito prima che venga disegnato**. Ciò che scrive l'utente non viene toccato.

Il codice è in [`plugin/src/main/java/it/atakit/plugin/`](plugin/src/main/java/it/atakit/plugin/).

## Installare

Serve una versione di ATAK che accetti plugin di terze parti:

- **ATAK-CIV di sviluppo** (l'`atak.apk` incluso nell'SDK di ATAK-CIV 4.6): accetta il plugin così com'è.
- **ATAK-CIV da Google Play**: carica solo plugin firmati dal TAK Product Center, quindi il plugin dovrebbe passare
  per il loro processo di firma ([tak.gov](https://tak.gov/)).

1. Installa `build/atak-it.apk` sul telefono (aprendolo dal gestore file o con `adb install build/atak-it.apk`).
2. Apri ATAK e tocca **☰** → **Plugins**. Se l'elenco è vuoto, premi il pulsante di aggiornamento e poi **OK**.
3. Seleziona la casella di **ATAK in italiano** e premi **Load**.

## Compilare

Si compila senza Gradle, con gli strumenti dell'Android SDK. Servono:

- Android SDK con `build-tools` e una piattaforma (`ANDROID_HOME`, per impostazione predefinita `~/Android/Sdk`).
- Un JDK 11 o superiore (`JAVA_HOME`).
- Il `main.jar` dell'SDK di ATAK-CIV 4.6, copiato in `sdk/main.jar` (o indicato con `ATAK_MAIN_JAR`).

```bash
./compilar.sh              # genera build/atak-it.apk
herramientas/probar.sh     # valida la traduzione e prova il dizionario
```

## Migliorare la traduzione

È tutto in [`traduccion/it.json`](traduccion/it.json). Ogni testo ha l'originale (`en`), la traduzione spagnola
revisionata di atak-es (`es`, solo come riferimento) e quella italiana (`it`). Modifica `it`, esegui
`herramientas/probar.sh` e ricompila. I controlli falliscono se una traduzione non ha gli stessi segnaposto
(`%s`, `%1$d`…) dell'originale o se lo stesso testo inglese è tradotto in due modi diversi.

## Limitazioni

- **Non è ancora stato provato in ATAK.** Il codice è quello di atak-es, che è stato provato, ma la traduzione
  italiana può avere testi che non entrano nello spazio disponibile o che nel contesto suonano male.
- **I messaggi a comparsa (toast)** da Android 11 vengono disegnati dal sistema, fuori da ATAK, e non si traducono.
- **Ciò che viene disegnato dentro la mappa** non si traduce.
- Solo per **ATAK-CIV 4.6.0.5**. Con altre versioni, i testi nuovi restano in inglese.

## Crediti e licenza

[ATAK-CIV](https://tak.gov/), del TAK Product Center, pubblicato con licenza GPL-3.0. Questo progetto non è
affiliato né approvato dal TAK Product Center. Licenza: [GPL-3.0-or-later](LICENSE).
