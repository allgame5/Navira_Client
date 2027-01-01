#!/usr/bin/env python3
"""Zeichnet alle Bilder der Mod, die nicht aus NaviraMENUS stammen: Symbole, Flächen, Rand und Flügel.

Aufruf: tools/icons.py   (braucht Pillow und rsvg-convert)
"""
import io
import math
import re
import subprocess
from pathlib import Path

from PIL import Image

root = Path(__file__).resolve().parent.parent
assets = root / "mod/core/src/main/resources/assets/naviraclient/textures"
P = lambda d: f'<path d="{d}"/>'
C = lambda x, y, r: f'<circle cx="{x}" cy="{y}" r="{r}"/>'
R = lambda x, y, w, h, r=2: f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}"/>'
F = lambda x, y, r=1: f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" stroke="none"/>'

ICONS = {
    "GAUGE": P("M4.5 18a9 9 0 1 1 15 0") + P("M12 13l4-4") + F(12, 13, 1.5),
    "MOUSE": R(6, 3, 12, 18, 6) + P("M12 7v3"),
    "KEYBOARD": R(2, 5, 20, 14) + P("M8 15h8") + F(6.5, 9.5) + F(10, 9.5) + F(14, 9.5) + F(17.5, 9.5),
    "SHIELD": P("M12 3l8 3v5c0 5-3.4 8.4-8 10-4.6-1.6-8-5-8-10V6z"),
    "FLASK": P("M9 3h6M10 3v6L4.8 18a2 2 0 0 0 1.7 3h11a2 2 0 0 0 1.7-3L14 9V3M7.5 15h9"),
    "PIN": P("M12 21.5C8 17.5 5 14 5 10a7 7 0 0 1 14 0c0 4-3 7.500-7 11.500z") + C(12, 10, 2.5),
    "WIFI": P("M5 20v-3M10 20v-7M15 20V9M20 20V4"),
    "ZAP": P("M13 3L5 13.500h6L10 21l8.500-10.500H12z"),
    "CLOCK": C(12, 12, 9) + P("M12 7v5l3.500 2"),
    "COMPASS": C(12, 12, 9) + P("M15.800 8.200l-2 5.600-5.600 2 2-5.600z"),
    "CPU": R(6, 6, 12, 12) + R(10, 10, 4, 4, .5) + P("M9 6V3M15 6V3M9 21v-3M15 21v-3M6 9H3M6 15H3M21 9h-3M21 15h-3"),
    "HAMMER": P("M13.500 9.500L5 18a2 2 0 0 0 2.800 2.800L16 12.500M10 6l3-2.500c2-1 4.500-.500 6 1l-1 2 2.500 2.500-3 3z"),
    "DROP": P("M12 3c3.500 4 6 7 6 10.500a6 6 0 0 1-12 0C6 10 8.500 7 12 3z"),
    "FLAME": P("M12 21a6.500 6.500 0 0 1-6.500-6.500C5.500 11 8 9.500 9 6c3 1.500 3.500 4 3.500 5.500 1-.500 1.700-1.500 1.900-2.700 2.400 1.700 4.100 3.700 4.100 5.900A6.500 6.500 0 0 1 12 21z"),
    "HEART": P("M12 20.500C7 17 3 13.500 3 9a4.800 4.800 0 0 1 9-2.300A4.800 4.800 0 0 1 21 9c0 4.500-4 8-9 11.500z"),
    "CROSSHAIR": C(12, 12, 8) + P("M12 2v6M12 16v6M2 12h6M16 12h6"),
    "RULER": P("M3 15.500L15.500 3 21 8.500 8.500 21zM7 11.500l2 2M10 8.500l2 2M13 5.500l2 2"),
    "TIMER": C(12, 14, 7.500) + P("M9.500 2.500h5M12 10v4"),
    "VOLUME": P("M11 5L6.500 9H3v6h3.500l4.500 4zM15 9.500a4 4 0 0 1 0 5M18 6.500a8 8 0 0 1 0 11"),
    "TARGET": C(12, 12, 9) + C(12, 12, 5) + F(12, 12, 1.5),
    "SKULL": P("M8 19v-2.500C5.500 15 4 13 4 10.500a8 7.500 0 0 1 16 0c0 2.500-1.500 4.500-4 6V19a1.500 1.500 0 0 1-1.500 1.500h-5A1.500 1.500 0 0 1 8 19z") + F(9, 11, 1.6) + F(15, 11, 1.6),
    "BOW": P("M4 20L18 6M13 5.500c4-1 5.500 0 5.500 0s1 1.500 0 5.500M4 20l-.500-4M4 20l4 .500M7 4c7 1 12 6 13 13"),
    "SUN": C(12, 12, 4) + P("M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M5.300 18.700l1.400-1.400M17.300 6.700l1.400-1.400"),
    "TAG": P("M3.500 11V5a1.500 1.500 0 0 1 1.500-1.500h6L20.500 13a1.500 1.500 0 0 1 0 2.100l-5.400 5.400a1.500 1.500 0 0 1-2.100 0z") + F(8, 8, 1.4),
    "MOON": P("M20 14A8.500 8.500 0 1 1 10 4a7 7 0 0 0 10 10z"),
    "CLOUD": P("M7 14.500a4 4 0 0 1 .500-8 5.500 5.500 0 0 1 10.300 1.500 3.500 3.500 0 0 1 .200 6.500M8.500 17.500L7.500 20M12.500 17.500l-1 2.500M16.500 17.500l-1 2.500"),
    "SPARKLES": P("M10 5l1.800 4.700L16.500 11.500l-4.700 1.800L10 18l-1.800-4.700L3.500 11.500l4.700-1.800zM18.500 3v4M16.500 5h4M19 16.500v3M17.500 18h3"),
    "BOX": P("M12 3l8 4.500v9L12 21l-8-4.500v-9zM4 7.500l8 4.500 8-4.500M12 12v9"),
    "FRAME": P("M8 3.500H5.500a2 2 0 0 0-2 2V8M16 3.500h2.500a2 2 0 0 1 2 2V8M8 20.500H5.500a2 2 0 0 1-2-2V16M16 20.500h2.500a2 2 0 0 0 2-2V16M12 8v5") + F(12, 16.3, 1.2),
    "WAVES": P("M3 7c2-1.700 4-1.700 6 0s4 1.700 6 0 4-1.700 6 0M3 12.500c2-1.700 4-1.700 6 0s4 1.700 6 0 4-1.700 6 0M3 18c2-1.700 4-1.700 6 0s4 1.700 6 0 4-1.700 6 0"),
    "SCAN": P("M8 3.500H5.500a2 2 0 0 0-2 2V8M16 3.500h2.500a2 2 0 0 1 2 2V8M8 20.500H5.500a2 2 0 0 1-2-2V16M16 20.500h2.500a2 2 0 0 0 2-2V16") + R(8, 8, 8, 8, 1),
    "FEATHER": P("M20 4c-6-1-13 3-13 10v3h3c7 0 11-7 10-13zM4 20L15 9M10 14h5"),
    "MESSAGE": P("M21 11.500a8 7.500 0 0 1-11.500 6.700L4 20l1.700-4.700A7.500 7.500 0 1 1 21 11.500z"),
    "REFRESH": P("M20 11A8 8 0 0 0 5.500 7.500L4 9M4 4v5h5M4 13a8 8 0 0 0 14.500 3.500L20 15M20 20v-5h-5"),
    "FLAG": P("M5 21V4c3-1.500 5 1.500 8 1.500 2.500 0 4-1 6-1.500v9.500c-2 .500-3.500 1.500-6 1.500-3 0-5-3-8-1.500"),
    "CHAT": P("M3 5.500A1.500 1.500 0 0 1 4.500 4h9A1.500 1.500 0 0 1 15 5.500v6a1.500 1.500 0 0 1-1.500 1.500H7l-4 3.500zM18.500 9A1.500 1.500 0 0 1 21 10.500V20l-3.500-3H11a1.500 1.500 0 0 1-1.500-1"),
    "TYPE": P("M5 7V4.500h14V7M12 4.500v15M9 19.500h6"),
    "CAMERA": P("M4.500 7H8l1.500-2.500h5L16 7h3.500A1.500 1.500 0 0 1 21 8.500v9a1.500 1.500 0 0 1-1.500 1.500h-15A1.500 1.500 0 0 1 3 17.500v-9A1.500 1.500 0 0 1 4.500 7z") + C(12, 13, 3.5),
    "ALERT": P("M12 4L2.800 19.500h18.400zM12 10v4") + F(12, 16.8, 1.2),
    "ZOOM": C(10.5, 10.5, 7) + P("M20.500 20.500l-5-5M10.500 7.500v6M7.500 10.500h6"),
    "ROTATE": P("M3 12c0-2.500 4-4.500 9-4.500s9 2 9 4.500-4 4.500-9 4.500h-1M14 13.500l-3 3 3 3") + F(12, 11.5, 1.2),
    "LAYERS": P("M12 3l9 4.500-9 4.500-9-4.500zM3 12l9 4.500 9-4.500M3 16.500L12 21l9-4.500"),
    "SEARCH": C(10.5, 10.5, 7) + P("M20.500 20.500l-5-5"),
    "SLIDERS": P("M3 8h10M19 8h2M3 16h2M11 16h10") + C(16, 8, 3) + C(8, 16, 3),
    "PALETTE": P("M12 3a9 9 0 0 0 0 18c1.500 0 2-1 2-2 0-1.500-1-1.500-1-2.700s1-1.800 2-1.800h2.500A3.500 3.500 0 0 0 21 11c0-4.500-4-8-9-8z") + F(7.5, 11.5, 1.2) + F(10, 7.5, 1.2) + F(15, 7.5, 1.2),
    "USER": C(12, 8, 4) + P("M4.500 20.500c.500-4 3.500-6 7.500-6s7 2 7.500 6"),
    "BACK": P("M15 5l-7 7 7 7"),
    "NEXT": P("M9 5l7 7-7 7"),
    "PLUS": P("M12 5v14M5 12h14"),
    "TRASH": P("M4 6.500h16M9 6.500V4h6v2.500M6 6.500l1 14h10l1-14M10 10.500v6M14 10.500v6"),
    "COPY": R(9, 9, 12, 12) + P("M5 15H4.500A1.500 1.500 0 0 1 3 13.500v-9A1.500 1.500 0 0 1 4.500 3h9A1.500 1.500 0 0 1 15 4.500V5"),
    "PASTE": P("M12 3v12M7 10.500l5 5 5-5M4 20.500h16"),
    "MOVE": P("M12 3v18M3 12h18M9.500 5.500L12 3l2.500 2.500M9.500 18.500L12 21l2.500-2.500M5.500 9.500L3 12l2.500 2.500M18.500 9.500L21 12l-2.500 2.500"),
    "CHECK": P("M4.500 12.500l5 5 10-11"),
    "CLOSE": P("M6 6l12 12M18 6L6 18"),
    "MONITOR": R(2.5, 4, 19, 13) + P("M8.500 21h7M12 17v4"),
    "SWORDS": P("M3.500 3.500l12 12M20.500 3.500l-12 12M12.700 18.500l5.800-5.800M16.500 16.500l4 4M11.300 18.500l-5.800-5.800M7.500 16.500l-4 4"),
    "FOLDER": P("M3 18V6a1.500 1.500 0 0 1 1.500-1.500H9l2.500 3h8A1.500 1.500 0 0 1 21 9v9a1.500 1.500 0 0 1-1.500 1.500h-15A1.500 1.500 0 0 1 3 18z"),
    "EYE": P("M2.500 12C5 7.500 8 5.500 12 5.500s7 2 9.500 6.500c-2.500 4.500-5.500 6.500-9.500 6.500S5 16.500 2.500 12z") + C(12, 12, 3),
    "TERMINAL": P("M5 6l6 6-6 6M13 18h6"),
    "DOT": F(12, 12, 5),
    "OPEN": P("M14 4h6v6M20 4l-9 9M18 14v4.500a1.500 1.500 0 0 1-1.500 1.500h-11A1.500 1.500 0 0 1 4 18.500v-11A1.500 1.500 0 0 1 5.500 6H10"),
    "UNDO": P("M4 9.500h10.500a5 5 0 0 1 0 10H9M8 5L4 9.500 8 14"),
    "TOOL": P("M14.500 6.500a4.500 4.500 0 0 1 5.700-3l-3 3 .800 2.500 2.500.800 3-3a4.500 4.500 0 0 1-6 5.700L9.800 20.200a2.300 2.300 0 0 1-3.300-3.300l7.700-7.700a4.500 4.500 0 0 1 .300-2.700z").replace("M14.500", "M13.500"),
    "LEAF": P("M20 4C10 4 5 8 5 14c0 3 2 5 5 5 7 0 10-6 10-15zM4 21c2-5 6-8 11-11"),
    "GLOBE": C(12, 12, 9) + P("M3 12h18M12 3c3 3 4 6 4 9s-1 6-4 9c-3-3-4-6-4-9s1-6 4-9z"),
    "USERS": C(9, 8, 3.5) + P("M2.500 20c.400-3.700 3-5.500 6.500-5.500s6.100 1.800 6.500 5.500M15.500 4.800a3.500 3.500 0 0 1 0 6.400M18 15c2 .800 3.200 2.500 3.500 5"),
    "TOTEM": P("M8 3h8v6h4v4h-4l-1.500 8h-5L8 13H4V9h4zM10.500 6v.500M13.500 6v.500"),
    "GRID": R(3, 3, 7.5, 7.5, 1.5) + R(13.5, 3, 7.5, 7.5, 1.5) + R(3, 13.5, 7.5, 7.5, 1.5) + R(13.5, 13.5, 7.5, 7.5, 1.5),
    "BULB": P("M9 17.500c0-2-3-3.500-3-7.500a6 6 0 0 1 12 0c0 4-3 5.500-3 7.500zM10 21h4"),
    "APPLE": P("M12 7.500c-2-1.500-7-1.500-7 4.500 0 5 3 9 5 9 1 0 1-.500 2-.500s1 .500 2 .500c2 0 5-4 5-9 0-6-5-6-7-4.500zM12 7c0-2 1-3.500 3-4"),
    "STAR": P("M12 3l2.700 5.800 6.300.800-4.600 4.400 1.200 6.300L12 17.200l-5.600 3.100 1.200-6.300L3 9.600l6.300-.800z"),
    "RUN": F(15, 4.5, 2) + P("M6 11l4-3 4 1.500-2.500 5 3.500 2.500-1 4.500M10.500 15.500L8.500 19H5M14 10l2.500 2.500H20"),
    "DOWN": P("M12 4v12M7 11.500l5 5 5-5M5 20.500h14"),
    "BELL": P("M6 9.500a6 6 0 0 1 12 0c0 6 2.500 7 2.500 7h-17S6 15.500 6 9.500zM10 20a2.300 2.300 0 0 0 4 0"),
}
BLUR = '{"texture": {"blur": true, "clamp": true}}'


