# saber

Kotlin Multiplatform lightsaber.

## Iteration 1 scope

Single saber. 3D blade physics, synthesised audio, full-screen reversal
flash, debug HUD, device capability probe. Android is the working target.

Not in this iteration: marker tracking, gestures, second saber, scoring.

## Build

    ./gradlew :app:assembleDebug
    ./gradlew :app:testDebugUnitTest

Requires `local.properties` with `sdk.dir`.

## Controls

Tap to ignite. Double-tap cycles colour. Long-press toggles the HUD.
Swing to trail, reverse hard to flash.

The `Saber Probe` launcher icon runs the sensor and camera inventory and
writes `files/probe.json`. Pull it with:

    adb shell run-as com.hibernicus.saber cat files/probe.json > probe.json

## Other targets

`./gradlew :app:run` for desktop. Web via
`./gradlew :app:wasmJsBrowserDevelopmentRun`. iOS needs a Mac and an Xcode
shell; the simulator has no gyroscope.
