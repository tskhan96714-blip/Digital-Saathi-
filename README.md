# Digital Saathi — Android app

**Application ID:** `com.digitalsaathi.app`  
**Current app version:** 2.1  
**Minimum Android:** 6.0 (API 23)  
**Build:** Kotlin, Jetpack Compose, Android SDK 35, Java 17

## Current implemented app flows

- Multi-photo selection, thumbnail list, page ordering, deletion, basic contrast enhancement, and export to a multi-page PDF.
- PDF merge using PDFBox Android.
- ID front/back images placed side-by-side on one landscape A4-size PDF page.
- PDF engine helpers: split/extract pages, rearrange pages, rotate pages, delete pages, crop page view, watermark, page numbers, password protection, unlock after correct password, and rasterized image-PDF compression.
- Photo processing helpers: rotate, resize, brightness/contrast, JPEG export, and best-effort target-byte JPEG compression.
- OCR Text Scanner screen: extracts Hindi (Devanagari) or English (Latin) text from a selected image using bundled on-device ML Kit recognizers; recognized text can be edited and shared. OCR does not yet create a searchable PDF.
- Passport Photo Maker: crops a selected photo to a custom millimetre aspect ratio and lays repeated copies onto a 4×6-inch print-sheet PDF. The current version does not remove the original background or automatically detect face position.

## Important feature status

The repository is under active development. The current APK is **not yet the complete all-in-one app requested**.

Not yet integrated as complete user-facing workflows: in-app CameraX document scanner with auto-edge detection/perspective correction, searchable OCR PDF, PDF reader UI, PDF-to-JPG export, passport-photo sheet maker and custom sizes, AI background removal/replacement/blur, complete color/background studio, batch image format conversion, QR/barcode screens, signature maker, resume maker, text-to-PDF, ID card designer, language selector, full dark theme, and release signing.

Some PDF engine helpers are implemented but do not yet have dedicated screens in the app. PDF compression rasterizes pages; text selection/search and vector quality are lost. Image compression is best-effort: a requested exact KB target cannot be guaranteed for every source image.

## Privacy

Current file flows use Android's system file picker and local processing. PDF/photo content is not intentionally uploaded to a server. Internet permission is present for planned optional online AI/model downloads; do not assume AI cloud features are available or that every operation is offline until individually implemented and tested.

## Main libraries and license review

- AndroidX / Jetpack Compose: Apache License 2.0.
- PDFBox Android (Tom Roush fork): Apache License 2.0; verify exact dependency and notices before distribution.
- TensorFlow Lite runtime: Apache License 2.0; each model file has its own separate license and must be reviewed independently.
- Android SDK / CameraX / ML Kit / OpenCV and any future model: check exact version licenses, model terms, and redistribution requirements before shipping.

Third-party notices and model provenance must be included in the final release package.

## Build

GitHub Actions builds a debug APK on pushes to `main`. Open **Actions**, select the latest successful **Build Digital Saathi APK** run, and download its APK artifact. Debug builds are for development only; Play Store release needs a signed release AAB, privacy policy, store listing, and developer account.
