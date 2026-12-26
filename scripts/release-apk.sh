#!/usr/bin/env bash
# Build a signed release APK using the local upload keystore.
# Credentials are read from the environment, or from $HOME/keys/sprachweg-release.env.
set -euo pipefail

cd "$(dirname "$0")/.."

if [ -z "${STORE_PASSWORD:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
  ENV_FILE="$HOME/keys/sprachweg-release.env"
  if [ ! -f "$ENV_FILE" ]; then
    echo "Missing signing credentials: set STORE_PASSWORD and KEY_PASSWORD, or create $ENV_FILE" >&2
    exit 1
  fi
  # shellcheck disable=SC1090
  source "$ENV_FILE"
fi

KEYSTORE="${KEYSTORE_PATH:-$PWD/my-upload-key.jks}"
if [ ! -f "$KEYSTORE" ]; then
  echo "Keystore not found: $KEYSTORE" >&2
  exit 1
fi

./gradlew :app:assembleRelease --no-daemon

echo "Signed release APK:"
ls -la app/build/outputs/apk/release/*.apk
