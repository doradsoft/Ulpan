#!/usr/bin/env bash
set -euo pipefail
umask 077

if [[ $# != 2 || ! -f "$1" || -e "$2" ]]; then
    echo "Usage: bash tools/sign_aab.sh INPUT.aab NEW_OUTPUT.aab" >&2
    exit 1
fi
: "${PLAY_UPLOAD_KEY_BASE64:?Missing upload keystore}"
: "${PLAY_UPLOAD_PASSWORD:?Missing upload password}"
: "${PLAY_UPLOAD_SHA256:?Missing upload certificate fingerprint}"

store=$(mktemp "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/ulpan.XXXXXXXX")
trap 'rm -f -- "$store"' EXIT
printf '%s' "$PLAY_UPLOAD_KEY_BASE64" | base64 --decode > "$store"
unset PLAY_UPLOAD_KEY_BASE64

options=(-keystore "$store" -storetype PKCS12 -storepass:env PLAY_UPLOAD_PASSWORD)
fingerprint=$(keytool -exportcert "${options[@]}" -alias ulpan | sha256sum | cut -d' ' -f1)
if [[ "$fingerprint" != "${PLAY_UPLOAD_SHA256,,}" ]]; then
    echo "The upload certificate does not match PLAY_UPLOAD_SHA256." >&2
    exit 1
fi

jarsigner "${options[@]}" -keypass:env PLAY_UPLOAD_PASSWORD -signedjar "$2" "$1" ulpan
jarsigner -verify -strict "${options[@]}" "$2" ulpan
