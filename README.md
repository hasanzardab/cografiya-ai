# Coğrafiya AI

Offline TXT bilik bazası + (sonradan) Gemini AI müəllim. HTML/CSS/JS + Capacitor.

## Kompüterdə sınamaq
```
npm install
npm start
```
Brauzerdə göstərilən ünvanı aç (adətən http://localhost:3000).
`www/index.html`-i birbaşa iki dəfə klikləməklə açmaq işləməyəcək (brauzer fayl oxumağa icazə vermir), `npm start` lazımdır.

## Yeni mövzu əlavə etmək
1. TXT faylını `www/database/sinifX/` qovluğuna at.
2. `www/database/index.json` faylına bir sətir əlavə et (path, grade, title, source).

## APK
Layihəni GitHub-a yüklə. Actions bölməsində "Build Android APK" işləyəcək,
bitəndən sonra `CografiyaAI-debug-apk` artefaktını yüklə (içində app-debug.apk).

## AI müəllim
`www/js/config.js` içində `API_URL` boşdur. Gemini açarı APK-ya yazılmır, ayrıca backend qurulandan sonra ünvanı bura yazılacaq.
