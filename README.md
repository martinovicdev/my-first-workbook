# My first workbook

A parent picks their child's age, adds a photo of the child's face and the child's name, and gets a personalized 8-page A4 activity workbook as a PDF, ready to print. There are three age groups, each with its own activities:

- **2–3**: coloring an apple, a cat and a car with the child at the wheel, the child's first letter, the number 2.
- **3–4**: tracing lines from the child's photo, tracing the child's letter, finding shapes in a house with the child at the window, counting to 3, big and small.
- **5–6**: writing the name on handwriting lines, counting the letters in the name, joining the dots 1 to 10 round the child's photo, first sums, and a maze from the child to a star.

The printed workbook supports **English and Croatian**: English treats each character as one letter (so `BENJAMIN` has 8 letters), while Croatian prints all pages in Croatian and counts `LJ`, `NJ` and `DŽ` as single letters (`LJUBICA` has 6). Names accept European Latin letters covered by both fonts (including Polish, German, French, Spanish, Nordic and Croatian diacritics).

Everything happens on the device. The photo and the name are never uploaded anywhere: there is no server, not even for the web version.

It runs on **Android, iOS, desktop (Windows, macOS, Linux) and the web (Kotlin/Wasm with a Kotlin/JS fallback for Safari/WebKit)** from one Kotlin Multiplatform codebase with a Compose Multiplatform UI.

https://github.com/user-attachments/assets/8a111438-bf5e-48f3-b603-c9fda2a0de6f

![The web version for ages 3–4 in the Forest theme: the sample photo under the egg-shaped crop frame, the name "Benjamin", and pages 3 and 4 of the preview, "Trace the lines" and "Trace my letter"](docs/web-preview.jpg)

<img src="docs/android.png" width="270" alt="The Android app in an emulator, printing in Croatian for ages 5–6 in the Ocean theme: the page &quot;Koliko slova?&quot; shows LJUBICA as six tiles, with LJ as one letter"> <img src="docs/ios.png" width="270" alt="The iOS app in the simulator, ages 5–6 in the Berry theme: the maze page &quot;Find the way&quot; from the child's photo to a star">

_Web (ages 3–4), Android (Croatian, ages 5–6) and iOS (ages 5–6). The photo is the app's built-in sample drawing, not a real child._

## Try it

