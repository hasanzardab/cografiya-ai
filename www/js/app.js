(function () {
  var S = window.CgSearch;
  var CFG = window.CG_CONFIG || {};
  var manifest = [];
  var texts = {};     // path -> xam mətn
  var chunks = [];

  function $(id) { return document.getElementById(id); }
  function esc(s) {
    return String(s).replace(/[&<>"]/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c];
    });
  }

  /* ---------- Naviqasiya ---------- */
  function showTab(name) {
    document.querySelectorAll(".tab").forEach(function (t) { t.classList.remove("active"); });
    document.querySelectorAll(".bottom button").forEach(function (b) {
      b.classList.toggle("active", b.dataset.tab === name);
    });
    $("tab-" + name).classList.add("active");
    window.scrollTo(0, 0);
  }
  document.querySelectorAll(".bottom button").forEach(function (b) {
    b.addEventListener("click", function () { showTab(b.dataset.tab); });
  });
  document.querySelectorAll("[data-go]").forEach(function (b) {
    b.addEventListener("click", function () { showTab(b.dataset.go); });
  });

  function updateNet() {
    var el = $("net");
    el.textContent = navigator.onLine ? "online" : "offline";
    el.classList.toggle("on", navigator.onLine);
  }
  window.addEventListener("online", updateNet);
  window.addEventListener("offline", updateNet);
  updateNet();

  /* ---------- Bazanın yüklənməsi ---------- */
  function load() {
    return fetch("database/index.json").then(function (r) { return r.json(); }).then(function (m) {
      manifest = m.files;
      return Promise.all(manifest.map(function (f) {
        return fetch("database/" + f.path).then(function (r) { return r.text(); }).then(function (t) {
          texts[f.path] = t;
          chunks = chunks.concat(S.chunkFile(t, f));
        });
      }));
    }).then(function () {
      S.prepare(chunks);
      $("stats").textContent = manifest.length + " mövzu · " + chunks.length + " məlumat hissəsi yükləndi";
      renderLibrary();
    }).catch(function (e) {
      $("stats").textContent = "Bazanı yükləmək alınmadı: " + e.message;
    });
  }

  /* ---------- Axtarış ---------- */
  function highlight(text, query) {
    var words = S.tokens(query);
    var html = esc(text);
    if (!words.length) return html;
    // vurğulama: orijinal mətndə normallaşdırılmış söz başlanğıclarını tapır
    var out = "", i = 0, re = /[A-Za-zƏəİıÖöÜüÇçŞşĞğ0-9]+/g, m;
    while ((m = re.exec(text))) {
      out += esc(text.slice(i, m.index));
      var w = S.norm(m[0]);
      var hit = words.some(function (q) {
        var st = q.length > 5 ? q.slice(0, 5) : q;
        return w.indexOf(st) === 0;
      });
      out += hit ? "<mark>" + esc(m[0]) + "</mark>" : esc(m[0]);
      i = m.index + m[0].length;
    }
    return out + esc(text.slice(i));
  }

  function sourceLine(c) {
    return c.grade + " · " + c.title + " · " + c.heading;
  }

  function doSearch(q) {
    var box = $("searchResults");
    q = q.trim();
    if (!q) { box.innerHTML = ""; return; }
    var res = S.search(chunks, q, 6);
    if (!res.length) {
      box.innerHTML = '<div class="empty">Bu sorğu üzrə nəticə tapılmadı. Başqa sözlə yoxla.</div>';
      return;
    }
    box.innerHTML = res.map(function (r) {
      var paras = r.chunk.text.split("\n\n").map(function (p) {
        return "<p>" + highlight(p, q) + "</p>";
      }).join("");
      return '<div class="result"><div class="src">' + esc(sourceLine(r.chunk)) + "</div>" + paras + "</div>";
    }).join("");
  }

  $("searchForm").addEventListener("submit", function (e) {
    e.preventDefault();
    doSearch($("searchInput").value);
  });
  $("homeForm").addEventListener("submit", function (e) {
    e.preventDefault();
    var q = $("homeInput").value;
    $("searchInput").value = q;
    showTab("search");
    doSearch(q);
  });

  /* ---------- AI müəllim ---------- */
  function addMsg(cls, html) {
    var d = document.createElement("div");
    d.className = "msg " + cls;
    d.innerHTML = html;
    $("chat").appendChild(d);
    d.scrollIntoView({ block: "end", behavior: "smooth" });
    return d;
  }

  function uniqueSources(res) {
    var seen = {}, out = [];
    res.forEach(function (r) {
      var s = sourceLine(r.chunk);
      if (!seen[s]) { seen[s] = 1; out.push(s); }
    });
    return out;
  }

  function offlineAnswer(q, res) {
    var best = res.slice(0, 2).map(function (r) { return esc(r.chunk.text); }).join("\n\n");
    return best;
  }

  $("chatForm").addEventListener("submit", function (e) {
    e.preventDefault();
    var q = $("chatInput").value.trim();
    if (!q) return;
    $("chatInput").value = "";
    addMsg("user", esc(q));

    var res = S.search(chunks, q, 4);
    if (!res.length) {
      addMsg("bot", "Bu sualla bağlı məlumat bazamda hələ material yoxdur. Sualı başqa sözlərlə yaz və ya mövzu bazaya əlavə olunsun.");
      return;
    }
    var srcHtml = '<div class="srcs">📖 Mənbə: ' + uniqueSources(res).map(esc).join("<br>📖 ") + "</div>";

    if (CFG.API_URL && navigator.onLine) {
      var wait = addMsg("bot", "Düşünürəm…");
      fetch(CFG.API_URL, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          question: q,
          context: res.map(function (r) { return { source: sourceLine(r.chunk), text: r.chunk.text }; })
        })
      }).then(function (r) { return r.json(); }).then(function (d) {
        wait.innerHTML = esc(d.answer || "Cavab alınmadı.") + srcHtml;
      }).catch(function () {
        wait.innerHTML = offlineAnswer(q, res) + srcHtml +
          '<div class="note">AI-yə qoşulmaq alınmadı, dərslik mətni göstərildi.</div>';
      });
      return;
    }

    var note = CFG.API_URL
      ? "İnternet yoxdur, ona görə dərslik mətni göstərilir."
      : "AI müəllim hələ qoşulmayıb, ona görə dərslikdən tapılan hissə göstərilir.";
    addMsg("bot", offlineAnswer(q, res) + srcHtml + '<div class="note">' + note + "</div>");
  });

  /* ---------- Kitabxana ---------- */
  function renderLibrary() {
    var groups = {};
    manifest.forEach(function (f, i) {
      (groups[f.grade] = groups[f.grade] || []).push({ f: f, i: i });
    });
    $("libraryList").innerHTML = Object.keys(groups).map(function (g) {
      return '<div class="lib-group"><h3>' + esc(g) + "</h3>" + groups[g].map(function (x) {
        return '<button class="book" data-i="' + x.i + '"><b>' + esc(x.f.title) +
          "</b><small>" + esc(x.f.source) + "</small></button>";
      }).join("") + "</div>";
    }).join("");
    document.querySelectorAll(".book").forEach(function (b) {
      b.addEventListener("click", function () { openBook(+b.dataset.i); });
    });
  }

  function openBook(i) {
    var f = manifest[i];
    var cs = chunks.filter(function (c) { return c.title === f.title; });
    var html = '<button class="back" id="backBtn">← Geri</button><h2>' + esc(f.title) + "</h2>";
    var last = "";
    cs.forEach(function (c) {
      if (c.heading !== last) { html += "<h4>" + esc(c.heading) + "</h4>"; last = c.heading; }
      html += c.own.split("\n\n").map(function (p) { return "<p>" + esc(p) + "</p>"; }).join("");
    });
    $("libraryList").classList.add("hidden");
    $("reader").innerHTML = html;
    $("reader").classList.remove("hidden");
    $("backBtn").addEventListener("click", function () {
      $("reader").classList.add("hidden");
      $("libraryList").classList.remove("hidden");
    });
    window.scrollTo(0, 0);
  }

  load();
})();
