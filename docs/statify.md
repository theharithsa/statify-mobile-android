# Statify experience and implementation plan

## Saved across devices · build 23

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · [Reader guide](live-android.md#build-23) · [Verification](testing.md#build-23-checks)

Notice 6 covers previously saved items and new saves. Preserve prior stops. The account check runs before initial setup. A random installation UUID per account scopes the four-device registry. Keep this handle out of telemetry. Cloud history and usage collection stay separate.

Public bookmarks use the saved grant. Kept writing uses its own end-to-end encrypted snapshot. The first phone generates the key locally only after checking for an existing copy or deletion marker. Another phone imports that key privately. The backend receives ciphertext and revision metadata. A sealed baseline supports merging independent edits and recognizing conflicts. Let it go stays out of the snapshot.

The image share uses the C3 butterfly and the reader palette. Settings groups day, appearance, data and app information. Public interactions use the fixed action names in `Usage.Action`. Each accepted action emits a custom user action and `com.statify.mobile.action` with action name, platform and build only. Never add reader input, content IDs, contact fields, installation handles or sync events. Screen recording stays off.

## Daily reading and optional bookmark sync · build 22

[Issue #60](https://github.com/theharithsa/statify-mobile-android/issues/60) keeps one thought in Today. **Settings → Check for updates** refreshes the checked edition, source notes and any reviewed additions. Readers can revisit their own saves from the timeline or calendar. The app has no catalog of future readings. The bundled library is version 6 with 160 sourced explanations in revision 3. Incoming weekly additions have an independent revision and must extend the prior set. Receiving updates does not activate any publishing schedule.

[Sync saved readings](live-android.md#sync-saved-readings) requires agreement 5 and a separate confirmation on each phone. `SavedShelf` maps a locally saved thought to its public ID and original edition. A restored reference cannot prove that an edition was issued. `SavedBookmark` accepts only public identities, dates, slots, a display restriction and the save or remove choice. `SavedSync` sends batches of at most 100 through the authenticated `pauseHistory` callable with an independent grant. Selecting a sacred text can reveal beliefs. Keep the choice visible and keep reading IDs out of analytics.

Only explicit saves enter the migration. Keep notes, their first save times and private backup keys out of it. Preserve undated cards and validated public story copies. Apply incoming removals only to previously synced bookmarks. A revoked grant cancels the queue and preserves local copies. Existing Cloud history and encrypted writing backup retain their own settings and deletion controls.

## Home screen widgets · build 18

[Issue #52](https://github.com/theharithsa/statify-mobile-android/issues/52) extends Today through four optional, resizable [home screen widgets](live-android.md#pin-a-widget). The two larger widgets show a reviewed thought or distinct local visit days. Two small shortcuts open the current writing editor or daily reading. Keep in-app and launcher pinning available independently. Android controls placement. Use the system theme and preserve a legible static butterfly and the warm accent.

The app remains the authority for account checks, public reading updates, access to private writing and visit recording. Widget taps request a destination only. A widget must never submit a vote, alter a draft or mark a visit in the background.

## Reading and writing · build 17

Library version 4 pairs each of the 160 active thoughts with its own reviewed explanation. All 59 earlier pairs are unchanged. The 101 additions passed a separate editorial review. Sensitive editions and withdrawn reflections still omit the explanation.

[Issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) keeps the original butterfly and text on screen as a reflection opens. `ReadingLayer` moves the line into a smaller heading, lowers the horizon and brings in the paragraphs. On a short screen the heading scrolls with the reading. Back reverses the movement. `ReaderSky` draws the same light behind the status bar and reader. Touch targets stay inside the safe area.

Profile contains the Google picture or a local fallback, account details, Saved, city and preferences. Keep sharing, saving and feedback in the reader. [Choosing a city](live-android.md#choose-your-city) uses local distance to identify a public directory entry. The reader confirms the first choice. During travel, automatic mode follows clear matches and leaves an uncertain move for review.

[Writing](live-android.md#read-your-writing) is a separate filter in both Saved views. Each kept note remains attached to the original thought. Group notes by first local save time under **Writing** and **All**. Under **Thoughts**, retain the edition date. A bookmark for a different date remains reachable there and in **All**. Fall back to the edition date on older records. Resolve bookmark refreshes independently of private words. Never copy them into the list, a share card or cloud history.

## Saved and the butterfly · build 16

[Issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48) carries the butterfly from the home reference into the logo and adaptive launcher icon. Morning and evening keep the same proportions and centred actions. The thought and its hint both open the full reading page. Keep Share visible for eligible thoughts. Each half below the horizon is tappable, including the space around its illustration. With no reading, centre Write across the full row.

[Profile → Saved](live-android.md#find-a-saved-reading) combines Timeline and Calendar with four filters. **Thoughts** includes kept writing and bookmarks by edition date. **Good things** and **Wisdom** use the city date at save time. **All** combines those records. In both views, **Earlier saves** keeps undated stories reachable without assigning them a publication date or a guessed date.

Keep bookmarks for daily readings local to the signed-in reader. Resolve each saved wisdom ID against the current library before display. A correction replaces the wording and a hold hides the reading. Never use a save to infer a tradition or change the evening rotation. See the [upgrade plan](release-plan.md#build-16-rollout).

## Thought pages · build 15

[Issue #46](https://github.com/theharithsa/statify-mobile-android/issues/46) keeps the home layout and gives [both kinds of thought](live-android.md#open-and-share-a-thought) a full page. Today shows **Stay with this thought** only when the current ID and words match an available reviewed reflection and the edition allows it. Otherwise, **Open thought** leads to the line alone. Withdrawing the reflection keeps its thought readable. Withdrawing the thought hides both.

The line and its hint open the same page. Both pages share a fixed action area with **Write about it**. Today also offers a labelled **Share** control for eligible lines. Opening a plain thought adds no reflection event. The [build 15 plan](release-plan.md#build-15-rollout) retains agreement 3, library 3 and the existing privacy controls.

## Home and readings · build 14

[Today](live-android.md#shared-edition-total) opens on one thought. The butterfly gains a line per visited day through 34 and turns one line gold each day through 68. The current line draws on the first visit of a day. A moving horizon separates the thought from two large actions. The first opens a story or evening reading. The second opens private writing. Support stays within reach. The layout scrolls on smaller screens.

The [build 14 plan](release-plan.md#build-14-rollout) replaces the older manual participation flow. Agreement 3 is required before counting an online opening. There is no screen recording in this version. The sections below describe earlier candidates.

## Agree before sign-in and choose analytics separately · review candidate

Version 1 of the policy appears before Google sign-in, including on upgrade. A returning reader can decline and choose a confirmed exit. Private writing stays locked if credentials expire. After sign-in both analytics buttons are equal and nothing is selected. Settings ends with Policy notes. A Yes enables the three reader opens and a count of distinct days for 1–7 January 2027 in configured builds. No leaves the reader unchanged.

## Morning and evening readings · review candidate

One closed Daily card follows the edition. Seven morning summaries and eleven sourced evening lines are packaged for review. Nine traditions take turns. The opening follows the card’s bounds, then reveals each stroke, source and paragraph. The new butterfly uses the existing visibility-aware animation clock.

## Open a reflection · review candidate

Tap a thought with a reviewed companion to read it offline. The butterfly and the same line of type travel together. Back reverses the transition. Write about it opens the private editor. Let it go clears the editor immediately and the remaining letters drift away. Only life-004 has a checked reflection. A missing companion or a sensitive edition stays still.

## Android 0.5 review candidate

The [two editions](live-android.md#morning-and-evening) remain at 6 am and 6 pm in the selected city. Today opens on a single thought under the moving contours, with writing and an optional shared pause beneath it. The top bar contracts from 68 dp to 48 dp. The history ribbon and share artwork keep the C3 identity, monochrome palette, Plus Jakarta Sans and reduced-motion controls.

[Writing](live-android.md#bookmarks-lines-and-cloud-history) is always optional. A kept paragraph can be opened later in Saved thoughts. Letting it go records a pause without a draft. A [support link](live-android.md#talk-to-someone) remains in reach at the foot of Today, writing and Profile, regardless of what someone types.

The city provides a clock. The [category choices](live-android.md#read-an-edition) guide the rotation. A warm unprompted thought is the default. The app no longer requests article details or sends learning events. The website and backend are separate releases.

## One good thing

A closed card sits below the thought. The selected city sets the clock. From 6 am it opens a short good story. From 6 pm until 6 am it opens the evening passage. Both are optional. **Settings → Daily card** hides both and stops the separate morning download. The shared library can still update. **Let it go** hides the card through the rest of that visit. A missing or sensitive item leaves no placeholder. Reminders contain neither card.

Open **One good thing** for the morning story. The share image names the source and credits the AI summary. Open **One wise line** for the passage, named edition, translator and explanation. The source link leads to the original.

In build 16, either reading can be saved and reopened from **Profile → Saved**. Earlier builds list saved stories under **Profile → Saved thoughts → Good things**. To flag a mistake, select a reason in the [in-app reporting flow](live-android.md#online-readings-and-reports).

## Android 0.2 design review archive

The app opens with the C3 butterfly above a ripple. Its silhouette is shared by the launcher, splash, header and exported PNGs. Plus Jakarta Sans in two locally bundled weights keeps headings and article paragraphs distinct. Native pages use 24 dp margins, a pure black or white reading surface and outline controls. The current edition occupies at least one viewport. Its moving contours morph over 8.8 seconds. Scroll down to a grey archive with an open ribbon that moves over 10.5 seconds. Both graphics pause when hidden or unfocused. Respect the Android animation setting and the in-app artwork switch.

Use Android device credentials to enter a device profile or continue with a separate guest profile. The selected profile persists until sign-out. This is a design prototype with app-private preferences. It is not a secure vault or a remote account. The two onboarding steps collect interests and introduce the four local windows. The name is optional. The version 0.1 guest preferences retain existing topic counters and import a previous single-topic choice.

Each of 14 interests has at least four offline stories. Sensitive scenarios have a dedicated set. All sample headlines, two-paragraph articles, weather and matching thoughts are for demonstration. Tap the current or archived headline to read the full native text. Only one current article is visible. Each day has midnight, 6 am, noon and 6 pm slots. History retains the latest 28 previous windows opened with history enabled. Three illustrative previous windows fill gaps until history is cleared. The archive stores slot and topic identifiers for fixed sample data. Production must retain versioned immutable edition IDs.

A heart or minus updates a local, per-topic Beta estimate with a uniform prior. Its mean is (positive + 1) / (all votes + 2). One vote is allowed per local date and slot. The highest mean among selected topics wins, with ties rotated by date and slot. Changes apply to later windows. Skips and sensitive events do not supply a learning signal. Before rollout, bound feedback retention, add exploration within selected interests and compare against a non-personalized baseline. Never infer emotional state. [ML Kit custom models](https://developers.google.com/ml-kit/custom-models) target image labelling and object detection.

The card editor offers aspect ratios 9:16, 4:5 and 1:1. It sends an image/png URI with temporary read permission to a user-selected Android share target. Each PNG contains the thought, artwork and Statify identity. No profile, location, news or weather is included. Save writes to Pictures/Statify through MediaStore on API 29+ or opens the Android file picker on API 26–28. Shared images older than a day are pruned from the app cache on subsequent shares. Social platforms decide how to import an image. Save and import manually where direct sharing is unsupported.

## Connected Android pilot

[Android integration](live-android.md) covers the current sign-in flow, availability and verification. No deployment runs from this repository. The public sample Functions below are historical design fixtures.

## Original backend proposal

The original plan below predates the separate backend. Refer to the connected Android pilot above for current behaviour.

## Phase 1 — private staging

Create a dedicated Firebase staging environment after project, region and cost approval. Add Firebase Auth, App Check and authenticated callable functions for registerDevice, updatePreferences, currentEdition and deleteAccount. Bind installation tokens to the authenticated account. Rotate on token refresh and remove invalid registrations. Enforce per-user reads and server-only writes in emulator tests before connecting Android. Keep the existing deny-all client rules for the callable design.

Offer manual city entry first. Resolve optional foreground approximate coordinates against a city list on device, discard coordinates and confirm the result. Send city ID and IANA zone on changes. No background tracking. Keep feedback on device and sync only an opted-in topic focus. Update after travel, expire stale city consent and allow a reset that also clears cloud state. Proposed retention is 24 hours for editions and seven days for delivery outcomes, with deletion on request. Never log device tokens, raw location, free text or private preferences.

## Phase 2 — gather and verify

Cache by city and local window, fetching current weather using city centroids and recent headlines from allowlisted local publishers. Include civic bulletins alongside topic feeds to detect nearby incidents. Evaluate [Open-Meteo pricing](https://open-meteo.com/en/pricing) and attribution for weather. [NewsAPI](https://newsapi.org/pricing) is a development candidate. Its developer tier does not cover production. Test coverage in the selected city, languages and time zone before buying. Confirm publisher display rights separately. Keep URL, source name, publication timestamp and permitted title. Require HTTPS, canonicalise URLs, deduplicate events, enforce locality and exclude future or day-old items. Strip markup and ignore embedded instructions. If no verified story exists, skip the push. Label cached editions with time and show an unavailable state after expiry. Omit missing weather.

Run [Gemini Decisions](https://ai.google.dev/gemini-api/docs/decisions) on sanitized public candidate text for topic, local relevance and sensitivity. Decisions provides typed judgments and confidence. Assess area and article independently. Calibrate thresholds on a reviewed local-language set before enabling automation. Any credible tragedy, violence or disaster signal overrides ordinary tone. Hold uncertain cases for review. Use a reviewed gentle line for sensitive events, suppress feedback and sharing, and never force optimism, diagnose, assign blame or issue emergency instructions.

For ordinary stories, generate one original thought from an approved topic, time band and weather category using a swappable Gemini or OpenAI writer. No user identifiers, precise coordinates or quotes attributed to famous people. Validate length, language, unsupported claims and recent repetition. Use a rotating approved fallback if generation fails. Bind only the selected provider key via [Firebase Secret Manager](https://firebase.google.com/docs/functions/config-env). Set provider budgets, timeouts and per-city limits. Keep generation disabled until evaluation and consent checks pass.

## Phase 3 — delivery contract

The included Node function is an isolated server pilot. Provision synthetic subscriptions/{uid} with enabled, city, zone, optional focus and token. A reviewed pools/{city}-{YYYY-MM-DD-period} contains context (ordinary or sensitive), weather and items with approved, publisher, url, headline, topic, tone, publishedMs and reviewedThought. There is no automated ingestion yet. The pilot picks the first matching reviewed story. Production adds source validation, diversity, expiry and a history check before selection.

[Scheduled Functions](https://firebase.google.com/docs/functions/schedule-functions) run every 15 minutes. Calculate midnight, 06, 12 and 18 in local wall time. Four windows survive daylight saving changes, although elapsed hours vary. In the first 30 minutes, transactionally create subscriptions/{uid}/editions/{date-period} with headline, publisher, url, publishedMs, weather, thought, gentle, createdAt and push state. Duplicate runs see the existing claim. A crash after claim can lose a push. Use an outbox, bounded retry for definitive failures, and a per-device edition key before scaling beyond 50 test users. Add quiet hours, time-zone travel protection and a rolling four-send cap. Normal target is four daily sends with consent. Delivery timing depends on the OS and connectivity.

Send a generic FCM reminder with an opaque slot key, one collapse key and [one-hour TTL](https://firebase.google.com/docs/cloud-messaging/customize-messages/setting-message-lifespan). Open the latest valid edition, cache locally and avoid stale push content. Acceptance by FCM is distinct from receipt. Validate denied permissions, token rotation, airplane mode, delayed opening, duplicate scheduler invocations and two-device accounts on real hardware. Reuse the contract on iOS with APNs registration and native SwiftUI motion settings.

## Launch and rollback

Before production, verify no cross-account access, no repeated slot notifications, accurate attribution, sensitive-case review and deletion. Measure opt-outs, helpful votes, latency, stale inputs and provider cost per active city in aggregate. Disable the schedule first on failure, then the writer. Retain readable cached editions until expiry. No cloud resources, credentials or live monitoring are configured by this change.
