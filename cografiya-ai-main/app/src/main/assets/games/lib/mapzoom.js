/* Xəritə tapmacaları üçün böyütmə/sürüşdürmə: iki barmaqla yaxınlaşdırma, bir barmaqla sürüşdürmə,
   (+/−/⟲) düymələri, siçan çarxı. Yalnız #mc içindəki SVG-nin viewBox-unu dəyişir, oyun məntiqinə toxunmur. */
(function () {
  function init() {
    var host = document.getElementById('mc');
    var svg = host && host.querySelector('svg');
    if (!svg || svg.__mz) return;
    svg.__mz = 1;
    var vb = svg.viewBox.baseVal;
    var B = { x: vb.x, y: vb.y, w: vb.width, h: vb.height };
    var cur = { x: B.x, y: B.y, w: B.w, h: B.h };
    var MAX = 10;
    svg.style.touchAction = 'none';
    if (getComputedStyle(host).position === 'static') host.style.position = 'relative';

    function apply() { svg.setAttribute('viewBox', cur.x + ' ' + cur.y + ' ' + cur.w + ' ' + cur.h); }
    function clamp() {
      cur.w = Math.min(B.w, Math.max(B.w / MAX, cur.w));
      cur.h = cur.w * B.h / B.w;
      cur.x = Math.min(B.x + B.w - cur.w, Math.max(B.x, cur.x));
      cur.y = Math.min(B.y + B.h - cur.h, Math.max(B.y, cur.y));
    }
    function toSvg(cx, cy) {
      var m = svg.getScreenCTM();
      if (!m) return { x: cur.x + cur.w / 2, y: cur.y + cur.h / 2 };
      var p = svg.createSVGPoint(); p.x = cx; p.y = cy;
      var q = p.matrixTransform(m.inverse());
      return { x: q.x, y: q.y };
    }
    function zoomAt(f, cx, cy) {
      var p = toSvg(cx, cy);
      var nw = Math.min(B.w, Math.max(B.w / MAX, cur.w / f));
      var k = nw / cur.w;
      cur.x = p.x - (p.x - cur.x) * k;
      cur.y = p.y - (p.y - cur.y) * k;
      cur.w = nw; cur.h = nw * B.h / B.w;
      clamp(); apply();
    }
    function zoomCenter(f) {
      var r = svg.getBoundingClientRect();
      zoomAt(f, r.left + r.width / 2, r.top + r.height / 2);
    }
    function panPx(dx, dy) {
      var m = svg.getScreenCTM(); if (!m) return;
      cur.x -= dx / m.a; cur.y -= dy / m.d;
      clamp(); apply();
    }

    var ptrs = {}, n = 0, moved = false, startX = 0, startY = 0, lastDist = 0, suppress = false;
    svg.addEventListener('pointerdown', function (e) {
      ptrs[e.pointerId] = { x: e.clientX, y: e.clientY }; n++;
      if (n === 1) { moved = false; startX = e.clientX; startY = e.clientY; }
      if (n === 2) { var k = Object.keys(ptrs).map(function (i) { return ptrs[i]; }); lastDist = Math.hypot(k[0].x - k[1].x, k[0].y - k[1].y); moved = true; }
    });
    window.addEventListener('pointermove', function (e) {
      var p = ptrs[e.pointerId]; if (!p) return;
      if (n >= 2) {
        p.x = e.clientX; p.y = e.clientY;
        var k = Object.keys(ptrs).map(function (i) { return ptrs[i]; });
        var d = Math.hypot(k[0].x - k[1].x, k[0].y - k[1].y);
        if (lastDist > 0 && d > 0) zoomAt(d / lastDist, (k[0].x + k[1].x) / 2, (k[0].y + k[1].y) / 2);
        lastDist = d;
        return;
      }
      var dx = e.clientX - p.x, dy = e.clientY - p.y;
      if (!moved && Math.hypot(e.clientX - startX, e.clientY - startY) < 8) return;
      moved = true; p.x = e.clientX; p.y = e.clientY;
      if (cur.w < B.w) panPx(dx, dy);
    });
    function up(e) {
      if (!ptrs[e.pointerId]) return;
      delete ptrs[e.pointerId]; n = Math.max(0, n - 1);
      if (moved) { suppress = true; setTimeout(function () { suppress = false; }, 350); }
      if (n === 0) moved = false;
    }
    window.addEventListener('pointerup', up);
    window.addEventListener('pointercancel', up);
    /* Sürüşdürmə/yaxınlaşdırma oyunda "səhv klik" sayılmasın */
    document.addEventListener('click', function (e) {
      if (suppress && host.contains(e.target)) { e.stopPropagation(); e.preventDefault(); }
    }, true);
    svg.addEventListener('wheel', function (e) {
      e.preventDefault(); zoomAt(e.deltaY < 0 ? 1.25 : 0.8, e.clientX, e.clientY);
    }, { passive: false });

    var bar = document.createElement('div');
    bar.style.cssText = 'position:absolute;right:8px;top:8px;display:flex;flex-direction:column;gap:6px;z-index:5';
    [['+', function () { zoomCenter(1.5); }, 'Böyüt'], ['−', function () { zoomCenter(1 / 1.5); }, 'Kiçilt'],
     ['⟲', function () { cur = { x: B.x, y: B.y, w: B.w, h: B.h }; apply(); }, 'Sıfırla']].forEach(function (b) {
      var el = document.createElement('button');
      el.type = 'button'; el.textContent = b[0]; el.setAttribute('aria-label', b[2]);
      el.style.cssText = 'width:36px;height:36px;border-radius:10px;border:1px solid rgba(120,120,120,.35);background:rgba(255,255,255,.92);color:#0f172a;font-size:18px;font-weight:700;line-height:1;cursor:pointer;box-shadow:0 1px 4px rgba(0,0,0,.15)';
      el.addEventListener('click', function (e) { e.stopPropagation(); b[1](); });
      bar.appendChild(el);
    });
    host.appendChild(bar);
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
