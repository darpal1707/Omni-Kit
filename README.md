# OmniKit for Android

A 100% local, privacy-first native Android utility suite inspired by `jellykit.site`, built with **Kotlin**, **Jetpack Compose**, and **Elastic Material 3 Expressive (`material3:1.5.0-alpha15`)**.

## Download Latest Release

[![Download OmniKit APK](https://img.shields.io/badge/Download_APK-v1.0.2_(8.2_MB)-673AB7?style=for-the-badge&logo=android&logoColor=white)](https://github.com/darpal1707/Omni-Kit/raw/main/releases/OmniKit.apk)
[![All Releases](https://img.shields.io/badge/GitHub-Releases-D81B60?style=for-the-badge&logo=github&logoColor=white)](https://github.com/darpal1707/Omni-Kit/releases/latest)

- **Direct APK Download (Android 8.0+ / API 26+)**: [`OmniKit.apk` (v1.0.2 · 8.2 MB)](https://github.com/darpal1707/Omni-Kit/raw/main/releases/OmniKit.apk)
- **Release Notes**: [View Latest Release (`v1.0.2`) on GitHub](https://github.com/darpal1707/Omni-Kit/releases/latest)

---

## Screenshots

### Core Screens & Elastic Material 3 UI

| Home (Light) | Home (Dark) | All Tools (153+) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_home_light.png" width="240" alt="OmniKit Home Light" /> | <img src="docs/screenshots/02_home_dark.png" width="240" alt="OmniKit Home Dark" /> | <img src="docs/screenshots/03_tools_catalog.png" width="240" alt="OmniKit All Tools Catalog" /> |

| Universal Drop | Settings & Elastic UI Lab |
| :---: | :---: |
| <img src="docs/screenshots/04_universal_drop.png" width="240" alt="OmniKit Universal Drop" /> | <img src="docs/screenshots/05_settings_elastic_lab.png" width="240" alt="OmniKit Settings and Elastic UI Lab" /> |

### Native On-Device Tool Workspaces

| PDF Studio (Per-Page Actions) | Split PDF (Page Removal & Zoom) | Gradient Generator |
| :---: | :---: | :---: |
| <img src="docs/screenshots/13_pdf_studio_page_actions.png" width="240" alt="OmniKit PDF Studio Per-Page Action Buttons" /> | <img src="docs/screenshots/12_pdf_split_pages.png" width="240" alt="OmniKit Split PDF Visual Page Selector" /> | <img src="docs/screenshots/06_design_gradient.png" width="240" alt="OmniKit Gradient Generator" /> |

| QR Code Generator | CSV Charts & Export | TOTP 2FA Generator |
| :---: | :---: | :---: |
| <img src="docs/screenshots/07_utility_qr_code.png" width="240" alt="OmniKit QR Code Generator" /> | <img src="docs/screenshots/08_data_csv_charts.png" width="240" alt="OmniKit CSV Charts and Export" /> | <img src="docs/screenshots/09_security_totp.png" width="240" alt="OmniKit TOTP 2FA Generator" /> |

| Diff Checker | Exported Chart + Data Report |
| :---: | :---: |
| <img src="docs/screenshots/10_dev_diff_checker.png" width="240" alt="OmniKit Diff Checker" /> | <img src="docs/screenshots/11_exported_chart_report_png.png" width="300" alt="OmniKit Exported Chart and Data Snapshot Report" /> |

---

## Highlights

- **Zero `INTERNET` permission** — every image edit, PDF signature, CSV chart export, password, invoice, and media inspection runs strictly on-device.
- **153+ native offline tools across 13 categories**: Images, PDF, Data, Developer, Text, Design, Career, Files, Utilities, Business, Social, Security, and Media.
- **Selection-Scoped PDF Studio (`v1.0.2`)**: Clean 2-column page action buttons (`Rotate left`, `Rotate right`, `Duplicate`, `Delete`, `Move to start`, `Move to end`, `Reverse`, `Blank page`, `Extract selected to new PDF`), collapsible per-page `Watermark`, and multi-document `Add PDFs or images` — every action applies strictly to the selected page(s), never mutating unselected pages.
- **Visual Split PDF & Full-Screen Page Inspector**: Tap any rendered PDF page to expand into a high-resolution pinch-to-zoom full-screen viewer, remove or restore individual pages visually alongside quick range helpers, and export kept pages directly to PDF.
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
# Run all unit tests & Robolectric Compose screenshot checks
./gradlew testDebugUnitTest

# Build compact R8-minified APK (~8.2 MB)
./gradlew assembleRelease
```
