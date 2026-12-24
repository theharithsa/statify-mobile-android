# Statify on Android

## Connect an installation

Google Play uses the application ID `com.theharithsa.statify`. The Java namespace, activity class prefix and instrumentation runner stay under `com.statify.app`. Firebase and share provider authorities follow the installed ID. Use `statifyApplicationId` overrides only for separate development installations.

Supply the matching ignored `app/google-services.json` from Firebase. Use [Google sign-in](https://firebase.google.com/docs/auth/android/google-signin) with the correct package and certificate fingerprints, then re-download the configuration including its web OAuth client. Open Credential Manager from the official Google sign-in button. Authentication and App Check must both succeed. An unconfigured build has no guest or sample account.

Use [debug App Check](https://firebase.google.com/docs/app-check/android/debug-provider) on an isolated debug install. Revoke temporary registrations after testing. For release use [Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider) with the Play signing certificate, the matching Firebase registration and a Play-installed build. Keep configuration, signing files, tokens and device logs out of git.

## Prepare a Play build

Use a clean checkout of the checked commit and the matching Firebase client file. Export `STATIFY_ANDROID_APP_ID` with the Android app ID allowed by the deployed backend to verify the registration match.

```sh
./gradlew -PstatifyPlayRelease=true :app:bundleRelease
```

The guard checks the Play package, Firebase project number and app ID, Android API key presence and web OAuth client format. If supplied, the environment value must match the Firebase app ID. A plain bundleRelease remains available for isolated CI. These checks neither sign the bundle nor exercise Google authentication. Never upload a leftover artifact from an earlier invocation.

Before rollout, verify the Play signing certificate’s SHA-1 registration for Google sign-in, SHA-256 for App Check and the linked Play Integrity project. Test a Play-installed build with a permitted tester. Confirm a real account chooser, an authenticated profile call, an edition request, sign-out and re-entry. Treat a local debug installation, an upload certificate and a Play signing certificate as separate evidence. If verification fails, hold the rollout, correct the registration, and rebuild with a new version code if the previous bundle was uploaded. Keep the registered Play package fixed.

## Read an edition

Choose approximate foreground location or search manually. The city resolver rejects stale fixes, looks up nearby populated places on the phone and sends a city name and country for matching. It discards the coordinates. Confirm the result or correct it manually, particularly near borders. Automatic mode checks again while using the app. A closed app uses the last selected city. No background tracking. The public directory is adapted from [GeoNames cities500](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rebuild the compact name, country, population and centre file with python3 scripts/prepare_city_centres.py cities500.zip and coordinate directory revisions with the backend.

Interests and preferred thought style are optional. The service checks recent local headlines discovered through [GDELT](https://www.gdeltproject.org/) and additional publisher feeds. It credits the original publisher and links out from the native article view. Regional or general local matches are labelled. [Open-Meteo](https://open-meteo.com/) supplies city-centre conditions with rounded temperatures and grouped codes under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) for non-commercial testing. A missing or unsafe story can leave an empty window. Never fill it with a demonstration story. The current generation language is English.

The user can report a story or thought in the app. The first preset reason is stored with the unexpired edition. Optional learning records eligible displays, opens, saves and ratings in Firestore. Distressing content, politics and wellness are excluded. Interests and style influence later choices. Turning learning off clears scores and queues deletion of examples. Shared training and advertising are off. Account deletion requires recent Google verification and removes the Statify account. See [privacy and deletion](https://theharithsa.github.io/statify/docs/privacy.html).

## Verify

Run the Gradle tasks in the README on a disposable emulator. OfflineRunner injects fixtures from the instrumentation package. Verify city lookup, travel, denied permission, Google cancellation, account isolation, native reader, reporting, exports and learning withdrawal. For a simulated foreground fix enable only coarse access on a disposable test device, inject a test location and run CityFixTest#optInDeviceLocation with the expectedCountry instrumentation argument. Reset mock providers between cases and remove them afterwards.

On a separately enrolled installation, verify midnight, 6 am, noon and 6 pm in the city zone. A first foreground request is silent. When a silent edition exists, enable reminders and request one test reminder from Settings. Confirm the actual notification in Android, tap through and compare the edition. The test consumes one of the four rolling daily sends. No story, permission denial, safety holds or the daily limit can suppress a reminder. Check the next natural slots independently. Never run data-reset tests on an installation under observation.
