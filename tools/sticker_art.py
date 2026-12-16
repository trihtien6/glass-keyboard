"""
Sinh bộ sticker tự vẽ "Bao" (bánh bao) và "Mướp" (mèo mướp).
Một nguồn hình duy nhất -> 2 đầu ra:
  - docs/stickers-preview.html : xem trước bằng SVG (có chuyển động CSS giống GIF)
  - app/src/main/java/vn/glass/keyboard/StickerArt.kt : mã vẽ Canvas cho Android
Chạy: python tools/sticker_art.py
"""
import math, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

BAO_INK = "#4A2E22"
CAT_INK = "#5A2E0E"
PINK = "#FF8FA3"
BLUE = "#6EC6FF"
RED = "#FF4D5E"
WHITE = "#FFFFFF"


def heart(cx, cy, s):
    return (f"M{cx:g} {cy + s * .9:g} C{cx - s * 1.6:g} {cy - s * .2:g} {cx - s * .8:g} {cy - s * 1.4:g} {cx:g} {cy - s * .5:g} "
            f"C{cx + s * .8:g} {cy - s * 1.4:g} {cx + s * 1.6:g} {cy - s * .2:g} {cx:g} {cy + s * .9:g}Z")


def star(cx, cy, R, k=.45):
    pts = []
    for i in range(10):
        r = R if i % 2 == 0 else R * k
        a = -math.pi / 2 + i * math.pi / 5
        pts.append(f"{cx + r * math.cos(a):.1f} {cy + r * math.sin(a):.1f}")
    return "M" + " L".join(pts) + "Z"


def sparkle(cx, cy, s):
    return (f"M{cx:g} {cy - s:g} Q{cx + s * .2:g} {cy - s * .2:g} {cx + s:g} {cy:g} Q{cx + s * .2:g} {cy + s * .2:g} {cx:g} {cy + s:g} "
            f"Q{cx - s * .2:g} {cy + s * .2:g} {cx - s:g} {cy:g} Q{cx - s * .2:g} {cy - s * .2:g} {cx:g} {cy - s:g}Z")


# Phần tử: ("path", d, fill, stroke, sw) | ("circle", cx, cy, r, fill, stroke, sw)
#          ("ellipse", cx, cy, rx, ry, fill, stroke, sw, rot) | ("text", x, y, size, fill, s)
# fill có thể là "#RRGGBB", "#RRGGBB@0.5" (độ mờ), "grad:<tên>" hoặc None
def P(d, fill=None, stroke=None, sw=0): return ("path", d, fill, stroke, sw)
def C(cx, cy, r, fill=None, stroke=None, sw=0): return ("circle", cx, cy, r, fill, stroke, sw)
def E(cx, cy, rx, ry, fill=None, stroke=None, sw=0, rot=0): return ("ellipse", cx, cy, rx, ry, fill, stroke, sw, rot)
def T(x, y, size, fill, s): return ("text", x, y, size, fill, s)


GRADS = {
    # tên: (cx, cy, r, [màu 0, .3, 1])
    "bao": (46, 44, 72, ["#FFFFFF", "#FFF4E0", "#F0D3A6"]),
    "cat": (46, 54, 70, ["#FFE3B8", "#FFB45C", "#EE8420"]),
}

# ------------------------------------------------------------ Bao (bánh bao)
BAO_BODY = [
    P("M50 36 Q54 22 60 20 Q66 22 70 36", "grad:bao", "#8A5A3C", 3),
    P("M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", "grad:bao", "#8A5A3C", 3),
    P("M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", None, "#C79A70", 2),
    E(40, 50, 10, 5, "#FFFFFF@0.7", rot=-30),
]
BAO_CHEEKS = [C(35, 78, 6, PINK + "@0.55"), C(85, 78, 6, PINK + "@0.55")]


