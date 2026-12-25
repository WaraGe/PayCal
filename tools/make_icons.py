#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generates PayCal's five selectable launcher icons (all vector-style art drawn here with PIL).

Variants: classic (default), dark (mono), light (minimal), calendar (Naver-style date badge), ledger (paycheck/chart).
Outputs:
  res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_<id>{,_round,_foreground}.png
  res/mipmap-{...}/ic_launcher_monochrome.png                 (shared themed-icon mask)
  res/mipmap-{...}/ic_launcher{,_round,_foreground}.png       (copies of classic)
  res/mipmap-anydpi-v26/ic_launcher_<id>{,_round}.xml         (adaptive icon XML)
  res/mipmap-anydpi-v26/ic_launcher{,_round}.xml              (copies of classic)
  res/drawable-nodpi/ic_icon_preview_<id>.png                 (in-app ICON card thumbnails)
  docs/icon.png                                               (512 px classic preview)
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
S = 1024  # master canvas
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
LAYER = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
FG_SCALE = 0.90
PREVIEW_PX = 144
COLORS = 64

VARIANTS = [
    ("classic", "클래식 페이캘", "#16263D"),
    ("dark", "모노 다크", "#000000"),
    ("light", "미니멀 화이트", "#F5F6F8"),
    ("calendar", "네이버풍 캘린더", "#03C75A"),
    ("ledger", "급여 원장", "#16324F"),
]

BOLD_FONTS = [
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    "/usr/share/fonts/truetype/freefont/FreeSansBold.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
]


def load_font(size):
    for path in BOLD_FONTS:
        if Path(path).exists():
            try:
                return ImageFont.truetype(path, size)
            except Exception:
                pass
    return ImageFont.load_default(size=size)


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def rrect(d, box, r, fill):
    d.rounded_rectangle(box, radius=r, fill=fill)


def won_glyph(d, cx, cy, size, color, bg=None):
    """₩ 표시: 굵은 글꼴이 있으면 글자, 없으면 두 개의 V(W) 선으로 그린다."""
    font = load_font(size)
    try:
        box = d.textbbox((0, 0), "₩", font=font)
        if box[2] - box[0] > size * 0.3:
            d.text((cx, cy), "₩", font=font, fill=color, anchor="mm")
            return
    except Exception:
        pass
    # fallback: W 모양 두 개의 V
    w = size * 0.52
    h = size * 0.50
    step = max(8, int(size * 0.085))
    for off in (-w * 0.30, w * 0.30):
        d.line((cx - w + off, cy - h, cx + off, cy + h), fill=color, width=step)
        d.line((cx + w + off, cy - h, cx + off, cy + h), fill=color, width=step)
    d.line((cx - w * 0.9, cy - h * 0.15, cx + w * 0.9, cy - h * 0.15), fill=color, width=step)
    d.line((cx - w * 0.9, cy + h * 0.28, cx + w * 0.9, cy + h * 0.28), fill=color, width=step)


def glyph_classic(img, fg, bg):
    """흰 캘린더 카드 + 금색 동전(₩)."""
    d = ImageDraw.Draw(img)
    # 고리 두 개
    rrect(d, (330, 196, 414, 330), 42, fg)
    rrect(d, (610, 196, 694, 330), 42, fg)
    # 카드
    rrect(d, (246, 262, 778, 808), 92, fg)
    # 헤더 띠
    rrect(d, (246, 262, 778, 412), 92, (255, 255, 255))
    d.rectangle((246, 380, 778, 412), fill=(255, 255, 255))
    # 날짜 격자 점 3x2
    ink = (22, 38, 61)
    for r in range(2):
        for c in range(3):
            x = 330 + c * 92
            y = 486 + r * 92
            rrect(d, (x - 26, y - 26, x + 26, y + 26), 14, ink)
    # 금색 동전
    gold = (255, 201, 74)
    d.ellipse((512, 512, 812, 812), fill=gold)
    d.ellipse((512, 512, 812, 812), outline=ink, width=22)
    won_glyph(d, 662, 664, 190, ink)


def glyph_target(img, fg, bg):
    """모노 다크: 흰 테두리 캘린더 + 점."""
    d = ImageDraw.Draw(img)
    rrect(d, (332, 200, 412, 328), 40, fg)
    rrect(d, (612, 200, 692, 328), 40, fg)
    rrect(d, (244, 258, 780, 812), 96, fg)
    rrect(d, (300, 314, 724, 756), 52, bg)
    rrect(d, (244, 400, 780, 470), 0, fg)
    d.rectangle((300, 470, 724, 520), fill=bg)
    for r in range(2):
        for c in range(3):
            x = 356 + c * 128
            y = 566 + r * 110
            d.ellipse((x - 28, y - 28, x + 28, y + 28), fill=fg)