**In a browser, with nothing to install:** [martinovicdev.github.io/my-first-workbook](https://martinovicdev.github.io/my-first-workbook/). It needs a current browser (see [Requirements](#requirements)).

**Download:** the [latest release](https://github.com/martinovicdev/my-first-workbook/releases/latest) has an Android APK and installers for Windows, macOS and Linux. They are not signed by a paid developer account, so each system warns you the first time:

|                       | File   | What to do                                                                                                                                                                        |
| --------------------- | ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Android               | `.apk` | Open it on the phone and allow installing apps from that source when asked. On a computer, drag it onto a running Android emulator.                                               |
| Windows               | `.msi` | If SmartScreen says "Windows protected your PC", click **More info**, then **Run anyway**. It installs for your user only, without admin rights.                                  |
| macOS (Apple Silicon) | `.dmg` | Drag the app to Applications and open it. When macOS says it could not verify the app, click **Done**, go to **System Settings → Privacy & Security**, and click **Open Anyway**. |
| Linux (x64)           | `.deb` | `sudo apt install ./myfirstworkbook_*.deb` in the folder you downloaded it to.                                                                                                    |

There is no iOS download, because installing on an iPhone needs an Apple developer signature. Run it in the simulator as described in [iOS](#ios).

**From source**, with only a JDK installed:

```bash
./gradlew :composeApp:run
```

In the app, click **Try with a sample photo**, change the name, and click **Download**. [Run it](#run-it) covers Android, iOS and the web, and [Try the key features](#try-the-key-features) lists what to look for.

## What is shared

Almost everything: about 4,435 of the app's 4,930 lines of Kotlin (90%) are common code, the same on all four platforms. The whole path from a photo and a name to the bytes of the PDF is common Kotlin:

| Piece                        | Where                                       | Notes                                                                                                                                                                                                                                               |
| ---------------------------- | ------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| TrueType font reader         | `shared/…/font/`                            | `cmap`, `glyf` (simple and composite glyphs), `hmtx`, GPOS pair kerning. Every word becomes a vector outline.                                                                                                                                       |
| Templates, one per age group | `shared/…/workbook/`                        | `AgesTwoToThree`, `AgesThreeToFour`, `AgesFiveToSix`, plus the pages they share (`CommonPages.kt`) and the drawing vocabulary (`PageBuilder.kt`, `Drawings.kt`). Pages are lists of marks (fills, dashed strokes, clipped photo slots) in pt on A4. |
| Name rules                   | `shared/…/workbook/Name.kt`                 | European Latin letters covered by both fonts, opt-in Croatian `LJ`/`NJ`/`DŽ` digraph rules, lookalike characters, ASCII file name.                                                                                                                  |
| Long-name fitting            | `shared/…/workbook/Slots.kt`, `Template.kt` | Names shrink to fit their slot and some rows break onto two lines. Titles and instructions also shrink if they would cross the margins.                                                                                                             |
| Crop math                    | `shared/…/photo/Crop.kt`                    | Zoom, clamp and the "photo too small to print sharply" check.                                                                                                                                                                                       |
| HEIC sniffing                | `shared/…/photo/ImageHeader.kt`             | Reads ISO BMFF `ftyp` brands directly so iOS can route HEIC through UIKit.                                                                                                                                                                          |
| PDF writer                   | `shared/…/pdf/`                             | Writes PDF 1.4 objects and an xref table. Includes a zlib/deflate compressor (LZ77 with fixed Huffman codes). The crop is stored once as a JPEG (DCTDecode) and reused in every photo slot.                                                         |
| UI, state, cropper, preview  | `composeApp/src/commonMain`                 | One Compose screen. The preview canvas draws exactly the same marks the PDF writer writes.                                                                                                                                                          |

What stays per platform (`expect`/`actual`, about 495 lines of Kotlin in total, plus 29 lines of Swift in the Xcode project):

|                  | Android                     | iOS                       | Desktop (JVM)          | Web (Wasm)                     |
| ---------------- | --------------------------- | ------------------------- | ---------------------- | ------------------------------ |
| Unicode NFC      | `java.text.Normalizer`      | `NSString`                | `java.text.Normalizer` | `String.prototype.normalize`   |
| Decode photo     | `ImageDecoder` (HEIC, EXIF) | Skia, with UIKit for HEIC | Skia                   | Skia                           |
| Encode crop JPEG | `Bitmap.compress`           | Skia                      | Skia                   | Skia                           |
| Pick photo       | FileKit (common API)        | FileKit                   | FileKit                | FileKit                        |
| Camera           | FileKit                     | FileKit                   | n/a                    | the browser's picker offers it |
| Save / share PDF | save dialog + share sheet   | save dialog + share sheet | save dialog            | download + Web Share API       |

Skia-based targets share code through a custom `skikoMain` source set, and Android and iOS share a `mobileMain` source set. Both are added on top of Kotlin's default hierarchy template (see `composeApp/build.gradle.kts`).

## Requirements

- **JDK 17 or newer**, e.g. JDK 21. The Gradle wrapper downloads Gradle itself.
- **Android:** the Android SDK with platform 37, e.g. through Android Studio. Put its path in `local.properties` as `sdk.dir=…`; Android Studio does this for you.
- **iOS:** a Mac with Xcode 16 or newer.
- **Web:** any modern browser. Chrome, Edge and desktop Firefox run the Kotlin/Wasm build; Safari/WebKit (macOS and iOS) and older browsers automatically fall back to the Kotlin/JS build.

## Run it

### Desktop

```bash
./gradlew :composeApp:run
```

To build an installer for the current OS (MSI, DMG or DEB), run `./gradlew :composeApp:packageDistributionForCurrentOS`.

### Web

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

(Or `./gradlew :composeApp:jsBrowserDevelopmentRun` to test the Kotlin/JS build used on Safari/WebKit.)

This opens the app at http://localhost:8080. For a combined static production build (both Wasm and JS), run `./gradlew :composeApp:webDistribution`. It writes `composeApp/build/dist/web/`, which any static file server can host. The GitHub workflow publishes this build to GitHub Pages on every push to `main`, and pushing a version tag such as `v1.0.0` makes it attach the APK and the three installers to a GitHub release.

### Android

With a device or emulator connected:

```bash
./gradlew :androidApp:installDebug
```

Or open the project in Android Studio and run the `androidApp` configuration. The APK is written to `androidApp/build/outputs/apk/debug/`.

### iOS

Open `iosApp/iosApp.xcodeproj` in Xcode and run it on a simulator. To run on a device, first set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`. The Xcode build calls Gradle (`:composeApp:embedAndSignAppleFrameworkForXcode`) to build the Kotlin framework; the first build downloads the Kotlin/Native toolchain and takes several minutes.

Because of that Gradle step, Xcode has to find a JDK as well. A JDK installed with a macOS installer (e.g. Temurin) is found automatically. If your JDK is only set in your shell (`JAVA_HOME` or `PATH`), build from that shell instead, with any simulator from `xcrun simctl list devices`:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'platform=iOS Simulator,name=iPhone 17' build
```

Alternatively, Android Studio or IntelliJ IDEA with the Kotlin Multiplatform plugin can run the iOS app directly.

### Tests and style

```bash
./gradlew :shared:jvmTest :shared:wasmJsNodeTest :composeApp:jvmTest
./gradlew ktlintCheck
```

On a Mac, `./gradlew :shared:iosSimulatorArm64Test` runs the common tests on iOS as well.

`ktlintCheck` checks every module, build scripts included, against the official Kotlin coding conventions (settings in `.editorconfig`); `ktlintFormat` fixes what it can.

The tests cover:

- name rules, crop math, PDF number formatting, the SVG path reader, and HEIC sniffing (`commonTest`, run on the JVM, on Kotlin/Wasm in Node, and on the iOS simulator on a Mac);
- glyph coverage, kerning and composite glyphs in both fonts, deflate round-trips through `java.util.zip.Inflater`, and a full 8-page PDF for every age group. They are saved to `shared/build/test-output/workbook-<ages>.pdf` so you can look at them (`jvmTest`);
- every page of every age group staying inside the margins, with long, short and LJ/DŽ names;
- decoding, EXIF rotation, shrinking and crop JPEG output on desktop (`composeApp/jvmTest`).

## Try the key features

1. **Style & age**: choose 2–3, 3–4 or 5–6 years, **English** or **Hrvatski**, and a print color theme (**Terracotta**, **Forest**, **Ocean** or **Berry**). Both the UI accents and the preview pages update live.
2. **Choose a photo** (or click **Try with a sample photo** to preview the full flow in one click). Drag the photo under the egg-shaped frame. To zoom, pinch, use the slider, or press Ctrl and scroll. Zoom far into a small photo and a "too small for sharp print" warning appears.
3. **Name**: type a name. It appears in capitals on every page as you type.
    - Try `Benjamin` in English (8 letters) vs `Ljubica` in Hrvatski: Croatian counts **LJ** as one letter (`LJ je za LJUBICA`), uses a spaced dotted `LJ` for 3–4, and gives `LJ` one tile on "Koliko slova?" so `LJUBICA` has 6 letters.
    - Try European names such as `Łukasz`, `René` or `Zoë`: they render with full vector diacritics and fold cleanly to ASCII file names (`workbook-lukasz-5-6.pdf`).
    - Try a long name such as `Ana-Marija Katarina Ljuba`: it shrinks to fit, page 3's row breaks onto two lines, and a notice says the name will print smaller.
    - Try `Ana7`: the app says which character cannot be printed.
4. **Preview**: swipe through the 8 pages or use the arrows. For 5–6 years, click **New maze & sums** to generate fresh procedural puzzles.
5. **Download** saves `workbook-<name>-<ages>.pdf` (with `-hr` for Croatian). On phones, **Share / Save** opens the share sheet.

## Project layout

```
shared/          Pure Kotlin, no UI: fonts, template, name rules, crop math, PDF writer
composeApp/      Compose Multiplatform UI for every target, plus the desktop and web entry points
  src/commonMain/       screen, state, cropper, page canvas, photo processing, strings, fonts
  src/skikoMain/        Skia image encoding (desktop, iOS, web)
  src/mobileMain/       camera, save and share (Android, iOS)
  src/webMain/          shared web entry point, HTML, CSS and icons (Wasm + JS)
  src/{android,ios,jvm,wasmJs,js}Main/   the small platform pieces
androidApp/      Android application module (MainActivity)
iosApp/          Xcode project hosting the shared UI
GLOSSARY.md      The words used in code and docs (template, age group, slot, crop, name…)
docs/adding-an-age-group.md   How to add the next age group
```

## How a page gets drawn

1. `Font.parse` reads Titan One and Arimo from Compose resources. `Font.path` turns a string into quadratic outlines, with kerning.
2. The chosen `AgeGroup`'s template lays out the 8 pages with `pages(input)`. It positions name slots, fits names, places the egg photo slots and line drawings, and returns `Page`s made of `Mark`s.
3. The preview's `PageCanvas` converts the marks into Compose `Path`s, dashed `Stroke`s and clipped images.
4. `WorkbookPdf.write(pages, cropJpeg)` turns the same marks into PDF operators: quadratic curves become exact cubics, opacity becomes ExtGState, and the image is placed with one transform. The content is deflated, and the result is a single A4 PDF.

The preview and the PDF read the same data, so the preview cannot show something the PDF does not print.

## Credits and licenses

- Code: MIT, see [LICENSE](LICENSE). Bundled asset and dependency notices are in [docs/third-party-licenses.md](docs/third-party-licenses.md).
- Fonts: [Titan One](https://fonts.google.com/specimen/Titan+One) by Rodrigo Fuenzalida and [Arimo](https://fonts.google.com/specimen/Arimo) by The Arimo Project Authors, both under the SIL Open Font License 1.1. Their license texts are in `composeApp/src/commonMain/composeResources/files/`.
- [FileKit](https://github.com/vinceglb/FileKit) (Apache 2.0) for the file picker, save dialog, camera and share sheet.
- The Xcode project is adapted from JetBrains' [compose-multiplatform-template](https://github.com/JetBrains/compose-multiplatform-template) (Apache 2.0).