def bao_eyes(lx=46, rx=74, y=68, r=4.5):
    return [C(lx, y, r, BAO_INK), C(rx, y, r, BAO_INK), C(lx + 1.5, y - 1.6, 1.5, WHITE), C(rx + 1.5, y - 1.6, 1.5, WHITE)]


def closed_happy(lx, rx, y, ink, w=5):
    return [P(f"M{lx - w} {y} Q{lx} {y - 6} {lx + w} {y} M{rx - w} {y} Q{rx} {y - 6} {rx + w} {y}", None, ink, 3.2)]


# ------------------------------------------------------------ Mướp (mèo)
CAT_TAIL = [P("M96 94 C116 92 120 70 106 62", None, "#EE8420", 9), P("M108 66 C112 64 109 60 105 61", None, "#B85E10", 7)]
CAT_BODY = [
    P("M27 64 L31 28 L54 50Z", "grad:cat", CAT_INK, 3),
    P("M93 64 L89 28 L66 50Z", "grad:cat", CAT_INK, 3),
    P("M33 54 L34 37 L45 48Z", PINK + "@0.8"),
    P("M87 54 L86 37 L75 48Z", PINK + "@0.8"),
    P("M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", "grad:cat", CAT_INK, 3),
    P("M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", None, "#C2640E", 3),
    E(40, 58, 9, 4.5, "#FFFFFF@0.55", rot=-25),
    E(60, 82, 15, 9.5, "#FFF4E6"),
    P("M57 76 L63 76 L60 79.5Z", PINK, CAT_INK, 1),
    P("M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", None, CAT_INK, 1.4),
]
CAT_CHEEKS = [C(34, 80, 5.5, PINK + "@0.5"), C(86, 80, 5.5, PINK + "@0.5")]
CAT_MOUTH = [P("M54 82 Q57 85 60 82 Q63 85 66 82", None, CAT_INK, 2.4)]


def cat_eyes(lx=45, rx=75, y=67, r=4.8):
    return [C(lx, y, r, CAT_INK), C(rx, y, r, CAT_INK), C(lx + 1.6, y - 1.8, 1.6, WHITE), C(rx + 1.6, y - 1.8, 1.6, WHITE)]


def paw(cx, cy, rot=20):
    return [E(cx, cy, 8, 10, "grad:cat", CAT_INK, 2.5, rot),
            C(cx - 3.5, cy - 4, 1.8, PINK), C(cx + 3.5, cy - 4, 1.8, PINK), C(cx, cy + 1.5, 2.8, PINK)]


