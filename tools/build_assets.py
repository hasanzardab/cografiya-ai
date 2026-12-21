#!/usr/bin/env python3
"""cografiya.org məlumatını (exams.json + articles.json) tətbiqin assets/ formatına çevirir.
İstifadə:  node tools/export_exams.js && python3 tools/build_assets.py
"""
import json, re, os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets')
os.makedirs(OUT, exist_ok=True)

CATEGORIES = [
  ("litosfer", "Litosfer"), ("atmosfer", "Atmosfer və iqlim"), ("hidrosfer", "Hidrosfer"),
  ("xerite", "Xəritə və koordinat"), ("kosmos", "Yer və Kosmos"), ("azerbaycan", "Azərbaycan"),
  ("ehali", "Əhali"), ("avropa", "Avropa"), ("avrasiya", "Avrasiya"), ("umumi", "Ümumi"),
]
KEYWORDS = [  # sıra vacibdir: ilk uyğunluq qazanır; JSON-da "topic" əl ilə dəyişmək olar
  ("xerite", ["xəritə", "miqyas", "koordinat", "enlik", "uzunluq", "meridian", "paralel", "azimut", "qövs"]),
  ("kosmos", ["saat qurşağ", "günəş", "planet", "fəsil", "kosmos", "yerin öz oxu", "ay "]),
  ("litosfer", ["süxur", "mineral", "vulkan", "zəlzələ", "litosfer", "platforma", "geosinklinal", "pangeya", "geoloji", "tava", "relyef", "dağ"]),
  ("atmosfer", ["külək", "atmosfer", "təzyiq", "iqlim", "passat", "musson", "yağıntı", "temperatur", "hava"]),
  ("hidrosfer", ["çay", "göl", "dəniz", "okean", "boğaz", "körfəz", "su "]),
  ("azerbaycan", ["azərbaycan", "bakı", "kür", "araz", "xəzər", "naxçıvan"]),
  ("ehali", ["əhali", "etnos", "miqrasiya", "şəhər"]),
  ("avropa", ["avropa"]), ("avrasiya", ["avrasiya"]),
]

def latex(s):
    s = re.sub(r'\$\\text\{([^}]*)\}\^2\$', r'\1²', s)
    s = re.sub(r'\$\\text\{([^}]*)\}\^3\$', r'\1³', s)
    s = re.sub(r'\$\\text\{([^}]*)\}\$', r'\1', s)
    return s

def guess(text):
    t = text.lower()
    for cat, kws in KEYWORDS:
        if any(k in t for k in kws):
            return cat
    return "umumi"

def kind_of(i):
    if i.startswith('bsq'): return 'BSQ'
    if i.startswith('ksq'): return 'KSQ'
    if i.startswith('miq'): return 'MİQ'
    return 'Mövzu'

exams = json.load(open(os.path.join(HERE, 'exams.json'), encoding='utf-8'))
tests = []
for key, e in exams.items():
    kind = kind_of(key)
    forced = 'litosfer' if key.startswith('lit') else None
    qs = []
    for n, q in enumerate(e['questions'], 1):
        text = latex(q['q'])
        opts = [latex(o) for o in q['opts']]
        item = {
            "id": f"{key}_q{n}", "text": text, "options": opts, "answer": q['ans'],
            "topic": forced or guess(text + " " + q.get('exp', '')),
            "points": max(1, int(q.get('pts', 1) or 1))
        }
        if q.get('exp'): item["explanation"] = latex(q['exp'])
        if q.get('img'):  # sual şəkli (xəritə/sxem/diaqram) -> tətbiqdə Question.figure
            item["figure"] = {"type": "image", "src": q['img']}
        qs.append(item)
    tests.append({
        "id": key, "kind": kind, "code": e.get('code', key.upper()), "title": e.get('title', key),
        "level": e.get('level', 'Orta'), "desc": e.get('desc', ''), "passScore": e.get('pass', 0),
        "timeSec": e.get('time', 0), "questions": qs
    })
