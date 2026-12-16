#!/usr/bin/env python3
"""Render legacy launcher PNGs and adaptive foregrounds from a shared design."""
from pathlib import Path
from subprocess import run
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1] / "app/src"
ROAD = "M 32,69 L 47,46 C 51,40 56,40 61,46 L 76,69"
LANE = "M 54,49 L 54,52 M 54,58 L 54,63 M 54,69 L 54,74"
PALETTES = {
    "automotive": ("drive", "#071C25", "#64F5DF", "#CBFFF2"),
    "companion": ("companion", "#101C35", "#8DBBFF", "#E0F3FF"),
}
for flavor, (stem, bg, accent, light) in PALETTES.items():
    res = ROOT / flavor / "res"
    framing = (
        [("M 27,64 L 36,43 Q 38,38 43,38 L 65,38 Q 70,38 72,43 L 81,64", "#257273", 2.5),
         ("M 26,68 L 33,68 M 75,68 L 82,68", light, 2.5)]
        if flavor == "automotive" else
        [("M 45,30 L 63,30 Q 69,30 69,36 L 69,73 Q 69,79 63,79 L 45,79 Q 39,79 39,73 L 39,36 Q 39,30 45,30 Z", "#6389CA", 3),
         ("M 51,36 L 57,36 M 51,74 L 57,74", light, 2.4)]
    )
    road = ROAD if flavor == "automotive" else "M 45,63 L 51,50 Q 54,44 57,50 L 63,63"
    lane = LANE if flavor == "automotive" else "M 54,53 L 54,55 M 54,60 L 54,65"
    strokes = framing + [(road, "#174D55" if flavor == "automotive" else "#324C7A", 9 if flavor == "automotive" else 6.5),
                         (road, accent, 5.5 if flavor == "automotive" else 3.5), (lane, light, 2.3)]
    mip = f"ic_{stem}_launcher"
    fg = f"{stem}_icon_road"
    color = f"{stem}_icon_background"
    paths = "\n".join(f'    <path android:pathData="{d}" android:fillColor="#00000000" android:strokeColor="{c}" android:strokeWidth="{w}" android:strokeLineCap="round" android:strokeLineJoin="round"/>' for d,c,w in strokes)
    vector = f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n{paths}\n</vector>\n'
    adaptive = f'<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n    <background android:drawable="@color/{color}"/>\n    <foreground android:drawable="@drawable/{fg}"/>\n</adaptive-icon>\n'
    for suffix, data in [(f"drawable/{fg}.xml",vector),(f"mipmap-anydpi-v26/{mip}.xml",adaptive),(f"values/{stem}_icon_colors.xml",f'<resources><color name="{color}">{bg}</color></resources>\n')]:
        target=res/suffix
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_text(data)
    shapes="".join(f'<path d="{d}" stroke="{c}" stroke-width="{w}"/>' for d,c,w in strokes)
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">
    <defs><linearGradient id="base" x2="0" y2="1"><stop stop-color="{bg}"/><stop offset="1" stop-color="#050B13"/></linearGradient></defs>
    <rect x="3" y="3" width="102" height="102" rx="24" fill="url(#base)" stroke="{accent}" stroke-opacity=".34" stroke-width="1.2"/>
    <g transform="translate(54 54) scale(1.28) translate(-54 -54)" fill="none" stroke-linecap="round" stroke-linejoin="round">{shapes}</g></svg>'''
    with TemporaryDirectory() as tmp:
        source=Path(tmp)/"icon.svg"
        source.write_text(svg)
        for dpi,size in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
            target=res/f"mipmap-{dpi}"/f"{mip}.png"
            target.parent.mkdir(parents=True,exist_ok=True)
            run(["inkscape",str(source),f"--export-filename={target}",f"--export-width={size}",f"--export-height={size}"],check=True)
