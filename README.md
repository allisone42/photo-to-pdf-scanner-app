# BlattPDF

An Android app that turns photos of paper documents into clean PDF files.
Everything happens on the phone: the app has no internet access and asks for no permissions.

## Using the app

1. **Add pages.** Tap *Camera* to photograph a page, or *Gallery* to pick existing photos (up to 50 at once).
   You can also share photos to the app from any other app, such as your gallery or a messenger.
2. **Adjust the crop.** The app finds the edges of the page by itself. Drag the corner handles to correct them;
   a magnifier shows the area under your finger.
3. **Enhance.** Choose *Enhanced* (default), *Original*, *Grayscale* or *Black & white*, and rotate if needed.
   For a page you just photographed, *Next photo* adds it and opens the camera for the next page right away.
4. **Create the PDF.** Tap *Create PDF*, choose a file name and a page size (*A4*, *Letter* or *Photo size*),
   then tap *Save to device* or *Share*.

On the overview you can edit and delete pages, and touch and hold a page to drag it to a new place.
The current document is kept when the app is closed, until you start a new document.

Touch and hold the app icon to go straight to *Take photo* or *Choose from gallery*. The ⓘ button on the
overview shows the version, how the app handles your data, and the open-source licenses.

The first time the app opens, a short tour highlights the buttons of the overview one by one. Once the first
page is added, a second one explains the rest: editing and moving pages, *Create PDF* and *New document*.
*Take the tour again* on the ⓘ screen shows it once more.

## Privacy

- The manifest declares **no permissions**: there is no `INTERNET` permission, so nothing can leave the device.
- Photos are taken by the system camera app and picked with the system photo picker. PDFs are saved with the
  system file dialog. None of these needs a permission.
- Photos shared from other apps come with a temporary read grant for just those photos. The app accepts only
  `content://` links, never file paths, so a shared link cannot point it at its own private files.
- Scans are excluded from cloud backup and device transfer.

## Architecture

The project has two Gradle modules with a strict dependency direction: `app` depends on `domain`, never the reverse.

```
domain/   pure Kotlin (no Android): models, image processing and the PDF writer, fully unit tested
app/      Android: data layer (files, bitmaps, export) and UI layer (Jetpack Compose)
```

### `domain`: business logic

| Package   | Contents |
|-----------|----------|
| `model`   | Immutable models: `ScanDocument`, `ScanPage`, `Quad` (crop corners), `Rotation`, `PageFilter`, `PageFormat` |
| `image`   | `DocumentDetector` (finds the page), `ImageEnhancer` (cleans it up), `CropGeometry` (straightened page size) |
| `pdf`     | `PdfWriter`: a small PDF 1.4 writer that embeds the JPEG pages directly; `PageLayout` fits them on a page |
| `session` | `SessionStore` interface for keeping the document between app starts |
| `util`    | `FileNames`: safe PDF file names |

### `app`: data and UI

| Package         | Contents |
|-----------------|----------|
| `data.image`    | Decoding photos (with EXIF orientation), perspective correction and rendering pages (`PageProcessor`) |
| `data.document` | `DocumentRepository` (single source of truth, saves every change), `PageImporter`, JSON session store |
| `data.export`   | `PdfExporter` and `DocumentSaver` |
| `data.tour`     | `TourProgress`: which tours of the overview were seen, in the app's preferences |
| `di`            | `AppContainer`: manual dependency injection, created once by the `Application` |
| `ui`            | Compose screens: `home` (page overview), `editor` (crop, then enhance), `export` (bottom sheet), `about` |
| `ui.navigation` | Destinations, and `HomeRequest`: what app shortcuts and shared photos ask the overview to do |
| `ui.tour`       | `TourOverlay`: dims the screen around one element and explains it; `tourTarget` marks the elements |
| `ui.theme`      | Colour schemes and type scale in the icon's colours and Instrument Sans |

The UI follows unidirectional data flow: each screen has a `ViewModel` exposing one immutable `UiState`
as a `StateFlow` and receiving user input as a sealed `Action`. Screens are split into a *Route* (wires
the `ViewModel` and system intents) and a stateless *Screen* (only draws state).

## How the image processing works

