"""Phase 19A, deliverable D: five app-icon directions, drawn by hand as strokes (no fonts, no traced art).

Writes, per direction, design/logos/<n>-<name>/{background,foreground,monochrome}.svg on the 108 dp
adaptive-icon canvas (everything that matters inside the 66 dp safe circle), and PNG previews
(512 px and 48 px, light and dark launcher, monochrome themed) into qa/inbox/fase-19/out/logos/ (outside git).

    python3 tools/redesign/logos.py        (needs rsvg-convert and Pillow)
"""
import subprocess
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUT_SVG, OUT_PNG = ROOT / "design/logos", ROOT / "qa/inbox/fase-19/out/logos"

# Letters as strokes in their own boxes (units): J 10×24, S 13×24, 한 22×24. Round caps and joins.
J = "M9 1V15.5C9 20.5 6.6 23 3.6 23C1.8 23 0.4 22 -0.4 20.4"
S = "M12 4C10.8 2 8.8 1 6.6 1C3.6 1 1.4 3 1.4 5.8C1.4 12.2 12.4 10.2 12.4 17.4C12.4 20.8 9.9 23 6.6 23C3.9 23 1.9 21.8 0.8 19.8"
HAN = "M3.8 1.4H8.6M1 5H11.4M15.6 0.6V15M15.6 7.6H20.4M2.8 16.6V22.6H21.2"
HAN_O = (6.2, 10.6, 3.5)  # the circle of ㅎ: cx, cy, r


def glyphs(x, y, scale, color, width, han_only=False, js_only=False, gap=3.0):
    """JS and/or 한 side by side, top-left at (x, y)."""
    out, w = [], width / scale
    s = f'stroke="{color}" stroke-width="{w:.2f}" stroke-linecap="round" stroke-linejoin="round" fill="none"'
    if not han_only:
        out.append(f'<path d="{J}" {s}/><path transform="translate({10 + gap} 0)" d="{S}" {s}/>')
    if not js_only:
        dx = 0 if han_only else 10 + gap + 13 + gap * 2
        cx, cy, r = HAN_O
        out.append(f'<g transform="translate({dx} 0)"><path d="{HAN}" {s}/><circle cx="{cx}" cy="{cy}" r="{r}" {s}/></g>')
    return f'<g transform="translate({x} {y}) scale({scale})">{"".join(out)}</g>'


def svg(body, defs=""):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">{"<defs>" + defs + "</defs>" if defs else ""}{body}</svg>\n'


NIGHT = '<linearGradient id="n" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#00143E"/><stop offset="1" stop-color="#002864"/></linearGradient>'

