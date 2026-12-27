# UX və texniki keyfiyyət təkmilləşdirmələri

## 1. Onboarding (ilk açılış tanıtımı)
- Yeni `OnboardingScreen.kt` — 4 səhifəli tanıtım (Testlər, Məlumat, Xəritələr, Hədəf)
- `UserState.onboardingDone` bayrağı
- Girişdən sonra bir dəfə göstərilir
- Sazlamalar → Görünüş → «Tanıtımı yenidən göstər»

## 2. Qlobal şrift ölçüsü
- Əvvəl yalnız mövzu oxuma ekranında işləyirdi
- İndi `MainActivity`-də `LocalDensity` ilə bütün tətbiqə tətbiq olunur (0.8×–1.6×)
- Sazlamalardakı slider dərhal hər yerdə effekt verir

## 3. Öyrənmə xatırlatma bildirişləri
- Yeni kanal: «Öyrənmə xatırlatması»
- Hər gün Bakı vaxtı ~19:00
- Mətn səhv dəftərinə və bu günkü aktivliyə görə dəyişir
- Sazlamalar → Bildirişlər → «Öyrənmə xatırlatması» açarı

## 4. Xəritə yükləmə (performans)
- Coil: crossfade + memory/disk cache aktiv
- Böyük JPG-lər daha hamar açılır

## 5. Dark mode flaş
- `values-night/colors.xml` window_background Compose tema rənginə (`#0C1014`) uyğunlaşdırıldı
- Açılışda ağ/qara flaş azalır

## 6. Accessibility
- Onboarding səhifələrində `contentDescription`
- Nav bar-da artıq label-lər contentDescription kimi istifadə olunur

## Dəyişən fayllar
- `data/Models.kt` — onboardingDone
- `AppViewModel.kt` — completeOnboarding / resetOnboarding
- `MainActivity.kt` — qlobal Density
- `ui/AppNav.kt` — onboarding gate
- `ui/screens/OnboardingScreen.kt` — **yeni**
- `ui/screens/SettingsScreen.kt` — study toggle + tanıtım düyməsi
- `notify/NotifPrefs.kt`, `Notifier.kt`, `Workers.kt` — study reminder
- `ui/screens/MapViewerScreen.kt` — Coil cache
- `res/values-night/colors.xml` — flaş düzəlişi
