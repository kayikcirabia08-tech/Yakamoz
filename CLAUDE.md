# Yakamoz - Proje Rehberi

Bu dosya Claude Code'un her oturumun başında okuduğu proje rehberidir. Buradaki kurallar her görevde geçerlidir.

## Proje nedir

Yakamoz, kullanıcıların zamanını planlayıp arkadaşlarıyla birbirini motive ederek ders çalışabildiği bir Android uygulamasıdır. Hedef Google Play Store. Uygulama Türkçe ve İngilizce olacak.

Geliştirici bir üniversite öğrencisi ve projeyi öğrenerek geliştiriyor. Kodun çalışması kadar anlaşılması da önemli.

## İletişim kuralları

- Her zaman Türkçe yanıt ver. Sade, samimi ve anlaşılır bir dil kullan.
- Emoji, gereksiz işaret ve sembol kullanma.
- Her görevin sonunda kısa bir özet yaz: hangi dosyaları değiştirdin, ne yaptın, kullanıcı bunu nasıl test eder.
- Yeni bir kavram (Hilt, Flow, StateFlow, Repository vb.) ilk kez kullanıldığında ne işe yaradığını 2-3 cümleyle ve somut bir örnekle açıkla.

## Kod yazım kuralları

- Yazdığın her kod satırının üstüne veya yanına, o satırın ne yaptığını düz Türkçeyle anlatan bir yorum satırı ekle. Bu kural istisnasız uygulanır, import satırları hariç.
- Kullanıcıya görünen tüm metinler `strings.xml` dosyasında tutulur (Türkçe varsayılan `values/`, İngilizce `values-en/`). Kodun içine doğrudan metin yazma.
- Renkleri, boşlukları ve köşe yuvarlaklıklarını kodun içine sabit yazma, tema sisteminden al.
- Kod isimlendirmeleri (sınıf, fonksiyon, değişken) İngilizce olur, yorumlar Türkçe.

## Çalışma kuralları

- Her seferinde sadece istenen küçük işi yap. İstenmeyen dosyalara ve özelliklere dokunma.
- Yeni bir kütüphane (bağımlılık) eklemeden önce kullanıcıya hangisini, neden eklemek istediğini söyle ve onay al.
- Bağımlılıkları `gradle/libs.versions.toml` (version catalog) üzerinden ekle.
- Değişiklikten sonra projenin derlendiğinden emin ol (Gradle build).
- Git commit atma. Commit'i kullanıcı kendisi atacak.
- Bir şeyden emin değilsen tahmin edip ilerleme, kullanıcıya sor.

## EN ÖNEMLİ KISIT: Tamamen ücretsiz Firebase (Spark planı)

Kullanıcı hiçbir şekilde para ödemek istemiyor. Firebase projesi Spark planında kalacak ve hiçbir zaman Blaze planına geçilmeyecek. Bu yüzden:

- Cloud Functions YOK. Sunucu tarafında kod çalıştırılmayacak.
- Cloud Storage for Firebase YOK. Fotoğraflar sıkıştırılıp Firestore dokümanlarında saklanacak (profil fotoğrafı yaklaşık 256x256, not fotoğrafları en uzun kenar 1280 piksel, doküman başına 1 MB sınırına dikkat).
- Sunucudan başka bir telefona anlık push bildirimi gönderilemez. Bildirimler, uygulama arka planda WorkManager ile periyodik kontrol yapıp yerel bildirim göstererek çözülecek. Etkinlik hatırlatmaları her cihazda yerel alarm olarak kurulacak.
- Puan ve seans doğrulaması sunucu yerine Firestore Security Rules ile yapılacak (request.time kullanılarak).
- Ücretli bir servis, ücretli API veya kart bilgisi gerektiren hiçbir şey önerme veya ekleme.
- Firestore okuma sayısını düşük tut (Spark planında günlük okuma sınırı var). Gereksiz dinleyici (listener) açma, özet verileri hazır dokümanlarda tut.

## Teknoloji yığını

- Kotlin, Jetpack Compose, Material 3
- MVVM ve Clean Architecture
- Hilt (bağımlılık enjeksiyonu)
- Kotlin Coroutines ve Flow
- Navigation Compose
- Jetpack DataStore (tema seçimi ve yerel ayarlar)
- Firebase: Authentication (e-posta/şifre ve Google ile giriş), Cloud Firestore
- WorkManager (arka plan işleri ve gecikmeli bildirimler)
- minSdk 26, paket adı `com.rabis.yakamoz`

