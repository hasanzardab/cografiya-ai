"""Xəritə tapmacalarının (ölkələr) düzəlişləri. build_offline_games.py saytdan yaradılan hər səhifəyə tətbiq edir.

1. Oyun bitəndə xəritə gizlənir: nəticə ekrandan aşağıda qalırdı, xəritə isə sürüşdürməni
   özünə götürdüyü üçün oyun «donmuş» kimi görünürdü.
2. Xəritənin hündürlüyü məhdudlaşır: cavab düymələri ekrana sığır.
3. Gözləyən taymer ləğv edilir: rejim dəyişəndə sual ötürülmür.
4. Fon (qonşu) ölkələrin «bg» sinfi silinmir.
5. «Yenidən oyna» düyməsi işləyir (start() qlobal deyil, inline onclick onu tapmırdı).
"""

FIXES = [
    ("let mode='click',list,i,score,wrong,lock;",
     "let mode='click',list,i,score,wrong,lock,T;"),
    ("function clr(){document.querySelectorAll('path').forEach(p=>p.removeAttribute('class'))}",
     "function clr(){clearTimeout(T);document.querySelectorAll('#mc path').forEach(p=>p.classList.remove('t','ok','no'))}"),
    ("$('rs').innerHTML='';next()}",
     "$('rs').innerHTML='';$('mc').style.display='';scrollTo(0,0);next()}"),
    ("setTimeout(()=>{i++;next()},ok?700:1400)",
     "T=setTimeout(()=>{i++;next()},ok?700:1400)"),
    ("c.classList.add('ok');setTimeout(()=>{i++;next()},1400)",
     "c.classList.add('ok');T=setTimeout(()=>{i++;next()},1400)"),
    ("function end(){clr();$('q').textContent='';",
     "function end(){clr();$('q').textContent='Oyun bitdi';$('mc').style.display='none';scrollTo(0,0);"),
    (".ga .pri{background:var(--ac);color:#fff;border-color:var(--ac)}",
     ".ga .pri{background:var(--ac);color:#fff;border-color:var(--ac)}\n"
     ".ga .w{padding-top:10px}\n"
     ".ga h1{font-size:19px;margin-bottom:8px}\n"
     ".ga #mc svg{max-height:max(180px,34vh)}\n"
     ".ga #mc.click svg{max-height:max(260px,56vh)}"),
    ("""<button class="pri" onclick="start()">Yenidən oyna</button></div>`}""",
     """<button class="pri" id="again">Yenidən oyna</button></div>`;$('again').onclick=start}"""),
]


def patch_quiz(html):
    for old, new in FIXES:
        n = html.count(old)
        if n != 1:
            raise SystemExit('quiz_fix: kod dəyişib, %d uyğunluq: %s' % (n, old))
        html = html.replace(old, new)
    return html
