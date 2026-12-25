#!/usr/bin/env python3
"""cografiya.org saytındakı xəritə və simulyasiya səhifələrini İNTERNETSİZ işləyən,
müstəqil fayllara çevirib tətbiqin assets/maps/ qovluğuna yazır.

İstifadə:
    python3 tools/build_offline_maps.py /yol/cografiyaorg-main

Nə edir:
  * Saytın header/footer/giriş/AI çat/Tailwind/Supabase/Lucide/Google Fonts hissələrini atır,
    yalnız xəritənin özünü saxlayır (CDN-dən asılı heç nə qalmır).
  * Dünya konturu (land-50m.json), topojson, three.js r128 və planet teksturaları
    assets/maps/lib və assets/maps/img/solar qovluğundan yerli oxunur.
  * Rayon məlumatları (data/regions/*.json) yerli fayldan oxunur.
Kitabxanalar (assets/maps/lib/*) repoda saxlanılır, ona görə bu skriptə npm lazım deyil.
"""
import os, re, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'maps')
SITE = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.path.join(HERE, '..', '..', 'cografiyaorg-main')

if not os.path.isfile(os.path.join(SITE, 'xeriteler.html')):
    sys.exit(f"Sayt repo tapılmadı: {SITE}\nİstifadə: python3 tools/build_offline_maps.py /yol/cografiyaorg-main")


def read(p):
    with open(os.path.join(SITE, p), encoding='utf-8') as f:
        return f.read()


def write(name, text):
    with open(os.path.join(OUT, name), 'w', encoding='utf-8') as f:
        f.write(text)
    print(f"  {name:36s} {len(text) / 1024:8.1f} KB")


def must_sub(pattern, repl, text, what, count=1):
    new, n = re.subn(pattern, repl, text, flags=re.S)
    if n < 1:
        sys.exit(f"XƏTA: '{what}' tapılmadı. Sayt səhifəsinin quruluşu dəyişib; skripti yoxlayın.")
    return new


os.makedirs(os.path.join(OUT, 'lib'), exist_ok=True)
os.makedirs(os.path.join(OUT, 'img', 'solar'), exist_ok=True)
os.makedirs(os.path.join(OUT, 'data', 'regions'), exist_ok=True)

# ---------------- ortaq hissələr ----------------
DARK_JS = "<script>(function(){if(location.hash==='#dark')document.documentElement.classList.add('dark');})();</script>"

PAGE = """<!DOCTYPE html>
<html lang="az">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{title}</title>
{head}
{dark}
</head>
<body style="margin:0">
{body}
</body>
</html>
"""


def ga_body(src):
    """Saytın .ga bloku: 'ga-back' keçidindən sonrakı hissə, qlobal modala qədər (son </script>-ə qədər)."""
    s = src.index('class="ga-back"')
    s = src.index('</div>', s) + len('</div>')
    e = src.index('id="global-modal"')
    e = src.rindex('</script>', s, e) + len('</script>')
    return src[s:e] + '\n</div>'


def title_of(src):
    t = re.search(r'<title>(.*?)</title>', src, re.S).group(1)
    return t.replace(' | Coğrafiya.org', '').strip()


# ---------------- 1) .ga tipli xəritələr (məlumat səhifənin içindədir) ----------------
print("Xəritələr:")
for fname in ['xerite-vulkanlar', 'xerite-az-faydali-qazinti', 'xerite-az-iqtisadi-anamorfoz']:
    src = read(fname + '.html')
    body = ga_body(src)
    if fname == 'xerite-vulkanlar':
        body = must_sub(r'<script src="https://cdn\.jsdelivr\.net/npm/topojson-client@[\d.]+/dist/topojson-client\.min\.js"></script>',
                        '<script src="lib/topojson-client.min.js"></script>', body, 'topojson script')
        body = must_sub(r"fetch\('https://cdn\.jsdelivr\.net/npm/world-atlas@[\d.]+/land-50m\.json'\)",
                        "fetch('lib/land-50m.json')", body, 'world-atlas fetch')
        body = body.replace('İnternet bağlantısını yoxlayıb səhifəni yeniləyin.', 'Səhifəni yenidən açın.')
    if 'http' in re.sub(r'http://www\.w3\.org/2000/svg', '', body):
        sys.exit(f"XƏTA: {fname} hələ də xarici ünvan saxlayır")
    write(fname + '.html', PAGE.format(title=title_of(src), head='', dark=DARK_JS, body=body))

