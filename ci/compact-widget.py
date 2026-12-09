#!/usr/bin/env python3
"""Resource-only compact widget patch; preserves all original DEX and view IDs."""
import sys
from pathlib import Path
import xml.etree.ElementTree as ET

NS = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", NS)
def a(k): return "{"+NS+"}"+k
def edit(path, fn):
    tree=ET.parse(path)
    fn(tree.getroot())
    tree.write(path, encoding="utf-8", xml_declaration=True)
def setattrs(node, **kw):
    assert node is not None
    for k,v in kw.items(): node.set(a(k),str(v))
def solid(root):
    node=root.find("solid")
    assert node is not None, "Expected solid shape"
    setattrs(node,color="#00000000")
def widget(root):
    assert root.tag=="appwidget-provider"
    setattrs(root,minWidth="210dp",minHeight="120dp",minResizeWidth="180dp",
             minResizeHeight="112dp",targetCellWidth=4,targetCellHeight=2)
def readable(node,size):
    setattrs(node,textSize=size,textColor="#FFFFFFFF",shadowColor="#CC17232E",
             shadowDx="0",shadowDy="1",shadowRadius="2")
def layout(root):
    assert root.tag=="LinearLayout"
    row=root.find("./FrameLayout/LinearLayout")
    assert row is not None and len(row)==2, "Unexpected main layout"
    left,center=list(row)
    setattrs(left,paddingLeft="6dp",layout_weight="1.02")
    setattrs(center,layout_weight="1.0")
    clocks=left.findall("TextClock")
    labels=left.findall("TextView")
    assert len(clocks)==2 and len(labels)==4, "Unexpected clock/weather views"
    for node,size in zip(clocks,["20sp","9sp"]):
        readable(node,size)
        setattrs(node,paddingLeft="0dp",paddingRight="0dp",paddingTop="0dp",paddingBottom="0dp")
    right=ET.SubElement(row,"LinearLayout")
    setattrs(right,orientation="vertical",gravity="center_vertical|end",paddingRight="6dp",
             layout_width="0dp",layout_height="match_parent",layout_weight="1.12")
    for node,size in zip(labels,["9sp","19sp","9sp","8sp"]):
        left.remove(node)
        right.append(node)
        readable(node,size)
        setattrs(node,paddingTop="0dp",paddingBottom="0dp",gravity="end",maxLines="2")
    # The existing clock continues using the launcher's time and date updates.
    setattrs(clocks[0],id="@+id/live_scene_clock",layout_width="match_parent",gravity="center",maxLines="1",background="@drawable/clock_glass",paddingLeft="3dp",paddingRight="3dp")
    setattrs(clocks[1],id="@+id/widget_live_date",gravity="center",layout_width="match_parent",maxLines="1",ellipsize="end")
    # The first child is the live system clock. The second is only shown during a boundary flip.
    for index,clock in enumerate(clocks):
        kind=("time","date")[index]
        previous=ET.Element("TextView",dict(clock.attrib))
        for key in ("format12Hour","format24Hour","timeZone"):
            previous.attrib.pop(a(key),None)
        setattrs(previous,id="@+id/widget_previous_"+kind,importantForAccessibility="no")
        flip=ET.Element("ViewFlipper")
        setattrs(flip,id="@+id/widget_flip_"+kind,layout_width="match_parent",layout_height="wrap_content",
                 animateFirstView="false",autoStart="false",
                 inAnimation="@anim/widget_flip_in",outAnimation="@anim/widget_flip_out")
        left.remove(clock)
        left.insert(index,flip)
        flip.extend([clock,previous])
    frame=root.find("./FrameLayout")
    flipper=next((view for view in frame.iter("ViewFlipper") if view.get(a("id"))=="@id/cat"),None)
    assert flipper is not None
    setattrs(flipper,paddingTop="12dp",paddingRight="3dp",paddingBottom="2dp")
    season=frame.find("./LinearLayout/FrameLayout/TextView")
    assert season is not None
    readable(season,"9sp")
    setattrs(season,paddingLeft="3dp",paddingRight="3dp")
    footer=root.find("./LinearLayout")
    assert footer is not None
    setattrs(footer,layout_height="17dp",paddingLeft="6dp",paddingRight="6dp",
             background="#00000000")
    texts=footer.findall("TextView")
    assert len(texts)==2
    for node in texts: readable(node,"9sp")
def main():
    res=Path(sys.argv[1])/"res"
    edit(res/"xml/cat_widget.xml",widget)
    edit(res/"drawable/rounded.xml",solid)
    edit(res/"drawable/chip.xml",solid)
    edit(res/"layout/widget.xml",layout)
    glass=ET.Element("shape",{a("shape"):"rectangle"})
    setattrs(ET.SubElement(glass,"corners"),radius="5dp")
    setattrs(ET.SubElement(glass,"gradient"),angle="270",startColor="#667B9AB9",
             centerColor="#99415268",endColor="#66364A64")
    setattrs(ET.SubElement(glass,"stroke"),width="1dp",color="#66EAF5FF")
    ET.ElementTree(glass).write(res/"drawable/clock_glass.xml",encoding="utf-8",xml_declaration=True)
    anim=res/"anim"
    anim.mkdir(exist_ok=True)
    for name,start,end,delay in (("in","0.08","1","115"),("out","1","0.08","0")):
        scale=ET.Element("scale")
        setattrs(scale,fromXScale="1",toXScale="1",fromYScale=start,toYScale=end,
                 pivotX="50%",pivotY="50%",duration="115",startOffset=delay)
        ET.ElementTree(scale).write(anim/f"widget_flip_{name}.xml",encoding="utf-8",xml_declaration=True)
    print("Compact 4x2 transparent widget resources patched; original view IDs preserved.")
if __name__=="__main__": main()
