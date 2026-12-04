#!/usr/bin/env python3
"""Create repeatable Google Play artwork from authentic Roborazzi captures."""

from pathlib import Path
from collections import deque
import math

from PIL import Image, ImageDraw, ImageFilter, ImageFont


ROOT = Path(__file__).resolve().parents[2]
STORE = ROOT / "store"
CAPTURES = ROOT / "app/build/outputs/roborazzi"
FONT = ROOT / "app/src/main/res/font/inter_variable.ttf"
ICON = ROOT / "design/raillog_icon_512.png"

CARDS = [
    ("01_start.png", "start_kilometry_dark.png", "Dziennik służb\nmaszynisty."),
    ("02_formularz.png", "form_dark.png", "Zapisuj służby\nodcinek po odcinku."),
    ("03_historia.png", "history_kilometry_dark.png", "Znajdź każdą\nzapisaną służbę."),
    ("04_statystyki.png", "statistics_kilometry_summary_dark.png", "Zliczaj czas\ni kilometry."),
    ("05_kalendarz.png", "calendar_kilometry_dark.png", "Służby\nw kalendarzu."),
    ("06_rok_na_torach.png", "year_review_card_6_dark.png", "Podsumuj swój rok\nna torach."),
    ("07_kolekcja.png", "history_collection_dark.png", "Twoje pojazdy\ni stacje."),
]


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    face = ImageFont.truetype(str(FONT), size=size)
    face.set_variation_by_name("Bold" if bold else "Regular")
    return face


def gradient(size: tuple[int, int]) -> Image.Image:
    width, height = size
    top = (10, 14, 20)
    bottom = (26, 33, 46)
    image = Image.new("RGB", size)
    pixels = image.load()
    for y in range(height):
        t = y / max(1, height - 1)
        # A restrained red light behind the device, fading into the graphite base.
        for x in range(width):
            u = x / max(1, width - 1)
            glow = max(0.0, 1.0 - math.sqrt(((u - 0.5) / 0.8) ** 2 + ((t - 0.55) / 0.72) ** 2)) ** 2
            pixels[x, y] = tuple(
                min(255, int(top[c] * (1 - t) + bottom[c] * t + (52, 9, 15)[c] * glow))
                for c in range(3)
            )
    return image


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius, fill=255)
    return mask


def create_card(filename: str, capture_name: str, headline: str) -> None:
    canvas = gradient((1080, 2340)).convert("RGBA")
    draw = ImageDraw.Draw(canvas)

    source_path = CAPTURES / capture_name
    if not source_path.is_file():
        raise FileNotFoundError(f"Brak autentycznego zrzutu Roborazzi: {source_path}")
    source = Image.open(source_path).convert("RGB")
    # Fit by width only: preserve the captured device aspect ratio exactly.
    screen_top = 388
    screen_width = min(920, round((2340 - screen_top - 78) * source.width / source.height))
    screen_height = min(2340 - screen_top - 78, round(source.height * screen_width / source.width))
    screen_width = round(source.width * screen_height / source.height)
    screen = source.resize((screen_width, screen_height), Image.Resampling.LANCZOS)
    x = (1080 - screen_width) // 2
    y = screen_top
    draw.multiline_text((x - 3, 58), headline, font=font(82, True), fill=(248, 249, 252), spacing=0, stroke_width=0)
    mask = rounded_mask((screen_width, screen_height), 34)

    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (x - 2, y + 17, x + screen_width + 2, y + screen_height + 21), radius=38,
        fill=(0, 0, 0, 180),
    )
    canvas = Image.alpha_composite(canvas, shadow.filter(ImageFilter.GaussianBlur(24)))
    frame = Image.new("RGBA", (screen_width + 6, screen_height + 6), (117, 129, 148, 205))
    frame_mask = rounded_mask(frame.size, 37)
    canvas.alpha_composite(Image.composite(frame, Image.new("RGBA", frame.size), frame_mask), (x - 3, y - 3))
    canvas.paste(screen, (x, y), mask)
    canvas.convert("RGB").save(STORE / "screenshots" / filename, optimize=True)


