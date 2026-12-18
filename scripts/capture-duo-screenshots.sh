#!/bin/bash
# Capture HomeBar's three screens on the iPhone Duo simulator at each Device Hub pose.
#
# Why this is not one simctl command: simctl has no fold control, and Apple documents no
# command-line or scripting interface for the fold (Xcode 27.3). The only public control is
# Device Hub's three pose buttons below the bezel -- Closed, Partially Open, Open
# ("Interacting with your app in Device Hub", developer.apple.com). This script presses those
# buttons through macOS UI scripting, then screenshots the display that pose lights.
#
# Third-party CLIs (hinge, duoctl, devicehubctl) fold the simulator by posting a private,
# undocumented HID event. They are deliberately not used: they need an install, and a private
# event can stop working on any Xcode update without failing loudly.
#
# Needs, on the Mac that runs it:
#   - Accessibility permission for the app running this script (Terminal, iTerm, or Claude),
#     in System Settings > Privacy & Security > Accessibility. macOS also asks once to let it
#     control "System Events". Without these, use --driver manual and click the poses yourself.
#   - Device Hub showing the iPhone Duo's screen, so the pose buttons exist to be pressed.
#
# Usage: scripts/capture-duo-screenshots.sh [--app PATH] [--driver devicehub|manual]
#                                           [--out DIR] [--dump-ui] [--list-displays]
# Run `make ios-screenshots-duo` to build, install and capture in one step.

set -euo pipefail

cd "$(dirname "$0")/.."

DEVICE_NAME="${DEVICE_NAME:-iPhone Duo}"
BUNDLE_ID="${BUNDLE_ID:-com.homebar.HomeBar}"
OUT_DIR="${OUT_DIR:-docs/screenshots}"
DRIVER="${DRIVER:-devicehub}"
APP_PATH="${APP_PATH:-}"
# Device Hub's pose names, lowercased and hyphenated. Each becomes the filename suffix.
POSTURES="${POSTURES:-closed partially-open open}"
SCREENS="${SCREENS:-recipe-list recipe-detail ingredient-list}"
# simctl display ids. A third-party write-up reports the cover as 1 and the inner as 3 on
# Xcode 27.2; run with --list-displays to confirm on this Mac and override if they differ.
OUTER_DISPLAY="${OUTER_DISPLAY:-1}"
INNER_DISPLAY="${INNER_DISPLAY:-3}"
# The screen is black for a few seconds after a pose change: measured on Xcode 27.3 at 2-4 s
# for Open and Partially Open and 5-7 s for Closed. The script polls for a lit screen rather
# than sleeping a fixed time, and gives up after these timeouts.
FOLD_TIMEOUT="${FOLD_TIMEOUT:-20}"      # seconds to wait for the display to light after a pose
LAUNCH_SECONDS="${LAUNCH_SECONDS:-4}"   # after launch, before the first screenshot attempt
SHOT_TIMEOUT="${SHOT_TIMEOUT:-10}"      # seconds to keep retrying a black screenshot
RECIPE_ID="${RECIPE_ID:-}"
CATALOG="ios/HomeBar/Resources/catalog.json"

DUMP_UI=0
LIST_DISPLAYS=0
while [ $# -gt 0 ]; do
  case "$1" in
    --app) APP_PATH="$2"; shift 2 ;;
    --driver) DRIVER="$2"; shift 2 ;;
    --out) OUT_DIR="$2"; shift 2 ;;
    --dump-ui) DUMP_UI=1; shift ;;
    --list-displays) LIST_DISPLAYS=1; shift ;;
    -h|--help) sed -n '2,24p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Unknown argument: $1 (try --help)" >&2; exit 2 ;;
  esac
done

die() { echo "error: $*" >&2; exit 1; }

posture_label() {
  case "$1" in
    closed) echo "${LABEL_CLOSED:-Closed}" ;;
    partially-open) echo "${LABEL_PARTIALLY_OPEN:-Partially Open}" ;;
    open) echo "${LABEL_OPEN:-Open}" ;;
    *) die "unknown posture '$1' (expected closed, partially-open or open)" ;;
  esac
}

posture_display() {
  if [ "$1" = closed ]; then echo "$OUTER_DISPLAY"; else echo "$INNER_DISPLAY"; fi
}

screen_args() {
  case "$1" in
    recipe-list) echo "-startDestination recipes" ;;
    recipe-detail) echo "-startRecipe $RECIPE_ID" ;;
    ingredient-list) echo "-startDestination ingredients" ;;
    *) die "unknown screen '$1'" ;;
  esac
}

# --- the simulator ------------------------------------------------------------

resolve_udid() {
  xcrun simctl list devices --json | python3 -I -c '
import json, sys
name = sys.argv[1]
devices = [d for runtime in json.load(sys.stdin)["devices"].values() for d in runtime
           if d.get("name") == name and d.get("isAvailable", True)]
booted = [d for d in devices if d.get("state") == "Booted"]
pick = booted or devices
if len(booted) > 1:
    sys.exit("more than one %r is booted; shut one down or set UDID" % name)
if not pick:
    sys.exit("no simulator named %r; create one in Device Hub or set DEVICE_NAME" % name)
print(pick[0]["udid"])
' "$DEVICE_NAME"
}

