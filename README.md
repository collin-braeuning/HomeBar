# HomeBar

Tell HomeBar what's on your shelf; it tells you what you can pour.

Two native apps — Swift/SwiftUI on iOS, Kotlin/Compose on Android — built from one
specification rather than one codebase. The governing document is
[`.specify/memory/constitution.md`](.specify/memory/constitution.md); it is the reason
for most of the decisions below.

How the app behaves now is written in one spec per area of the app, in
[`specs/areas/`](specs/areas/README.md). Agents start from [`AGENTS.md`](AGENTS.md).

## Status

Two features are built on both platforms: **001** (recipe catalog) and **002** (ingredient
catalog, pantry, search and filtering). 002's first story is in review as PR #4 and its pantry and
filtering stories follow on a stacked branch. On a
wide window or an unfolded foldable, the recipe list shows beside the open recipe (**019**).

| | iOS | Android |
|---|---|---|
| Language / UI | Swift 6, SwiftUI | Kotlin 2.4.21, Compose |
| Architecture | The Composable Architecture 1.27.0 | Circuit 0.40.0 |
| Persistence (pantry) | SwiftData | Room 2.8.5 |
| Minimum OS | iOS 27.1 | API 31 |
| Compiled against | iOS 27.3 SDK | API 37.2 |
| State-layer tests | `IngredientsFeatureTests`, `PantryStoreTests`, `IngredientFilterTests` | `IngredientsPresenterTest`, `PantryRepositoryTest`, `IngredientFilterTest` |

Screenshots for merge gate 6 are in [`docs/screenshots/`](docs/screenshots/README.md). A
spec-versus-code audit is in [`docs/audits/`](docs/audits/2026-12-17-spec-vs-code.md).

## Build and test

Release builds send crash and error reports to Firebase Crashlytics. A clone builds and runs without
them. To send your own, put your Firebase project's files at
`ios/HomeBar/Resources/GoogleService-Info.plist` and `android/app/google-services.json`; git ignores
both.

`make help` lists every target. The short version:

```sh
make test              # state-layer tests, both platforms
make ios-test          # iOS only
make android-test      # Android only
make lint              # SwiftLint and ktlint, as CI runs them
make format-android    # let ktlint fix the Kotlin it can
make hooks             # once per clone: reject commits that fail lint and pushes that block a stack
make stack-sync        # update and push the current stack of pull requests
make ios-project       # regenerate HomeBar.xcodeproj after editing project.yml
make clean             # remove isolated build state (never touches IDE caches)
```

CI runs a platform's tests only when a pull request, or a push to `main`, touches that platform or
something both share; see
[the path rules](specs/areas/screenshots-and-ci.md#path-rules).

These use build state isolated from Xcode and Android Studio, so a command-line
run cannot corrupt a GUI build in progress. The underlying commands are below if
you prefer to run them directly.

### iOS

Requires Xcode 27.3 or later, plus the Mac tools in the `Brewfile`:

```sh
brew bundle                # installs xcodegen, hinge and the linters (swiftlint, ktlint)
```

```sh
cd ios
xcodegen generate          # only after editing project.yml
open HomeBar.xcodeproj
```

**First build in Xcode will fail until you approve TCA's macros.** Xcode validates
Swift macro plugins by fingerprint, and TCA pulls in five of them
(`ComposableArchitectureMacros`, `CasePathsMacros`, `DependenciesMacrosPlugin`,
`PerceptionMacros`, `SwiftNavigationMacros`). Build once, then click **Trust & Enable**
on each prompt — or open the red error in the Issue Navigator and use the inline
button. This recurs whenever a macro package version changes.

To skip the prompts on a machine you control (this is the usual CI setting):

```sh
defaults write com.apple.dt.Xcode IDESkipMacroFingerprintValidation -bool YES
```

From the command line the equivalent is a flag:

```sh
xcodebuild test \
  -project HomeBar.xcodeproj \
  -scheme HomeBar \
  -destination 'platform=iOS Simulator,name=iPhone Duo' \
  -skipMacroValidation
```

`project.yml` is the source of truth for project structure; `HomeBar.xcodeproj` is
generated from it and committed so the repo opens without installing
[XcodeGen](https://github.com/yonaskolb/XcodeGen). Regenerate after changing targets,
settings, or packages.

### Android

Requires Android SDK platform 37.2. No JDK setup is needed —
`gradle/gradle-daemon-jvm.properties` pins the build JVM to Java 25 and Gradle
provisions it on first run, so the build does not depend on whatever `JAVA_HOME`
happens to be.

```sh
cd android
./gradlew :app:testDebugUnitTest
./gradlew :app:installDebug
```

`local.properties` is not committed. Create it with your SDK location, or set
`ANDROID_HOME`:

```sh
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
```

## Why the architectures differ

Both platforms use unidirectional data flow, but neither imitates the other. TCA
composes reducers; Circuit composes `@Composable` presenters. Forcing a single shape
onto both would mean writing non-idiomatic Kotlin to look like Swift, which is the
opposite of what this repo is meant to show.

Parity is enforced at the contract, not at the framework: the catalog format
contracts and the shared fixtures must produce identical results on both platforms. See
Constitution Principle III.

## Repository layout

```
ios/                 Xcode project; project.yml is the source of truth
  HomeBar/Sources/   Feature-per-directory
  HomeBarTests/      State-layer tests (Swift Testing)
android/             Gradle project
  app/src/main/      Feature-per-package
  app/src/test/      Presenter tests (JUnit + Turbine)
.specify/            Spec Kit: constitution, templates, workflows
```

Features follow the [Spec Kit flow](https://github.github.io/spec-kit/quickstart.html); how this
project uses it is in [`AGENTS.md`](AGENTS.md).

## Recipe data

There are 105 IBA Official Cocktails. 90 are adapted from the 2023 dataset
[rasmusab/iba-cocktails](https://github.com/rasmusab/iba-cocktails), whose MIT licence covers them, and
15 from [the IBA's site](https://iba-world.com/cocktails/all-cocktails/). The licence is in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md), which both apps also bundle.

HomeBar is not affiliated with or endorsed by the International Bartenders Association.
