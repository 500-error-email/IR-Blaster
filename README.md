# IR Blaster

An Android app that turns a phone with a built-in infrared emitter into a universal remote. It sends IR through Android's `ConsumerIrManager` and stores each remote as a Flipper Zero-format `.ir` file. You can import, share, and delete remotes.

**Status:** phase 1, transmit only.

## Supported protocols

| Protocol | Notes |
|----------|-------|
| NEC      | 8-bit address and command |
| NECext   | Extended NEC, 16-bit address |
| SIRC     | Sony 12-bit |
| SIRC15   | Sony 15-bit |
| Raw      | Raw mark/space timings with a carrier frequency |

## Receiving IR

Android has no API for receiving IR, and phone emitters are transmit-only. To learn codes from an existing remote you need **external hardware**, such as a Flipper Zero or an IR receiver module on a microcontroller. Capture the codes there, then import the resulting `.ir` file into the app.

## Requirements

- A phone with an IR emitter (`android.hardware.consumerir`)
- Android 7.0 (API 24) or newer
- To build: JDK 17 or 21 and the Android SDK with platform 35

## Build

Point Gradle at your Android SDK, either with `ANDROID_HOME` or with a `local.properties` file:

```
sdk.dir=/path/to/Android/Sdk
```

Run the unit tests:

```bash
./gradlew test
```

Build a debug APK (written to `app/build/outputs/apk/debug/app-debug.apk`):

```bash
./gradlew assembleDebug
```

Install it on a connected device:

```bash
./gradlew installDebug
```
