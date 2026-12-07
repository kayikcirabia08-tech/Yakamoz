"""
Yakamoz tema renkleri kontrast kontrolü.

Color.kt, ExtendedColors.kt ve ElementColors.kt dosyalarındaki renkleri okur ve tüm yazı/zemin
çiftlerinin WCAG AA ölçütüne (en az 4.5:1) uyup uymadığını kontrol eder.

Kontrol edilen çiftler:
  - Her "on" rengi kendi zemini üzerinde (ör. onPrimary, primary üzerinde)
  - onSurface, tüm surfaceContainer tonları üzerinde
  - onSurfaceVariant (alan etiketleri, ikincil yazılar) background, surface,
    surfaceVariant ve tüm surfaceContainer tonları üzerinde
  - primary, secondary, tertiary ve error yazı olarak background, surface,
    surfaceVariant ve tüm surfaceContainer tonları üzerinde (error: form hata
    mesajları ve hatalı alan çerçeveleri doğrudan zemin üzerine çizilir)
  - Ek renkler (accent, success, warning) kendi "on" renkleri üzerinde
  - Element renkleri (container) kendi onContainer rengi üzerinde
  - Sahnenin doğrudan üstündeki yazılar (selamlama, slogan gibi), koruyucu zeminin
    (SceneTextScrim) "en kötü durumu" üzerinde. En kötü durum: temanın arka plan rengi
    SCENE_SCRIM_ALPHA saydamlığıyla, sahnenin her bir rengi tam parlaklıktayken üzerine
    çizilmiş hali. Bu yazılarda kullanılan renkler: onBackground, onSurfaceVariant,
    primary, secondary, tertiary ve error. Renkler SceneColors.kt dosyasından okunur.

Kullanım (proje kök klasöründen):
  python tools/check_contrast.py

Çıkış kodu: 0 ise tüm çiftler geçti, 1 ise en az bir çift başarısız.
"""

import re
import sys
from pathlib import Path

# WCAG AA ölçütü: normal boyutlu yazı için gereken en düşük kontrast oranı
MIN_RATIO = 4.5

# Bu betiğin bulunduğu klasörden bir üst klasöre çıkarak proje kökünü bul
PROJECT_ROOT = Path(__file__).resolve().parent.parent
# Tema dosyalarının bulunduğu klasör
THEME_DIR = PROJECT_ROOT / "app/src/main/java/com/rabis/yakamoz/core/theme"
# Material renk şemalarının bulunduğu dosya
COLOR_FILE = THEME_DIR / "Color.kt"
# Ek renklerin bulunduğu dosya
EXTENDED_FILE = THEME_DIR / "ExtendedColors.kt"
# Element renklerinin bulunduğu dosya
ELEMENT_FILE = THEME_DIR / "ElementColors.kt"
# Yaşayan sahne renklerinin ve koruyucu zemin saydamlığının bulunduğu dosya
SCENE_FILE = THEME_DIR / "SceneColors.kt"
# Koruyucu zeminin üzerinde yazı olarak kullanılan renkler
SCRIM_TEXT_COLORS = ["onBackground", "onSurfaceVariant", "primary", "secondary", "tertiary", "error"]
# Koruyucu zemin saydamlığını yakalayan düzenli ifade ("const val SCENE_SCRIM_ALPHA = 0.88f")
SCRIM_ALPHA_PATTERN = re.compile(r"SCENE_SCRIM_ALPHA\s*=\s*([0-9.]+)f")

# Yazının üzerine geleceği zemin renkleri (arka plan ve tüm yüzeyler)
GROUNDS = [
    "background",  # ekranın arka planı
    "surface",  # temel yüzey
    "surfaceVariant",  # alternatif yüzey
    "surfaceContainerLowest",  # en düşük kart zemini
    "surfaceContainerLow",  # düşük kart zemini
    "surfaceContainer",  # standart kart zemini
    "surfaceContainerHigh",  # yüksek kart zemini
    "surfaceContainerHighest",  # en yüksek kart zemini
]
# Zemin üzerinde yazı olarak da kullanılan renkler (TextButton, bağlantı, hata mesajı gibi)
TEXT_COLORS = ["primary", "secondary", "tertiary", "error"]
# Alt bilgi mesajının (snackbar) ters zemini (inverseSurface) üzerinde yazı olarak kullanılan renkler
INVERSE_TEXT_COLORS = ["inverseOnSurface", "inversePrimary"]
# Kotlin dosyasında "isim = Color(0xFFRRGGBB)" kalıbını yakalayan düzenli ifade
COLOR_PATTERN = re.compile(r"(\w+)\s*=\s*Color\(0x[0-9A-Fa-f]{2}([0-9A-Fa-f]{6})\)")


