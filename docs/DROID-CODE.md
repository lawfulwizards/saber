Next is portability — the build must not need `cmd.exe` or a hardcoded JBR.

Inspect first, full paths:

```bash
cd /c/Users/lawfu/AndroidStudioProjects/Saber
grep distributionUrl gradle/wrapper/gradle-wrapper.properties
grep -n 'jvmToolchain\|java.home' gradle.properties app/build.gradle.kts
grep -n 'foojay' settings.gradle.kts
ls errors.txt 2>/dev/null
```

Then three edits.

`settings.gradle.kts`, above `rootProject.name`:

```kotlin
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}
```

`app/build.gradle.kts`, inside the existing `kotlin { }` block:

```kotlin
jvmToolchain(21)
```

`gradle.properties` — delete the `org.gradle.java.home` line if it's there. That absolute path is the reason this only builds on your machine.

The real test, with `JAVA_HOME` removed so nothing machine-local can rescue it:

```bash
env -u JAVA_HOME ./gradlew :app:assembleDebug
```

Green means the terminal problem is gone and a stranger can build.

Then setup docs so they can, `local.properties.example`:

```properties
sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
```

And a `## Setup` section at the top of `README.md`:

```markdown
1. Android Studio, current stable; let it install the SDK.
2. `cp local.properties.example local.properties` and set `sdk.dir`.
3. JDK: none manually — the toolchain resolver fetches JDK 21 on first build.
4. Device: phone with USB debugging, or create an AVD. `adb devices` must show `device`.
```

Cleanup and commit:

```bash
rm -f errors.txt
git add -A
git commit -m "build: portable toolchain, setup docs, drop stray errors.txt"
git push
```

Paste the three greps and the build result. If `gradle-wrapper.properties` shows 9.x, tell me before the build — the toolchain resolver version may need to move with it.