<div align="center">

# atak-it

**ATAK in Italian: a plugin that translates the ATAK-CIV user interface.<br>
Descriptions, settings, alerts and dialogs in Italian. Bloodhound, Geofence and friends keep their names.**

[🇮🇹 Italiano](README.md) · 🇬🇧 English

![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0--or--later-blue?style=for-the-badge)
![Status: not yet tested in ATAK](https://img.shields.io/badge/status-not_yet_tested-orange?style=for-the-badge)

![ATAK-CIV 4.6](https://img.shields.io/badge/ATAK--CIV-4.6-6b7d2b?style=flat-square)
![Translated strings](https://img.shields.io/badge/strings-3878-555?style=flat-square)
![No Gradle](https://img.shields.io/badge/builds-without_Gradle-555?style=flat-square)

[Screenshots](docs/CAPTURAS.md) · [Glossary](GLOSARIO.md)

<img src="docs/img/capturas/ajustes-bloodhound.png" width="100%" alt="ATAK-CIV Bloodhound settings translated by atak-it">

<img src="docs/img/capturas/menu-herramientas.jpg" width="100%" alt="ATAK-CIV tools menu translated by atak-it">

</div>

## Why

ATAK-CIV does not ship a Italian translation: with Android set to Italian it shows up in English.
**atak-it** adds a hand-made one:

- **3878 strings and 39 option lists**: settings, descriptions, alerts, dialogs and menus.
- **Tool names stay in English** (Bloodhound, Geofence, GeoChat, Data Package, Point Dropper, Range & Bearing, Red X,
  Quick Pic, Lasso, 9-Line, CASEVAC…). Generic names are translated (Contacts → Contatti, Routes → Percorsi). See the [glossary](GLOSARIO.md).
- **Works with Android set to Italian, English or any other language.** It recognises both the original text and ATAK's own machine translation.
- **ATAK is not modified.** It is a regular plugin.

It is the Italian sibling of [atak-es](https://github.com/antonigaudi/atak-es) and shares its code. **Do not
install both at once**: each one would try to impose its own language.

## How it works

A plugin cannot replace ATAK's resources, so it translates what is on screen. On load it reads `assets/it.json`
(translation by resource name), asks ATAK for the English and current-locale text of each resource and builds a
*visible text → Italian* map. Strings with placeholders (`Delete %s?`) become patterns. It then walks every ATAK
window (main activity, settings, dialogs, popup menus) and replaces each known text right before it is drawn. User
input fields are never touched.

The code is in [`plugin/src/main/java/it/atakit/plugin/`](plugin/src/main/java/it/atakit/plugin/).

## Install

It needs an ATAK build that accepts third-party plugins: the developer `atak.apk` from the ATAK-CIV 4.6 SDK accepts it
as is; the Google Play build only loads plugins signed through the TAK Product Center ([tak.gov](https://tak.gov/)).

1. Install `build/atak-it.apk` on the device: open the file on the phone, or run `adb install build/atak-it.apk`.
2. In ATAK, open **☰** → **Plugins**. If the list is empty, tap the refresh button and **OK**.
3. Tick **ATAK in italiano** and tap **Load**.

## Build

No Gradle: Android SDK build tools, a JDK 11+ (`JAVA_HOME`) and `main.jar` from the ATAK-CIV 4.6 SDK in `sdk/main.jar`.

```bash
./compilar.sh              # builds build/atak-it.apk
herramientas/probar.sh     # validates the translation and tests the dictionary
```

## Improving the translation

Everything is in [`traduccion/it.json`](traduccion/it.json). Each string has the original (`en`), the reviewed
Spanish translation from atak-es (`es`, for reference only) and the Italian one (`it`). Edit `it`, run
`herramientas/probar.sh` and rebuild. The checks fail if a translation does not keep the original's placeholders
(`%s`, `%1$d`…) or if the same English text is translated in two different ways.

## Limitations

- **Not yet tested in ATAK.** The code is the same as atak-es, which has been tested, but some Italian strings may
  not fit or may read badly in context.
- Toasts are drawn by Android 11+ outside ATAK and are not translated.
- Text rendered inside the map (map widgets) is not translated.
- Styled text (bold in some dialogs) loses its styling.
- Only for ATAK-CIV 4.6.0.5. With other versions, new strings stay in English.

## License

[GPL-3.0-or-later](LICENSE). ATAK-CIV is by the TAK Product Center; this project is not affiliated with or endorsed by
them.