## Klasör yapısı

Tek modüllü proje, katmanlar paketlerle ayrılır:

```
com.rabis.yakamoz
  core/
    theme/        Tema sistemi, renk paletleri, tipografi, şekiller
    navigation/   Navigasyon grafiği ve rotalar
    di/           Hilt modülleri
    util/         Ortak yardımcı fonksiyonlar
  domain/
    model/        Uygulamanın saf veri modelleri (Android ve Firebase bilmez)
    repository/   Repository arayüzleri
    usecase/      İş kuralları
  data/
    remote/       Firestore ve Auth ile konuşan sınıflar
    local/        DataStore ve yerel kayıtlar
    repository/   Repository arayüzlerinin gerçek uygulamaları
    mapper/       Firestore verisini domain modellerine çeviren fonksiyonlar
  feature/
    auth/         Giriş ve kayıt
    profile/      Profil, element, unvanlar, ayarlar
    container/    Konteynerlar, görevler, notlar
    focus/        Pomodoro ve odak sesleri
    coach/        AI zaman koçu ve istatistikler
    social/       Arkadaşlar, sohbet, etkinlikler
```

Her feature klasöründe genelde şunlar bulunur: `XScreen.kt` (Compose ekranı), `XViewModel.kt`, `XUiState.kt`.

Kural: `domain` katmanı Firebase veya Android sınıflarını import etmez. ViewModel'ler doğrudan Firebase çağırmaz, repository veya usecase üzerinden çalışır.

## Tema sistemi

Kullanıcı 4 tema arasında seçim yapabilir, seçim DataStore'da saklanır ve anında uygulanır. Temalar dört elemente karşılık gelir:

- Ateş: Cozy Focus. Koyu antrasit arka plan, adaçayı yeşili ana renk, sıcak kehribar vurgu.
- Toprak: Warm Paper. Açık krem/kırık beyaz arka plan, koyu zeytin yeşili ve terracotta vurgular.
- Su: Midnight. Koyu lacivert/siyah arka plan, elektrik indigo ve soft lavanta vurgular.
- Hava: Matcha & Latte. Yumuşak bej ve pastel yeşil, sakin ve minimalist.

Tasarım dili: 16-20dp yuvarlatılmış köşeli bento kartlar, akıcı mikro animasyonlar, sade alt navigasyon çubuğu.

## Ürün kararları (özet)

- Kullanıcı adı (nick) benzersiz değildir. Her kullanıcıya benzersiz ve kısa bir arkadaşlık kodu atanır, arkadaş ekleme bu kodla (ve QR / davet linkiyle) yapılır.
- Her kullanıcının dışarıya kapalı bir kişisel konteyneri vardır (tek üyeli konteyner olarak modellenir). Ayrıca özel (davetle) ve herkese açık konteynerlar vardır.
- Görev ve notlar "bana özel" veya "gruba açık" olabilir. Gizlilik sadece arayüzde değil, Firestore Security Rules ile sağlanır.
- Kullanıcı bir element seçer (Ateş, Su, Toprak, Hava). Element kimliktir, tema görünümdür, ikisi ayrı seçilebilir.
- Puan Pomodoro süresinden ve tamamlanan görevlerden gelir. Toplam puan ve son 30 günlük aktif puan ayrı tutulur. Günlük tavan vardır.
- Seviyeler 5 basamaktır ve her elementin kendi isimleri vardır (Ateş: Kıvılcım, Kor, Alev, Ocak, Yanardağ). Arka planda basamak numarası tutulur.
- Unvanlar davranışla kazanılır, bazıları gizlidir, nadirlik seviyeleri vardır, profilde vitrinde gösterilir.

## Geliştirme fazları

1. Temel: Auth, profil (nick, element, arkadaşlık kodu), tema sistemi, alt navigasyon, kişisel konteyner, görevler, Pomodoro.
2. Zaman takibi: Aktivite günlüğü, isteğe bağlı UsageStats, seri, doğrulanmış puan.
3. Sosyal: Arkadaşlık, ortak konteynerlar, gizlilik geçişi, canlı durum, dürtme.
4. Topluluk: Herkese açık konteynerlar, giriş seviyesi, keşfet, sohbet, raporlama ve engelleme.
5. Koç ve cila: AI koç (önce kural tabanlı), haftalık özet, etkinlikler, odak sesleri, unvanlar, widget, Play Store hazırlığı.

Şu an Faz 1'deyiz.
