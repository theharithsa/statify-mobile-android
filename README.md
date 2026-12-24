# Statify

A monochrome Android app with a thought every six hours and one verified story when available.

[Statify website and guides](https://theharithsa.github.io/statify/) · [Design review](output/pdf/Statify.pdf) · [Video walkthrough](output/Statify.mp4) · [Example Story PNG](output/Statify-story.png) · [Logo files](output/brand) · [Project board](https://github.com/users/theharithsa/projects/10)

## Android 0.3.3 test candidate

Google Play uses `com.theharithsa.statify`. For an upload candidate, follow the [Play build checks](docs/live-android.md#prepare-a-play-build). The public CI bundle is unsigned and lacks the private configuration.

1. Sign in with Google. A working internet connection and a configured Firebase app are required. The unconfigured build stops at sign-in.
2. Allow foreground approximate location to find your city, or choose a city by name. You can change it when you travel.
3. Select interests, a writing style and optional reminders. Decide separately whether Statify can learn from your activity.
4. Read a thought immediately, even if the news is still loading or the phone is offline. The four windows follow your city’s clock. If your city has no eligible story, Statify can show one from the nearest covered city within 200 km. Look for the city name and approximate distance above the headline. Tap **Try again** when no story is available. Eligible thoughts can be saved as share cards.
5. Tap a headline on **Today** or in **History** to [read inside Statify](docs/live-android.md#read-inside-statify). **In brief** gives you a key fact beyond the headline. **The story** follows immediately with the full account, publisher credit and publication time. The header shrinks as you scroll. **Back** stays visible and returns you to your previous position.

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
