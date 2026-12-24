# Fragrance Vault

Fragrance Vault is an Android app for people who collect fragrances. Keep track of the bottles you own and the ones you want, log what you wear, and look up any fragrance in a shared catalogue.

Built by Youssef Abdelkawy.

## Features

**Collection**
- A shelf of every bottle you own, with full bottles, samples and decants kept apart
- A wishlist with priorities, personal notes, a blind-buy score and a running total. It tells you when a wishlist item is similar to something you already own
- Move a wishlist item to your shelf once you buy it
- Collection stats: estimated value, favourite accords and houses, average longevity and sillage, and the season your collection suits best

**Daily wear**
- A Home dashboard that suggests something from your shelf for today, based on the season and what you haven't worn lately
- A wear log with compliments and notes, plus your streak, most-worn and most-complimented fragrances

**Discovery**
- Search the catalogue by name, house, perfumer, note or accord, and filter by gender, season, longevity and sillage
- Compare two fragrances side by side
- Fragrance pages with the note pyramid, accords, performance, best seasons and the country of origin on a world map
- Add a bottle by scanning its barcode. The first person to scan a barcode links it to the right fragrance for everyone

**Profile**
- A scent passport that maps every country your collection comes from
- Eleven badges for collecting, exploring and wearing
- Guest mode for trying the app, with a way to keep everything by creating an account later

**Community catalogue**
- Anyone can submit a fragrance that's missing from the catalogue
- Admins review submissions, edit them and approve or reject them. Admin access is granted by email from inside the app

## Install

Download the latest APK from [Releases](https://github.com/YoussefAbdelkawy/fragrance-vault/releases) and open it on your phone. Android will ask you to allow installs from your browser or file manager the first time.

Requires Android 7.0 or newer.

## Tech stack

- Kotlin and Jetpack Compose with Material 3, in a single activity using type-safe Navigation Compose routes
- Firebase Authentication (Google, email and anonymous) and Cloud Firestore
- Credential Manager for Google sign-in
- Google Play services code scanner for barcodes, so the app never needs the camera permission
- Coil for images
- An offline world map drawn from Natural Earth data, with no WebView and no network calls
- Roborazzi and Robolectric screenshot tests, and JUnit tests for the collection, wear and badge logic
- GitHub Actions for builds, tests, lint, screenshots and signed releases

## Project structure

```
app/src/main/java/com/joecode/fragrancevault/
  data/        Firestore repositories, models and pure logic (stats, badges, search, wears)
  ui/theme/    Design tokens: colours, type, spacing, shapes, motion
  ui/          One package per screen (home, collection, search, detail, add, submit, profile, admin, auth)
docs/DESIGN.md The design rules every screen follows
firestore.rules Suggested security rules
```

## Building from source

1. Clone the repository and open it in Android Studio.
2. Download `google-services.json` for the Android app `com.joecode.fragrancevault` from the Firebase console and put it in `app/`. The file is ignored by Git and must never be committed.
3. Add your debug SHA-1 to the Firebase project so Google sign-in works: `./gradlew signingReport`.
4. Run the `app` configuration.

Tests:

```
./gradlew testDebugUnitTest
```

Screenshot tests render the main screens with sample data. To save the images in `app/build/outputs/roborazzi`, run:

```
./gradlew testDebugUnitTest -Proborazzi.test.record=true
```

## Catalogue automation

The catalogue looks after itself. `tools/catalogue-bot` runs in GitHub Actions every six hours and whenever the rules or the starter catalogue change. Each run it:

- publishes `firestore.rules` to Firebase,
- adds any starter-catalogue fragrance the database is missing,
- checks community submissions: complete ones are published, duplicates fill in missing details on the existing entry, and the rest are rejected with a reason,
- applies corrections once two different users suggest the same value.

It needs one repository secret, `FIREBASE_SERVICE_ACCOUNT`, holding the JSON key from Firebase console, Project settings, Service accounts, Generate new private key. The app also ships the starter catalogue inside the APK, so it has fragrances to show even before the bot first runs.

## Releases

Pushing a tag such as `v1.0.0` runs the release workflow. It builds a signed APK and attaches it to a GitHub release, along with its SHA-256 checksum. The workflow reads the Firebase config and the signing key from repository secrets; see `.github/workflows/release.yml` for the list.

## Design

The look and feel follow the permanent rules in [docs/DESIGN.md](docs/DESIGN.md): dark surfaces, a single gold accent, Playfair Display for headings, a 4dp spacing grid and WCAG AA contrast. Every UI change goes through the checklist at the end of that document.

## Licences

Playfair Display is licensed under the SIL Open Font License; see [docs/licenses](docs/licenses). Map data comes from Natural Earth and is in the public domain.