def glyph_minimal(img, fg, bg):
    """미니멀 화이트: 가는 선 캘린더 + 오늘 칸 채움 + 작은 ₩."""
    d = ImageDraw.Draw(img)
    rrect(d, (366, 208, 418, 316), 24, fg)
    rrect(d, (606, 208, 658, 316), 24, fg)
    # 테두리
    rrect(d, (252, 268, 772, 800), 88, fg)
    rrect(d, (304, 320, 720, 748), 48, bg)
    d.rectangle((304, 410, 720, 444), fill=fg)
    # 오늘 칸
    rrect(d, (342, 494, 458, 610), 30, fg)
    # 나머지 칸 점
    for (x, y) in ((538, 552), (640, 552), (390, 672), (538, 672)):
        rrect(d, (x - 22, y - 22, x + 22, y + 22), 14, fg)
    # 작은 ₩
    won_glyph(d, 640, 672, 118, fg)


def glyph_calendar(img, fg, bg):
    """네이버풍 캘린더: 초록 바탕 + 흰 페이지 + 굵은 날짜 숫자."""
    d = ImageDraw.Draw(img)
    # 고리
    rrect(d, (332, 190, 416, 330), 44, fg)
    rrect(d, (608, 190, 692, 330), 44, fg)
    # 페이지
    rrect(d, (244, 250, 780, 814), 100, fg)
    # 헤더 띠(초록)
    green = bg
    rrect(d, (244, 250, 780, 440), 100, green)
    d.rectangle((244, 380, 780, 440), fill=green)
    # 흰 구분선
    d.rectangle((244, 430, 780, 462), fill=fg)
    # 숫자 17
    ink = (12, 34, 22)
    font = load_font(330)
    try:
        d.text((512, 640), "17", font=font, fill=ink, anchor="mm")
    except Exception:
        won_glyph(d, 512, 640, 260, ink)


def glyph_ledger(img, fg, bg):
    """급여 원장: 영수증 카드 + 막대 그래프 + 동전."""
    d = ImageDraw.Draw(img)
    ink = (22, 50, 79)
    rrect(d, (268, 228, 748, 812), 64, fg)
    # 머리글 선
    rrect(d, (344, 316, 600, 356), 20, ink)
    rrect(d, (344, 392, 520, 424), 16, ink)
    # 막대 그래프
    accent = (79, 195, 247)
    bars = [(344, 620, 404, 736), (444, 560, 504, 736), (544, 470, 604, 736), (644, 404, 704, 736)]
    for i, (x1, y1, x2, y2) in enumerate(bars):
        rrect(d, (x1, y1, x2, y2), 22, ink if i < 2 else accent)
    # 동전
    gold = (255, 201, 74)
    d.ellipse((622, 214, 818, 410), fill=gold)
    d.ellipse((622, 214, 818, 410), outline=ink, width=18)
    won_glyph(d, 720, 314, 120, ink)


GLYPHS = {
    "classic": glyph_classic,
    "dark": glyph_target,
    "light": glyph_minimal,
    "calendar": glyph_calendar,
    "ledger": glyph_ledger,
}


def render_master(vid, bg_hex):
    bg = hex_rgb(bg_hex)
    img = Image.new("RGB", (S, S), bg)
    if vid == "light":
        fg = (16, 22, 29)
    else:
        fg = (255, 255, 255)
    GLYPHS[vid](img, fg, bg)
    return img


def render_glyph_layer(vid, bg_hex, size):
    """Transparent layer with only the glyph (adaptive foreground)."""
    bg = hex_rgb(bg_hex)
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    fg = (16, 22, 29, 255) if vid == "light" else (255, 255, 255, 255)
    bg_rgba = bg + (255,)
    # 글리프가 배경색을 지우개처럼 쓰는 경우가 있어(모노/미니멀) 배경은 투명으로 둔다.
    if vid in ("dark", "light", "calendar"):
        bg_rgba = (0, 0, 0, 0)
        # 구멍 대신 배경이 비쳐 보이도록: 원본 마스터에서 배경색 픽셀을 투명 처리
        master = render_master(vid, bg_hex).convert("RGBA")
        px = master.load()
        for y in range(S):
            for x in range(S):
                r, g, b, _a = px[x, y]
                if abs(r - bg[0]) <= 2 and abs(g - bg[1]) <= 2 and abs(b - bg[2]) <= 2:
                    px[x, y] = (0, 0, 0, 0)
        layer = master
    else:
        GLYPHS[vid](layer, fg, bg_rgba)
    inner = round(size * FG_SCALE)
    scaled = layer.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(scaled, (off, off), scaled)
    return canvas


