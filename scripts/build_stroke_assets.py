#!/usr/bin/env python3
"""Bundle offline stroke-order data for every Hanzi used by the app.

Source: hanzi-writer-data (npm, v2.0.1), derived from Make Me a Hanzi
(https://github.com/skishore/makemeahanzi), Arphic Public License.

Usage:
    npm pack hanzi-writer-data@2.0.1 && tar xzf hanzi-writer-data-2.0.1.tgz
    python3 scripts/build_stroke_assets.py package/

Output: app/src/main/assets/strokes/<codepoint-hex>.json
        {"s": [svg path, ...], "m": [[[x, y], ...], ...]}
Coordinates are in Make Me a Hanzi's 1024 space (y axis up, baseline 900).
"""
import json
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
OUT_DIR = os.path.join(ASSETS, "strokes")

# Extra characters used by fixed UI text (e.g. the tablet test pad).
EXTRA_CHARS = "你好人大中国"


def collect_chars():
    chars = set(EXTRA_CHARS)
    hsk_dir = os.path.join(ASSETS, "hsk")
    for name in os.listdir(hsk_dir):
        if not name.endswith(".json"):
            continue
        with open(os.path.join(hsk_dir, name), encoding="utf-8") as f:
            data = json.load(f)
        for item in data:
            for key in ("w", "a"):
                for ch in item.get(key, ""):
                    if "\u3400" <= ch <= "\u9fff":
                        chars.add(ch)
    return chars


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    src = sys.argv[1]
    chars = collect_chars()
    if os.path.isdir(OUT_DIR):
        shutil.rmtree(OUT_DIR)
    os.makedirs(OUT_DIR)

    missing = []
    for ch in sorted(chars):
        path = os.path.join(src, f"{ch}.json")
        if not os.path.exists(path):
            missing.append(ch)
            continue
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        out = {"s": data["strokes"], "m": data["medians"]}
        with open(os.path.join(OUT_DIR, f"{ord(ch):04x}.json"), "w", encoding="utf-8") as f:
            json.dump(out, f, ensure_ascii=False, separators=(",", ":"))

    for lic in ("ARPHICPL.TXT",):
        lic_path = os.path.join(src, lic)
        if os.path.exists(lic_path):
            shutil.copy(lic_path, os.path.join(OUT_DIR, "LICENSE-ARPHICPL.txt"))

    print(f"Bundled {len(chars) - len(missing)} / {len(chars)} characters into {OUT_DIR}")
    if missing:
        print("Missing (will fall back to faded glyph):", "".join(missing))


if __name__ == "__main__":
    main()