STICKERS = [
    # id, nhãn, màu nhãn, nhân vật, chuyển động, phần mặt / phụ kiện
    ("bao_hello", "Chào nha", "#C0703A", "bao", "WAVE",
     bao_eyes() + [P("M53 77 Q60 88 67 77Z", "#7A3B2E", BAO_INK, 2),
                   E(104, 58, 7, 9, "grad:bao", "#8A5A3C", 2.5, 30)]),
    ("bao_love", "Thương", "#E0457B", "bao", "PULSE",
     [P(heart(46, 68, 6), RED), P(heart(74, 68, 6), RED), P("M53 78 Q60 85 67 78", None, BAO_INK, 3),
      P(heart(96, 26, 6), "#FF6F91"), P(heart(22, 32, 4), "#FF9EC4")]),
    ("bao_thanks", "Cảm ơn", "#2FA36B", "bao", "BOUNCE",
     closed_happy(46, 74, 70, BAO_INK) + [P("M55 79 Q60 83 65 79", None, BAO_INK, 3),
                                          P(sparkle(98, 30, 7), "#FFD23F"), P(sparkle(20, 40, 5), "#FFD23F")]),
    ("bao_haha", "Haha", "#E08A00", "bao", "SHAKE",
     [P("M41 62 L51 67 L41 72 M79 62 L69 67 L79 72", None, BAO_INK, 3.4),
      P("M48 75 Q60 96 72 75Z", "#7A3B2E", BAO_INK, 2), E(60, 86, 6, 3.5, PINK),
      P("M30 64 Q26 70 30 73 Q34 70 30 64Z", BLUE), P("M90 64 Q86 70 90 73 Q94 70 90 64Z", BLUE)]),
    ("bao_pout", "Dỗi", "#D94A3A", "bao", "SHAKE",
     [P("M39 60 L52 65 M81 60 L68 65", None, BAO_INK, 3.4), C(47, 70, 3.8, BAO_INK), C(73, 70, 3.8, BAO_INK),
      C(33, 79, 8, RED + "@0.35"), C(87, 79, 8, RED + "@0.35"),
      P("M53 84 Q60 78 67 84", None, BAO_INK, 3),
      P("M90 24 Q96 30 102 24 M90 36 Q96 30 102 36", None, RED, 3.2)]),
    ("bao_cry", "Huhu", "#3D7BD9", "bao", "WOB",
     [P("M40 66 Q46 71 52 66 M68 66 Q74 71 80 66", None, BAO_INK, 3.2),
      P("M44 72 Q40 84 45 94 M76 72 Q80 84 75 94", None, BLUE, 4.5),
      P("M51 83 Q60 75 69 83 Q60 89 51 83Z", "#7A3B2E", BAO_INK, 2)]),
    ("bao_shy", "Ngại quá", "#E0457B", "bao", "WOB",
     [P("M41 70 Q46 73 51 70 M69 70 Q74 73 79 70", None, BAO_INK, 3),
      E(35, 79, 9, 6, PINK + "@0.7"), E(85, 79, 9, 6, PINK + "@0.7"),
      P("M30 80 L33 76 M35 81 L38 77 M80 80 L83 76 M85 81 L88 77", None, "#E05A7A", 1.6),
      P("M56 81 Q60 84 64 81", None, BAO_INK, 2.6)]),
    ("bao_hungry", "Đói", "#C0703A", "bao", "BOUNCE",
     [C(46, 67, 6.5, BAO_INK), C(74, 67, 6.5, BAO_INK),
      C(48.5, 64.5, 2.4, WHITE), C(76.5, 64.5, 2.4, WHITE), C(44.5, 69.5, 1.2, WHITE), C(72.5, 69.5, 1.2, WHITE),
      E(60, 81, 5, 4, "#7A3B2E", BAO_INK, 2),
      P("M66 84 Q69 92 66 96 Q62 92 66 84Z", BLUE),
      P("M86 30 L110 30 Q110 44 98 44 Q86 44 86 30Z", "#FFFFFF", "#8A5A3C", 2.5),
      P("M93 26 Q91 20 94 15 M99 26 Q97 19 100 13 M105 26 Q103 20 106 15", None, "#C79A70", 2)]),

    ("muop_ok", "Ok!", "#E06A10", "cat", "BOUNCE",
     [P("M40 67 Q45 62 50 67", None, CAT_INK, 3.2), C(75, 67, 4.8, CAT_INK), C(76.6, 65.2, 1.6, WHITE)]
     + CAT_MOUTH + paw(103, 52, 15)),
    ("muop_great", "Tuyệt!", "#E0A000", "cat", "PULSE",
     [P(star(45, 67, 7), "#FFD23F", CAT_INK, 1.6), P(star(75, 67, 7), "#FFD23F", CAT_INK, 1.6),
      P("M53 82 Q60 92 67 82Z", "#8A2E1E", CAT_INK, 2),
      P(sparkle(16, 34, 6), "#FFFFFF"), P(sparkle(106, 36, 7), "#FFFFFF"), P(sparkle(60, 12, 5), "#FFD23F")]),
    ("muop_wait", "Chờ xíu", "#7B5CFF", "cat", "WOB",
     [C(45, 67, 4.8, CAT_INK), C(75, 67, 4.8, CAT_INK), C(47.5, 64.5, 1.8, WHITE), C(77.5, 64.5, 1.8, WHITE),
      P("M56 83 L64 83", None, CAT_INK, 2.6), C(92, 22, 3, WHITE), C(102, 22, 3, WHITE), C(112, 22, 3, WHITE)]
     + paw(18, 52, -20)),
    ("muop_what", "Hả?", "#5868E0", "cat", "SHAKE",
     [C(45, 66, 7, WHITE, CAT_INK, 2.2), C(75, 66, 7, WHITE, CAT_INK, 2.2), C(45, 66, 2.6, CAT_INK), C(75, 66, 2.6, CAT_INK),
      E(60, 85, 3.5, 4, "#8A2E1E", CAT_INK, 1.6), T(98, 36, 28, "#FFFFFF", "?")]),
    ("muop_angry", "Giận", "#D94A3A", "cat", "SHAKE",
     [P("M37 58 L51 64 M83 58 L69 64", None, CAT_INK, 3.6), C(46, 68, 4, CAT_INK), C(74, 68, 4, CAT_INK),
      P("M52 86 L55 82 L58 86 L60 82 L62 86 L65 82 L68 86", "#FFFFFF", CAT_INK, 2),
      C(34, 80, 7, RED + "@0.35"), C(86, 80, 7, RED + "@0.35"),
      P("M14 34 Q10 26 16 22 Q22 18 24 26 Q30 24 30 32 Q28 38 20 36Z", "#FFFFFF@0.85"),
      P("M98 30 Q94 22 100 18 Q106 14 108 22 Q114 20 114 28 Q112 34 104 32Z", "#FFFFFF@0.85")]),
    ("muop_sleepy", "Buồn ngủ", "#5868E0", "cat", "FLOAT",
     [P("M39 68 L51 68 M69 68 L81 68", None, CAT_INK, 3.2), P("M56 83 Q60 86 64 83", None, CAT_INK, 2.4),
      C(70, 76, 6.5, "#BDE8FF@0.6", "#6EC6FF", 1.6),
      T(92, 36, 18, "#FFFFFF", "z"), T(102, 24, 14, "#FFFFFF", "z"), T(110, 14, 10, "#FFFFFF", "z")]),
    ("muop_love", "Yêu nè", "#E0457B", "cat", "PULSE",
     [P(heart(45, 67, 6.5), RED), P(heart(75, 67, 6.5), RED)] + CAT_MOUTH +
     [P(heart(20, 30, 6), "#FF6F91"), P(heart(102, 22, 7), "#FF6F91"), P(heart(60, 10, 4), "#FF9EC4")]),
    ("muop_bye", "Bye bye", "#E06A10", "cat", "WAVE",
     closed_happy(45, 75, 69, CAT_INK) + CAT_MOUTH + paw(104, 48, 25)
     + [P("M112 34 Q117 40 114 46 M116 28 Q124 38 119 48", None, "#FFFFFF", 2)]),
]