UDID="${UDID:-$(resolve_udid)}"
echo "Device: $DEVICE_NAME ($UDID)"

if ! xcrun simctl list devices | grep -q "$UDID) (Booted)"; then
  echo "Booting $DEVICE_NAME..."
  xcrun simctl boot "$UDID"
  xcrun simctl bootstatus "$UDID" -b >/dev/null
fi

if [ "$LIST_DISPLAYS" = 1 ]; then
  xcrun simctl io "$UDID" enumerate
  exit 0
fi

# --- Device Hub UI scripting ---------------------------------------------------

DEVICEHUB_APP="$(dirname "$(xcode-select -p)")/Applications/DeviceHub.app"

# Prints every button-like element in Device Hub's windows, so the pose buttons' real labels
# can be read when a click finds nothing. Labels are matched against AXTitle, AXDescription,
# AXHelp and AXIdentifier.
DUMP_SCRIPT='
on run argv
  set out to ""
  tell application "System Events"
    if not (exists process "DeviceHub") then return "Device Hub is not running."
    tell process "DeviceHub"
      repeat with w in windows
        set out to out & "WINDOW: " & (name of w as text) & linefeed
        repeat with e in (entire contents of w)
          try
            set r to role of e
            if r is in {"AXButton", "AXRadioButton", "AXCheckBox", "AXSlider"} then
              set n to ""
              set d to ""
              set h to ""
              set i to ""
              try
                set n to name of e as text
              end try
              try
                set d to description of e as text
              end try
              try
                set h to help of e as text
              end try
              try
                set i to value of attribute "AXIdentifier" of e as text
              end try
              set out to out & "  " & r & " | title=" & n & " | desc=" & d & " | help=" & h & " | id=" & i & linefeed
            end if
          end try
        end repeat
      end repeat
    end tell
  end tell
  return out
end run'

# Clicks the first button whose title, description, help or identifier equals argv[1],
# preferring windows whose title contains argv[2] (the device name).
CLICK_SCRIPT='
on run argv
  set wanted to item 1 of argv
  set deviceName to item 2 of argv
  tell application "System Events"
    if not (exists process "DeviceHub") then return "no-process"
    tell process "DeviceHub"
      set preferred to {}
      set others to {}
      repeat with w in windows
        set t to ""
        try
          set t to name of w as text
        end try
        if t contains deviceName then
          set end of preferred to w
        else
          set end of others to w
        end if
      end repeat
      repeat with w in (preferred & others)
        repeat with e in (entire contents of w)
          try
            if role of e is in {"AXButton", "AXRadioButton", "AXCheckBox"} then
              set labels to {}
              try
                set end of labels to (name of e as text)
              end try
              try
                set end of labels to (description of e as text)
              end try
              try
                set end of labels to (help of e as text)
              end try
              try
                set end of labels to (value of attribute "AXIdentifier" of e as text)
              end try
              if labels contains wanted then
                click e
                return "clicked"
              end if
            end if
          end try
        end repeat
      end repeat
    end tell
  end tell
  return "not-found"
end run'

explain_osascript_error() {
  case "$1" in
    *assistive*|*-1719*|*-25211*|*"not allowed"*|*-1743*)
      cat >&2 <<EOF
error: macOS refused UI scripting of Device Hub.
  Give the app running this script (Terminal, iTerm or Claude) Accessibility permission in
  System Settings > Privacy & Security > Accessibility, and allow it to control
  "System Events" if asked. Or rerun with --driver manual and click each pose yourself.
EOF
      ;;
    *) echo "error: osascript failed: $1" >&2 ;;
  esac
  exit 1
}

open_devicehub() {
  [ -d "$DEVICEHUB_APP" ] || die "Device Hub not found at $DEVICEHUB_APP (is xcode-select pointing at Xcode 27?)"
  open -a "$DEVICEHUB_APP"
  sleep 2
}

if [ "$DUMP_UI" = 1 ]; then
  open_devicehub
  if ! out=$(osascript -e "$DUMP_SCRIPT" 2>&1); then explain_osascript_error "$out"; fi
  printf '%s\n' "$out"
  exit 0
fi

set_posture() {
  local posture="$1" label
  label="$(posture_label "$posture")"
  case "$DRIVER" in
    devicehub)
      local out
      if ! out=$(osascript -e "$CLICK_SCRIPT" "$label" "$DEVICE_NAME" 2>&1); then
        explain_osascript_error "$out"
      fi
      case "$out" in
        clicked) ;;
        no-process) die "Device Hub is not running" ;;
        *)
          cat >&2 <<EOF
error: no "$label" button in Device Hub.
  Select $DEVICE_NAME in Device Hub's sidebar so its screen and the three pose buttons below
  the bezel are showing (View > Show Bezels if they are hidden), then rerun.
  If they are showing, run: scripts/capture-duo-screenshots.sh --dump-ui
  and set LABEL_CLOSED, LABEL_PARTIALLY_OPEN or LABEL_OPEN to the label it prints.
