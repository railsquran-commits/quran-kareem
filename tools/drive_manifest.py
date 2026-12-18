#!/usr/bin/env python3
"""Download the author's recordings from public Google Drive folders and convert them to MP3.

The app does not use Google Drive at runtime; this script is only for preparing the
files that are uploaded as GitHub Release assets (abd01.mp3..abd27.mp3, naw01.mp3..naw10.mp3).
"""

ABD = [
    ("abd01", "193AMu6NOCRyRmuqGhJVXpTCM5kTrfjNW", "تراويح ليلة 10"),
    ("abd02", "1D5KkYQPRSacq3Eqj_mIXW5_gZOedPT48", "تراويح ليلة 17"),
    ("abd03", "1lBAmgxcLmQbLGT6j-kzh8oXSJ3DXzCGf", "تراويح ليلة 18"),
    ("abd04", "1QFMA5xIQ1cd7F6Wu09O2sqni3kilHhma", "تراويح ليلة 19"),
    ("abd05", "1it_3EzA9TiXNpwveZpdRrEqFDthBXKGf", "تراويح ليلة 21"),
    ("abd06", "1udAqe0xD_8ED8Qz-fo-Z6mUkmY-uGRrq", "تراويح ليلة 24"),
    ("abd07", "1qeeHY_OgdllQU7Qzn089ER_QoLVmLYCl", "تراويح ليلة 26"),
    ("abd08", "12QFsxz7OmvulxcRisSGz7LP22TUkjQsJ", "تراويح ليلة 27"),
    ("abd09", "1bR8oyLaDjYCCWoNm1bVAFj83r8ltMSC7", "دعاء ليلة 27"),
    ("abd10", "1S691y4GDyFRUCgYxDN3RD2LjvWWQBrJn", "سورة البلد"),
    ("abd11", "1MN9sH1GIyaU31HiibM1lNOdGLzBkiD-w", "سورة الشرح"),
    ("abd12", "1xd9lDndHXZpDRzRi3xiDkLdXTd43L_V-", "سورة الشمس"),
    ("abd13", "1Un-oAGMZ9LxSwQaCvgBg1AcOTImMMYSk", "سورة الطارق"),
    ("abd14", "1Mn93lISzh8M5j4Sh0AlYTkl0tO2UegaK", "سورة الغاشية"),
    ("abd15", "17Et2tDhlHJK2LcdIiiM7NZUeqcbd3iw6", "سورة الفجر"),
    ("abd16", "1IpQzgkmUAvdvDmiv_v5SrLZbCfjohKSl", "سورة القيامة"),
    ("abd17", "1Q2Mz9gBMbdQJsEgbfsQqyhCVHxdnev-5", "سورة الناس"),
    ("abd18", "1gIqoTtpZFOI-0vVC6GWG0-Dt7xfFN1a2", "ما تيسر من سورة الحاقة"),
    ("abd19", "1XF514AWPBqZQ8D03uvrmi_hoVxuKo-fX", "ما تيسر من سورة الرحمن"),
    ("abd20", "1suJ0lRtpZV3istjapTPJOZsRcfFTRx-_", "ما تيسر من سورة النمل"),
    ("abd21", "1kalzUfxpSQkbZvf6isZ40-wO7xZIptQh", "ما تيسر من سورة ق (1)"),
    ("abd22", "1yaueMXlUfNYJw6wRQgMO8MH4BQIub2tu", "ما تيسر من سورة ق (2)"),
    ("abd23", "1nCAMPCsx4xouCY0-DxMDin8-ULcXjLoJ", "ما تيسر من سورة مريم (1)"),
    ("abd24", "1B0AToLoM59JWa80T9wse0sbdVBKIRMG3", "ما تيسر من سورة مريم (2)"),
    ("abd25", "13OzT90JedZwWIss3dHEpXrvRnW8RdNJM", "ما تيسر من سورة هود"),
    ("abd26", "1Q6KF5DXzBksoj1qcikY6K-POPtc3Aqdb", "ما تيسر من سورة يوسف (1)"),
    ("abd27", "1KgmWgbCAnK_8YeYoMgcBGPtciJ0DgF-_", "ما تيسر من سورة يوسف (2)"),
]

NAW = [
    ("naw01", "1bZHzRcZCAnLHMbN3JB5054XPt5SNjUld", "الحاقة — محمد اللحيدان"),
    ("naw02", "1988KEMf9AIPuwBSx1kGB-poGAPef9TWJ", "الركعة الأولى عشاء — الزواوي (ليلة 19)"),
    ("naw03", "1vpSkHOD1GZ7tD5Cc3zhN2eUEHYxg5YlL", "الركعة الأولى عشاء — الشيخ الزواوي"),
    ("naw04", "170RsqbDDUCs3dcidmlBlSe1g0enssGSM", "الركعة الثانية عشاء — الزواوي (ليلة 19)"),
    ("naw05", "19Sjob2FxSoiZp4ihQUuDMiuznU1UHYiV", "الركعة الأولى مغرب — الشيخ أحمد الكاسب"),
    ("naw06", "183dZp0kGEVOeg7eHlKZqR_oUI71cCj6j", "الركعة الثانية عشاء — الشيخ الزواوي"),
    ("naw07", "10mW6u6IcblhbyaxHiUT_t9U0u9JSW0DA", "الركعة الثانية مغرب — الشيخ أحمد الكاسب"),
    ("naw08", "1Hiocx5YOiB_390ZkNBrrObjgcrNicbq7", "ما تيسر من سورة الأنفال — ناصر القطامي"),
    ("naw09", "1QN2MQlvxH1CJMEsGktJ7-3h2RQmKR7cx", "ما تيسر من سورة المؤمنون — اللحيدان"),
    ("naw10", "1XiCicQcKTV9DGoibxWib6e6TzFuSpb4d", "من أخشع تلاوات ياسر الدوسري 1421"),
]
