# RANEEMATRONIX — Owner Product Requirements

Status: canonical scope register. This document records requested product scope; it does not claim that every module is implemented. Each capability must be marked implemented only after code, security review, and device/build verification.

## Product identity and access
- Product: رَنيماترونيكس / RANEEMATRONIX.
- Private personal assistant and engineering platform for one owner only.
- No public registration, public user profiles, tenant sharing, or multi-user workspace.
- Owner authentication must be enforced by backend authorization, not merely hidden UI.
- Keep secrets server-side or in Android Keystore; never commit credentials, API keys, signing keys, or tokens.
- Private data encrypted in transit and at rest; explicit export, backup, restore, and deletion controls.
- No silent microphone/camera capture, covert monitoring, or hidden background activity.

## Central intelligence
- RANEEMATRONIX AI orchestrator: receives a task, plans steps, delegates to specialist agents, checks outputs, reports progress, failures, and artifacts.
- Specialist agents: DEV AI, CYBER AI, SECURITY AI, APP LAB AI, DATABASE AI, SUHRIM AI, GAME AI, ROBOTICS AI, RESEARCH AI, and DATA AI.
- Agents must exchange structured task/result records with provenance, permissions, and audit history.
- Do not present scripted responses or placeholder screens as live AI. A real model/provider and backend must be configured and tested before claiming AI capability.

## Engineering and creation
- DEV STUDIO: project/workspace management, source editor, file tree, terminal/build task orchestration, diagnostics, tests, debugging, version control integration, and artifact export.
- Build targets: Android APK/AAB, web, desktop, server/backend, and iOS where toolchains and signing requirements are available.
- APP LAB: create independent utility apps, preview, test, package, export APKs, and share only with owner approval.
- GAME STUDIO: game projects, assets, test runs, packaging.
- ROBOTICS LAB: device/board integrations, serial/network control where supported, simulation, and explicit hardware permissions.
- OS LAB: operating-system concepts, virtualized/simulated experiments, boot/image workflows only where supported.
- SUHRIM language/toolchain: preserve as a requested research track; define grammar, compiler/runtime, diagnostics, and supported targets before claiming a usable language.

## Defensive cyber security
- CYBER LAB: authorized security assessment of owner-owned or explicitly authorized targets only.
- Isolated training range/sandbox, scoped target authorization, safe test profiles, rate limits, audit logs, and clear stop controls.
- Defensive network and service discovery, configuration review, vulnerability scanning, dependency/code scanning, secure configuration checks, and report generation.
- File/sample analysis in an isolated environment; do not execute untrusted samples on the host device.
- No unauthorized access, credential theft, OTP interception, stealth persistence, destructive payloads, malware deployment, or evasion against third-party systems.
- Security AI: threat modeling, code review, remediation guidance, and verification of fixes.

## Data, accounts, and device security
- DATABASE AI: schema design, migrations, access policies, query tools, integrity checks, backup/restore, and audit trails.
- VAULT: encrypted secrets/files with owner-controlled keys and recovery strategy; never store plaintext secrets.
- ACCOUNT DEFENSE: official account recovery guidance, MFA/security checks, phishing detection, and secure credential hygiene; never bypass identity checks or OTP.
- Phone security/anti-theft: use documented Android APIs and explicit permissions; explain platform limits and never claim universal app locking or remote control.
- CONNECT: integrations are opt-in, least-privilege, revocable, and visibly connected.

## Research and intelligence
- RESEARCH & INVENTION: research workspace, notes, citations, experiment tracking, and reproducible results.
- DATA INTELLIGENCE: import, clean, analyze, visualize, and export user-authorized datasets.
- Notifications/messages: clear notification controls, privacy filtering, read status where supported, and no secret collection.

## Android personal assistant
- Request Android default assistant role where supported.
- VoiceInteractionService/session integration with device-compatibility checks.
- Push-to-talk and speech recognition/TTS as a reliable fallback.
- Wake phrase "يا رنيم" only when the OS/device explicitly supports it and the owner enables it; never claim always-on hotword support without real-device verification.
- Commands must be allowlisted; sensitive actions require confirmation; calls/messages must use visible system intents and permissions.
- Foreground indicators and Android microphone privacy controls must remain respected.

## UI, identity, and experience
- Visual identity: black, red, gold, and clearly represented purple/violet accent.
- Owner dashboard with smart personalized greeting.
- Cinematic awakening concept: 3D brain/neurons/electrical energy and heartbeat/electronic sound, with mute/skip controls; mark incomplete until assets/audio and device behavior are verified.
- Functional navigation, large readable Arabic RTL UI, no fake buttons, fake data, or modules falsely labeled as complete.

## Delivery and quality gates
- Android installable APK is the primary delivery target; provide a release link only after successful build, signature verification, and release-asset verification.
- Test on a real Android device, including permissions, assistant-role flow, offline/error states, and owner-only access.
- Firestore/backend rules must match implemented data paths and be tested; never replace deny-all with permissive catch-all rules.
- Each module needs an explicit status: Planned, In progress, Implemented, or Verified on device.
- Keep a changelog and test evidence. Do not silently drop requested features.
