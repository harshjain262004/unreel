# unreel

An open-source Android app that tapers your reel and feed usage down to zero over about 40 days. It has no internet permission: everything stays on your phone.

See [docs/SPEC.md](docs/SPEC.md) for the product plan.

## Status

Milestone 1: an Instagram reel counter, per-app screen time and a 14-day history. No blocking yet.

## Build and install

Requires JDK 17 and the Android SDK.

```
./gradlew installDebug
```

Then open Unreel, enable it under Accessibility and allow usage access.

## Fixing reel detection

Instagram changes its screen structure often. Detection rules live in `app/src/main/assets/rules/`. If reels stop being counted, open **Detection inspector** in the app, turn on recording, scroll a few reels, and add the view ID of the pager to the rules file.

## License

GPL-3.0. See [LICENSE](LICENSE).
