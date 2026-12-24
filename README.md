# Statify

A monochrome Android app for one local story and one thought every six hours.

[Statify website and guides](https://theharithsa.github.io/statify/) · [Design review](output/pdf/Statify.pdf) · [Video walkthrough](output/Statify.mp4) · [Example Story PNG](output/Statify-story.png) · [Logo files](output/brand) · [Project board](https://github.com/users/theharithsa/projects/10)

## Try the design

1. Launch Statify. After the butterfly splash, use your Android device lock or continue as a guest. These are separate local profiles. A guest needs no credentials.
2. Pick any of 14 topics in the cloud, review the four times and tap **See my edition**. Bengaluru weather, articles and thoughts are fictional samples. This build uses no live location or cloud account.
3. Tap the headline for the native reader. Press Back to return. The heart and minus affect future picks. Sensitive stories hide feedback and sharing.
4. Tap the share icon. Choose Story (1080 × 1920), Portrait (1080 × 1350) or Square (1080 × 1080). Use **Invert** to change the image theme. Save a PNG or choose a compatible app from Android’s share sheet. No automatic posting.
5. Scroll down or tap **Earlier editions** for the archive. Use the arrows to move through it one edition at a time. First-run examples are marked Sample.
6. Profile manages your name, interests and local session. Settings includes appearance, movement, notifications, privacy, history and previews of time and tone.

## Run locally

Use JDK 17+, Android SDK platform 37.0 and build tools 36.0.0. Use an isolated emulator for tests because they reset test profiles. Node 22 is for the separate Firebase pilot.

```sh
./gradlew installDebug
./gradlew assembleDebug bundleRelease lintRelease testDebugUnitTest connectedDebugAndroidTest
npm ci --prefix functions
npm test --prefix functions
PYTHON=python3.12 sh scripts/check.sh
```

[Implementation notes](docs/statify.md) separate the Android design preview from the proposed live service. Cloud deployment is pending. Do not apply these deny-all rules to an existing project.

[Plus Jakarta Sans](app/src/main/assets/OFL-PlusJakartaSans.txt) uses the SIL Open Font License. [App Launchpad](https://github.com/theharithsa/app-launchpad-template/tree/ca35d3a7728cf3b42d1317639dc1c9efc7b8f6d7) · [Setup tracking](https://github.com/theharithsa/statify-mobile-android/issues/2)

Template version: **1.20.0**
