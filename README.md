# Lost & Found — Android App

[![Android CI](https://github.com/blxckscythe-sudo/lost-and-found-app/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/blxckscythe-sudo/lost-and-found-app/actions/workflows/android.yml)

A native Android app for reporting and recovering lost and found items. Users can
browse listings as guests, report lost/found items with photos and a map pin,
submit claims, message the reporter/finder in-app, and get push notifications
when a claim is submitted or decided.

📱 [Watch the demo video](docs/demo.mp4) (60s)

## Screenshots

| Start | Browse listings | Item detail |
|---|---|---|
| ![Start screen](docs/screenshots/01-start.png) | ![Home listings](docs/screenshots/02-home.png) | ![Item detail](docs/screenshots/03-item-detail.png) |

| Report an item | Sign in |
|---|---|
| ![Add item](docs/screenshots/04-add-item.png) | ![Sign in](docs/screenshots/05-sign-in.png) |

## Features

- **Guest browsing** — anonymous Firebase session, with in-place upgrade to a
  permanent account (email or Google) via account linking, preserving the uid
- **Report lost/found items** — title, description, category, reward, contact
  phone, multiple photos (Cloudinary), free-text location plus an optional
  Google Maps pin with coordinates
- **Discovery** — live Firestore-backed list with search, category/status
  filters and sorting (newest, oldest, nearest first)
- **Claims workflow** — submit a claim, reporter approves/declines, claimant
  notified by push notification; conversations are created per claim
- **In-app messaging** — real-time chat per claim, with read receipts and
  user blocking
- **Push notifications** — Firebase Cloud Functions (TypeScript) trigger on
  new claims and claim-status changes and send data-only FCM messages, so the
  app builds the notification and deep-links to the item
- **Profiles & settings** — profile photo/name editing, search radius and
  units, theme (system/light/dark), per-feature notification toggles, data
  export, account deletion with re-authentication
- **Safety** — report items/users, report a problem, blocked-users list,
  community guidelines / terms / privacy screens

## Tech stack

| Area | Technology |
|---|---|
| Language / UI | Kotlin, Jetpack Compose (Material 3), Navigation Compose |
| Architecture | MVVM — screens backed by ViewModels over repository interfaces |
| Backend | Firebase Auth, Cloud Firestore (offline cache enabled), Firebase Cloud Messaging |
| Cloud Functions | TypeScript, `onDocumentCreated`/`onDocumentUpdated` Firestore triggers (`europe-west2`) |
| Images | Coil for loading, Cloudinary (unsigned upload preset) for storage |
| Maps & location | Google Maps (`maps-compose`), Play Services Location |
| Sign-in | Email/password and Google via **Credential Manager**, anonymous guest sessions |
| Testing | JUnit, MockK, Turbine, kotlinx-coroutines-test; Compose UI tests with Espresso |
| Build | Gradle version catalogs, AGP 9.3, Kotlin 2.4, compile/target SDK 37, min SDK 24 |

## Architecture

```
Compose UI screens ──► ViewModels ──► Repository interfaces ──► Firestore*Repository
        ▲                                        │
        │  StateFlow                             └──► Firebase Auth / FCM / Cloudinary
        │
Navigation Compose (NavGraph, sealed Screen routes)

Firestore "claims" writes ──► Cloud Functions (TypeScript) ──► FCM push ──► app notification
```

Each data domain sits behind an interface (`ItemRepository`, `ClaimRepository`,
`ConversationRepository`, `UserRepository`, `AuthRepository`, …) with a
Firestore implementation and a fake implementation used by tests, so
ViewModels never touch Firebase directly.

## Testing

- **74 JVM unit tests** (ViewModels, geo/phone utils) — all passing
- **11 instrumented Compose tests** (auth, home search/filter, add-item,
  claim and resolve flows) — all passing on an emulator

```bash
./gradlew testDebugUnitTest          # JVM unit tests
./gradlew connectedDebugAndroidTest  # instrumented tests (device/emulator required)
```

CI (`.github/workflows/android.yml`) runs the unit tests, assembles a debug
APK, and builds the Cloud Functions on every push/PR to `main`.

## Getting started

### Prerequisites

- Android Studio with the SDK version matching `compileSdk` in
  `app/build.gradle.kts`, JDK 25 (the Gradle daemon toolchain pinned in
  `gradle/gradle-daemon-jvm.properties`)
- A Firebase project (for Auth, Firestore, and FCM) — the included
  `app/google-services.json` is this project's client config; to use your own
  Firebase project, replace it with yours and update
  `app/src/main/res/values/firebase_ids.xml` (`default_web_client_id`)
- A Google Maps API key (Android-restricted)
- A Cloudinary account with an **unsigned** upload preset

### Configure secrets (never committed)

Create `local.properties` in the project root (already gitignored):

```properties
MAPS_API_KEY=<your-google-maps-android-api-key>
```

`app/build.gradle.kts` reads it into the manifest placeholder. The Map key and
the Firebase web client ID also need the app's package name
(`com.example.lostandfound`) and debug SHA-1 registered in Google Cloud /
Firebase console — Google Sign-In will not work without the SHA-1.

Update the Cloudinary constants in
`app/src/main/java/com/example/lostandfound/data/CloudinaryUploader.kt`
(cloud name + unsigned preset name). No Cloudinary secret is ever needed in
the app.

### Run

```bash
git clone https://github.com/blxckscythe-sudo/lost-and-found-app.git
cd lost-and-found-app
# add local.properties + google-services.json as above, then:
./gradlew assembleDebug
```

Or open the project in Android Studio and run the `app` configuration.

### Deploy backend pieces

```bash
firebase deploy --only functions        # claim push notifications
firebase deploy --only firestore:rules  # firestore.rules in this repo
```

The rules in [`firestore.rules`](firestore.rules) require a permanent
(non-anonymous) account for writes, restrict item edits to the reporter,
claim-status changes to the item's reporter, and message reads/writes to
conversation participants.

## Project structure

```
app/src/main/java/com/example/lostandfound/
├── data/          # repository interfaces + Firestore implementations, CloudinaryUploader
├── model/         # Item, Claim, Conversation, Message, Report, UserProfile, ...
├── navigation/    # Screen (sealed routes) + NavGraph
├── notifications/ # FirebaseMessagingService
├── ui/
│   ├── components/  # shared composables (drawer, photo gallery, dialogs, map)
│   ├── screens/     # start, auth, home, detail, additem, messages, profile, settings, ...
│   └── theme/       # Material 3 theme (color, shape, type, theme mode)
└── util/            # geo, date/time, image, phone utils; Credential Manager Google sign-in
functions/           # TypeScript Cloud Functions (claim push notifications)
firestore.rules      # Firestore security rules
```

## Security notes

- `local.properties` (Maps key) is gitignored; Firestore access is governed by
  the committed rules above.
- `google-services.json` is a client configuration file, not a server secret,
  but the associated Android API key should be restricted by package name and
  SHA-1 fingerprint in Google Cloud Console.
- Release builds run R8 optimisation with keep rules for the Firestore model
  classes (`app/src/main/keepRules/rules.keep`).
