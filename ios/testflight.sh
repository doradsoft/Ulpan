#!/usr/bin/env bash
# Sign and upload only the protected main commit. Never publish an IPA on GitHub.
set -euo pipefail
umask 077
[[ "$GITHUB_REF" == refs/heads/main && "$GITHUB_REPOSITORY_ID" == 1500995462 ]]
[[ "$(git rev-parse HEAD)" == "$GITHUB_SHA" ]]
expected=$(python3 tools/app_version.py)
team=MHBEVWUT97
bundle=com.doradsoft.ulpan
tmp=$(mktemp -d "$RUNNER_TEMP/ulpan.XXXXXX")
keychain="$tmp/signing.keychain-db"
auth="$tmp/AuthKey_${APP_STORE_CONNECT_API_KEY_ID}.p8"
profile_dir="$HOME/Library/Developer/Xcode/UserData/Provisioning Profiles"
profiles=()
while IFS= read -r path; do profiles+=("$path"); done < <(security list-keychains -d user | sed 's/^ *"//;s/"$//')
cleanup() {
  security list-keychains -d user -s "${profiles[@]}" || true
  security delete-keychain "$keychain" || true
  if [[ -n "${installed:-}" ]]; then rm -f "$installed"; fi
  rm -rf "$tmp"
}
trap cleanup EXIT
printf '%s' "$IOS_CERTIFICATE_BASE64" | base64 -D > "$tmp/distribution.p12"
printf '%s' "$IOS_PROVISIONING_PROFILE_BASE64" | base64 -D > "$tmp/Ulpan.mobileprovision"
security cms -D -i "$tmp/Ulpan.mobileprovision" > "$tmp/profile.plist"
profile() { /usr/libexec/PlistBuddy -c "Print :$1" "$tmp/profile.plist"; }
[[ "$(profile Entitlements:application-identifier)" == "$team.$bundle" ]]
[[ "$(profile Name)" == "Ulpan AppStore" ]]
uuid=$(profile UUID)
[[ "$uuid" =~ ^[A-Fa-f0-9-]{36}$ ]]
mkdir -p "$profile_dir"
installed="$profile_dir/$uuid.mobileprovision"
cp "$tmp/Ulpan.mobileprovision" "$installed"
password=$(openssl rand -hex 32)
security create-keychain -p "$password" "$keychain"
security set-keychain-settings -lut 3600 "$keychain"
security unlock-keychain -p "$password" "$keychain"
security import "$tmp/distribution.p12" -k "$keychain" -P "$IOS_CERTIFICATE_PASSWORD" -T /usr/bin/codesign
security set-key-partition-list -S apple-tool:,apple:,codesign: -s -k "$password" "$keychain" >/dev/null
security list-keychains -d user -s "$keychain" "${profiles[@]}"
unset IOS_CERTIFICATE_BASE64 IOS_CERTIFICATE_PASSWORD IOS_PROVISIONING_PROFILE_BASE64

printf '%s' "$APP_STORE_CONNECT_API_KEY_BASE64" | base64 -D > "$auth"
unset APP_STORE_CONNECT_API_KEY_BASE64
archive="$tmp/Ulpan.xcarchive"
xcodebuild archive -workspace ios/Ulpan.xcworkspace -scheme Ulpan -configuration Release \
  -destination 'generic/platform=iOS' -archivePath "$archive" \
  GA_ID="${GA_ID:-}" GA_SECRET="${GA_SECRET:-}"
app="$archive/Products/Applications/Ulpan.app"
codesign --verify --deep --strict "$app"
python3 ios/tools/verify_sdk.py "$app"
identifier=$(plutil -extract CFBundleIdentifier raw "$app/Info.plist")
[[ "$identifier" == "$bundle" ]]
version=$(plutil -extract CFBundleShortVersionString raw "$app/Info.plist")
build=$(plutil -extract CFBundleVersion raw "$app/Info.plist")
if [[ "$version $build" != "$expected" ]]; then
  echo "Signed archive has '$version $build', expected '$expected'." >&2
  exit 1
fi
du -sh "$app"
cat > "$tmp/options.plist" <<PLIST
<?xml version="1.0" encoding="UTF-8"?>
<plist version="1.0"><dict>
  <key>method</key><string>app-store-connect</string>
  <key>destination</key><string>upload</string>
  <key>manageAppVersionAndBuildNumber</key><false/>
  <key>teamID</key><string>$team</string>
  <key>signingStyle</key><string>manual</string>
  <key>provisioningProfiles</key><dict><key>$bundle</key><string>Ulpan AppStore</string></dict>
</dict></plist>
PLIST
xcodebuild -exportArchive -archivePath "$archive" -exportPath "$tmp/export" \
  -exportOptionsPlist "$tmp/options.plist" -authenticationKeyPath "$auth" \
  -authenticationKeyID "$APP_STORE_CONNECT_API_KEY_ID" -authenticationKeyIssuerID "$APP_STORE_CONNECT_API_ISSUER_ID"
echo "Uploaded Ulpan $version (build $build) to TestFlight. Check processing and select builds for private external beta review in App Store Connect." >> "$GITHUB_STEP_SUMMARY"
