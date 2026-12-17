# AJ CUBING TIMER Android starter

This is a native Android starter project with a GitHub Actions cloud-build workflow.

## Build the APK using a phone and GitHub
1. Sign in to GitHub and create a **private** repository named `aj-cubing-timer-android`.
2. Upload the contents of this project folder to the repository, keeping the folder structure. The `.github/workflows/build-apk.yml` file must be included.
3. Commit the files to the `main` branch.
4. Open the repository's **Actions** tab and select **Build AJ Cubing Timer APK**.
5. Tap **Run workflow** if it did not start automatically.
6. When the run finishes, open it and download the artifact named `AJ-Cubing-Timer-debug-APK`.
7. Extract the downloaded artifact. The APK is `app-debug.apk`.

The APK is a debug build for testing, not a Play Store release. Do not share signing keys or passwords. A production APK/AAB needs a release signing setup.

## Current starter features
- Offline timer
- Basic 3x3 move scramble generator
- Inspection countdown with automatic DNF when it expires
- Local solve history saved on the device
- Delete solves
- Black/white background toggle

## Still to implement before a full AHİXš[™È[Y\ˆ™[X\ÙB‹HXØİ\˜]HĞĞK\İ[H˜[™ÛK\İ]HØÜ˜[X›\Â‹H
Ìˆ[˜[HÛÛ›ÛÈ[™[[œÜXİ[Ûˆ[\Â‹H[ÍKĞ[ÌLˆ[™ˆİ]\İXÜÂ‹HÙ\ÜÚ[ÛœÈ[™\˜Ú]™KÜ™\İÜ™B‹Hİ\İÛH[XYÙKÑÒQˆ˜XÚÙÜ›İ[™È[™›ÛXÚÙ\‚‹HÜ[Û˜[XØÛİ[ÙÚ[ˆ[™ÛİYŞ[˜Ú›Ûš^˜][Û‚‹H[\İ[™ÈÛˆ™X[[™›ÚY]šXÙ\Â‚•\È›Ú™XİÙ\È›İ\ØYÛÛ™\ÈÈHÙ\™\‹ˆÛÛ™\È\™HİÜ™YØØ[HÛˆH]šXÙK‚‚ˆÈÈ›İB‘Ú]XˆXİ[ÛœÈ[œÈH[™›ÚYZ[ÛˆHÛİYÛÛ\]\‹ÛÈ[™›ÚYİY[È\È›İ™\]Z\™YÛˆ[İ\ˆÛ™KˆÚ]XˆXØÛİ[Ü™X][Û‹™\ÜÚ]ÜH\ØY[™\Y˜XİİÛ›ØYİ[™\]Z\™H\Ù\ˆ[\˜Xİ[Û‹‚