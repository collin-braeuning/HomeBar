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
