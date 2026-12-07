#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.subradar"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK."
  exit 1
fi

echo "Installing $APK..."
adb install -r "$APK"
adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS || true
adb shell settings put global hide_error_dialogs 1 || true

dismiss_anr() {
  for _ in 1 2 3 4 5; do
    if adb shell dumpsys window windows 2>/dev/null | grep -qiE "Application Not Responding|System UI isn't responding|aerr_wait|AppErrorDialog"; then
      echo "Dismissing Android ANR/Error dialog..."
      adb shell rm -f /sdcard/anr_ui.xml || true
      adb shell uiautomator dump /sdcard/anr_ui.xml >/dev/null 2>&1 || true
      coords=$(adb shell cat /sdcard/anr_ui.xml 2>/dev/null | python3 -c '
import sys, re, xml.etree.ElementTree as ET
xml_data = sys.stdin.read()
try:
    root = ET.fromstring(xml_data)
    for node in root.iter("node"):
        rid = node.attrib.get("resource-id", "")
        txt = node.attrib.get("text", "").lower()
        if rid == "android:id/aerr_wait" or txt == "wait":
            m = re.findall(r"\d+", node.attrib.get("bounds", ""))
            if len(m) == 4:
                x = (int(m[0]) + int(m[2])) // 2
                y = (int(m[1]) + int(m[3])) // 2
                print(f"{x} {y}")
                sys.exit(0)
except Exception:
    pass
' || true)
      if [ -n "$coords" ]; then
        adb shell input tap $coords || true
      else
        adb shell input keyevent KEYCODE_DPAD_DOWN || true
        adb shell input keyevent KEYCODE_DPAD_DOWN || true
        adb shell input keyevent KEYCODE_ENTER || true
      fi
      sleep 2
    else
      break
    fi
  done
}

# Wait briefly for emulator SystemUI to finish post-boot settle before Maestro starts
sleep 5
dismiss_anr

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  for flow in .maestro/*.yaml .maestro/*.yml; do
    [ -e "$flow" ] || continue
    dismiss_anr
    echo "Running Maestro flow: $flow"
    maestro test "$flow" \
      --format junit \
      --output "maestro-artifacts/maestro-report-$(basename "$flow" .yaml).xml" \
      --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
  done
else
  echo "ERROR: No .maestro/*.yaml flows found."
  exit 1
fi

adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Collect button screenshots regardless of whether Maestro resolved relative to CWD, .maestro/, or ~/.maestro/
echo "Collecting Maestro button screenshots..."
find maestro-artifacts .maestro "$HOME/.maestro" -type f -name '*.png' 2>/dev/null | while read -r png; do
  base="$(basename "$png")"
  case "$base" in
    [0-9][0-9]_*.png)
      if [ "$png" != "./maestro-artifacts/buttons/$base" ] && [ "$png" != "maestro-artifacts/buttons/$base" ]; then
        cp -f "$png" "maestro-artifacts/buttons/$base"
      fi
      ;;
  esac
done
mv -f ./*.png maestro-artifacts/buttons/ 2>/dev/null || true

if [ "$MAESTRO_EXIT" -ne 0 ]; then
  echo "ERROR: Maestro button E2E flows failed (exit=$MAESTRO_EXIT)"
  echo "Debug PNGs found:"
  find maestro-artifacts .maestro "$HOME/.maestro" -type f -name '*.png' 2>/dev/null || true
  exit "$MAESTRO_EXIT"
fi

echo "Starting 13-language real emulator screenshot sweep..."
adb shell pm clear "$APP_ID"
adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS || true

LOCALES=("en" "es" "pt-BR" "fr" "de" "it" "ja" "ko" "zh-CN" "hi" "id" "tr" "ar")
I18N_EXIT=0

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  dismiss_anr
  adb logcat -c
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"

  maestro test -e "LOCALE=$LOCALE" .github/scripts/maestro-nav-settings.yaml \
    --debug-output "maestro-artifacts/debug/i18n-${LOCALE}" || {
      echo "ERROR: i18n Maestro capture failed for locale $LOCALE"
      adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_error.png" || true
      I18N_EXIT=1
      break
    }

  find maestro-artifacts .github "$HOME/.maestro" -type f -name "${LOCALE}_*.png" 2>/dev/null | while read -r png; do
    base="$(basename "$png")"
    if [ "$png" != "./maestro-artifacts/i18n/$base" ] && [ "$png" != "maestro-artifacts/i18n/$base" ]; then
      cp -f "$png" "maestro-artifacts/i18n/$base"
    fi
  done

  if [ ! -f "maestro-artifacts/i18n/${LOCALE}_02_settings.png" ]; then
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png" || true
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_EXIT=1
    break
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

echo "Generating button and 13-language contact sheets..."
python3 -m pip install --quiet pillow
python3 .github/scripts/make_contact_sheets.py

echo "Button screenshots count: $(find maestro-artifacts/buttons -name '*.png' | wc -l)"
echo "i18n screenshots count: $(find maestro-artifacts/i18n -name '*.png' | wc -l)"

exit "$I18N_EXIT"
