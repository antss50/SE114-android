# Nearby Frontend

Nearby is a marketplace for buying and selling second-hand goods in verified areas. This repository contains the **Android app** for buyers and sellers and **Admin Web** for staff who handle reports, disputes, and payments. Both connect to [SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend).

## Repository layout

```text
SE114-android/
├── README.md                              # Setup and testing for both apps
├── app/                                   # Android, Kotlin, and Jetpack Compose
│   ├── build.gradle.kts                    # Android build configuration
│   └── src/
│       ├── main/
│       │   ├── java/vn/edu/uit/nearby/
│       │   │   ├── core/                  # Networking, storage, and shared UI
│       │   │   ├── data/                  # API clients, DTOs, and repositories
│       │   │   ├── di/                    # Hilt configuration
│       │   │   ├── domain/                # Models, use cases, and repository interfaces
│       │   │   ├── fcm/                   # Firebase push notifications
│       │   │   └── ui/                    # Compose screens and navigation
│       │   ├── openapi/                   # API specification for client generation
│       │   └── res/                       # Android resources
│       ├── debug/                         # Debug build configuration
│       ├── test/                          # Android unit tests
│       └── androidTest/                   # Tests for physical devices and emulators
├── admin-web/                             # React, TypeScript, and Vite
│   ├── README.md                          # Sign-in, configuration, and deployment
│   ├── package.json                       # Dependencies and npm scripts
│   ├── public/                            # Static assets
│   └── src/
│       ├── api/                           # HTTP client and API types
│       ├── app/                           # Routing and admin console layout
│       ├── auth/                          # Sign-in sessions and access control
│       ├── components/                    # Shared UI components
│       ├── features/                      # Dashboard, reports, disputes, and finance
│       ├── i18n/                          # Vietnamese UI text
│       └── test/                          # Unit tests and UI workflow tests
├── docs/
│   ├── api/                               # REST, STOMP, and OpenAPI contracts
│   ├── design/                            # Designs and reference images
│   ├── plans/                             # Feature implementation plans
│   ├── postman/                           # Postman collections for API testing
│   └── qa/                                # Manual test scenarios
├── gradle/                                # Gradle Wrapper, JDK, and dependency versions
└── .github/workflows/                     # CI for Android and Admin Web
```

## Run locally

### Backend

Start the backend using the [SE114-Backend quick start](https://github.com/baotrinh9707-coder/SE114-Backend#quick-start). Check the [backend health endpoint](http://localhost:8080/actuator/health) before opening the Android app or Admin Web.

### Android

1. Open the repository in Android Studio with **JDK 25** and **Android SDK 37**. The app runs on Android 8.0 (API 26) or newer.
2. Select the `app` run configuration and run the `debug` build. The Android emulator reaches the backend on your computer at `http://10.0.2.2:8080/`.
3. On a physical device, set `API_BASE_URL` in `local.properties` to a backend address the device can reach. See the [local setup guide for API and image access](docs/setup-local.md).

### Admin Web

Use **Node.js 22.12 or newer**. Run these commands in PowerShell.

```powershell
cd admin-web
npm ci
Copy-Item .env.example .env
npm run dev
```

Open [Admin Web](http://localhost:5173). Set up an admin account and TOTP on the backend before signing in. See the [Admin Web guide](admin-web/README.md) and [frontend environment variables](docs/env-config.md).

## Testing

**Android**. Build the debug APK and run unit tests and lint from the repository root.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On macOS or Linux, use `./gradlew`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

**Admin Web**. Run these commands in `admin-web/` after installing dependencies.

```sh
npm run lint
npm test
npm run build
```

See the [frontend CI guide](docs/setup-ci.md) and [transaction test scenarios](docs/qa/w07-w12-transactions.md).
