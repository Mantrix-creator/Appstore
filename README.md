# AppStore (Android)

A **decentralized, GitHub-native application store for Android**, built with Kotlin and Jetpack Compose.

AppStore browses, searches, and tracks open-source apps directly from **GitHub Releases**. There is no backend server: the curated app registry lives in [`registry/apps/`](./registry/apps) and is bundled directly within the app assets and fetched via `raw.githubusercontent.com`.

## Features

- **Decentralized Registry:** No central server. Reads curated app manifests from `registry/apps/*.json`.
- **GitHub REST API Integration:** Fetches repository stars, tags, homepage URLs, and latest release assets live from GitHub.
- **Search:** Search any GitHub repository that publishes releases.
- **Local App Management:** Local Room database tracks installed apps, versions, install dates, and asset kinds.
- **Personal Access Token (PAT):** Configure a GitHub token in Settings to boost API rate limits from 60 to 5,000 requests/hour.
- **Jetpack Compose UI:** Modern Material Design 3 UI with dark mode, edge-to-edge support, and responsive layouts.

## Architecture

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Local Database:** Room Database
- **Networking:** Retrofit + OkHttp
- **Image Loading:** Coil

