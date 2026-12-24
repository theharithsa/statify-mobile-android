# Foundation checks

## Usage analytics checks

Check the installed upgrade as well as Welcome. Verify the Today notice persists through recreation and offers an immediate opt-out. Exercise a fresh offline start, loss during use, a slow link, immediate withdrawal and a forced restart. Compare app-only UID counters and matching provider events across at least two batches. A zero count in a time range cannot prove deletion of a queued event. Keep the draft blocked until this is resolved.

For isolated debug builds only, add `-Pandroid.testInstrumentationRunnerArguments.class=com.statify.app.UsagePrivacyProbe -Pandroid.testInstrumentationRunnerArguments.privacyProbe=true` in place of the synthetic operation selector below. Begin offline. Follow the test status markers on a disposable emulator to connect, disconnect, reconnect and confirm that an operation from a prior grant never completes. Repeat separately with each synthetic provider. Never place a production configuration in source control.

Use a disposable emulator without accounts. Ordinary debug builds and the offline test runner send no measurements. Run the regular Android checks and confirm that `UsageTest` covers the fixed field list, private operation exclusions, coarse errors, repeated completion, withdrawal and cross-session callbacks. `AppFlows.deviceAnalyticsChoiceSurvivesRecreationAndSignOut` exercises the actual controls with an in-memory recorder. Recheck sign-in and both states under **Settings → Privacy & history**. A fresh installation starts on. Turn it off and verify no new events after recreation, sign-out or a subsequent account. Re-enabling must not replay earlier actions.

