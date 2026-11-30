# RANEEMATRONIX — Security Baseline

- Preserve existing Firebase Authentication wiring. Do not weaken owner checks or casually replace the configured Firebase project.
- Firebase client configuration is not a secret; service-account credentials, private API keys, signing keys, and provider tokens are secrets and must never be committed.
- Enforce authorization in trusted backend rules/services, not only in Compose UI.
- Use least-privilege Android permissions and request them when needed, with a clear explanation.
- Notification listener data is sensitive. Keep source allowlisting, local-only defaults, clear status, and a user-controlled emergency stop.
- Store sensitive local material with Android Keystore-backed encryption. Never store plaintext passwords or recovery codes in preferences, logs, or analytics.
- For a vault, use authenticated encryption, per-user key ownership, secure backup/recovery design, and documented consequences of losing recovery material.
- Cyber Lab must restrict scans to explicitly authorized assets and declared scope. Add rate limits, audit records, and stop controls.
- Remote-access tools must show persistent consent/status indicators and support immediate disconnect/revocation. No hidden camera, microphone, location, or screen capture.
- Build workers must run in disposable isolated environments with network egress restrictions, CPU/memory/time quotas, and artifact scanning.
- Release signing material belongs only in GitHub Actions secrets. Never commit keystore files or passwords.
- Treat generated artifacts as untrusted until tests and scanning complete.
