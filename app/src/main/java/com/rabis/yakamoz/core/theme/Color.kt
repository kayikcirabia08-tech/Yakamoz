package com.rabis.yakamoz.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Beş temanın Material renk şemaları.
// "on" ile başlayan renkler, adını taşıyan rengin ÜZERİNDEKİ yazı ve ikon rengidir.
// Örnek: onPrimary, primary renkli bir butonun üzerindeki yazının rengidir.
// Tüm yazı/zemin çiftleri en az 4.5:1 kontrast (WCAG AA) sağlayacak şekilde seçildi:
// - her "on" rengi kendi zemini üzerinde (ör. onPrimary, primary üzerinde)
// - primary, secondary ve tertiary yazı olarak background, surface, surfaceVariant
//   ve tüm surfaceContainer tonları üzerinde (ör. TextButton yazısı, bağlantılar)
// Renk değiştirdikten sonra kontrol: python tools/check_contrast.py
//
// Yüzey tonları zeminden türetilir:
// - koyu temalarda surfaceContainerLowest zeminden biraz koyu, Low'dan Highest'a doğru zeminin tonunda açılır
// - açık temalarda surfaceContainerLowest zeminden açık, Low'dan Highest'a doğru zeminin tonunda koyulaşır

// ATEŞ: koyu kömür zemin, köz kırmızısı ana renk
internal val FireColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF6B57), // köz kırmızısı, ana renk
    onPrimary = Color(0xFF3D0A03), // köz kırmızısı üzerinde beyaz okunmaz (2.8:1), koyu kızıl yazı
    primaryContainer = Color(0xFF7A2318), // koyu köz kutu tonu
    onPrimaryContainer = Color(0xFFFFDAD3), // koyu köz kutu üzerindeki açık yazı
    secondary = Color(0xFFD9C0BA), // kül rengi ikincil renk
    onSecondary = Color(0xFF3A2A27), // kül rengi üzerindeki koyu yazı
    secondaryContainer = Color(0xFF4F3D3A), // ikincil rengin koyu kutu tonu
    onSecondaryContainer = Color(0xFFF5DDD8), // ikincil kutu üzerindeki açık yazı
    tertiary = Color(0xFFD9C38C), // isli altın üçüncül renk
    onTertiary = Color(0xFF372C06), // isli altın üzerindeki koyu yazı
    tertiaryContainer = Color(0xFF504419), // üçüncül rengin koyu kutu tonu
    onTertiaryContainer = Color(0xFFF5E3AE), // üçüncül kutu üzerindeki açık yazı
    error = Color(0xFFFF8FC8), // pembe-magenta hata rengi (köz kırmızısı ana renkle karışmasın diye kırmızı seçilmedi)
    onError = Color(0xFF4A0D33), // hata rengi üzerindeki koyu yazı
    errorContainer = Color(0xFF7A1F55), // koyu magenta hata kutusu
    onErrorContainer = Color(0xFFFFD8EA), // hata kutusu üzerindeki açık yazı
    background = Color(0xFF1A1110), // koyu kömür arka plan
    onBackground = Color(0xFFF2E6E3), // arka plan üzerindeki sıcak beyaz yazı
    surface = Color(0xFF1A1110), // yüzey rengi (arka planla aynı)
    onSurface = Color(0xFFF2E6E3), // yüzey üzerindeki yazı
    surfaceVariant = Color(0xFF3B2F2D), // alternatif yüzey (kırmızı yazı okunsun diye fazla açılmadı)
    onSurfaceVariant = Color(0xFFD6C3BF), // alternatif yüzey üzerindeki ikincil yazı
    inverseSurface = Color(0xFFF2E6E3), // alt bilgi mesajının (snackbar) zemini, koyu temada açık renkli (temanın tersi)
    inverseOnSurface = Color(0xFF382E2C), // alt bilgi mesajının yazısı
    inversePrimary = Color(0xFFA8321F), // alt bilgi mesajındaki eylem butonu ("Geri al") rengi
    surfaceContainerLowest = Color(0xFF140D0C), // zeminden koyu, en alttaki kart zemini
    surfaceContainerLow = Color(0xFF221817), // koyu kart zemini
    surfaceContainer = Color(0xFF271D1C), // standart kart zemini
    surfaceContainerHigh = Color(0xFF322726), // öne çıkan kart zemini
    surfaceContainerHighest = Color(0xFF3A2E2D), // en belirgin kart zemini
    outline = Color(0xFFA28E8A), // çerçeve ve ayraç rengi
    outlineVariant = Color(0xFF4A3B39) // daha silik çerçeve rengi
)

