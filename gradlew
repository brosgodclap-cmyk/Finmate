#!/usr/bin/env sh
set -eu
GRADLE_VERSION=8.13
GRADLE_HOME_LOCAL="${HOME}/.gradle/finmate-bootstrap/gradle-${GRADLE_VERSION}"
if [ ! -x "${GRADLE_HOME_LOCAL}/bin/gradle" ]; then
  ZIP="${TMPDIR:-/tmp}/gradle-${GRADLE_VERSION}-bin.zip"
  TMP="${TMPDIR:-/tmp}/finmate-gradle-bootstrap"
  echo "Downloading Gradle ${GRADLE_VERSION} for the first run..."
  mkdir -p "$(dirname "${GRADLE_HOME_LOCAL}")"
  curl -fL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "${ZIP}"
  rm -rf "${TMP}"
  mkdir -p "${TMP}"
  unzip -q "${ZIP}" -d "${TMP}"
  mv "${TMP}/gradle-${GRADLE_VERSION}" "${GRADLE_HOME_LOCAL}"
fi
exec "${GRADLE_HOME_LOCAL}/bin/gradle" "$@"
