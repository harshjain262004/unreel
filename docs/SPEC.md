# Unreel: Product Spec (v1)

An open-source Android app that tapers short-video and feed usage down to zero reels and a small daily feed budget over about 40 days, without being trivially bypassable on impulse.

## Goals

- Count every reel watched, accurately, per day.
- Taper the daily reel budget from the user's real baseline to zero by about day 30.
- Then taper Instagram and Reddit time to 10 min/day by about day 40.
- Keep total feed time around 40-45 min/day after that.
- Make loosening any rule slow, and making rules stricter instant.

## Non-goals (v1)

- iOS, Play Store distribution, cloud sync, accounts.
- Accountability partners or social features.
- Hardcore mode (Device Owner, uninstall blocking).
- Monetization. This is a free, open-source project.

## Phases

| Phase | Days | Behavior |
|---|---|---|
| Baseline | 1-3 | Count only, no limits. Day 1 (the install day) is a partial warm-up; the baseline is the average of days 2 and 3. |
| Reel taper | 4-30 | Daily short-video budget follows the taper curve. When it hits zero for the day, short video is blocked until reset. DMs keep working. |
| Reels off | 30+ | Short-video surfaces blocked permanently. Reels shared in DMs get an allowance of 5/day. |
| Time taper | 30-40 | Instagram and Reddit time budgets taper linearly from baseline to 10 min/day each. |
| Maintenance | 40+ | Total feed-app time budget of 45 min/day (configurable down to 40). |

"Day" resets at 4:00 AM local time (configurable) so late-night scrolling counts toward the right day.

## Budget rules

**Short-video budget** is shared across all short-video surfaces:
- Instagram: Reels tab, reels in Explore, reels in home feed, reels opened from DMs.
- YouTube: Shorts.
- LinkedIn: video feed.

Long-form YouTube, LinkedIn posts and Instagram DMs/stories are not counted against it.

**Taper curve** (percentage based, so steps shrink near zero):

```
budget(day) = round(baseline * r^(day - 3)),  r = (3 / baseline)^(1 / 26)
budget(30)  = 0
```

Example with a baseline of 200: day 4 = 170, day 10 = 65, day 20 = 13, day 29 = 3, day 30 = 0.

**Over-budget hold:** if the budget was exceeded or a block was bypassed on a day, the next day keeps the same budget instead of dropping. The whole schedule shifts by one day. Progress is never reset.

**Reddit** is time based only: baseline minutes, held flat until day 30, then tapered to 10 min/day by day 40.

**Total phone time** is tracked and shown, never enforced. Only the feed-app list (Instagram, Reddit, YouTube, LinkedIn, plus user-added apps) counts toward the maintenance budget.

## Blocking

- Blocking is immediate. No "are you sure" screen, no emergency reels.
- Blocking is surface level where possible: when the reel budget is spent, opening a reel sends the user back out of it and shows the block screen, while DMs and the rest of the app keep working.
- When an app's time budget is spent, the whole app is blocked.
- Block screen shows: today's count, budget, reset time, current streak, and a button to open a user-chosen "better" app.

## Escape defenses (soft, v1)

| Escape | Defense |
|---|---|
| Raising a budget or disabling a rule | Applied 24 hours after the request. Tightening is instant. |
| Disabling the Accessibility service | The service detects its own Settings page and the app's info page and returns to home. |
| Browser access | instagram.com, reddit.com and youtube.com/shorts blocked in common browsers via the Accessibility service. |
| Uninstall | Blocked on the phone: app info, accessibility page and uninstall dialogs are intercepted. The only way out is a computer (`make uninstall` / `adb uninstall`). No in-app removal request. |
| Early unlock | Optional NFC sticker pairing. Tapping the paired tag is the only way to unlock early. |

Nothing in v1 can trap the user: `adb uninstall` from a computer always works.

## Screens

1. **Onboarding:** explain the plan, grant permissions, pick feed apps and a "better" app, optional NFC pairing.
2. **Today:** reels watched vs budget, time per app vs budget, phase and day number.
3. **History:** daily reels and minutes chart, streak, worst hours of the day.
4. **Rules:** budgets and schedule, with pending changes and their countdowns.
5. **Block screen** (overlay).

## Technical approach

- Native Kotlin, Jetpack Compose, Room. Min SDK 26.
- **AccessibilityService** for reel detection, surface blocking, Settings interception and browser URL blocking.
- **UsageStatsManager** for per-app time.
- **Detection rules as data:** per-app JSON (view IDs, class names, scroll patterns) so contributors can fix breakage after app updates without touching core code.
- **No INTERNET permission.** All data stays on the device, verifiable from the manifest.
- Distribution via GitHub releases and F-Droid.

Permissions: Accessibility, Usage access, Display over other apps, Notifications, NFC (optional). Prompt for battery optimization exemption so aggressive OEMs do not kill the service.

## Milestones

1. **Counter:** Instagram reel detection, local storage, Today and History screens. Run it on real usage to validate accuracy.
2. **Budgets and blocking:** daily reel budget, immediate block screen, time budgets.
3. **Phases:** baseline, taper curve, over-budget hold, Reels-off and time-taper phases.
4. **Defenses:** 24h cooldown on loosening, Settings interception, NFC unlock.
5. **Coverage:** YouTube Shorts, LinkedIn video, Reddit time, browser blocking.

## Risks

- Instagram and YouTube UI updates break detection. Mitigation: detection rules as data, a debug screen that logs what the service sees.
- OEM battery managers kill the Accessibility service. Mitigation: battery exemption prompt, foreground notification, alert when the service was down.
- Accessibility services cost some battery. Mitigation: only listen to events from the watched packages.
