#!/usr/bin/env python3
"""Builds app/src/main/assets/catalog.json from the quran audio sources.

Run:  python3 tools/build_catalog.py
To add a reciter, add one entry to RECITERS below and run again.
"""
import json, os, sys, time, urllib.request, urllib.error

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "catalog.json")
API = "https://api.mp3quran.net/v4"
UA = {"User-Agent": "Mozilla/5.0 (QuranKareem catalog builder)"}

STYLE_AR = {"murattal": "مرتل", "mujawwad": "مجود", "muallim": "معلم", "featured": "مميز", "archival": "أرشيفي"}
RIWAYAH_AR = {
    "hafs_an_asim": "حفص عن عاصم", "warsh_an_nafi": "ورش عن نافع", "qalun_an_nafi": "قالون عن نافع",
    "duri_an_abu_amr": "الدوري عن أبي عمرو", "duri_an_kisai": "الدوري عن الكسائي",
    "shuaba_an_asim": "شعبة عن عاصم", "susi_an_abi_amr": "السوسي عن أبي عمرو",
    "ibn_dhakwan": "ابن ذكوان", "hisham": "هشام", "khalaf_an_hamza": "خلف عن حمزة",
    "khallad_an_hamza": "خلاد عن حمزة", "idris_an_khalaf": "إدريس عن خلف العاشر",
    "abu_jaafar": "أبو جعفر", "yaqub": "يعقوب الحضرمي",
}

ALL = list(range(1, 115))
WAY2 = "https://media.way2quran.com/{slug}/hafs-an-asim/"

# (source, ref, display name, note, way2quran-available-surahs or None)
RECITERS = [
    ("way2quran", "abdulrahman-al-zawawi", "عبد الرحمن الزواوي", None, ALL),
    ("mp3quran", "fares-abbad", "فارس عباد", None, None),
    ("mp3quran", "yasser-dosari", "ياسر الدوسري", None, None),
    ("mp3quran", "maher-muaiqly", "ماهر المعيقلي", None, None),
    ("mp3quran", "nasser-qatami", "ناصر القطامي", None, None),
    ("way2quran", "ahmed-kaseb", "أحمد كاسب", None, [n for n in ALL if n != 99]),
    ("mp3quran", "mishary-alafasy", "مشاري راشد العفاسي", None, None),
    ("mp3quran", "mahmoud-banna", "محمود علي البنا", None, None),
    ("mp3quran", "abdulbasit-abdulsamad", "عبد الباسط عبد الصمد", None, None),
    ("mp3quran", "mustafa-ismail", "مصطفى إسماعيل", None, None),
    ("mp3quran", "muhammad-minshawi", "محمد صديق المنشاوي", None, None),
    ("mp3quran", "mahmoud-husary", "محمود خليل الحصري", None, None),
    ("mp3quran", "khalifa-tunaiji", "خليفة الطنيجي", None, None),
    ("mp3quran", "ahmad-naina", "أحمد نعينع", None, None),
    ("mp3quran", "bandar-baleela", "بندر بليلة", None, None),
    ("mp3quran", "ahmad-nufais", "أحمد النفيس", None, None),
    ("mp3quran", "muhammad-jibreel", "محمد جبريل", None, None),
    ("mp3quran", "badr-turki", "بدر التركي", None, None),
    ("mp3quran", "khalid-jalil", "خالد الجليل", None, None),
    ("mp3quran", "muhammad-tablawi", "محمد الطبلاوي", None, None),
    ("mp3quran", "raad-kurdi", "رعد الكردي", None, None),
    ("mp3quran", "hazza-balushi", "هزاع البلوشي", None, None),
    ("mp3quran", "abdullah-kamel", "عبدالله كامل", None, None),
    ("mp3quran", "islam-sobhi", "إسلام صبحي", None, None),
    ("mp3quran", "muhammad-luhaidan", "محمد اللحيدان", None, None),
    ("mp3quran", "hassan-saleh", "حسن صالح", None, None),
    ("mp3quran", "hatem-waer", "حاتم فريد الواعر", None, None),
    ("mp3quran", "haitham-jadani", "هيثم الجدعاني", None, None),
    ("way2quran", "salman-obaid-al-mutairi", "سلمان عبيد المطيري", None, ALL),
    ("way2quran", "islam-othman", "إسلام عثمان", None, ALL),
    ("way2quran", "malik-ahmed", "مالك أحمد", None, ALL),
    ("way2quran", "mohamed-abdo", "محمد عبده",
     "الفاتحة والتوبة وبعض السور غير متوفرة على المصدر — تظهر السور المتاحة فقط",
     [n for n in ALL if n not in (1, 9) and not (62 <= n <= 66) and not (75 <= n <= 114)]),
    ("way2quran", "muhammad-hassan", "محمد حسان", None, ALL),
    ("quranaudio", "muhammad-faqih", "محمد فقيه اليمني", "المصحف كامل — المصدر: QuranAudio", None),
    ("nourelquran", "172", "محمد أحمد حسن", "قارئ الأزهر الشريف — تسجيلات متاحة فقط، ليست مصحفًا كاملًا (٢٦ تسجيلًا)", None),
]