DIRECTIONS = {
    # 1 · the current icon, simplified: the brush circle becomes two clean arcs, the tower goes, JS and 한 stay.
    "1-ring": dict(
        bg=svg('<rect width="108" height="108" fill="url(#n)"/>', NIGHT),
        fg=svg('<path d="M74 31A30 30 0 1 0 82 62" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" fill="none"/>'
               '<path d="M79 40A30 30 0 0 1 83 52" stroke="#468CE1" stroke-width="5" stroke-linecap="round" fill="none"/>'
               '<circle cx="80" cy="33" r="3" fill="#CD2E3A"/>'
               + glyphs(32, 30, 1.1, "#FFFFFF", 4.6, js_only=True) + glyphs(55, 58.5, 0.62, "#BFD9FF", 3.2, han_only=True)),
        mono=svg('<path d="M74 31A30 30 0 1 0 82 62" stroke="#000" stroke-width="5" stroke-linecap="round" fill="none"/>'
                 + glyphs(32, 30, 1.1, "#000", 4.6, js_only=True) + glyphs(55, 58.5, 0.62, "#000", 3.2, han_only=True)),
    ),
    # 2 · a dojang seal: 한 big, JS small, cut out of a red stamp on hanji paper.
    "2-seal": dict(
        bg=svg('<rect width="108" height="108" fill="#F4EEE2"/>'),
        fg=svg('<rect x="27" y="27" width="54" height="54" rx="10" fill="#CD2E3A"/>'
               '<rect x="31.5" y="31.5" width="45" height="45" rx="7" stroke="#F4EEE2" stroke-width="1.6" fill="none"/>'
               + glyphs(41, 33, 1.2, "#F4EEE2", 4.2, han_only=True) + glyphs(48.8, 65.5, 0.4, "#F4EEE2", 1.9, js_only=True)),
        mono=svg('<path fill-rule="evenodd" d="M37 27H71A10 10 0 0 1 81 37V71A10 10 0 0 1 71 81H37A10 10 0 0 1 27 71V37A10 10 0 0 1 37 27Z"/>'
                 '' + glyphs(41, 33, 1.2, "#FFF", 4.2, han_only=True)
                 + glyphs(48.8, 65.5, 0.4, "#FFF", 1.9, js_only=True)),
    ),
    # 3 · a syllable block: like a Hangul block, J and S sit on top and 한 fills the bottom, on the brand blue.
    "3-block": dict(
        bg=svg('<rect width="108" height="108" fill="#116EEE"/>'),
        fg=svg('<rect x="30" y="28" width="48" height="52" rx="9" fill="#FFFFFF"/>'
               '<path d="M35 54H73" stroke="#116EEE" stroke-opacity="0.25" stroke-width="1.2" stroke-linecap="round"/>'
               + glyphs(39.5, 34, 0.62, "#0047A0", 3.4, js_only=True, gap=12)
               + glyphs(42, 58, 0.86, "#0047A0", 3.6, han_only=True)
               + '<circle cx="73" cy="33" r="2.2" fill="#CD2E3A"/>'),
        mono=svg('<rect x="30" y="28" width="48" height="52" rx="9" fill="none" stroke="#000" stroke-width="3.4"/>'
                 + glyphs(39.5, 34, 0.62, "#000", 3.4, js_only=True, gap=12) + glyphs(42, 58, 0.86, "#000", 3.6, han_only=True)),
    ),
    # 4 · the tower J: the J's stem is N Seoul Tower, S beside it, and 한 is the moon over Seoul at night.
    "4-tower": dict(
        bg=svg('<rect width="108" height="108" fill="url(#n)"/><path d="M0 84C20 76 38 82 54 78S88 72 108 80V108H0Z" fill="#0047A0" fill-opacity="0.55"/>', NIGHT),
        fg=svg('<circle cx="68" cy="38" r="13" fill="#FFD27A"/>'
               + glyphs(60.5, 31.5, 0.6, "#00143E", 2.6, han_only=True)
               + '<path d="M44 26V31" stroke="#E5484D" stroke-width="2" stroke-linecap="round"/>'
               '<path d="M42.6 31H45.4L46 44H42Z" fill="#FFFFFF"/>'
               '<rect x="39" y="44" width="10" height="5" rx="2.5" fill="#FFFFFF"/>'
               '<path d="M44 49V70C44 76 40.5 79 36.5 79C33.6 79 31.6 77.6 30.6 75.4" stroke="#FFFFFF" stroke-width="4.6" stroke-linecap="round" stroke-linejoin="round" fill="none"/>'
               + f'<g transform="translate(53 55) scale(1)"><path d="{S}" stroke="#BFD9FF" stroke-width="4.4" stroke-linecap="round" stroke-linejoin="round" fill="none"/></g>'),
        mono=svg('<circle cx="68" cy="38" r="13" fill="#000"/>' + glyphs(60.5, 31.5, 0.6, "#FFF", 2.6, han_only=True)
                 + '<path d="M44 26V31" stroke="#000" stroke-width="2" stroke-linecap="round"/><path d="M42.6 31H45.4L46 44H42Z"/>'
                 '<rect x="39" y="44" width="10" height="5" rx="2.5"/>'
                 '<path d="M44 49V70C44 76 40.5 79 36.5 79C33.6 79 31.6 77.6 30.6 75.4" stroke="#000" stroke-width="4.6" stroke-linecap="round" fill="none"/>'
                 + f'<g transform="translate(53 55)"><path d="{S}" stroke="#000" stroke-width="4.4" stroke-linecap="round" fill="none"/></g>'),
    ),
    # 5 · two study cards: JS on the back card, 한 on the front one turning towards you; light and jade.
    "5-cards": dict(
        bg=svg('<rect width="108" height="108" fill="#EAF2FE"/>'),
        fg=svg('<g transform="rotate(-12 47 48)"><rect x="28" y="26" width="38" height="44" rx="7" fill="#116EEE"/>'
               + glyphs(34, 31, 0.55, "#FFFFFF", 3.0, js_only=True) + '</g>'
               '<g transform="rotate(8 60 62)"><rect x="44" y="44" width="32" height="36" rx="7" fill="#FFFFFF"/>'
               '<rect x="44" y="44" width="32" height="36" rx="7" fill="none" stroke="#0B7A55" stroke-width="2.4"/>'
               + glyphs(50.5, 51, 0.9, "#0B7A55", 3.4, han_only=True) + '</g>'),
        mono=svg('<g transform="rotate(-12 47 48)"><rect x="28" y="26" width="38" height="44" rx="7"/>'
                 + glyphs(34, 31, 0.55, "#FFF", 3.0, js_only=True) + '</g>'
                 '<g transform="rotate(8 60 62)"><rect x="42.5" y="42.5" width="35" height="39" rx="8" fill="#FFF"/>'
                 '<rect x="44" y="44" width="32" height="36" rx="7" fill="none" stroke="#000" stroke-width="2.4"/>'
                 + glyphs(50.5, 51, 0.9, "#000", 3.4, han_only=True) + '</g>'),
    ),
}


