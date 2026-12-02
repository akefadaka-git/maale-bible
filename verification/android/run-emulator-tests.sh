#!/bin/sh
# Run Android instrumentation with a private, verified Maale package generated
# in this job's workspace. Never upload the source archive, SQLite database,
# generated asset directory, or an APK containing the scripture package.
set -eu

expected_api="${ANDROID_EXPECTED_API:?ANDROID_EXPECTED_API must be set}"
script_dir="verification/android"
log_file="app/build/ci-emulator-api-${expected_api}.log"
tmp_dir="$(mktemp -d "${RUNNER_TEMP:-/tmp}/maale-content.XXXXXX")"
asset_dir="app/src/main/assets/content/packages/mdyeth"

cleanup() {
  rm -rf "$tmp_dir" "$asset_dir"
}
trap cleanup EXIT HUP INT TERM

capture_compose_evidence() {
  mkdir -p app/build
  timeout 20s adb logcat -d -s P2V6NavigationSmokeTest:I \
    >"app/build/ci-emulator-api-${expected_api}-compose-evidence.log" 2>&1 || true
}

diagnostics() {
  echo "::group::Android emulator diagnostics (API ${expected_api})"
  adb devices -l 2>&1 || true
  for prop in sys.boot_completed init.svc.bootanim ro.build.version.sdk ro.build.version.release; do
    echo "--- ${prop} ---"
    timeout 10s adb shell getprop "${prop}" 2>&1 || true
  done
  echo "--- emulator processes ---"
  pgrep -af 'emulator|qemu' 2>&1 || true
  echo "--- recent logcat ---"
  timeout 20s adb logcat -b all -d -t 1500 2>&1 || true
  echo "::endgroup::"
}

ready=0
attempt=1
while [ "$attempt" -le 3 ]; do
  echo "Emulator readiness attempt ${attempt}/3 (API ${expected_api})"
  timeout 30s adb wait-for-device || true
  deadline=$(( $(date +%s) + 180 ))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    state="$(timeout 5s adb get-state 2>/dev/null || true)"
    if [ "$state" = "device" ]; then
      boot_completed="$(timeout 8s adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
      boot_animation="$(timeout 8s adb shell getprop init.svc.bootanim 2>/dev/null | tr -d '\r' || true)"
      actual_api="$(timeout 8s adb shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || true)"
      if [ "$boot_completed" = "1" ] && [ "$actual_api" = "$expected_api" ]; then
        if [ -z "$boot_animation" ] || [ "$boot_animation" = "stopped" ]; then
          ready=1
          break
        fi
      fi
    fi
    sleep 5
  done
  if [ "$ready" -eq 1 ]; then
    break
  fi
  echo "::warning::Emulator readiness attempt ${attempt}/3 failed."
  diagnostics
  if [ "$attempt" -lt 3 ]; then
    adb reconnect offline 2>&1 || true
    sleep 5
  fi
  attempt=$((attempt + 1))
done

if [ "$ready" -ne 1 ]; then
  echo "::error::Emulator failed boot-readiness checks after 3 bounded attempts."
  diagnostics
  exit 1
fi

echo "Emulator ready: API ${expected_api}; boot_completed=1."
adb shell getprop ro.build.version.sdk
adb shell pm path android >/dev/null

source_url="$(python3 -c 'import json; print(json.load(open("content/manifests/maale-2008-source-manifest.json", encoding="utf-8"))["source"]["archive_url"])')"
case "$source_url" in
  https://*) ;;
  *) echo "::error::The authorized source URL must use HTTPS."; exit 1 ;;
esac

archive="$tmp_dir/mdyeth_usfm.zip"
database="$tmp_dir/mdyeth.sqlite"
report="$tmp_dir/mdyeth-build-report.json"

echo "Downloading the authorized Maale source to runner-temporary storage."
curl --fail --location --retry 3 --retry-all-errors --silent --show-error \
  "$source_url" --output "$archive"

python3 tools/usfm_content_pipeline.py \
  --archive "$archive" \
  --manifest content/manifests/maale-2008-source-manifest.json \
  --registry content/canon/66-v1/registry.json \
  --output "$database" \
  --report "$report"

python3 tools/build_android_content_asset.py \
  --database "$database" \
  --report "$report" \
  --source-manifest content/manifests/maale-2008-source-manifest.json \
  --output-dir "$asset_dir"

echo "Verified Maale test content is now available only in this emulator job workspace."

mkdir -p app/build
if sh "$script_dir/gradle-retry.sh" \
    --no-daemon --stacktrace --max-workers=2 --console=plain \
    :app:testDebugUnitTest :app:connectedDebugAndroidTest \
    >"$log_file" 2>&1; then
  capture_compose_evidence
  cat "$log_file"
  echo "Unit and instrumentation tests passed on API ${expected_api}."
else
  test_rc=$?
  capture_compose_evidence
  cat "$log_file"
  echo "::error::Instrumentation tests failed on API ${expected_api}; collecting diagnostics."
  diagnostics
  exit "$test_rc"
fi
