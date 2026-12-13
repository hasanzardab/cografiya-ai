/* Offline TXT axtarış mühərriki: mətni hissələrə bölür və açar sözlərlə qiymətləndirir. */
(function (root) {
  var STOP = {};
  ("nedir necə nece hansi hansı hansılardır haradadir haradadır olan olur olub ilə ile və ve bu o də de da daha " +
    "üçün ucun çox cox bir ən en isə ise ki kimi görə gore haqqında haqqinda mənə mene izah et söylə soylə " +
    "deyin yazın yazin nədir nedir niyə niye nə ne").split(" ").forEach(function (w) {
    STOP[norm(w)] = 1;
  });

  function norm(s) {
    return String(s)
      .replace(/İ/g, "i")
      .toLowerCase()
      .replace(/̇/g, "")
      .replace(/ə/g, "e").replace(/ı/g, "i").replace(/ö/g, "o")
      .replace(/ü/g, "u").replace(/ç/g, "c").replace(/ş/g, "s").replace(/ğ/g, "g")
      .replace(/avrasya/g, "avrasiya");
  }

  function tokens(s) {
    return norm(s).split(/[^a-z0-9]+/).filter(function (t) {
      return t.length >= 3 && !STOP[t];
    });
  }

  function stem(t) {
    return t.length > 5 ? t.slice(0, 5) : t;
  }

  function clean(text) {
    return text
      .replace(/\$\\text\{km\}\^2\$/g, "km²")
      .replace(/\r/g, "");
  }

  function isHeading(line) {
    if (line.charAt(0) === "§") return true;
    var letters = line.replace(/[^A-Za-zƏəİıÖöÜüÇçŞşĞğ]/g, "");
    return letters.length > 2 && line.length < 80 && line === line.toLocaleUpperCase("az");
  }

  /* Bir TXT faylını hissələrə (chunk) böləcək. */
  function chunkFile(text, meta) {
    var lines = clean(text).split("\n");
    var heading = meta.title;
    var chunks = [];
    var buf = [];   // bu hissənin öz abzasları
    var len = 0;
    var carry = null; // əvvəlki hissənin son abzası (kontekst üçün)

    function flush() {
      if (!buf.length) return;
      chunks.push({
        grade: meta.grade,
        title: meta.title,
        source: meta.source,
        heading: heading,
        own: buf.join("\n\n"),
        text: (carry ? carry + "\n\n" : "") + buf.join("\n\n")
      });
      carry = buf[buf.length - 1];
      buf = [];
      len = 0;
    }

    lines.forEach(function (raw) {
      var line = raw.trim();
      if (!line || line === "---") return;
      if (/^\[(Tapşırıq|Şəkil)/.test(line)) return;
      if (isHeading(line)) {
        flush();
        carry = null;
        heading = line;
        return;
      }
      buf.push(line);
      len += line.length;
      if (len >= 600) flush();
    });
    flush();
    return chunks;
  }

  function prepare(chunks) {
    chunks.forEach(function (c) {
      c.toks = tokens(c.text);
      c.htoks = tokens(c.heading + " " + c.title);
    });
    return chunks;
  }

  function hits(toks, st) {
    var n = 0;
    for (var i = 0; i < toks.length; i++) {
      if (toks[i].indexOf(st) === 0) n++;
    }
    return n;
  }

  function search(chunks, query, limit) {
    var qs = tokens(query).map(stem);
    var uniq = qs.filter(function (x, i) { return qs.indexOf(x) === i; });
    if (!uniq.length) return [];

    // sözün nə qədər nadir olduğu (sadə idf)
    var df = {};
    uniq.forEach(function (st) {
      df[st] = chunks.filter(function (c) { return hits(c.toks, st) > 0; }).length;
    });

    var scored = chunks.map(function (c) {
      var score = 0, matched = 0;
      uniq.forEach(function (st) {
        var h = hits(c.toks, st);
        var hh = hits(c.htoks, st);
        if (h || hh) {
          matched++;
          var idf = Math.log(1 + chunks.length / (1 + df[st]));
          score += (Math.min(h, 4) + hh * 3) * idf;
        }
      });
      // bütün sözləri ehtiva edən hissələrə əlavə bal
      if (matched === uniq.length && uniq.length > 1) score *= 1.5;
      return { chunk: c, score: score };
    }).filter(function (r) { return r.score > 0; });

    scored.sort(function (a, b) { return b.score - a.score; });
    return scored.slice(0, limit || 5);
  }

  var api = { norm: norm, tokens: tokens, chunkFile: chunkFile, prepare: prepare, search: search };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  else root.CgSearch = api;
})(typeof window !== "undefined" ? window : this);