// TOPRAK: kum / kraft kağıdı zemin, koyu kahve ana renk
internal val EarthColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF5C3A21), // koyu kahve, ana renk
    onPrimary = Color(0xFFFFFFFF), // koyu kahve üzerinde beyaz yazı
    primaryContainer = Color(0xFFF3D9C0), // açık kahve kutu tonu
    onPrimaryContainer = Color(0xFF2E1A0B), // açık kutu üzerindeki koyu yazı
    secondary = Color(0xFF56522F), // zeytin-haki ikincil renk (en koyu kraft tonunda okunsun diye koyulaştırıldı)
    onSecondary = Color(0xFFFFFFFF), // haki üzerindeki beyaz yazı
    secondaryContainer = Color(0xFFE6DFB8), // ikincil rengin açık kutu tonu
    onSecondaryContainer = Color(0xFF1F1C07), // ikincil kutu üzerindeki koyu yazı
    tertiary = Color(0xFF42553A), // yosun yeşili üçüncül renk
    onTertiary = Color(0xFFFFFFFF), // yosun yeşili üzerindeki beyaz yazı
    tertiaryContainer = Color(0xFFD3E3C3), // üçüncül rengin açık kutu tonu
    onTertiaryContainer = Color(0xFF122009), // üçüncül kutu üzerindeki koyu yazı
    error = Color(0xFFA21717), // hata rengi (hata mesajları koyu zeminlerde de okunsun diye standart kırmızıdan koyulaştırıldı)
    onError = Color(0xFFFFFFFF), // hata rengi üzerindeki yazı
    errorContainer = Color(0xFFFFDAD6), // hata kutusu
    onErrorContainer = Color(0xFF410002), // hata kutusu üzerindeki yazı
    background = Color(0xFFEADCC8), // kraft kağıdı arka plan
    onBackground = Color(0xFF2B1E14), // arka plan üzerindeki koyu kahve yazı
    surface = Color(0xFFEADCC8), // yüzey rengi (arka planla aynı)
    onSurface = Color(0xFF2B1E14), // yüzey üzerindeki yazı
    surfaceVariant = Color(0xFFDCCAB1), // alternatif yüzey
    onSurfaceVariant = Color(0xFF4E3F31), // alternatif yüzey üzerindeki ikincil yazı
    inverseSurface = Color(0xFF3A2E24), // alt bilgi mesajının (snackbar) zemini, açık temada koyu renkli (temanın tersi)
    inverseOnSurface = Color(0xFFF5EBDD), // alt bilgi mesajının yazısı
    inversePrimary = Color(0xFFE8B98F), // alt bilgi mesajındaki eylem butonu ("Geri al") rengi
    surfaceContainerLowest = Color(0xFFF6EEE2), // zeminden açık, en açık kart zemini
    surfaceContainerLow = Color(0xFFF0E5D5), // açık kart zemini
    surfaceContainer = Color(0xFFE4D5BF), // standart kart zemini
    surfaceContainerHigh = Color(0xFFDDCDB5), // öne çıkan kart zemini
    surfaceContainerHighest = Color(0xFFD6C5AC), // en belirgin kart zemini
    outline = Color(0xFF7F6D5C), // çerçeve ve ayraç rengi
    outlineVariant = Color(0xFFCBB89D) // daha silik çerçeve rengi
)

