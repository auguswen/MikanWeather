"""Give the test APK its own install identity, retaining the original Java components."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ORIGINAL = "tw.mikan.weather"
TEST = ORIGINAL + ".widgettest"
ET.register_namespace("android", ANDROID[1:-1])

project = Path(sys.argv[1])
path = project / "AndroidManifest.xml"
manifest = ET.parse(path)
root = manifest.getroot()
assert root.get("package") == ORIGINAL, "Unexpected original package"
application = root.find("application")
assert application is not None
assert not list(application.iter("provider")), "Provider authorities need explicit migration"
for tag in ("activity", "activity-alias", "receiver", "service"):
    for component in application.findall(tag):
        for field in ("name", "targetActivity"):
            name = component.get(ANDROID + field)
            if name and name.startswith("."):
                component.set(ANDROID + field, ORIGINAL + name)
application.set(ANDROID + "label", "橘日氣象 測試版")
for receiver in application.findall("receiver"):
    receiver.set(ANDROID + "label", "橘日氣象 測試小工具")
root.set("package", TEST)
manifest.write(path, encoding="utf-8", xml_declaration=True)