**Page detection** (`DocumentDetector`, `PaperRegion`):

1. Scale the photo down to at most 400 px and convert it to brightness values.
2. Separate bright and dark pixels with an automatically chosen threshold (Otsu's method).
3. Take the largest bright area as the paper. Then grow it into shadowed parts of the page: shadows change
   brightness gently, while the paper's edge is a steep step. If growing leaks into the background anyway,
   it is discarded.
4. Fit the largest quadrilateral into the area's convex hull. Its corners are the suggested crop.

**Straightening** (`CropGeometry`, `PerspectiveCorrector`): the crop is mapped onto a rectangle. The
rectangle's proportions are recovered from the perspective of the crop (Zhang & He, 2007), assuming a typical
phone camera. This way a page photographed at an angle keeps its real shape.

**Enhancement** (`PaperBackground`, `ImageEnhancer`):

1. Estimate the paper colour everywhere on the page: on a coarse grid, average the pixels of each cell that are
   nearly as bright as its brightest one (paper, not ink), close small gaps and smooth the result. At the page
   edges the estimate continues the lighting's trend, so shadows are removed right up to the edge.
2. Divide each pixel by that estimate. This removes shadows, uneven lighting and colour casts, so the paper
   becomes white while ink keeps its colour.
3. Apply a tone curve per filter (stronger contrast for *Black & white*).

## Building

Requirements: JDK 21 and the Android SDK with platform 37 (Android Studio provides both).

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`. To install it on a phone connected with
USB debugging enabled:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Run all unit tests:

```powershell
.\gradlew.bat :domain:test :app:testDebugUnitTest
```

### Signed release build

The release build is smaller and faster than the debug build (1.7 MB instead of 19 MB). Build and sign it with:

```powershell
.\build-release.ps1
```

The first run creates your signing key in `signing\photo-pdf-release.jks` and asks you to choose its password.
Every run asks for that password twice, once for each file it signs; it is not stored anywhere:

- `app\build\outputs\apk\release\BlattPDF.apk`, to install directly on a phone
- `app\build\outputs\bundle\release\BlattPDF.aab`, the app bundle to upload to Google Play. On Play your key is
  the *upload key*: Google signs the app for users with its own app signing key (Play App Signing).

Raise `versionCode` in `app/build.gradle.kts` before each new upload; Play refuses a version code it has seen.

Keep a backup of the key file and the password. An update can only be installed over the app on a phone
if it is signed with the same key; otherwise the app has to be uninstalled first, which deletes its pages.
The key file is excluded from version control by `.gitignore`.

To install the APK on a phone, copy it there (by cable, a cloud drive or Quick Share; Gmail blocks `.apk`
attachments) and open it. Android asks to allow installing apps from that source, and Play Protect may warn
about an unknown developer: choose *More details*, then *Install anyway*.

Minimum Android version: 8.0 (API 26). The app is available in English and German.

The app ID is `de.pixelentdecker.blattpdf`. Once the app is published on Google Play, this ID can never change.
The code keeps its own package name, `com.photopdf.converter`, which users never see.

## Look

The app wears the colours of its icon, kept plain: moss green for buttons and highlights, a warm paper white
as the background (a dark forest tone in dark mode), and the ochre of the icon's *PDF* band for the one action
that makes the PDF. It does not take on the wallpaper colours, so it looks the same on every phone. The colour
schemes in `ui/theme/Color.kt` keep Material 3's tone steps, so text has Material's contrast on every
background. The typeface is Instrument Sans (SIL Open Font License 1.1), the font of the icon's *PDF* and of
the Pixelentdecker website.

## App icon

The icon is an embroidered patch in moss green with a page labelled *PDF*, in the colours of the
Pixelentdecker projects. It is an adaptive icon made of three vector drawables in `app/src/main/res/drawable`:
`ic_launcher_background` (the patch), `ic_launcher_foreground` (the page) and `ic_launcher_monochrome`
(the one-colour version for themed icons on Android 13 and newer).

For the Play Store listing, `play-store/icon-512.png` is the 512 × 512 px store icon (Google Play rounds its
corners itself), and `play-store/icon.svg` is the same artwork as a vector file.
