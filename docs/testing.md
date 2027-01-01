# Foundation checks

## Replace a phone · issue #93

Run DeviceLinkTest and AgreementFlowTest on an isolated emulator. Simulate the account, password manager and cloud boundaries. Start with a note and a matching saved reading. Prepare a move, finish sign-out, discard installation state in the test sandbox, then restore. Exercise credential cancellation, a wrong account, a changed envelope, a missing claim response, unsynced writing and a transfer with no writing.

Before release, deploy the compatible account endpoints and verify with two Play-signed phones and a synthetic account. Save the transfer with Google Password Manager on the first phone, wait for provider sync and sign out through the move action. On the second phone choose Restore from backup. Verify one replacement in Manage devices and check the bookmark and note together. Check replay, old phone denial, cancelled transfer, normal same-phone return, opt-out and QR addition separately. Do not record credentials, QR data, user IDs, writing or device identifiers. Credential Manager routes to the user’s chosen provider. Local save confirmation cannot prove cross-device availability.

## Saved after sign-out · issue #84

Run DeviceLinkTest, SavedSyncTest, WritingBackupTest and AgreementFlowTest with OfflineRunner on a disposable installation. Use synthetic data only. Verify a bookmark and a note on the same reading after a QR handoff, then after ordinary sign-out and return. The signed-out reader must be empty. Check interrupted reads, another Google identity, missing device approval, sync declined, remote deletion, lost acknowledgements and pending local edits. Only the successful account can reopen the backup. No note or recovery key may appear in plaintext in installation storage.

Run `SavedSyncTest.refusedSaveAllowsConfirmedSignOutAfterQueuedChangesFinish` with OfflineRunner. The fake server skips a verse and accepts a second bookmark after an offline failure. Sign-out must wait for the queued write. Once it completes, check the local-only warning, Cancel, the Saved screen without a pointless retry, and confirmed sign-out. The reader must be empty and the server must retain the accepted bookmark.

Before distribution, repeat with two signed, approved phones on the same test account. Keep one note and save one reading. Wait for sync. Sign out on the first phone and back in. Confirm the note opens and the bookmark remains. Link the second phone, remove the bookmark there, then sign in again on the first phone and check that only the writing remains. Keep the test key out of reports.

## Android 0.17.1 · build 30

Run `testDebugUnitTest`. On a device, open a Space reading and export Story, portrait and square images. Each shows “Written by AI, using NASA material” (or ISRO) without overlapping the label beside it, and the reader's credit still opens the source page.

## Android 0.17.0 · build 29

