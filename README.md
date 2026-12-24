# Statify

A monochrome Android app for one local story and one thought every six hours.

[Statify website and guides](https://theharithsa.github.io/statify/) · [Design review](output/pdf/Statify.pdf) · [Video walkthrough](output/Statify.mp4) · [Example Story PNG](output/Statify-story.png) · [Logo files](output/brand) · [Project board](https://github.com/users/theharithsa/projects/10)

## Android 0.3 closed-test candidate

Google Play uses `com.theharithsa.statify`. For an upload candidate, follow the [Play build checks](docs/live-android.md#prepare-a-play-build). The public CI bundle is unsigned and lacks the private configuration.

1. Sign in with Google. A working internet connection and a configured Firebase app are required. The unconfigured build stops at sign-in.
2. Allow foreground approximate location to find your city, or choose a city by name. You can change it when you travel.
3. Select interests, a writing style and optional reminders. Decide separately whether Statify can learn from your activity.
4. Open one local story at a time. Read the source details, open the publisher, report an issue or save a share card. The four edition windows follow the city’s clock. An edition may be skipped when no recent local report passes review.

See [setup, attribution and verification](docs/live-android.md). The PDF and walkthrough above show the earlier design prototype. The public website has its own sample content.

## Run locally

Use JDK 17+, Android SDK platform 37.0 and build tools 36.0.0. Use an isolated emulator for tests because they reset test profiles. Node 22 is for the separate Firebase pilot.

```sh
./gradlew installDebug
./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest
npm ci --prefix functions
npm test --prefix functions
PYTHON=python3.12 sh scripts/check.sh
```

[Implementation notes](docs/statify.md) cover the current Android flow and earlier design. The live service is maintained separately. Do not apply these deny-all rules to an existing project.

[Plus Jakarta Sans](app/src/main/assets/OFL-PlusJakartaSans.txt) uses the SIL Open Font License. [App Launchpad](https://github.com/theharithsa/app-launchpad-template/tree/ca35d3a7728cf3b42d1317639dc1c9efc7b8f6d7) · [Setup tracking](https://github.com/theharithsa/statify-mobile-android/issues/2)

Template version: **1.20.0**
