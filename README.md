# Statify

One local story and one short reflection, four times a day. An Android prototype with matching black and white themes, a moving line drawing and private feedback.

[Design PDF](output/pdf/Statify.pdf) · [Android walkthrough](output/Statify.mp4) · [Backend and product plan](docs/statify.md) · [Public board](https://github.com/users/theharithsa/projects/10)

### Try the prototype

Install the Android debug build on an emulator. Open the sliders at the top right to switch appearance or preview Morning. Tap the heart and preview Noon. Culture wins the next pick. Use Profile to pause learning or clear votes. The sensitive preview removes feedback and sharing. All city, weather and news examples are fictional fixtures. The notification test is local. No location, account, remote push or model key is required.

### Build and verify

Use Android Studio with JDK 17+, platform 37.0 and build tools 36.0.0. Connect a disposable Android emulator. Use Node 22 for the Firebase pilot.

```sh
./gradlew installDebug
./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest
npm ci --prefix functions
npm test --prefix functions
PYTHON=python3.12 sh scripts/check.sh
```

Firebase deployment is pending. Client Firestore access is closed. Never deploy the prototype rules over an existing project. See [the plan](docs/statify.md) for staging gates.

Based on [App Launchpad v1.20.0](https://github.com/theharithsa/app-launchpad-template/tree/ca35d3a7728cf3b42d1317639dc1c9efc7b8f6d7). [Setup tracking](https://github.com/theharithsa/Statify/issues/2).

Template version: **1.20.0**
