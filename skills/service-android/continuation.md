## Android 0.18.0 · build 33 · issue #93

Reviewed base `aa8db455d5bfb998c86433d0a4ac626f3c8e4628`. OfflineRunner simulates the identity, provider and network. Verify actual Google Password Manager sync and Play Integrity on two signed phones before rollout. A credential cannot retroactively recover an old sign-out. Coordinate the backend and privacy guide first. Verify version code 33, package, upload certificate and mapping against the release bundle. This candidate targets closed Alpha only.

## Build 32 · issues #80 and #84

The combined reader includes the fixes from #81 and #87. Compare the signed 0.17.3 bundle against build 31 on upgrade and clean installation. Track physical linked-phone recovery separately from simulated checks.

## Android 0.17.2 · build 31

[Return to Saved](https://github.com/theharithsa/statify-mobile-android/issues/84) combines the build 30 reader with the account return fix. Keep the existing content gates. Verify an upgrade from 30 and a clean install. Use the same signed bundle for internal testing and closed Alpha. Check both Play track states separately and retain the mapping privately.

## [Return to Saved](https://github.com/theharithsa/statify-mobile-android/issues/84)

Based on 6b27faf. Check the fix on the candidate containing the latest reader screens too. Coordinate [the guide and policy](https://github.com/theharithsa/statify/pull/89) before distribution. Existing sign-outs have no automatic key recovery if the old installation has already erased the key. Confirm the real-device handoff and latest cloud snapshot with synthetic data before release. Do not inspect reader content or log recovery material.


## Integrated reader · issue #82

Reviewed base `d3cadbd`. Use the production activity in the offline runner and the separate study for fixture review. Check paragraph alignment at 200% and recheck illustrated Saved entries, reading prompts and report routing after a source change. Verify signed sync, external targets, accessibility and real devices before release.

## Reader study · widgets and sharing

[Issue #82](https://github.com/theharithsa/statify-mobile-android/issues/82) · Base b9a933a. Use Preferences to inspect all widget targets, the guide, sample days and reminder wording. The share control opens a local image preview. Check the launcher confirmation, the pinned result and a cold start. Continue with physical launcher and accessibility checks before any production integration.

## Second reader study · c4f290e baseline

Android #83 now tests scene actions, bookmarked readings and non-exporting layouts in a separate sandbox. The writing screen discards text. Run the surfaces test before review and keep the study off the Play path.

## [Issue 82](https://github.com/theharithsa/statify-mobile-android/issues/82) · Reader study

Reviewed base `6b27fafe9569f31dc2ec19e0d08a4c42be8ce64c`. The isolated layout study passed both instrumentation tests on a disposable emulator at normal and 200% font scale. Existing Space tests and unit tests passed separately. See [testing](../../docs/testing.md#reader-study). Review motion and accessibility on a physical device before integrating. No release or sign-in changes.


## Offline withdrawals

[Issue 80](https://github.com/theharithsa/statify-mobile-android/issues/80) follows 6b27faf. The debug APK, JVM tests, release lint and 68 repository checks passed locally. On the API 37 emulator 25 tests covered cold and cached withdrawals, title refresh, saved readings, the nine-group cycle and all 153 available explanations. Recheck on a physical phone before release.

Apply bundled holds before loading the cache, widgets, bookmarks or explanations. Preserve the exact seed IDs across fetch failures. The three evening fallbacks are already published readings. Use them only for missing traditions and honor holds on each fallback ID. Verify nine distinct traditions across nine dates.

## [Return to Saved](https://github.com/theharithsa/statify-mobile-android/issues/84)

[PR 85](https://github.com/theharithsa/statify-mobile-android/pull/85) merged at `1ce6662`. The new regression reproduced the sign-out block there. The follow-up on `2e61507` separates server skips from queued writes, warns before clearing local bookmarks and preserves Cancel. The first local run after the fix passed 45 API 37 OfflineRunner tests and 67 JVM tests. The debug build, unsigned release bundle and release lint completed. The [website guide](https://github.com/theharithsa/statify/pull/89) is live at `204eee8`. Recheck the actual distribution candidate and signed two-phone recovery before release.

Existing sign-outs have no automatic key recovery if the old installation has already erased the key. Confirm the real-device handoff and latest cloud snapshot with synthetic data before release. Do not inspect reader content or log recovery material.

## Android 0.17.1 · build 30

Reworded the Space source credit in the reader, share image and content description. SpaceSceneTest covers the wording. Device rendering, a signed bundle and any Play submission are not done. Next: check a Space reading and its three share formats on a device before release.

## Android 0.17.0 · build 29

[Issue #76](https://github.com/theharithsa/statify-mobile-android/issues/76) · Reviewed base `b16045859fcf8ec5b95564477211313909adeea0`

Use ReaderGuide for first run and Settings replay. Preserve the chapter and scroll position across child pages. Delegate bookmarks, sync, widget placement and reading to real screens. Gate stories and verses through HomeEdition.companion, including on tap. GuideIllustration must never read writing or keys. Use WidgetArt and Butterfly.LINES for previews without calling Visits.record or the launcher. Keep the growth examples labelled, respect reduced motion and preserve large-text navigation. Run ReaderGuideTest and the full device suite in [testing](../../docs/testing.md).

## Android 0.16.0 · build 28

[Issue #74](https://github.com/theharithsa/statify-mobile-android/issues/74) · Reviewed base `ae39d092de0712428f2693f8fde72756b0ae1a4f`

Keep the first reading separate from consent, sign-in and city setup. Successful first registration opens ReaderGuide. Returning readers can replay it from Settings. Use the exact HomeEdition or current fact, normal bookmark checks and the secure editor. Never copy writing into the guide or advance it on a timer. Keep Skip and the primary action outside the scroll area. Use ReaderGuideTest, AppFlows and the device checks in [testing](../../docs/testing.md).

## Android 0.15.0 · guide and Space surfaces

[Issue #72](https://github.com/theharithsa/statify-mobile-android/issues/72) · Inspected base `134d7ee299d609d59899b7fb0fff923ce80398f3`

Keep Google sign-in available on every slide. Show contextual tips in first setup and make the tour replayable from Settings. Mention hidden details without spoiling them. A Space widget follows the same city, calendar, topic cadence and session as home. Bind taps to the fact ID and edition. Never include a note in a widget, a share or an intent. Render the same scene locally for each export ratio, including the spacecraft overlay. Exercise SpaceSurfacesTest alongside the ordinary widget suite.

## Android 0.14.0 · build 26

[Issue #70](https://github.com/theharithsa/statify-mobile-android/issues/70) · Reviewed base `99081da55ff2e41b0ab788fb03b5cdff90c012f8`

Use the signed Play package for the closed test. Check the current calendar, upgrade retention and the existing upload certificate. No offline client, unsigned starter prose or synthetic sign-in belongs in Play.

## Space preview

[Issue #68](https://github.com/theharithsa/statify-mobile-android/issues/68) · Inspected base `2e91f5146535a121772792932f1cb6f9ea2ea127`

Only Space enters the alternate home. Mixed selections use the ordinary reader and a stable edition cadence. Keep the topic outside ThoughtLibrary. Only an affirmative calendar reply enables the category in release. Keep fixtures synthetic in debug and exclude draft prose from the bundle. The private preview uses the supplied local material and a separate offline identity.

## Android 0.13.0 · build 25

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · Inspected base `824ef783134a51a3ad724fc805f1c1fc06fef12a` · [Verification](../../docs/testing.md#build-25-checks)

Review PhoneLink, LinkEnvelope, DeviceSettings and the account boundary in LiveClient together. The welcome code is public and single use. Approve it on another linked phone. A paused writer sends no key. Check physical camera scanning, Google reauthentication and signed restore separately from injected transport tests. Prior key QR instructions apply only to older builds.

## Android 0.12.1 · build 24

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · Inspected base `814304983144c96679e156c1c6449a86ba4bbf39` · [Checks](../../docs/testing.md#build-24-checks)

Build 23 stays an unpublished Play draft. Its debug APK implied portrait hardware from an activity orientation. Build 24 explicitly makes the feature optional. Verify signed bundle coverage in Play separately from local checks.

## Android 0.12.0 · build 23

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · Inspected base `976a38c5235fcdc94729c2ff9bb57ede3a1ee1fc` · [Verification](../../docs/testing.md#build-23-checks)

The candidate adds notice 6, account admission, up to four sync installations, automatic writing keys and local QR handoff. Saved now lives in **Settings → Saved & sync**. The share preview supports three export sizes. Reading refresh lives in About Statify.

Local debug JVM checks including key parsing, both debug APK builds and release lint passed during development. Repeat checks on the actual candidate. Verify server compatibility, Play disclosures, a signed multi-device restore and optional analytics delivery independently. No production rollout is established by these checks.

## Android 0.11.0 · build 22

[Issue #60](https://github.com/theharithsa/statify-mobile-android/issues/60) · Inspected base `1a84d5e72d1cebf220afd9182f556945e8ee704c` · [Checks](../../docs/testing.md#build-22-checks) · [Release plan](../../docs/release-plan.md#build-22-rollout)

The candidate replaces the browse list with **Settings → Check for updates** and includes library 6 with all 160 sourced explanations in revision 3. This includes the 111 revised entries, 22 with further edits. Reviewed additions travel on a separate revision of the existing reader check. Keep publishing and its production schedule distinct from client support.

Agreement 5 precedes the optional **Sync saved readings** choice. It restores public thought, story and wisdom references on each enrolled phone. The account grant, offline queue and pending deletion are independent of Cloud history, usage measurement and encrypted writing backup. New writing backup enrollment stays gated.

The weekly reader opens the verse reference within its pinned edition. The weekly refresh accepts up to 560 KiB of cumulative additions. The editorial target is seven verified thoughts and seven independently checked sacred readings a week. Never display a held entry to fill a quota.

An intermediate debug build passed focused JVM tests for `SavedBookmarkTest` and `PauseHistoryTest`. On an API 37 emulator in airplane mode, OfflineRunner passed 6 saved-sync cases, 23 saved reading, thought and backup cases and 5 history and local saving flows. Those checks used synthetic responses. Re-run the complete suite on the final revision. Verify the policy and disclosures, authenticated two-device restore, backend availability and Play artifact before reporting release. No production telemetry, deployment, approval or store status follows from these local results.

## Android 0.10.2 · build 21

[Issue #58](https://github.com/theharithsa/statify-mobile-android/issues/58) · [Reader and location checks](../../docs/testing.md#build-21-checks) · [Test tracks](../../docs/release-plan.md#build-21-rollout)

Keep the display deadline separate from the lifetime of a public update. Apply checked data on an idle reader or on return. Preserve a visible ID, including an alert, and skip an unpinned ordinary repeat when eligible alternatives exist. With history off, derive the order per edition and use only the existing visible marker. Bundle only the released base and independently reviewed public overlay. Reading library never creates a synthetic edition.

A bookmark resolves by public ID and exact current title. Expiry does not remove an explanation. Enforce withdrawals and known sensitivity. Keep sharing tied to a verified live edition and keep the local display restriction out of backup. CityLocator must cancel foreground work on exit. Keep coarse permission only, compare measurements across providers and never auto-follow a cached or disputed position. Confirm the final merged manifest, sensor test limits and Play identity before reporting a rollout.

## Closed build 20

[Issue #56](https://github.com/theharithsa/statify-mobile-android/issues/56) · [Rollout and activation](../../docs/release-plan.md#build-20-rollout) · [Regression checks](../../docs/testing.md#build-20-checks)

Keep the availability check in both WritingSettings and WritingBackup. Do not store it across launches. Never derive it from a reader ID, location or analytic. Test missing and expired access separately from restoration of an existing backup. The signed-in Play test is distinct from the successful synthetic emulator transfer.

## Android 0.10.0 · build 19

[Issue #54](https://github.com/theharithsa/statify-mobile-android/issues/54) · [Checks](../../docs/testing.md#build-19-checks) · [Rollout](../../docs/release-plan.md#build-19-rollout)

Preserve the private widget activity alias, edition and ID binding, sign-out redaction and no-count preview. Verify rollover and holds with WidgetRouteTest. Keep the manual and ambiguous city paths in CityFixTest. Use the reviewed reflection update on reportEdition and validate the exact title, source, version and hold before showing a book reference. See [the current reader](../../docs/live-android.md#pin-a-widget).

Keep device keys in Android Keystore. The recoverable cloud key must originate with the reader. Never transmit a key or include released entries in backup. Reconcile uncertain revisions before sending a fresh encrypted copy. Respect the [one-day recovery boundary](../../docs/live-android.md#writing-and-backup), separate consent, agreement 4, secure windows, account cleanup and usage exclusions. This guidance supersedes build 18 routing and older device-only instructions.

# Android 0.9.0 · build 18 · 25 December 2026

[Issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52) follows [build 17](https://github.com/theharithsa/statify-mobile-android/commit/e1c8e8ea263af4822b629619760a9573c227eb1d). Four home screen widgets, the Settings picker, account redaction, clock scheduling and native destinations share the existing Android service. The synthetic Pixel launcher walk covered all four pins, both themes, large type, withdrawal and sign-out. Widget checks passed on API 26. The local build, 44 JVM tests and release lint passed. See the issue for the full suite, final head, CI, Play status and device limits.

Use the [widget guide](../../docs/live-android.md#pin-a-widget) and [rollout checks](../../docs/release-plan.md#build-18-rollout). Check in-place upgrades and the current launcher before expanding distribution. A local preview may change after opening and an idle phone may defer a refresh. Retain agreement 3, existing analytics choices, no replay and private device-only writing. No service or store declaration is added.

# Android 0.8.1 · build 17 candidate · 25 December 2026

[Issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) follows [build 16](https://github.com/theharithsa/statify-mobile-android/commit/7be1d35a3e7d7a244a9ef39d57ccd7a7fa87ffe4). Library version 4 pairs each of the 160 active thoughts with its own reviewed explanation. All 59 earlier pairs are unchanged. The 101 additions passed a separate editorial review. Sensitive editions and withdrawn reflections still omit the explanation. Today moves the same thought and butterfly into a reflection. Keep the status bar continuous with the sky. Profile uses the linked Google photo or a local fallback. Check account changes with a delayed image. City lookup uses the bundled directory with regions and time zones. Retain manual selection and verify a real foreground fix separately.

[Writing](../../docs/live-android.md#read-your-writing) appears in both Saved views without requiring a bookmark. Test old notes, first saves after midnight, edits, restart, delayed cloud bookmarks and removal on the same installation. Recheck agreement 3 and independent analytics choices. Record the PR, tested revisions, [candidate checks](../../docs/testing.md#build-17-reader-checks), signed upgrade, privacy review and [track evidence](../../docs/release-plan.md#build-17-rollout) on the issue. Emulator fixtures alone cannot verify a live Google photo, Play installation or device location.

Local documentation checks passed for Markdown links, anchors and service paths. An independent read of the packaged directory decoded 237,941 places and 3,938 area entries. ID `geo-1277333` resolved to Bengaluru, Karnataka, IN, `Asia/Kolkata`. See the [tooling handoff](../service-foundation-tooling/continuation.md#city-directory--25-december-2026) for regeneration checks.

# Android 0.8.0 · build 16 candidate

[Issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48) starts from [build 15](https://github.com/theharithsa/statify-mobile-android/commit/333cc530dcaa7cabed56c3a9bed1bb163df513b9). The candidate brings the reference butterfly to the logo and adaptive icon, retains the full-page thought and Share actions, and adds [Profile → Saved](../../docs/live-android.md#find-a-saved-reading). Keep story and wisdom bookmarks on this device. Thoughts and notes retain their original edition dates. Older stories with no save date remain under Earlier saves in either view.

Before promotion, record the PR and tested revision, [device checks](../../docs/testing.md#build-16-saved-checks), signed upgrade, privacy review and [track evidence](../../docs/release-plan.md#build-16-rollout) on the issue. Verify both views, all four filters, midnight and travel, offline corrections and holds, sign-out and deletion. Preserve agreement 3 and existing analytics choices. This is candidate guidance only.

# Android 0.7.1 · build 15 candidate · 25 December 2026

[Issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) follows [build 14](https://github.com/theharithsa/statify-mobile-android/commit/9f3616ce1826a54c0eb92756bcb2062258e66f65). The candidate opens an individual thought or its reviewed reflection, restores Share on Today and centres the morning, evening and writing actions. The standalone page must preserve the exact line without a reflection event. Keep the same library, agreement, privacy choices and recording exclusions.

Follow the [reader checks](../../docs/testing.md#build-15-reader-checks) and [release plan](../../docs/release-plan.md#build-15-rollout). Record the PR, tested revisions, observed results, any failures and signed upgrade evidence on the issue. Check the two reading modes and the full-width Write action independently. This handoff describes the source changes. It does not establish a passing build, live telemetry or Play availability.

# Android 0.7.0 · build 14 · 25 December 2026

[Issue #44](https://github.com/theharithsa/statify-mobile-android/issues/44) follows build 13. Verify the [candidate](../../docs/release-plan.md#build-14-rollout) against [library 3](https://github.com/theharithsa/statify/releases/tag/v0.6.4), agreement 3, the live policy and the Play declaration. The backend contract still accepts the same signed-in join. The Android trigger moved to opening an edition. Do not treat the shared number as live viewers.

Record each store state and device check separately. Keep screen recording out. A future implementation needs its own choice and a physical phone exclusion test for all five private surfaces and their transitions.

# Android 0.6.1 · build 13 · 25 December 2026

[Issue #42](https://github.com/theharithsa/statify-mobile-android/issues/42) continues the [build 12 reader](https://github.com/theharithsa/statify-mobile-android/pull/41). The [rollout record](../../docs/release-plan.md#build-13-rollout) separates local checks, service verification, signed upgrades and each Play track. Append the verified candidate identity and live outcomes to the issue when available. This note records scope only.

- **Change 8.** The membership month comes from Firebase Auth. Visits counts distinct city-local days from 6 am on the phone. With analytics and cloud history off, verify a missed day, signing out and the next account.
- **Change 9.** Check [library updates and reporting](../../docs/live-android.md#online-readings-and-reports) against the current service. Leave multiline notes intact when a reading is withdrawn. Verify the independent hold list, offline startup, 30-day marker deletion and editorial alerts. A configured phone can see December 25–31 previews again on January 1–7.
- **Boundaries.** Policy version 2 and its date must agree with the public guide. Test the [isolated reader suite](../../docs/testing.md#build-13-reader-checks) before using a signed installation. A local adapter cannot establish receipt in a live environment. Keep release, monitor and store evidence separate.

# Android testing candidate · 25 December 2026

[Issue #40](https://github.com/theharithsa/statify-mobile-android/issues/40) integrates the four reader changes into 0.6.0 (12). The predecessor is 0.5.0 (11). The release edit changes version metadata and documentation. The component checks below predate the version bump. Repeat the Android checks for this integrated head, verify the signed artifact and put track evidence in #40. Check the selected city’s dates before treating a missing card as a defect. Keep background collection disabled.

# Agree before sign-in and choose analytics separately · 25 December 2026

[Issue #36](https://github.com/theharithsa/statify-mobile-android/issues/36). Version 1 of the policy appears before Google sign-in, including on upgrade. A returning reader can decline and choose a confirmed exit. Private writing stays locked if credentials expire. After sign-in both analytics buttons are equal and nothing is selected. Settings ends with Policy notes. A Yes enables the three reader opens and a count of distinct days for 1–7 January 2027 in configured builds. No leaves the reader unchanged.

A local API 37 airplane-mode run passed 12 integrated tests including the seven agreement cases. At 170% text size the first design pushed No below the fold. The revised choice area passed a device check for the visible height of both controls. One initial assertion used the wrong Android height property. The corrected test checks TextView minimum height. All 39 JVM tests, debug builds, release lint and an unsigned minified bundle passed. Lint reports nine warnings. The standalone signed synthetic adapter sent a single day count of 1 after Yes. A scoped receiver query returned that count. A separate loopback test found no requests before choice or on No and no new requests after withdrawal.

A synthetic adapter test cannot establish connected release behaviour. Check signed Play upgrade, real Google sign-in, signed device network traffic and the Play data safety form before release. Keep Firebase Analytics and backend telemetry off. Retain the withdrawal notice. Never add an item, tradition, writing, account identifier, location, support use, Keep or Let it go to usage events.

# Morning and evening readings · 25 December 2026

[Issue #35](https://github.com/theharithsa/statify-mobile-android/issues/35). One closed Daily card follows the edition. Seven morning summaries and eleven sourced evening lines are packaged for review. Nine traditions take turns. The opening follows the card’s bounds, then reveals each stroke, source and paragraph. The new butterfly uses the existing visibility-aware animation clock.

Seven focused API 37 tests passed in airplane mode, including three cycles of tradition rotation, all seven mornings, opt-out during download, no-file cases, release suppression, saved stories, source intents and sign-out. An additional on-device walkthrough exercised the native reflection, Back and evening opening. The offline source check matched 11 passages and rejected 64 mutations.

Before release, verify the signed upgrade, content judgement, publishers, screen reader, frame pacing and two unassisted readers. The test package does not activate the public feed. Its emergency withdrawal needs a new build. Keep automation and deployment separate.

# Open a reflection · 25 December 2026

[Issue #34](https://github.com/theharithsa/statify-mobile-android/issues/34). Tap a thought with a reviewed companion to read it offline. The butterfly and the same line of type travel together. Back reverses the transition. Write about it opens the private editor. Let it go clears the editor immediately and the remaining letters drift away. Only life-004 has a checked reflection. A missing companion or a sensitive edition stays still.

On an isolated API 37 emulator in airplane mode, three focused AppFlows tests passed. They cover an exact evening match, reuse of the same view, Back during the animation, the writing link, reduced motion and a missing companion. An initial run used the wrong edition. The fixture now selects an evening zone. Debug assembly and JVM tests passed.

Check a physical mid-range phone, TalkBack focus, enlarged type and two unassisted readers before release. Keep further writing out until review. No release or backend change is included.

# One good thing · review branch · 25 December 2026

[Issue #32](https://github.com/theharithsa/statify-mobile-android/issues/32) starts at `321dc8865d1439c0ef2142c2966e6be3c4c17290`. Reviewed project implementation, testing, documentation and handoff guidance. Updated the Android service skill and catalog. The [opt-in reader](../../docs/statify.md#one-good-thing) keeps its question, preference and saved summaries on the phone. The app reads only after consent. A disabled, unavailable or invalid batch shows no daily item. Reminders and cloud history stay separate. The approved 171-record thought asset matches backend revision `3adbe9d9a522fe2dc60b2ebc6fc0da9aa762b271` byte for byte in the project and unsigned AAB. Both rotation vectors come from the backend selector.

Local offline checks produced the debug APK, test APK and unsigned minified AAB with mapping. All 34 JVM tests passed. Release lint found zero errors and seven existing warnings. OfflineRunner passed 68 tests on a fresh API 37 emulator in airplane mode, including strict parsing, omission on invalid input, offer suppression, opt-out during a pending response, source intent interception, offline reading, sharing and account cleanup. Synthetic screenshots are local review evidence only. The foundation suite passed 66 tests. No real account, Hosting response, installation from Play or service deployment was tested.

Next verify the required PR checks, disabled Hosting file, city-local midnight, signed upgrade and [Play disclosure draft](../../docs/live-android.md#daily-card-and-play-disclosure-draft) before seeking release approval. Keep the public switch off during review. No version change, store submission, analytics or rollout belongs to this patch.

# Android reader verification · 25 December 2026

[Build 10](../../docs/live-android.md#internal-testing-snapshot) reached internal testing on 25 December. Reviewed the reader at `05c2f484ec8de81733022f5986c9bae790c9b4c7` with the main release at `908e584cfdd54d8d09390c438e667f08c8b2a6e0` for [PR #25](https://github.com/theharithsa/statify-mobile-android/pull/25). The app subtree stays identical to the reviewed reader, including the timeout fix. Updated release notes, installation steps, tests, service guidance, continuation and catalog.

The unconfigured Android build produced debug and test APKs plus a minified release bundle. All 32 JVM tests passed. Release lint had seven existing warnings and zero errors. The release dependency report excluded usage analytics. The Android thought library matched the approved backend candidate byte for byte. Repeat parity against the actual deployed service. Verify registration, the 14 Hosting routes, Play signing, installation and phone behavior separately. Leave analytics out of this release and keep wider distribution on hold.

Based on `194ef5491b522b55716d05ecbbcd7e3540d6bc79`. [Issue #20](https://github.com/theharithsa/statify-mobile-android/issues/20) covers interrupted writing, accessible city controls, the original thought after travel and the matching reminder. [Issue #28](https://github.com/theharithsa/statify-mobile-android/issues/28) covers missing URLs in the Firebase SDK. Reviewed project implementation, testing, documentation and handoff guidance. Updated this service, its catalog and [verification steps](../../docs/testing.md#two-editions-and-privacy). Use synthetic accounts and keep emulator routes outside the application. Recheck a certified device before distribution. A local emulator cannot prove Play Integrity, delayed Android notification delivery or an installed Play upgrade.

# Android 0.5.0 review candidate · build 11

The [reader rotation and reconnect changes](../../docs/live-android.md#offline-reading) build on `eb107a1baee71f485b864e34b0f9e3d010d28a9f`. Coordinate `pausePresence` with the required city-local edition ID and `pauseHistory` with the new `pause` action before rollout. Recheck the service and Android fixtures together whenever the approved asset changes. Run the [session, consent and privacy checks](../../docs/testing.md#two-editions-and-privacy) on an isolated image.

On the isolated API 37 image, all 48 instrumentation tests passed with the offline Firebase substitute. The sign-out test also passed in three separate launches with notification permission and a force-stop between readers A, B and A. The fresh process checks preferences, posted notifications and share cache before signing in. Keep the launcher intent on logout and remove only the old edition extra. Confirm private-editor dialogs through the app window, leaving secure capture protection enabled. The Android debug APKs, unconfigured release bundle, release lint and 32 JVM tests passed. Lint reports seven existing warnings in unchanged resources and views. These checks do not verify live credentials, Play signing or delivery.

[Issue #20](https://github.com/theharithsa/statify-mobile-android/issues/20) starts from `88d0b0b9f77c566c3da8195684158dd0a8f5a309`. The 25 December 2026 IST candidate keeps two city-local editions and adds [private writing, explicit presence and support](../../docs/live-android.md#read-an-edition). The app discards article fields, stops activity-learning events and distinguishes category choices from old topic selections. No new Android permissions or public sample Functions changes.

Reviewed project-implementation, project-testing, project-documentation, project-deployment and project-handoff under `skills/`. Updated `skills/service-android/SKILL.md`, this continuation and `skills/catalog.json`. The clean unconfigured tree passed debug and instrumentation APK assembly, unsigned minified release bundle generation, release lint and 26 JVM tests. The first 39-case isolated instrumentation run passed before the final presence feedback and support test changes. The expanded suite initially checked support intents before Android dispatched the dialog callbacks. AppFlows now waits for the UI queue to become idle. The 40-case rerun passed on an isolated API 37 emulator with animations disabled, including the combined tooling and retirement changes. The service and Android main assets matched after retirement. The Play copy and disclosure checklist are drafts in the [release guide](../../docs/live-android.md#play-copy-for-review). The foundation suite passed 62 tests plus local links and the public docs build. The 121-row asset matched the current backend checkout byte for byte. Confirm again after each content change.

Verify the [privacy and support actions](../../docs/testing.md#two-editions-and-privacy), six required GitHub checks, approved content, the new Hosting route, backend compatibility and rollout disclosures before a signed candidate. Keep sign-in, hardware, installed version and wall-clock alerts separate from emulator evidence. Preserve multiline notes and old routes during recovery.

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

### Integrated test follow-up

An animation-disabled API 37 run caught an early share-editor assertion. The editor was displayed only after the test queried the activity lifecycle. With a bounded wait for the live button, that journey and two new offline event tests passed. The tests exercise all three opens, withdrawal, story collapse, bookmarking and private editor entry. None uses a configured sender. Rerun the entire suite and inspect the checks on the final PR head.

For #84, repeat AppFlows.optionalCloudHistoryDoesNotUploadWordsOrRequireLearning with the device-link and writing tests. Confirm pending sign-out protection even when the history service has already acknowledged the writing flag.
