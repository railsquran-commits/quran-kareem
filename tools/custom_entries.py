#!/usr/bin/env python3
"""Custom catalog entries: «عبدالله أحمد» (my recordings) and the «نوادر» collection.

Audio files are hosted as GitHub Release assets (v1.1.0); the app downloads them on demand.
«نوادر» combines the old folder (naw01..naw10) and the new «نوادر 1» folder (naw11..naw60).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from drive_manifest import ABD, NAW, NAW1

RELEASE_BASE = "https://github.com/railsquran-commits/quran-kareem/releases/download/v1.1.0/"
CATALOG_VERSION = 3

# surah number for each recording (null = mixed / not a single surah)
ABD_SURAH = {
    "abd10": 90, "abd11": 94, "abd12": 91, "abd13": 86, "abd14": 88,
    "abd15": 89, "abd16": 75, "abd17": 114, "abd18": 69, "abd19": 55,
    "abd20": 27, "abd21": 50, "abd22": 50, "abd23": 19, "abd24": 19,
    "abd25": 11, "abd26": 12, "abd27": 12,
}
NAW_SURAH = {"naw01": 69, "naw08": 8, "naw09": 23}


def _tracks(items, surah_map):
    out = []
    for name, _fid, title in items:
        t = {"id": name, "title": title, "label": "تسجيل نادر", "url": RELEASE_BASE + name + ".mp3"}
        if name in surah_map:
            t["surah"] = surah_map[name]
        out.append(t)
    return out


def _naw1_tracks():
    out = []
    for name, _fid, title, artist, surah in NAW1:
        t = {"id": name, "title": title, "label": artist or "تسجيل نادر", "url": RELEASE_BASE + name + ".mp3"}
        if surah is not None:
            t["surah"] = surah
        out.append(t)
    return out


def custom_reciters():
    abd_tracks = _tracks(ABD, ABD_SURAH)
    naw_tracks = _tracks(NAW, NAW_SURAH) + _naw1_tracks()
    return [
        {
            "id": "abdullah:ahmed",
            "name": "عبدالله أحمد",
            "source": "abdullah",
            "ref": "abdullah-ahmed",
            "note": "تسجيلات متاحة فقط وليست مصحفًا كاملًا — تلاوات من التراويح وسور مختارة",
            "recitations": [{
                "id": "abdullah:ahmed/all",
                "label": "تسجيلات متاحة فقط",
                "style": "recordings",
                "riwayah": "",
                "available": sorted({t["surah"] for t in abd_tracks if "surah" in t}),
                "tracks": abd_tracks,
            }],
        },
        {
            "id": "nawadir:nawadir",
            "name": "نوادر",
            "source": "nawadir",
            "ref": "nawadir",
            "note": "نوادر التلاوات — 60 تسجيلًا نادرًا، تسجيلات متاحة فقط وليست مصحفًا كاملًا",
            "recitations": [{
                "id": "nawadir:nawadir/all",
                "label": "نوادر التلاوات",
                "style": "recordings",
                "riwayah": "",
                "available": sorted({t["surah"] for t in naw_tracks if "surah" in t}),
                "tracks": naw_tracks,
            }],
        },
    ]


def apply(catalog):
    catalog["reciters"] = [r for r in catalog.get("reciters", []) if r.get("source") not in ("abdullah", "nawadir")]
    if catalog.get("version", 1) < CATALOG_VERSION:
        catalog["version"] = CATALOG_VERSION
    catalog["reciters"].extend(custom_reciters())
    return catalog


if __name__ == "__main__":
    import json
    path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app", "src", "main", "assets", "catalog.json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    apply(data)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
    print("patched", path, "reciters:", len(data["reciters"]), "version:", data["version"])