def relative_luminance(hex_color: str) -> float:
    # Rengin göreli parlaklığını WCAG formülüne göre hesaplar (0 siyah, 1 beyaz)
    # Kırmızı, yeşil ve mavi değerlerini 0-1 aralığına çevir
    channels = [int(hex_color[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    # Her kanalı ekranın gamma eğrisinden doğrusal ışık değerine çevir
    linear = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in channels]
    # İnsan gözünün yeşile en duyarlı, maviye en az duyarlı olmasına göre ağırlıklı topla
    return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]


def contrast_ratio(color_a: str, color_b: str) -> float:
    # İki renk arasındaki kontrast oranını hesaplar (1:1 ile 21:1 arası)
    # İki rengin parlaklığını bul ve açık olanı başa al
    lighter, darker = sorted([relative_luminance(color_a), relative_luminance(color_b)], reverse=True)
    # WCAG kontrast formülü
    return (lighter + 0.05) / (darker + 0.05)


def on_name(name: str) -> str:
    # Bir rengin "on" karşılığının adını üretir (ör. primary -> onPrimary)
    # İlk harfi büyütüp başına "on" ekle
    return "on" + name[0].upper() + name[1:]


def parse_blocks(source: str, header_pattern: str) -> dict:
    # Kotlin dosyasındaki her tema bloğunu bulup {tema adı: {renk adı: hex}} sözlüğüne çevirir
    # Sonuçların toplanacağı sözlük
    themes = {}
    # Başlık kalıbından kapanan ")" satırına kadar olan her bloğu bul
    for theme_name, body in re.findall(header_pattern + r"\((.*?)\n\)", source, re.S):
        # Bloktaki tüm "isim = Color(...)" satırlarını sözlüğe çevir
        themes[theme_name] = {name: hex_value.upper() for name, hex_value in COLOR_PATTERN.findall(body)}
    # Tema sözlüğünü döndür
    return themes


def build_pairs(colors: dict) -> list:
    # Bir temada kontrol edilecek (yazı, zemin) çiftlerinin listesini oluşturur
    # Aynı çift iki kez eklenmesin diye küme kullan
    pairs = set()
    # Her renk için "on" karşılığı varsa (ör. primary ve onPrimary) çifti ekle
    for name in colors:
        # Bu rengin "on" karşılığının adı
        text_name = on_name(name)
        # Karşılığı dosyada tanımlıysa çifti ekle
        if text_name in colors:
            # "on" rengi yazı, asıl renk zemin
            pairs.add((text_name, name))
    # surfaceContainer tonlarının kendi "on" rengi yok, üzerlerindeki yazı onSurface'tır
    for ground in GROUNDS:
        # Sadece kart zeminlerini ve dosyada tanımlı olanları al
        if ground.startswith("surfaceContainer") and ground in colors and "onSurface" in colors:
            # onSurface yazısı kart zemini üzerinde
            pairs.add(("onSurface", ground))
    # onSurfaceVariant (alan etiketi, ikincil yazı) tüm zeminler üzerinde kullanılır
    for ground in GROUNDS:
        # İki renk de tanımlıysa çifti ekle
        if "onSurfaceVariant" in colors and ground in colors:
            # onSurfaceVariant yazısı zeminin üzerinde
            pairs.add(("onSurfaceVariant", ground))
    # primary, secondary, tertiary ve error renklerinin tüm zeminler üzerinde yazı olarak kullanımı
    for text_name in TEXT_COLORS:
        # Her zemin için çift oluştur
        for ground in GROUNDS:
            # İki renk de tanımlıysa çifti ekle
            if text_name in colors and ground in colors:
                # Renk yazı olarak zeminin üzerinde
                pairs.add((text_name, ground))
    # Alt bilgi mesajı (snackbar): yazı ve eylem butonu ters (inverse) zemin üzerinde
    for text_name in INVERSE_TEXT_COLORS:
        # İki renk de tanımlıysa çifti ekle
        if text_name in colors and "inverseSurface" in colors:
            # Renk yazı olarak ters zeminin üzerinde
            pairs.add((text_name, "inverseSurface"))
    # Çiftleri sıralı liste olarak döndür (çıktı her seferinde aynı sırada olsun)
    return sorted(pairs)


def check_theme(title: str, colors: dict) -> bool:
    # Bir temanın tüm çiftlerini kontrol eder, sonucu yazdırır ve geçip geçmediğini döndürür
    # Kontrol edilecek çiftleri oluştur
    pairs = build_pairs(colors)
    # Her çiftin kontrast oranını hesapla
    results = [(contrast_ratio(colors[text], colors[ground]), text, ground) for text, ground in pairs]
    # Ölçütün altında kalan çiftleri ayır
    failures = [r for r in results if r[0] < MIN_RATIO]
    # En düşük kontrastlı çifti bul
    lowest = min(results)
    # Tema başlığını ve özet sonucu yazdır
    print(f"{title}: {len(results)} çift, en düşük {lowest[0]:.2f}:1 ({lowest[1]} / {lowest[2]}) "
          f"-> {'GEÇTİ' if not failures else 'BAŞARISIZ'}")
    # Başarısız her çifti ayrıntılı yazdır
    for ratio, text, ground in failures:
        # Hangi yazının hangi zemin üzerinde kaç kontrast verdiğini göster
        print(f"    HATA: {text} ({colors[text]}) / {ground} ({colors[ground]}) = {ratio:.2f}:1")
    # Hiç başarısız çift yoksa True döndür
    return not failures


def blend(top_hex: str, bottom_hex: str, top_alpha: float) -> str:
    # Üstteki rengi verilen saydamlıkla alttaki rengin üzerine çizer ve sonucu hex olarak döndürür
    # Ekranlar renkleri gamma kodlu değerler üzerinde karıştırır, burada da öyle yapılır
    channels = [
        # Her kanal: üstün payı + altın payı
        round(top_alpha * int(top_hex[i:i + 2], 16) + (1 - top_alpha) * int(bottom_hex[i:i + 2], 16))
        # Kırmızı, yeşil ve mavi kanalları için
        for i in (0, 2, 4)
    ]
    # Kanalları tekrar hex metnine çevir
    return "".join(f"{c:02X}" for c in channels)


def check_scene(title: str, scheme: dict, scene: dict, scrim_alpha: float) -> bool:
    # Bir temanın sahne üstü yazılarını koruyucu zeminin en kötü durumları üzerinde kontrol eder
    # Sonuçların toplanacağı liste
    results = []
    # Sahnenin her rengi için
    for scene_name, scene_hex in scene.items():
        # Koruyucu zemin bu sahne renginin üzerine çizildiğinde ortaya çıkan zemin
        ground = blend(scheme["background"], scene_hex, scrim_alpha)
        # Koruyucu zemin üzerindeki her yazı rengi için
        for text_name in SCRIM_TEXT_COLORS:
            # Renk temada tanımlıysa kontrol et
            if text_name in scheme:
                # Oran, yazı adı, sahne rengi adı ve oluşan zemin
                results.append((contrast_ratio(scheme[text_name], ground), text_name, scene_name, ground))
    # Ölçütün altında kalanlar
    failures = [r for r in results if r[0] < MIN_RATIO]
    # En düşük kontrastlı çift
    lowest = min(results)
    # Özet sonucu yazdır
    print(f"{title}: {len(results)} çift, en düşük {lowest[0]:.2f}:1 ({lowest[1]} / zemin+{lowest[2]}) "
          f"-> {'GEÇTİ' if not failures else 'BAŞARISIZ'}")
    # Başarısız her çifti ayrıntılı yazdır
    for ratio, text, scene_name, ground in failures:
        # Hangi yazının hangi sahne rengiyle oluşan zeminde kaç kontrast verdiğini göster
        print(f"    HATA: {text} ({scheme[text]}) / zemin+{scene_name} ({ground}) = {ratio:.2f}:1")
    # Hiç başarısız çift yoksa True döndür
    return not failures


def main() -> int:
    # Tüm temaları kontrol eder, hepsi geçerse 0, değilse 1 döndürür
    # Windows konsolunda Türkçe karakterlerin bozulmaması için çıktıyı UTF-8 yap
    sys.stdout.reconfigure(encoding="utf-8")
    # Material renk şemalarını oku ("val FireColorScheme: ColorScheme = darkColorScheme(" gibi)
    schemes = parse_blocks(COLOR_FILE.read_text(encoding="utf-8"),
                           r"val (\w+)ColorScheme: ColorScheme = \w+")
    # Ek renkleri oku ("val FireExtendedColors = YakamozExtendedColors(" gibi)
    extended = parse_blocks(EXTENDED_FILE.read_text(encoding="utf-8"),
                            r"val (\w+)ExtendedColors = YakamozExtendedColors")
    # Element renklerini oku ("val FireElementColors = ElementPalette(" gibi)
    elements = parse_blocks(ELEMENT_FILE.read_text(encoding="utf-8"),
                            r"val (\w+)ElementColors = ElementPalette")
    # Sahne dosyasının içeriği
    scene_source = SCENE_FILE.read_text(encoding="utf-8")
    # Sahne renklerini oku ("val FireSceneColors = ScenePalette(" gibi)
    scenes = parse_blocks(scene_source, r"val (\w+)SceneColors = ScenePalette")
    # Koruyucu zemin saydamlığını oku
    scrim_match = SCRIM_ALPHA_PATTERN.search(scene_source)
    # Dosyalardan hiç tema okunamadıysa dosya yapısı değişmiş demektir
    if not schemes or not extended or not elements or not scenes or not scrim_match:
        # Kullanıcıyı uyar ve hata koduyla çık
        print("HATA: Tema dosyalarında renk bloğu bulunamadı. Dosya yapısı değişmiş olabilir.")
        # Hata kodu
        return 1
    # Bütün temalar geçti mi bilgisini tut
    all_passed = True
    # Material renk şemalarını kontrol et
    print(f"Material renk şemaları ({COLOR_FILE.name})")
    # Her temayı sırayla kontrol et
    for name, colors in schemes.items():
        # Biri bile başarısız olursa genel sonuç başarısız olur
        all_passed &= check_theme(f"  {name}", colors)
    # Ek renkleri kontrol et
    print(f"Ek renkler ({EXTENDED_FILE.name})")
    # Her temanın ek renklerini sırayla kontrol et
    for name, colors in extended.items():
        # Biri bile başarısız olursa genel sonuç başarısız olur
        all_passed &= check_theme(f"  {name}", colors)
    # Element renklerini kontrol et
    print(f"Element renkleri ({ELEMENT_FILE.name})")
    # Her elementin renk çiftini sırayla kontrol et
    for name, colors in elements.items():
        # Biri bile başarısız olursa genel sonuç başarısız olur
        all_passed &= check_theme(f"  {name}", colors)
    # Koruyucu zemin saydamlığı
    scrim_alpha = float(scrim_match.group(1))
    # Sahne üstü yazıları kontrol et
    print(f"Sahne üstü yazılar, koruyucu zemin saydamlığı {scrim_alpha} ({SCENE_FILE.name})")
    # Her temanın sahnesini sırayla kontrol et
    for name, scene in scenes.items():
        # Sahnenin teması Color.kt'de yoksa dosyalar uyumsuz demektir
        if name not in schemes:
            # Hatayı yazdır
            print(f"  HATA: {name}SceneColors için {name}ColorScheme bulunamadı.")
            # Genel sonuç başarısız
            all_passed = False
            # Sonraki temaya geç
            continue
        # Biri bile başarısız olursa genel sonuç başarısız olur
        all_passed &= check_scene(f"  {name}", schemes[name], scene, scrim_alpha)
    # Genel sonucu yazdır
    print("SONUÇ: Tüm çiftler 4.5:1 ölçütünü geçti." if all_passed
          else "SONUÇ: Bazı çiftler 4.5:1 ölçütünün altında, yukarıdaki hataları düzeltin.")
    # Hepsi geçtiyse 0, değilse 1 döndür
    return 0 if all_passed else 1


# Betik doğrudan çalıştırıldığında main fonksiyonunu çalıştır ve çıkış kodunu ilet
if __name__ == "__main__":
    # main'in döndürdüğü değerle programı bitir
    sys.exit(main())