def create_feature_graphic() -> None:
    width, height = 1024, 500
    canvas = gradient((width, height)).convert("RGBA")
    # Soft red signal glow on the right, behind the current app mark.
    glow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((660, -95, 1085, 430), fill=(220, 37, 61, 58))
    canvas = Image.alpha_composite(canvas, glow.filter(ImageFilter.GaussianBlur(70)))

    # Quiet railway perspective, with sleepers meeting both rails.
    rails = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    rail_draw = ImageDraw.Draw(rails)
    vanish = (796, 282)
    left_bottom, right_bottom, bottom_y = 572, 1060, 520
    rail_color = (154, 168, 188, 65)
    rail_draw.line((vanish[0], vanish[1], left_bottom, bottom_y), fill=rail_color, width=4)
    rail_draw.line((vanish[0], vanish[1], right_bottom, bottom_y), fill=rail_color, width=4)
    for y in range(310, 505, 24):
        t = (y - vanish[1]) / (bottom_y - vanish[1])
        left = round(vanish[0] + (left_bottom - vanish[0]) * t)
        right = round(vanish[0] + (right_bottom - vanish[0]) * t)
        rail_draw.line((left, y, right, y), fill=(180, 191, 208, 42), width=max(2, round(2 + t * 5)))
    canvas = Image.alpha_composite(canvas, rails.filter(ImageFilter.GaussianBlur(0.4)))

    draw = ImageDraw.Draw(canvas)
    draw.text((82, 105), "RailLog", font=font(82, True), fill=(250, 251, 253, 255))
    draw.text((86, 211), "Dziennik maszynisty", font=font(35, False), fill=(198, 207, 220, 255))
    # Accent rule gives the title a clear visual anchor.
    draw.rounded_rectangle((86, 287, 207, 294), radius=4, fill=(239, 52, 74, 255))

    icon = Image.open(ICON).convert("RGBA")
    # Remove only the connected flat background. Dark lenses remain because they are
    # enclosed by the signal body and are not connected to the image boundary.
    rgb = icon.convert("RGB")
    pixels = rgb.load()
    mask = Image.new("L", icon.size, 255)
    alpha = mask.load()
    queue = deque()
    for x in range(icon.width):
        queue.append((x, 0)); queue.append((x, icon.height - 1))
    for y in range(icon.height):
        queue.append((0, y)); queue.append((icon.width - 1, y))
    while queue:
        x, y = queue.popleft()
        if alpha[x, y] == 0:
            continue
        r, g, b = pixels[x, y]
        if (r - 12) ** 2 + (g - 17) ** 2 + (b - 26) ** 2 > 18 ** 2:
            continue
        alpha[x, y] = 0
        if x: queue.append((x - 1, y))
        if x + 1 < icon.width: queue.append((x + 1, y))
        if y: queue.append((x, y - 1))
        if y + 1 < icon.height: queue.append((x, y + 1))
    icon.putalpha(mask.filter(ImageFilter.GaussianBlur(0.7)))
    bounds = icon.getbbox()
    icon = icon.crop(bounds)
    glow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((704, 53, 900, 289), fill=(236, 49, 69, 82))
    canvas = Image.alpha_composite(canvas, glow.filter(ImageFilter.GaussianBlur(44)))
    target_height = 218
    target_width = round(icon.width * target_height / icon.height)
    icon = icon.resize((target_width, target_height), Image.Resampling.LANCZOS)
    canvas.alpha_composite(icon, (798 - target_width // 2, 60))
    canvas.convert("RGB").save(STORE / "feature_graphic.png", optimize=True)


def main() -> None:
    (STORE / "screenshots").mkdir(parents=True, exist_ok=True)
    for filename, capture_name, headline in CARDS:
        create_card(filename, capture_name, headline)
    create_feature_graphic()
    # Approved source icon is copied byte-for-byte, preserving its RGBA artwork.
    (STORE / "icon_512.png").write_bytes(ICON.read_bytes())
    for path in sorted((STORE / "screenshots").glob("*.png")):
        with Image.open(path) as image:
            print(f"{path.relative_to(ROOT)}: {image.width}x{image.height} {image.mode} ({path.stat().st_size} B)")
    for relative in ("feature_graphic.png", "icon_512.png"):
        path = STORE / relative
        with Image.open(path) as image:
            print(f"{path.relative_to(ROOT)}: {image.width}x{image.height} {image.mode} ({path.stat().st_size} B)")


if __name__ == "__main__":
    main()