# ---------------- 2) Ölkə xəritələri (rayon məlumatı JSON-dadır) ----------------
COUNTRIES = [  # (səhifə, js, json, ad)
    ('xerite-azerbaycan', 'azerbaijan-regions', 'azerbaijan', 'Azərbaycan'),
    ('xerite-turkiye', 'turkey-regions', 'turkey', 'Türkiyə'),
    ('xerite-rusiya', 'russia-regions', 'russia', 'Rusiya'),
    ('xerite-iran', 'iran-regions', 'iran', 'İran'),
    ('xerite-gurcustan', 'georgia-regions', 'georgia', 'Gürcüstan'),
]
shutil.copy(os.path.join(SITE, 'css', 'geoatlas-port.css'), os.path.join(OUT, 'lib', 'geoatlas-port.css'))

EXTRA_CSS = """<style>
.ga .breadcrumb-bar,.ga .theme-toggle{display:none!important}
.ga{min-height:100vh;padding-bottom:24px}
.ga .country-links{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
.ga .country-links a{display:inline-block;padding:9px 14px;border-radius:12px;font-weight:700;font-size:14px;text-decoration:none;
  color:var(--text);background:var(--panel);border:1px solid var(--line-strong)}
.ga .country-links a.cur{background:#047857;color:#fff;border-color:#047857}
</style>"""

for page, js, jsn, name in COUNTRIES:
    src = read(page + '.html')
    s = src.index('class="ga-back"')
    s = src.index('</div>', s) + len('</div>')
    e = src.index('<script src="js/' + js + '.js"></script>')
    body = src[s:e]
    # saytın reklam xarakterli «Dağlar/Çaylar/İqlim/Testlər» bölməsi tətbiqdə lazım deyil
    body = re.sub(r'<section class="bottom">.*?</section>', '', body, flags=re.S)
    body = body.replace('<style></style>', '')
    # «Digər ölkələr»: yerli xəritələrə keçidlər
    links = ''.join('<a href="%s.html"%s>%s</a>' % (p, ' class="cur"' if p == page else '', n) for p, _, _, n in COUNTRIES)
    body = must_sub(r'<div id="countryListbox"></div>', f'<div id="countryListbox" class="country-links">{links}</div>',
                    body, 'countryListbox')
    # rayon skripti: fetch yerli fayldan
    code = read(f'js/{js}.js')
    code = must_sub(r"fetch\('/data/regions/" + jsn + r"\.json'\)", f"fetch('data/regions/{jsn}.json')", code, 'regions fetch')
    shutil.copy(os.path.join(SITE, 'data', 'regions', jsn + '.json'), os.path.join(OUT, 'data', 'regions', jsn + '.json'))
    html = body + '<script>' + code + '</script>\n</div>'
    head = '<link rel="stylesheet" href="lib/geoatlas-port.css">\n' + EXTRA_CSS
    if re.search(r'https?://', re.sub(r'http://www\.w3\.org/2000/svg', '', html)):
        sys.exit(f"XƏTA: {page} hələ də xarici ünvan saxlayır")
    write(page + '.html', PAGE.format(title=name, head=head, dark=DARK_JS, body=html))
    # qrafik (dark mode) üçün <html> sinfi ilə işləyən .ga bloku
    # (geoatlas-port.css 'html.dark .ga' qaydalarını artıq saxlayır)

# ---------------- 3) Simulyasiyalar (three.js / SVG) ----------------
SIMS = ['simulyasiya-fesiller', 'simulyasiya-gunes-sistemi', 'simulyasiya-tutulma']
for fname in SIMS:
    src = read(fname + '.html')
    src = re.sub(r'\s*<script src="/js/winter\.js" defer></script>', '', src)
    src = re.sub(r'\s*<script src="js/cografiya-ai\.js" defer></script>', '', src)
    src = re.sub(r'\s*<!-- cografiya\.org ortaq menyu[^>]*-->', '', src)
    src = src.replace('https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js', 'lib/three.min.js')
    src = src.replace('https://img.cografiya.org/xerite/img/solar/', 'img/solar/')
    if re.search(r'https?://', re.sub(r'http://www\.w3\.org/2000/svg', '', src)):
        sys.exit(f"XƏTA: {fname} hələ də xarici ünvan saxlayır")
    write(fname + '.html', src)

# ---------------- 4) Planet teksturaları ----------------
solar = os.path.join(SITE, 'img', 'solar')
for f in sorted(os.listdir(solar)):
    if f.lower().endswith('.jpg'):
        shutil.copy(os.path.join(solar, f), os.path.join(OUT, 'img', 'solar', f))

# ---------------- 5) Yoxlama: lib faylları yerindədir? ----------------
need = ['three.min.js', 'topojson-client.min.js', 'land-50m.json', 'geoatlas-port.css']
missing = [n for n in need if not os.path.isfile(os.path.join(OUT, 'lib', n))]
if missing:
    sys.exit('XƏTA: assets/maps/lib/ içində çatışmayan fayllar: ' + ', '.join(missing))
print("Hazırdır →", os.path.normpath(OUT))
