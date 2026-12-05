# Session checkpoint

Date: 2026-12-05  
Branch: fix/native-android-startup  
Project: BIRIRI PAINTS

## User-reported issue

The portrait AMOLED APK installed on the target Samsung Galaxy S21 FE 5G but closed immediately after launch. Build success alone did not establish runtime stability.

## Changes in this fix

- Replaced the Compose-hosted launch screen with a native Android Activity and native Android view hierarchy.
- Removed Compose screen/theme source files and Compose runtime/compiler dependencies from the app.
- Kept the custom drawing surface, brush and eraser tools, thickness, opacity, color swatches, pressure toggle, undo, and redo.
- Preserved the portrait-first workspace, AMOLED black/purple theme, and immersive system-bar hiding.
- Removed emulator/KVM steps from GitHub Actions as requested. CI now runs JVM unit tests and assembles/uploads the debug APK only.
- Incremented the app version to 0.2.0 / versionCode 2.

## Validation status

- Static review completed for the new Activity entry path and view construction.
- Physical-device launch on the S21 FE is still unverified from this environment.
- No emulator is used in this workflow.
- The APK must not be described as device-verified until the user has launched it successfully on the phone.

## Remaining engineering gaps

- Stylus tilt, palm rejection, stabilization, multi-touch zoom/pan, layers, document persistence, and animation timeline are not implemented.
- Device-specific runtime stability and drawing feel still require testing on the target phone.
