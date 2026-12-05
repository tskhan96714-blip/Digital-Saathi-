# Digital Saathi — Offline-first Android app

**Application ID:** `com.digitalsaathi.app`  
**Version:** 1.2 (offline-first)  
**Minimum Android:** Android 6.0 (API 23)  
**Compile/Target SDK:** 35  
**Language/UI:** Kotlin + Jetpack Compose

## Included offline features

- **PDF Studio:** choose and share a PDF; convert one or multiple images into a multi-page PDF; merge selected PDFs; split every page of a PDF into separate PDF files delivered in a ZIP; re-save a PDF (this is not guaranteed to reduce its size).
- **Photo Studio:** choose a photo, resize it proportionally by width, and export/share as JPEG with adjustable quality.
- **QR tools:** create QR codes from text/URLs/phone numbers and decode QR codes from a selected image using ZXing. QR image scanning is not a live camera scanner.
- **Form Saathi:** persistent standard checklist and user-added checklist items stored locally on the device.
- **Exam Saathi:** 20 built-in general knowledge practice questions with score and retry.
- **Text assistant:** write, copy, and share text without a network connection.

All these operations are performed locally. The app does not require an account and this project does not request broad storage permissions; Android's system file picker is used.

## Important limitations

- PDF re-saving may not make every PDF smaller; it is not a guaranteed advanced compression engine.
- PDF viewing is handed off to an installed PDF viewer on the phone; this app does not yet include its own full PDF reader UI.
- QR scanning works from an image selected by the user, not a live camera preview.
- Photo background removal, AI enhancement, and online AI writing are not included in this build. They need a separately configured model/service and internet access. Do not treat these as available features.
- The exam questions are a small practice set, not an official or exhaustive question bank.

## Build APK once using GitHub Actions

1. Upload the contents of this project folder (`DigitalSaathiAndroid`) to the root of your GitHub repository. The `.github/workflows/build-apk.yml` file must remain in that repository.
2. Push to `main`/`master`, or open **Actions → Build Digital Saathi APK → Run workflow**.
3. When the workflow completes, open its run and download the artifact **Digital-Saathi-Final-APK**.
4. Install `app-debug.apk` on the Android phone. Android may ask you to allow installation from that source.

The first build needs internet on GitHub's build runner to download Gradle and dependencies. After installation, the included offline features work without internet.

## Build locally

Use JDK 17, Android SDK platform 35, Build Tools 35.0.0, and Gradle 8.9:

```bash
gradle --no-daemon assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.


## Build status
This is the fresh Android project package. It has not yet been compiled into an APK in this environment. Build it with the included GitHub Actions workflow or Android/Gradle toolchain.


## Version 1.3 additions
- All-in-one home screen shortcuts for common tools.
- Passport photo maker: creates an A4 PDF with twenty 35 × 45 mm photo placements from a selected image.
- Existing PDF, photo resize/JPEG export, QR, form checklist, quiz, and text tools retained.

Print note: select Actual Size / 100% in the printer dialog to preserve the nominal photo dimensions. Check the requirements of the destination form before submitting.
