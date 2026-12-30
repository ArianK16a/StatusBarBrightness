# Status bar brightness

Xposed module to adjust the brightness by sliding across the status bar. Drags are relative to the
current brightness, a full-width swipe covers the whole range.

Needs Android 15+ and a framework with libxposed API 101, such as Vector 2.1+. Meant for stock Pixel
and AOSP-like ROMs. The module has no settings, enable or disable it in the framework's manager and
restart SystemUI.

Tested on stock Android 17 on a Pixel 10 Pro XL with Vector 2.2.

## How it works

It hooks touch dispatch of SystemUI's status bar window, which is above both the legacy and the
Compose (flexiglass) touch handling. Once a drag is clearly horizontal, SystemUI gets a cancel and
the rest of the gesture changes the brightness. If the window class or a brightness API is missing,
nothing is hooked.

## Building

    ./gradlew assembleRelease

Needs JDK 17 or 21. The APK is signed with the local debug key. To use another key, pass
`-PkeystoreProperties=/path/to/keystore.properties` with `storeFile`, `storePassword`, `keyAlias` and
`keyPassword`.

## Logs

    adb logcat -s StatusBarBrightness

Hooking messages are in the framework's module log.

## License

Apache 2.0. The gamma curve is taken from the Android Open Source Project.