def circle_mask(im):
    size = im.size[0]
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    pad = max(1, size // 64)
    d.ellipse((pad, pad, size - pad - 1, size - pad - 1), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def monochrome(im, size):
    """Themed-icon mask: glyph luminance becomes alpha (white)."""
    lum = im.convert("L")
    bg_lum = lum.getpixel((4, 4))
    glyph_is_bright = bg_lum < 128
    if glyph_is_bright:
        alpha = lum.point(lambda v: max(0, min(255, int((v - 60) * 255 / 120))))
    else:
        alpha = lum.point(lambda v: max(0, min(255, int((bg_lum - v) * 255 / 120))))
    inner = round(size * FG_SCALE)
    white = Image.new("RGBA", (S, S), (255, 255, 255, 255))
    white.putalpha(alpha)
    scaled = white.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(scaled, (off, off), scaled)
    return canvas


def quantize(im):
    alpha = im.getchannel("A") if im.mode == "RGBA" else None
    rgb = im.convert("RGB").quantize(colors=COLORS, method=Image.MEDIANCUT, dither=Image.NONE).convert("RGB")
    out = rgb.convert("RGBA")
    if alpha is not None:
        out.putalpha(alpha)
    return out


ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<!-- SPDX-License-Identifier: GPL-3.0-only -->
<!-- {label} ({id}) adaptive launcher icon; generated by tools/make_icons.py. -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@color/icon_bg_{id}"/>
  <foreground android:drawable="@mipmap/ic_launcher_{id}_foreground"/>
  <monochrome android:drawable="@mipmap/ic_launcher_monochrome"/>
</adaptive-icon>
"""


def main():
    previews = ROOT / "res" / "drawable-nodpi"
    previews.mkdir(parents=True, exist_ok=True)
    anydpi = ROOT / "res" / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)

    masters = {}
    for vid, label, bg_hex in VARIANTS:
        master = render_master(vid, bg_hex)
        masters[vid] = master
        quantize(master.resize((PREVIEW_PX, PREVIEW_PX), Image.LANCZOS)).save(
            previews / f"ic_icon_preview_{vid}.png", optimize=True)
        (anydpi / f"ic_launcher_{vid}.xml").write_text(
            ADAPTIVE_XML.format(label=label, id=vid), encoding="utf-8")
        (anydpi / f"ic_launcher_{vid}_round.xml").write_text(
            ADAPTIVE_XML.format(label=label, id=vid), encoding="utf-8")
        for dpi, px in LEGACY.items():
            folder = ROOT / "res" / f"mipmap-{dpi}"
            folder.mkdir(parents=True, exist_ok=True)
            square = master.resize((px, px), Image.LANCZOS).convert("RGBA")
            quantize(square).save(folder / f"ic_launcher_{vid}.png", optimize=True)
            quantize(circle_mask(square)).save(folder / f"ic_launcher_{vid}_round.png", optimize=True)
        for dpi, px in LAYER.items():
            folder = ROOT / "res" / f"mipmap-{dpi}"
            render_glyph_layer(vid, bg_hex, px).save(
                folder / f"ic_launcher_{vid}_foreground.png", optimize=True)

    # classic aliases (ic_launcher*), used by <application android:icon> and default manifest
    for dpi in LEGACY:
        folder = ROOT / "res" / f"mipmap-{dpi}"
        for suffix in ("", "_round"):
            src = folder / f"ic_launcher_classic{suffix}.png"
            (folder / f"ic_launcher{suffix}.png").write_bytes(src.read_bytes())
    for dpi, px in LAYER.items():
        folder = ROOT / "res" / f"mipmap-{dpi}"
        (folder / "ic_launcher_foreground.png").write_bytes(
            (folder / "ic_launcher_classic_foreground.png").read_bytes())
        monochrome(masters["classic"], px).save(folder / "ic_launcher_monochrome.png", optimize=True)
    (anydpi / "ic_launcher.xml").write_bytes((anydpi / "ic_launcher_classic.xml").read_bytes())
    (anydpi / "ic_launcher_round.xml").write_bytes((anydpi / "ic_launcher_classic_round.xml").read_bytes())

    docs = ROOT / "docs"
    docs.mkdir(exist_ok=True)
    masters["classic"].resize((512, 512), Image.LANCZOS).save(docs / "icon.png", optimize=True)
    print("PayCal icons written to", ROOT / "res")


if __name__ == "__main__":
    main()
