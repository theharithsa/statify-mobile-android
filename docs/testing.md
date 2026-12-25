# Foundation checks

## Android news and thought recovery

Use the [Android prerequisites](../README.md#run-locally). Run the following on a clean checkout without Google services configuration.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:bundleRelease :app:lintRelease
```

`EditionTest` covers local morning and evening boundaries, year rollover and daylight saving changes. `LocalThoughtTest` checks the reviewed asset, unique IDs, coverage and city clocks. `EditionResultTest` covers legacy and new response shapes, sensitivity, regional sources and rejected metadata. On an isolated disposable emulator, run `./gradlew :app:connectedDebugAndroidTest`. The offline runner resets the test account. Its `AppFlows` cases cover a pending request, empty coverage, a standalone reflection with feedback but no training, offline recovery, a valid cached story and invalidated copies. Check the [installed Play build](live-android.md#verify-a-play-installation) separately.

For build 5, `EditionResultTest` also checks a nearby city across a cache round trip, the 1 and 200 km boundaries and invalid or incomplete metadata. Run `AppFlows#nearbyCreditFollowsTheStoryWithoutMovingTheReader` in the isolated suite. Confirm that the city and distance appear in Today, the article and a saved copy after a failed refresh. When local coverage returns, the new story should say **Around you** and the previous story should retain its own city in history. A real backend check must separately verify that an eligible local story wins and that the next choice is the nearest city with eligible coverage.

## Statify domain

Run `CallableTimeoutTest#timeoutPreservesEveryUrlReference` on a clean emulator. It creates an isolated Firebase app with test settings, constructs a real SDK reference for each Statify URL and checks that setting the timeout keeps the same object. Each timeout must be 120,000 milliseconds, and a separate reference must remain unchanged. The test invokes no callable and deletes its fixture. Run this check after changing Firebase dependencies or the request builder. It does not verify live routing or authentication.

1. Run the [isolated Android checks](#android-news-and-thought-recovery). `StatifyEndpointTest` checks the exact HTTPS URLs and the complete callable list. `AppFlows#privacyAndContactOpenOnlyStatifyWithoutAccountData` intercepts the browser handoff from sign-in, Settings and Privacy & history. Check the contact anchor, absence of private extras and [original publisher destination](#native-reader-and-navigation).
2. Verify the public certificate for `statify.today` and open the [privacy notice](https://statify.today/docs/privacy.html#contact). Check the contact heading and account deletion instructions. For every route in [StatifyEndpoint](../app/src/main/java/com/statify/app/StatifyEndpoint.java), send a single unsigned JSON POST with the body `{"data":{}}` and content type `application/json`. Expect HTTP 401 with callable status `UNAUTHENTICATED`. Any redirect, HTML, success response or missing route blocks release. Check an unknown API path returns 404.
3. On an enrolled [Play installation](live-android.md#verify-a-play-installation), verify sign-in, profile recovery, search and edition retrieval. Check delays against the 60-second [Firebase Hosting timeout](https://firebase.google.com/docs/hosting/functions). On an ambiguous timeout, check the confirmed state before retrying a change. Keep request headers, bodies and identifiers out of evidence.

## Two editions and privacy

- Run `PauseHistoryTest`. A saved thought can lose its bookmark and keep its private line. Check line length, invalid dates, unknown actions, wrong slots and the four-field history request. An invalid cloud row must never create a bookmark.
- In `AppFlows`, check `offlineGentleLinesDoNotRepeatUntilTheirSlotIsExhausted` against the bundled JSON. Check ordinary rotation separately in the service suite. Match at least 60 unique ordinary lines per active slot. Do not broaden the release set to hit a target.
- Use `optionalCloudHistoryDoesNotUploadWordsOrRequireLearning` and `clearingRotatesGrantAndDiscardsOfflineSavesWithoutTouchingLearning`. Save, edit and delete a synthetic local line. Check account isolation on sign-out, device deletion, failed network recovery, revocation and stale grants. Try **Profile → Saved thoughts** without a connection.
- Check foreground previews for reviewed ordinary IDs and neutral fallback for unknown or gentle IDs. Test actual background and lock-screen behavior separately. Recovery from a missing story should require no error prompt. Verify **Settings → Refresh edition** remains available for a manual check.
- Validate the [two-window contract](live-android.md#morning-and-evening) against a deployed service with selected-city time distinct from device time. Confirm the pre-6 am evening uses the prior date and retains the same private line. Check legacy history remains readable until it expires.

## Native reader and navigation

Use the [isolated Android setup](#android-news-and-thought-recovery). From [build 7](live-android.md#read-inside-statify), check these paths in the JVM and instrumentation suites.

- Run `ArticleBodyTest` for embedded and fetched summaries, exact URL matching, opt-out, expiry, travel and replacement within a slot. Check the 60 and 600 UTF-16 unit limits and reject invalid text. A valid legacy summary must survive without rendering or caching the former paragraphs.
- In `AppFlows`, run `preparedReaderShowsSummaryWithoutAnotherRequest` and `readsInsideStatifyAndReopensWithoutNetwork`. Verify the embedded summary opens without a second request and the saved summary survives recreation offline. Check the publisher, publication time, **In brief**, **AI-assisted summary by Statify** and applicable news attribution.
- Run `publisherOpensOnlyOnExplicitTap` with a synthetic URL. Intercept external navigation and verify opening the reader makes no handoff. Tapping **Read on** must target the exact publisher URL with `ACTION_VIEW` and `CATEGORY_BROWSABLE`. Check that an unavailable browser leaves the reader usable.
- Run `readerRetriesAndKeepsTheThoughtWhenTheSourceIsUnavailable` and `lateArticleCannotReopenReaderOrModifyHome`. Confirm unavailable and offline states preserve the thought and source action, retry can recover, and a late response cannot replace Today.
- Run `PinnedNavigationTest`. Check the 68 dp header at the top, the 48 dp compact row, the History jump and return, and the reader position after activity recreation with motion disabled in dark mode.

On a configured installation, compare the summary with the original article. Verify the destination, publisher, key facts, useful context and relevant caveats. Check both themes, large text, text selection, reporting and the return position. In an isolated backend test with two eligible readers, verify identical summaries for the same source and no second generation. Keep device logs, account details and source text out of public evidence.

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
