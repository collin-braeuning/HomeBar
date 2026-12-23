---
name: "dev-machines"
description: "Which machine HomeBar work runs on: cloud sessions for specs, code and PRs; the Windows PC for Android Studio, the emulator, Android tests and screenshots; the MacBook Air only for Xcode, the iOS simulator, iOS tests and screenshots. Read before building, running tests, launching a simulator or emulator, taking screenshots, or starting a session on another machine."
user-invocable: false
---

# Development machines

HomeBar work is split across three places. Pick the one that matches the step,
and hand off a step that needs a machine rather than doing it where you are.

| Where | Use it for | Don't use it for |
|---|---|---|
| Cloud sessions | Specs (the Spec Kit skills in `.claude/skills/` run here), code changes on both platforms, reviews, PRs | Anything that needs Xcode, a simulator, Android Studio or an emulator |
| Windows PC (`CollinsDesktop`) | Android Studio, the Android emulator, Android tests, Android screenshots | iOS work |
| MacBook Air (`Collins-MacBook-Air`) | Xcode, the iOS simulator, iOS tests, iOS screenshots | Android Studio, the emulator, long-running Claude sessions (it has limited RAM) |

Prefer the cloud. Use a machine only for the step that needs it (build, test,
simulator or emulator, screenshot), then come back to the cloud for edits and PRs.

## Mac setup

On the Mac, run `brew bundle` from the HomeBar clone. The `Brewfile` installs
xcodegen, which `make ios-project` uses to generate the Xcode project, and
[hinge](https://github.com/artemnovichkov/hinge), which `make ios-screenshots-duo`
uses to fold the iPhone Duo simulator. Homebrew needs current Command Line Tools
even with Xcode installed: if `brew` says they are outdated or missing, run
`sudo xcode-select --install`, or install "Command Line Tools for Xcode <macOS version>"
with `softwareupdate`, then `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer`
so builds keep using Xcode.

## CI runner on the Mac

The `iOS state-layer tests` job runs on a self-hosted GitHub Actions runner on the
MacBook Air, as its own standard macOS user (`ghrunner`, label `homebar-mac`).
Setup, guards and how to switch back to the hosted image are in
`docs/ci/self-hosted-runner.md`. Don't change the job's `if:` guard or add
`pull_request_target` to any workflow: the repo is public, and those keep fork
code off the Mac.

## Reaching the machines

Both machines are connected with Claude Code Remote Control, each from its
HomeBar clone.

- A machine is reachable only while its `claude remote-control` window stays
  open. If a machine doesn't show up, that window was closed; ask Collin to
  start it again.
- Running `/remote-control` inside an interactive session exposes only that one
  session, not the machine. To start new sessions on a machine, it has to be
  running `claude remote-control` from the HomeBar folder.

## Windows PC setup

These steps worked on `CollinsDesktop` (Dec 2026). Use them if it needs to be
set up again.

1. Install Git for Windows.
2. In PowerShell: `irm https://claude.ai/install.ps1 | iex`
3. If the installer warns that `%USERPROFILE%\.local\bin` isn't on PATH, add it
   to the user PATH. That folder holds `claude.exe`.
4. Open a new terminal so the PATH change applies.
5. Run `claude` once to sign in.
6. `cd` into the HomeBar clone.
7. Run `claude remote-control` and leave that window open.

The Makefile targets need bash. On Windows, run the Android commands from the
README inside `android/` with `gradlew.bat` instead of `./gradlew`.

### Nothing is on PATH (verified Dec 2026)

`java`, `adb` and `emulator` all work on `CollinsDesktop`, but **none of them is on
PATH**, and `JAVA_HOME`, `ANDROID_HOME` and `ANDROID_SDK_ROOT` are all unset. Any
command or script that calls them bare will fail. Use the full paths, or set the
variable for the one command:

| Tool | Full path | Version seen |
|---|---|---|
| JDK | `C:\Program Files\Android\Android Studio\jbr` | OpenJDK 25.0.4.1 |
| `adb` | `C:\Users\braeu\AppData\Local\Android\Sdk\platform-tools\adb.exe` | 1.0.41 / 37.0.3 |
| SDK | `C:\Users\braeu\AppData\Local\Android\Sdk` | from `android\local.properties` |

`gradlew.bat` itself works once `JAVA_HOME` is set to the Android Studio JBR for that
invocation. `gradlew.bat test` produces only the `testDebugUnitTest` variant's results;
read counts from `app\build\test-results\testDebugUnitTest\*.xml`, never from the
exit code. Baseline on 2026-12-18: 12 suites, 126 tests, 0 failures.

A harmless Robolectric warning about `System::load` native access appears under JDK 25.
It is not a failure; don't chase it unless a test actually breaks on it.

**The emulator boots and is hardware-accelerated (verified 2026-12-19).** An earlier note
here said it couldn't boot and that Android capture belonged on the Mac. That was true only
until BIOS virtualization (SVM) was turned on. Since then, `emulator -accel-check` reports
`WHPX(10.0.26200) is installed and usable`, which means Windows Hypervisor Platform is on.
Reading the feature state directly needs elevation, but the accel check is enough.
`Medium_Phone_API_37.0` (API 37, x86_64) boots, appears in `adb devices` as `emulator-5554`,
and adb screenshots work. Don't install the hypervisor driver; WHPX is the accelerator in use.

So each machine does its own platform again:

| | Mac | Windows |
|---|---|---|
| iOS build, test, simulator, capture | yes | never |
| Android unit tests | no | yes |
| Android install, emulator walks, screenshots | no | yes |

Running the app on the emulator from a session:

- `emulator` isn't on PATH either: `C:\Users\braeu\AppData\Local\Android\Sdk\emulator\emulator.exe`.
- A fresh worktree has no `android\local.properties`. Copy it from the main clone, where it is
  gitignored.
- `gradlew.bat :app:assembleDebug` builds a debuggable APK, so
  `adb exec-out run-as com.homebar cat databases/pantry.db` reads the Room store. Run
  `am force-stop` first and copy `-wal` and `-shm` as well, or recent writes are missing.
- The emulator has no `sqlite3` and the PC has no Python. Node 26 is on PATH and has
  `node:sqlite` built in, so open pulled databases with that.
- In Git Bash, export `MSYS_NO_PATHCONV=1` before any `adb` call that takes a device path such
  as `/sdcard/...`, or Git Bash rewrites the path. Use `exec-out` for binary output and Bash
  redirection, not PowerShell's, which corrupts binary data.
- `docs/screenshots/README.md` names the Mac's `HomeBar_API37` AVD as the capture device.
  Before recapturing here, match that device or record the change.

Windows also gives an independent Android test run on a different JDK (JBR 25 here, Temurin 25
in CI). On 2026-12-19 it reproduced 14 suites / 139 tests / 0 failures at `548393d`.

One trap when handing it a SHA: `git rev-list --count <their-base>..HEAD` is the number they
will fast-forward, and it is **not** the number of commits you just pushed. Quote the SHA and
let them count, or count from their base, not from your remote-tracking branch.
