# AutoLookMiner (Fabric, Minecraft 26.2)

## Derleme
JDK 25 ve internet gerekir.

    ./gradlew build        # Windows: gradlew.bat build

Çıktı: `build/libs/autolookminer-1.0.0.jar`. Fabric API ile birlikte `mods` klasörüne koy.
Mod Menu isteğe bağlıdır.

## Kullanım
| Tuş | İşlev |
|-----|-------|
| K | Aç / kapat |
| J | Mevcut yönü aktif profile ekle |
| O | Ayar menüsü |

1. Kazacağın yere geç ve F3 aç. `Facing:` satırındaki parantez içi iki sayı `yaw / pitch` değeridir.
2. Her hedefe bakıp J'ye bas veya O > Desen sekmesinde elle gir.
3. Profil: Desen > **Yeni** (ya da **Kopyala**), adı yazıp **Adlandır**.
4. K ile başlat.

Süreler tick (20 tick = 1 sn) veya `2s` biçiminde girilir. Dışa/içe aktarma pano üzerinden
tek profil için çalışır. Ayarlar `config/autolookminer.json` içindedir (örnek: `examples/`).
Dosyayı elle değiştirirken oyunu kapat, yoksa üzerine yazılır.

## Durdurma davranışı
| Olay | Varsayılan |
|------|------------|
| K | Durur, sol tık bırakılır |
| Hasar | Durur |
| WASD / zıplama / eğilme | Durur |
| Fare oynatma (> 2°) | 40 tick bekler, desendeki açıya döner |
| Menü / envanter açık, fare serbest | Duraklar |
| Başlangıçtan > 1 blok kayma | Durur |
| Ölüm, boyut değişimi, sunucudan çıkma | Durur |

Mod her oyun açılışında kapalı başlar. "Menüde duraklat: Hayır" seçilirse süre ve dönüş devam eder,
ancak oyun menü açıkken kazmaz. Alt-Tab sonrası çalışmaya devam edemez (fare yakalanmış olmalı).

## Test listesi
- [ ] yaw 170 → -170 geçişi 20° döner, 360° tur atmaz.
- [ ] K ile kapatınca kazma hemen biter.
- [ ] Envanter açıp kapatınca kaldığı adımdan devam eder.
- [ ] Fare oynatınca bekler; hareket tuşunda durur.
- [ ] Tek sefer modunda son adımdan sonra kapanır.
- [ ] Ping-pong sırası 1-2-3-2-1 şeklindedir.
- [ ] Profil oluştur, dışa aktar, içe aktar; yeniden başlatınca korunur.

## Not
Birçok sunucu otomatik kazma modlarını yasaklar. Kullanmadan önce sunucu kurallarına bak.
