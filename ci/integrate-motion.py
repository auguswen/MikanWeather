#!/usr/bin/env python3
"""Strict patch for verified CatWidget.views() and its resource layout."""
import re
import shutil
import sys
from pathlib import Path
import xml.etree.ElementTree as ET
NS="http://schemas.android.com/apk/res/android"
ET.register_namespace("android",NS)
def a(n):return "{"+NS+"}"+n
def el(tag,**kw):return ET.Element(tag,{a(k):str(v) for k,v in kw.items()})
root=Path(sys.argv[1]);res=root/"res"
manifest=root/"AndroidManifest.xml"
manifest_tree=ET.parse(manifest)
application=manifest_tree.getroot().find("application")
assert application is not None
for activity in ("CatThemeActivity","LiveSceneActivity"):
 application.append(el("activity",name="tw.mikan.weather.upgrade."+activity,exported="false"))
manifest_tree.write(manifest,encoding="utf-8",xml_declaration=True)
alternate=Path(__file__).resolve().parents[1]/"upgrade/assets/cat-themes/alternate"
if alternate.is_dir():
 files={p.name:p for p in alternate.glob("*.png")}
 if files:
  for name in files:
   assert re.fullmatch(r"ac_[0-6]_(?:[0-9]|1[0-8])_(?:[0-9]|1[0-5])\.png",name),name
  required_actions=(0,1,7,12,16) # IDLE, WALK, STRETCH, WAVE, SLEEP
  clips={(int(name.split("_")[1]),int(name.split("_")[2])) for name in files}
  clips.update((cat,action) for cat in range(7) for action in required_actions)
  for cat,action in clips:
   for frame in range(16):
    name=f"ac_{cat}_{action}_{frame}.png"
    assert name in files,f"Missing alternate cat frame: {name}"
  for name,source in files.items():
   with source.open("rb") as stream:
    header=stream.read(29)
   assert len(header)==29 and header[:8]==b"\x89PNG\r\n\x1a\n",name
   assert header[12:16]==b"IHDR" and header[25] in (4,6),name
   width,height=int.from_bytes(header[16:20],"big"),int.from_bytes(header[20:24],"big")
   assert (width,height)==(192,144),f"{name}: expected 192x144"
   shutil.copyfile(source,res/"drawable-nodpi"/name)
layout=res/"layout/widget.xml";t=ET.parse(layout);frame=t.getroot().find("FrameLayout")
assert frame is not None
flipper=next((view for view in frame.iter("ViewFlipper") if view.get(a("id"))=="@id/cat"),None);assert flipper is not None
cat_id=flipper.get(a("id"))
assert cat_id and cat_id.startswith("@")
cat_name=cat_id.split("/")[-1]
flipper.set(a("flipInterval"),"250")
# Keep the original backdrop ID and put the new effects above it but below the information row.
backdrop=next(child for child in frame if child.get(a("id"))=="@id/backdrop")
above_backdrop=list(frame).index(backdrop)+1
for index,name in enumerate(("far_scene_motion","season_dissolve","mid_scene_motion","weather_motion","climate_motion","season_motion","near_scene_motion"),above_backdrop):
 if name=="season_dissolve":
  frame.insert(index,el("ImageView",id="@+id/"+name,layout_width="match_parent",
   layout_height="match_parent",scaleType="centerCrop",visibility="gone",importantForAccessibility="no"))
  continue
 v=el("ViewFlipper",id="@+id/"+name,layout_width="match_parent",layout_height="match_parent",autoStart="true",flipInterval="250",importantForAccessibility="no")
 frame.insert(index,v)
t.write(layout,encoding="utf-8",xml_declaration=True)
for view in t.getroot().iter("ViewFlipper"):
 view.set(a("autoStart"),"false")
t.write(res/"layout/widget_quiet.xml",encoding="utf-8",xml_declaration=True)
ET.ElementTree(el("ImageView",id="@+id/motion_image",layout_width="match_parent",layout_height="match_parent",scaleType="fitCenter",importantForAccessibility="no")).write(res/"layout/motion_frame.xml",encoding="utf-8",xml_declaration=True)
ET.ElementTree(el("ImageView",id="@id/motion_image",layout_width="match_parent",
 layout_height="match_parent",scaleType="centerCrop",importantForAccessibility="no")).write(
 res/"layout/parallax_photo.xml",encoding="utf-8",xml_declaration=True)
path=root/"smali/tw/mikan/weather/CatWidget.smali"
s=path.read_text();m=re.search(r"(?ms)^\.method [^\n]*\bviews\(Landroid/content/Context;IZ\)Landroid/widget/RemoteViews;.*?^\.end method",s)
assert m,"Expected original CatWidget.views"
body=m.group()
needle="invoke-virtual {v11, v13, v14}, Landroid/widget/RemoteViews;->setImageViewResource(II)V"
assert body.count(needle)==1,"Original register layout changed; refuse unsafe patch"
assert re.search(r"(?m)^\s*move-object/from16 v0, p0\s*$",body),"Context register not verified"
assert re.search(r"(?m)^\s*move/from16 v1, p1\s*$",body),"Widget ID register not verified"
assert ".locals 16" in body and "if-eqz p2" in body,"Pet flag register not verified"
assert "v15" not in body.split(needle,1)[0],"Motion register already in use"
hook="\n    move/from16 v15, p2\n    invoke-static {v0, v11, v5, v15, v1}, Ltw/mikan/weather/upgrade/WidgetMotion;->apply(Landroid/content/Context;Landroid/widget/RemoteViews;Lorg/json/JSONObject;ZI)V"
constructor="invoke-direct {v11, v12, v13}, Landroid/widget/RemoteViews;-><init>(Ljava/lang/String;I)V"
assert body.count(constructor)==1,"Original widget layout register not verified"
select="invoke-static {v0, v13}, Ltw/mikan/weather/upgrade/WidgetMotion;->layout(Landroid/content/Context;I)I"
updated=body.replace(constructor,select+"\n    move-result v13\n    "+constructor)
assert ".super Landroid/appwidget/AppWidgetProvider;" in s
assert " onAppWidgetOptionsChanged(" not in s,"Unexpected original resize override"
resize="""
.method public onAppWidgetOptionsChanged(Landroid/content/Context;Landroid/appwidget/AppWidgetManager;ILandroid/os/Bundle;)V
    .locals 2
    const/4 v0, 0x0
    invoke-static {p1, p3, v0}, Ltw/mikan/weather/CatWidget;->views(Landroid/content/Context;IZ)Landroid/widget/RemoteViews;
    move-result-object v1
    invoke-virtual {p2, p3, v1}, Landroid/appwidget/AppWidgetManager;->updateAppWidget(ILandroid/widget/RemoteViews;)V
    return-void
.end method
"""
path.write_text(s[:m.start()]+updated.replace(needle,needle+hook)+s[m.end():]+resize)
print("Original weather widget hook inserted; cat ID:",cat_name)
# Write discovered resource name for Java build instead of assuming an R.id name.
Path(sys.argv[2]).write_text(cat_name)