Inspect the instrumented release manifest. Advertising ID permissions and automatic Firebase initialization should be absent. Automatic analytics collection, ad storage, ad targeting, advertising ID access and automatic screen events must stay disabled. Verify [provider behavior](live-android.md#usage-analytics) with a configured release before distribution.

### Optional synthetic checks

These two manual checks send test data to real services. They are excluded from normal builds. Use a newly created emulator only, select its serial explicitly and keep all logs and configuration outside Git. Each invocation requests one custom operation with fixed values. The service SDKs may also emit session metadata. Run only the authorized check.

```sh
export ANDROID_SERIAL=emulator-5592  # substitute the disposable emulator serial
./gradlew -PstatifyApplicationId=com.theharithsa.statify.synthetic \
  -PstatifySyntheticTelemetry=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.statify.app.SyntheticUsage \
  connectedDebugAndroidTest
```

Check for `com.statify.mobile.synthetic_check` with synthetic environment, Android platform, `event.authority=client-observed`, `schema.version=1` and an OK outcome. Verify the `statify.synthetic_check` user action separately on the `synthetic_check` view. A green instrumentation test alone establishes only that the SDK path ran.

For Google Analytics, use the ignored, matching `app/google-services.json`. The check installs the registered package on the selected emulator. Never use a personal or enrolled test device.

```sh
adb shell setprop debug.firebase.analytics.app com.theharithsa.statify
trap 'adb shell setprop debug.firebase.analytics.app .none.' EXIT
./gradlew -PstatifySyntheticAnalytics=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.statify.app.SyntheticUsage \
  connectedDebugAndroidTest
```

Verify `statify_synthetic_check` in the intended stream’s DebugView. Record SDK dispatch, successful upload and destination read-back separately. Do not publish raw device logs. Use a fresh emulator for the next run.

## Android news and thought recovery

Use the [Android prerequisites](../README.md#run-locally). Run the following on a clean checkout without Google services configuration.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:bundleRelease :app:lintRelease
```

`EditionTest` covers morning and evening boundaries, year rollover and daylight saving changes. `LocalThoughtTest` checks reviewed copy, rotation, opt-in categories and coverage. `EditionResultTest` checks payload validation, cache minimisation, count thresholds and the category mode marker. An older body with an article must keep only the issued thought and its metadata.

Use `fixture-reader-a` and `fixture-reader-b` with Business and Growth, practical style and a first morning of 1 January 2026 to compare the first twelve IDs against the backend. Run the sixty-day synthetic rotation with enough stock to fill all forty chosen turns, then with tiny, empty and evening-only choices. Exercise mid-rotation retirement, category withdrawal, the three-item style limit and slot-specific resets.

On a disposable emulator, run `./gradlew :app:connectedDebugAndroidTest`. OfflineRunner clears test preferences. Never run it on a device with a real profile. Check the [installed Play build](live-android.md#verify-a-play-installation) separately.

## Statify domain

Run `CallableTimeoutTest` on an isolated image. It exercises all custom URL references through the installed SDK without calling the network. A second, local-only check can connect a test Android package to Functions and Firestore emulators under a demo project. Use a fixed synthetic account only in the emulator harness. Check profile, city, reminders off, current edition, suppressed count, stale join rejection, cloud metadata, rejected writing fields, invalidated grants, sign-out and refusal after sign-out. Never ship a test origin or bypass authentication in a release.

1. Run the [isolated Android checks](#android-news-and-thought-recovery). `StatifyEndpointTest` checks the exact HTTPS URLs and the complete callable list. `AppFlows#privacyAndContactOpenOnlyStatifyWithoutAccountData` intercepts the browser handoff from sign-in, Settings and Privacy & history. Check the contact anchor, absence of private extras and [support destinations](#native-reader-and-navigation).
2. Verify the public certificate for `statify.today` and open the [privacy notice](https://statify.today/docs/privacy.html#contact). Check the contact heading and account deletion instructions. For every route in [StatifyEndpoint](../app/src/main/java/com/statify/app/StatifyEndpoint.java), send a single unsigned JSON POST with the body `{"data":{}}` and content type `application/json`. Expect HTTP 401 with callable status `UNAUTHENTICATED`. Any redirect, HTML, success response or missing route blocks release. Check an unknown API path returns 404.
3. On an enrolled [Play installation](live-android.md#verify-a-play-installation), verify sign-in, profile recovery, search and edition retrieval. Check delays against the 60-second [Firebase Hosting timeout](https://firebase.google.com/docs/hosting/functions). On an ambiguous timeout, check the confirmed state before retrying a change. Keep request headers, bodies and identifiers out of evidence.

## Two editions and privacy

Use a test note in an older debug build, update in place, then open and edit the same note. Verify reminders that were off remain off. Exercise a long multilingual note, Back confirmation, forced save failure and retry. Check that a rotation or destroyed Activity can resume a draft in the same process and a killed process restores only kept writing. Try the support shortcut with large type, TalkBack and the keyboard open. Intercept actions before a real call.

- `PauseHistoryTest` covers paragraph breaks, length bounds, invalid dates and the four-field history request. Verify existing private lines on an upgrade. Save multiple paragraphs, edit them, then cancel a deletion and confirm the words survive. Confirm deletion removes the writing and retains any bookmark.
- In `AppFlows`, check blank input, Keep it, Let it go, Back, rotation, sign-out, grant rotation, history opt-out and an offline request that finishes after the writing page opens. Check that text never appears in an intent, share card, network body, saved instance, device backup or notification. Test delayed callbacks with motion both enabled and disabled.
- Verify the same locally displayed thought after a late response, app recreation and a cold launch. Reject a duplicate reminder and a mismatched reaction, report or cloud save. Keep the local copy when a reminder and fetch race. Allow a new thought after city changes, restricted-category withdrawal and an edition boundary.
- Run `ReaderRestartTest` in three separate instrumentation invocations with `-e reader a`, `-e reader b` and `-e reader a`. Force-stop the isolated app between invocations. On a disposable device with notification permission, verify a posted notification is removed too. The test checks for stale account preferences and cached share images before signing in.
- Confirm counts below three are hidden, a failed join can be retried, opening the page never joins and cloud history can remain disabled. Repeat on the backend emulator with two simultaneous joins for one account. Exercise the 51st registration and recovery after a place opens.
- Check [city-local boundaries](live-android.md#morning-and-evening), a neutral foreground preview for an unknown ID, and reviewed foreground reminders for ordinary and Gentle IDs. Confirm real lock-screen and scheduled delivery separately.

## Native reader and navigation

Build 10 replaces the reader with writing. `PinnedNavigationTest` checks the reversible header, History anchor, dark mode and the pinned support link while scrolling. Also check the IME on small screens with system text scaling. Inspect reduced motion and all three share formats.

Before each release, check the [support links](live-android.md#talk-to-someone) against the current primary sources. In isolated tests, intercept `ACTION_DIAL` for `tel:14416` and `ACTION_VIEW` for `https://findahelpline.com/`. Verify no personal extras or clip data, the offline dialog and the directory-only choice outside India. Do not place a test call to a support line.

## Repository checks

Use the [supported Python version](../pyproject.toml) and a POSIX shell (Git Bash or WSL on Windows). The foundation scripts use the standard library. CI checks the minimum and latest stable Python on Windows and Linux, and runs pinned Ruff and actionlint.
Git is needed for revision diagnostics and their tests. The required `foundation`
check aggregates Linux and Windows jobs; both must pass. Each job runs with
default-encoding warnings treated as errors.

```sh
sh scripts/check.sh
# Windows Git Bash, when Python is installed as python rather than python3:
PYTHON=python sh scripts/check.sh
# Strict encoding audit (use python instead of python3 on Windows):
python3 -X warn_default_encoding -W error::EncodingWarning -m unittest discover -s tests
python3 scripts/check_foundation.py --json
python3 scripts/check_foundation.py --ready --json
```

The shared entrypoint validates metadata, versions, skills, local Markdown links, the public documentation build and its HTML links, and unit tests. In PR CI it also requires a documentation impact decision in the PR body. README, catalog and CI use the same entrypoint. Foundation validator JSON includes `ok`, deterministic `errors`, and `ready` (whether discovery checks were requested). Failures exit nonzero.

The [schemas](../schemas/README.md) own field shapes. The Python gate adds internal-path/reference/dependency checks and ready/active semantics. Tests cover multi-error diagnostics, malformed structures, schema/constant parity, SemVer, service generation and rollback, link failures, CI command agreement and ruleset dry-run behavior.

For actual application suites follow the [test contract](../.agents/skills/app-launchpad/references/testing.md) and [evidence rules](../.agents/skills/app-launchpad/references/evidence.md). Record real commands/prerequisites in the relevant service skill after stack selection. `examples/` is synthetic reference material and never execution proof or a cataloged service. Raw local artifacts remain ignored under `qa/local/` or `qa/raw/`.

`PYTHON` selects one executable (a quoted path may contain spaces), not a command
plus arguments. On Windows, use `py -3` to locate/install Python if needed, then
set `PYTHON` to that executable; `PYTHON="py -3"` is not supported. UTF-8 mode is
not required. Symlink tests skip only when the platform denies or lacks symlink
creation; path, collision and lock tests still run. Missing review commits produce
a warning when Git history is available; fetch history or review and refresh the
continuation. Source archives can validate without Git history.
