import io
from pathlib import Path
from PIL import Image, ImageDraw

def render_svg_png(svg_path, size):
    try:
        import cairosvg
    except ImportError as exc:
        raise SystemExit("CairoSVG is required to render the approved vector icon. Install it with: python3 -m pip install CairoSVG") from exc
    png_bytes = cairosvg.svg2png(url=str(svg_path), output_width=size, output_height=size)
    return Image.open(io.BytesIO(png_bytes)).convert("RGBA")


def main():
    base_res = Path("app/src/main/res")
    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    master_svg = Path("design/raillog_icon_master.svg")
    for folder, size in densities.items():
        folder_path = base_res / folder
        folder_path.mkdir(parents=True, exist_ok=True)
        icon = render_svg_png(master_svg, size)
        icon.save(folder_path / "ic_launcher.png", "PNG")
        round_icon = icon.copy()
        mask_size = size * 4
        mask = Image.new("L", (mask_size, mask_size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, mask_size - 1, mask_size - 1), fill=255)
        mask = mask.resize((size, size), Image.Resampling.LANCZOS)
        round_icon.putalpha(mask)
        round_icon.save(folder_path / "ic_launcher_round.png", "PNG")
        print(f"Generated {folder}/ic_launcher.png: {size}x{size}")
        print(f"Generated {folder}/ic_launcher_round.png: {size}x{size}")

    render_svg_png(master_svg, 512).save("design/raillog_icon_512.png", "PNG")

    print("Generated design/raillog_icon_512.png: 512x512")
    print("Existing design/taktrail_icon_* assets left untouched")

if __name__ == "__main__":
    main()
