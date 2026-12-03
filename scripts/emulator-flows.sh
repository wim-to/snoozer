#!/bin/bash
# The emulator tests (docs/testing.md, "Emulator tests"): installs the debug APK on a running
# emulator and walks through the app the way a person does, keeping a screenshot of every step and
# a video. Run from the repository root with one emulator attached:
#
#   bash scripts/emulator-flows.sh [path/to/app-debug.apk] [out-dir]
#
# Results land in out-dir (default emulator-out): results.tsv, README.md, shots/*.png and *.xml
# (the screen as uiautomator sees it), video/*.mp4 and logcat.txt. Exits 1 when a check failed or
# the app crashed.
#
# The helpers at the top work for every app. The part under "App flows" is Snoozer's own: add a flow
# for every fix a person can see.

set -u
APK=${1:-$(ls app/build/outputs/apk/debug/*.apk | head -1)}
OUT=${2:-emulator-out}
# The debug build's package: appId in app/build.gradle.kts plus ".debug".
PKG="$(sed -n 's/^val appId = "\(.*\)"$/\1/p' app/build.gradle.kts).debug"
UI="python3 scripts/emulator_ui.py"

mkdir -p "$OUT/shots" "$OUT/video"
: > "$OUT/results.tsv"
FLOW=start

log() { echo "[$(date +%H:%M:%S)] $*"; }

# result STATUS STEP DETAIL [SCREENSHOT]
result() {
  printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$FLOW" "$2" "$3" "${4:-}" >> "$OUT/results.tsv"
  log "$1 [$FLOW] $2: $3"
}

dump() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" > /dev/null 2>&1
}

# shot NAME: the screen and what uiautomator sees, as shots/NAME.png and shots/NAME.xml.
shot() {
  adb exec-out screencap -p > "$OUT/shots/$1.png"
  dump
  cp "$OUT/ui.xml" "$OUT/shots/$1.xml"
}

# tap LABEL [--contains]: taps the item with this text or description; false when it isn't there.
tap() {
  dump
  local at
  at=$($UI find "$OUT/ui.xml" "$@") || return 1
  adb shell input tap $at
  sleep 1.5
}

# check_tap STEP LABEL [--contains]
check_tap() {
  local step=$1; shift
  if tap "$@"; then
    shot "$FLOW-$step"
    result OK "$step" "tapped $1" "$FLOW-$step.png"
  else
    shot "$FLOW-$step-missing"
    result FAIL "$step" "not on screen: $1" "$FLOW-$step-missing.png"
  fi
}

# check_text STEP TEXT [SECONDS]: the text is on screen, within SECONDS (default 5); says how long it took.
check_text() {
  local start=$SECONDS limit=${3:-5}
  while :; do
    dump
    if $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
      shot "$FLOW-$1"
      result OK "$1" "shows $2 after $((SECONDS - start)) s" "$FLOW-$1.png"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 0.5
  done
  shot "$FLOW-$1"
  result FAIL "$1" "doesn't show $2 within $limit s" "$FLOW-$1.png"
}

# pref FILE KEY: a string the app keeps in files/datastore/FILE (a Preferences DataStore).
pref() {
  adb exec-out run-as "$PKG" cat "files/datastore/$1" > "$OUT/prefs.pb" 2> /dev/null
  $UI pref "$OUT/prefs.pb" "$2"
}

back() { adb shell input keyevent KEYCODE_BACK; sleep 1.2; }

# start_app: (re)starts the app from scratch, as tapping its icon after it was closed.
start_app() {
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$ACT" > /dev/null
  sleep 3
}

# rotate 0|1: portrait (0) or landscape (1).
rotate() {
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation "$1"
  sleep 3
}

rec_start() {
  adb shell screenrecord --bit-rate 6000000 --time-limit 170 "/sdcard/$1.mp4" &
  REC_PID=$!
  sleep 1
}

rec_stop() {
  adb shell pkill -INT screenrecord
  wait "$REC_PID" 2> /dev/null
  sleep 2
  adb pull "/sdcard/$1.mp4" "$OUT/video/" > /dev/null 2>&1
}

log "Installing $APK ($PKG)"
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
# A fixed clock in the status bar, so screenshots only differ where the app does.
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter > /dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 > /dev/null
adb install -r -g "$APK" || { result FAIL install "adb install failed"; exit 1; }
ACT=$(adb shell cmd package resolve-activity --brief "$PKG" | tail -1 | tr -d '\r')
adb logcat -c

# ================================================================== App flows
# Snoozer's own checks. They start without notification access, as a fresh install is, and then
# grant it the way a person would in the system settings (here with `cmd notification
# allow_listener`, because the emulator test can't tap through the system's own screens).
# Not reachable from the app's screens, so not covered: the Quick Settings tile, the launcher
# shortcut, the Tasker plug-in and the Android 15 mode (the emulator runs Android 14); see
# docs/testing.md, "Emulator tests".

# check_gone STEP TEXT [SECONDS]: the text is no longer on screen, within SECONDS (default 5).
check_gone() {
  local start=$SECONDS limit=${3:-5}
  while :; do
    dump
    if ! $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
      shot "$FLOW-$1"
      result OK "$1" "no longer shows $2 after $((SECONDS - start)) s" "$FLOW-$1.png"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 0.5
  done
  shot "$FLOW-$1"
  result FAIL "$1" "still shows $2 after $limit s" "$FLOW-$1.png"
}

# scroll_to LABEL [--contains]: scrolls the list up until the item is on screen (above y = 1500).
scroll_to() {
  local i at
  for i in $(seq 1 24); do
    dump
    if at=$($UI find "$OUT/ui.xml" "$@") && [ "${at#* }" -lt 1500 ]; then
      return 0
    fi
    # Slow, short swipes: no fling, so the item stops where we can see it.
    adb shell input swipe 540 1700 540 1200 700
    sleep 1
  done
  return 1
}

# check_scroll_tap STEP LABEL [--contains]: scrolls to the item, then check_tap.
check_scroll_tap() {
  scroll_to "${@:2}"
  check_tap "$@"
}

# check_shade STEP present|absent TEXT [SECONDS]: whether a notification with this text is in the
# notification shade (what `dumpsys notification` lists), within SECONDS (default 10).
check_shade() {
  local start=$SECONDS limit=${4:-10} found
  while :; do
    if adb shell dumpsys notification --noredact | grep -qF "$3"; then found=present; else found=absent; fi
    if [ "$found" = "$2" ]; then
      result OK "$1" "the notification \"$3\" is $2 after $((SECONDS - start)) s"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 1
  done
  result FAIL "$1" "the notification \"$3\" is not $2 within $limit s"
}

# check_posted STEP present|absent TAG [SECONDS]: the test notification posted with TAG is (or is
# not) among the active notifications (`cmd notification list`), within SECONDS (default 10).
check_posted() {
  local start=$SECONDS limit=${4:-10} found
  while :; do
    if adb shell cmd notification list | grep -qF "|$3|"; then found=present; else found=absent; fi
    if [ "$found" = "$2" ]; then
      result OK "$1" "the test notification is $2 after $((SECONDS - start)) s"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 1
  done
  # Keep what Android reported, so a failure can be looked into.
  { echo "== cmd notification list"; adb shell cmd notification list
    echo "== dumpsys notification --noredact"; adb shell dumpsys notification --noredact; } \
    > "$OUT/$FLOW-$1-notifications.txt" 2>&1
  result FAIL "$1" "the test notification is not $2 within $limit s"
}

# ------------------------------------------------------------------ start (no notification access yet)
FLOW=start
start_app
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null
check_text opens "Notification access needed" 30
check_text explains "Grant notification access to start snoozing."
check_tap open-guide "Allow access"
check_text guide "Why is this needed?" 10
check_text how "How to enable it"
scroll_to "Your privacy"
check_text privacy "Your privacy"
# Turning the phone keeps the screen.
rotate 1
check_text landscape "Notification access"
rotate 0
check_text portrait "Notification access"
back
check_text back-home "Notification access needed" 10

# ------------------------------------------------------------------ settings
FLOW=settings
rec_start settings
check_tap open "Settings"
check_text title "While snoozing" 10
check_text toast-switch "Enable toast notification"
# A switch, on and off again.
check_tap toast-on "Enable toast notification" --contains
check_tap toast-off "Enable toast notification" --contains
scroll_to "Requires Android 15 or newer" --contains
check_text mode-unsupported "Requires Android 15 or newer"
# Follow Bedtime: without the one-time adb setup it says so, and shows the steps.
scroll_to "Follow Bedtime"
check_text bedtime "Experimental: only tested on Pixel phones"
# The emulator already allows reading Bedtime, so it says Bedtime is off and keeps the steps folded.
check_text bedtime-status "Bedtime is off right now." 10
check_tap open-steps "One-time setup"
check_text bedtime-steps "Build number seven times"
check_tap fold-steps "One-time setup"
check_gone steps-hidden "Build number seven times"
# The shortcut and Tasker guides open and close.
check_scroll_tap open-tile "Quick Settings tile"
check_text tile-steps "Swipe down twice from the top of the screen"
check_scroll_tap open-tasker-steps "Add the Snoozer action"
check_text tasker-steps "Plugin"
rec_stop settings
# Theme.
check_scroll_tap theme-light "Light"
check_text light-applied "Appearance"
check_tap theme-dark "Dark"
check_text dark-applied "Appearance"
check_tap theme-system "System"
check_text system-applied "Appearance"
back
check_text back-home "Notification access needed" 10

# ------------------------------------------------------------------ snoozing (with notification access)
# Give Snoozer notification access, then snooze a real notification and bring it back.
FLOW=snooze
adb shell cmd notification allow_listener "$PKG/io.github.impca201.snoozer.service.SnoozeListenerService" > /dev/null
start_app
check_text access-granted "Notifications are on" 30
# The shell needs permission to post a notification on Android 13 and newer.
adb shell pm grant com.android.shell android.permission.POST_NOTIFICATIONS 2>/dev/null || true
# One quoted string: adb shell joins its arguments, so a title with a space would otherwise become the tag.
adb shell "cmd notification post -t 'Emulator test' emutag 'Hello from the emulator tests'" > "$OUT/post.txt" 2>&1
check_posted notification-in-shade present emutag
# The optional "Snoozing notifications" notification.
check_tap open-settings "Settings"
check_tap indicator-on "Show persistent notification" --contains
back
rec_start snooze
check_tap snooze "Snooze"
check_text snoozed "All notifications snoozed" 10
check_posted notification-hidden absent emutag
check_shade indicator-shown present "New notifications are put aside until you unsnooze."
# Turning the phone keeps the state.
rotate 1
check_text landscape-keeps-snoozing "All notifications snoozed"
rotate 0
check_text portrait-keeps-snoozing "All notifications snoozed"
check_tap unsnooze "Unsnooze"
check_text unsnoozed "Notifications are on" 10
check_posted notification-back present emutag 15
check_shade indicator-gone absent "New notifications are put aside until you unsnooze."
rec_stop snooze
check_tap reopen-settings "Settings"
check_tap indicator-off "Show persistent notification" --contains
back

# ------------------------------------------------------------------ dark theme
FLOW=dark
adb shell cmd uimode night yes
sleep 3
check_text opens "Notifications are on" 10
check_tap snooze "Snooze"
check_text snoozed "All notifications snoozed" 10
check_tap unsnooze "Unsnooze"
check_text unsnoozed "Notifications are on" 10
adb shell cmd uimode night no
sleep 2

# ------------------------------------------------------------------ largest text
# Nothing may fall off the screen with the biggest font size: the toggle and the settings stay reachable.
FLOW=large-text
adb shell settings put system font_scale 2.0
start_app
check_text opens "Notifications are on" 20
check_tap snooze "Snooze"
check_text snoozed "All notifications snoozed" 10
check_tap unsnooze "Unsnooze"
check_text unsnoozed "Notifications are on" 10
check_tap open-settings "Settings"
check_text settings "While snoozing" 10
adb shell settings put system font_scale 1.0

# ------------------------------------------------------------------ Dutch
# The app's own language setting (Settings > System > Languages > App languages).
FLOW=dutch
adb shell cmd locale set-app-locales "$PKG" --locales nl-NL
start_app
check_text opens "Meldingen staan aan" 20
check_tap snooze "Snoozen"
check_text snoozed "Alle meldingen gesnoozed" 10
check_tap unsnooze "Stop snoozen"
check_text unsnoozed "Meldingen staan aan" 10
check_tap open-settings "Instellingen"
check_text settings "Tijdens snoozen" 10
scroll_to "Bedtijd volgen"
check_text bedtime "Experimenteel: alleen getest op Pixel-telefoons"
check_text bedtime-status "Bedtijd staat nu uit." 10
adb shell cmd locale set-app-locales "$PKG" --locales ""

# ================================================================== End of the app flows

# ------------------------------------------------------------------ crashes
FLOW=health
adb logcat -d > "$OUT/logcat.txt"
if grep -E "FATAL EXCEPTION|ANR in $PKG" "$OUT/logcat.txt" > "$OUT/crashes.txt"; then
  result FAIL crashes "the app crashed or froze: see crashes.txt"
else
  result OK crashes "no crash or freeze in logcat"
fi
if adb shell pidof "$PKG" > /dev/null; then
  result OK running "the app still runs"
else
  result FAIL running "the app is gone"
fi

$UI report "$OUT/results.tsv" > "$OUT/README.md"
rm -f "$OUT/ui.xml" "$OUT/prefs.pb"
if grep -q "^FAIL" "$OUT/results.tsv"; then
  log "Some checks failed"
  exit 1
fi
log "All checks passed"
