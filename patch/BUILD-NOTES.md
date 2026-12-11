# Advanced Translator 0.8.7 (renamed offline-translator) - build notes

Built Friday, December 11, 2026 by the "offline-translator repo" task agent.

## What this build is
The official offline-translator v0.8.7 arm64 APK (github.com/DavidVentura/offline-translator),
with exactly one change: the app label. `app_name` in resources.arsc went from
"Translator" to "Advanced Translator" (global string pool index 979).

Nothing else was touched. Verified by comparing every zip entry against the official APK:
only `resources.arsc` and the signature files differ. classes.dex, AndroidManifest.xml,
all assets, all res/ files and all native libraries are byte-identical to upstream.

## Files
- Source APK:      /downloads/work/apk/translator-arm64-0.8.7.apk   (official, sha256 e061cb1f...)
- Patched unsigned /downloads/work/apk/patched-raw.apk
- FINAL signed:    /downloads/work/apk/Advanced-Translator-0.8.7-arm64.apk
                   size 44,860,238 bytes
                   sha256 f2aa9d707e586c4273bcbaf19075057ba1255f02ff048c7ad1df21967b3b6953
- Rebuild from scratch: python3 arsc_patch.py translator-arm64-0.8.7.apk patched-raw.apk "Advanced Translator"
  then python3 strip_sig.py, then bash sign.sh

## Signing (IMPORTANT - this key is now the app's update key forever)
- keystore: /downloads/advanced-translator-signing/at-release.jks
- alias: atrelease, RSA 2048, validity 30 years
- the keystore and its password are held privately by the app owner, not in this repository
- cert SHA-256: c1ad4d449516cc6581768953bb579b7dd1ca16401109ee09c17b5ec305eec3d7
- Every future update of this app MUST be signed with this keystore or Android refuses to install it.

## Install caveat
Package id is unchanged: dev.davidv.translator, versionCode 322. Because the signing key is new,
Android will not install this over the official 0.8.7 or the F-Droid build. The old app must be
uninstalled first, and uninstalling deletes the downloaded language packs (they live in app-private
storage unless "Use external storage" was enabled).

## Offline behaviour (from source, verified)
Works with no network once packs exist: text/image/document translation, dictionary, TTS playback,
transliteration, language detection, screen translation, text-selection Translate, AIDL API.
Needs network: language pack downloads, first play of a voice sample (cached after), URL/page
translation, catalog refresh, optional ad-block list.
Startup uses the catalog bundled in assets (index_v7.json), not the server.

Arabic pack sizes: ar->en 25.9 MB + en->ar 24.9 MB (both required), dictionary 0.9 MB,
OCR 2.2 MB + 10.5 MB detector, Arabic voice 16.9 MB + 0.5 MB espeak data.

## Toolchain used (workspace box)
OpenJDK 11, apktool 2.11.1, Android build-tools r34 (zipalign, apksigner, aapt2).
A full source build of this app is NOT possible here: it needs Android SDK 36, NDK 28.0.13004108,
Rust 1.88, cargo-ndk and a multi-GB MNN/slimt native compile.
