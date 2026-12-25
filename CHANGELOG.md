# Changelog

The current template version and migration history are recorded in [docs/template-changelog.md](docs/template-changelog.md). Generated applications may use this root file for their own releases; keep template provenance separate.

## Android 0.4.2 · internal testing · build 10

25 December 2026 · [0.4.2 (10)](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2) replaced 0.4.1 (9) on the internal track. The release includes the earlier retirement of eleven noon-only thoughts. Closed testing and production were unchanged.

Fixed a crash that could prevent Statify from loading your profile after Google sign-in. Android keeps the original Statify address when setting a request timeout. The fix applies to all 13 service calls, including editions, history and account actions.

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
