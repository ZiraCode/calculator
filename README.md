<div align="center">

<img src="docs/logo.png" width="112" alt="Scientific Calculator icon">

# Scientific Calculator

**A simple, free and private scientific calculator for Android.**<br>
No ads. No tracking. Not even Internet permission.

[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](#tech-stack)
[![No permissions](https://img.shields.io/badge/permissions-none-0F7B5F)](#privacy)
[![No ads](https://img.shields.io/badge/ads-none-0F7B5F)](#what-it-does-not-do)
[![Languages](https://img.shields.io/badge/languages-7-0F7B5F)](#languages)
[![License: MIT](https://img.shields.io/badge/license-MIT-0F7B5F)](LICENSE)
[![100% AI-written code](https://img.shields.io/badge/code-100%25%20AI--written-8A5CF6?logo=anthropic&logoColor=white)](#development)

**English** · [Español](README.es.md)

</div>

---

<table>
  <tr>
    <td align="center"><img src="docs/screenshot-basic.png" width="200" alt="Basic layout with a calculation and its result"><br><sub><b>Basic</b></sub></td>
    <td align="center"><img src="docs/screenshot-scientific.png" width="200" alt="Scientific layout with the functions panel"><br><sub><b>Scientific</b></sub></td>
    <td align="center"><img src="docs/screenshot-history.png" width="200" alt="History grouped by day"><br><sub><b>History</b></sub></td>
    <td align="center"><img src="docs/screenshot-settings.png" width="200" alt="Settings screen"><br><sub><b>Settings</b></sub></td>
  </tr>
</table>

## Why Scientific Calculator

A calculator should calculate. Many calculator apps show ads, ask for network
access or collect usage data. This one does the maths and nothing else:

- 🔒 **Private by design** — the app asks for **no permissions at all**, so nothing can leave your phone.
- 🪶 **Light** — no libraries for the maths: the calculation engine is written from scratch. Runs on Android 7.0 (2016) and modest or older phones.
- 🎓 **Made for students** — from primary school to university, with a basic and a scientific layout.
- 🌍 **Open source** — MIT licensed, the whole code is here.

## What it does

- **Two layouts**, chosen at the top of the screen and remembered between sessions:
  - **Basic**: numbers, + − × ÷, %, parentheses, delete and equals.
  - **Scientific**: the basic keypad plus a 5×5 panel with trigonometry, logarithms, powers and roots, factorial, combinations and permutations, constants, memory and fractions.
- **Live result** while you type, and an editable expression: tap anywhere to move the cursor and fix a mistake.
- **2nd** and **hyp** keys for inverse and hyperbolic functions, and **DEG/RAD** angle units.
- **Memory** (MC, MR, M+, M−), **Ans** (previous answer) and **S⇔D** to switch a result between decimal and fraction.
- **History** of the last 100 calculations, grouped by day: tap one to reuse it, long press to copy.
- **Settings**: result format (automatic, 2, 4 or 6 decimals, scientific notation), decimal separator, thousands separator, key vibration and history options.
- Phone-style percentages (`200 + 10%` = 220), implicit multiplication (`2π`, `3(4+1)`) and clear errors (syntax, math, overflow).
- Light and dark theme that follow your phone, portrait only.

## What it does NOT do

- ❌ No ads, in-app purchases or "rate this app" prompts
- ❌ No permissions (not even Internet or vibration)
- ❌ No data collection, analytics or telemetry
- ❌ No cloud backup of your history (it may contain personal calculations)

## Privacy

Without permissions and without data collection, everything happens on your
phone. The history, the memory and your settings stay in the app's local
storage.

Read the full [privacy policy](https://ziracode.github.io/calculator/privacy.html).

## Requirements

Android **7.0 (API 24)** or later.

## Languages

The app follows your phone's language automatically:

**English** (default) · **Español** · **Deutsch** · **Français** · **Italiano** · **日本語** · **中文**

On Android 13 or later you can pick a different language just for this app in
the system settings.

## Download

Coming soon to Google Play. In the meantime you can build it from source.

## Build

You need **JDK 17** and the **Android SDK (platform 36)** — Android Studio
includes both.

```bash
git clone https://github.com/ziracode/calculator.git
cd calculator

./gradlew assembleDebug        # macOS / Linux
gradlew.bat assembleDebug      # Windows
```

The debug APK ends up in `app/build/outputs/apk/debug/app-debug.apk`.
Install it on a connected phone with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Run the unit tests (the calculation engine) with `./gradlew test`.

<details>
<summary>Signed release build</summary>

`./gradlew bundleRelease` builds the Play bundle with R8 and resource
shrinking. The signing data is read from environment variables
(`CALCULADORA_STORE_FILE`, `CALCULADORA_STORE_PASSWORD`, `CALCULADORA_KEY_ALIAS`,
`CALCULADORA_KEY_PASSWORD`) or, if missing, from a `keystore.properties` file in
the project root (ignored by git). Without them the release is built unsigned.

</details>

## Tech stack

| | |
|---|---|
| Language | Kotlin 2.2 |
| UI | Android Views + ViewBinding, Material 3 (DayNight) |
| Maths | Own engine in pure Kotlin (tokenizer, parser, evaluator, formatter), tested on the JVM |
| Target | minSdk 24 · targetSdk 36 · Java 17 |

No Jetpack Compose, no expression libraries and no extra dependencies: the
classic View toolkit keeps the app small and fast on older devices.

## Development

Scientific Calculator was built by a small human–AI team:

| Role | Who |
|---|---|
| Project lead | [Ziracode](https://ziracode.github.io) |
| Senior developer | **Claude Sonnet 5.5** (Anthropic) |

Ziracode and Claude Sonnet 5.5 planned the project together, and **100% of the
code was written by Claude Sonnet 5.5**.

## License

Released under the [MIT License](LICENSE).

---

<div align="center">
<sub>Made by <a href="https://ziracode.github.io">Ziracode</a></sub>
</div>