// SU (Midnight): koyu lacivert zemin, elektrik indigo ana renk
internal val WaterColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFA29CFF), // açık elektrik indigo, koyu zeminde yazı olarak da okunur (en az 5.4:1)
    onPrimary = Color(0xFF1C1666), // açık indigo üzerinde beyaz okunmaz, koyu indigo yazı (6.4:1)
    primaryContainer = Color(0xFF2E2A80), // indigonun koyu kutu tonu
    onPrimaryContainer = Color(0xFFE2DFFF), // koyu indigo kutu üzerindeki açık yazı
    secondary = Color(0xFFA9AED6), // soluk mavi-gri ikincil renk
    onSecondary = Color(0xFF1A1F3D), // ikincil renk üzerindeki koyu yazı
    secondaryContainer = Color(0xFF353B5E), // ikincil rengin koyu kutu tonu
    onSecondaryContainer = Color(0xFFDDE0FA), // ikincil kutu üzerindeki açık yazı
    tertiary = Color(0xFF7FC8E8), // buz mavisi üçüncül renk
    onTertiary = Color(0xFF00293A), // buz mavisi üzerindeki koyu yazı
    tertiaryContainer = Color(0xFF16465C), // üçüncül rengin koyu kutu tonu
    onTertiaryContainer = Color(0xFFCDEBFA), // üçüncül kutu üzerindeki açık yazı
    error = Color(0xFFFFB4AB), // hata rengi
    onError = Color(0xFF690005), // hata rengi üzerindeki yazı
    errorContainer = Color(0xFF93000A), // hata kutusu
    onErrorContainer = Color(0xFFFFDAD6), // hata kutusu üzerindeki yazı
    background = Color(0xFF0B0F1E), // gece laciverti arka plan
    onBackground = Color(0xFFE4E3F5), // arka plan üzerindeki açık yazı
    surface = Color(0xFF0B0F1E), // yüzey rengi (arka planla aynı)
    onSurface = Color(0xFFE4E3F5), // yüzey üzerindeki yazı
    surfaceVariant = Color(0xFF2A3048), // alternatif yüzey
    onSurfaceVariant = Color(0xFFC0C2DA), // alternatif yüzey üzerindeki ikincil yazı
    inverseSurface = Color(0xFFE4E3F5), // alt bilgi mesajının (snackbar) zemini, koyu temada açık renkli (temanın tersi)
    inverseOnSurface = Color(0xFF242838), // alt bilgi mesajının yazısı
    inversePrimary = Color(0xFF4B44C9), // alt bilgi mesajındaki eylem butonu ("Geri al") rengi
    surfaceContainerLowest = Color(0xFF070A15), // en koyu kart zemini
    surfaceContainerLow = Color(0xFF10152A), // koyu kart zemini
    surfaceContainer = Color(0xFF141A2E), // standart kart zemini
    surfaceContainerHigh = Color(0xFF1B2238), // öne çıkan kart zemini
    surfaceContainerHighest = Color(0xFF232A42), // en belirgin kart zemini
    outline = Color(0xFF8A8DA8), // çerçeve ve ayraç rengi
    outlineVariant = Color(0xFF30364F) // daha silik çerçeve rengi
)

// HAVA ALACAKARANLIK (koyu): koyu mor zemin, gün batımı pembesi ana renk
internal val AirDuskColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF8FB1), // gün batımı pembesi, ana renk
    onPrimary = Color(0xFF4A0F28), // pembe üzerinde beyaz okunmaz (2.1:1), koyu bordo yazı
    primaryContainer = Color(0xFF6E2A48), // koyu pembe kutu tonu
    onPrimaryContainer = Color(0xFFFFD9E4), // koyu pembe kutu üzerindeki açık yazı
    secondary = Color(0xFFCDBFE0), // soluk leylak ikincil renk
    onSecondary = Color(0xFF2F2542), // leylak üzerindeki koyu yazı
    secondaryContainer = Color(0xFF463B5C), // ikincil rengin koyu kutu tonu
    onSecondaryContainer = Color(0xFFEADDFF), // ikincil kutu üzerindeki açık yazı
    tertiary = Color(0xFF9FC3F0), // alacakaranlık mavisi üçüncül renk
    onTertiary = Color(0xFF0B2A4A), // mavi üzerindeki koyu yazı
    tertiaryContainer = Color(0xFF2A4466), // üçüncül rengin koyu kutu tonu
    onTertiaryContainer = Color(0xFFD3E4FF), // üçüncül kutu üzerindeki açık yazı
    error = Color(0xFFFFB4AB), // hata rengi
    onError = Color(0xFF690005), // hata rengi üzerindeki yazı
    errorContainer = Color(0xFF93000A), // hata kutusu
    onErrorContainer = Color(0xFFFFDAD6), // hata kutusu üzerindeki yazı
    background = Color(0xFF1D1A2B), // koyu mor arka plan
    onBackground = Color(0xFFECE6F5), // arka plan üzerindeki açık yazı
    surface = Color(0xFF1D1A2B), // yüzey rengi (arka planla aynı)
    onSurface = Color(0xFFECE6F5), // yüzey üzerindeki yazı
    surfaceVariant = Color(0xFF463F5A), // alternatif yüzey
    onSurfaceVariant = Color(0xFFCBC3DA), // alternatif yüzey üzerindeki ikincil yazı
    inverseSurface = Color(0xFFECE6F5), // alt bilgi mesajının (snackbar) zemini, koyu temada açık renkli (temanın tersi)
    inverseOnSurface = Color(0xFF322E40), // alt bilgi mesajının yazısı
    inversePrimary = Color(0xFFA8325F), // alt bilgi mesajındaki eylem butonu ("Geri al") rengi
    surfaceContainerLowest = Color(0xFF161420), // zeminden koyu, en alttaki kart zemini
    surfaceContainerLow = Color(0xFF221F31), // koyu kart zemini
    surfaceContainer = Color(0xFF272336), // standart kart zemini
    surfaceContainerHigh = Color(0xFF312C42), // öne çıkan kart zemini
    surfaceContainerHighest = Color(0xFF3B364E), // en belirgin kart zemini
    outline = Color(0xFF958DA8), // çerçeve ve ayraç rengi
    outlineVariant = Color(0xFF463F5A) // daha silik çerçeve rengi
)

