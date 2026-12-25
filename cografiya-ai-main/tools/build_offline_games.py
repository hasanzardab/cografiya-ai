#!/usr/bin/env python3
"""Saytın oyun səhifələrini internetsiz işləyən fayllara çevirir (assets/games/).
İstifadə:  npm i tailwindcss@3.4.17 lucide@0.469.0
           python3 tools/build_offline_games.py /yol/cografiyaorg-main /yol/node_modules
"""
import os, re, shutil, subprocess, sys, tempfile
from quiz_fix import patch_quiz

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'games')
SITE, MODULES = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2])
CONT = ['azerbaycan', 'avropa', 'asiya', 'afrika', 'amerika', 'simali-amerika', 'cenubi-amerika']
PAGES = ['oyun-carx', 'oyun-milyoncu'] + ['oyun-tapmaca-' + c for c in CONT]

def read(p):
    with open(os.path.join(SITE, p), encoding='utf-8') as f:
        return f.read()

def inline_json(m):
    data = read(m.group(1).lstrip('/').split('?')[0]).replace('</', '<\\/')
    return 'Promise.resolve({ok:true,status:200,json:()=>Promise.resolve(' + data + ')})'

os.makedirs(os.path.join(OUT, 'lib'), exist_ok=True)
for page in PAGES:
    src = read(page + '.html')
    body = re.search(r'<main[^>]*>(.*)</main>', src, re.S).group(1)
    # tapmaca-engine.js səhifədəki eyni kodu təkrarlayır və «D is not defined» xətası verir, ona görə atılır
    body = body.replace('<script src="js/tapmaca-engine.js"></script>', '')
    # xarici skript faylları səhifənin içinə köçürülür
    body = re.sub(r'<script src="/?(js/[\w\-]+\.js)"[^>]*></script>',
                  lambda m: '<script>' + read(m.group(1)) + '</script>', body)
    body = re.sub(r"""fetch\(\s*['"](/?data/[^'"]+\.json)['"][^)]*\)""", inline_json, body)
    css = ['lib/games.css', 'lib/style.css'] + (['lib/geoatlas-port.css'] if 'geoatlas-port' in src else [])
    head = ''.join('<link rel="stylesheet" href="%s">' % c for c in css)
    html = ('<!DOCTYPE html><html lang="az"><head><meta charset="UTF-8">'
            '<meta name="viewport" content="width=device-width, initial-scale=1">' + head +
            "<script>if(/dark=1/.test(location.hash))document.documentElement.classList.add('dark')</script>"
            # oyunun daxili «Oyunlar» keçidləri gizlənir: tətbiqin öz «Geri» düyməsi var
            '<style>a[href*="tools.html"],a[href*="oyunlar.html"],.breadcrumb-bar,.ga-back{display:none!important}</style>'
            '<script src="lib/lucide.min.js"></script></head><body class="bg-slate-50">' + body +
            '<script>window.lucide&&lucide.createIcons()</script>' +
            # xəritə tapmacalarında böyütmə/sürüşdürmə (lib/mapzoom.js repoda saxlanılır)
            ('<script src="lib/mapzoom.js"></script>' if 'id="mc"' in body else '') + '</body></html>')
    # ölkə tapmacaları (Azərbaycan rayon oyununun kodu fərqlidir)
    if page.startswith('oyun-tapmaca-') and page != 'oyun-tapmaca-azerbaycan':
        html = patch_quiz(html)
    with open(os.path.join(OUT, page + '.html'), 'w', encoding='utf-8') as f:
        f.write(html)
    print(page, len(html) // 1024, 'KB')

# Sual lövhəsi öz stilləri ilə müstəqil səhifədir: yalnız sayt keçidi və statistika çıxarılır
html = re.sub(r'<a href="tools\.html#oyunlar">[^<]*</a>', '<span></span>', read('oyun-lovhe.html'))
html = html.replace('<script src="js/game-stats.js" defer></script>', '')
html = html.replace('</style>', '''/* Sual pəncərəsi: böyük və vh-dan asılı olmayan ölçü */
#ov{overflow:auto}#ov.on{display:flex}
#card{width:min(900px,100%);min-height:max(260px,70vh);max-height:none;margin:auto;display:flex;flex-direction:column;justify-content:center}
#qt{font-size:clamp(26px,6vw,48px);line-height:1.3}
</style>''')
with open(os.path.join(OUT, 'oyun-lovhe.html'), 'w', encoding='utf-8') as f:
    f.write(html)

shutil.copy(os.path.join(MODULES, 'lucide', 'dist', 'umd', 'lucide.min.js'), os.path.join(OUT, 'lib', 'lucide.min.js'))
for c in ['style.css', 'geoatlas-port.css']:
    shutil.copy(os.path.join(SITE, 'css', c), os.path.join(OUT, 'lib', c))
with tempfile.NamedTemporaryFile('w', suffix='.css', delete=False) as f:
    f.write('@tailwind base;@tailwind components;@tailwind utilities;')
content = ','.join([os.path.join(OUT, p + '.html') for p in PAGES])
cfg = os.path.join(SITE, 'tailwind.config.cjs')
subprocess.run([os.path.join(MODULES, '.bin', 'tailwindcss'), '-c', cfg, '-i', f.name,
                '-o', os.path.join(OUT, 'lib', 'games.css'), '--content', content, '--minify'], check=True)
