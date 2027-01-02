#!/bin/bash
# Capture HomeBar's three screens on the iPhone Duo simulator at each Device Hub pose.
#
# Why this is not one simctl command: simctl has no fold control, and Apple documents no
# command-line or scripting interface for the fold (Xcode 27.3). Device Hub's pose buttons are
# not reachable by UI scripting either: on Xcode 27.3, System Events' `entire contents` returns
# no elements for its window, and a level-by-level walk finds no pose buttons.
#
# So the fold is set with hinge (github.com/artemnovichkov/hinge, MIT), which sends the same
# vendor-defined HID event as Device Hub's hidden hinge slider and confirms the new angle through
# CoreMotion. That event is private and undocumented, so an Xcode update can break it; hinge's
# angle confirmation makes such a break fail loudly rather than capture the wrong pose.
#
# Needs, on the Mac that runs it:
#   - hinge on PATH (`brew bundle` from the repo root installs it), or HINGE=/path/to/hinge.
#     Without it, use --driver manual and click the poses in Device Hub yourself.
#
# --store captures the store listing's screens instead (SCI-040): six scenarios, closed and open,
# with the status bar at 9:41, full battery and signal.
#
# Usage: scripts/capture-duo-screenshots.sh [--app PATH] [--driver hinge|manual]
#                                           [--out DIR] [--store] [--list-displays]
# Run `make ios-screenshots-duo` or `make ios-screenshots-duo-store` to build, install and capture
# in one step.

set -euo pipefail

cd "$(dirname "$0")/.."

DEVICE_NAME="${DEVICE_NAME:-iPhone Duo}"
BUNDLE_ID="${BUNDLE_ID:-com.homebar.HomeBar}"
OUT_DIR="${OUT_DIR:-docs/screenshots}"
DRIVER="${DRIVER:-hinge}"
HINGE="${HINGE:-hinge}"
APP_PATH="${APP_PATH:-}"
SCENARIO_FILE="$PWD/specs/contracts/screenshots/scenarios.json"
STORE_SCENARIOS="ingredient-list-store recipe-list-store recipe-detail-store recipe-detail-store-ready \
recipe-detail-store-ready-dark recipe-list-filter-sheet"
# simctl display ids, confirmed on Xcode 27.3: 1 is the cover (1398x2034 px), 3 the inner
# (2007x2853 px). --list-displays dumps simctl's display enumeration if they ever move.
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

LIST_DISPLAYS=0
STORE=0
while [ $# -gt 0 ]; do
  case "$1" in
    --app) APP_PATH="$2"; shift 2 ;;
    --driver) DRIVER="$2"; shift 2 ;;
    --out) OUT_DIR="$2"; shift 2 ;;
    --store) STORE=1; shift ;;
    --list-displays) LIST_DISPLAYS=1; shift ;;
    -h|--help) sed -n '2,25p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Unknown argument: $1 (try --help)" >&2; exit 2 ;;
  esac
done

die() { echo "error: $*" >&2; exit 1; }

# Device Hub's pose names, lowercased and hyphenated. Each becomes the filename suffix.
if [ "$STORE" = 1 ]; then
  POSTURES="${POSTURES:-closed open}"
  SCREENS="${SCREENS:-$STORE_SCENARIOS}"
else
  POSTURES="${POSTURES:-closed partially-open open}"
  SCREENS="${SCREENS:-recipe-list recipe-detail ingredient-list}"
fi

posture_label() {
  case "$1" in
    closed) echo "${LABEL_CLOSED:-Closed}" ;;
    partially-open) echo "${LABEL_PARTIALLY_OPEN:-Partially Open}" ;;
    open) echo "${LABEL_OPEN:-Open}" ;;
    *) die "unknown posture '$1' (expected closed, partially-open or open)" ;;
  esac
}

posture_hinge() {
  case "$1" in
    closed) echo close ;;
    partially-open) echo half ;;
    open) echo open ;;
  esac
}