# 26 recordings of Muhammad Ahmad Hassan on nourelquran.com/swars-172.html
NOUR_TRACKS = [
    ("9810", "سورة الملك", 67, None),
    ("9811", "آية الكرسي", 2, "من سورة البقرة"),
    ("9812", "سورة الإسراء", 17, "رواية ابن كثير"),
    ("9813", "سورة الليل", 92, None),
    ("9814", "سورة المجادلة", 58, None),
    ("9815", "سورة النجم", 53, "خلف عن حمزة"),
    ("9816", "سورة عبس", 80, "إدريس عن خلف العاشر"),
    ("9817", "سورة يس", 36, None),
    ("9818", "سورة النمل", 27, None),
    ("10121", "يس والواقعة", None, "سورتان"),
    ("10137", "سورة البقرة من الآية 271", 2, None),
    ("10138", "سورة إبراهيم", 14, None),
    ("10139", "سورة طه", 20, None),
    ("10140", "سورة محمد", 47, None),
    ("10141", "سورة التوبة من الآية 93", 9, None),
    ("10142", "سورة الفجر", 89, "الدوري عن الكسائي — صلاة التراويح بالجامع الأزهر"),
    ("10143", "سورة الواقعة", 56, None),
    ("10182", "سورة الكهف", 18, None),
    ("10183", "ما تيسر من سورة يوسف", 12, "خلف عن حمزة — صلاة المغرب"),
    ("10122", "تراويح ليلة 9 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10124", "تراويح ليلة 10 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10123", "تراويح ليلة 12 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10125", "تراويح ليلة 17 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10134", "تراويح ليلة 19 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10135", "تراويح ليلة 23 رمضان 1446هـ", None, "الجامع الأزهر"),
    ("10136", "تراويح ليلة 29 رمضان 1446هـ", None, "الجامع الأزهر"),
]


def get(url, tries=4):
    last = None
    for i in range(tries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)
        except Exception as e:  # noqa
            last = e
            time.sleep(1.5 * (i + 1))
    raise RuntimeError(f"failed {url}: {last}")


def url_ok(url):
    try:
        req = urllib.request.Request(url, headers={**UA, "Range": "bytes=0-10"})
        with urllib.request.urlopen(req, timeout=25) as r:
            return r.status in (200, 206) and len(r.read(1)) == 1
    except Exception:
        return False


def surahs():
    d = get(f"{API}/surahs?all=true&locale=ar")["data"]
    return [{"number": s["number"], "name": s["name"], "ayahs": s["ayah_count"], "makki": s["revelation"] == "makki"} for s in d]


