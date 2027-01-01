# BPM Playlist Generator als app (Android-telefoon en -tablet)

Kleine APK (Android 7 en hoger) die https://bpm-playlist-maker.pages.dev opent, in de taal van het toestel of de laatst gekozen taal. Ze heeft internet nodig.

Downloaden: https://github.com/vandaelmarc/LAB160---BPM-playlist-generator/releases/latest. Android vraagt een keer toestemming om apps uit deze bron te installeren.

- `src/` de app zelf: `Main.java` toont de site, `Updater.java` haalt nieuwe versies op bij de Releases op GitHub
- `assets/app.js` laat de knoppen "Kopieer Spotify-links" en "Download als CSV" via Android lopen
- `res/values*/strings.xml` de teksten van de app zelf in EN, NL, FR en DE
- `RELEASE.md` de tekst bij elke release
- `build.sh` bouwt `LAB160-BPM.apk`

Andere websites (Spotify, YouTube, Buy Me a Coffee) openen buiten de app.

## Uitbrengen op GitHub

Verhoog `versionCode` en `versionName` in `AndroidManifest.xml` en push naar main: GitHub bouwt en ondertekent de APK en zet hem bij Releases (te volgen bij **Actions**, **APK uitbrengen**). Bestaat de versie al, dan gebeurt er niets. Een nieuwe APK is enkel nodig als er iets in `android-app/` verandert.

Geïnstalleerde apps zoeken bij het openen, hoogstens om de zes uur, naar een nieuwe versie. Vanaf Android 12 installeert die zich kort nadat je de app verlaat. Lukt dat niet, of is het toestel ouder, dan staat onderaan een gele balk om bij te werken.

Eenmalig nodig, bij Settings, Secrets and variables, Actions:

- `APK_SLEUTEL`: inhoud van `sleutel.jks` als base64 (op de Mac: `base64 -i sleutel.jks | pbcopy`)
- `APK_WACHTWOORD`: het wachtwoord van de sleutel

Bewaar de sleutel goed: zonder dezelfde sleutel kan een geïnstalleerde app niet bijgewerkt worden.

Android waarschuwt bij het installeren als `targetSdkVersion` te ver achterloopt op het toestel. Die staat nu op 36 (Android 16): kijk dit elk jaar na.

## Zelf bouwen (Ubuntu/Debian)

De sleutel staat bewust niet in deze openbare repo. Zet hem in `android-app/` en geef het wachtwoord mee:

    KS_PASS=... android-app/build.sh
