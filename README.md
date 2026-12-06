# unreel

An open-source Android app that tapers your reel and feed usage down to zero over about 40 days. It has no internet permission: everything stays on your phone.

See [docs/SPEC.md](docs/SPEC.md) for the product plan.

## Status

- Instagram reel counter, per-app screen time and a 14-day history.
- 3-day baseline, then a daily reel budget that tapers to zero by day 30. Reels are blocked once the budget is used.
- Protection: Unreel's app info, Accessibility page and uninstall dialogs are blocked. Removal unlocks 24 hours after you request it in the app. `make uninstall` from a computer always works.

## Build and install

Requires JDK 17 and the Android SDK.

```
make install   # build and install on the connected phone
make run       # install and open the app
make test      # run unit tests
make logs      # stream the app's logs
make uninstall
```

Then open Unreel, enable it under Accessibility and allow usage access.

## Fixing reel detection

Instagram changes its screen structure often. Detection rules live in `app/src/main/assets/rules/`. If reels stop being counted, open **Detection inspector** in the app, turn on recording, scroll a few reels, and add the view ID of the pager to the rules file.

## License

GPL-3.0. See [LICENSE](LICENSE).
