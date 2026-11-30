# RANEEMATRONIX

**BEYOND INTELLIGENCE · BEYOND LIMITS**

RANEEMATRONIX (رَنيماترونيكس) is an independent native Android platform built with Kotlin and Jetpack Compose.

## Product direction
- Arabic-first, right-to-left experience
- Cinematic dark interface with red, gold, and violet accents
- Central AI orchestration foundation with specialized workspaces planned
- Native Android application; no web-demo substitution

## Android
- Application ID: `com.noetrax.app` (kept stable to preserve installed-app identity and Firebase configuration)
- Minimum SDK: 26
- Target SDK: 35
- JDK: 17
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21

## Build
GitHub Actions builds a debug APK on pushes to `main` and manual workflow runs. Pull-request builds compile and verify the APK. Signed release publication is conditional on the configured signing secret.

## Current implementation status
The current application contains a local dashboard, Android notification permission/source management, local event history, emergency stop state, and owner-only Firebase Authentication gate. These functions must remain intact while the platform is expanded.

AI orchestration, development studio, cyber lab, app factory, database intelligence, agents, and research workspaces are planned modules. They must not be presented as operational until their engines, permissions, and tests are implemented.

## Removed from product direction
Legacy Sehati, WhatsApp integration, and Sham Cash workflows are not part of RANEEMATRONIX.

## Security and integrity
- Keep API keys and service credentials out of Android source.
- Sensitive actions require explicit authorization and auditable results.
- No hidden camera, microphone, account access, or data collection.
- Never report a feature, build, or deployment as complete without verification.
