# Google Play-ə yükləmə: addım-addım

## 1. Bir dəfəlik hazırlıq

### Release açarı (upload key)
```
keytool -genkeypair -v -keystore release.keystore -alias cografiya -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.keystore
```
- Çıxan uzun mətni GitHub repo **Settings → Secrets and variables → Actions** bölməsində `KEYSTORE_BASE64` adı ilə saxlayın.
- Eyni yerdə əlavə edin: `KEYSTORE_PASSWORD`, `KEY_ALIAS` (yuxarıdakı nümunədə `cografiya`), `KEY_PASSWORD`.
- `release.keystore` faylını **repoya yükləməyin**, iki yerdə ehtiyat nüsxəsini saxlayın.
- Play Console-da **Play App Signing** açıq qalsın: bu açar yalnız "upload key" olur, itərsə Google ilə sıfırlamaq mümkündür.

### Supabase: hesabı silmə funksiyası
Play, hesab yaradılan tətbiqlərdə tətbiqdə hesabı silmə imkanı tələb edir. Tətbiqdə **Profil və sazlamalar → Hesabı sil** düyməsi var; o, `delete-account` funksiyasını çağırır.
```
supabase functions deploy delete-account --project-ref rhdfijmephdocxksfsix
```
(və ya Supabase paneli → Edge Functions → yeni funksiya, `supabase/functions/delete-account/index.ts` məzmunu.)
`auth.users`-ə bağlı cədvəllər varsa, `on delete cascade` olmalıdır (faylın içindəki qeydə baxın).

### Veb səhifələr (cografiya.org)
- Gizlilik siyasəti: tətbiq `https://cografiya.org/gizlilik.html` ünvanını açır. Orada bunlar yazılmalıdır: toplanan məlumat (e-poçt, ad, sinif), Firebase Analytics ilə anonim istifadə statistikası, Supabase ilə saxlama, hesabın silinməsi qaydası, əlaqə e-poçtu.
- Hesabın silinməsi səhifəsi (Play Console-da ayrıca ünvan istəyir): məsələn `https://cografiya.org/hesab-sil.html`. Mətn: "Tətbiqdə Profil və sazlamalar → Hesabı sil seçin. Tətbiqə girişiniz yoxdursa, qeydiyyatlı e-poçtdan <əlaqə e-poçtu> ünvanına yazın, hesab və məlumatlar silinsin."

## 2. Hər buraxılış

1. Kodu repoya yükləyin.
2. **Actions → "Play Release (AAB)" → Run workflow**.
3. İş bitəndə **CografiyaAI-release-aab** artefaktını endirin (içində `app-release.aab`).
4. Play Console → tətbiq → **Test və ya Production → Create new release** → `.aab` faylını yükləyin → Release notes yazın → Review → Rollout.

`versionCode` hər workflow işində avtomatik artır (GITHUB_RUN_NUMBER), əl ilə dəyişmək lazım deyil.

> **Əvvəlki "Android Build" workflow-u** hələ də debug APK və GitHub release yaradır (saytdan birbaşa yükləmə üçün). O versiya `az.cografiya.ai.debug` paketidir və Play-ə yüklənmir.

## 3. Play Console-da doldurulacaq bölmələr

| Bölmə | Nə yazmalı |
|---|---|
| Tətbiq kateqoriyası | Education (Təhsil) |
| Məzmun reytinqi (IARC) | Təhsil tətbiqi, zorakılıq/qumar/cinsi məzmun yoxdur |
| Hədəf auditoriya | Məktəblilər (6–11-ci sinif) daxildirsə 13 yaşdan aşağı yaş qrupu seçildikdə **Families siyasəti** tətbiq olunur: reklam SDK-sı yoxdur, bu əlverişlidir. Yaş qrupunu düşünərək seçin. |
| Reklam | Tətbiqdə reklam **yoxdur** |
| Data safety | aşağıya baxın |
| Hesabın silinməsi | Tətbiqdə var + veb ünvan (yuxarıda) |
| Gizlilik siyasəti | `https://cografiya.org/gizlilik.html` |
| Test hesabı (App access) | Giriş könüllüdür (qonaq rejimi var), yəni "bütün funksiyalar girişsiz əlçatandır" seçilə bilər |
| Bildirişlər | `POST_NOTIFICATIONS` yalnız "Günün faktı" üçün |

### Data safety (tətbiqin hazırkı davranışına görə)
- **Toplanan məlumat:** E-poçt ünvanı, ad (hesab qeydiyyatı, Supabase), **Device or other IDs** (Firebase Analytics-in tətbiq nümunəsi identifikatoru), **App interactions** (Firebase Analytics).
- **Reklam üçün istifadə:** Xeyr (reklam identifikatoru söndürülüb, `AD_ID` icazəsi çıxarılıb).
- **Üçüncü tərəflə paylaşma:** Analitika üçün Google (Firebase) "xidmət təminatçısı" kimi göstərilir.
- **Şifrələmə:** Məlumat HTTPS ilə ötürülür: **Bəli**.
- **Silmə imkanı:** Bəli (tətbiqdə və veb ünvanla).
- Test nəticələri yalnız cihazda saxlanır, serverə göndərilmir.

## 4. Mağaza səhifəsi materialları
- `store-assets/play-icon-512.png`: 512×512 ikon.
- `store-assets/feature-graphic-1024x500.png`: Feature graphic.
- **Ekran görüntüləri:** telefondan ən azı 2 (tövsiyə 4–8) şəkil çəkin: ana səhifə, test, bilik bazası, xəritələr. Ölçü: 320–3840 px, tərəflərin nisbəti 16:9 və ya 9:16.
- Qısa təsvir (≤80 simvol), tam təsvir (≤4000), əlaqə e-poçtu, azərbaycan dili.

## 5. Yeni şəxsi developer hesabları
Şəxsi hesabla yeni tətbiq dərc etməzdən əvvəl Google qapalı sınaq (closed testing) tələb edə bilər (müəyyən sayda test istifadəçisi, ən azı 14 gün). Cari şərti Play Console-da **Dashboard** səhifəsində görürsünüz. Təşkilat hesabında bu tələb olmaya bilər.
