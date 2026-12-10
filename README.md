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

## Lisans

[MIT](LICENSE) lisansı ile dağıtılır.

**APK indir:** [Releases](https://github.com/lyldz/evc/releases) sayfasından `Evc.apk`.
