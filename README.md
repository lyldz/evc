<p align="center">
  <img src="assets/evc-logo.svg" width="96" height="96" alt="Evc Logo" />
</p>

<h1 align="center">Evc</h1>

<p align="center">
  <em>Doruk, en yüksek nokta.</em><br />
  Kuvvet antrenmanı ve powerlifting için çevrimdışı Android <strong>1RM / RPE</strong> ve <strong>Barbell Plaka Hesaplayıcı</strong>.
</p>

## Neden Evc?

Ağır antrenman setleri arasında iki temel hesabı sıfır gecikmeyle ve tek elle çözmek için tasarlandı:

- **1RM & RPE Hesaplayıcı (e1RM):** Ağırlık, tekrar sayısı ve RPE/RIR değerine göre Epley (varsayılan), RTS matrisi, Brzycki veya Lombardi formülleriyle tahmini 1RM hesaplar. Yüzdelik tablosu, hedef set (back-off) hesabı ve ayarlanabilir adımla (kg: 0,5–2,5; varsayılan 1) bara kurulabilen ağırlığa aşağı yuvarlama sunar.
- **Gezinme:** altta sabit menü (Hesapla, Plaka, Geçmiş, İstatistik, Ayarlar), uzun sayfalar yana kaydırılan üst sekmeler; sayılar hem çarkla seçilir hem elle yazılır.
- **Geçmiş:** Squat, Bench, Deadlift ve OHP setlerinin arşivi; tek dokunuşla kaydetme, elle ekleme, düzenleme, silme.
- **İstatistik:** e1RM zaman grafiği, kişisel rekorlar ve haftalık toplam hacim.
- **Görece Güç, Güç Skalası ve Yaş Takibi:** Ayarlardan vücut ağırlığı, doğum yılı ve cinsiyet girilerek her hareketin en iyi e1RM'si vücut ağırlığına oranlanır; 18–29 yaş referanslı, cinsiyete ve yaşa göre kesintisiz hesaplanan tahmini katsayıyla düzeltilmiş oran da gösterilir. Bench, squat, deadlift ve üç hareketin toplamı için cinsiyet ve yaşa göre tahmini güç seviyesi (Başlangıç–Elit) verilir. Bu değerler eğilim karşılaştırması içindir, resmi bir standart değildir.
- **Barbell Plaka Hesaplayıcı:** Hedef ağırlık için bar ve klips ağırlığını düşerek tek tarafa takılacak plakaları IPF/IWF renk kodlu görsel bar üzerinde gösterir. Çizimdeki plakaya dokunarak çıkarma, tersine hesaplama (plakadan ağırlığa) ve ısınma geçişleri (warm-up ramp) destekler.
- **Salonum:** Birden çok adlandırılmış kurulum; bar, klips ve çift sayısıyla plaka envanteri, özel bar ve plaka.
- **Tek Tıkla Köprü:** 1RM tablosundaki herhangi bir yüzdelik veya hedef set ağırlığına dokunulduğunda ağırlığı doğrudan Plaka Hesaplayıcıya aktarır.
- **Spor Salonu Odaklı UX:** çevrimdışı çalışır; yalnız isteğe bağlı güncelleme kontrolü internet kullanır, hesap/giriş zorunluluğu yok, telefonu izleyen açık/koyu tema (koyuda OLED `#121316` / `#F59E0B`), `kg/lb` geçişi ve tek başparmakla kontrol.

## Teknoloji Yığını

- **Dil:** Kotlin
- **Arayüz:** Jetpack Compose & Material 3
- **Mimari:** MVVM (Clean Architecture)
- **Yerel Kayıt:** Jetpack DataStore Preferences
- **Minimum SDK:** Android 8.0 (API 26) — Adaptive Icon ve Android 13+ Material You monokrom simge destekli

## Kurulum ve Derleme

```bash
git clone https://github.com/lyldz/evc.git
cd evc
./gradlew assembleDebug
```

Veya projeyi doğrudan **Android Studio** ile açıp bir cihaza/emülatöre yükleyebilirsin.

### Geliştirme ve Test

```bash
# Birim testleri (domain + uygulama) ve debug derlemesi
./gradlew :domain:test testDebugUnitTest assembleDebug

# Android lint
./gradlew lintDebug
```

Proje yapısı: `:domain` saf Kotlin hesap/veri mantığı ve JUnit testleri, `:app` Jetpack Compose arayüzü, DataStore kalıcılığı ve testleri; `tools/smoke.py` emülatörde uçtan uca duman testidir.

## Yol Haritası (TODO)

- **P0**
  - [ ] Yedekleme / dışa ve içe aktarma (JSON dosyası) — `AppDataCodec` altyapısı hazır
  - [ ] Yeni rekor kırıldığında bildirim / geri bildirim
- **P1**
  - [ ] Dinlenme sayacı (set kaydından sonra seçilebilir süre)
  - [ ] Aylık özet ve tarih aralığı istatistikleri
  - [ ] Antrenman rutini / set şablonları
  - [ ] Hedef set veya yüzde tablosundan doğrudan geçmişe set ekleme
- **P2**
  - [ ] Manuel tema seçimi (Sistem / Açık / Koyu) ve isteğe bağlı OLED siyahı
  - [ ] İngilizce dil desteği (metinlerin kaynak dosyalarına taşınması)
  - [ ] Widget / hızlı ayar karosu

## Lisans

[MIT](LICENSE) lisansı ile dağıtılır.

**APK indir:** [Releases](https://github.com/lyldz/evc/releases) sayfasından `Evc.apk`.
