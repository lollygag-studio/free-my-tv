#!/usr/bin/env python3
"""Copie les sprites de Crouton (les GIF du tableau de bord HA) dans l'appli : 2 images PNG par état, à 48 px.

Les GIF sont agrandis x4 au plus proche voisin : on reprend un pixel sur 4, l'appli les agrandit elle-même sans flou.
    python3 -I maison/crouton_images.py <dossier des GIF, servi par Home Assistant sous /local/…>
"""
import sys
from pathlib import Path

from PIL import Image, ImageSequence

SCALE = 4
OUT = Path(__file__).resolve().parent.parent / "app/assets/crouton"

source = Path(sys.argv[1]).expanduser()
OUT.mkdir(exist_ok=True)
for gif in sorted(source.glob("*.gif")):
    for i, frame in enumerate(ImageSequence.Iterator(Image.open(gif))):
        rgba = frame.convert("RGBA")
        small = rgba.resize((rgba.width // SCALE, rgba.height // SCALE), Image.NEAREST)
        small.save(OUT / f"{gif.stem}_{i}.png", optimize=True)
    print(gif.stem, i + 1)
