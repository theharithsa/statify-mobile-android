---
name: service-android
description: Maintain the Statify Android interface, offline and live editions, Firebase client, reminders, image exports and device tests.
---

# Android

Owner is theharithsa. Read the [experience contract](../../docs/statify.md) and [continuation](continuation.md). Use JDK 17+, SDK 37.0, build tools 36.0.0 and a disposable emulator. Minimum API is 26.

- MainActivity and Surface own the native stack and return positions. Splash, Mark and the adaptive launcher resources use C3. Keep SVGs and PNGs in output/brand aligned with Mark and butterfly.xml. Preserve Plus Jakarta Sans and its licence, 48 dp touch areas, system motion preferences and the two monochrome themes.
- Local guest and Android device-lock profiles are separate. Sign-out clears session selection. A configured build offers an explicit live opt-in. Use [Android integration](../../docs/live-android.md) to verify authentication, App Check, permissions, credential boundaries and disconnect. Keep GPS, telemetry and training off.
- EditionBook owns the date, topic, vote and archive keys. Keep existing topic indices stable, preserve legacy guest choices and check history opt-out. TopicCloud wraps at the available width. Keep fixtures separate from LiveEdition records. Never replace a missing live edition with a sample. Verify publisher and weather credits.
- Orbit draws one closed contour or a ribbon. Stop hidden animation. ThoughtShare exports only artwork, branding and the thought. Restrict FileProvider to the dedicated cache directory. Test all image ratios, Android chooser, denied permissions and the old file picker. Suppress share and feedback for sensitive entries.
- Run `./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest` on an isolated emulator. Install using `./gradlew installDebug`. Check the splash, scrolling, theme and exports manually with motion enabled too. Update the design walkthrough when the visible journey changes. No store deployment. Revert the change for rollback, preserving preference data.

This checkout is [statify-mobile-android](https://github.com/theharithsa/statify-mobile-android). Keep public guides and landing pages in [statify](https://github.com/theharithsa/statify). Coordinate visual changes there when the C3 mark, typography, edition samples or Orbit changes.

StatifyApp defers Firebase initialization. LiveState owns the UI request lifecycle. LiveClient serializes callable operations, EditionMessagingService handles token rotation and foreground reminders, and variant-specific CheckProvider selects debug or Play Integrity. Run OfflineRunner on disposable devices before connecting. Do not reinstall instrumentation over an enrolled test device. Test background receipt and opening separately from the accelerated server scenarios.

Use two isolated installations to compare reflective and practical selections on the same eligible public story. Confirm that reading without reminders leaves no messaging token. Verify the six required checks on main against the current PR head. Do not rely on a previous design revision’s check results.
