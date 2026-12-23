---
name: service-android
description: Maintain the android service. Use when changing its source, tests or delivery. Do not use for work unrelated to this service.
---

# android service

Native Android, minimum API 26. MainActivity owns one edition, Profile and Settings. Edition owns fixtures and the Beta estimate. Orbit and Glyph draw monochrome graphics. Respect disabled animators and 48 dp controls. Keep votes private in local preferences. Notification permission is optional. No network or cloud registration yet. Use JDK 17+, SDK 37.0, build tools 36.0.0 and a disposable emulator. Install locally with ./gradlew installDebug.

Owner is theharithsa. See [contract](../../docs/statify.md) and [continuation](continuation.md). No telemetry integration or migration yet. Revert the source PR to roll back.

Run `./gradlew testDebugUnitTest lintRelease connectedDebugAndroidTest assembleDebug bundleRelease` from the repository root.
