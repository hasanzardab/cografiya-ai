#!/usr/bin/env python3
"""Saytdakı yeni testləri app/src/main/assets/tests.json-a əlavə edir.

İstifadə:  node tools/export_exams.js && python3 tools/add_tests.py

Mövcud testlərə toxunulmur: tests.json-da əl ilə edilmiş düzəlişlər (sual mətni, şəkil yolu,
keçid balı, müəllif) saxlanır. Yalnız id-si hələ olmayan testlər sona əlavə olunur.
"""
import json, os, re

HERE = os.path.dirname(os.path.abspath(__file__))
TESTS = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'tests.json')

# Saytın məlumatında sinfi yazılmayan və ya başlığı siyahıdakından fərqli olan testlər
OVERRIDES = {
    "bsq": {"grade": "7", "title": "BSQ 1: 7-ci sinif"},
    "bsq2": {"grade": "7", "title": "BSQ 2: 7-ci sinif"},
    "bsq8_1": {"grade": "8", "title": "BSQ 1: 8-ci sinif"},
}
# Tətbiqdən silinmiş testlər: saytdan yenidən əlavə olunmasın
SKIP = {"bsq", "bsq2", "bsq8_1"}
# Bir mövzuya aid testlər (id prefiksi -> kateqoriya); qalanlarında mövzu açar sözlərlə təxmin edilir
TEST_TOPIC = {
    "ksq11-1-": "xerite", "ksq11-2-": "umumi", "ksq11-3-": "ehali",
    "ksq11-4-": "umumi", "ksq11-5-": "umumi", "ksq11-6-": "umumi",
    "ksq7-bolme1": "xerite", "ksq7-bolme2": "litosfer", "ksq7-bolme3": "litosfer",
    "ksq7-bolme4": "atmosfer", "ksq7-bolme5": "atmosfer", "ksq7-bolme6": "ehali", "ksq7-bolme7": "umumi",
}
KEYWORDS = [  # sıra vacibdir: ilk uyğunluq qazanır; söz başlanğıcına görə axtarılır
    ("xerite", ["xərit", "miqyas", "koordinat", "enlik", "meridian", "paralel", "azimut"]),
    ("kosmos", ["saat qurşa", "günəş sistem", "planet", "fəsil", "kosmos", "orbit"]),
    ("litosfer", ["süxur", "mineral", "vulkan", "zəlzələ", "litosfer", "platforma", "relyef", "dağ", "aşınma"]),
    ("atmosfer", ["külək", "küləklər", "atmosfer", "təzyiq", "iqlim", "passat", "musson", "yağıntı"]),
    ("hidrosfer", ["çay", "göl", "dəniz", "okean", "boğaz", "körfəz"]),
    ("azerbaycan", ["azərbaycan", "bakı", "naxçıvan"]),
    ("ehali", ["əhali", "etnos", "miqrasiya"]),
]


def plain(s):
    """Saytın LaTeX yazılışını adi mətnə çevirir."""
    s = re.sub(r'\$\\text\{([^}]*)\}\^2\$', r'\1²', s)
    s = re.sub(r'\$\\text\{([^}]*)\}\^3\$', r'\1³', s)
    return re.sub(r'\$\\text\{([^}]*)\}\$', r'\1', s)


def guess(text):
    t = text.lower()
    for cat, words in KEYWORDS:
        if any(re.search(r'(?<!\w)' + re.escape(w), t) for w in words):
            return cat
    return "umumi"


def kind_of(test_id):
    for prefix, kind in (("bsq", "BSQ"), ("ksq", "KSQ"), ("miq", "MİQ")):
        if test_id.startswith(prefix):
            return kind
    return "Mövzu"


def convert(key, e):
    extra = OVERRIDES.get(key, {})
    topic = next((c for p, c in TEST_TOPIC.items() if key.startswith(p)), None)
    questions = []
    for n, q in enumerate(e['questions'], 1):
        text = plain(q['q'])
        item = {
            "id": f"{key}_q{n}", "text": text, "options": [plain(o) for o in q['opts']], "answer": q['ans'],
            "topic": topic or guess(text + " " + q.get('exp', '')),
            "points": max(1, int(q.get('pts', 1) or 1)),
        }
        if q.get('exp'):
            item["explanation"] = plain(q['exp'])
        if q.get('img'):
            item["figure"] = {"type": "image", "src": q['img']}
        questions.append(item)
    grade = extra.get("grade", str(e.get('grade', '')))
    test = {"id": key}
    if grade:
        test["grade"] = grade
    test.update({
        "kind": kind_of(key), "code": e.get('code', key.upper()), "title": extra.get("title", e.get('title', key)),
        "level": e.get('level', 'Orta'), "desc": e.get('desc', ''), "passScore": e.get('pass', 0),
        "timeSec": e.get('time', 0), "questions": questions,
    })
    return test


def main():
    with open(os.path.join(HERE, 'exams.json'), encoding='utf-8') as f:
        exams = json.load(f)
    with open(TESTS, encoding='utf-8') as f:
        data = json.load(f)
    have = {t['id'] for t in data['tests']}
    added = [convert(k, e) for k, e in exams.items() if k not in have and k not in SKIP]
    data['tests'] += added
    with open(TESTS, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')
    print(f"{len(added)} yeni test ({sum(len(t['questions']) for t in added)} sual); cəmi {len(data['tests'])} test")


if __name__ == '__main__':
    main()
