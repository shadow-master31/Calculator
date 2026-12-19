# Calculator

An Android calculator written in Kotlin with Jetpack Compose. It has a dark theme with round keys, a live preview of the result as you type, and a scientific panel that opens from the arrow above the keypad.

Requires Android 8.0 (API 26) or newer.

## What it does

The basic keypad has AC, brackets, percent, the four operators, digits, a decimal point, backspace and equals. The result shows under the expression while you type, so you rarely need to press equals to see an answer.

- The `( )` key opens or closes a bracket depending on what you have typed so far.
- Percent works the way it does on a phone: `200 + 10%` gives `220`, and `200 × 10%` gives `20`.
- The scientific panel has `sin`, `cos`, `tan` and their inverses (press INV), `ln`, `log`, `√`, `xʸ`, `x!`, `π` and `e`. A DEG/RAD button switches the angle unit.
- Past calculations are kept between launches. Open them with the clock icon and tap one to reuse its result.
- Large numbers get thousands separators, and very large or very small results switch to scientific notation (for example `1.5E20`).
- Dividing by zero or entering something invalid shows an error and keeps your expression.
- Long-pressing backspace clears everything. Key vibration can be turned off from the menu in the top right.

## Get the APK from GitHub

1. Create a repository on GitHub and push this folder to it.
2. Open the Actions tab and select the Build APK workflow. It runs on every push to `main`. You can also start it with Run workflow.
3. When the run finishes, download `Calculator-debug-apk` from the Artifacts section of the run page.
4. Unzip the download and install `app-debug.apk` on your phone. Android may ask you to allow installs from unknown sources.

To push the folder:

```bash
git init
git add .
git commit -m "Add calculator app"
git branch -M main
git remote add origin https://github.com/<your-username>/<your-repo>.git
git push -u origin main
```

The workflow runs the unit tests first and then builds a debug APK.

## Build on your own machine

You need JDK 17. Open the folder in Android Studio and press Run, or use the Gradle wrapper:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Code layout

All source files are in `app/src/main/java/com/praveen/calculator/`.

| File | Contents |
| --- | --- |
| `Evaluator.kt` | Expression parser and number formatting |
| `CalcReducer.kt` | Keypad rules, written as plain Kotlin functions so they can be tested without Android |
| `CalcViewModel.kt` | Holds the calculator state and saves history and settings |
| `MainActivity.kt` | The Compose screen |
| `Theme.kt` | Colours |

The tests for the parser and keypad rules are in `app/src/test/`. The build workflow is `.github/workflows/build.yml`.

## Release builds

The workflow only produces a debug APK. To publish on the Play Store you would need to create a signing key and configure it for the `release` build type in `app/build.gradle.kts`.
