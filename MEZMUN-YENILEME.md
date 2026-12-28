# Məzmun yeniləməsi: hansı fayl hara qoyulur

Aşağıdakı fayllar `main` budağına yükləndikdə tətbiqə yeni APK olmadan gəlir.
Bütün yollar `app/src/main/assets/` qovluğundan başlayır.

| Nə | Yeri | Qeyd |
|---|---|---|
| Testlər | `tests.json` | Şəkil üçün `https://` linki yazın |
| Mövzular | `knowledge.json` | |
| Günün faktları | `facts.json` | |
| Xəritə siyahısı | `maps.json` | Yeni xəritənin `src` sahəsinə `https://` linki yazın |
| Simulyasiyalar | `simulations/ad.html` | Alt qovluqdakı fayllar siyahıda görünmür |
| Yeni oyunlar | `games/yeni/ad.html` | "Yeni oyunlar" bölməsində görünür |
| Mövcud oyunların yenilənməsi | `games/` | Faylın adını dəyişməyin |
| Bayram təbrikləri | `holidays.json` | |

## Şəkilli sual

```json
"figure": { "type": "image", "src": "https://img.cografiya.org/miq1/sual1.png" }
```

Şəkli dəyişəndə yeni fayl adı verin, əks halda telefonda köhnəsi qala bilər.

## Simulyasiya və oyun faylları

- `<title>` etiketi siyahıda ad kimi görünür.
- CSS və JS faylın içində olsun. `games/yeni/` içindən ortaq kitabxanaya yol: `../lib/...`
- `games/yeni/` və `simulations/` qovluğundan silinən fayl, sonradan yüklənibsə, telefondan da silinir. APK-nın içindəki fayl qalır.

## Bayramlar

```json
{
  "01-01": "Yeni iliniz mübarək!",
  "2027-03-10": "Ramazan bayramınız mübarək!"
}
```

`AA-GG` hər il təkrarlanır, `İİİİ-AA-GG` yalnız həmin tarixdə işləyir.

## Yeniləmə nə vaxt baş verir

- Ekranı ən yuxarıda aşağı çəkəndə.
- Arxa fonda təxminən saatda bir dəfə, internet olduqda.

## Diqqət

- `tests.json`, `knowledge.json`, `facts.json`, `maps.json` fayllarından biri xətalıdırsa, yeniləmə alınmır. Push etməzdən əvvəl JSON-u yoxlayın.
- `holidays.json` xətalıdırsa, təbrik bildirişi gəlmir.
- GitHub bir IP-dən saatda 60 sorğuya icazə verir. Ortaq internetdə (məsələn, məktəbdə) oyun və simulyasiya yeniləməsi gecikə bilər.

## Yeni APK tələb edənlər

- `figures/` və `maps/` qovluğuna əlavə edilən yeni şəkillər (əvəzinə link istifadə edin).
- Kotlin kodu, yeni bölmə və dizayn dəyişiklikləri.
