# NOETRAX

**BEYOND INTELLIGENCE · BEYOND LIMITS**

NOETRAX is an independent native Android project built with Kotlin and Jetpack Compose.

## Identity
- Arabic-first, right-to-left experience
- Deep black interface with blood red, gold, blue, and green accents
- Cinematic awakening intro with a skip action
- Central dashboard foundation

## Android
- Application ID: `com.noetrax.app`
- Minimum SDK: 26
- Target SDK: 35
- JDK: 17
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21

## Build
GitHub Actions builds a debug APK on pushes to `main` and manual workflow runs. On successful pushes to `main`, the debug APK is published as an asset on a GitHub Release (not as an Actions artifact). Pull-request builds compile and verify the APK but do not publish it.

## Current scope
This is the first foundation milestone. External integrations (Sehati, official WhatsApp Business Platform, and Sham Cash verification) are not enabled yet. They require verified API access, secure server-side credentials, and explicit authorization. No payment is automatically confirmed from a screenshot or unverified notification.

## Security
- No API keys or service credentials are stored in the Android source.
- No sensitive Android permissions are requested in this foundation build.
- Release signing and production hardening are separate verified steps.
