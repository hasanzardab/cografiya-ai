# Coğrafiya AI (Android · Kotlin · Compose · Material 3)

KSQ / BSQ / MİQ və məktəb coğrafiyası üzrə test, məlumat bazası və xəritələr tətbiqi.

## Qovluq strukturu
```
.github/workflows/android-build.yml   unit test + assembleDebug + APK artifact (+ imzalı release)
settings.gradle.kts, build.gradle.kts, gradle.properties
app/build.gradle.kts                  AGP 8.5.2, Kotlin 2.0.20, Compose BOM 2024.09.03, minSdk 26
app/src/main/AndroidManifest.xml, res/
app/src/main/assets/tests.json        8 test, 119 sual (cografiya.org-dan)
app/src/main/assets/knowledge.json    29 mövzu + kateqoriyalar
app/src/main/assets/maps.json         xəritə siyahısı (local = oflayn səhifənin yolu)
app/src/main/assets/maps/             11 OFLAYN xəritə/simulyasiya (HTML) + lib/ (three.js, topojson, dünya konturu), data/regions, img/solar
app/src/main/java/az/cografiya/ai/
  data/    Models.kt, Repository.kt          (JSON modellər, SharedPreferences vəziyyəti)
  logic/   TestEngine, Analytics, AiPrompts, LocalAi, Txt   (təmiz Kotlin, unit test olunur)
  ai/      AiClient (SSE), ChatSession (axın + oflayn ehtiyat)
  ui/      AppNav (4 tab), screens/*, components/* (AskSheet, FigureViewer...)
  AppViewModel.kt, MainActivity.kt
app/src/test/                          unit testlər (məntiq, SSE parser, assets tamlığı)
tools/                                 saytın məlumatını assets/-ə çevirən skriptlər (build_assets.py, build_offline_maps.py)
docs/sample-data/                      JSON format nümunələri (term, table, figure sahələri)
```

## Build
GitHub-a yüklə → **Actions → Android Build** → `CografiyaAI-debug-apk` artefaktı.
Gradle wrapper repoda yoxdur; workflow `gradle/actions/setup-gradle` ilə Gradle 8.9 qurur.
Lokal: Android Studio ilə aç (wrapper avtomatik yaranır) və ya `gradle assembleDebug`.

## AI
`BuildConfig.AI_ENDPOINT` susmaya görə cografiya.org-un `cografiya-ai` Supabase funksiyasıdır (SSE: `{t:"meta"|"d"|"done"|"err"}`).
Dəyişmək üçün: GitHub **Variables → AI_ENDPOINT** və ya `-PAI_ENDPOINT=...`. APK-da heç bir gizli açar yoxdur.
Funksiya IP başına dəqiqədə 12 sual limitlidir; sorğu uğursuz olarsa tətbiq məlumat bazasından **oflayn cavab** verir.

## Oflayn xəritələr
Xəritələr bölməsindəki bütün xəritə və simulyasiyalar APK-nın içindədir və internetsiz açılır:
vulkanlar, faydalı qazıntı, iqtisadi anamorfoz, Azərbaycan / Türkiyə / Rusiya / İran / Gürcüstan inzibati xəritələri,
fəsillər, Günəş sistemi, tutulma. `MapViewerScreen` onları `WebViewAssetLoader` ilə
`https://appassets.androidplatform.net/assets/maps/...` ünvanında (sanal, şəbəkəsiz) açır; Tailwind/CDN/Supabase/AI çat kimi sayt hissələri çıxarılıb.
Saytda xəritə dəyişəndə:
```
python3 tools/build_offline_maps.py /yol/cografiyaorg-main
```
Yeni xəritə əlavə etmək üçün `maps.json`-a `"local": "maps/<fayl>.html"` yazın (skriptdəki siyahıya da əlavə edin). `AssetsTest.offlineMapsAreSelfContained`
yerli faylların olmasını və heç bir `http(s)://` istinadı qalmamasını yoxlayır.

## Məlumatı yeniləmək
```
node tools/export_exams.js && python3 tools/build_assets.py
```
`tools/exams-data.js` və `tools/articles.json` saytdan kopyalanan mənbələrdir. Suallarda `topic` sahəsi açar sözlərlə təxmin edilib (səhv dəftəri və "zəif mövzu" bunun üzərindədir); JSON-da əl ilə düzəldə bilərsən.

## Release imzası
```
keytool -genkeypair -v -keystore release.keystore -alias cografiya -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.keystore      # çıxışı KEYSTORE_BASE64 secret-inə yaz
```
Repo **Secrets**: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Release job `v*` tag-ı və ya əl ilə işə salınanda çıxır (APK + AAB). Keystore-u heç vaxt commit etmə (`.gitignore`-dadır) və itirmə: Play Store yeniləmələri ona bağlıdır.

## Məlum məhdudiyyətlər
- Test suallarında şəkil (`figure`) dəstəyi var, lakin saytın bazasında hələ sxemli sual yoxdur.
- Test nəticələri və səhv dəftəri yalnız cihazda saxlanır (hesab/sinxronizasiya yoxdur).
