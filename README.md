# OmniKit for Android

A 100% local, privacy-first native Android utility suite inspired by `jellykit.site`, built with **Kotlin**, **Jetpack Compose**, and **Elastic Material 3 Expressive (`material3:1.5.0-alpha15`)**.

- **Zero `INTERNET` permission** — every image edit, PDF signature, CSV chart export, password, invoice, and media inspection runs strictly on-device.
- **153+ native offline tools across 13 categories**: Images, PDF, Data, Developer, Text, Design, Career, Files, Utilities, Business, Social, Security, and Media.
- **Universal Drop & Android Share Receiver**: Pick any file, paste clipboard text, or share from another Android app to auto-detect type/magic bytes and launch matching tools.
- **CSV Charts & Multi-Format Export**: Plot Bar or Line charts and export with a formatted input data snapshot to **Excel (`.xlsx` with native embedded OOXML charts)**, **PDF**, **PNG**, **SVG**, **standalone HTML**, **CSV**, and **JSON**.

## Elastic Material 3 Micro-Interactions
- **Toggle Squash** (`ElasticSquashSwitch`) — knob stretches as it slides, then lands round.
- **Hold to Confirm** (`HoldToConfirmButton`) — drains smoothly back if released early for safer deletes.
- **Magnetic Button** (`MagneticButton`) — leans toward touch/pointer while the inner label leans further.
- **Tap Pill Glide** (`TapPillGlideDock`, `TapPillGlideSegmentBar`) — leading edge shoots ahead while the trailing edge catches up.
- **Skeleton Handoff** (`SkeletonHandoffContainer`) — sweeping shimmer unveils rendered content with no hard swap.
- **Button to Progress** (`MorphingProgressButton`) — button morphs into a progress bar during async exports, then returns.
- **Origin-Aware Menu** (`OriginAwareMenuButton`) — menus scale and bloom directly from the clicked anchor button.
- **Search, Expand** (`ExpandableSearchPill`) — search icon unrolls into the full search field and slides aside.
- **Velocity Tilt** (`VelocityTiltScrubber`, `VelocityTiltBadge`) — bubbles swing dynamically with drag velocity.
- **Liquid Heart** (`LiquidHeartButton`) — translucent glass heart with sloshing dual-wave liquid physics.

## Build & Test

Requirements: JDK 17+, Android SDK (`compileSdk = 36`, `minSdk = 26`).

```bash
# Run all unit tests & Robolectric Compose checks
./gradlew testDebugUnitTest

# Build compact R8-minified APK (~8.2 MB)
./gradlew assembleRelease
```