// HAVA GÖKYÜZÜ (açık): soluk gök mavisi zemin, koyu gök mavisi ana renk
internal val AirSkyColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1F5B85), // koyu gök mavisi, ana renk
    onPrimary = Color(0xFFFFFFFF), // koyu mavi üzerinde beyaz yazı
    primaryContainer = Color(0xFFB3D6F2), // açık gök mavisi kutu tonu
    onPrimaryContainer = Color(0xFF062A45), // açık kutu üzerindeki koyu yazı
    secondary = Color(0xFF43586A), // arduvaz mavisi ikincil renk
    onSecondary = Color(0xFFFFFFFF), // arduvaz üzerindeki beyaz yazı
    secondaryContainer = Color(0xFFD2E1EC), // ikincil rengin açık kutu tonu
    onSecondaryContainer = Color(0xFF102230), // ikincil kutu üzerindeki koyu yazı
    tertiary = Color(0xFF2C5F5B), // deniz yeşili üçüncül renk (en koyu mavi yüzeyde okunsun diye koyulaştırıldı)
    onTertiary = Color(0xFFFFFFFF), // deniz yeşili üzerindeki beyaz yazı
    tertiaryContainer = Color(0xFFBFE6E1), // üçüncül rengin açık kutu tonu
    onTertiaryContainer = Color(0xFF06211E), // üçüncül kutu üzerindeki koyu yazı
    error = Color(0xFFAF1818), // hata rengi (hata mesajları koyu zeminlerde de okunsun diye standart kırmızıdan koyulaştırıldı)
    onError = Color(0xFFFFFFFF), // hata rengi üzerindeki yazı
    errorContainer = Color(0xFFFFDAD6), // hata kutusu
    onErrorContainer = Color(0xFF410002), // hata kutusu üzerindeki yazı
    background = Color(0xFFD7E8F4), // soluk gök mavisi arka plan
    onBackground = Color(0xFF10212E), // arka plan üzerindeki koyu yazı
    surface = Color(0xFFD7E8F4), // yüzey rengi (arka planla aynı)
    onSurface = Color(0xFF10212E), // yüzey üzerindeki yazı
    surfaceVariant = Color(0xFFC6D8E5), // alternatif yüzey
    onSurfaceVariant = Color(0xFF3A4955), // alternatif yüzey üzerindeki ikincil yazı
    inverseSurface = Color(0xFF223443), // alt bilgi mesajının (snackbar) zemini, açık temada koyu renkli (temanın tersi)
    inverseOnSurface = Color(0xFFE6F0F8), // alt bilgi mesajının yazısı
    inversePrimary = Color(0xFF9FD0F5), // alt bilgi mesajındaki eylem butonu ("Geri al") rengi
    surfaceContainerLowest = Color(0xFFEEF6FB), // zeminden açık, en açık kart zemini
    surfaceContainerLow = Color(0xFFE2EFF8), // açık kart zemini
    surfaceContainer = Color(0xFFCEE2F0), // standart kart zemini
    surfaceContainerHigh = Color(0xFFC6DCEC), // öne çıkan kart zemini
    surfaceContainerHighest = Color(0xFFBED5E7), // en belirgin kart zemini
    outline = Color(0xFF6C7D8B), // çerçeve ve ayraç rengi
    outlineVariant = Color(0xFFA8BCCC) // daha silik çerçeve rengi
)