posture_display() {
  if [ "$1" = closed ]; then echo "$OUTER_DISPLAY"; else echo "$INNER_DISPLAY"; fi
}

# Sets LAUNCH_ARGS to the debug launch arguments that show `screen` (SCI-038). With --store the
# screen is a scenario id.
set_launch_args() {
  if [ "$STORE" = 1 ]; then
    LAUNCH_ARGS=(-startScenario "$1" -scenarioFile "$SCENARIO_FILE")
    return
  fi
  case "$1" in
    recipe-list) LAUNCH_ARGS=(-startDestination recipes) ;;
    recipe-detail) LAUNCH_ARGS=(-startRecipe "$RECIPE_ID") ;;
    ingredient-list) LAUNCH_ARGS=(-startDestination ingredients) ;;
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

# --- the fold ----------------------------------------------------------------------

set_posture() {
  local posture="$1" label
  label="$(posture_label "$posture")"
  case "$DRIVER" in
    hinge)
      # -t 5: wait up to 5 s for CoreMotion to report the new angle, and fail if it does not.
      "$HINGE" -d "$UDID" -t 5 "$(posture_hinge "$posture")" >/dev/null \
        || die "hinge could not set $label; is the Xcode version newer than hinge supports?"
      ;;
    manual)
      printf 'In Device Hub, click "%s" below the %s, then press Return... ' "$label" "$DEVICE_NAME"
      read -r _ </dev/tty
      ;;
    *) die "unknown driver '$DRIVER' (hinge or manual)" ;;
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

# Rewrite PNGs without their alpha channel, which App Store Connect refuses. simctl writes one even
# though every pixel is opaque, so no color changes.
drop_alpha() {
  xcrun swift - "$@" <<'SWIFT'
import Foundation
import ImageIO

for path in CommandLine.arguments.dropFirst() {
  let url = URL(fileURLWithPath: path) as CFURL
  guard let source = CGImageSourceCreateWithURL(url, nil),
    let image = CGImageSourceCreateImageAtIndex(source, 0, nil),
    let context = CGContext(
      data: nil, width: image.width, height: image.height, bitsPerComponent: 8, bytesPerRow: 0,
      space: image.colorSpace ?? CGColorSpace(name: CGColorSpace.sRGB)!,
      bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue
    )
  else { fatalError("could not read \(path)") }
  context.draw(image, in: CGRect(x: 0, y: 0, width: image.width, height: image.height))
  guard let opaque = context.makeImage(),
    let output = CGImageDestinationCreateWithURL(url, "public.png" as CFString, 1, nil)
  else { fatalError("could not write \(path)") }
  CGImageDestinationAddImage(output, opaque, nil)
  guard CGImageDestinationFinalize(output) else { fatalError("could not write \(path)") }
}
SWIFT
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

if [ "$DRIVER" = hinge ]; then
  command -v "$HINGE" >/dev/null 2>&1 \
    || die "hinge not found; run brew bundle from the repo root, set HINGE, or use --driver manual"
fi
mkdir -p "$OUT_DIR"

if [ "$STORE" = 1 ]; then
  trap 'xcrun simctl status_bar "$UDID" clear || true' EXIT
  xcrun simctl status_bar "$UDID" override --time 9:41 --batteryState charged --batteryLevel 100 \
    --wifiBars 3 --cellularBars 4
fi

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
    set_launch_args "$screen"
    xcrun simctl launch "$UDID" "$BUNDLE_ID" "${LAUNCH_ARGS[@]}" >/dev/null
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

if [ "$STORE" = 1 ] && [ "${#captured[@]}" -gt 0 ]; then
  drop_alpha "${captured[@]}" || die "could not remove the alpha channel"
fi

echo
echo "${#captured[@]} captured, ${#blank[@]} blank."
if [ "${#blank[@]}" -gt 0 ]; then
  echo "A blank image means the pose did not change or the display id is wrong for that pose." >&2
  echo "Check Device Hub shows the pose, then run --list-displays." >&2
  exit 1
fi
