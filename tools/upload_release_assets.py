#!/usr/bin/env python3
"""Upload APK + audio assets to an existing GitHub Release.

Usage: GITHUB_TOKEN=... python3 tools/upload_release_assets.py <release-json-file> <asset>...
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request

REPO = "railsquran-commits/quran-kareem"


def api(url, tok, method="GET", data=None, headers=None):
    h = {"Authorization": "Bearer " + tok, "Accept": "application/vnd.github+json"}
    if headers:
        h.update(headers)
    req = urllib.request.Request(url, data=data, headers=h, method=method)
    return urllib.request.urlopen(req)


def main():
    tok = os.environ["GITHUB_TOKEN"]
    rel_file = sys.argv[1]
    files = sys.argv[2:]
    rel = json.load(open(rel_file))
    # refresh existing assets so the script can be re-run safely
    with api(f"https://api.github.com/repos/{REPO}/releases/{rel['id']}", tok) as r:
        rel = json.loads(r.read())
    existing = {a["name"]: a["state"] for a in rel.get("assets", [])}
    upload_base = rel["upload_url"].split("{")[0]
    for path in files:
        name = os.path.basename(path)
        if existing.get(name) == "uploaded":
            print("skip", name, flush=True)
            continue
        data = open(path, "rb").read()
        ctype = "application/vnd.android.package-archive" if name.endswith(".apk") else "audio/mpeg"
        url = f"{upload_base}?name={name}"
        for attempt in range(4):
            try:
                t0 = time.time()
                with api(url, tok, method="POST", data=data, headers={"Content-Type": ctype}) as r:
                    a = json.loads(r.read())
                print(f"ok {name} {a['size']} {a['state']} in {time.time() - t0:.1f}s", flush=True)
                break
            except urllib.error.HTTPError as e:
                msg = e.read().decode()[:200]
                print(f"retry {name} attempt={attempt} http={e.code} {msg}", flush=True)
                time.sleep(3 * (attempt + 1))
            except Exception as e:  # noqa
                print(f"retry {name} attempt={attempt} {e}", flush=True)
                time.sleep(3 * (attempt + 1))
        else:
            print("FAILED", name, flush=True)
    print("ALL_DONE", flush=True)


if __name__ == "__main__":
    main()
