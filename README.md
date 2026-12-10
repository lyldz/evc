<p align="center"><img src="assets/evc-logo.svg" width="96" alt="Evc"></p>

# Evc

1RM & RPE hesaplayıcı + barbell plaka hesaplayıcı (Android). Giriş ve üyelik yok.

> Geliştirme sürüyor: hesaplama katmanı hazır, arayüz henüz iskelet halinde.

## Özellikler

- 1RM hesabı: RTS (varsayılan), Epley, Brzycki, Lombardi; RPE ve RIR
- Yüzde tablosu, hedef set ve yuvarlama (1.25 / 2.5 / 5)
- Envantere bağlı plaka dizilimi, tersine mod, ısınma setleri
- kg ve lb için ayrı bar ve plaka kurulumları

## Derleme

```bash
git clone https://github.com/lyldz/evc.git
cd evc
./gradlew :domain:test assembleRelease
```

JDK 17 ve Android SDK 36 gerekir. `EVC_KEYSTORE_PATH`, `EVC_KEYSTORE_PASSWORD` ve
`EVC_KEY_ALIAS` ortam değişkenleri yoksa release APK imzasız çıkar.

## İndirme

`main` dalındaki her güncelleme [Releases](https://github.com/lyldz/evc/releases) sayfasına
`Evc.apk` olarak yüklenir.

## Lisans

[MIT](LICENSE). 1RM formülleri [Liftosaur](https://github.com/astashov/liftosaur) araştırmasına dayanır.
