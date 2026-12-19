#!/usr/bin/env python3
"""Download and convert recordings listed in drive_manifest.py (Google Drive -> MP3)."""
import concurrent.futures
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(__file__))
from drive_manifest import ABD, NAW, NAW1

OUT = "/tmp/drvfiles"
FF = "/tmp/pylibs/imageio_ffmpeg/binaries/ffmpeg-linux-x86_64-v9.0.2"
os.makedirs(OUT, exist_ok=True)


def fetch(item):
    name, fid, title = item
    raw = os.path.join(OUT, name + ".raw")
    if not (os.path.exists(raw) and os.path.getsize(raw) > 10000):
        url = f"https://drive.usercontent.google.com/download?id={fid}&export=download&confirm=t"
        r = subprocess.run(["curl", "-sSL", "-m", "900", "-o", raw, url], capture_output=True)
        if r.returncode != 0:
            return f"{name} DOWNLOAD_FAIL rc={r.returncode} {r.stderr.decode()[:100]}"
    size = os.path.getsize(raw)
    mp3 = os.path.join(OUT, name + ".mp3")
    if not (os.path.exists(mp3) and os.path.getsize(mp3) > 10000):
        r = subprocess.run([FF, "-y", "-loglevel", "error", "-i", raw, "-vn", "-codec:a", "libmp3lame", "-b:a", "128k", "-ar", "44100", "-ac", "2", "-id3v2_version", "3", mp3], capture_output=True)
        if r.returncode != 0:
            return f"{name} FFMPEG_FAIL {r.stderr.decode()[:200]}"
    return f"{name} ok raw={size} mp3={os.path.getsize(mp3)} {title}"


def fetch_naw1(item):
    name, fid, title, artist, surah = item
    raw = os.path.join(OUT, name + ".raw")
    if not (os.path.exists(raw) and os.path.getsize(raw) > 10000):
        url = f"https://drive.usercontent.google.com/download?id={fid}&export=download&confirm=t"
        r = subprocess.run(["curl", "-sSL", "-m", "900", "-o", raw, url], capture_output=True)
        if r.returncode != 0:
            return f"{name} DOWNLOAD_FAIL rc={r.returncode} {r.stderr.decode()[:100]}"
    mp3 = os.path.join(OUT, name + ".mp3")
    with open(raw, "rb") as f:
        head = f.read(3)
    if head[:3] == b"ID3" or (head[0] == 0xFF and (head[1] & 0xE0) == 0xE0):
        # Already an MP3: copy as-is so the original quality is kept.
        import shutil
        shutil.copyfile(raw, mp3)
    else:
        r = subprocess.run([FF, "-y", "-loglevel", "error", "-i", raw, "-vn", "-codec:a", "libmp3lame", "-q:a", "0", "-id3v2_version", "3", mp3], capture_output=True)
        if r.returncode != 0:
            return f"{name} FFMPEG_FAIL {r.stderr.decode()[:200]}"
    return f"{name} ok mp3={os.path.getsize(mp3)} {title} — {artist}"


if __name__ == "__main__":
    items = ABD + NAW
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as ex:
        for res in ex.map(fetch, items):
            print(res, flush=True)
        for res in ex.map(fetch_naw1, NAW1):
            print(res, flush=True)
    total = sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT) if f.endswith(".mp3"))
    print("TOTAL_MP3_BYTES", total, flush=True)