# ------------------------------------------------------------ xuất SVG

def color_alpha(fill):
    if fill is None: return None, 1.0
    if "@" in fill:
        c, a = fill.split("@"); return c, float(a)
    return fill, 1.0


def svg_el(el):
    kind = el[0]
    def paint(fill, stroke, sw):
        s = ""
        if fill and fill.startswith("grad:"): s += f' fill="url(#{fill[5:]})"'
        else:
            c, a = color_alpha(fill)
            s += f' fill="{c}"' if c else ' fill="none"'
            if c and a < 1: s += f' fill-opacity="{a}"'
        if stroke: s += f' stroke="{stroke}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"'
        return s
    if kind == "path": return f'<path d="{el[1]}"{paint(*el[2:5])}/>'
    if kind == "circle": return f'<circle cx="{el[1]}" cy="{el[2]}" r="{el[3]}"{paint(*el[4:7])}/>'
    if kind == "ellipse":
        rot = f' transform="rotate({el[8]} {el[1]} {el[2]})"' if el[8] else ""
        return f'<ellipse cx="{el[1]}" cy="{el[2]}" rx="{el[3]}" ry="{el[4]}"{paint(*el[5:8])}{rot}/>'
    if kind == "text":
        return (f'<text x="{el[1]}" y="{el[2]}" font-size="{el[3]}" font-weight="800" fill="{el[4]}" '
                f'stroke="#00000033" stroke-width="1" font-family="sans-serif">{el[5]}</text>')


