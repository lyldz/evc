#!/usr/bin/env python3
"""Release APK duman testi: emülatörde ekranları gezer, değerleri doğrular, görüntü alır.

Kullanım (cihaz bağlıyken): python3 tools/smoke.py Evc.apk cikti_klasoru
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.lyldz.evc"
apk, out = sys.argv[1], sys.argv[2]


def adb(*args, binary=False):
    result = subprocess.run(["adb", *args], check=True, capture_output=True)
    return result.stdout if binary else result.stdout.decode("utf-8", "replace")


def nodes():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ui.xml")
        if xml.startswith("<?xml"):
            return list(ET.fromstring(xml).iter("node"))
        time.sleep(1)
    raise AssertionError("Arayüz okunamadı")


def find(pattern):
    for node in nodes():
        for key in ("text", "content-desc"):
            if re.search(pattern, node.get(key, "")):
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def swipe(up):
    top, bottom = HEIGHT * 35 // 100, HEIGHT * 70 // 100
    start, end = (bottom, top) if up else (top, bottom)
    adb("shell", "input", "swipe", str(WIDTH // 2), str(start), str(WIDTH // 2), str(end), "400")
    time.sleep(1)


def see(pattern, scroll=True):
    """Metni bulur; gerekirse aşağı, sonra yukarı kaydırır."""
    for direction in [None] + ([True] * 8 + [False] * 12 if scroll else [None] * 5):
        if direction is not None:
            swipe(direction)
        elif not scroll:
            time.sleep(1)
        position = find(pattern)
        if position:
            return position
    shot("hata")
    raise AssertionError(f"Bulunamadı: {pattern}")


def tap(pattern, scroll=True):
    x, y = see(pattern, scroll)
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(1.5)


def tap_first_plate():
    """Bar çiziminde dayamaya en yakın plakaya dokunur (ölçüler Plates.kt ile aynı)."""
    density = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
    see(r"^Bar çizimi")
    for node in nodes():
        if node.get("content-desc", "").startswith("Bar çizimi"):
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
            x = x1 + int((x2 - x1) * 0.22 + 25 * density)
            adb("shell", "input", "tap", str(x), str((y1 + y2) // 2))
            time.sleep(1.5)
            return
    raise AssertionError("Bar çizimi yok")


def top():
    for _ in range(6):
        swipe(False)


def shot(name):
    with open(f"{out}/{name}.png", "wb") as file:
        file.write(adb("exec-out", "screencap", "-p", binary=True))


def type_into(label, value):
    tap(label, scroll=False)
    # Tek tek gönderilir: toplu tuşlar yavaş emülatörde aynı eski metne uygulanıyor.
    for key in ["123", *["67"] * 8]:  # sona git, sil
        adb("shell", "input", "keyevent", key)
        time.sleep(0.3)
    for char in value:
        adb("shell", "input", "text", char)
        time.sleep(0.3)
    time.sleep(1.5)


def launch():
    adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity")
    time.sleep(4)


subprocess.run(["mkdir", "-p", out], check=True)
adb("install", "-r", apk)
WIDTH, HEIGHT = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
adb("logcat", "-c")
try:
    launch()
    see(r"^v\d+\.\d+$", scroll=False)
    see(r"^123 kg$", scroll=False)  # 100 kg × 5 @ RPE 8, Epley, adım 1 kg
    shot("01-1rm")

    tap(r"^Tekrar artır$")
    see(r"^119,\d kg$|^12\d(,\d)? kg$")
    tap(r"^Tekrar azalt$")
    see(r"^%90$")
    shot("02-yuzde-tablosu")
    tap(r"^Geçmişe kaydet$")
    see(r"^100 kg × 5 @ RPE 8$")
    shot("03-hizli-kayit")
    tap(r"^Kaydı sil$")
    tap(r"^Geri al$", scroll=False)
    see(r"^100 kg × 5 @ RPE 8$")

    tap(r"^Geçmiş$", scroll=False)
    see(r"^Squat · e1RM 123 kg", scroll=False)
    tap(r"^\+ Set ekle$", scroll=False)
    see(r"^Yeni set$", scroll=False)
    shot("03b-set-ekle")
    tap(r"^Tamam$", scroll=False)
    tap(r"^Kaydı düzenle$", scroll=False)
    see(r"^Seti düzenle$", scroll=False)
    tap(r"^Tamam$", scroll=False)
    shot("03c-gecmis")
    tap(r"^İstatistik$", scroll=False)
    see(r"^Kişisel rekorlar$", scroll=False)
    shot("03d-istatistik")
    see(r"^Haftalık toplam hacim \(kg\)$")
    shot("03e-hacim")
    tap(r"^1RM & RPE$", scroll=False)

    tap(r"^%90$")  # 123,33 × 0,9 = 111 kg Plaka sekmesine
    see(r"^Toplam: 111 kg$")
    see(r"^Tek Taraf: 1× 25 kg, 1× 20 kg, 1× 0,5 kg$")
    shot("04-plaka")
    tap(r"^\+10$")
    see(r"^Toplam: 121 kg$")
    see(r"^%80 · ")
    shot("05-isinma")
    top()
    tap_first_plate()  # çizimdeki 25 kg
    see(r"^Toplam: 71 kg$")
    see(r"^Her iki tarafa ekle$")
    shot("05b-plaka-cikarildi")
    top()
    tap(r"^Hedef$")
    tap(r"^Tersine$")
    see(r"^Her iki tarafa ekle$")
    shot("06-tersine")
    tap(r"^Hedef$")

    tap(r"^Plaka envanteri$")
    see(r"^Plaka envanteri \(çift\)", scroll=False)
    shot("07-envanter")
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(1.5)

    tap(r"^Salonum$", scroll=False)  # üst çubuk
    see(r"^Birim: kg$")
    shot("08-salonum")
    see(r"^Plaka ağırlığı ekle$")
    shot("09-salonum-plakalar")
    tap(r"^Plaka ağırlığı ekle$")
    type_into(r"^Ağırlık \(kg\)$", "0.25")
    shot("09b-plaka-ekle")
    tap(r"^Tamam$", scroll=False)
    tap(r"^0,25 kg plakasını sil$")
    tap(r"^Geri al$", scroll=False)
    see(r"^0,25 kg$")
    top()
    tap(r"^\+ Yeni kurulum$", scroll=False)
    type_into(r"^Ad$", "Ev")
    tap(r"^Tamam$", scroll=False)
    see(r"^Ev$", scroll=False)
    shot("09c-yeni-kurulum")
    tap(r"^Kurulumu sil$", scroll=False)
    tap(r"^Geri al$", scroll=False)
    tap(r"^Kurulumu sil$", scroll=False)
    tap(r"^Geri$", scroll=False)

    tap(r"^Ayarlar$", scroll=False)
    see(r"^5 tekrar: %")
    shot("10-ayarlar")
    tap(r"^Şimdi kontrol et$")
    see(r"^Güncelsin\.$|^Yeni sürüm var\.$")
    shot("11-guncelleme")
    tap(r"^Geri$", scroll=False)

    tap(r"^lb$", scroll=False)
    see(r"^Toplam: \d+(,\d+)? lb$")
    shot("12-lb")

    # Kalıcılık: süreç öldürülüp yeniden açılınca birim ve kayıt durur.
    time.sleep(2)
    adb("shell", "am", "force-stop", PACKAGE)
    launch()
    see(r"^Ağırlık \(lb\)$", scroll=False)
    tap(r"^kg$", scroll=False)
    see(r"^100 kg × 5 @ RPE 8$")
    shot("13-yeniden-acilis")
    top()
    type_into(r"^Ağırlık \(kg\)$", "142.5")
    see(r"^176 kg$")
    shot("14-klavye")
finally:
    log = adb("logcat", "-d", "-v", "brief")
    with open(f"{out}/logcat.txt", "w", encoding="utf-8") as file:
        file.write(log)

crashes = [line for line in log.splitlines() if "FATAL EXCEPTION" in line]
assert not crashes, "Uygulama çöktü; logcat.txt'ye bak"
print("Duman testi geçti")
