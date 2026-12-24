# Changelog

The current template version and migration history are recorded in [docs/template-changelog.md](docs/template-changelog.md). Generated applications may use this root file for their own releases; keep template provenance separate.

## Android 0.5.0 review candidate · build 11

Fixed a Firebase request failure, repeated thoughts after travel and stale responses at the evening change. Back asks before discarding edits. A failed save leaves your words on screen. The city and sharing controls accommodate larger type.

A morning or evening thought now has space for private writing. Keep it on this device or let it go. You can also join the anonymous count for your edition. The count stays hidden until three people join. **Talk to someone** is available even when the app is offline.

Choose thought categories in place of the earlier topic list. This candidate removes the article view, weather, manual refresh and activity learning. Previous private lines remain editable. You can still remove preferences learned in older builds.

Readers now get their own order of thoughts. One in three editions looks for a new thought in a selected category first. Categories with no active thoughts stay hidden. If you open Statify offline, reconnecting keeps that thought in place until the next edition.

**Let it go** records a pause without marking writing as kept. A failed **I’m here** tap needs a fresh tap in the current edition. Signing out clears reminders, temporary share images, local history, writing and saved thoughts before the next sign-in.

### Usage analytics · review draft

Readers who skip sign-in on upgrade can turn analytics off on Today. The app drops offline measurements and rejects callbacks from a previous connection. Release is on hold while we verify how the SDKs handle previously accepted events.

[Issue #26](https://github.com/theharithsa/statify-mobile-android/issues/26) adds basic usage and performance measurement to configured releases. Turn it off at sign-in or in **Settings → Privacy & history**. This preference survives signing out. Analytics excludes private writing, support actions, presence, reactions, report details and category choices. See the [measurement and disclosure guide](docs/live-android.md#usage-analytics) before rollout.

## Android 0.4.1 candidate · build 9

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
