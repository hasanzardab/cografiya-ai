# Coğrafiya.org (Android · Kotlin · Compose · Material 3)

KSQ / BSQ / MİQ və məktəb coğrafiyası üzrə test, məlumat bazası və xəritələr tətbiqi.

## Qovluq strukturu
```
.github/workflows/android-build.yml   unit test + assembleDebug + APK artifact (+ imzalı release)
settings.gradle.kts, build.gradle.kts, gradle.properties
app/build.gradle.kts                  AGP 8.10.1, Kotlin 2.0.20, Compose BOM 2024.09.03, minSdk 26, targetSdk 36
app/src/main/AndroidManifest.xml, res/
app/src/main/assets/tests.json        48 test (cografiya.org-dan)
app/src/main/assets/knowledge.json    29 mövzu + kateqoriyalar
app/src/main/assets/maps.json         xəritə siyahısı (src = şəkil xəritəsi, url = cografiya.org keçidi)
app/src/main/assets/maps/             xəritə şəkilləri (JPG), internetsiz açılır
app/src/main/java/az/cografiya/ai/
  data/    Models.kt, Repository.kt          (JSON modellər, SharedPreferences vəziyyəti)
  logic/   TestEngine, Analytics, AiPrompts, LocalAi, Txt   (təmiz Kotlin, unit test olunur)
  ai/      AiClient (SSE), ChatSession (axın + oflayn ehtiyat)
  ui/      AppNav (4 tab), screens/*, components/* (AskSheet, FigureViewer...)
  AppViewModel.kt, MainActivity.kt
app/src/test/                          unit testlər (məntiq, SSE parser, assets tamlığı)
tools/                                 saytın məlumatını assets/-ə çevirən skriptlər (build_assets.py)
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

## Xəritələr
Xəritələr bölməsində yalnız şəkil xəritələri var (`assets/maps/*.jpg`, internetsiz açılır, böyüdülür, Şəkillər qovluğuna yüklənir) və
**cografiya.org/xeriteler** keçidi (interaktiv xəritə və simulyasiyalar saytda). Yeni xəritə əlavə etmək üçün şəkli `assets/maps/` qovluğuna qoyun və `maps.json`-a yazın:
```
{ "id": "...", "title": "...", "description": "...", "tag": "...", "src": "file:///android_asset/maps/<fayl>.jpg", "icon": "map" }
```
`AssetsTest.mapsAreWellFormed` id-lərin təkrarlanmadığını və faylların yerində olduğunu yoxlayır.

## Google (Gmail) ilə giriş
Tətbiq Supabase OAuth + PKCE işlədir: «Google (Gmail) ilə davam et» brauzeri açır, giriş bitəndə `az.cografiya.ai://auth-callback` ünvanı ilə tətbiqə qayıdır.
Bunun işləməsi üçün bir dəfə (Supabase panelində):
1. **Authentication → Providers → Google** aç, Google Cloud Console-da yaratdığın OAuth *Web* client-in Client ID və Secret-ini yaz.
   Google tərəfdə *Authorized redirect URI*: `https://rhdfijmephdocxksfsix.supabase.co/auth/v1/callback`
2. **Authentication → URL Configuration → Redirect URLs** siyahısına əlavə et: `az.cografiya.ai://auth-callback`

## Məlumatı yeniləmək
```
node tools/export_exams.js && python3 tools/add_tests.py   # yalnız yeni testləri əlavə edir
python3 tools/build_assets.py                                  # knowledge.json
```
`tools/exams-data.js` və `tools/articles.json` saytdan kopyalanan mənbələrdir. `add_tests.py` mövcud testlərə toxunmur: saytda dəyişən sualı `tests.json`-da əl ilə düzəlt. Suallarda `topic` sahəsi test üzrə təyin olunub və ya açar sözlərlə təxmin edilib (səhv dəftəri və "zəif mövzu" bunun üzərindədir); JSON-da əl ilə düzəldə bilərsən.

## Google Play-ə yükləmə
Ətraflı: [docs/PLAY_STORE.md](docs/PLAY_STORE.md).
Qısası: repo **Secrets**-ə `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` əlavə edin →
**Actions → Play Release (AAB) → Run workflow** → `CografiyaAI-release-aab` artefaktındakı `.aab` faylını Play Console-a yükləyin.
`targetSdk 36` (Play tələbi), release versiyasında GitHub-dan yeniləmə xəbərdarlığı **söndürülüb** (`BuildConfig.SELF_UPDATE`);
Debug APK (saytdan birbaşa yükləmə) üçün o, açıq qalır. Keystore-u heç vaxt commit etməyin və itirməyin.

## Məlum məhdudiyyətlər
- Variantlar hər cəhddə qarışdırılır; sualın sırası dəyişmir.
- Test nəticələri və səhv dəftəri hesabla daxil olanda sinxronlaşır (`supabase/progress.sql`); qonaq rejimində yalnız cihazda saxlanır.
