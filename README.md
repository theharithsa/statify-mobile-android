# Statify

A thought each morning and evening, with a private space to write.

## Android 0.13.0 · build 25

Tap today’s thought to read its explanation. **Share** lets you preview a Story, Portrait or Square, switch between light and dark and save the image. **Settings → About Statify → Check for updates** refreshes the public readings. The next thought arrives at 6 am or 6 pm in your chosen city.

Use **Profile → Saved** for your timeline and calendar. **Settings → Saved & sync** brings together saved readings, encrypted writing and up to four linked phones. Statify creates your writing key on your first phone. Keep a copy before signing out. Sign in normally on the first phone. On another phone, choose **Link device** first. Scan its code from **Manage devices** on a linked phone and approve. Then sign in on the new phone with the same Google account.

[Reader and sync guide](docs/live-android.md#build-25) · [City guide](docs/live-android.md#choose-your-city) · [Release plan](docs/release-plan.md#build-25-rollout) · [Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66)

[Statify website and guides](https://statify.today/) · [Design review](output/pdf/Statify.pdf) · [Video walkthrough](output/Statify.mp4) · [Example Story PNG](output/Statify-story.png) · [Butterfly logo](assets/brand/statify-master.svg) · [Play icon](assets/brand/statify-play-512.png) · [Project board](https://github.com/users/theharithsa/projects/10)

## Closed testing · 0.10.1 (20)

Pin any of the four [home screen widgets](docs/live-android.md#pin-a-widget). A tap opens the thought you saw, even after the edition changes. Find **Check location** on the city row if detection fails. The [book sources](docs/live-android.md#finding-your-city-and-reading-sources) update with the public readings.

Kept notes are encrypted on the phone. **Settings → Writing & backup** lets you recover writing you let go for 24 hours, or delete sooner. New cloud backup enrollment remains in internal testing until a signed-in restore passes. Existing backups can still be managed. [Release checks](docs/release-plan.md#build-20-rollout) · [Issue #56](https://github.com/theharithsa/statify-mobile-android/issues/56)

## Android 0.10.0 · build 19

Open **Settings → Home screen widgets**. Choose a thought, your visit count, a private shortcut to Write or All in one. Return to the launcher between pins. Tapping a thought opens that thought and its explanation, even after the edition changes. Withdrawals take precedence. Only opening the app counts a visit. [Widget guide](docs/live-android.md#pin-a-widget)

- If automatic detection fails, use **Profile → Your city** to retry a coarse lookup. Confirm a nearby city when the location is uncertain.
- **Settings → Writing & backup** lets you generate a recovery key for optional encrypted backup, restore a copy, rotate the key or delete the copy. **Let it go** keeps a separate 24-hour recovery copy only on the phone. [Writing and backup](docs/live-android.md#writing-and-backup)
- Reviewed book-based explanations can change online without an Android release. The original reviewed library remains available offline. See [the notice](https://statify.today/docs/privacy.html) and [testing status](https://github.com/theharithsa/statify-mobile-android/issues/54).

## Earlier Android 0.9.0 · home screen widgets

In **Settings → Home screen widgets**, choose Today’s thought, Days here, Write or Daily reading. Confirm placement in Android. You can add any combination and resize them independently. [Pin a widget](docs/live-android.md#pin-a-widget) · [Build 18 testing status](https://github.com/theharithsa/statify-mobile-android/issues/52)

## Android 0.8.1 · build 17 testing candidate

Tap a thought on Today. When a reviewed reflection is available, the same line and butterfly move up to make room for the explanation. Tap the heading or use Back to return. The sky continues behind the status bar in both themes.

- **Profile → Saved → Writing** shows notes you kept, including those without a bookmark. Choose **Read writing** or **Edit writing**. [How dates work](docs/live-android.md#read-your-writing)
- Tap your Google photo, initial or butterfly to open Profile. Reading and sharing stay on Today.
- **Profile → Your city → Use approximate location** finds nearby places on this phone. [Choose your city](docs/live-android.md#choose-your-city) or search by name.

[Testing and availability](https://github.com/theharithsa/statify-mobile-android/issues/50) · [Upgrade checks](docs/release-plan.md#build-17-rollout)

The sections below describe earlier builds.

## Android 0.8.0 · build 16 testing candidate

Open **Profile → Saved**. Use **Timeline** to browse or **Calendar** to pick a date. Switch between **All**, **Thoughts**, **Good things** and **Wisdom**. Story and wisdom bookmarks stay on this phone. For a story saved before the app recorded save dates, look under **Earlier saves** in either view.

The logo and launcher icon use the butterfly from Today. Tap the thought or its hint to open the full page, or choose **Share** to preview an eligible thought. Below the horizon, the morning story or evening reading sits beside **Write**.

[Find and manage saves](docs/live-android.md#find-a-saved-reading) · [Build 16 testing and availability](https://github.com/theharithsa/statify-mobile-android/issues/48)

## Android 0.7.1 · build 15 testing candidate

Tap the thought or the words beneath it to [open a full page](docs/live-android.md#open-and-share-a-thought). **Stay with this thought** opens a reviewed reflection. **Open thought** shows just the original line. Use **Share** on Today to preview a thought image, or open the page to save, share, report or write. Sensitive editions keep sharing off.

**Write** is centred beside the morning story or evening reading. When there’s no daily reading, it takes the full row. Check [issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) for testing availability. If you already use Statify, update in place to keep your writing on this phone.

## Android 0.7.0 · build 14

The [new home](docs/statify.md#home-and-readings--build-14) has a growing butterfly and a horizon that follows your city’s day. **Stay with this thought** opens a longer reflection where available. All 59 approved reflections travel with the app. Use **One good thing** for a morning story or **One wise line** in the evening. Both pages offer sharing, reporting and a source link. In build 14, only the morning story has a bookmark.

Check [testing availability](https://github.com/theharithsa/statify-mobile-android/issues/44) before updating. [Policy version 3](https://statify.today/docs/privacy.html) explains why opening Statify counts your account once per edition. You can still decline usage analytics. Screen recording stays off.

## Android 0.6.1 · build 13 testing candidate

Check [build 13 availability](https://github.com/theharithsa/statify-mobile-android/issues/42) before updating through Google Play. Keep Statify installed and stay signed in to preserve private writing. You’ll see the updated [policy notes](https://statify.today/docs/privacy.html) before signing in. You can read, write and report a mistake with analytics off.

- **Today** has one thought and a closed Daily card. Open it for a good story in the morning or an illustrated reading in the evening. The 25–31 December 2026 preview uses the same seven days as 1–7 January 2027. You may see a story or reading twice. The day starts at 6 am in your chosen city.
- **Profile** shows the month you joined when available and how many different days you’ve visited on this phone. Missed days never reset the total. Signing out or uninstalling clears it.
- **Report a mistake** lets you flag a thought, reflection, story or evening passage and its explanation. Choose one reason and send it while connected. The report never includes your private writing.

Statify checks for corrections and withdrawals online. Offline, it keeps the last good copy or the readings that came with the app. [See how updates work](docs/live-android.md#online-readings-and-reports) and [how to verify a build](docs/testing.md#build-13-reader-checks).

## Android 0.5.0 · build 11 for internal testing

The reader follows [Android 0.4.2 (10)](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2). If you are enrolled in the internal test, update through Google Play when build 11 is available. Keep Statify installed and stay signed in to preserve writing on this phone. Check the [release record](docs/live-android.md#internal-testing-snapshot) and [upgrade steps](docs/live-android.md#verify-a-play-installation).

Build 11 replaces the story with a single thought. The app has no usage analytics SDK in this release. Choosing categories and joining an edition are separate choices.

This build uses [statify.today](https://statify.today/) for Statify service requests, [privacy and deletion](https://statify.today/docs/privacy.html) and support. Check [the domain and callable routes](docs/live-android.md#statify-service-addresses) before installing a configured build.

Google Play uses `com.theharithsa.statify`. For an upload candidate, follow the [Play build checks](docs/live-android.md#prepare-a-play-build). The public CI bundle is unsigned and lacks the private configuration.

1. Sign in with Google. A working internet connection and a configured Firebase app are required. The unconfigured build stops at sign-in.
2. Allow foreground approximate location to find your city, or choose a city by name. You can change it when you travel.
3. Choose thought categories and a style, or tap **Skip for now**. Turn on reminders only if you want them. A full beta displays a message and lets you retry another day.
4. **Today** shows one reviewed thought at 6 am and 6 pm by your selected city’s clock. The previous evening continues until 6 am. An [offline thought](docs/live-android.md#offline-reading) stays in place when you reconnect. You can read, bookmark or share it on this phone.
5. Tap **Write**. **Keep it** saves paragraphs on this phone. **Let it go** fades the words away. Either choice counts as a pause. Find saved writing under **Profile → Saved → Writing** in build 17, **Profile → Saved → Thoughts** in build 16 or **Profile → Saved thoughts** in earlier builds. Signing out erases the device copies.
6. Opening online after signing in and accepting version 3 counts your account once per edition. Only totals of three or more are visible. **Talk to someone** stays available on Today, the writing page and Profile.
7. [Cloud history](docs/live-android.md#bookmarks-lines-and-cloud-history) starts off. A pause can sync for an issued thought. Only **Keep it** marks writing as kept. Your words stay on your device.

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

### Agreement and optional analytics

Builds 14–17 use agreement version 3. Build 13 uses version 2. The [analytics choice](docs/live-android.md#policy-and-measurement-review) stays separate. Change it in **Settings → Analytics**. Debug and unconfigured builds keep usage transport disabled.
