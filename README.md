# Statify

A thought each morning and evening, with one local story when a suitable report is available.

[Statify website and guides](https://statify.today/) · [Design review](output/pdf/Statify.pdf) · [Video walkthrough](output/Statify.mp4) · [Example Story PNG](output/Statify-story.png) · [Logo files](output/brand) · [Project board](https://github.com/users/theharithsa/projects/10)

## Android 0.4.2 · internal testing · build 10

This update fixes a crash that could interrupt profile loading after Google sign-in. It preserves the Statify URL when applying the timeout to each of the 13 service calls.

Google Play made [0.4.2 (10)](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2) available to the existing internal group on 25 December 2026. If you are enrolled, update through Google Play. Check that your profile, city search and current edition load. See the [release record and remaining phone checks](docs/live-android.md#internal-testing-snapshot).

This build uses [statify.today](https://statify.today/) for Statify service requests, [privacy and deletion](https://statify.today/docs/privacy.html) and support. Check [the domain and callable routes](docs/live-android.md#statify-service-addresses) before installing a configured build.

Google Play uses `com.theharithsa.statify`. For an upload candidate, follow the [Play build checks](docs/live-android.md#prepare-a-play-build). The public CI bundle is unsigned and lacks the private configuration.

1. Sign in with Google. A working internet connection and a configured Firebase app are required. The unconfigured build stops at sign-in.
2. Allow foreground approximate location to find your city, or choose a city by name. You can change it when you travel.
3. Select interests, a writing style and optional reminders. Decide separately whether Statify can learn from your activity.
4. Read a thought immediately, even if the news is still loading or the phone is offline. Your editions start at 6 am and 6 pm in your selected city. The evening edition stays until the following morning. If your city has no eligible story, Statify can show one from the nearest covered city within 200 km. Look for the city name and approximate distance above the headline. You can bookmark a thought, write a private line, or share an eligible thought as a card.
5. Tap a headline on **Today** or in **History** to [read its summary](docs/live-android.md#read-inside-statify). For the complete article, tap the publisher link. The header shrinks as you scroll. **Back** stays visible and returns you to your previous position.

6. Find your bookmarks and private lines in **Profile → Saved thoughts**. Signing out permanently erases these device copies. In **Settings → Privacy & history**, decide separately whether to [enable cloud history](docs/live-android.md#bookmarks-lines-and-cloud-history). Only the fact that you wrote can sync. Your words stay on this phone.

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
