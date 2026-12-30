---
name: service-android
description: Maintain Statify Android sign-in, home screen widgets, local visit days, city clocks, online and offline readings, source updates, optional saved reading sync, thought sharing, corrections, reports, encrypted writing, backup availability and recovery, optional analytics, reminders and device tests.
---

# Android

## Android 0.18.0 · build 33 · issue #93

Check an upgrade from build 32 and a clean installation. Verify the closed Alpha track separately. Follow [replacement checks](../../docs/testing.md). Keep ordinary return and additional phone QR approval independent. The move requires explicit consent, fresh identity, a password manager credential and a clean sync state. Keep the statify.today asset statements free of password-sharing delegates. Never log credential values or put writing keys in request fields.


## Android 0.17.3 · build 32

Test a refused bookmark alongside a queued change before sign-out. Verify the local-only warning, Cancel and confirmed exit after uploads complete. Exercise withdrawn readings from Saved and launcher links on a clean install and during a failed refresh. Keep unapproved calendars unavailable.

## Android 0.17.2 · build 31

[Return to Saved](https://github.com/theharithsa/statify-mobile-android/issues/84) combines the build 30 reader with the account return fix. Keep the existing content gates. Verify an upgrade from 30 and a clean install. Use the same signed bundle for internal testing and closed Alpha. Check both Play track states separately and retain the mapping privately.

## Account return and pending saves

Check [issue #84](https://github.com/theharithsa/statify-mobile-android/issues/84) and the [return checks](../../docs/testing.md). Keep the reader store empty on sign-out. Preserve only the backup key wrapped by WritingReturn for that account and installation. Require current agreement, approved device, writing sync and authenticated cloud restore before accepting a key. Invalidate the handoff after restoration or removal. Do not carry notes, public saves, released text or server grants through sign-out. Keep link approval mandatory on a new phone.

Check queues before setting LiveClient.ending. After an interrupted enrollment check local marks and newly kept notes as well as active outboxes. Keep deletion and revoked-device sign-out accessible. Exercise the combined bookmark and writing case and session turnover with DeviceLinkTest, SavedSyncTest and WritingBackupTest.


## Integrated reader

Use [integrated checks](../../docs/testing.md#integrated-reader-checks) when touching ReaderMode, ReaderCatalog, ReaderCards or widgets. Only local assets determine appearance. Verify trusted source pins and expiry before opening, saving or sharing a public ID. Keep paragraph insets aligned, including highlighted paragraphs beside a decorative margin. Keep edition history separate. Verify that the Saved row opens its own reading, reports only that public ID and never puts writing into the illustrated row. Use the existing secure editor and signed widget routes. Omit draft text and study launchers from regular packages.

## Reader study

Use only StudyWidget in the isolated manifest. Test all four launcher providers with local sample data. A PendingIntent must identify the exact public reading and action across edition changes. A missing reading falls back to the active one. Never count widget draws or pass writing into ReaderCards. Inspect all three fixed image sizes in both appearances.

Use the subject’s own composition and surface material. Preserve the shared action order and the bookmark across layouts. Give every gesture a labelled alternative. Check frame stability with Android animations disabled and confirm that writing stays off all card and capture paths.

See [isolated layout checks](../../docs/testing.md#reader-study). Keep the study source set opt-in, debug only and independent of normal accounts. Use a separate application ID, synthetic text and local approved fixture files. A standard debug or release APK must contain no study data. Keep the category size cycle safe for a longer list.


## Offline withdrawals

Apply bundled holds before loading the cache, widgets, bookmarks or explanations. Preserve the exact seed IDs across fetch failures. The three evening fallbacks are already published readings. Use them only for missing traditions and honor holds on each fallback ID. Verify nine distinct traditions across nine dates.

## Account return and pending saves

Treat a validated skipped bookmark as local-only. Keep it visible until removal or confirmed sign-out and warn in Saved and the confirmation dialog. Only retry failed transfers and missing remote items. Keep queued changes, enrollment and writing backup checks intact. Reproduce the mixed offline and refused case with SavedSyncTest before changing this boundary.

Check [issue #84](https://github.com/theharithsa/statify-mobile-android/issues/84) and the [return checks](../../docs/testing.md). Keep the reader store empty on sign-out. Preserve only the backup key wrapped by WritingReturn for that account and installation. Require current agreement, approved device, writing sync and authenticated cloud restore before accepting a key. Invalidate the handoff after restoration or removal. Do not carry notes, public saves, released text or server grants through sign-out. Keep link approval mandatory on a new phone.

Check queues before setting LiveClient.ending. After an interrupted enrollment check local marks and newly kept notes as well as active outboxes. Keep deletion and revoked-device sign-out accessible. Exercise the combined bookmark and writing case and session turnover with DeviceLinkTest, SavedSyncTest and WritingBackupTest.

## Android 0.17.1 · build 30

Credit a Space reading through `SpaceFacts.credit`, in the reader, on share images and in content descriptions. The text is AI-written: never label it as a statement by NASA or ISRO, and never imply that either reviewed it. Keep the link to the source page.

## Android 0.17.0 · build 29

[Issue #76](https://github.com/theharithsa/statify-mobile-android/issues/76) · Use ReaderGuide for first run and Settings replay. Preserve the chapter and scroll position across child pages. Delegate bookmarks, sync, widget placement and reading to real screens. Gate stories and verses through HomeEdition.companion, including on tap. GuideIllustration must never read writing or keys. Use WidgetArt and Butterfly.LINES for previews without calling Visits.record or the launcher. Keep the growth examples labelled, respect reduced motion and preserve large-text navigation. Run ReaderGuideTest and the full device suite in [testing](../../docs/testing.md).

## Android 0.16.0 · build 28

[Issue #74](https://github.com/theharithsa/statify-mobile-android/issues/74) · Keep the first reading separate from consent, sign-in and city setup. Successful first registration opens ReaderGuide. Returning readers can replay it from Settings. Use the exact HomeEdition or current fact, normal bookmark checks and the secure editor. Never copy writing into the guide or advance it on a timer. Keep Skip and the primary action outside the scroll area. Use ReaderGuideTest, AppFlows and the device checks in [testing](../../docs/testing.md).

## Android 0.15.0 · guide and Space surfaces

[Issue #72](https://github.com/theharithsa/statify-mobile-android/issues/72)

Keep Google sign-in available on every slide. Show contextual tips in first setup and make the tour replayable from Settings. Mention hidden details without spoiling them. A Space widget follows the same city, calendar, topic cadence and session as home. Bind taps to the fact ID and edition. Never include a note in a widget, a share or an intent. Render the same scene locally for each export ratio, including the spacecraft overlay. Exercise SpaceSurfacesTest alongside the ordinary widget suite. During release checks, distinguish synthetic QR bitmap decoding from the phone scanner. Always verify the decoded value against the originating public link request.

## Android 0.14.0 · build 26

[Issue #70](https://github.com/theharithsa/statify-mobile-android/issues/70) · Use the signed Play package for the closed test. Check the current calendar, upgrade retention and the existing upload certificate. No offline client, unsigned starter prose or synthetic sign-in belongs in Play.

## Space preview

Check a gold glint for today even after all contours fill. Keep the small illustration in frame as its reading opens. Only offer the category with both a current and a far reading.

[Issue #68](https://github.com/theharithsa/statify-mobile-android/issues/68) · [Verification](../../docs/testing.md#space-preview)

Only Space enters the alternate home. Mixed selections use the ordinary reader and a stable edition cadence. Keep the topic outside ThoughtLibrary. Only an affirmative calendar reply enables the category in release. Keep fixtures synthetic in debug and exclude draft prose from the bundle. The private preview uses the supplied local material and a separate offline identity.

## Android 0.13.0 · build 25

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · [Checks](../../docs/testing.md#build-25-checks) · [Rollout](../../docs/release-plan.md#build-25-rollout)

- Keep compact setting labels on the same grid. Native switches read state back from the preference or confirmation result. Daily card is a single row. Respect larger font scales.
- The new phone shows a temporary public request before Google selection. Only a trusted phone scans it, approves and reauthenticates. Never encode a writing key, raw claim, account or sign-in credential in a QR code. Never instrument, persist, or screenshot transfers.
- Keep the private claim and ephemeral receiver in memory. Bind the Tink handoff to the exact request and Google UID. Send linkVersion 1 at admission. Check admission before establishing a reader. Respect opt-outs and validate restoration before reporting success. Manual key recovery never grants account admission.
- Test removal, restart, first launch after upgrade and all four slots. Keep sign-out possible on a removed phone after explicit confirmation. Earlier sections describe their own builds.

## Android 0.12.1 · build 24

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · [Checks](../../docs/testing.md#build-24-checks) · [Rollout](../../docs/release-plan.md#build-24-rollout)

Keep `android.hardware.screen.portrait` optional in the app manifest. Leave the scanner delegate unchanged and preserve manual recovery through **Restore with a key**. After a scanner or manifest change, inspect APK badging for implied screen requirements and verify Play device coverage before rollout. The build 23 sync and privacy rules below still apply.

## Android 0.12.0 · build 23

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · [Reader guide](../../docs/live-android.md#build-23) · [Checks](../../docs/testing.md#build-23-checks) · [Rollout](../../docs/release-plan.md#build-23-rollout)

- Require notice 6 before enabling the new defaults. Honor the visible **Sync my saves** choice, previous explicit stops and remote deletion markers. Keep Cloud history and Analytics separate.
- Check admission before setup. Scope each random UUID to the account and installation. Send it for sync, history list and record, registration and sign-out. Preserve the four-slot server limit, recent Google verification for removal and relinking, and access to account deletion.
- Use `WritingBackup` for remote checks before key creation and `WritingMerge` for encrypted baseline reconciliation. Never upload a recovery key, QR code, released writing or plaintext notes. Keep the sign-out key warning. Test restore, wrong keys, concurrency, stale clients and deletion.
- Recheck writing sync after the first backup read, after encryption and at transport dispatch. A late receipt can preserve access to an encrypted copy but must never restart sync. Test cancellation at each boundary with a held offline transport.
- Keep **Check for updates** below the version in **About Statify**. Match Story, Portrait and Square outputs to the actual preview. Exclude private fields. Test optional public action counts against the enum and keep recording off.
- Treat earlier build sections as historical when they describe older consent, Settings and sync defaults.

## Android 0.11.0 · build 22

[Issue #60](https://github.com/theharithsa/statify-mobile-android/issues/60) · [Reader guide](../../docs/live-android.md#build-22) · [Regression checks](../../docs/testing.md#build-22-checks) · [Rollout](../../docs/release-plan.md#build-22-rollout)

Keep Settings limited to **Check for updates** for public readings. Preserve the visible edition and active drafts. Library 6 carries 160 reviewed explanations in revision 3. `WeeklyReadings` validates up to 560 KiB of cumulative additions on a separate revision clock. Use the new source fragment for weekly scripture, while retaining the pinned edition URL. Keep enough capacity for seven approved readings of each kind per week and retain the 1 MiB combined limit. Keep the older `reportEdition` fallback and urgent withdrawals working. Verify publication and schedule activation separately.

**Sync saved readings** supersedes the earlier device-only rule for public bookmarks solely after agreement 5 and separate confirmation per phone. Preserve the independent Cloud history and writing backup grants. `SavedShelf` imports explicit saves once, including valid offline IDs. `SavedBookmark` limits outbound changes to kind, ID, date, slot, save intent and optional quote-only restriction. Keep text, private writing, note timestamps, user IDs and keys out of the payload and logs. Add no analytics or preference signals for reading selections.

Use `SavedSync` over `pauseHistory` with `savedEnable`, `savedList`, `savedPatch` and `savedDisable`. Recheck the reader, agreement, session and grant before dispatch and on completion. Batch up to 100 changes per request and 4,096 bookmarks per account. Respect newer taps and local-only records. Never promote a restored reference to a server-issued edition. On removal, preserve writing and local timestamps. Revocation must stop uploads locally at once and retry cloud deletion after reconnect. Keep backup enrollment subject to its own separate availability check.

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

## Android 0.9.0 · build 18

Follow [issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52), the [widget tests](../../docs/testing.md#build-18-widget-checks) and [release plan](../../docs/release-plan.md#build-18-rollout). Keep the four launcher providers private. `WidgetPicker` must delegate placement to the launcher and explain manual placement. `WidgetViews` must overwrite text, count and accessibility labels when reapplying neutral views.

`WidgetState` reads the verified current edition or previews the local selection without advancing history, contacting the service or counting a day. Respect the selected city’s 6 am and 6 pm boundaries. Keep the expiry guard with `VisibleThought` through offline recovery. Never show unknown server wording, sensitive or held text, a private note, a tradition or a photo. Revoke the previous display on an account boundary. Preserve foreground-only token registration and the existing consent gate.

`StatifyWidgets` coalesces changes and shares one inexact, non-waking alarm. Android can defer delivery. `WidgetRoute` accepts only the four fixed destinations. Resolve actual content through HomeEdition at tap time and protect active drafts. Never count a widget update as an opening, analytics action or shared visit.

## Android 0.8.1 · build 17

Use [issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50), the [reader checks](../../docs/testing.md#build-17-reader-checks) and [rollout plan](../../docs/release-plan.md#build-17-rollout). These rules update the build 16 date handling and Profile layout.

Library version 4 pairs each of the 160 active thoughts with its own reviewed explanation. All 59 earlier pairs are unchanged. The 101 additions passed a separate editorial review. Sensitive editions and withdrawn reflections still omit the explanation. Compare every entry against the [public library](https://statify.today/library.json). Keep the exact-ID, exact-title, per-paragraph tap test and the held-reflection fallback test independent. Recheck the bundled version floor, local holds and rollback path.

- Keep the original thought view and butterfly attached to the reversible `ReadingLayer` transition. Reveal only matching, eligible reflections. Allow a long heading to scroll on short screens. Preserve focus, Back during motion, the static path and the separate Share target. [ReaderSky](../../app/src/main/java/com/statify/app/ReaderSky.java) paints across the insets. Keep system bars transparent and controls clear of cutouts and the keyboard.
- [SavedReadings](../../app/src/main/java/com/statify/app/SavedReadings.java) lists kept notes without requiring bookmarks. Under All and Writing, group by the first successful Keep in the selected city. `PauseBook.Item.keptAt` is an optional local date and time to the minute. Preserve it on edits, travel and bookmark changes. Fall back to the edition for old notes. Leave Thoughts grouped by edition. Merge cloud bookmark state with the latest local item. Never transmit words or the first save time. Use the secure writing screen for both Read writing and Edit writing.
- [CityLocator](../../app/src/main/java/com/statify/app/CityLocator.java) uses foreground coarse access and cancels provider requests on exit. Resolve a recent fix off the UI thread with [NearbyCity](../../app/src/main/java/com/statify/app/NearbyCity.java). Use [the paired city and region snapshot](../../docs/live-android.md#refresh-the-city-directory). Register by public ID. Confirm the first choice and allow automatic travel only for clear matches. Keep manual search and manual lock available.
- [ProfileAvatar](../../app/src/main/java/com/statify/app/ProfileAvatar.java) shows the linked Google photo or a local fallback. Keep the header target at least 48 dp. Do not duplicate reading actions in Profile. [ProfilePhoto](../../app/src/main/java/com/statify/app/ProfilePhoto.java) accepts only HTTPS on approved Google image hosts, strips queries and blocks redirects. Keep the six-second timeout, 512 KiB response limit, decode bounds and per-account memory cache. Check the active reader before applying delayed results. Never log photo addresses, send credentials or save the image to disk.

## Android 0.8.0 · build 16

For [issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48), follow the [Saved checks](../../docs/testing.md#build-16-saved-checks) and [upgrade plan](../../docs/release-plan.md#build-16-rollout). Use the home reference butterfly for the logo and adaptive icon. Keep the same home layout by day and night, with full-page thought taps, Share for eligible thoughts and centred actions below the horizon.

[SavedReadings](../../app/src/main/java/com/statify/app/SavedReadings.java) presents the existing thought and reading stores through Timeline, Calendar and the All, Thoughts, Good things and Wisdom filters. Use edition dates for thoughts and notes. Open saved thoughts in ReadingLayer using the saved edition and bookmark state. Show Share and reviewed reflections there only for an exact, unexpired, non-sensitive edition. Keep private words out of rows and reading pages. Use the selected city’s calendar date at the save tap for stories and wisdom, including before 06:00. Leave undated stories in Earlier saves in either view. Preserve the old story keys and never infer a save date.

Use [GoodThings](../../app/src/main/java/com/statify/app/GoodThings.java) for local story bookmarks and wisdom IDs. Resolve the latest reading and check holds before opening or acting. Reuse ReadingLayer for Save, Saved, Share, Report and the original source. Daily card visibility must not affect access to existing saves. Clear bookmarks and dates on device-save deletion and sign-out. Never derive preferences from saves or add Saved events, bookmark data or traditions to usage, sync or notifications. Keep agreement version 3.

## Android 0.7.1 · build 15

For [issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46), follow the [reader checks](../../docs/testing.md#build-15-reader-checks) and [rollout plan](../../docs/release-plan.md#build-15-rollout). [HomeEdition](../../app/src/main/java/com/statify/app/HomeEdition.java) binds the current edition to both the line and its hint. Open the same full page from either target. Match the reviewed reflection by both ID and words. A missing, mismatched or held reflection leaves the thought readable on its own. Never invent a reflection or emit a reflection-open event for that page.

Keep the labelled Share control on Today separate from the two lower actions. Recheck the current edition and sharing eligibility before opening ThoughtShare. Both reading pages use the same fixed footer. Preserve independent thought and reflection reports. Sensitive editions hide sharing, feedback and the longer reflection. Keep each lower illustration and its labels centred within the whole touch target. With no daily reading, centre Write in the full row. Verify actual taps with ThoughtTouchTest and layout with HomeEditionTest.

## Android 0.7.0 · build 14

For [issue #44](https://github.com/theharithsa/statify-mobile-android/issues/44), follow the [rollout](../../docs/release-plan.md#build-14-rollout) and [home tests](../../docs/testing.md#build-14-home-checks). HomeEdition owns the paired doors and longer-reading hint. Use Visits for both Profile and the 34 contours, then 34 gold lines. Orbit draws the current line over 1,800 ms once per day. Horizon draws over 1,700 ms, updates the marker once a minute and follows local boundaries. Respect reduced motion, touch targets, font scaling and focus restoration. Use ReadingLayer for both daily pages, opening in 950 ms and returning in 850 ms.

Keep the [public library](https://statify.today/library.json) aligned with the packaged assets. Version 3 has 59 exact pairs. Do not use a cached version below the package floor. Keep independent holds, private writing and existing bookmarks on upgrade. Agreement 3 replaces version 2 before any automatic count. Maintain the separate analytics decision. Screen recording and crash replay must remain off in this build.

## Android 0.6.1 · build 13

[Issue #42](https://github.com/theharithsa/statify-mobile-android/issues/42) tracks the [release plan](../../docs/release-plan.md#build-13-rollout). Check the private backend and Hosting revision, fixed Play package, Firebase client, upload certificate, mapping and signed bundle. Verify an internal upgrade from build 11 or 12 before promoting the same artifact to the existing closed test. Distinguish submission, review, availability and device checks. Keep live evidence with the release record.

### Change 8 · Profile

[Visits](../../app/src/main/java/com/statify/app/Visits.java) counts distinct edition dates, independent of analytics and history. Resolve the selected city through Edition.windowAt and the 6 am boundary, including before dawn and through clock changes. Never subtract skipped days. Profile shows a month and year only when Firebase supplies the account creation timestamp. Signing out or uninstalling clears the local days. Do not upload the list.

### Change 9 · Online readings and reporting

Follow the [online contract](../../docs/live-android.md#online-readings-and-reports) and [test cases](../../docs/testing.md#build-13-reader-checks). Preserve the fixed public origin, HTTPS, conditional requests, 1 MiB cap and increasing versions. Resolve cached and saved wording by stable ID. Retain the last good revision and independent holds across offline restarts. Never replace the item someone is reading or expose withdrawn text beside a private note. Check the 15-minute resume threshold, safe application of delayed downloads and neutral reminder text.

The existing authenticated reportEdition callable checks holds or accepts a five-field report. Keep the four kinds, three reasons and content version aligned with the service. An evening line and explanation share the wisdom ID. Never send free text, the account ID or private content in report fields. Duplicate markers expire after 30 days and are erased with the account. Verify the editorial review path and receiver independently of usage analytics.

## Agree before sign-in and choose analytics separately

Version 2 of the policy, dated 25 December 2026, appears before Google sign-in, including on upgrade. A returning reader can decline and choose a confirmed exit. Private writing stays locked if credentials expire. After sign-in both analytics buttons are equal and nothing is selected. Settings ends with Policy notes. **Yes** enables counts of opens for the three reading types and a separate distinct-day total for 1–7 January 2027 in configured builds. **No** leaves the reader unchanged.

A synthetic adapter test cannot establish connected release behaviour. Check signed Play upgrade, real Google sign-in, signed device network traffic and the Play data safety form before release. Keep Firebase Analytics off. Verify backend observability separately. Retain the withdrawal notice. Never add an item, tradition, writing, account identifier, location, support use, Keep or Let it go to usage events.

## Morning and evening readings

One closed Daily card follows the edition. Seven morning summaries and eleven sourced evening lines are packaged for review. Nine traditions take turns. The opening follows the card’s bounds, then reveals each stroke, source and paragraph. The new butterfly uses the existing visibility-aware animation clock.

Before release, verify the signed upgrade, content judgement, publishers, screen reader, frame pacing and two unassisted readers. The December 25–31 preview repeats the January 1–7 schedule. Daily card controls both cards and the separate story request. Public corrections and holds remain independent.

## Open a reflection

Tap a thought with a reviewed companion to read it offline. The butterfly and the same line of type travel together. Back reverses the transition. Write about it opens the private editor. Let it go clears the editor immediately and the remaining letters drift away. The initial library pairs life-004 with a checked reflection. Require an exact match for any additional companion. From build 15, a missing companion or a sensitive edition opens the original line alone.

Check a physical mid-range phone, TalkBack focus, enlarged type and two unassisted readers before release. Review each new companion before publication.

When verifying [reader continuity](../../docs/testing.md#two-editions-and-privacy), preserve the original writing window. Resume drafts only in memory through a single-use handle bound to the same signed-in reader. Drop the handle on closure and sign-out. Never include the words in a bundle, log or request. On failed local persistence leave the editor open and send no history mark. Keep the editor outside Android undo and saved-state restoration. Verify enlarged type, keyboard support and TalkBack. Apply SDK timeouts in place on each URL reference and exercise every route with CallableTimeoutTest.

Read the [experience contract](../../docs/statify.md) and [continuation](continuation.md). Use JDK 17+, SDK 37.0, build tools 36.0.0 and a disposable emulator. Minimum API is 26.

- MainActivity and Surface own the native stack and return positions. Splash, Mark and the adaptive launcher resources use C3. Keep SVGs and PNGs in output/brand aligned with Mark and butterfly.xml. Preserve Plus Jakarta Sans and its licence, 48 dp touch areas, system motion preferences and the two monochrome themes.
- Keep PinnedNavigation separate from the scrolling content. Maintain its 48 dp touch row while 20 dp of extra height collapses. Keep the Today position, History anchor and reduced motion intact. Pin Talk to someone outside the scroll view on Today, Profile and private writing. Test dial and directory intents using synthetic interception before release.
- Follow the [edition contract](../../docs/live-android.md#response-contract). Check the city, zone, local date, edition ID, slot, expiry and reviewed ID. Decode either envelope. Cache only the thought and its edition metadata. Remove legacy article fields and skip expired or mismatched copies. Use the public ID for reports, including known local readings. Sensitive holds suppress sharing and feedback.
- Keep the category slugs and labels paired with the Android library. Persist category choices separately from old interests. Never infer restricted category consent from a legacy profile. Preserve withdrawal of previously learned preferences. Never send learning events or enroll someone through a category choice.
- For builds 14 and 15, use a direct authenticated join on foreground opening after the agreement, sign-in and independent analytics choice. Send only `join=true` and the current edition ID. Dedupe across redraws and let the service dedupe across devices. Never queue joins or tie them to writing. Check for stale results and never display totals below three. Earlier versions used a manual join.
- Preserve the installed Play ID `com.theharithsa.statify` and Java namespace `com.statify.app`. Check merged provider authorities and follow [Play build checks](../../docs/live-android.md#prepare-a-play-build) with the backend app ID and `-PstatifyPlayRelease=true`. CI keeps the ordinary unconfigured build.
- For build 11, retain build 10’s timeout fix on every URL and use the ten-second presence limit. Check the category-aware service and all 14 Hosting routes first. Compare the approved library byte for byte, check that the release runtime excludes usage analytics and verify an [in-place Play update](../../docs/live-android.md#verify-a-play-installation) with test data. Sign-out clears private writing.
- Keep a dated [internal test record](../../docs/live-android.md#internal-testing-snapshot) for each Play candidate. Match the signed bundle digest and R8 mapping to the candidate and verify Play’s installed version and certificate separately. Require [certified phone sign-in and profile recovery](../../docs/live-android.md#verify-a-play-installation) before widening distribution.
- [StatifyEndpoint](../../app/src/main/java/com/statify/app/StatifyEndpoint.java) owns the 12 callable destinations and Statify links. Use `getHttpsCallableFromUrl` with the fixed HTTPS URL. Preserve Firebase Auth, App Check, support destinations and Google traffic. Keep [Hosting rewrites](../../docs/live-android.md#statify-service-addresses) aligned before deploying a new app build. Require the [HTTPS and denial checks](../../docs/testing.md#statify-domain) and verify account recovery separately. Restore Hosting routing before attempting an Android rollback.
- Require Google sign-in and App Check. Keep fixtures in instrumentation. Check location denial and ambiguous search, onboarding, sign-out, account deletion and report expiry. Follow [Android integration](../../docs/live-android.md) for setup and permissions.
- Keep approximate location foreground-only. Test city disambiguation, travel and stale data. The selected city supplies the clock and the offline support dialog uses its country. Never process writing to choose or trigger a resource.
- Use `Edition.windowAt` and `nextAt` for city-local 6 am and 6 pm. Keep the stable four-slot encoding. Before 6 am, resolve yesterday’s slot 3. Preserve compatible history and test both DST transitions.
- [Prepare the approved asset](../../docs/live-android.md#prepare-a-play-build) before every build. Mirror the backend library, including Gentle order. Use only active reviewed lines for offline rotation and foreground alerts. Preserve retired IDs and check withdrawals before showing saved copies. Include Gentle lines in the normal rotation and hide Business, Rich Mindset and Inventions unless explicitly chosen. Maintain the fixed rotation vectors in LocalThoughtTest across coordinated library releases.
- For [offline rotation](../../docs/live-android.md#offline-reading), match the backend fixtures for 120 windows. Derive the per-reader seed only in memory. Do not log, persist or send it. Keep one newest-first seen list. On exhaustion, reset only the eligible slot and keep its latest `min(14, floor(size/2))` IDs. Prefer the selected pool on one phased turn in three. Warm and then remaining eligible lines supply fallbacks. Style may promote only the first match in the next three. Hide empty categories.
- Keep `VisibleThought` scoped to the current city, edition and reader. Commit the first ID before display or an app-controlled alert. Verify a late response cannot replace a local choice, attach a reaction or cloud action to it, or expose a mismatched server bookmark. A new city, a withdrawn restricted category or a new window ends that pin. Keep the reader’s seen IDs across city changes. Compare the request city and clock again on completion and reject changed wording for a known ID. In `ReaderWindowTest`, cover a late response crossing a new alert, stale taps, a neutral unknown ID and 90 days of actual device rotation. Confirm Android-rendered background previews separately on a physical phone.
- `PauseBook` owns account-local thought bookmarks and private writing. Preserve existing keys, full paragraphs and the UTF-16 limit. Never persist drafts or send writing outside the device. Keep secure display flags and both backup exclusions. Both explicit choices count as a pause. Use `wrote` only on Keep it, `pause` on discarding a fresh draft, and `eraseLine` on releasing a kept note. Suppress saved state, personalized keyboard learning, autofill, content capture and Recents. Check `ReaderRestartTest` across fresh processes, including notices and cached exports. `PauseHistory` can queue only grant-scoped metadata for issued editions after consent. Test clearing, stale queues, sign-out and deletion with [synthetic cases](../../docs/testing.md#two-editions-and-privacy).
- Orbit draws one closed contour or a ribbon. Stop hidden animation. ThoughtShare exports artwork and branding with a thought or an attributed public summary. Restrict FileProvider to the dedicated cache directory. Test all image ratios, Android chooser, denied permissions and the old file picker. Suppress share and feedback for sensitive entries.
- Run `./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest` on an isolated emulator. Install using `./gradlew installDebug`. Check the splash, scrolling, theme and exports manually with motion enabled too. Update the design walkthrough when the visible journey changes. Validate Play signing, data disclosures and tester access before rollout. For rollback, retain the multiline reader and local note format. An older client truncates paragraphs. Restore the prior experience only behind a compatible server.

This checkout is [statify-mobile-android](https://github.com/theharithsa/statify-mobile-android). Keep public guides and landing pages in [statify](https://github.com/theharithsa/statify). Coordinate visual changes there when the C3 mark, typography, edition samples or Orbit changes.

StatifyApp defers Firebase initialization. LiveState owns the UI request lifecycle. LiveClient serializes callable operations, EditionMessagingService handles token rotation and foreground reminders, and variant-specific CheckProvider selects debug or Play Integrity. Run OfflineRunner on disposable devices before connecting. Do not reinstall instrumentation over an enrolled test device. Test background receipt and opening separately from the accelerated server scenarios.

Use isolated fixtures to compare category choices and offline rotation with the service. Confirm that reading without reminders leaves no messaging token. Verify the six required checks on main against the current PR head. Do not rely on a previous design revision’s check results.

Keep all five journey identifiers in .github/android-pr.json aligned with AppFlows. The default city test covers denied permission. Run the explicit coarse provider cases on a disposable emulator separately.

## Retiring a window

Keep a reviewed thought’s ID, slots, category and original wording for old records. Set `active` to false when none of its slots is still offered. Count only active thoughts for coverage. Review the Android and backend changes together, check at least 60 ordinary lines at both 6 am and 6 pm, and compare the two library files before releasing.

## Daily card ownership

Use [the reader contract](../../docs/statify.md#one-good-thing) and [disclosure draft](../../docs/live-android.md#daily-card-and-play-disclosure-draft). GoodThings owns the local switch, suppression and saved items. Resolve a saved seed story by stable ID against the latest accepted library. Apply independent holds before displaying saved stories or wisdom. Retain past records when extending the calendar. DailyCard uses one fixed shuffle per nine dates. Keep the three Hindu books on one rotating turn. Compare every passage with the approved fixture via scripts/verify_wisdom.py and review the source scan before changing either file.

GoodThing validates the bounded public file independently. Accept only the reviewed NASA Earth Observatory article path there. Never import editorial seed permissions into the Internet parser. Preserve attribution and the NASA disclaimer only on NASA items. Check the [device journeys](../../docs/testing.md#daily-card-checks). Never include a line, tradition, URL, card preference, or private response in analytics, cloud history or reminders.

For analytics regression checks, inject the offline event sink through AppFlows. Tap the real reader controls to distinguish opening from collapsing or saving, and cover both No and withdrawal. Before exercising the share editor, wait for its resumed activity and visible control. Main thread idle alone cannot prove a new activity is ready.

In AppFlows, keep the history-only case separate from backup availability. With enrollment unavailable, assert that sign-out retains the edit. Enable the synthetic backup, await its receipt and verify sign-out clears the reader.
