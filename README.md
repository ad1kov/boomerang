<p align="center"><img src="docs/icon-512.png" width="128" alt="Boomerang icon"></p>

<h1 align="center">Boomerang</h1>

<p align="center">Throw a thought away. It comes back until you deal with it.</p>

---

Boomerang is a tiny Android app for catching thoughts before they slip away. Open the capture box,
type a few words ("pokemon cards"), hit Enter. 15 minutes later the thought comes back as a
notification. Swipe it away and it returns again, until you tap **✓ Done**.

That's all it does. No projects, tags or due dates, no account, no sync, no internet permission.
Everything stays on your phone.

## Install

Download the APK from the [latest release](https://github.com/kadam-x/boomerang/releases/latest)
and open it on your phone (allow installing from your browser or file manager when asked).
Requires Android 10 or newer.

On first launch, allow notifications. If the app shows a battery optimization banner, tap it so
the system doesn't delay your thoughts.

## Ways to capture

- **Quick Settings tile:** edit your Quick Settings and drag the **Boomerang** tile in.
- **Power button (works on the lock screen):** set Boomerang as the digital assistant in
  **Settings → Apps → Default apps → Digital assistant app**, then set **press and hold the power
  button** to the digital assistant (search Settings for "power button"). A long press now opens the
  capture box, even without unlocking. This replaces Gemini / Google Assistant.
- **Home screen widget:** add the **New thought** widget.

## Using it

- **Time code:** end a thought with `+60` (minutes) or `+2h` to set when it comes back the first
  time, e.g. `call mom +2h`.
- **Return delay:** the **↻ 15 min** button in the list sets how long a thought stays away after
  capture and after each swipe-away (1 minute to 4 hours).
- **List:** tap a thought to check it off or reopen it. Long-press it to edit its text or give it
  its own repeat interval. Under each one you see when it was captured, when it comes back and how
  often it repeats.

## Battery tips

Some phones (OnePlus, Xiaomi, Samsung and others) aggressively stop background apps. If thoughts
come back late or not at all, set Boomerang's battery usage to **Unrestricted** and allow it to
**auto launch** in the app's system settings. [dontkillmyapp.com](https://dontkillmyapp.com) has
per-brand instructions.

## Building

Open the project in Android Studio and press Run, or `./gradlew assembleDebug`. See
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for a step-by-step guide, the manual test checklist and
the technical decisions.

## License

[MIT](LICENSE)
