# RANEEMATRONIX

**BEYOND INTELLIGENCE · BEYOND LIMITS**

RANEEMATRONIX (رَنيماترونيكس) is a native Android application built with Kotlin and Jetpack Compose.

## Android
- Application ID: `com.noetrax.app`
- Minimum SDK: 26
- Target SDK: 35
- JDK: 17
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21

## Implemented and test-covered foundations

- Owner-authenticated Firebase entry and owner-scoped Firestore data access.
- WORM GPT gateway client with encrypted local storage for its owner password, health check, authenticated model-inference test, text chat, and user-selected file analysis.
- Specialist-role orchestration through parallel calls to the configured Gemini model. These are role prompts on one model provider, not ten independent AI models or autonomous tool-running agents.
- Local project workspace and source-file editing, plus guarded ZIP project import/export.
- Local APK manifest/permission inspection. It does not execute APKs, reverse engineer DEX, or certify an APK as malware-free.
- Local CSV analysis.
- Encrypted local vault using AES-GCM with Android Keystore.
- Owner-scoped Firestore workspace/task/project metadata. Cloud file/image upload is intentionally disabled; local file selection is only used by explicitly invoked local analysis workflows.
- Task-state and approval data models, Android voice interaction when explicitly invoked, and a narrow allowlist of confirmation-gated app/settings launch actions.
- Unit tests and CI builds for the Android app and Worker; Firestore rules emulator tests.

## Explicit limitations — not production capabilities yet

- DEV STUDIO does not yet provide a complete isolated build farm, dependency resolution, automated test execution, APK signing/export for arbitrary imported projects, or verified repair-and-rebuild loops.
- CYBER LAB performs local APK manifest/permission inspection only; it is not a full static/dynamic malware-analysis sandbox, network scanner, or penetration-testing suite.
- Agent roles currently call the same configured model provider. They do not have independent models, general-purpose tools, or unrestricted authority to operate the phone or external services.
- Android voice interaction is explicitly invoked; there is no always-on wake-word listener. Device actions remain limited and require confirmation.
- Notification-listener access only exposes notifications the owner has explicitly authorized Android to share; it is not an official WhatsApp messaging API.
- Robotics, game execution, cloud orchestration, autonomous device control, full research pipelines, and other not-yet-built lab engines must not be presented as operational.
- Firestore rules are tested in the Firebase emulator; tests do not publish rules to the production Firebase project. Cloud Storage is not configured or required.
- A successful CI build or signed APK verifies packaging/signature, not that every feature works on a physical device or that third-party services are configured.

## Security principles

- API keys and provider credentials stay in server-side secrets.
- Sensitive actions require explicit owner authorization.
- No hidden camera, microphone, account access, or data collection.
- No cloud file/image upload is provided. Local file analysis requires explicit selection and remains on-device unless a separate service is explicitly configured.
- Never report a feature, build, model inference, or deployment as complete without corresponding evidence.

## Product direction

The goal is a reliable, owner-controlled Android assistant and engineering workspace. New capabilities are accepted only with implementation, tests, and clear permission boundaries; unfinished modules must remain explicitly labeled as unfinished.
