#!/usr/bin/env bash
set -uo pipefail

# NexzyMoney — External Robolectric QA Runner for the 8 SDK-36 Blocked Test Suites
# Runs each suite individually with separate log files and preserves per-suite JUnit XML reports.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ -n "${GRADLE_CMD:-}" ]]; then
  GRADLE_BIN="$GRADLE_CMD"
elif [[ -x "./gradlew" ]]; then
  GRADLE_BIN="./gradlew"
elif command -v gradle >/dev/null 2>&1; then
  GRADLE_BIN="gradle"
else
  echo "ERROR: Neither ./gradlew nor 'gradle' (9.3.1) found in PATH." >&2
  exit 2
fi

TIMESTAMP="$(date +"%Y%m%d_%H%M%S")"
LOG_DIR="${QA_LOG_DIR:-qa-logs/$TIMESTAMP}"
XML_ARCHIVE_DIR="$LOG_DIR/xml"
SUMMARY_FILE="$LOG_DIR/summary.txt"

mkdir -p "$LOG_DIR" "$XML_ARCHIVE_DIR"

SUITES=(
  "IncomeTaxContainmentTest"
  "IncomeTaxUiAndPdfTest"
  "ProductRestructuringTest"
  "PostRestructuringQaVerificationTest"
  "NexzyDesignSystemAndRedesignTest"
  "PdfGeneratorTest"
  "BiometricSecurityTest"
  "FirebaseAppCheckSecurityTest"
)

PASSED=0
FAILED=0
BLOCKED_ENV=0

echo "============================================================" | tee "$SUMMARY_FILE"
echo "NexzyMoney QA Test Run — $TIMESTAMP" | tee -a "$SUMMARY_FILE"
echo "Gradle binary : $GRADLE_BIN" | tee -a "$SUMMARY_FILE"
echo "Log directory : $LOG_DIR" | tee -a "$SUMMARY_FILE"
echo "============================================================" | tee -a "$SUMMARY_FILE"

for suite in "${SUITES[@]}"; do
  log_file="$LOG_DIR/${suite}.log"
  xml_src="app/build/test-results/testDebugUnitTest/TEST-com.example.${suite}.xml"
  xml_dest="$XML_ARCHIVE_DIR/TEST-com.example.${suite}.xml"

  echo ""
  echo ">>> Running com.example.${suite} ..."
  echo "    Log: $log_file"

  "$GRADLE_BIN" :app:testDebugUnitTest \
    --tests "com.example.${suite}" \
    --console=plain \
    2>&1 | tee "$log_file"
  exit_code="${PIPESTATUS[0]}"

  if [[ -f "$xml_src" ]]; then
    cp "$xml_src" "$xml_dest"
  fi

  if [[ "$exit_code" -eq 0 ]]; then
    PASSED=$((PASSED + 1))
    echo "[PASS]    $suite (log: $log_file)" | tee -a "$SUMMARY_FILE"
  elif grep -qE "MavenArtifactFetcher|HTTP response code: 429|Could not GET|Could not resolve" "$log_file"; then
    FAILED=$((FAILED + 1))
    BLOCKED_ENV=$((BLOCKED_ENV + 1))
    echo "[BLOCKED] $suite — dependency/network error (log: $log_file)" | tee -a "$SUMMARY_FILE"
  else
    FAILED=$((FAILED + 1))
    echo "[FAIL]    $suite — exit code $exit_code (log: $log_file)" | tee -a "$SUMMARY_FILE"
  fi
done

echo "" | tee -a "$SUMMARY_FILE"
echo "============================================================" | tee -a "$SUMMARY_FILE"
echo "Total Suites : ${#SUITES[@]}" | tee -a "$SUMMARY_FILE"
echo "Passed       : $PASSED" | tee -a "$SUMMARY_FILE"
echo "Failed       : $FAILED (Env/Dependency Blocked: $BLOCKED_ENV)" | tee -a "$SUMMARY_FILE"
echo "XML Archive  : $XML_ARCHIVE_DIR" | tee -a "$SUMMARY_FILE"
echo "Summary File : $SUMMARY_FILE" | tee -a "$SUMMARY_FILE"
echo "============================================================" | tee -a "$SUMMARY_FILE"

if [[ "$FAILED" -gt 0 ]]; then
  exit 1
fi

exit 0
