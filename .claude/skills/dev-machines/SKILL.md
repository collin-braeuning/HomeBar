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

**The emulator cannot boot on this machine, and Android capture does not belong here
(verified 2026-12-19).** Booting `Medium_Phone_API_37.0` clears the hypervisor, system, GPU
and disk checks and then exits 1:

```
ERROR | x86_64 emulation currently requires hardware acceleration!
CPU acceleration status: Android Emulator hypervisor driver is not installed on this machine
```

That is the OS change: no VM acceleration is configured. Fixing it means installing the
Android Emulator Hypervisor Driver through the SDK Manager, or enabling Windows Hypervisor
Platform in Windows Features — an admin install, and the second needs a reboot. **Do not do
either, and do not ask Collin to.** It is unnecessary: the Mac already has the
`HomeBar_API37` AVD that `docs/screenshots/README.md` names, it is arm64 so it needs no
x86 acceleration, and every gate 6 Android shot in the repo was captured there. Android
capture is a Mac job.

So the split is **not** "each machine does its own platform end to end". It is:

| | Mac | Windows |
|---|---|---|
| iOS build, test, capture | yes | never |
| Android unit tests | yes | yes — this is the useful half |
| Android install + screenshots | yes | blocked, and not worth unblocking |

Windows' value is a **second, independent** Android test run on a different JDK (JBR 25 here,
Temurin 25 in CI), from its own clone rather than a worktree. On 2026-12-19 it independently
reproduced 14 suites / 139 tests / 0 failures at `548393d`, which is what makes a green run
mean something. Keep using it for that.

One trap when handing it a SHA: `git rev-list --count <their-base>..HEAD` is the number they
will fast-forward, and it is **not** the number of commits you just pushed. Quote the SHA and
let them count, or count from their base, not from your remote-tracking branch.
