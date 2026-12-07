#!/usr/bin/env python3
"""Builds labeled grid contact sheets for Maestro button and 13-language screenshots."""

import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont


def build_contact_sheet(pattern: str, output_path: str, cols: int = 5, thumb_w: int = 360) -> None:
    paths = sorted(glob.glob(pattern))
    if not paths:
        print(f"No images matched {pattern}; skipping {output_path}")
        return

    sample = Image.open(paths[0])
    aspect = sample.height / max(sample.width, 1)
    thumb_h = int(thumb_w * aspect)
    label_h = 34
    pad = 16
    rows = math.ceil(len(paths) / cols)

    canvas_w = cols * thumb_w + (cols + 1) * pad
    canvas_h = rows * (thumb_h + label_h) + (rows + 1) * pad
    sheet = Image.new("RGB", (canvas_w, canvas_h), (245, 247, 250))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, path in enumerate(paths):
        r = idx // cols
        c = idx % cols
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)

        with Image.open(path) as img:
            resized = img.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(resized, (x, y))

        draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + label_h], fill=(226, 232, 240))
        name = os.path.basename(path)
        draw.text((x + 8, y + thumb_h + 10), name, fill=(13, 17, 23), font=font)

    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    sheet.save(output_path, optimize=True)
    print(f"Wrote {output_path} ({len(paths)} tiles, {canvas_w}x{canvas_h})")


if __name__ == "__main__":
    build_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=6)
    build_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