def render(svg_path, px):
    out = subprocess.run(["rsvg-convert", "-w", str(px), "-h", str(px), str(svg_path)], check=True, capture_output=True).stdout
    from io import BytesIO
    return Image.open(BytesIO(out)).convert("RGBA")


def icon(d, px, mono_tint=None):
    """The launcher's view: 108 dp rendered, the central 72 dp kept and masked to a circle."""
    big = px * 108 // 72
    if mono_tint:
        # Android's themed icon: the black parts of the monochrome layer take the tint over a tinted disc;
        # white parts are cut-outs.
        fg = render(d / "monochrome.svg", big)
        ink = Image.eval(fg.convert("L"), lambda v: 255 if v < 128 else 0)
        mask = Image.composite(fg.split()[3], Image.new("L", fg.size, 0), ink)
        full = Image.new("RGBA", fg.size, mono_tint[1])
        full.paste(Image.new("RGBA", fg.size, mono_tint[0]), (0, 0), mask)
    else:
        full = render(d / "background.svg", big)
        full.alpha_composite(render(d / "foreground.svg", big))
    m = (big - px) // 2
    full = full.crop((m, m, m + px, m + px))
    circle = Image.new("L", (px * 4, px * 4), 0)
    ImageDraw.Draw(circle).ellipse((0, 0, px * 4 - 1, px * 4 - 1), fill=255)
    full.putalpha(circle.resize((px, px), Image.LANCZOS))
    return full


def main():
    OUT_PNG.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGB", (5 * 560 + 40, 2 * 560 + 220), (255, 255, 255))
    for i, (name, parts) in enumerate(DIRECTIONS.items()):
        d = OUT_SVG / name
        d.mkdir(parents=True, exist_ok=True)
        for k, f in (("bg", "background"), ("fg", "foreground"), ("mono", "monochrome")):
            (d / f"{f}.svg").write_text(parts[k])
        big, small = icon(d, 512), icon(d, 48)
        big.save(OUT_PNG / f"{name}_512.png"); small.save(OUT_PNG / f"{name}_48.png")
        mono_dark = icon(d, 512, ((198, 216, 255, 255), (31, 42, 68, 255)))
        mono_light = icon(d, 512, ((0, 71, 160, 255), (214, 228, 255, 255)))
        mono_dark.save(OUT_PNG / f"{name}_mono_dark.png"); mono_light.save(OUT_PNG / f"{name}_mono_light.png")
        # safe zone check: the 66 dp circle over the full 108 dp canvas
        full = render(d / "background.svg", 432); full.alpha_composite(render(d / "foreground.svg", 432))
        ImageDraw.Draw(full).ellipse((84, 84, 348, 348), outline=(255, 0, 128, 255), width=3)
        full.save(OUT_PNG / f"{name}_safezone.png")
        # contact sheet: light row and dark row, each with the big icon, 48 px and themed monochrome
        for row, bg in ((0, (245, 248, 253)), (1, (16, 22, 40))):
            x0, y0 = 20 + i * 560, 20 + row * 560
            ImageDraw.Draw(sheet).rectangle((x0, y0, x0 + 540, y0 + 540), fill=bg)
            sheet.paste(big.resize((300, 300), Image.LANCZOS), (x0 + 20, y0 + 20), big.resize((300, 300), Image.LANCZOS))
            sheet.paste(small, (x0 + 360, y0 + 60), small)
            sheet.paste(small, (x0 + 430, y0 + 60), small)
            m = (mono_light if row == 0 else mono_dark).resize((150, 150), Image.LANCZOS)
            sheet.paste(m, (x0 + 360, y0 + 160), m)
    sheet.save(OUT_PNG / "logos_sheet.png")
    print("wrote", ", ".join(DIRECTIONS), "→", OUT_SVG.relative_to(ROOT), "and", OUT_PNG.relative_to(ROOT))


if __name__ == "__main__":
    main()
