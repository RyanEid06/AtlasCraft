#!/usr/bin/env python3
"""Stage verified photo replacements separately from the signed review build."""
import argparse
import hashlib
import json
from pathlib import Path
import re

from PIL import Image, ImageOps


PHOTOS = {
    "cedars-of-god": {
        "input": "cedars-reserve-original.jpg",
        "original_sha": "d0fec99a50682c6a2cdfcc6a3da510b34221029469832ca60efb36826e5f8824",
        "download": "https://upload.wikimedia.org/wikipedia/commons/c/cc/Cedars_of_God_reserve.jpg",
        "source": "https://commons.wikimedia.org/wiki/File:Cedars_of_God_reserve.jpg",
        "title": "Cedars of God reserve.jpg",
        "author": "Sleimanjoe7",
        "license": "CC BY-SA 4.0",
        "license_url": "https://creativecommons.org/licenses/by-sa/4.0/",
        "alt": "A walking path under mature Lebanon cedars at the Cedars of God reserve in Bsharri",
    },
    "jeita-grotto": {
        "input": "jeita-ith044-original.jpg",
        "original_sha": "3f6d2b8fa332d5bb1884a0c5cabd465a8d192bb1332e91312c98430891fd8ba3",
        "download": "https://upload.wikimedia.org/wikipedia/commons/4/4b/Jeita_Grotto_ITH044.jpg",
        "source": "https://commons.wikimedia.org/wiki/File:Jeita_Grotto_ITH044.jpg",
        "title": "Jeita Grotto ITH044.jpg",
        "author": "Dennis Chanter",
        "license": "CC BY 4.0",
        "license_url": "https://creativecommons.org/licenses/by/4.0/",
        "alt": "Illuminated limestone columns and flowstone inside Jeita Grotto",
    },
}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--originals", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    assets = root / "native/app/src/main/assets"
    names = ("country-landmark-showcase.json", "country-landmark-showcase-NOTICE.txt")
    catalog = (assets / names[0]).read_text(encoding="utf-8")
    notice = (assets / names[1]).read_text(encoding="utf-8")
    if args.output.resolve().is_relative_to(assets.resolve()):
        raise ValueError("Use an isolated staging directory, not the current app assets")
    args.output.mkdir(parents=True, exist_ok=False)
    report = []
    for name, photo in PHOTOS.items():
        original = args.originals / photo["input"]
        if hashlib.sha256(original.read_bytes()).hexdigest() != photo["original_sha"]:
            raise ValueError(f"Original hash mismatch: {original.name}")
        path = f"landmark-photos/{name}.webp"
        target = args.output / path
        target.parent.mkdir(parents=True, exist_ok=True)
        with Image.open(original) as image:
            rgb = ImageOps.exif_transpose(image).convert("RGB")
            old_dimensions = rgb.size
            rgb.thumbnail((1600, 1200), Image.Resampling.LANCZOS)
            width, height = rgb.size
            rgb.save(target, "WEBP", quality=87, method=4)
        with Image.open(target) as derivative:
            derivative.load()
            assert derivative.size == (width, height)
        delta = f"Resized from {old_dimensions[0]} x {old_dimensions[1]} to {width} x {height} and converted to WebP; no crop."
        info = {
            "asset": path, "alt": photo["alt"], "author": photo["author"], "license": photo["license"],
            "licenseUrl": photo["license_url"], "sourceUrl": photo["source"], "changes": delta,
        }
        content = json.dumps(info, ensure_ascii=False, indent=2)
        catalog, hits = re.subn(
            r'(?m)^        "photo": \{\n          "asset": "' + re.escape(path) + r'"[^}]*\}',
            lambda _: '        "photo": ' + content.replace("\n", "\n        "), catalog,
        )
        if hits != 1:
            raise ValueError(f"Expected exactly one matching app photo: {path}")
        checksum = hashlib.sha256(target.read_bytes()).hexdigest()
        section = (
            f"{path}\nTitle: {photo['title']}\nAuthor / rights credit: {photo['author']}\n"
            f"Original file page: {photo['source']}\nOriginal file URL: {photo['download']}\n"
            f"License: {photo['license']}\nLicense URL: {photo['license_url']}\nChanges: {delta}\n"
            f"Original SHA-256: {photo['original_sha']}\nPackaged SHA-256: {checksum}\n"
            f"Packaged bytes: {target.stat().st_size}\n\n"
        )
        notice, hits = re.subn(r"(?ms)^" + re.escape(path) + r"\n.*?(?=^landmark-photos/|\Z)", lambda _: section, notice)
        if hits != 1:
            raise ValueError(f"Expected exactly one license notice: {path}")
        report.append({"path": path, "size": [width, height], "bytes": target.stat().st_size, "sha256": checksum})
    json.loads(catalog)
    (args.output / names[0]).write_text(catalog, encoding="utf-8", newline="\n")
    (args.output / names[1]).write_text(notice, encoding="utf-8", newline="\n")
    (args.output / "staged-photos.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
