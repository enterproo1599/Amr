#!/usr/bin/env bash
set -euo pipefail

MANIFEST="app/src/main/AndroidManifest.xml"
if [[ ! -f "$MANIFEST" ]]; then
  echo "ERROR: $MANIFEST not found"
  exit 1
fi

python3 - <<'PY'
import xml.etree.ElementTree as ET
import sys

NS = "{http://schemas.android.com/apk/res/android}"
tree = ET.parse("app/src/main/AndroidManifest.xml")
root = tree.getroot()
app = root.find("application")
assert app is not None, "Missing <application>"

allow_backup = app.attrib.get(f"{NS}allowBackup")
cleartext = app.attrib.get(f"{NS}usesCleartextTraffic")
if allow_backup != "false":
    print(f"FAIL: android:allowBackup must be false, found {allow_backup}")
    sys.exit(1)
if cleartext != "false":
    print(f"FAIL: android:usesCleartextTraffic must be false, found {cleartext}")
    sys.exit(1)

missing = []
for tag in ("activity", "activity-alias", "service", "receiver", "provider"):
    for comp in app.findall(tag):
        name = comp.attrib.get(f"{NS}name", "<unnamed>")
        exported = comp.attrib.get(f"{NS}exported")
        if exported not in ("true", "false"):
            missing.append(f"{tag}:{name}")

if missing:
    print("FAIL: Components missing explicit android:exported:", missing)
    sys.exit(1)

print("PASS: All manifest components declare explicit android:exported, allowBackup=false, usesCleartextTraffic=false.")
PY