def layers(char, face):
    if char == "bao": return BAO_BODY + BAO_CHEEKS + face
    return CAT_TAIL + CAT_BODY + CAT_CHEEKS + face


def svg(st):
    sid, label, lc, char, anim, face = st
    defs = "".join(
        f'<radialGradient id="{n}" gradientUnits="userSpaceOnUse" cx="{g[0]}" cy="{g[1]}" r="{g[2]}">'
        f'<stop offset="0" stop-color="{g[3][0]}"/><stop offset=".3" stop-color="{g[3][1]}"/><stop offset="1" stop-color="{g[3][2]}"/></radialGradient>'
        for n, g in GRADS.items())
    w = len(label) * 10.4 + 16
    pill = (f'<g transform="rotate(-6 60 104)"><rect x="{60 - w / 2:g}" y="92" width="{w:g}" height="24" rx="12" fill="#fff"/>'
            f'<text x="60" y="109" text-anchor="middle" font-size="15" font-weight="700" fill="{lc}" font-family="sans-serif">{label}</text></g>')
    body = "".join(svg_el(e) for e in layers(char, face))
    return f'<svg viewBox="0 0 120 120" class="a-{anim}"><defs>{defs}</defs><g class="mv">{body}</g>{pill}</svg>'


def write_preview():
    cards = "".join(f'<figure>{svg(s)}<figcaption>{s[0]} · {s[4]}</figcaption></figure>' for s in STICKERS)
    html = f"""<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><title>Sticker Bao &amp; Mướp</title>
<style>
body{{margin:0;padding:24px;font:14px system-ui,sans-serif;background:linear-gradient(160deg,#2b0f5e,#120a2e 55%,#3a0f2a);color:#fff;min-height:100vh}}
h1{{font-size:22px;margin:0 0 16px}} .grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:14px}}
figure{{margin:0;background:rgba(255,255,255,.08);border:1px solid rgba(255,255,255,.18);border-radius:18px;padding:10px;text-align:center}}
svg{{width:130px;height:130px;overflow:visible}} figcaption{{opacity:.7;font-size:12px}}
.mv{{transform-box:view-box}}
.a-WOB .mv{{transform-origin:60px 108px;animation:wob 2.6s ease-in-out infinite}}
.a-WAVE .mv{{transform-origin:60px 108px;animation:wave 1.4s ease-in-out infinite}}
.a-BOUNCE .mv{{transform-origin:60px 104px;animation:bounce 1s ease-in-out infinite}}
.a-SHAKE .mv{{transform-origin:60px 100px;animation:shake .5s linear infinite}}
.a-PULSE .mv{{transform-origin:60px 64px;animation:pulse 1.2s ease-in-out infinite}}
.a-FLOAT .mv{{transform-origin:60px 104px;animation:float 2.6s ease-in-out infinite}}
@keyframes wob{{0%,100%{{transform:rotate(-4deg)}}50%{{transform:rotate(4deg) translateY(-4px)}}}}
@keyframes wave{{0%,100%{{transform:rotate(-7deg)}}50%{{transform:rotate(7deg)}}}}
@keyframes bounce{{0%,100%{{transform:translateY(0) scale(1.04,.94)}}50%{{transform:translateY(-8px) scale(1,1)}}}}
@keyframes shake{{0%,100%{{transform:translateX(0)}}25%{{transform:translateX(-3px) rotate(-2deg)}}75%{{transform:translateX(3px) rotate(2deg)}}}}
@keyframes pulse{{0%,100%{{transform:scale(1)}}50%{{transform:scale(1.08)}}}}
@keyframes float{{0%,100%{{transform:translateY(0) scale(1,1)}}50%{{transform:translateY(-3px) scale(1.02,.98)}}}}
</style></head><body><h1>Bộ sticker Bao (bánh bao) &amp; Mướp (mèo mướp) — tự vẽ cho Bàn phím kính lỏng</h1>
<div class="grid">{cards}</div></body></html>"""
    with open(os.path.join(ROOT, "docs", "stickers-preview.html"), "w", encoding="utf-8") as f:
        f.write(html)


