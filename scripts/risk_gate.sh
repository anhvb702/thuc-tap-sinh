#!/usr/bin/env bash
set -euo pipefail

BASE_REF="${1:-origin/main}"
MAX_FILES="${RISK_MAX_FILES:-8}"
MAX_LINES="${RISK_MAX_LINES:-300}"

CHANGED_FILES=$(git diff --name-only "${BASE_REF}...HEAD")
FILE_COUNT=$(printf '%s\n' "$CHANGED_FILES" | grep -c . || true)
LINES_CHANGED=$(git diff --numstat "${BASE_REF}...HEAD" | awk '{if ($1 ~ /^[0-9]+$/) sum += $1 + $2} END {print sum+0}')

REASONS=()

check_pattern() {
  local pattern="$1"
  local label="$2"
  if printf '%s\n' "$CHANGED_FILES" | grep -Eq "$pattern"; then
    REASONS+=("$label")
  fi
}

# Các vùng rủi ro cao cho Android KMM YourRefri & Google Play Policy
check_pattern 'AndroidManifest\.xml$' "Sửa AndroidManifest.xml (nguy cơ đổi quyền / Google Play Policy)"
check_pattern '(^|/)(build\.gradle(\.kts)?|settings\.gradle(\.kts)?|libs\.versions\.toml|gradle\.properties)$' "Sửa cấu hình Gradle hoặc thay đổi dependency"
check_pattern '(\.sq$|\.sqm$|migrations/|Database|DriverFactory)' "Chạm vào schema hoặc migration cơ sở dữ liệu SQLDelight"
check_pattern '(proguard-rules\.pro|consumer-rules\.pro)$' "Sửa cấu hình R8/ProGuard"
check_pattern '(^\.github/workflows/|scripts/risk_gate\.sh$|scripts/local-agent-fix\.ps1$)' "Chạm vào pipeline CI, Risk Gate hoặc runner tự động"
check_pattern '(google-services\.json|docs/privacy-policy\.html$|Billing|Payment|Auth|Security|AppCheck)' "Chạm vùng nhạy cảm (Firebase/AppCheck/Privacy Policy/Security)"

if [ "$FILE_COUNT" -gt "$MAX_FILES" ]; then
  REASONS+=("Sửa quá nhiều file (${FILE_COUNT} > ${MAX_FILES})")
fi

if [ "$LINES_CHANGED" -gt "$MAX_LINES" ]; then
  REASONS+=("Diff quá lớn (${LINES_CHANGED} > ${MAX_LINES} dòng)")
fi

if [ "${#REASONS[@]}" -gt 0 ]; then
  JOINED=""
  for r in "${REASONS[@]}"; do
    JOINED="${JOINED}- ${r}\n"
  done
  if [ -n "${GITHUB_OUTPUT:-}" ]; then
    echo "risk_level=high" >> "$GITHUB_OUTPUT"
    echo "file_count=${FILE_COUNT}" >> "$GITHUB_OUTPUT"
    echo "lines_changed=${LINES_CHANGED}" >> "$GITHUB_OUTPUT"
    {
      echo "reasons<<EOF"
      printf "%b" "$JOINED"
      echo "EOF"
    } >> "$GITHUB_OUTPUT"
  fi
  echo "RISK GATE: HIGH RISK (${FILE_COUNT} files, ${LINES_CHANGED} lines)"
  printf "%b" "$JOINED"
else
  if [ -n "${GITHUB_OUTPUT:-}" ]; then
    echo "risk_level=low" >> "$GITHUB_OUTPUT"
    echo "file_count=${FILE_COUNT}" >> "$GITHUB_OUTPUT"
    echo "lines_changed=${LINES_CHANGED}" >> "$GITHUB_OUTPUT"
    echo "reasons=Không phát hiện thay đổi nhạy cảm." >> "$GITHUB_OUTPUT"
  fi
  echo "RISK GATE: LOW RISK (${FILE_COUNT} files, ${LINES_CHANGED} lines)"
fi
