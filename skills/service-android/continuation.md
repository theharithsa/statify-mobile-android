# Android 0.4.2 · internal release · 25 December 2026

[Build 10](../../docs/live-android.md#internal-testing-snapshot) is available to the existing Google Play internal QA group. Reviewed the service, deployment, testing, documentation and handoff guidance against `908e584cfdd54d8d09390c438e667f08c8b2a6e0`. Updated README, changelog, Android release evidence, this skill, its continuation and the catalog.

Keep closed testing and production separate. Follow [the Play device procedure](../../docs/live-android.md#verify-a-play-installation) and track real-device acceptance under [issue #5](https://github.com/theharithsa/statify-mobile-android/issues/5). Coordinate a new code with all Android candidates before issuing a replacement. Never restore the timeout-copy implementation.

# Earlier Android 0.4.2 draft · build 10

Reviewed base `ef1e9cdae8285bd952ff7ba18512fdcdaf7766ca` for [issue #28](https://github.com/theharithsa/statify-mobile-android/issues/28). The [Play observation](../../docs/live-android.md#internal-testing-snapshot) showed internal 0.4.1 (9) and closed Alpha 0.3.0 (3) in review on 25 December 2026 IST. Build 10 carries the timeout correction forward without changing routes, account data or the package. Keep it local pending review. Verify the next available version code before any upload, including on later product branches.

# Earlier timeout regression evidence · source based on 0.4.1

25 December 2026 IST. [Issue #28](https://github.com/theharithsa/statify-mobile-android/issues/28) starts from `a661e271b46c2558c6a1007a6bf7b1b58f9a6628` and preserves the current release line, request bodies and account state. The isolated [callable test](../../docs/testing.md#statify-domain) uses the packaged Android SDK without invoking the server. Check Google sign-in, profile loading and a current edition on the exact signed candidate before rollout. Preserve the URL and timeout together in any recovery build.

The clean unconfigured build passed 36 JVM checks and 40 API 37 emulator cases with no skips. The regression exercised all 13 callable references in airplane mode. Restoring only the old copying method in an isolated control build failed the same-object check on the first route. Reviewed project-implementation, project-testing, project-documentation and project-handoff. Updated the Android skill, this continuation and the service catalog. No change to the deployed backend, Hosting routes, private writing or measurement settings.

# Android 0.4.1 candidate · build 9

[Issue #18](https://github.com/theharithsa/statify-mobile-android/issues/18) starts from `7bcc7bbde511e25862253a1fb9eb7a32afe59200`. [StatifyEndpoint](../../app/src/main/java/com/statify/app/StatifyEndpoint.java) supplies the fixed first-party URLs. LiveClient uses the Firebase SDK with Auth and App Check intact. Statify owns the callable, privacy and contact routes. Preserve external source links. There is no preference migration or new permission. The historical sample Functions remain unchanged.

25 December 2026 IST. Reviewed project-implementation, project-testing, project-documentation, project-deployment and project-handoff under `skills/`. Updated the service-android skill, continuation and catalog. The unconfigured tree passed debug APK and instrumentation APK assembly, 36 JVM tests without skips, release lint and unsigned minified release bundle generation. All 13 compiled URLs matched the proposed Firebase Hosting rewrites and service targets. `PYTHON=python3.12 sh scripts/check.sh` passed 62 tests, local links and documentation build. Verify the [domain and signed-in paths](../../docs/testing.md#statify-domain), emulator, required CI and signed Play build separately. Record each outcome on the issue. If any route fails, hold distribution and restore the last good Hosting configuration before retesting.

# Android 0.4.0 candidate · build 8

[Issue #16](https://github.com/theharithsa/statify-mobile-android/issues/16) starts from `c3e1762f9f190d0c54871454bee54e8c55a689ed`. `Edition` owns the [city clock](../../docs/live-android.md#morning-and-evening). Use the existing slot IDs 1 and 3, including yesterday evening before 6 am. The [history contract](../../docs/live-android.md#bookmarks-lines-and-cloud-history) separates explicit device saves, short-lived cached editions, history consent and learning. `ThoughtLibrary` supplies reviewed offline lines, `PauseBook` owns private writing, and `PauseHistory` limits queued activity to approved actions. Preserve bookmarks and private lines during updates. Coordinate any rollback with the backend clock.

Reviewed service-android, catalog, project-implementation, project-testing, project-documentation, project-deployment and project-handoff. Updated the Android skill and catalog. On 24 December 2026 UTC, release lint caught a content capture guard one API level too low. The guard now requires API 30. The 60-choice guard initially caught a morning shortage. The approved asset now has 60 ordinary morning choices and 84 evening choices. On the local working tree, `PYTHON=python3.12 sh scripts/check.sh` passed 62 tests. Debug APK and test APK assembly, the unconfigured release bundle, 34 JVM tests and release lint passed. The debug APK and bundle each contained 121 reviewed thoughts with drafts off. Run [the privacy and clock checks](../../docs/testing.md#two-editions-and-privacy), existing reader checks, required CI and a signed Play verification against the actual candidate. Record track and installation evidence separately on the issue. Do not infer delivery from a scheduled task or a debug test. The public sample Functions remain historical.

# Android 0.3.4 candidate · build 7

[Issue #14](https://github.com/theharithsa/statify-mobile-android/issues/14) starts from `ec41d3520d4c8df044cd7cb4f51f70a0126d0854`. The [native reader](../../docs/live-android.md#read-inside-statify) shows a selectable summary, attribution and an explicit publisher link. The publisher controls the original article. Keep links out of the summary itself. A link must use the verified edition’s HTTPS URL, including when summary retrieval fails. Preserve the compact navigation, edition thought and reports.

Use the [updated response contract](../../docs/live-android.md#response-contract) for embedded summaries, offline history and authenticated retrieval. The service reuses verified summaries in Firestore. Older payloads may carry paragraphs alongside the summary. Ignore them on read and save. Reverting to build 6 requires a compatible server response with full article text. Preserve local preferences and history during recovery.

24 December 2026. Reviewed service-android, project-implementation, project-documentation, project-testing, project-deployment and project-handoff. Updated the service skill, continuation and catalog. The public sample Functions are unchanged. On the local working tree, `PYTHON=python3.12 sh scripts/check.sh` passed 62 foundation tests, Markdown links and the documentation build. Record the [reader checks](../../docs/testing.md#native-reader-and-navigation), required CI jobs, signed Play candidate and installation results against the current revision. Earlier build evidence applies to its original version only.

# Android 0.3.3 candidate · build 6

[Issue #12](https://github.com/theharithsa/statify-mobile-android/issues/12) starts from `b8c9cf0a837bc6509efffe0cf133be78485b72b5`. MainActivity and Surface keep navigation pinned and restore Today and reader positions. PinnedNavigation compacts the header. LiveEdition and ArticleBody validate the [lead and full article](../../docs/live-android.md#response-contract) together. An older summary alone cannot fill either section. LiveClient requests a complete article by edition ID when a matching copy is unavailable. The existing history setting and expiry apply. No new permission or storage migration is required.

24 December 2026. The complete reader passed 28 JVM tests and 62 foundation checks. The debug APK, release bundle and release lint succeeded. Repeat the [full checks](../../docs/testing.md#native-reader-and-navigation) for the revised article contract, including stale cache recovery and offline reopening of both sections. Verify the signed Play installation separately. Track publication, live source checks and account recovery on the issue. Roll back by reverting the reader and header changes together while preserving saved preferences. Reviewed service-android and its catalog entry. The public sample Functions are unchanged.

# Android 0.3.2 candidate · build 5

[Issue #10](https://github.com/theharithsa/statify-mobile-android/issues/10), based on `8e7b6bdfdc87cac87dcfd4456701193e18deff30`. LiveEdition validates the optional pair in the [response contract](../../docs/live-android.md#response-contract) and preserves it in the story cache. MainActivity shows the city and approximate distance separately from the original publisher. The backend selects the story. Android needs no new location access.

24 December 2026. A clean unconfigured checkout with JBR 25 and SDK 37.0 passed all 20 local JVM tests and built the debug APK, instrumentation APK and unsigned release bundle. Release lint found seven warnings in unchanged resources and drawing classes and zero errors. All 62 foundation checks and four isolated sample Functions tests passed. Reviewed project-implementation, project-testing, project-documentation, project-deployment and project-handoff. Updated service-android, its continuation and the catalog. The sample Functions service is unchanged.

Verify the [emulator journey and live selection](../../docs/testing.md#android-news-and-thought-recovery), required PR jobs and signed Play installation against the current candidate. Run offline instrumentation only on a disposable emulator. For rollback, the backend can omit both new fields to restore the generic regional label. Preserve existing city and history preferences.

# Android 0.3.1 candidate · build 4

[Issue #8](https://github.com/theharithsa/statify-mobile-android/issues/8), based on `ce3c12997f582d9f56153f86e78b340078907de2`. A signed-in reader with a confirmed city sees a thought as soon as Today opens. Pending, quiet and unavailable news each have their own presentation. The existing article and the optional standalone reflection use the same city, slot and expiry guards. Only an unexpired verified story enters history. See the [response contract](../../docs/live-android.md#response-contract).

24 December 2026. Local Android candidate checks used a clean checkout without Firebase configuration, JBR 25, SDK 37.0 and the [documented test tasks](../../docs/testing.md#android-news-and-thought-recovery). The debug and instrumentation APKs and unsigned release bundle built. Release lint found seven warnings in unchanged resources and drawing classes and zero errors. All 18 JVM tests, 62 foundation tests and four isolated Functions tests passed. Reviewed `skills/project-implementation`, `skills/project-testing`, `skills/project-documentation`, `skills/project-deployment` and `skills/project-handoff`. Updated `skills/service-android` and `skills/catalog.json`. The sample Functions service is unchanged.

The Android release owner should link the PR to #8, check its emulator and other required jobs, then verify the configured Play build on a certified installation. Test cold start, sign-in, denied location, switching cities, offline retry, genuine publisher attribution, recovery after a quiet slot and actual scheduled notifications. The earlier 0.3.0 observations below concern a different candidate.

# Android 0.3.0 candidate

## Internal testing · 24 December 2026, 11:56 UTC

[Issue #5](https://github.com/theharithsa/statify-mobile-android/issues/5) remains open. Reviewed [PR #6](https://github.com/theharithsa/statify-mobile-android/pull/6) at merge `6b0ffaf4fdee345a67ab9c12ec31adccafb0ef5f`. Verified [Android CI](https://github.com/theharithsa/statify-mobile-android/actions/runs/51571809312), the signed bundle digest and the embedded R8 mapping against the retained copy. The [test record](../../docs/live-android.md#internal-testing-snapshot) separates the successful Play installation from the blocked App Check attempt. Keep Alpha on hold. The Android maintainer should repeat [sign-in and profile recovery](../../docs/live-android.md#verify-a-play-installation) on a certified phone and record the result in a new dated entry.

## Earlier build checks

Issue #5 continues from 62a21b1. The registered application ID is now the default. Version code 3 is unchanged. Verified the merged debug and release provider authorities, unsigned release bundle, debug APK, test APK, 12 JVM tests and release lint with zero errors. Isolated Gradle checks rejected missing configuration, a different package, a missing web OAuth client and a different backend ID. A synthetic client generated the expected OAuth resource. Check GitHub emulator results for this head and verify the actual signed installation before reporting live sign-in. Reviewed project-deployment and updated service-android and its catalog entry.

Issue #5 extends #1 and #4 in PR #3. Read the [integration guide](../../docs/live-android.md). A previous pilot device receiving FCM is separate evidence. Recheck Google OAuth, App Check, Firestore profile recovery and scheduled reminders on the final Play installation. Mock Android provider tests cover four countries. Production has no instrumentation sign-in path. Reviewed design, implementation, testing, service-android and catalog registration. Keep the signing key and app configuration local.

# Android design review

Issue #1 and PR #3. Starting revision 7bdb2fe. Active work is the local Android design. The selected logo is C3, the butterfly and fuller ripple. Keep both light and dark versions. The user requested design review before any backend work.

The 0.2 candidate adds a launch animation, device sign-in and guest profiles, onboarding, topic cloud, reader, history, image editor and settings. Locally verified debug build, unsigned release bundle, release lint, three JVM tests and eight Android 17 emulator flows. The emulator lacks a secure screen lock. The fallback and guest path were checked. MediaStore produced all three PNG sizes and the Android chooser opened. Real third-party posting, API 26–28 file picker, physical devices, production identity and cloud delivery remain unverified. No deployment or merge.

Reviewed skills/project-design, project-implementation and project-testing. Updated service-android and skills/catalog.json. The server pilot is unchanged. Next collect visual feedback, recheck PR automation, then resolve staging choices in [the plan](../../docs/statify.md). GitHub onboarding follow-up remains in issue #2.

The repository moved to theharithsa/statify-mobile-android with issue and PR history preserved. Public documentation lives in [statify](https://github.com/theharithsa/statify/issues/1). Use the new Android URL in all links. The split only changes documentation. Reviewed service-android and the unchanged catalog.

## Live integration · issue #4

Review the [Android pilot](../../docs/live-android.md). The same PR adds the configured opt-in path and keeps an unconfigured public build. Reviewed the implementation, testing and deployment workflows. Updated the Android service skill and catalog. The separate backend owns deployment, source licences, Gemini and scheduler configuration. The local Functions prototype is unchanged. Keep real Google services files, debug registrations and device evidence out of git. Physical Play Integrity and wall-clock cadence require separate evidence.

Configured Android 17 testing also verified practical versus reflective selection on separate installations, background FCM, notification opening, duplicate suppression, preference sync, opt-out at onboarding and removal of the disposable second account. Temporary debug registrations are revoked. Refer to [the Android verification record](../../docs/live-android.md). Six required main-branch status contexts were verified through the GitHub rules API. The rest of onboarding remains tracked separately in issue #2.

The Android CI verifier rejects skipped tests. The candidate adds explicit launch, navigation, preferences, denied-input and offline recovery journeys. Local API 37 ran all 23 instrumentation tests. Verify GitHub API 35 independently.

## Review for #23

The candidate changes only active flags for [eleven noon-only IDs](../../docs/noon-retirement.md). Compared both mirrored libraries with the proposed content checker. All eleven were classified as retirements, with zero text edits and zero additions. The two candidate JSON files are byte-identical. The Android debug JVM task passed offline. The local foundation suite passed 62 tests. Reconcile pending reviewed additions and the two mobile and service copies before publishing. Approval and deployment are separate.
