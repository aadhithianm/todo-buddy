#!/usr/bin/env bash
set -euo pipefail

MANIFEST_PATH="${1:-app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml}"

if [ ! -f "$MANIFEST_PATH" ]; then
  echo "Merged manifest not found at: $MANIFEST_PATH" >&2
  exit 1
fi

if grep -q 'android.permission.INTERNET' "$MANIFEST_PATH"; then
  echo "ERROR: android.permission.INTERNET found in merged manifest ($MANIFEST_PATH)" >&2
  exit 1
fi

echo "OK: No android.permission.INTERNET in merged manifest ($MANIFEST_PATH)"