def mp3quran_recitations(code):
    d = get(f"{API}/recitations?reciter={code}&all=true&locale=ar")["data"]
    out = []
    for r in d:
        detail = get(f"{API}/recitations/{r['code']}?locale=ar")["data"]
        audio = detail.get("audio") or {}
        files = audio.get("files") or {}
        api_base = audio.get("base")
        pattern = files.get("original")
        if not api_base or not pattern:
            print("  skip (no audio):", r["code"], file=sys.stderr)
            continue
        riw = (detail.get("riwayahs") or [{}])[0].get("code", "hafs_an_asim")
        style = detail.get("style", "murattal")
        cov = sorted((detail.get("coverage") or {}).get("surahs") or r.get("coverage", {}).get("surahs", []))
        if not cov:
            continue
        # Prefer the official CDN base; fall back to the API host if the CDN has no file.
        cdn_base = f"https://cdn.mp3quran.net/audio/{r['code']}/"
        first = pattern.replace("{surah:03d}", f"{cov[0]:03d}")
        base = cdn_base if url_ok(cdn_base + first) else (api_base if url_ok(api_base + first) else None)
        if not base:
            print("  skip (all URLs fail):", r["code"], file=sys.stderr)
            continue
        rec = {
            "id": r["code"],
            "label": f"{STYLE_AR.get(style, style)} — {RIWAYAH_AR.get(riw, riw)}",
            "style": style,
            "riwayah": RIWAYAH_AR.get(riw, riw),
            "base": base,
            "pattern": pattern,
            "available": cov,
            "tracks": [],
        }
        low = files.get("mp3_64")
        if low and low != pattern:
            rec["patternLow"] = low
        out.append(rec)
    return out


def main():
    surah_list = surahs()
    print("surahs:", len(surah_list))
    reciters = []
    for source, ref, name, note, w2_avail in RECITERS:
        rid = f"{source}:{ref}"
        if source == "mp3quran":
            recs = mp3quran_recitations(ref)
            if not recs:
                print("!! no recitations for", rid, file=sys.stderr)
                continue
        elif source == "way2quran":
            recs = [{
                "id": f"{rid}/hafs-an-asim",
                "label": "مرتل — حفص عن عاصم",
                "style": "murattal",
                "riwayah": "حفص عن عاصم",
                "base": WAY2.format(slug=ref),
                "pattern": "{surah:03d}.mp3",
                "available": w2_avail or ALL,
                "tracks": [],
            }]
        elif source == "quranaudio":
            recs = [{
                "id": f"{rid}/hafs-an-asim",
                "label": "مرتل — حفص عن عاصم",
                "style": "murattal",
                "riwayah": "حفص عن عاصم",
                "base": "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/",
                "pattern": "{surah:03d}.mp3",
                "available": ALL,
                "tracks": [],
            }]
        elif source == "nourelquran":
            tracks = [{"id": f"nourelquran:{tid}", "title": title, "surah": surah, "label": label} for tid, title, surah, label in NOUR_TRACKS]
            recs = [{
                "id": f"{rid}/all",
                "label": "تسجيلات متاحة فقط",
                "style": "recordings",
                "riwayah": "روايات متعددة",
                "available": [s for s in sorted({t["surah"] for t in tracks if t["surah"]})],
                "tracks": tracks,
            }]
        else:
            raise ValueError(source)
        rec = {"id": rid, "name": name, "source": source, "ref": ref, "recitations": recs}
        if note:
            rec["note"] = note
        reciters.append(rec)
        print(f"  {name}: {len(recs)} recitation(s), " + ", ".join(f"{r['id']}({len(r['available'])})" for r in recs))

    from custom_entries import apply as apply_custom
    catalog = apply_custom({"version": 2, "surahs": surah_list, "reciters": reciters})
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, separators=(",", ":"))
    print("wrote", OUT, os.path.getsize(OUT), "bytes,", len(reciters), "reciters")


if __name__ == "__main__":
    main()