def svg(text, width, height):
    data = subprocess.run(["rsvg-convert", "-w", str(width), "-h", str(height)], input=text.encode(), capture_output=True, check=True).stdout
    return Image.open(io.BytesIO(data)).convert("RGBA")


def white(image):
    """Durchsichtige Bildpunkte weiß statt schwarz, sonst entstehen beim Skalieren dunkle Ränder."""
    result = Image.new("RGBA", image.size, (255, 255, 255, 0))
    result.putalpha(image.getchannel("A"))
    return result


def save(image, name, blur=True):
    path = assets / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)
    if blur:
        path.with_name(path.name + ".mcmeta").write_text(BLUR)


names = re.search(r"enum Icon \{(.*?);", (root / "mod/core/src/main/java/eu/codeflash/naviraclient/Icon.java").read_text(), re.S).group(1).replace(",", " ").split()
assert set(names) == set(ICONS), set(names) ^ set(ICONS)
cell, columns = 80, 8
sheet = Image.new("RGBA", (cell * columns, cell * math.ceil(len(names) / columns)))
for i, name in enumerate(names):
    image = svg(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-1 -1 26 26" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{ICONS[name]}</svg>', cell, cell)
    sheet.paste(image, (i % columns * cell, i // columns * cell))
save(white(sheet), "gui/icons")


def surface(width, height, radius, fill, opacity, line):
    """Abgerundete Fläche in achtfacher Größe mit feinem hellem Rand."""
    return svg(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width} {height}"><rect x=".25" y=".25" width="{width - .5}" height="{height - .5}" rx="{radius}" '
               f'fill="{fill}" fill-opacity="{opacity}" stroke="#fff" stroke-opacity="{line}" stroke-width=".5"/></svg>', width * 8, height * 8)


save(surface(64, 14, 3, "#0D1119", 0.86, 0.10), "gui/ui/hud")
save(surface(128, 64, 6, "#0E121B", 0.965, 0.11), "gui/ui/window")
save(white(svg('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16"><circle cx="8" cy="8" r="7.500" fill="#fff"/></svg>', 64, 64)), "gui/dot")

# ---------------------------------------------------------------- Die zwanzig Stile der Anzeigen (Look.java)
# Je Stil ein Bild mit drei Ebenen untereinander: Fläche in festen Farben, Akzent zum Einfärben, volle Form für gedrückte
# Tasten. In jeder Ebene liegen dieselben fünf Größen, rundum mit Platz für Leuchten und Schatten.
MARGIN, SHEET_W, LAYER_H, FACTOR = 4, 128, 70, 6
CELLS = [(0, 0, 48, 14), (56, 0, 61, 12), (0, 22, 40, 40), (48, 22, 19, 19), (75, 22, 29, 19)]
DARK = "#0D1119"


def rect(w, h, r, extra, inset=0.0):
    r = min(r, h / 2, w / 2)
    return f'<rect x="{inset}" y="{inset}" width="{w - 2 * inset}" height="{h - 2 * inset}" rx="{max(0, r - inset)}" {extra}/>'


def cut(w, h, c, extra, i=0.0):
    """Zwei Ecken schräg abgeschnitten, oben links und unten rechts."""
    return f'<path d="M{c + i * .6} {i}H{w - i}V{h - c - i * .6}L{w - c - i * .6} {h - i}H{i}V{c + i * .6}z" {extra}/>'


def dark(w, h, r, opacity=.88, line=.10):
    return rect(w, h, r, f'fill="{DARK}" fill-opacity="{opacity}"') + rect(w, h, r, f'fill="none" stroke="#fff" stroke-opacity="{line}" stroke-width=".5"', .25)


def box(x, y, w, h, color, opacity=1):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{color}" fill-opacity="{opacity}" shape-rendering="crispEdges"/>'


LOOKS = {
    "navira": (lambda w, h: dark(w, h, 3), None, lambda w, h: rect(w, h, 3, 'fill="#fff"')),
    "glass": (lambda w, h: rect(w, h, 4, 'fill="url(#glas)"') + rect(w, h, 4, 'fill="none" stroke="url(#kante)" stroke-width=".6"', .3), None,
              lambda w, h: rect(w, h, 4, 'fill="#fff"')),
    "stripe": (lambda w, h: dark(w, h, 2.2), lambda w, h: f'<rect x="2" y="2.500" width="1.800" height="{h - 5}" rx=".9" fill="#fff"/>',
               lambda w, h: rect(w, h, 2.2, 'fill="#fff"')),
    "neon": (lambda w, h: rect(w, h, 3.5, 'fill="#06080E" fill-opacity=".82"'),
             lambda w, h: rect(w, h, 3.5, 'fill="#fff" fill-opacity=".07"') + rect(w, h, 3.5, 'fill="none" stroke="#fff" stroke-width="1.700" filter="url(#glut)"', .4)
             + rect(w, h, 3.5, 'fill="none" stroke="#fff" stroke-width=".8"', .4), lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
    "gradient": (lambda w, h: rect(w, h, 3.5, 'fill="#000" fill-opacity=".45" filter="url(#schatten)"'), lambda w, h: rect(w, h, 3.5, 'fill="url(#verlauf)"'),
                 lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
    "outline": (lambda w, h: rect(w, h, 3, 'fill="#05070B" fill-opacity=".24"'), lambda w, h: rect(w, h, 3, 'fill="none" stroke="#fff" stroke-width=".9"', .45),
                lambda w, h: rect(w, h, 3, 'fill="#fff"')),
    "pill": (lambda w, h: dark(w, h, 7, .9, .06), lambda w, h: rect(w, h, 7, 'fill="none" stroke="#fff" stroke-opacity=".6" stroke-width=".7"', .35),
             lambda w, h: rect(w, h, 7, 'fill="#fff"')),
    "minimal": (None, lambda w, h: f'<rect x="3" y="{h - 1.5}" width="{w - 6}" height="1.100" rx=".5" fill="url(#aus)"/>', lambda w, h: rect(w, h, 2, 'fill="#fff" fill-opacity=".85"')),
    "cyber": (lambda w, h: cut(w, h, 4, 'fill="#080B12" fill-opacity=".9"') + cut(w, h, 4, 'fill="none" stroke="#fff" stroke-opacity=".10" stroke-width=".5"', .25),
              lambda w, h: f'<path d="M.5 7V4.300L4.300 .5H8M{w - .5} {h - 7}V{h - 4.3}L{w - 4.3} {h - .5}H{w - 8}" fill="none" stroke="#fff" stroke-width="1"/>'
                           f'<path d="M{w - 4} .5H{w - .5}V4M4 {h - .5}H.5V{h - 4}" fill="none" stroke="#fff" stroke-opacity=".55" stroke-width=".7"/>', lambda w, h: cut(w, h, 4, 'fill="#fff"')),
    "light": (lambda w, h: rect(w, h, 3.5, 'fill="#000" fill-opacity=".5" filter="url(#schatten)"') + rect(w, h, 3.5, 'fill="#F5F7FC" fill-opacity=".96"')
              + rect(w, h, 3.5, 'fill="none" stroke="#fff" stroke-width=".5"', .25), None, lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
    # Wie Minecraft selbst: gerade Kanten auf ganzen Bildpunkten, dazu die Schrift von Minecraft.
    "vanilla": (lambda w, h: box(0, 0, w, h, "#000", .5), None, lambda w, h: box(0, 0, w, h, "#fff")),
    "inventory": (lambda w, h: box(0, 1, w, h - 2, "#000") + box(1, 0, w - 2, h, "#000") + box(1, 1, w - 2, h - 2, "#C6C6C6") + box(1, 1, w - 3, 1, "#fff") + box(1, 1, 1, h - 3, "#fff")
                  + box(2, h - 2, w - 3, 1, "#555") + box(w - 2, 2, 1, h - 3, "#555"), None, lambda w, h: box(1, 1, w - 2, h - 2, "#fff")),
    "tooltip": (lambda w, h: box(0, 1, w, h - 2, "#100010", .94) + box(1, 0, w - 2, 1, "#100010", .94) + box(1, h - 1, w - 2, 1, "#100010", .94) + box(1, 1, w - 2, 1, "#5000FF", .55)
                + box(1, h - 2, w - 2, 1, "#28007F", .7) + f'<rect x="1" y="2" width="1" height="{h - 4}" fill="url(#lila)"/><rect x="{w - 2}" y="2" width="1" height="{h - 4}" fill="url(#lila)"/>', None,
                lambda w, h: box(1, 1, w - 2, h - 2, "#fff")),
    "soft": (lambda w, h: rect(w, h, 5, 'fill="#000" fill-opacity=".7" filter="url(#weich)"') + rect(w, h, 5, 'fill="#1A2130" fill-opacity=".96"') + rect(w, h, 5, 'fill="none" stroke="url(#kante)" stroke-opacity=".5" stroke-width=".4"', .2),
             None, lambda w, h: rect(w, h, 5, 'fill="#fff"')),
    "topbar": (lambda w, h: rect(w, h, 2.5, f'fill="{DARK}" fill-opacity=".9"'), lambda w, h: f'<path d="M0 2.500A2.500 2.500 0 0 1 2.500 0H{w - 2.5}A2.500 2.500 0 0 1 {w} 2.500V1.600H0z" fill="#fff"/><rect x="0" y="1.600" width="{w}" height="4" fill="url(#ab)"/>',
               lambda w, h: rect(w, h, 2.5, 'fill="#fff"')),
    "corners": (lambda w, h: box(0, 0, w, h, "#05070B", .42), lambda w, h: f'<path d="M.5 4.500V.5H4.500M{w - 4.5} .5H{w - .5}V4.500M{w - .5} {h - 4.5}V{h - .5}H{w - 4.5}M4.500 {h - .5}H.5V{h - 4.5}" fill="none" stroke="#fff" stroke-width="1"/>',
                lambda w, h: box(0, 0, w, h, "#fff")),
    "glow": (lambda w, h: rect(w, h, 3.5, 'fill="#090C14" fill-opacity=".92"'), lambda w, h: f'<rect x="0" y="{h - 7}" width="{w}" height="7" rx="3.500" fill="url(#auf)"/><rect x="3" y="{h - 1}" width="{w - 6}" height="1" rx=".5" fill="#fff"/>',
             lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
    "gold": (lambda w, h: rect(w, h, 3, 'fill="#15110A" fill-opacity=".94"') + rect(w, h, 3, 'fill="none" stroke="url(#gold)" stroke-width="1.100"', .55) + rect(w, h, 3, 'fill="none" stroke="#F7D98A" stroke-opacity=".22" stroke-width=".4"', 1.8), None,
             lambda w, h: rect(w, h, 3, 'fill="#fff"')),
    "ice": (lambda w, h: rect(w, h, 3.5, 'fill="url(#eis)"') + rect(w, h, 3.5, 'fill="none" stroke="#E8FBFF" stroke-opacity=".8" stroke-width=".6"', .3), None, lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
    "midnight": (lambda w, h: rect(w, h, 3.5, 'fill="url(#nacht)"') + rect(w, h, 3.5, 'fill="none" stroke="#B9A6FF" stroke-opacity=".38" stroke-width=".6"', .3), None, lambda w, h: rect(w, h, 3.5, 'fill="#fff"')),
}
DEFS = """<defs>
<linearGradient id="glas" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".34"/><stop offset=".5" stop-color="#fff" stop-opacity=".17"/><stop offset="1" stop-color="#fff" stop-opacity=".11"/></linearGradient>
<linearGradient id="kante" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity=".18"/></linearGradient>
<linearGradient id="verlauf" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#8E8E9C"/></linearGradient>
<linearGradient id="aus" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity=".12"/></linearGradient>
<linearGradient id="lila" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5000FF" stop-opacity=".55"/><stop offset="1" stop-color="#28007F" stop-opacity=".7"/></linearGradient>
<linearGradient id="ab" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".32"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<linearGradient id="auf" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#fff" stop-opacity=".42"/></linearGradient>
<linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF0B8"/><stop offset=".35" stop-color="#D9A33A"/><stop offset=".65" stop-color="#9A6A1C"/><stop offset="1" stop-color="#F6D27A"/></linearGradient>
<linearGradient id="eis" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5FB6DC" stop-opacity=".82"/><stop offset="1" stop-color="#1F5F8C" stop-opacity=".86"/></linearGradient>
<linearGradient id="nacht" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#3A1F78" stop-opacity=".95"/><stop offset="1" stop-color="#0E1B4D" stop-opacity=".95"/></linearGradient>
<filter id="weich" x="-50%" y="-50%" width="200%" height="200%"><feOffset dy="1"/><feGaussianBlur stdDeviation="1.400"/></filter>
<filter id="glut" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.300"/></filter>
<filter id="schatten" x="-50%" y="-50%" width="200%" height="200%"><feOffset dy=".7"/><feGaussianBlur stdDeviation="1.100"/></filter>
</defs>"""
for name, layers in LOOKS.items():
    parts = []
    for layer, draw in enumerate(layers):
        for x, y, w, h in CELLS if draw else []:
            parts.append(f'<g transform="translate({x + MARGIN} {y + MARGIN + layer * LAYER_H})">{draw(w, h)}</g>')
    image = svg(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {SHEET_W} {3 * LAYER_H}">{DEFS}{"".join(parts)}</svg>', SHEET_W * FACTOR, 3 * LAYER_H * FACTOR)
    # Akzent und Form werden eingefärbt; durchsichtige Bildpunkte brauchen dort Weiß, sonst werden die Kanten dunkel.
    pixels = image.load()
    for py in range(LAYER_H * FACTOR, image.height):
        for px in range(image.width):
            if pixels[px, py][3] == 0:
                pixels[px, py] = (255, 255, 255, 0)
    save(image, f"gui/look/{name}")

# Weicher Rand für die Schadensfarbe: außen deckend, zur Mitte durchsichtig.
edge = Image.new("RGBA", (160, 90))
edge.putdata([(255, 255, 255, round(255 * min(1, max(0, (((x - 79.5) / 80) ** 2 + ((y - 44.5) / 45) ** 2) - 0.45) / 1.35) ** 1.4)) for y in range(90) for x in range(160)])
save(edge, "gui/edge")

# Ein Flügel, die Wurzel links. Lange Schwungfedern außen, kurze Deckfedern innen. Eingefärbt wird im Spiel.
feathers = []
for row, (count, start, stop, long, wide, shade) in enumerate([(9, -30, 72, 96, 9.5, 0xB8), (8, -28, 58, 66, 8.5, 0xDA), (6, -24, 42, 38, 7.5, 0xFF)]):
    for i in range(count):
        t = i / (count - 1)
        angle = start + (stop - start) * t
        length = long * (1 - 0.42 * t)
        x, y = 8 + 20 * (1 - t) * (1 - row * .2), 68 - 18 * (1 - t) * (1 - row * .2) + 4 * t
        grey = round(shade * (1 - 0.18 * (i % 2)))
        color = f"#{grey:02X}{grey:02X}{grey:02X}"
        feathers.append((i, f'<g transform="translate({x:.1f} {y:.1f}) rotate({angle:.1f})"><path d="M0 {-wide / 2.4:.1f}C{length * .5:.1f} {-wide:.1f} {length * .9:.1f} {-wide * .7:.1f} {length:.1f} 0'
                        f'C{length * .9:.1f} {wide * .5:.1f} {length * .5:.1f} {wide * .6:.1f} 0 {wide / 2.4:.1f}z" fill="{color}"/>'
                        f'<path d="M2 0L{length * .92:.1f} 0" stroke="#fff" stroke-opacity=".35" stroke-width=".7"/></g>'))
wing = svg('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 128 128">' + "".join(f for _, f in feathers)
           + '<path d="M5 74C10 62 18 52 32 46" stroke="#fff" stroke-width="7" stroke-linecap="round" fill="none"/></svg>', 512, 512)
save(wing, "entity/wing")


# ---------------------------------------------------------------- Navira-Logo neben Spielernamen (VisualModules.Badge)
# Zwölf Formen in zwei Ebenen: unten die Form in Grautönen zum Einfärben, oben das weiße N. Als Zeichen einer Schrift gibt es
# sie für jede GUI-Größe in genau passender Auflösung, denn Minecraft verkleinert Schriftbilder nicht weich.
# Kanten liegen auf Vielfachen von 4, das ist ein Bildpunkt der normalen Minecraft-Schrift.
LETTER = '<path d="M8 8h5l7 9.500V8h4v16h-5l-7-9.500V24H8z" fill="#fff"/>'
SMALLER = '<g transform="translate(16 16) scale(.82) translate(-16 -16)">' + LETTER + "</g>"
SHADES = """<defs>
<linearGradient id="v" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#aeaeba"/></linearGradient>
<linearGradient id="d" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#8a8a98"/></linearGradient>
</defs>"""


def star(points, outer, inner, cx=16, cy=17):
    spots = [(cx + (outer if i % 2 == 0 else inner) * math.sin(math.pi * i / points), cy - (outer if i % 2 == 0 else inner) * math.cos(math.pi * i / points)) for i in range(2 * points)]
    return "M" + "L".join(f"{x:.2f} {y:.2f}" for x, y in spots) + "z"


def pixels(rows, colors):
    return "".join(f'<rect x="{x * 4}" y="{y * 4}" width="4" height="4" fill="{colors[c]}" shape-rendering="crispEdges"/>' for y, row in enumerate(rows) for x, c in enumerate(row) if c in colors)


SHIELD = "M16 0L31 4.500V15c0 8.500-6.200 14-15 17C7.200 29 1 23.500 1 15V4.500z"
HEXAGON = "M16 0l14.500 8v16L16 32 1.500 24V8z"
HEART = "M16 31C7 24 0 18 0 10.500 0 5.500 3.800 2 8.300 2c3.300 0 6.100 1.800 7.700 4.700C17.600 3.800 20.400 2 23.700 2 28.200 2 32 5.500 32 10.500 32 18 25 24 16 31z"
BADGES = [
    ('<rect width="32" height="32" rx="8" fill="url(#v)"/>', LETTER),
    ('<rect x="0" y="8" width="9" height="24" rx="2.500" fill="#fff"/><rect x="23" y="0" width="9" height="24" rx="2.500" fill="#c2c2cc"/>',
     '<path d="M9 8.500l14 7v9l-14-7z" fill="#fff"/>'),
    ('<circle cx="16" cy="16" r="16" fill="url(#v)"/>', LETTER),
    ('<path d="M4 0h8l8 15V0h8v32h-8l-8-15v15H4z" fill="url(#v)"/>', None),
    (f'<path d="{SHIELD}" fill="url(#v)"/>', '<g transform="translate(0 -1.500)">' + LETTER + "</g>"),
    (f'<path d="{HEXAGON}" fill="url(#d)"/>', LETTER),
    ('<rect x="1.800" y="1.800" width="28.400" height="28.400" rx="8" fill="#000" fill-opacity=".35" stroke="#fff" stroke-width="3.600"/>' + SMALLER, None),
    (f'<path d="{star(5, 17, 7.6)}" fill="url(#v)" stroke="url(#v)" stroke-width="2.500" stroke-linejoin="round"/>', None),
    ('<path d="M1 8l7.500 6L16 3l7.500 11L31 8l-3 15H4z" fill="url(#v)" stroke="url(#v)" stroke-width="2" stroke-linejoin="round"/><rect x="4" y="25" width="24" height="4.500" rx="1.500" fill="#c9c9d4"/>', None),
    ('<path d="M7.500 3h17L32 12H0z" fill="#fff"/><path d="M0 12h32L16 31z" fill="#a9a9b6"/><path d="M10 12h12l-6 19z" fill="#dcdce6"/><path d="M7.500 3L10 12H0zM24.500 3L22 12h10z" fill="#c4c4d0"/>', None),
    (f'<path d="{HEART}" fill="url(#v)"/>', '<g transform="translate(0 -2.500)">' + SMALLER + "</g>"),
    (pixels(["aaaaaaaa", "bbbbbbbb", "bbbbbbbb", "bbbbbbbb", "bbbbbbbb", "bbbbbbbb", "bbbbbbbb", "cccccccc"], {"a": "#ffffff", "b": "#b8b8c4", "c": "#70707c"}),
     pixels(["", " w    w", " ww   w", " w w  w", " w  w w", " w   ww", " w    w"], {"w": "#ffffff"})),
]


def badge_sheet(size):
    sheet = Image.new("RGBA", (size * len(BADGES), 2 * size))
    for i, layers in enumerate(BADGES):
        for row, shape in enumerate(layers):
            image = svg(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32">{SHADES}{shape or ""}</svg>', size, size)
            # Fast durchsichtiger Punkt ganz rechts: So sind alle Zeichen gleich breit und liegen genau übereinander.
            if image.getpixel((size - 1, 0))[3] == 0:
                image.putpixel((size - 1, 0), (255, 255, 255, 1))
            sheet.paste(image, (i * size, row * size))
    return sheet


import json

for scale in range(1, 7):
    save(badge_sheet(8 * scale), f"font/badge_{scale}", blur=False)
    lower, upper = ("".join(chr(start + i) for i in range(len(BADGES))) for start in (0xE001, 0xE021))
    (assets.parent / f"font/badge_{scale}.json").write_text(json.dumps({"providers": [
        {"type": "space", "advances": {chr(0xE000): -9, chr(0xE010): 2}},
        {"type": "bitmap", "file": f"naviraclient:font/badge_{scale}.png", "height": 8, "ascent": 7, "chars": [lower, upper]},
    ]}, indent=2) + "\n")
save(badge_sheet(96), "gui/badge")
