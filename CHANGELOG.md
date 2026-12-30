# Changelog

## Unreleased

## Android 0.18.0 · build 33

- Prepare a phone replacement before signing out. Save a transfer credential in your password manager, then restore your synced readings and encrypted writing on a new phone with the same Google account. Additional phones still use QR approval.

## Android 0.17.3 · build 32

- If a bookmark can only stay on this phone, you can now cancel to keep it or sign out and remove it. Uploads still in progress stay protected.
- Withdrawn readings stay hidden on a fresh install and offline, including Saved and widget links. The evening rotation uses previously published replacements.

## Android 0.17.2 · build 31

- Synced writing can reopen on the same linked phone after sign-out. Saved shows when sync needs attention. Pending changes keep you signed in while they retry.
- Earlier sign-outs may still require a recovery key or a linked phone that has it.

## Android 0.17.1 · build 30

Space readings, their share images and screen reader labels now say “Written by AI, using NASA material” (or ISRO). The link to the source page stays.

## Android 0.17.0 · build 29

[Issue #76](https://github.com/theharithsa/statify-mobile-android/issues/76) · Jump to a chapter from the guide. Open Saved, check writing backup, try the current story or verse, preview four home screen widgets and see how the butterfly grows without adding visits.

## Android 0.16.0 · build 28

[Issue #74](https://github.com/theharithsa/statify-mobile-android/issues/74) · Try a complete first reading after setup. Open today’s words, save them if you like and write privately. Replay the walkthrough or explore the optional tips from Settings → How to use Statify.

## Android 0.15.0 · build 27

[Issue #72](https://github.com/theharithsa/statify-mobile-android/issues/72) · Swipe through a short welcome, learn how to read and save, or revisit How to use Statify in Settings. Space editions now have matching home screen widgets and illustrated share images for Stories, portraits and squares.

## Android 0.14.0 · build 26

[Issue #70](https://github.com/theharithsa/statify-mobile-android/issues/70) · Adds an optional illustrated reader, evening and morning sound, and the ability to return to the original reader without losing saved writing.

## Unreleased · Space preview

[Issue #68](https://github.com/theharithsa/statify-mobile-android/issues/68) · Added a separate Space preview with fact-specific artwork, an optional soundtrack, offline readings and a return to ordinary categories.

## Android 0.13.0 · build 25 · 26 December 2026

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · [Link another phone](docs/live-android.md#build-25)

- Align smaller Settings rows and replace On and Off labels with switches. Remove the extra line below Daily card.
- Keep normal Google sign-in on the primary phone. Approve another phone from **Manage devices → Link device**. The temporary QR on the new phone contains public information only.
- Restore synced writing with the transferred key on approved phones. Keep previous sync choices, device removal and manual recovery.

## Android 0.12.1 · build 24 · 26 December 2026

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · [Recovery guide](docs/live-android.md#build-24)

- Make portrait support optional for installation. The QR scanner keeps its original orientation. Readers can enter a recovery key manually.
- Carry forward the saved readings, encrypted writing, Settings and sharing changes from the unpublished build 23 Play draft.

## Android 0.12.0 · build 23 · 26 December 2026

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · [Reader and sync guide](docs/live-android.md#build-23)

- Choose **Sync my saves** in notice 6. It starts checked and respects earlier choices to stop sync. Keep up to four phones connected to one account.
- Automatically encrypt kept notes with one key. Scan a code from a linked phone or enter a recovery key on another. Protect your only copy before signing out or clearing device saves.
- Preview and save thought images in three sizes with a butterfly, balanced text and source credits when needed.
- Find sync and privacy in **Your data** and reading updates in **About Statify**. Check access before first setup and show a clear message if the test is full.
- Expand optional usage counts for public actions. Exclude private interactions, reading identifiers and device links.

## Android 0.11.0 · build 22 · 26 December 2026

[Issue #60](https://github.com/theharithsa/statify-mobile-android/issues/60) · [Reading and sync guide](docs/live-android.md#build-22) · [Release checks](docs/release-plan.md#build-22-rollout)

- Keep Today focused on one morning or evening thought. Use **Settings → Check for updates** to refresh the readings. The full library list is gone.
- Include 160 sourced explanations in library 6, reflection revision 3. A saved thought opens its matching explanation when available.
- Add **Sync saved readings** for earlier and future thought, story and wisdom bookmarks. Each phone asks separately under agreement 5. Removing a bookmark keeps private writing. Encrypted writing backup remains a separate, gated feature.
- Accept reviewed additions from a separately versioned feed. Weekly publication depends on the backend release and its checks.

## Android 0.10.2 · build 21 · 26 December 2026

[Issue #58](https://github.com/theharithsa/statify-mobile-android/issues/58) · Late library downloads now reach the active reader. The reviewed book explanations are available offline. Saved thoughts open their matching story after the original edition expires. A new edition avoids repeating the last local thought when another eligible line is available. City detection checks for a fresh network-assisted position and offers nearby alternatives when the result is uncertain.

## Android 0.10.1 · build 20 · 25 December 2026

[Issue #56](https://github.com/theharithsa/statify-mobile-android/issues/56) · Keep cloud backup creation in internal testing until a Play-installed restore passes. Preserve the four widget actions, improved location recovery, book references, local note encryption and 24-hour recovery. Existing backup holders can restore or remove their copies.

## Android 0.10.0 · build 19 · 25 December 2026

[Issue #54](https://github.com/theharithsa/statify-mobile-android/issues/54) · [Release plan](docs/release-plan.md#build-19-rollout)

- Pin Thought, Days, Write or All in one. Follow the displayed thought through rollover and refresh when content is withdrawn.
- Prefer a fresh coarse fix. Show a retry, system settings or nearby choices if Android cannot identify the city confidently.
- Encrypt kept notes locally and offer a separate recovery key for cloud backup. Keep released words out of Saved and new backups. Recover on this phone for one day or delete sooner.
- Require agreement version 4. Deliver reviewed explanations and book credits with the safety check and remove generic authorship labels.

## Android 0.9.0 · build 18 · 25 December 2026

[Issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52) · [Widget guide](docs/live-android.md#pin-a-widget)

- Add Today’s thought, Days here, Write and Daily reading to the Android home screen. Find them in Statify’s Settings or the launcher’s widget list.
- Read an edition preview, open its reflection, continue writing or return to the daily story or wisdom. Refreshing widgets never counts as a visit.
- Protect writing and drafts inside Statify. Hide the thought and day count on sign-out. The existing agreement and analytics choice remain in effect.

## Android 0.8.1 · build 17 testing candidate · 25 December 2026

[Issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) · [Upgrade plan](docs/release-plan.md#build-17-rollout)

- Library version 4 pairs each of the 160 active thoughts with its own reviewed explanation. All 59 earlier pairs are unchanged. The 101 additions passed a separate editorial review. Sensitive editions and withdrawn reflections still omit the explanation.
- Tap the thought or **Stay with this thought** to expand a matching reflection. The butterfly and heading move together. The sky extends underneath the status bar, including in dark mode.
- Open **Profile → Saved → Writing** to read or edit kept notes in Timeline and Calendar. New notes keep their first save date and time, even after midnight or a change of city. Older notes retain the edition date. Refreshing a cloud bookmark preserves the private words on this phone.
- Find the nearest listed city with approximate foreground location. Confirm the first choice and review uncertain matches when travelling. You can still choose a city manually.
- Profile shows your Google picture when available and keeps account settings and Saved together. Thought actions now stay with the reading.

## Android 0.8.0 · build 16 testing candidate · 25 December 2026

[Issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48) · [Upgrade plan](docs/release-plan.md#build-16-rollout)

- The butterfly on Today carries through to the logo and adaptive icon. Morning and evening keep the same layout, full-page reading, Share and centred actions.
- **Profile → Saved** brings thoughts, private writing, stories and wisdom together. Choose Timeline or Calendar and filter by type.
- Bookmark an evening passage for offline reading. Reopen a story or passage to remove the bookmark, share an image, report a mistake or visit its source. Story and wisdom bookmarks stay on this phone.
- Older stories with no known save date remain in **Earlier saves** in either view. Agreement version 3 and the optional analytics controls stay unchanged.

## Android 0.7.1 · build 15 testing candidate · 25 December 2026

[Issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) · [Upgrade plan](docs/release-plan.md#build-15-rollout)

- Tap a thought or its hint to open a full page. A thought without a reviewed reflection now opens on its own.
- **Share** is back on Today for eligible thoughts. The full page keeps the actions and **Write about it** at the bottom as you scroll.
- **One good thing**, **One wise line** and **Write** have centred illustrations and text. With the daily reading hidden, **Write** fills the row.

## Android 0.7.0 · build 14 testing candidate · 25 December 2026

[Build 14 verification](https://github.com/theharithsa/statify-mobile-android/issues/44) · [Upgrade plan](docs/release-plan.md#build-14-rollout)

- The butterfly adds a line for each day you open Statify. A missed day never takes a line away. A sun or moon follows the current edition.
- Open **One good thing** in the morning or **One wise line** in the evening. Both pages include the source, sharing and reporting. Morning stories also have a bookmark. Write stays within reach on Today.
- **Stay with this thought** appears only for a reviewed reflection. [Library 3](https://statify.today/library.json) includes 53 additions and all six earlier reflections, available offline.
- After [agreement version 3](https://statify.today/docs/privacy.html), opening the app online counts a signed-in account once per dated edition. The manual button is gone. Optional analytics and cloud history stay separate. Screen recording stays off.

## Android 0.6.1 · build 13 testing candidate · 25 December 2026

[Build 13 release record](https://github.com/theharithsa/statify-mobile-android/issues/42) · [Upgrade and recovery plan](docs/release-plan.md#build-13-rollout)

- **Profile** shows the account creation month when available and a local count of distinct visits. Each day begins at 6 am in the selected city. Both editions count once together. Signing out clears the count.
- **Daily card** previews the seven January dates on 25–31 December. An item can appear in both weeks. The card opens only by choice.
- **Corrections** can reach Today, saved readings and earlier editions by stable ID. A withdrawn thought also hides its reflection. Private notes stay available without the withdrawn text. Offline devices can take longer to receive updates.
- **Reports** cover thoughts, reflections, stories and evening readings, including their explanations. A reason replaces free text. Reporting works independently of optional analytics. [Policy version 2](docs/live-android.md#policy-and-measurement-review) explains the separate 30-day duplicate check.
- Update in place from build 11 or 12 to preserve writing. Verify the compatible Firebase backend, website and public library before rollout. The 6 am and 6 pm schedule is unchanged.

## Android 0.6.0 · build 12 testing candidate

[Track internal and closed testing separately](https://github.com/theharithsa/statify-mobile-android/issues/40). Update in place from build 11. Private writing stays on this device.

### Agree before sign-in and choose analytics separately

[Issue #36](https://github.com/theharithsa/statify-mobile-android/issues/36). Version 1 of the policy appears before Google sign-in, including on upgrade. A returning reader can decline and choose a confirmed exit. Private writing stays locked if credentials expire. After sign-in both analytics buttons are equal and nothing is selected. Settings ends with Policy notes. A Yes enables the three reader opens and a count of distinct days for 1–7 January 2027 in configured builds. No leaves the reader unchanged.

### Morning and evening readings

[Issue #35](https://github.com/theharithsa/statify-mobile-android/issues/35). One closed Daily card follows the edition. Seven morning summaries and eleven sourced evening lines are packaged for review. Nine traditions take turns. The opening follows the card’s bounds, then reveals each stroke, source and paragraph. The new butterfly uses the existing visibility-aware animation clock.

### Open a reflection

[Issue #34](https://github.com/theharithsa/statify-mobile-android/issues/34). Tap a thought with a reviewed companion to read it offline. The butterfly and the same line of type travel together. Back reverses the transition. Write about it opens the private editor. Let it go clears the editor immediately and the remaining letters drift away. Only life-004 has a checked reflection. A missing companion or a sensitive edition stays still.

The current template version and migration history are recorded in [docs/template-changelog.md](docs/template-changelog.md). Generated applications may use this root file for their own releases; keep template provenance separate.

### [One good thing](https://github.com/theharithsa/statify-mobile-android/issues/32)

After two days with a pause, choose whether to see one daily item. Change that choice in Settings. Save an item for offline reading or share its image with the original source and AI credit. Letting go keeps the rest of the visit quiet.

The bundled library includes 50 additional reviewed Love and Emotions thoughts. The Android copy matches the approved file at backend revision `3adbe9d`. Reminder times remain unchanged.

## Android 0.5.0 · build 11 for internal testing

The reader retains the Firebase timeout fix from build 10. It also prevents repeated thoughts after travel and stale responses at the evening change. Back asks before discarding edits. A failed save leaves your words on screen. The city and sharing controls accommodate larger type.

A morning or evening thought now has space for private writing. Keep it on this device or let it go. You can also join the anonymous count for your edition. The count stays hidden until three people join. **Talk to someone** is available even when the app is offline.

Choose thought categories in place of the earlier topic list. This candidate removes the article view, weather, manual refresh and activity learning. Previous private lines remain editable. You can still remove preferences learned in older builds.

Readers now get their own order of thoughts. One in three editions looks for a new thought in a selected category first. Categories with no active thoughts stay hidden. If you open Statify offline, reconnecting keeps that thought in place until the next edition.

**Let it go** records a pause without marking writing as kept. A failed **I’m here** tap needs a fresh tap in the current edition. Signing out clears reminders, temporary share images, local history, writing and saved thoughts before the next sign-in.

## Android 0.4.2 · internal testing · build 10

On 25 December 2026, [Android 0.4.2 (10)](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2) replaced 0.4.1 (9) on the internal track. The update preserves each of the 13 Firebase service addresses when setting the timeout. It includes the retirement of eleven noon-only thoughts.

## Android 0.4.1 · internal testing · build 9

Statify API calls, privacy, account deletion guidance and contact links move to [statify.today](https://statify.today/). Google sign-in, app verification and push delivery still use Google services. Links to original articles still open the publisher's site.

## Android 0.4.0 candidate · build 8

Morning and evening editions start at 6 am and 6 pm in the selected city. The evening edition crosses midnight. Today opens with a reviewed thought even when no story is available. With reminders on, an ordinary thought can appear on the lock screen. A sensitive edition uses a neutral alert.

Bookmark a thought, rate an ordinary edition or write a private line. Find bookmarks and entries with a line under **Profile → Saved thoughts**. New cloud history is optional and independent of activity learning. **Privacy & history** has separate controls for device saves, cached editions and synced history. Your written words stay on the phone and are erased on sign-out.

## Android 0.3.4 candidate · build 7

Tap a headline to see the publisher, publication time and a short, selectable summary. The original article opens only when you tap the publisher link. Statify reuses the same verified summary across readers. With **Remember editions** enabled, the summary remains available offline until the edition expires.

## Android 0.3.3 candidate · build 6

Tap a headline on Today or in History to read a short, factual lead followed by a complete original article in Statify. The reader shows the publisher, publication time, AI disclosure and edition thought. The story opens entirely inside the app. If an older edition lacks a verified article, you can retry while the thought stays visible.

The header shrinks as you scroll and expands at the top. Profile and Settings stay in reach on Today, and Back stays visible while reading. Returning from the reader restores your place.

## Android 0.3.2 candidate · build 5

When local news is unavailable, the story card, article and history can show the nearest covered city and its approximate distance. Your selected city still sets the weather and edition times. Original publisher credits and the thought remain visible.

## Android 0.3.1 candidate · build 4

Today shows a time-appropriate thought while news loads, when there is no verified story and when the service is unreachable. The app accepts standalone reflections, keeps valid stories during temporary outages and discards expired or mismatched copies. You can retry news without losing the thought.

## Android 0.3.0 candidate

The Play package is `com.theharithsa.statify`. An explicit Play build verifies the Firebase client and web OAuth configuration before bundling.

Google sign-in, city detection and search, multiple local sources, optional personal ranking in Firestore, in-app reporting, reminders, account recovery and deletion. A working build requires client configuration and a verified installation.

## Android 0.2 design preview

C3 butterfly branding, animated splash, device sign-in, guest mode, 14-interest cloud, native article pages, seven-day local history and PNG sharing in three formats. Added Plus Jakarta Sans, new moving contours and dedicated settings. All articles are fictional. No cloud deployment.

## Statify prototype

Added native monochrome editions, motion, device-only feedback, Firebase scheduling pilot and delivery plan.

## Bengaluru live pilot

Added opt-in Firebase Authentication, App Check, synced interests and writing style, current news with attributed weather, expiry-aware history, anonymous account controls and private FCM reminders. Public checkouts retain the sample experience without any cloud configuration.
