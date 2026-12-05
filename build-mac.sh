#!/usr/bin/env bash
# Builds "Secret Santa.app" and a .dmg installer. Run on a Mac with JDK 17+ and Maven:
#   brew install openjdk@21 maven
#   ./build-mac.sh
set -euo pipefail
cd "$(dirname "$0")"

APP="Secret Santa"
mvn -B -q clean package

rm -rf target/dist target/icon.iconset target/app target/installer
mkdir -p target/dist target/icon.iconset
cp target/secret-santa.jar target/dist/

# App icon, drawn by the app itself
java -jar target/secret-santa.jar --render-icon target/icon-1024.png
for s in 16 32 128 256 512; do
  sips -z $s $s           target/icon-1024.png --out target/icon.iconset/icon_${s}x${s}.png    >/dev/null
  sips -z $((s*2)) $((s*2)) target/icon-1024.png --out target/icon.iconset/icon_${s}x${s}@2x.png >/dev/null
done
iconutil -c icns target/icon.iconset -o target/SecretSanta.icns

# 1) app bundle with a bundled Java runtime
jpackage --type app-image --name "$APP" --app-version 1.0.0 \
  --input target/dist --main-jar secret-santa.jar --main-class com.family.secretsanta.Main \
  --icon target/SecretSanta.icns --mac-package-identifier com.family.secretsanta \
  --java-options "-Dapple.awt.application.appearance=NSAppearanceNameAqua" \
  --java-options "-Dapple.awt.UIElement=true" \
  --dest target/app

# Needed so macOS will ask permission for the app to drive the Messages app (iMessage delivery)
PLIST="target/app/$APP.app/Contents/Info.plist"
/usr/libexec/PlistBuddy -c "Add :NSAppleEventsUsageDescription string 'Secret Santa uses Messages to text each person their assignment.'" "$PLIST" 2>/dev/null \
  || /usr/libexec/PlistBuddy -c "Set :NSAppleEventsUsageDescription 'Secret Santa uses Messages to text each person their assignment.'" "$PLIST"
# Menu bar app: no Dock icon or app menu, even for the moment before Java starts
/usr/libexec/PlistBuddy -c "Add :LSUIElement bool true" "$PLIST" 2>/dev/null \
  || /usr/libexec/PlistBuddy -c "Set :LSUIElement true" "$PLIST"
codesign --force --deep --sign - "target/app/$APP.app"

# 2) drag-to-Applications disk image
jpackage --type dmg --name "$APP" --app-version 1.0.0 --app-image "target/app/$APP.app" --dest target/installer

echo
echo "Built: target/app/$APP.app"
echo "       target/installer/$(ls target/installer)"