json.dump({"version": 1, "tests": tests}, open(os.path.join(OUT, 'tests.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)

# ---- Məlumat bazası ----
TAG2CAT = {"Avropa": "avropa", "Avrasiya materiki": "avrasiya", "Kartoqrafiya": "xerite",
           "Əhali Coğrafiyası": "ehali", "Coğrafiya tarixi": "umumi"}
arts = json.load(open(os.path.join(HERE, 'articles.json'), encoding='utf-8'))['items']
topics = []
for a in arts:
    blocks = []
    for b in a.get('blocks', []):
        t = b['type']
        if t in ('p', 'h'):
            blocks.append({"type": t, "text": latex(b['text'])})
        elif t == 'list':
            blocks.append({"type": "list", "items": [latex(x) for x in b['items']]})
        elif t == 'table':
            blocks.append({"type": "table", "headers": b['headers'], "rows": b['rows'], "caption": b.get('caption')})
        elif t == 'image' and b.get('src'):
            blocks.append({"type": "image", "src": b['src'], "alt": b.get('alt'), "caption": b.get('caption')})
    topics.append({"id": a['id'], "title": a['title'], "section": a['tag'], "category": TAG2CAT.get(a['tag'], 'umumi'),
                   "readMin": a.get('read', 5), "summary": a.get('summary', ''), "blocks": blocks})

# Nümunə: strukturlaşdırılmış konspekt (termin + cədvəl + sxem blokları)
topics = [
 {"id": "saat-qurshaqlari", "title": "Saat qurşaqları", "section": "Yer və Kosmos", "category": "kosmos", "grade": "6-cı sinif", "readMin": 3,
  "summary": "Yer 24 saatda öz oxu ətrafında fırlandığı üçün 24 saat qurşağı var; hər qurşağın eni 15°-dir.",
  "blocks": [
   {"type": "h", "text": "Əsas anlayışlar"},
   {"type": "term", "term": "Saat qurşağı", "definition": "Eyni yerli vaxtdan istifadə edilən, eni 15° olan əraziyə deyilir."},
   {"type": "term", "term": "Başlanğıc meridian", "definition": "0° uzunluq xətti; Londondakı Qrinviç rəsədxanasından keçir."},
   {"type": "p", "text": "Yer kürəsi **24 saat** ərzində öz oxu ətrafında bir tam dövr edir. 360° : 24 = **15°**, yəni qonşu qurşaqlar arasında **1 saat** fərq var."},
   {"type": "h", "text": "Qayda"},
   {"type": "list", "items": ["**Şərqə** getdikcə vaxt irəli düşür (+1 saat hər qurşaqda).", "**Qərbə** getdikcə vaxt geri qalır (−1 saat hər qurşaqda).", "Qurşaqların sayı: **24**."]},
   {"type": "table", "headers": ["Göstərici", "Qiymət"], "rows": [["Tam dövrün müddəti", "24 saat"], ["Bir qurşağın eni", "15°"], ["Qonşu qurşaqlar arasında fərq", "1 saat"]], "caption": "Saat qurşaqlarının xülasəsi"}]},
 {"id": "miqyas", "title": "Miqyas və onun hesablanması", "section": "Kartoqrafiya", "category": "xerite", "grade": "6-cı sinif", "readMin": 3,
  "summary": "Miqyas xəritədəki məsafənin yerdəki həqiqi məsafəyə nisbətini göstərir.",
  "blocks": [
   {"type": "term", "term": "Miqyas", "definition": "Xəritədəki məsafənin yerdəki həqiqi məsafəyə nisbətidir."},
   {"type": "p", "text": "Məsələn, **1 : 100 000** miqyasda xəritədə 1 sm yerdə 100 000 sm, yəni **1 km** deməkdir."},
   {"type": "h", "text": "Hesablama addımları"},
   {"type": "list", "items": ["Xəritədə məsafəni xətkeşlə ölçün (sm).", "Ölçünü miqyasın məxrəcinə vurun.", "Nəticəni sm-dən km-ə çevirin (100 000 sm = 1 km)."]},
   {"type": "table", "headers": ["Miqyas", "Xəritədə 1 sm", "Ətraflılıq"], "rows": [["1 : 10 000", "100 m", "Çox ətraflı"], ["1 : 100 000", "1 km", "Orta"], ["1 : 1 000 000", "10 km", "Az ətraflı"]]}]},
 {"id": "suxurlar", "title": "Süxurlar və minerallar", "section": "Litosfer", "category": "litosfer", "grade": "7-ci sinif", "readMin": 3,
  "summary": "Süxurlar mənşəyinə görə maqmatik, çökmə və metamorfik qruplara bölünür.",
  "blocks": [
   {"type": "table", "headers": ["Qrup", "Necə yaranır", "Nümunələr"], "rows": [["Maqmatik", "Maqmanın soyuyub bərkiməsindən", "Qranit, bazalt"], ["Çökmə", "Çöküntülərin toplanıb bərkiməsindən", "Əhəngdaşı, qumdaşı"], ["Metamorfik", "Yüksək təzyiq və temperaturla dəyişməkdən", "Mərmər, qneys"]]},
   {"type": "p", "text": "Süxurlar **minerallardan** ibarətdir. Süxur layları üst-üstə yatdıqda **alt laylar adətən daha qədimdir**."}]},
] + topics

json.dump({"version": 1, "categories": [{"id": i, "title": t} for i, t in CATEGORIES], "topics": topics},
          open(os.path.join(OUT, 'knowledge.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(len(tests), "test,", sum(len(t['questions']) for t in tests), "sual,", len(topics), "mövzu")