EOF
          exit 1
          ;;
      esac
      ;;
    manual)
      printf 'In Device Hub, click "%s" below the %s, then press Return... ' "$label" "$DEVICE_NAME"
      read -r _ </dev/tty
      ;;
    *) die "unknown driver '$DRIVER' (devicehub or manual)" ;;
  esac
}

# --- images ----------------------------------------------------------------------

# Exit 0 if the PNG is all but black, 1 if it shows something. A screenshot of a display that
# is off -- the inner screen while closed, or the wrong display id -- comes back black rather
# than failing. Any error reading the image stops the run, so it is never mistaken for "lit".
is_blank() {
  local dir verdict
  dir="$(mktemp -d)"
  sips -s format bmp -Z 48 "$1" --out "$dir/shot.bmp" >/dev/null 2>&1 \
    || { rm -rf "$dir"; die "sips could not read $1"; }
  verdict="$(python3 -I - "$dir/shot.bmp" <<'PY'
import struct, sys
data = open(sys.argv[1], "rb").read()
offset = struct.unpack_from("<I", data, 10)[0]
step = struct.unpack_from("<H", data, 28)[0] // 8
pixels = data[offset:]
brightest = max((max(pixels[i:i + 3]) for i in range(0, len(pixels) - 2, step)), default=0)
print("blank" if brightest <= 16 else "lit")
PY
)" || true
  rm -rf "$dir"
  case "$verdict" in
    blank) return 0 ;;
    lit) return 1 ;;
    *) die "could not check $1 for a black image" ;;
  esac
}

# Screenshot `display` into `file`, retrying once a second while the image is black, for up to
# `timeout` seconds. Returns 1 if it is still black at the end, leaving the last image in place.
capture_lit() {
  local display="$1" file="$2" timeout="$3" waited=0
  while :; do
    xcrun simctl io "$UDID" screenshot --type=png --display="$display" "$file" >/dev/null 2>&1 \
      || die "screenshot of display $display failed; run --list-displays and set OUTER_DISPLAY / INNER_DISPLAY"
    if ! is_blank "$file"; then return 0; fi
    [ "$waited" -ge "$timeout" ] && return 1
    sleep 1
    waited=$((waited + 1))
  done
}

# --- run -------------------------------------------------------------------------

if [ -z "$RECIPE_ID" ]; then
  RECIPE_ID="$(python3 -I -c 'import json,sys; print(json.load(open(sys.argv[1]))["recipes"][0]["id"])' "$CATALOG")"
fi

if [ -n "$APP_PATH" ]; then
  [ -d "$APP_PATH" ] || die "no app at $APP_PATH"
  echo "Installing $APP_PATH"
  xcrun simctl install "$UDID" "$APP_PATH"
fi
xcrun simctl get_app_container "$UDID" "$BUNDLE_ID" >/dev/null 2>&1 \
  || die "$BUNDLE_ID is not installed on $DEVICE_NAME; run make ios-screenshots-duo, or pass --app"

[ "$DRIVER" = devicehub ] && open_devicehub
mkdir -p "$OUT_DIR"

captured=()
blank=()
for posture in $POSTURES; do
  echo "Pose: $(posture_label "$posture")"
  set_posture "$posture"
  display="$(posture_display "$posture")"
  probe="$(mktemp -d)/probe.png"
  if capture_lit "$display" "$probe" "$FOLD_TIMEOUT"; then
    echo "  display $display lit"
  else
    echo "  display $display still black after ${FOLD_TIMEOUT}s; capturing anyway" >&2
  fi
  rm -rf "$(dirname "$probe")"
  for screen in $SCREENS; do
    file="$OUT_DIR/ios_iphone-duo_${screen}-${posture}.png"
    xcrun simctl terminate "$UDID" "$BUNDLE_ID" >/dev/null 2>&1 || true
    # shellcheck disable=SC2046  # screen_args is deliberately word-split into arguments
    xcrun simctl launch "$UDID" "$BUNDLE_ID" $(screen_args "$screen") >/dev/null
    sleep "$LAUNCH_SECONDS"
    lit=1
    capture_lit "$display" "$file" "$SHOT_TIMEOUT" || lit=0
    size="$(sips -g pixelWidth -g pixelHeight "$file" | awk '/pixel/ {printf "%s%s", sep, $2; sep="x"}')"
    if [ "$lit" = 0 ]; then
      blank+=("$file")
      echo "  BLANK  $file ($size)"
    else
      captured+=("$file")
      echo "  ok     $file ($size)"
    fi
  done
done

echo
echo "${#captured[@]} captured, ${#blank[@]} blank."
if [ "${#blank[@]}" -gt 0 ]; then
  echo "A blank image means the pose did not change or the display id is wrong for that pose." >&2
  echo "Check Device Hub shows the pose, then run --list-displays." >&2
  exit 1
fi
