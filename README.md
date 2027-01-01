# Göktürkçe Çeviri (Android)

Türkçe metni **Orhun (Göktürk) damgalarına** çeviren Android uygulaması. Çevrimdışı çalışır, hesap
gerektirmez, reklam yoktur.

Uygulama: **`dev.obrix.gokturk`** · İndir: [son sürüm](https://github.com/Obrix-rgb/gokturkce/releases/latest)

## Özellikler

- **Türkçe → Göktürk** ve **Göktürk → Türkçe** (iki yönlü çevrim). Metinde damga varsa yön kendiliğinden seçilir.
- **Emoji, sayı, noktalama ve başka alfabeler aynen korunur.** `Merhaba dünya! 😀🚀 123` yazdığınızda
  emoji de, sayı da olduğu gibi kalır. Ayrıca tek dokunuşla emoji eklemek için bir emoji şeridi vardır.
- **Kalın/ince ünsüz uyumu:** Göktürk alfabesinde birçok ünsüzün kalın (a ı o u) ve ince (e i ö ü) biçimi
  vardır. Uygulama hecedeki ünlüye bakıp doğru biçimi seçer: `Türk` → 𐱅𐰇𐰼𐰚
- **Yazıt usulü** (isteğe bağlı): yazıtlardaki gibi ünlüleri kısar — `a/e` yalnız kelimenin ilk hecesinde,
  `ı/i` yalnız son hecesinde yazılır.
- **Kelimeleri ⁚ ile ayır** (isteğe bağlı): yazıtlardaki iki nokta ayırıcısı.
- **Okunuş satırı:** çıkan damgaların Latin okunuşu sonucun altında görünür.
- **Tahmin (kuşkulu okumalar):** Orhun yazısında `a/e`, `ı/i`, `o/u`, `ö/ü` ve `g/ğ`, `b/v`, `c/ç`
  aynı damgayla yazıldığı için geri çeviride kimi kelimeler yanlış okunabilir. Uygulama her kelime için
  olası okumaları üretir; Türkçe yazım kuralları ve gömülü sıklık sözlüğüyle (~60 bin kelime) en iyi
  okumayı kendisi seçer. Puanı başabaş kalan kelimeler sonuç kartının altındaki **TAHMİN** bölümünde
  `yordumu → yurdumu` gibi listelenir; doğrusuna dokununca metne uygulanır, geri alınabilir.
  **Tümünü uygula** düğmesi bütün önerileri tek dokunuşla düzeltir.
- **Görselden çeviri:** galeriden fotoğraf seç → görseldeki yazı cihaz üstünde okunur (Google ML Kit,
  Latin alfabesi, çevrimdışı) ve Göktürkçeye çevrilir.
- **Kopyala / Paylaş / Temizle**, yatay-dikey destek, karanlık arayüz.
- **Güncelleme bildirimi:** açılışta GitHub'daki `update.json` denetlenir. Yeni sürüm varsa bildirim +
  pencere gösterilir; **İndir** düğmesi APK'yı **tarayıcıda** indirir, kurulumu siz yaparsınız.
- Başka uygulamadan **metin paylaşma** (ACTION_SEND) ile `Göktürkçe Çeviri` hedefi.

## Harf tablosu

| Latin | Damga | Latin | Damga |
|---|---|---|---|
| a, e | 𐰀 | b | 𐰉 (kalın) / 𐰋 (ince) |
| ı, i | 𐰃 | d | 𐰑 / 𐰓 |
| o, u | 𐰆 | g, ğ | 𐰍 / 𐰏 |
| ö, ü | 𐰇 | k | 𐰴 / 𐰚 |
| ç, c | 𐰲 | l | 𐰞 / 𐰠 |
| m | 𐰢 | n | 𐰣 / 𐰤 |
| p, f | 𐰯 | r | 𐰺 / 𐰼 |
| ş | 𐱁 | s | 𐰽 / 𐰾 |
| z | 𐰔 | t | 𐱃 / 𐱅 |
| ng | 𐰭 | y | 𐰖 / 𐰘 |
| nç | 𐰨 | lt | 𐰡 |

Alfabede karşılığı olmayan harfler en yakın sesle yazılır: c → ç, f → p, h → k, j → y, v → b, q → k,
w → b, x → ks. Aksanlı harfler (â, î, û) sadeleştirilir.

## Beş dakikada kurulum (APK'yı kendiniz derlemek isterseniz)

```bash
# 1) Android SDK + JDK 17+ gerekir (ANDROID_HOME)
# 2) Depoyu çek ve derle
git clone https://github.com/Obrix-rgb/gokturkce.git
cd gokturkce
gradle assembleRelease        # ya da ./gradlew assembleRelease
# 3) Çıktı: app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

İmza anahtarı depoda: `keys/gokturkce.jks` (alias `gokturkce`, şifre `gokturkce2026`). Her sürüm aynı
anahtarla imzalandığı için yeni APK öncekinin **üzerine** kurulur.

> Not: Maven'daki `aapt2` yalnız x86_64'tür. arm64 bir makinede derlerken
> `gradle.properties` içinde `android.aapt2FromMavenOverride=/usr/bin/aapt2` (sistem aapt2'si) gerekir.

## Kaynak düzeni

| Yol | İşi |
|---|---|
| `app/src/main/java/dev/obrix/gokturk/Ceviri.java` | Çevrim motoru: kalın/ince uyumu, yazıt usulü, ters çevrim, emoji koruma |
| `MainActivity.java` | Tek ekranlı arayüz: giriş, sonuç, emoji şeridi, kopyala/paylaş, görsel seçimi |
| `Ocr.java` | ML Kit ile görselden metin okuma |
| `Guncelleme.java` | `update.json` denetimi, bildirim, güncelleme penceresi, tarayıcıda APK indirme |
| `app/src/main/assets/NotoSansOldTurkic.ttf` | Orhun damgaları için gömülü yazı tipi (Noto, OFL 1.1) |
| `tools/ikon.py` | Uygulama simgesini üretir |
| `tools/yayinla.py` | Derle → GitHub Release → `update.json` yaz (tek komut) |
| `tools/TestCeviri.java` | Motorun JVM testi (`javac` + `java`, Android gerekmez) |

## Güncelleme nasıl çalışıyor?

`update.json` (deponun kökünde ve her Release'te):

```json
{
  "kod": 1,
  "surum": "1.0.0",
  "notlar": "- İlk sürüm",
  "boyut": 22462086,
  "adres": "https://github.com/Obrix-rgb/gokturkce/releases/latest/download/Gokturkce-Ceviri.apk"
}
```

Uygulama `kod` alanını kendi `versionCode` değeriyle karşılaştırır; büyükse bildirim ve pencere gösterir.
**İndir** düğmesi tarayıcıyı açar (`APK` uygulama içinde indirilmez/kurulmaz).

## Sınırlar (dürüstçe)

- Bu bir **yazı çevrimi**dir (transliterasyon), dil çevirisi değildir: Türkiye Türkçesi kelimeler
  Orhun damgalarıyla yazılır. Tarihî Eski Türkçe sözlüğü/grameri uygulanmaz.
- Ters yön (Göktürk → Türkçe) **tahminîdir**: Orhun yazısında bazı sesler ayrılmaz (𐰆 = o/u,
  𐰇 = ö/ü, 𐰀 = a/e). Kalın/ince ünsüz biçimi ve `o`'nun yalnız ilk hecede bulunması kuralıyla
  okunuş tahmin edilir.
- Yazıt usulünde ünlüler kısıldığı için ters çevrimde kelime "kısa" okunur (𐰴𐰍𐰣 → *kgn*).
  Tam gidiş-dönüş için yazıt usulünü kapatın.
- Görselden okuma **Latin alfabesi** içindir (Türkçe dâhil); Orhun damgalarını okuyamaz.
- Görsel metin tanıma modeli uygulamaya gömülüdür (~18 MB), internet gerektirmez.

## Lisans

Kod: MIT (`LICENSE`). Yazı tipi: Noto Sans Old Turkic, SIL Open Font License 1.1 (`OFL.txt`).
Görsel metin tanıma: Google ML Kit (kullanımı Google ML Kit Şartları'na tabidir).
