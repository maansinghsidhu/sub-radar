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

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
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
find . .maestro "$HOME/.maestro" -type f -name '*.png' 2>/dev/null | while read -r png; do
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
  find . "$HOME/.maestro" -type f -name '*.png' 2>/dev/null || true
  exit "$MAESTRO_EXIT"
fi

echo "Starting 13-language real emulator screenshot sweep..."
adb shell pm clear "$APP_ID"
adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS || true

LOCALES=("en" "es" "pt-BR" "fr" "de" "it" "ja" "ko" "zh-CN" "hi" "id" "tr" "ar")
I18N_EXIT=0

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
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

  find . .github "$HOME/.maestro" -type f -name "${LOCALE}_*.png" 2>/dev/null | while read -r png; do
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
