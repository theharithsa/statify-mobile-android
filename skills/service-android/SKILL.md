---
name: service-android
description: Maintain Statify Android sign-in, location, Firebase editions, private learning, reminders, sharing and device tests.
---

# Android

Owner is theharithsa. Read the [experience contract](../../docs/statify.md) and [continuation](continuation.md). Use JDK 17+, SDK 37.0, build tools 36.0.0 and a disposable emulator. Minimum API is 26.

- MainActivity and Surface own the native stack and return positions. Splash, Mark and the adaptive launcher resources use C3. Keep SVGs and PNGs in output/brand aligned with Mark and butterfly.xml. Preserve Plus Jakarta Sans and its licence, 48 dp touch areas, system motion preferences and the two monochrome themes.
- Preserve the installed Play ID `com.theharithsa.statify` and Java namespace `com.statify.app`. Check merged provider authorities and follow [Play build checks](../../docs/live-android.md#prepare-a-play-build) with the backend app ID and `-PstatifyPlayRelease=true`. CI keeps the ordinary unconfigured build.
- Keep a dated [internal test record](../../docs/live-android.md#internal-testing-snapshot) for each Play candidate. Match the signed bundle digest and R8 mapping to the candidate and verify Play’s installed version and certificate separately. Require [certified phone sign-in and profile recovery](../../docs/live-android.md#verify-a-play-installation) before widening distribution.
- Require Google sign-in and App Check. Keep fixtures in instrumentation. Check location denial and ambiguous search, onboarding, sign-out, account deletion and report expiry. Follow [Android integration](../../docs/live-android.md) for setup and permissions.
- Preserve existing topic indices. Keep location foreground-only and coarse. Check city disambiguation, travel and stale data. LiveEdition must retain publisher, scope and weather credits. Never replace a missing story with a fixture. Require a separate opt-in for Firestore learning.
- Keep the [nearby story credit](../../docs/live-android.md#when-the-story-comes-from-another-city) separate from the reader’s confirmed city, time, weather and publisher. Only accept a complete regional storyCity and distanceKm pair, with whole kilometres from 1 to 200. Preserve the legacy Regional label without a pair. Verify the shared Today, reader and history credit after a cache round trip with AppFlows#nearbyCreditFollowsTheStoryWithoutMovingTheReader.
- Keep the signed-in Today thought visible throughout news loading and recovery. LocalThought uses the confirmed city's slot and saved style. EditionResult accepts the legacy null edition and optional standalone reflection with newsStatus. EditionThought checks city, zone, window, expiry and sensitivity for server text. Keep local lines and standalone copy out of story history, learning, reporting and push. Share standalone copy only with an explicit non-sensitive server result. Verify the [recovery checks](../../docs/testing.md#android-news-and-thought-recovery).
- Orbit draws one closed contour or a ribbon. Stop hidden animation. ThoughtShare exports only artwork, branding and the thought. Restrict FileProvider to the dedicated cache directory. Test all image ratios, Android chooser, denied permissions and the old file picker. Suppress share and feedback for sensitive entries.
- Run `./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest` on an isolated emulator. Install using `./gradlew installDebug`. Check the splash, scrolling, theme and exports manually with motion enabled too. Update the design walkthrough when the visible journey changes. Validate Play signing, data disclosures and tester access before rollout. Revert the change for rollback, preserving preference data.

This checkout is [statify-mobile-android](https://github.com/theharithsa/statify-mobile-android). Keep public guides and landing pages in [statify](https://github.com/theharithsa/statify). Coordinate visual changes there when the C3 mark, typography, edition samples or Orbit changes.

StatifyApp defers Firebase initialization. LiveState owns the UI request lifecycle. LiveClient serializes callable operations, EditionMessagingService handles token rotation and foreground reminders, and variant-specific CheckProvider selects debug or Play Integrity. Run OfflineRunner on disposable devices before connecting. Do not reinstall instrumentation over an enrolled test device. Test background receipt and opening separately from the accelerated server scenarios.

Use two isolated installations to compare reflective and practical selections on the same eligible public story. Confirm that reading without reminders leaves no messaging token. Verify the six required checks on main against the current PR head. Do not rely on a previous design revision’s check results.

Keep all five journey identifiers in .github/android-pr.json aligned with AppFlows. The default city test covers denied permission. Run the explicit coarse provider cases on a disposable emulator separately.