[Issue #76](https://github.com/theharithsa/statify-mobile-android/issues/76) · Run ReaderGuideTest with OfflineRunner. Use its synthetic morning and evening editions to open and bookmark a story and a verse. Back closes the reader before leaving its chapter. Verify no chapter offers the wrong edition or a restricted item. Check returning from Saved, Calendar, Saved & sync and the secure editor. Recreate the chapter menu and widget selector. Cycle all four previews and compare early, full and gold wings. Verify the visit count stays unchanged. Check Skip and reduced motion.

Repeat the first reading with 200% type on a small screen. Scroll the middle and confirm Back, Chapters and the bottom action remain usable. Exercise launcher pinning separately from the preview. Never capture real writing, keys or account details.

## Android 0.16.0 · build 28

[Issue #74](https://github.com/theharithsa/statify-mobile-android/issues/74) · Run ReaderGuideTest with OfflineRunner on a fresh synthetic account. Follow both tap targets, rotate on the reading, save and find the same words in Saved. Verify Skip, the optional secure editor, the immersive edition, disabled motion, and Settings replay without another visit. Also run AppFlows.capacityMessageLeavesNewAccountOutsideToday and the full device suite.

On a 360 × 640 dp phone, repeat at 200% text. Check that the middle scrolls and Skip and the bottom action stay reachable. The motion sequence is horizon rise, change of edition framing, reading reveal, bookmark fill and the daily butterfly stroke. All advances require input. No animation is required for comprehension.

## Android 0.15.0 · build 27

[Issue #72](https://github.com/theharithsa/statify-mobile-android/issues/72) · Run SpaceSurfacesTest with OfflineRunner, plus the ordinary AppFlows journeys, SpaceModeTest, WidgetRouteTest, WidgetStateTest and WidgetHostTest. On a 720 × 1280 Android 8 emulator, check that Next and Back never cover Google sign-in. Continue through first setup, then replay the guide from Settings. Follow a previous edition from the launcher and check a withdrawn fact falls back. Verify all four widget sizes and three share ratios with synthetic inputs. Confirm the share editor can switch aspect and contrast and close on both the current and far reading. No test draft belongs in a release.

For the device-link fixture, decode the actual rendered pixels. Use the ZXing single-symbol detector for this axis-aligned bitmap, retaining checksum verification. Keep the exact payload comparison and recovery assertions. This fixture cannot attest to real camera performance. Never log or save QR contents.

## Android 0.14.0 · build 26

[Issue #70](https://github.com/theharithsa/statify-mobile-android/issues/70) · Use the signed Play package for the closed test. Check the current calendar, upgrade retention and the existing upload certificate. No offline client, unsigned starter prose or synthetic sign-in belongs in Play. Install the signed 25 and 26 artifacts sequentially in the isolated emulator without clearing the app. Validate the manifest, signing fingerprint, mapping and Firebase registration. Keep the live Google Play and instrumented test results separate.

## Space preview

[Issue #68](https://github.com/theharithsa/statify-mobile-android/issues/68)

Use an isolated API 26 emulator with two cores, 1536 MB and a 720 × 1280 display. Run SpaceModeTest with OfflineRunner and the five existing flows in .github/android-pr.json. Repeat enterReadWriteReturn at 200% text. Confirm that switching back preserves the synthetic entry and day count. Check that the release bundle contains no space.json. Exercise SpaceSceneTest for the fixed seed, all mappings, missing scenes and mixtures.

The initial Sun, Moon and Saturn probe measured 174 frames with zero janky frames, p95 10 ms. That measurement covers the cached picture and moving stars only. The integrated tests rendered all 21 scenes and the fallback at both distances, exercised entry, skip, recreation, manual return, ordinary mode and saved writing. The debug and release builds, release lint and 66 JVM tests passed locally.

Keep the public switch off pending reviewed copy and a handset trial. Check TalkBack order, silent mode, interrupted audio, graphics failure and a signed upgrade with existing local data before rollout. Reviewer instructions should describe selecting only Space in Personalisation. Avoid promoting the discovery in the public listing.

## Build 25 checks

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · Check the signed 0.13.0 (25) bundle, package name, optional portrait hardware and support range as in [build 24](#build-24-checks).

- On a clean disposable emulator run the full JVM and instrumentation suites. In PreferencesTest check label alignment and native switch state through cancellation. Review both themes and 200% text. Keep 48 dp touch targets.
- DeviceLinkTest substitutes Google identity and the relay. Exercise primary admission, link-required refusal, invalid admission, QR decoding, same-account encrypted restore with Android Keystore, mismatch, opt-out, dropped reads and wrong keys. LinkEnvelopeTest checks malformed data, expiration, cancellation, replay and binding. Never record codes, identifiers, keys or actual notes.
- For live verification use two certified test phones with the same test Google account and synthetic notes. Check regular primary login, rejection before approval, the scan direction, explicit approval, reauthentication, restore across restarts, and no fifth phone. Exercise remote removal, lost primary promotion, timed-out sign-in and revoked-device sign-out. Report actual camera and network evidence separately from emulator results.

## Build 24 checks

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · Repeat the [build 23 checks](#build-23-checks) for this candidate. Verify the package is `com.theharithsa.statify`, version 0.12.1 (24). Run `aapt2 dump badging` on the debug APK and on an APK generated from the signed release bundle. Confirm `android.hardware.screen.portrait` appears only as `uses-feature-not-required`. Check the scanner delegate keeps its original orientation and **Restore with a key** remains available without scanning. Compare Play’s supported devices before starting rollout.

## Build 23 checks

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · Use synthetic accounts and writing. Keep keys, QR codes, note text, account details and install identifiers out of logs and screenshots.

- Run the foundation checks, debug JVM tests, release lint, both debug APK builds and the complete offline instrumentation suite. Verify the candidate signing certificate, package and build number separately.
- Check fresh sign-in, reopening a full account, a build 22 upgrade, changes to **Sync my saves** across rotation, previous opt-outs and tombstones. Confirm a blocked reader never enters setup or starts optional usage events.
- Check **Saved & sync** and **Manage devices** with four linked installations and a fifth that cannot sync. Remove a lost phone, reauthenticate to relink and verify the slot limit. Verify partial connectivity, queue replay, signed-out account changes, Cloud history and opt-out or deletion.
- Check automatic encryption, wrong keys, QR timeout, typed recovery, concurrent edits, key rotation, lost responses and unsent deletion. Verify that the first-device key can be viewed before sign-out or clearing device saves. Released writing must stay outside the cloud and expire locally. Use two signed-in phones to validate the actual key transfer and restore path.
- Preview all three export ratios in both themes with long thoughts and credited cards. Verify sensitive editions cannot share. Check accessible labels and text scaling, including the updated Settings layout.
- Exercise the analytics allowlist and opt-out with a fake sink. Inspect an authorized signed synthetic session separately for the fixed public action and days events, with no private fields or screen recording. A local pass cannot establish ingestion.
- Repeat the build 22 reading checks with notice 6 and the current default sync choice. Record failures and unverified live steps separately.

## Build 22 checks

Use a disposable emulator with airplane mode enabled and the instrumentation-only OfflineRunner. Run the full checks below for the candidate. These focused cases isolate problems in [reading sync](live-android.md#sync-saved-readings).

- Run `SavedBookmarkTest` for wire keys, date and slot validation, undated cards, restriction flags, independent editions and malformed local queues. Run `PauseHistoryTest` to confirm the two transports retain distinct payloads.
- Run `SavedSyncTest` for agreement 5 and cancellation, opt-in with existing offline and issued bookmarks, restoration of dated and undated cards, public NASA source validation, preservation of encrypted writing, lost replies, stale grants, account changes, batch limits and unavailable IDs. Verify no note or local account ID enters the request.
- Run `SavedReadingsTest`, `SavedThoughtTest`, `WritingBackupTest` and `AppFlows` for local saves, original edition matching, timeline, calendar, private notes, independent Cloud history and backup controls. Clear a bookmark from a second device and confirm the first phone keeps any note and its timestamp.
- Run `LibraryRefreshTest`, `OnlineLibraryTest` and the reflection tests. Confirm Settings has only the refresh action, one thought remains visible through an update and the offline assets contain the expected library 6 and 160 explanations in revision 3. Exercise rejected additions, rollback to a callable without weekly support and withdrawal priority.
- Recheck [location and rotation](#build-21-checks), the [backup gate](#build-20-checks), JVM tests, lint, signed bundle, upgrade and [separate Play checks](release-plan.md#build-22-rollout). Emulator transport fixtures establish client behavior only.

## Build 21 checks

- Run LibraryRefreshTest with OfflineRunner. Deliver a validated change after the real 1.8 second placeholder deadline, after a brief stop, during reading and during private writing. Verify the exact parent stays pinned, no open text changes under a reader and a draft survives. Check the 51 published book links offline. Compare the bundled version 5 base and revision 2 overlay to the published release before signing.
- Run ReaderWindowTest and LocalThoughtTest with Remember editions in both states. Include divergent offline and issued histories, already visible reminders, a sensitive edition, one eligible line and a history-free rotation.
- Run SavedThoughtTest and SavedReadingsTest for an expired edition, an offline bookmark, a synced bookmark and older local text. Exercise both timeline and calendar. Check a revised source after restart, a held explanation, a withdrawn parent and a sensitive cache. Check writing separately from opening the public explanation.
- Run CityNetworkTest, CityFixTest and the city directory tests. Check permission denial, the Android location switch, an old or conflicting position, ambiguous suburbs and manual search. On a disposable emulator with approximate permission, feed known positions and run CityFixTest#optInDeviceLocation with expectedCountry and expectedFresh=true. Verify the release manifest excludes fine and background location. A mock fix cannot establish physical radio accuracy.
- Run the full Android suite, JVM tests, release lint and bundle checks. Check the Play-signed upgrade before distribution. Retain the [backup checks](#build-20-checks).

## Build 20 checks

Run WritingBackupTest with the availability signal absent, malformed and explicitly set. Opening Writing & backup with no signal must offer local restore without Generate recovery key. A direct create call must stop before transport. Close enrollment after a synthetic backup, clear only the synthetic local state, restore with its key and delete the cloud copy. Repeat the [build 19 matrix](#build-19-checks).

## Build 19 checks

Run the full Gradle and OfflineRunner checks below on clean synthetic accounts. Confirm 26 and 37 launcher behaviour, a long thought at large type, pinning one at a time, all three composite targets, a draft already in progress, exact text after rollover, no explanation on a reflection hold, a safe replacement after thought withdrawal and full sign-out redaction. Exclude launcher draws from day counts. Check stale, ambiguous, denied and unavailable coarse location and notification revocation independently.

Run WritingBackupTest and the failed-commit test on a real Android Keystore. Exercise migration, strict expiry, an existing newer note, an incorrect key, a wrong account, key rotation, missing replies and offline release before retry. Check that release-only text, keys and plaintext never appear in the transport or preferences. Review the agreement gate and screen capture flags. Do not use private writing to test. Verify the two authorized callable URLs reject unsigned requests separately. A simulated transport cannot prove a signed-in production restore.

## Build 18 widget checks

On an isolated emulator with no connected profile, run `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintRelease :app:bundleRelease`. Install the debug and test APKs, then run `adb -s "$SERIAL" shell am instrument -w -e class com.statify.app.WidgetStateTest,com.statify.app.WidgetHostTest,com.statify.app.WidgetRouteTest com.theharithsa.statify.test/com.statify.app.OfflineRunner`. Omit the class filter for the full suite. Use a clean fixture for the full run, including the public editorial store. A test withdrawal persists across sign-out by design.

- Check Android 8 and a current Android launcher. Verify four home-only providers, independent immutable tap intents, responsive sizes, reapplying neutral views and accessible labels. Check both themes and large type.
- Use a synthetic reader and [pin each widget](live-android.md#pin-a-widget). Check cancellation, placement and each destination. Ensure Write enters the secure editor. Open another widget over a draft. Confirm the text is preserved and never visible in previews or descriptions.
- Verify one local visit per edition date, 6 am and 6 pm transitions, a city with daylight saving, a held or sensitive thought, history disabled, account changes and sign-out. Compare a refresh with the app’s request, visit and history counts. Inspect the new reading when the first local preview is superseded.
- Verify a Play-signed upgrade separately. Never run synthetic account tests on an enrolled phone. Record device, host, version and limitations on [issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52).

## Build 17 reader checks

Run `HomeEditionTest.allBundledReflectionsOpenFromTheirOwnThought` and `OnlineLibraryTest.offlinePairsMatchExactActiveThoughtsAndEndWithOneQuestion` on the final bundle assets. Check all 160 pairings through the real Today click action. For the standalone reader, hold only the test reflection and restore the prior holds afterwards. Verify that version 3 on disk cannot replace version 4 in the app.

Use [issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) for revision-specific results. Start with the [offline runner](#daily-card-checks) on a disposable emulator. Use synthetic notes and account fixtures. Keep enrolled devices separate from instrumentation.

- In `HomeEditionTest` and `ThoughtTouchTest`, test a tap on the words and another on the hint. With a matching reflection, follow the same heading and butterfly into the explanation. Without a match, verify the original thought alone. Check Share independently. Try Back halfway through the move, reopen and close, then repeat with animations disabled. Check TalkBack focus and scrolling on short displays with large type.
- Compare light and dark status bars with the adjoining sky at rest, while scrolling, halfway into a reflection and after returning. Check readable system icons, camera cutouts, gesture and three-button navigation, rotation and keyboard insets. Inspect actual device rendering with motion on.
- In `SavedReadingsTest`, keep multiline writing without a bookmark, relaunch offline and reopen from **All** and **Writing** in Timeline and Calendar. Ensure the list conceals words, **Read writing** shows them without a keyboard and **Edit writing** preserves paragraphs. Test a blank edit, Back, cancellation, removal and a stale bookmark callback. Check that a synced bookmark cannot hide, overwrite or resurrect private words.
- Keep a note at 2 am on yesterday’s evening thought. Check the note under today and the bookmark under yesterday. Edit after a city change. Verify that the original save time stays fixed. Update a synthetic build 16 installation in place, including notes with and without bookmarks. Old notes use the original edition without a guessed time. Repeat the [bookmark checks](#build-16-saved-checks) with these date rules. Confirm sign-out and device deletion remove private records. Check secure display, Recents, backup exclusions, analytics and share exports.
- Run `CityLocatorTest` and `CityFixTest` against the [packed directory](live-android.md#refresh-the-city-directory). Exercise duplicate names, region and time zone, stale or missing fixes, travel near a border, clear moves and manual lock. Inspect the registration body for the selected city ID and absence of coordinates. Run [coarse provider checks](live-android.md#verify) separately. A directory fixture alone cannot verify a real device fix.
- In `ProfileAvatarTest`, use synthetic pictures. Verify the circular image on Today and Profile, initials or butterfly offline, the accessible Profile target, and no duplicate thought controls in Profile. Exercise invalid hosts, excessive size, failed decoding and a photo arriving after an account switch. On a configured signed build verify the linked Google photo separately, including sign-out and offline fallback. Keep images, URLs and account identifiers out of evidence.

## Build 16 Saved checks

Record the candidate revision and evidence on [issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48). Start with the [offline runner](#daily-card-checks) and a synthetic account. Keep signed upgrades and service checks separate.

- Compare the logo and adaptive icon with the reference butterfly, including round and rounded-square masks. Check morning and evening in light and dark themes at normal and large text sizes. Repeat the [build 15 tap checks](#build-15-reader-checks) on the thought, its hint, Share and both centred actions. With Daily card off, check the full-width Write action. Verify reduced motion, scrolling, TalkBack and focus return.
- Open a story and a wisdom passage. Use **Save**, check the selected **Saved** state and reopen both from **Profile → Saved** after an offline restart. Use **Saved** to remove each bookmark. Verify removal in both views. Check attribution in Share, the source URL and the report kind and ID separately. Intercept external actions in fixtures.
- Run `BrandArtworkTest` to check the installed adaptive icon, system mask, themed layer on Android 13 and later, both logo colours and the reduced-motion splash. Compare the launcher and in-app artwork at their actual sizes.
- Tap a saved thought from both views. Verify the correct edition, text and bookmark. A sensitive, missing or mismatched edition cannot enable Share or a reflection. Opening a thought keeps local writing concealed.
- Toggle **Timeline** and **Calendar** under **All**, **Thoughts**, **Good things** and **Wisdom**. Test empty dates and months, long lists, rotation and returning from an item. With synthetic kept writing, verify the list reveals no private text. Removing a thought bookmark must preserve the note.
- Save a passage just after midnight and keep a note on the previous evening’s edition. The passage belongs to the new city date and the note to the earlier edition. Change city and check neither moves. On upgrade, an older story without a save date belongs under **Earlier saves** in either view and must never mark a calendar day.
- Use `ReaderBookmarksTest` for account isolation, old records, correction and hold cases. Check story and wisdom saves with Daily card off. Confirm that disabling the card keeps bookmarks, a known hold hides the reading, and a corrected ID shows current text. **Delete device saves** and sign-out must each remove the local items and their dates.
- Repeat with cloud history and optional analytics on and off. Inspect the synthetic history queue and event sink before and after browsing, filtering, saving, removing and reopening. No story or wisdom bookmark, date, tradition, preference change or Saved event may be sent. Check the evening rotation is independent of saves.

## Build 15 reader checks

Use [issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) for candidate evidence. Follow the [local setup](../README.md#run-locally) on a disposable, unconfigured Android emulator with the offline runner. It resets the synthetic profile. The build 14 instructions below are historical.

- Run `HomeEditionTest` for both themes, morning and evening. At normal text size and at 320 × 568 dp with 170% text, check each illustration and every wrapped line against the centre of its own half. Align the tops of the illustrations and the first baselines of the headings and descriptions, even when the longer heading wraps. Switch off **Daily card** and confirm **Write** fills the row and stays centred.
- Run `ThoughtTouchTest` with the emulator awake and unlocked. A touch on the thought and a separate touch on its hint must open the same page. Check a reviewed reflection and a standalone line. Open the actual share preview from Today and from each page. Confirm the same thought is drawn, then close the preview without exporting. Verify the controls belong to the visible page.
- In `AppFlows`, check a local fallback, an unpaired line and a sensitive edition. Verify the plain page adds no invented text, reflection report or reflection analytics event. Keep Share and feedback off sensitive thoughts on Today, in the reader and in Profile. Check independent holds on the thought and its reflection.
- With large text and reduced motion, scroll through the last paragraph. Check that the fixed footer leaves it readable. Test TalkBack focus, Back, **Write about it**, saving and reporting. Recheck state after a city change, an edition boundary and a delayed sensitivity change.

For an optional static review, pass `-e captureHome15 true` to the instrumentation run of `com.statify.app.HomeEditionTest`. Review the synthetic public examples of both editions, the two actions, Write alone and the two reading pages. The files use the `home15-` prefix. Keep captures local. These images cannot establish physical-device behaviour, Play delivery or replay safety.

## Build 14 home checks

Use a disposable, unconfigured Android image and the offline runner. Keep the demo data separate from real accounts. [Issue #44](https://github.com/theharithsa/statify-mobile-android/issues/44) records the evidence.

- Exercise days 1, 34, 35 and 68, a gap, the second visit and both sides of a city-local edition boundary. Check the butterfly, horizon, whole door targets and a 320 dp layout at enlarged text size. Test with and without motion.
- In both themes open and reverse a reading. Verify a source URL, the matching illustration, offline bookmarks, focus return, support and history. In build 14, a missing or withdrawn reflection leaves the thought unlinked. Build 15 opens the original thought instead. Save and write from the same reading, then check both on return. A delayed sensitivity change must remove stale controls.
- Start with agreement 2 and a saved account. Declining, opening a reminder and a direct request cannot join. Accept version 3, refuse analytics, keep cloud history off and verify a single authenticated join. Exercise rotation, a pending download, a failed request, another city and totals of two, three and seven. Use the service emulator to test cross-device contention, deletion and expiry.
- Check the 59 packaged pairs and the old cache upgrade. Interrupt a correction check, reopen, then deliver the old callback. The visible edition must remain usable.
- Verify screen and crash replay stay disabled. Static render tests of public synthetic content cannot establish replay masking on a phone.

## Build 13 reader checks

[Android 0.6.1 (13)](https://github.com/theharithsa/statify-mobile-android/issues/42) combines the earlier reader with local days (Change 8) and online readings and reporting (Change 9). The earlier review results below describe predecessor components. Record fresh results for this candidate separately.

Use the [Android prerequisites](../README.md#run-locally) and only one disposable emulator running the unconfigured build. The offline runner clears its synthetic profile. It must never run on a tester’s installation.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.statify.app.OnlineLibraryTest
```

[OnlineLibraryTest](../app/src/androidTest/java/com/statify/app/OnlineLibraryTest.java) builds the first public library from the actual app assets. It uses a test preference store, a local transport and no real account. Then run the full [device suite](#daily-card-checks).

1. With analytics and Remember editions off, count repeated visits at 6 am and 6 pm once. Check 5:59 am, the next 6 am, a gap and signing out. Separately verify the membership month from a signed account, missing metadata and a city change.
2. Verify that 25–31 December 2026 maps to 1–7 January 2027. Check the same seven mornings and the evening turns. Check an absent story outside those dates. Turn off Daily card during a request. The separate news download must stop while public corrections can still refresh.
3. Correct a thought and its matching reflection in a higher fixture version. Check Today, saved items, earlier editions and the morning title. Hold each type separately. A thought hold must also hide its reflection. A reflection hold must leave the thought visible. Keep private writing accessible after withdrawal without showing the old line.
4. Reject malformed, oversized, stale, incomplete and conflicting same-version copies. Verify the last good copy and independent holds after a simulated restart. A damaged disk copy must fall back to the APK. On a configured device, additionally check HTTPS revalidation, a slow response, offline startup, the 15-minute foreground threshold and an eligible reminder. Never alter production readings for a fixture test.
5. With analytics off, send synthetic reports to the offline adapter for all four types. Match the [five fields](live-android.md#online-readings-and-reports). On Firebase emulators, verify retries, 30-day deduplication, an unrelated account, deletion, a source mismatch and a second independent report on a matching verse. Check the editorial alert destination separately without triggering a real incident.

For a signed upgrade use [the Play checklist](live-android.md#verify-a-play-installation). Verify version 2 of the policy, both analytics choices, opt-out, quiet lock-screen text and device-only notes. Record the revision, test type and outcome in the release issue. Do not publish reader data or private logs.

## Agree before sign-in and choose analytics separately · review candidate

A local API 37 airplane-mode run passed 12 integrated tests including the seven agreement cases. At 170% text size the first design pushed No below the fold. The revised choice area passed a device check for the visible height of both controls. One initial assertion used the wrong Android height property. The corrected test checks TextView minimum height. All 39 JVM tests, debug builds, release lint and an unsigned minified bundle passed. Lint reports nine warnings. The standalone signed synthetic adapter sent a single day count of 1 after Yes. A scoped receiver query returned that count. A separate loopback test found no requests before choice or on No and no new requests after withdrawal.

A synthetic adapter test cannot establish connected release behaviour. Check signed Play upgrade, real Google sign-in, signed device network traffic and the Play data safety form before release. Keep Firebase Analytics off. Evaluate backend signals separately. Retain the withdrawal notice. Never add an item, tradition, writing, account identifier, location, support use, Keep or Let it go to usage events.

## Morning and evening readings · review candidate

Seven focused API 37 tests passed in airplane mode, including three cycles of tradition rotation, all seven mornings, opt-out during download, no-file cases, release suppression, saved stories, source intents and sign-out. An additional on-device walkthrough exercised the native reflection, Back and evening opening. The offline source check matched 11 passages and rejected 64 mutations.

Before release, verify the signed upgrade, content judgement, publishers, screen reader, frame pacing and two unassisted readers. The earlier candidate only supported withdrawals by build replacement. For build 13, test [online corrections and separate holds](live-android.md#online-readings-and-reports).

## Open a reflection · review candidate

On an isolated API 37 emulator in airplane mode, three focused AppFlows tests passed. They cover an exact evening match, reuse of the same view, Back during the animation, the writing link, reduced motion and a missing companion. An initial run used the wrong edition. The fixture now selects an evening zone. Debug assembly and JVM tests passed.

Check a physical mid-range phone, TalkBack focus, enlarged type and two unassisted readers before release. Keep further writing out until review. No release or backend change is included.

## Daily card checks

Use a fresh disposable emulator and the unconfigured checkout. Run `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest bundleRelease lintRelease`, then `./gradlew connectedDebugAndroidTest` with only that emulator connected. The repository’s OfflineRunner supplies synthetic JSON, intercepts original-source navigation and never opens a real account. For the additional local screenshot walkthrough, pass `-Pandroid.testInstrumentationRunnerArguments.captureGoods=true` to the connected task. The screenshots stay in the test installation.

- `GoodThingTest` checks the exact fixed endpoint, plain text, strict calendar dates, field bounds and article URLs. `GoodThingFileTest` exercises the Android parser, duplicate entries, disabled files, missing days and malformed input.
- Run `AppFlows` with airplane mode on. Check a closed card, three nine-day cycles, the local switch during a request, private release, rotation, missing data, saved stories, source handling, attribution and sign-out. The trial date override is in OfflineClient only.
- Run `python3 scripts/verify_wisdom.py --self-test`. Compare the title-page excerpt and first-edition scans before approving any source fixture change. Review all nine traditions with readers before public distribution.
- Before rollout, check the actual public files, enabled and disabled news fixtures, city-local boundaries, large type, TalkBack and a signed upgrade. No simulated navigation is proof of publisher availability.

## Android news and thought recovery

Use the [Android prerequisites](../README.md#run-locally). Run the following on a clean checkout without Google services configuration.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:bundleRelease :app:lintRelease
```

`EditionTest` covers morning and evening boundaries, year rollover and daylight saving changes. `LocalThoughtTest` checks reviewed copy, rotation, opt-in categories and coverage. `EditionResultTest` checks payload validation, cache minimisation, count thresholds and the category mode marker. An older body with an article must keep only the issued thought and its metadata.

Use `fixture-reader-a` and `fixture-reader-b` with Business and Growth, practical style and a first morning of 1 January 2026 to compare the first twelve IDs against the backend. Run the sixty-day synthetic rotation with enough stock to fill all forty chosen turns, then with tiny, empty and evening-only choices. Exercise mid-rotation retirement, category withdrawal, the three-item style limit and slot-specific resets.

On a disposable emulator, run `./gradlew :app:connectedDebugAndroidTest`. OfflineRunner clears test preferences. Never run it on a device with a real profile. Check the [installed Play build](live-android.md#verify-a-play-installation) separately.

## Statify domain

Run `CallableTimeoutTest#timeoutPreservesEveryUrlReference` on an isolated image. Each of the 12 destinations must retain the original SDK reference. Expect 10,000 ms for `pausePresence`, 120,000 ms for all other calls and an unchanged control reference. It exercises all custom URL references through the installed SDK without calling the network. A second, local-only check can connect a test Android package to Functions and Firestore emulators under a demo project. Use a fixed synthetic account only in the emulator harness. Check profile, city, reminders off, current edition, suppressed count, stale join rejection, cloud metadata, rejected writing fields, invalidated grants, sign-out and refusal after sign-out. Never ship a test origin or bypass authentication in a release.

1. Run the [isolated Android checks](#android-news-and-thought-recovery). `StatifyEndpointTest` checks the exact HTTPS URLs and the complete callable list. `AppFlows#privacyAndContactOpenOnlyStatifyWithoutAccountData` intercepts the browser handoff from sign-in, Settings and Privacy & history. Check the contact anchor, absence of private extras and [support destinations](#native-reader-and-navigation).
2. Verify the public certificate for `statify.today` and open the [privacy notice](https://statify.today/docs/privacy.html#contact). Check the contact heading and account deletion instructions. For every route in [StatifyEndpoint](../app/src/main/java/com/statify/app/StatifyEndpoint.java), send a single unsigned JSON POST with the body `{"data":{}}` and content type `application/json`. Expect HTTP 401 with callable status `UNAUTHENTICATED`. Any redirect, HTML, success response or missing route blocks release. Check an unknown API path returns 404. Include `readArticle` and `recordEvent` in unsigned checks for earlier clients. This brings the Hosting total to 14.
3. On an enrolled [Play installation](live-android.md#verify-a-play-installation), verify sign-in, profile recovery, search and edition retrieval. Check delays against the 60-second [Firebase Hosting timeout](https://firebase.google.com/docs/hosting/functions). On an ambiguous timeout, check the confirmed state before retrying a change. Keep request headers, bodies and identifiers out of evidence.

## Two editions and privacy

Use a test note in an older debug build, update in place, then open and edit the same note. Verify reminders that were off remain off. Exercise a long multilingual note, Back confirmation, forced save failure and retry. Check that a rotation or destroyed Activity can resume a draft in the same process and a killed process restores only kept writing. Try the support shortcut with large type, TalkBack and the keyboard open. Intercept actions before a real call.

- `PauseHistoryTest` covers paragraph breaks, length bounds, invalid dates and the four-field history request. Verify existing private lines on an upgrade. Save multiple paragraphs, edit them, then cancel a deletion and confirm the words survive. Confirm deletion removes the writing and retains any bookmark.
- In `AppFlows`, check blank input, Keep it, Let it go, Back, rotation, sign-out, grant rotation, history opt-out and an offline request that finishes after the writing page opens. Check that text never appears in an intent, share card, network body, saved instance, device backup or notification. Test delayed callbacks with motion both enabled and disabled.
- Verify the same locally displayed thought after a late response, app recreation and a cold launch. Reject a duplicate reminder and a mismatched reaction, report or cloud save. Keep the local copy when a reminder and fetch race. Allow a new thought after city changes, restricted-category withdrawal and an edition boundary.
- Run `ReaderRestartTest` in three separate instrumentation invocations with `-e reader a`, `-e reader b` and `-e reader a`. Force-stop the isolated app between invocations. On a disposable device with notification permission, verify a posted notification is removed too. The test checks for stale account preferences and cached share images before signing in.
- Confirm that the edition total stays hidden below three and a failed join can retry on a later open. Verify cloud history can remain disabled. Test two simultaneous joins for one account. Exercise the 51st registration and recovery after a place opens.
- Check [city-local boundaries](live-android.md#morning-and-evening), a neutral lock-screen alert and correct thought selection on opening for ordinary, Gentle and unknown IDs. Confirm real lock-screen and scheduled delivery separately.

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

## Reader study

Use a disposable emulator, no Firebase configuration, and an absolute path to the isolated fixture directory with its licensed typeface and images. Use synthetic input. From the Android root run

```sh
./gradlew -PstatifyApplicationId=com.statify.readerlab -PreaderStudy="$FIXTURE_DIR" :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.statify.app.ReaderStudyTest com.statify.readerlab.test/com.statify.app.OfflineRunner
```

Check navigation and back, exact bookmark restoration, disabled motion, dark appearance, 200% text and a narrow display. The study renders real image previews, registers its own launcher providers and uses a scratch editor. No publishing, account, external share or cloud storage is involved. Rebuild without the study properties and check the standard APK contains neither draft readings nor a study launcher. Run unit tests, release lint and SpaceModeTest on a clean non-production package. Keep the physical-device, TalkBack and performance gates open until verified.

The surfaces test traverses all local layouts and their labelled alternatives. On a clean dedicated emulator only, passing `-e captureStudy true` records synthetic, non-writing states to the study package’s internal files. Keep those captures private. The test never requests them by default.

Run the same instrumentation with `-e exportStudy true -e class com.statify.app.ReaderStudyTest#exportMatrix` only on the disposable study device to keep the morning renders in internal storage. The matrix also measures every slot and both appearances at default and minimum widget sizes. Check Story at 1080 × 1920, Portrait at 1080 × 1350 and Square at 1080 × 1080. Inspect the credits, artwork and text bounds. The interactive previews and launcher widgets share a renderer.

From Preferences open Widgets, then pin Thought, Days, Write and All together. Confirm the launcher prompt on the emulator. Check all three combined targets. Open an older bound thought after switching editions. Remove its fixture in a test copy to check the current selection fallback, or use the unknown-ID instrumentation case. Check secure writing remains in front if a widget is tapped while editing. No visits or reminders are scheduled. Verify the filled bookmark, its reduced-motion state, card source credit and large-text reading order independently of pixel comparisons.

## Integrated reader checks

Use the ordinary source sets on an isolated test installation. Run `ReaderIntegrationTest` through OfflineRunner. It supplies a synthetic account and calendar. Exercise the native guide, account navigation, home, detail and extra reading, writing, bookmark, four launcher views, and Story, Portrait and Square. Repeat at 320 dp with font scale 2 and animations disabled. Check exact edition identity after recreation, a withdrawn ID, calendar expiry and a changed source. Widget drawing must leave the visit count unchanged.

For a contract check, copy an emulator-only version 1 response to the disposable test package’s internal `files/emulator.json` and add `-e readerBridge true`. Use three synthetic entries per approved design and confirm all 18 entries parse. This exercises the callable response format separately from transport and authentication. No fixture loader is built into the regular app. With `-e captureReader true`, only capture synthetic screens and cards in internal storage.

The regular build carries trusted display assets in `assets/reader`, including the font licence and credited public collection images. Verify the release APK or bundle excludes study.json, ReaderStudy and StudyWidget. Inspect the first launch with delivery disabled. Before release, repeat on a signed device with real authentication, sync, launcher resizing, TalkBack, external share targets and server withdrawals. Keep private writing outside screenshots, widget content, requests and share images.
