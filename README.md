# BPM Playlist Generator

Live: https://bpm-playlist-maker.pages.dev/

## Wat het doet

Kies een tempobereik (BPM), genre en uitgavejaar en krijg een lijst nummers die daarbij past, bedoeld voor joggen en sporten. Je kunt de lijst sorteren en aanpassen en daarna als CSV downloaden of de Spotify-links in één keer kopiëren. De site is beschikbaar in NL, EN, FR en DE.

## Databronnen

De site bevat 530.586 nummers (titel, artiest, BPM, genre, jaar, Spotify-ID), lokaal samengevoegd en ontdubbeld uit drie open datasets:

- [Almost a million Spotify tracks](https://zenodo.org/records/11453410) (Zenodo, CC BY 4.0)
- [Spotify Tracks Dataset](https://huggingface.co/datasets/maharshipandya/spotify-tracks-dataset) (maharshipandya, BSD)
- [Embeat 45M Spotify Tracks](https://github.com/gdstudio-org/Embeat) (GD Studio, CC BY-NC 4.0, gebruikt met toestemming van de maker)

BPM-waarden zijn schattingen en kunnen dubbel of half tempo zijn. De lijst loopt tot en met 2025. Bronvermelding staat in de voettekst van de site.

## Waarom geen Spotify-koppeling

Een koppeling (inloggen en direct een playlist aanmaken) bestond even, maar is verwijderd. Een Spotify-app in development mode laat maar 5 handmatig toegevoegde gebruikers toe en vraagt een Premium-abonnement van de app-eigenaar. Voor een openbare site is dat onwerkbaar. Een login zou bovendien tokens en externe verbindingen met zich meebrengen. In plaats daarvan werkt de site met een CSV en een knop "Kopieer Spotify-links": plak ze in een lege afspeellijst in de Spotify-app op de computer.

## Veiligheid

- **Statische site:** geen server-code, database, accounts, wachtwoorden of geheimen. Er valt niets te hacken of te lekken.
- **Geen externe koppelingen:** alle scripts, stijlen en data komen van de eigen site. De Content-Security-Policy (`public/_headers`) staat alleen `connect-src 'self'` toe, dus de pagina kan geen gegevens naar derden sturen. Je concept blijft in je eigen browser.
- **Geen dependencies:** de site draait zonder npm-pakketten of externe bibliotheken en laadt geen scripts van derden. Alleen de bouwscripts (`tools/`) gebruiken lokaal Node en Python (pandas), en `wrangler` voor lokaal testen.
- **Veilige weergave:** de UI gebruikt `textContent` (geen `innerHTML`) en de CSV-export neutraliseert formule-injectie.

## Bouwen en testen

```bash
node tools/build-pages.mjs   # genereert de pagina's uit src/ en tools/content/
npm test                     # unit-tests
npx wrangler pages dev public
```

## Android-app

In `android-app/` staat een kleine app voor telefoon en tablet die de live site opent. Wijzigingen aan de site komen dus vanzelf mee. Details en uitbrengen: [android-app/README.md](android-app/README.md).