# ------------------------------------------------------------ xuất Kotlin

def kcolor(fill):
    c, a = color_alpha(fill)
    if c is None: return "null"
    return f"0x{int(round(a * 255)):02X}{c[1:].upper()}.toInt()"


def kpaint(fill, stroke, sw):
    if fill and fill.startswith("grad:"): f = f'G_{fill[5:].upper()}'
    else: f = kcolor(fill)
    s = kcolor(stroke) if stroke else "null"
    return f, s, f"{sw}f"


def kotlin_el(el):
    k = el[0]
    if k == "path":
        f, s, w = kpaint(*el[2:5])
        fn = "pg" if f.startswith("G_") else "p"
        return f'        Svg.{fn}(c, "{el[1]}", {f}, {s}, {w})'
    if k == "circle":
        f, s, w = kpaint(*el[4:7])
        fn = "circleG" if f.startswith("G_") else "circle"
        return f"        Svg.{fn}(c, {el[1]}f, {el[2]}f, {el[3]}f, {f}, {s}, {w})"
    if k == "ellipse":
        f, s, w = kpaint(*el[5:8])
        fn = "ellipseG" if f.startswith("G_") else "ellipse"
        return f"        Svg.{fn}(c, {el[1]}f, {el[2]}f, {el[3]}f, {el[4]}f, {f}, {s}, {w}, {el[8]}f)"
    if k == "text":
        return f'        Svg.text(c, {el[1]}f, {el[2]}f, {el[3]}f, {kcolor(el[4])}, "{el[5]}")'


def write_kotlin():
    out = ["package vn.glass.keyboard", "",
           "import android.graphics.Canvas", "",
           "// TỰ SINH bởi tools/sticker_art.py — sửa hình trong script rồi chạy lại, đừng sửa tay.",
           "/** Bộ sticker tự vẽ: Bao (bánh bao) và Mướp (mèo mướp), mỗi nhân vật 8 cảm xúc. */",
           "object StickerArt {"]
    for n, g in GRADS.items():
        cols = ", ".join(f"0xFF{c[1:].upper()}.toInt()" for c in g[3])
        out.append(f"    private val G_{n.upper()} = Svg.Radial({g[0]}f, {g[1]}f, {g[2]}f, intArrayOf({cols}))")
    out.append("")
    out.append("    val ALL: List<Stickers.Sticker> = listOf(")
    for s in STICKERS:
        sid, label, lc, char, anim, face = s
        out.append(f'        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF{lc[1:].upper()}.toInt(), "{sid}", "{label}", '
                   f'Stickers.Anim.{anim}) {{ c -> {sid}(c) }},')
    out.append("    )")
    for s in STICKERS:
        sid, label, lc, char, anim, face = s
        out.append("")
        out.append(f"    private fun {sid}(c: Canvas) {{")
        for el in layers(char, face):
            out.append(kotlin_el(el))
        out.append("    }")
    out.append("}")
    with open(os.path.join(ROOT, "app/src/main/java/vn/glass/keyboard/StickerArt.kt"), "w", encoding="utf-8") as f:
        f.write("\n".join(out) + "\n")


if __name__ == "__main__":
    write_preview()
    write_kotlin()
    print(f"{len(STICKERS)} sticker -> docs/stickers-preview.html, StickerArt.kt")
