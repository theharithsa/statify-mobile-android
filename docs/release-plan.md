# Release impact and verification plan

## Android 0.17.1 · build 30

Wording only: the Space source credit. No data, permission, server or migration change. Check the Space reader and each share format before distribution. Testers keep the old wording until they install this build.

## Android 0.17.0 · build 29

[Issue #76](https://github.com/theharithsa/statify-mobile-android/issues/76) · Guide chapters use existing reading and device controls. No new permission, sync default, logging, server change or migration. Check the chapters after first setup and from Settings. Verify current card eligibility, reduced motion and large text before distribution. If navigation regresses, pause rollout and restore the previous guide in a higher build.

## Android 0.16.0 · build 28

[Issue #74](https://github.com/theharithsa/statify-mobile-android/issues/74) · Existing accounts can replay the introduction in Settings. Only successful first setup opens it automatically. Verify that a failed registration remains on setup, a widget cannot bypass onboarding, and existing saved readings survive an upgrade. No data migration, new permissions or backend deployment. For a regression, pause distribution and restore the previous entry flow in a higher build.

## Android 0.15.0 · build 27

[Issue #72](https://github.com/theharithsa/statify-mobile-android/issues/72) · Target the existing closed test group only when authorised. Verify the signing certificate, version code, registration, bundled assets, retained preferences and launcher behavior. Existing readers can open Settings → How to use Statify without repeating setup. The existing Firebase calendar supplies all Space surfaces. A calendar closure returns new widgets to the ordinary reader. No new data permission or analytics field is needed.

## Android 0.14.0 · build 26

[Issue #70](https://github.com/theharithsa/statify-mobile-android/issues/70) · Select the existing closed Alpha group and retain the current production and internal tracks. Include the Space-only path in reviewer instructions. Verify the app bundle code, eligibility, pending changes and rollout state in Google Play Console. Disable the editorial switch to withdraw the mode. Do not downgrade user data.

## Build 25 rollout

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · Android 0.13.0 · [Checks](testing.md#build-25-checks)

Publish the [device guide](live-android.md#build-25) and account protection before distributing the signed bundle. Prefer internal testing first and reuse the checked bundle in closed Alpha. No production rollout. Monitor aggregate admission, sync and restore failures. Never emit QR, challenge, envelope, account or writing fields as analytics.

If linking regresses, stop promotion. Keep the trusted registry and existing device reads intact. Repair the client in a higher version. Reverting to the older automatic enrollment would undo protection. No new Android runtime permissions or analytics destinations are introduced.

## Build 24 rollout

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · Android 0.12.1 · [Checks](testing.md#build-24-checks)

Keep the build 23 Play draft unpublished. Use build 24 for the candidate and carry forward the [prior rollout checks](#build-23-rollout). Confirm the signed bundle marks portrait support optional, then check Play’s device comparison for the devices previously excluded by the scanner. Record Play acceptance and availability independently of local package analysis.

## Build 23 rollout

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · Android 0.12.0 · [Checks](testing.md#build-23-checks)

1. Verify the policy, notice 6 and Play disclosures for default public saves, encrypted writing, account-linked installations and optional analytics. Preserve earlier stops and deletion markers.
2. Verify the server accepts authenticated admission, account-scoped device requests, four-slot enforcement, legacy migration and the encrypted backup revision protocol. Check an existing registration before rolling out the client.
3. Run the candidate checks including clean install and build 22 upgrade. Test the signed route on linked phones. Check backup availability, key transfer, opt-out and recovery before declaring live restore verified.
4. Confirm the signed package and version for each intended testing track. Record actual Play availability, separate from local build results. If rollout is interrupted, preserve existing keys, saved grants and deletion markers. Keep compatible server endpoints available for installed clients.

## Build 22 rollout

[Issue #60](https://github.com/theharithsa/statify-mobile-android/issues/60) · Android 0.11.0 · [Build checks](testing.md#build-22-checks) · [User guide](live-android.md#build-22)

1. Verify the policy, consent screen and Play data disclosures for account-linked bookmarks, including wisdom choices that can reveal beliefs. Keep agreement 5 and the separate default-off confirmation on each device. Confirm the backend supports all four saved-reading operations and keeps existing encrypted backup restore and deletion available.
2. Compare the packaged library 6 and reflection revision 3 with the reviewed sources. Verify the new client still refreshes urgent withdrawals against the earlier callable. Keep any weekly publication schedule separate from the app release.
3. Check the candidate bundle, package, version and signing certificates. Test an in-place upgrade from build 21 and a clean install. On an authorized Play-installed account, use synthetic bookmarks to verify restore on another device, removals, sign-out and revocation. Do not include account data or writing in evidence.
4. Use the same verified artifact for internal and closed testing. Check actual availability on each track. Keep new writing backup enrollment gated. In a regression, pause the affected rollout, keep the deletion path available and ship a corrected higher build. Preserve on-device notes and the last checked reading copy.

## Build 21 rollout

[Issue #58](https://github.com/theharithsa/statify-mobile-android/issues/58) · Verify [the reader and city matrix](testing.md#build-21-checks), the upload certificate and Play signing certificate. Distribute the same 0.10.2 bundle to internal testing and closed Alpha. Do not promote to production. Update in place so existing bookmarks and local writing stay on the device.

This supersedes the split between internal build 19 and closed build 20. Both tracks keep new backup setup unavailable without the existing server signal. Preserve restore and deletion for current key holders. Keep the separate signed-in test requirement below. No backend, publication, data collection or analytics change is required for this release.

## Build 20 rollout

[Issue #56](https://github.com/theharithsa/statify-mobile-android/issues/56) keeps internal build 19 available for a real, authorized Google Play restore. Closed testers get build 20 with new enrollment unavailable. [Check](testing.md#build-20-checks) the separate Play certificate and hosted availability signal. Build 20 supersedes the earlier same-bundle rollout plan.

Before enabling general enrollment, verify on a Play-installed device with an authorized test account and only synthetic data. Generate a recovery key, back up one note, sign out, sign back in and restore with that key. Check exact text, rotation, rejection of the old key and removal. Do not include writing, keys or credentials in evidence.

After verification, the website can send `X-Statify-Backup: restore-verified-v4` on the existing `/library.json` HTTPS response. Only a successful checked copy or a conditional 304 for the current copy grants access for 30 minutes in memory. An absent header on refresh closes enrollment. There is no new request or user identifier. This controls visibility and client enrollment, not server authorization. Existing key holders retain recovery access.

## Build 19 rollout

[Issue #54](https://github.com/theharithsa/statify-mobile-android/issues/54) supersedes build 18 for closed testing. Verify agreement 4, account deletion, Play data declarations, the production pauseHistory and reportEdition routes and reviewed book sources before distribution. Follow the [test matrix](testing.md#build-19-checks). Use the same Play-signed bundle for internal and closed testing. Keep production distribution unchanged. Widget use can affect test-week returns, so do not infer unaided return rates.

Roll back an explanation by issuing a higher reviewed version. Preserve ciphertext, keys and the recovery path across fixes. Never downgrade a device to a reader that expects plaintext.

## Build 18 rollout

[Issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52) covers Android 0.9.0 (18) following build 17. Run the [widget checks](testing.md#build-18-widget-checks) and all required CI on the exact PR revision. Package the verified client and retain its mapping and digest. Update from 17 in place on internal testing before promoting the identical bundle to closed Alpha. Track Google Play submission and publication separately.

Four private providers use existing local reading state and one optional expiry alongside the current edition marker. No new permission, server endpoint, analytics event, recording or note migration is needed. Stop rollout on draft loss, stale personal content after sign-out, unintended background visits or launch failures. Remove an affected widget from the launcher and ship a corrected higher version code. Preserve local notes by updating in place.

## Build 17 rollout

[Issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) follows [build 16](#build-16-rollout). Android 0.8.1 (17) changes the reading transition, window background, Profile, city lookup and private writing. Keep agreement 3, existing analytics choices and foreground approximate permission. Review Google thumbnail traffic and city registration against the published notice and Play disclosures.

1. Run the [build 17 checks](testing.md#build-17-reader-checks). Record revisions, Android versions, motion settings and separate offline, connected and physical device outcomes. Confirm the packaged city IDs agree with the server directory.
2. Upgrade a synthetic build 16 profile in place. Keep agreement and analytics choices, city, visit dates, bookmarks, older writing and undated stories. Stop promotion on a lost note, exposed private content, unexpected account image, unconfirmed ambiguous city change or unreadable reflection.
3. Link the tested commit, CI, bundle digest, signing certificate and mapping on the issue. Verify the installed upgrade and Google account recovery separately on an enrolled device. Record Play submission, review, availability and installed build independently for each authorised track.
4. Repair regressions with a higher version code. Preserve original account and edition keys, optional note times and bookmarks. Never uninstall to fix a missing note. Keep manual city search and photo fallbacks available while resolving directory or network errors.

## Build 16 rollout

[Issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48) tracks Android 0.8.0 (16) from [build 15](#build-15-rollout). This candidate updates the butterfly, adaptive icon, home layout and [Saved](live-android.md#find-a-saved-reading). The app adds local save dates for new stories and stores wisdom IDs with their save dates. Keep agreement version 3, the existing library contract and the analytics choice. No new permissions, usage events, server storage or deployment are needed.

1. Follow the [build 16 checks](testing.md#build-16-saved-checks). Compare both editions and the masked launcher icon with the home reference. Verify full-page reading, centred targets, Save and Share separately. Use only synthetic data in captures.
2. Install over build 15 without clearing app data. Preserve thought bookmarks, notes, visit days, existing agreement and analytics choices. Find an undated story under **Earlier saves**. Verify date grouping across midnight, offline access, corrections, withdrawals and removal. Stop promotion if writing is lost or another account can see a save.
3. Verify the signed bundle, version, certificate, Firebase client, mapping and digest against the tested commit. Compare the policy and Play disclosures to observed traffic. Keep story and wisdom bookmarks out of cloud history, interest profiles, analytics and exports. Sharing the selected public reading remains a separate action.
4. Record submission, review, availability and installation separately for each authorised test track. Verify the internal upgrade before any closed promotion of the same artifact. For recovery, preserve local records and ship a corrected build with a higher code. Never assign invented dates to older saves.

## Build 15 rollout

[Issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) tracks Android 0.7.1 (15) from [build 14](#build-14-rollout). The changes cover opening a thought, sharing and the layout below the horizon. Keep the current package, library 3, policy 3, storage, service calls and analytics choices. No new permissions, server configuration or screen recording are part of this patch.

1. Follow the [build 15 checks](testing.md#build-15-reader-checks). Record the tested revision, build, lint, unit tests and individual emulator outcomes on the issue. Check direct taps and the share preview in both reading modes. Keep private writing and real accounts out of review images.
2. Before distributing a signed build, match its version, digest, signing certificate, Firebase configuration and mapping to the tested revision. Install over build 14. Verify agreement and analytics choices, bookmarks, a synthetic note and local visits survive. Keep the previous tests for upgrades from older agreements.
3. Record submission, review, availability and [installed-device verification](live-android.md#verify-a-play-installation) separately for each authorised track. Hold promotion if an expired or sensitive thought can be shared, text is obscured or a note changes. Fix forward with a higher version code and preserve existing local records.

## Build 14 rollout

[Android issue #44](https://github.com/theharithsa/statify-mobile-android/issues/44) tracks version 0.7.0 (14). [Build 13](#build-13-rollout) remains the upgrade baseline.

1. Compare each bundled reading to the [reviewed library](https://statify.today/library.json). Test old caches, holds, offline startup, small screens, enlarged text, both editions, reduced motion and app interruptions. Follow the [home checks](testing.md#build-14-home-checks).
2. Verify the [published notice](https://statify.today/docs/privacy.html), version 3 acceptance on upgrade and Play Data safety for required app interactions. Confirm User IDs and app functionality are covered. The dated count is required even if analytics is declined. Keep count traffic off for a reader without a current agreement. Never send writing, saved notes, a tradition, a help action or profile details with the count.
3. Check the existing authenticated service against duplicate requests, a new edition, and account deletion. Confirm totals below three cannot be displayed. Record release checks, the tested commit, signed bundle digest, certificate, symbols and Firebase client checks on the issue.
4. Update in place on the internal test, verify Play delivery and the renewed notice, then promote that exact version to closed Alpha. Preserve account data and the tester group. Record store review, availability and actual device outcomes separately. No production rollout.
5. Screen recording is excluded. A future proposal needs a separate, unselected Yes, published disclosures and a physical phone test using synthetic content. Inspect the resulting replay through navigation, backgrounding and transitions. Block shipment if writing, saved notes, wisdom, profile or Talk to someone can appear, even for one frame.

If participation fails, keep the edition readable and retry only on a later foreground visit. Halt the rollout for disclosure or privacy issues. Restore known-good behavior in a higher build without undoing consent or lowering the accepted library version.

## Build 13 rollout

[Android issue #42](https://github.com/theharithsa/statify-mobile-android/issues/42) tracks 0.6.1 (13) from the build 12 reader. This plan describes the candidate. Add observed service revisions, store states and device evidence to that issue as each check finishes.

| Stage | Verification to record |
| --- | --- |
| Shared content | Compare the Android assets, the corresponding backend seeds and version 1 of [the public library](https://statify.today/library.json). Verify increasing revisions, a working ETag and corrections against the [website change](https://github.com/theharithsa/statify/pull/47). |
| Service compatibility | Verify Firebase Auth, App Check, existing callables, both report formats and the independent withdrawal lookup. Check the live policy version, date and account deletion link. Test the earlier Android clients before promotion. |
| Android candidate | Record the PR and checked revision, CI jobs, signed bundle digest, package, build code, mapping and certificate. Run the [reader tests](testing.md#build-13-reader-checks). Check 18+ test access, privacy disclosures and report handling. |
| Internal test | Verify the Play-signed update in place. Check a synthetic note, city, reminders, local visits, online correction, offline restart and the separate analytics choice. Record the observed installation separately from submission and review. |
| Closed test | Promote the same verified bundle to the existing group. Confirm availability and the opt-in route from a group member’s account. Record the actual track state, date and evidence in the issue. |

The optional app usage signal, local visit count, deliberate safety reports and service monitoring have separate purposes. Verify each separately using synthetic data. Keep account identifiers, private content, tokens and device logs out of public records.

### Recovery

For an editorial error, withdraw the affected ID and verify the next connected refresh. Publish the reviewed correction with a higher version. Keep IDs and inactive records intact. An independent hold must also be resolved. A rollback to an older catalog version will be rejected by updated devices. Never erase a reader’s app data as a recovery step.

For an app regression, stop promotion and issue a compatible build with a higher code. Preserve multiline writing, bookmarks, the consent boundary and the previous callable contracts. Recheck both fresh installation and upgrade from a supported build. Restore the affected service or website separately and repeat its live checks.

## Production documentation review

Review these files in the release PR and record the decision under **Documentation impact**.

- **README.md** — reconcile the shipped highlights, current version references, setup commands, screenshots, and links to the app and docs.
- **CHANGELOG.md** — write a dated entry for the version with shipped changes, compatibility notes and any operator action.
- **SECURITY.md** — confirm supported versions, access and data boundaries, and the private reporting route. Keep sensitive operational details in private runbooks.
- **Affected guides** — update product, technical, settings, SDLC, CI/CD, contribution, and operator Markdown when the release changes their instructions. Verify generated references and public-site links.

Record why an unaffected guide still applies. Build and check the curated docs
before approval. Follow the [first-time reader walkthrough](../.agents/skills/app-launchpad/references/product-launch.md#first-time-reader-walkthrough) on the candidate and verify the public URLs and source revision after publishing.

Record the applicable [risk-based checks](../.agents/skills/app-launchpad/references/testing.md#checks-by-change-risk),
approval and release/restore evidence. Record explicit exclusions for layers the project does not use.
After an app deployment, verify version/SHA, service revisions, public/protected routes, and docs separately. For enabled telemetry, record transport and tenant evidence separately. Do not write customer data for verification without authorization.

After tag/release verification, check that shipped issues and merged PRs use the
release milestone, including items previously in backlog triage. Close released
milestones only after all intended work is resolved; record unfinished work in its
next agreed milestone. Verify GitHub state rather than treating a local changelog
as milestone-closure evidence.

Track SDLC events from intake/development through review/checks/merge, release/deployment, runtime verification and rollback. Document source authority, stable IDs, safe fields, delivery/recovery, and source-to-tenant proof separately from application signal evidence.
