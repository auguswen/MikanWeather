#!/usr/bin/env python3
"""Strict patch for verified CatWidget.views() and its resource layout."""
import sys,re
from pathlib import Path
import xml.etree.ElementTree as ET
NS="http://schemas.android.com/apk/res/android"
ET.register_namespace("android",NS)
def a(n):return "{"+NS+"}"+n
def el(tag,**kw):return ET.Element(tag,{a(k):str(v) for k,v in kw.items()})
root=Path(sys.argv[1]);res=root/"res"
layout=res/"layout/widget.xml";t=ET.parse(layout);frame=t.getroot().find("FrameLayout")
assert frame is not None
flipper=frame.find(".//ViewFlipper");assert flipper is not None
cat_id=flipper.get(a("id"))
assert cat_id and cat_id.startswith("@")
cat_name=cat_id.split("/")[-1]
flipper.set(a("flipInterval"),"125")
# Keep the original backdrop ID and put the new effects above it but below the information row.
backdrop=next(child for child in frame if child.get(a("id"))=="@id/backdrop")
above_backdrop=list(frame).index(backdrop)+1
for index,name in enumerate(("weather_motion","climate_motion","season_motion"),above_backdrop):
 v=el("ViewFlipper",id="@+id/"+name,layout_width="match_parent",layout_height="match_parent",autoStart="true",flipInterval="125",importantForAccessibility="no")
 frame.insert(index,v)
t.write(layout,encoding="utf-8",xml_declaration=True)
ET.ElementTree(el("ImageView",id="@+id/motion_image",layout_width="match_parent",layout_height="match_parent",scaleType="fitCenter",importantForAccessibility="no")).write(res/"layout/motion_frame.xml",encoding="utf-8",xml_declaration=True)
path=root/"smali/tw/mikan/weather/CatWidget.smali"
s=path.read_text();m=re.search(r"(?ms)^\.method [^\n]*\bviews\(Landroid/content/Context;IZ\)Landroid/widget/RemoteViews;.*?^\.end method",s)
assert m,"Expected original CatWidget.views"
body=m.group()
needle="invoke-virtual {v11, v13, v14}, Landroid/widget/RemoteViews;->setImageViewResource(II)V"
assert body.count(needle)==1,"Original register layout changed; refuse unsafe patch"
assert re.search(r"(?m)^\s*move-object/from16 v0, p0\s*$",body),"Context register not verified"
assert ".locals 16" in body and "if-eqz p2" in body,"Pet flag register not verified"
assert "v15" not in body.split(needle,1)[0],"Motion register already in use"
hook="\n    move/from16 v15, p2\n    invoke-static {v0, v11, v5, v15}, Ltw/mikan/weather/upgrade/WidgetMotion;->apply(Landroid/content/Context;Landroid/widget/RemoteViews;Lorg/json/JSONObject;Z)V"
path.write_text(s[:m.start()]+body.replace(needle,needle+hook)+s[m.end():])
print("Original weather widget hook inserted; cat ID:",cat_name)
# Write discovered resource name for Java build instead of assuming an R.id name.
Path(sys.argv[2]).write_text(cat_name)
