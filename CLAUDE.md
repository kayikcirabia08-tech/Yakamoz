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
    scene/        Temaların ekranların arkasında duran yaşayan sahneleri (Canvas)
    room/         İzometrik oda: izometrik dönüşüm, temadan türetilen oda renkleri, oda kabuğu (zemin, duvarlar, pencere), oda eşyaları (`RoomDecor`), tekrar kullanılabilen masa istasyonu (`DeskStation`: masa, masa eşyaları, sandalye), ortak şekil yardımcıları, gün ışığı ve lamba
    avatar/       Element ruhu avatarı: gövde, yüz, aksesuarlar ve dokunma tepkisi
    ui/           Birden fazla özelliğin kullandığı ortak bileşenler (koruyucu zemin, basılma animasyonu, kutlama efekti)
    focus/        Pomodoro'nun arka plan parçaları: ön plan servisi, bildirimler, alarm ve alıcısı, saat okuma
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
    focus/        Pomodoro ekranı, halka, süre ve görev seçimi pencereleri (ileride odak sesleri)
    coach/        AI zaman koçu ve istatistikler
    social/       Arkadaşlar, sohbet, etkinlikler
    home/         Oturum açıldıktan sonraki alt navigasyonlu ana iskelet ve boş sekmelerin ortak bileşeni
    room/         "Odamı düzenle" editörü, özelleştirme metinleri ve yeni kilit açılımı kutlaması
```

Her feature klasöründe genelde şunlar bulunur: `XScreen.kt` (Compose ekranı), `XViewModel.kt`, `XUiState.kt`.

Kural: `domain` katmanı Firebase veya Android sınıflarını import etmez. ViewModel'ler doğrudan Firebase çağırmaz, repository veya usecase üzerinden çalışır.

## Tema sistemi

Kullanıcı 5 tema arasında seçim yapabilir, seçim DataStore'da saklanır ve anında uygulanır. Temalar dört elemente dayanır, Hava elementinin biri koyu biri açık iki teması vardır (`AppTheme`: FIRE, EARTH, WATER, AIR_DUSK, AIR_SKY):

- Ateş (koyu): Koyu kömür arka plan, köz kırmızısı ana renk, kehribar vurgu.
- Toprak (açık): Kum/kraft kağıdı arka plan, koyu kahve ana renk, kiremit/sienna vurgu.
- Su (koyu): Midnight. Koyu lacivert/siyah arka plan, elektrik indigo ana renk, soft lavanta vurgu.
- Hava Alacakaranlık (koyu): Koyu mor arka plan, gün batımı pembesi ana renk, şeftali vurgu.
- Hava Gökyüzü (açık): Soluk gök mavisi arka plan, koyu gök mavisi ana renk, güneş turuncusu vurgu.

Element seçim ekranında bir karta dokunulunca tema hemen o elementin temasına geçer ve profil oluşturulunca öyle kalır: Ateş FIRE, Su WATER, Toprak EARTH. Hava saate bağlıdır: gündüz (sabah, öğleden sonra) AIR_SKY, akşam ve gece AIR_DUSK (`AppTheme.forElement`). Kullanıcı temayı sonra Profil'den değiştirebilir.

Yüzey tonları (surfaceContainer) temanın zemininden türetilir: koyu temalarda en düşük ton zeminden biraz koyu, yukarı doğru zeminin tonunda açılır. Açık temalarda en düşük ton zeminden açık, yukarı doğru koyulaşır. Dinamik renk kullanılmaz, temanın açık/koyu oluşu sabittir. Material'da olmayan vurgu renkleri (accent, success, warning) `YakamozExtendedColors` içinde tutulur.

Tasarım dili: 16-20dp yuvarlatılmış köşeli bento kartlar, akıcı mikro animasyonlar, sade alt navigasyon çubuğu. Tüm ekranlar aynı yatay kenar boşluğunu kullanır (`Spacing.screenHorizontal`, 16dp). Ekranlar sistem çubuklarının yanında ekran çentiğinden de (kamera deliği) uzak durur (`WindowInsets.safeDrawing`). Tıklanabilen kartlar basılınca hafifçe küçülür (`core/ui/PressScale.kt`), tıklanamayan kartlar basılma tepkisi vermez.

Yaşayan sahneler: Her temanın giriş ekranlarının ve ana iskeletin arkasında duran, Canvas ile çizilen hareketli bir sahnesi vardır (`core/scene`, `ThemeScene`). Ateş: yukarı süzülen köz kıvılcımları ve alt kenarda sıcak parıltı. Su: yakamoz ışıkları ve dalgalanan ışık yansımaları. Toprak: süzülen toz zerreleri ve ara sıra düşen yaprak. Hava Alacakaranlık: yanıp sönen yıldızlar, kayan bulutlar, ara sıra kayan yıldız. Hava Gökyüzü: gündüz göğü, geçen bulutlar, güneş ışıltısı. Sahnelerde resim dosyası ve ek kütüphane kullanılmaz. Pil kuralları her sahnede uygulanır: ortak saat saniyede en fazla 30 kez güncellenir (`SceneClock`), uygulama arka plandayken döngü durur, zaman sadece çizim aşamasında okunur, her karede nesne oluşturulmaz (fırça ve şekiller `drawWithCache` içinde, parçacıklar sabit tohumla bir kez üretilir), "Animasyonları kaldır" açıkken sahne hareketsiz kalır ve ara sıra olaylar gösterilmez. Kartlar, alt çubuk ve butonlar opak kalır. Ana iskelet tek bir sahne saati kurar ve `LocalSceneTime` ile paylaşır; arka plandaki sahne, odanın penceresindeki sahne ve avatar bu saati kullanır (`rememberSharedSceneTime`), böylece ekranda kaç hareketli çizim olursa olsun saniyede en fazla 30 güncelleme olur. Oda ve avatar da aynı pil kurallarına uyar.

Açılış ekranı ve logo: Açılış ekranı `core-splashscreen` kütüphanesiyle yapılır (`Theme.Yakamoz.Starting`, `MainActivity` içinde `installSplashScreen`). Açılış ekranı tema diskten okunana kadar, profil için de en fazla 2 saniye ekranda kalır, böylece arada boş (beyaz) kare görünmez. Açılış ekranı uygulama kodundan önce çizildiği için zemini Android 12 ve altında nötr koyu renktir (`splash_neutral`, koyu temaların ortası bir ton); pencerenin zemini de bu renktir. Android 13 ve üstünde her tema seçiminde `setSplashScreenTheme` ile bir sonraki açılışın stili bildirilir (`core/theme/SplashTheme.kt`, `res/values-v33/themes.xml`); bu stillerdeki zemin renkleri `Color.kt` içindeki temaların background renkleriyle aynı tutulmalıdır. Logo vektörle çizilmiş bir yakamoz ışıltısı ve iki dalgadır (`ic_launcher_foreground`, zemini gece denizi `ic_launcher_background`, temalı ikon için `ic_launcher_monochrome`); uygulama ikonu ve açılış ekranı aynı logoyu kullanır, renkleri `res/values/colors.xml` içindeki `logo_*` renkleridir.

İkonlar: Google'ın Material Symbols setinden, Rounded stilinde alınır. İkon kütüphanesi (material-icons-core / extended) eklenmez. Sadece kullanılan ikonlar, Google'ın resmi deposundaki (google/material-design-icons, `symbols/android`) hazır Android XML dosyaları olarak `res/drawable` altına `ic_` önekiyle konur. Boş ve dolu hali olan ikonlarda dolu hal `_filled`, boş hal `_outlined` sonekiyle adlandırılır. İkonlar kafadan çizilmez.

Renk kuralı: Renk değişikliklerinde tüm yazı ve zemin çiftleri WCAG AA 4.5:1 ölçütüyle kontrol edilir. Bu, her "on" renginin kendi zemini üzerinde (ör. onPrimary, primary üzerinde) ve onSurfaceVariant, primary, secondary, tertiary ve error renklerinin yazı olarak background, surface, surfaceVariant ve tüm surfaceContainer tonları üzerinde 4.5:1 kontrast vermesi demektir. onSurfaceVariant bu listededir, çünkü alan etiketleri ve ikincil yazılar kartların üzerinde bu renkle çizilir. error rengi de bu listededir, çünkü form hata mesajları ve hatalı alan çerçeveleri doğrudan zemin üzerine çizilir.

Sahne üstü yazılar: Sahnenin parçacıkları okunabilirlik için soldurulmaz, uygulama canlı ve göz alıcı kalır. Bunun yerine sahnenin doğrudan üstünde duran her yazı (selamlama, slogan, sahne üstündeki bağlantılar gibi) `core/ui/SceneTextScrim` içine konur. Bu yumuşak koruyucu zemin, temanın arka plan renginde ve `SCENE_SCRIM_ALPHA` saydamlığındadır (`core/theme/SceneColors.kt`). onBackground, onSurfaceVariant, primary, secondary, tertiary ve error renkleri, koruyucu zeminin sahnenin her rengi üzerine çizildiği en kötü durumda da 4.5:1 kontrast vermelidir. Opak bir zemini olan ögeler (kartlar, "Yakında" kapsülü, opak zeminli butonlar) koruyucu zemine ihtiyaç duymaz, onlar normal çiftlerle kontrol edilir. Sahne üstüne koruyucu zeminsiz yazı konmaz.

Kontrol betiği: Proje kök klasöründen `python tools/check_contrast.py` komutuyla çalıştırılır (Python 3 gerekir, ek paket gerekmez). Betik `core/theme/Color.kt`, `core/theme/ExtendedColors.kt`, `core/theme/ElementColors.kt` ve `core/theme/SceneColors.kt` dosyalarındaki renkleri okur, her temanın tüm çiftlerini (sahne üstü yazıların koruyucu zemin kontrolü dahil) ve en düşük kontrastı yazdırır. Sahne rengi veya `SCENE_SCRIM_ALPHA` değiştiğinde de çalıştırılmalıdır. Kutlama renkleri (`CelebrationColors.kt`), avatar renkleri (`AvatarColors.kt`) ve oda ışık renkleri (`RoomColors.kt`) süsleme amaçlıdır, üzerinde yazı durmaz, kontrol edilmez. Odanın üstüne yazı konmaz; Kişisel Alanım kartındaki konuşma balonu ve gecikme etiketi kendi opak zeminleriyle kontrol edilmiş çiftleri kullanır. Tüm çiftler geçerse 0, en az bir çift 4.5:1'in altındaysa 1 çıkış koduyla biter ve başarısız çiftleri listeler. Tema dosyalarındaki renk tanımları `isim = Color(0xFFRRGGBB)` biçiminde yazılmalıdır, betik renkleri bu kalıpla bulur.

## Ürün kararları (özet)

- Kullanıcı adı (nick) benzersiz değildir. Her kullanıcıya benzersiz ve kısa bir arkadaşlık kodu atanır, arkadaş ekleme bu kodla (ve QR / davet linkiyle) yapılır.
- Arkadaşlık kodu 6 karakterdir ve karıştırılabilecek karakterleri (0, O, 1, I, L) içermez. Ekranda okunabilirlik için `ABC-DEF` biçiminde gösterilir, Firestore'a tiresiz ve büyük harfle kaydedilir. Arkadaş eklerken kod tireli veya tiresiz, büyük veya küçük harfle yazılabilir, uygulama hepsini kabul eder (aramadan önce tire ve boşluklar silinir, harfler büyütülür).
- Kullanıcının e-posta adresi sadece Firebase Auth'tan okunur. Firestore'a (`users/{uid}` dahil) yazılmaz ve sadece kullanıcının kendi profil ekranında gösterilir. Başka kullanıcıların profillerinde, arkadaş listelerinde veya konteynerlarda hiçbir zaman görünmez.
- Her kullanıcının dışarıya kapalı bir kişisel konteyneri vardır (tek üyeli konteyner olarak modellenir). Ayrıca özel (davetle) ve herkese açık konteynerlar vardır.
- Konteyner şeması: `containers/{id}` (name, type: PERSONAL/PRIVATE/PUBLIC, ownerId, memberIds, capacity, createdAt). capacity konteynerdeki koltuk sayısıdır. Kişisel konteynerin kimliği `personal_{uid}`, capacity'si 1'dir. Kullanıcı Konteynerlar sekmesini ilk açtığında yoksa oluşturulur ve sonra değiştirilemez, silinemez. Ögeler `containers/{id}/items/{id}` altındadır (type: TASK/NOTE, title, content, done, doneAt, dueDate, ownerId, visibility: PRIVATE/GROUP, createdAt, updatedAt). Son tarih saat dilimi kaymasın diye saatsiz `YYYY-MM-DD` metni olarak tutulur. doneAt sunucu saatiyle yazılır ve kurallar bunu `request.time` ile doğrular.
- Kişisel konteynerin adı ekranda her zaman `strings.xml`'deki "Kişisel Alanım / My Space" metniyle gösterilir. Firestore'daki `name` alanı kişisel konteynerde kullanılmaz.
- Görev ve notlar "bana özel" veya "gruba açık" olabilir. Gizlilik sadece arayüzde değil, Firestore Security Rules ile sağlanır. Kurallar filtre olmadığı için öge sorguları her zaman "benim ögelerim" (`ownerId == ben`) ve "başkalarının gruba açık ögeleri" (`visibility == GROUP` ve `ownerId != ben`) diye iki ayrı, örtüşmeyen sorgu olarak kurulur. Kişisel konteynerde ikincisi çalıştırılmaz. "Yaptıklarım" bölümü sadece son 7 günde tamamlananları okur, eski görevler okunmaz. Daha eskiler Arşiv ekranındadır: arşiv sadece açılınca okunur, dinleyici açmaz, sayfa başına en fazla 20 görev bir kez okunur (`get()`), ay ay gruplanır.
- Konteynerlar izometrik bir oda olarak gösterilecek. Oda kodla (Canvas) çizilecek, gerçek 3D kullanılmayacak. Masa etrafında capacity kadar koltuk olacak. Her koltukta o üyenin kendi masası, masa eşyaları ve avatarı durur; boş koltuklarda boş bir masa görünür. Herhangi bir masaya veya avatara dokununca o kişinin masası yakından gösterilir. Oda eşyaları ortak odada görünmez, ortak odanın duvarları konteynere aittir. Masa ve oda çizimi bu yüzden ayrı ve tekrar kullanılabilir bileşenlerdir: masa istasyonu `buildDeskStation` ile bir `DeskAnchor` noktasına çizilir (kişisel odada `DeskAnchor.Personal`), oda eşyaları `buildRoomDecor` ile ayrıca çizilir. O an Pomodoro yapan üyelerin avatarları çalışma halinde görünecek. Masanın ortasında, aynı anda çalışan kişi sayısıyla büyüyen ortak bir ışık olacak. Kişisel konteynerin odası yapıldı (`core/room/IsometricRoom`): iki duvar ve zemin, sağ duvarda pencere (pencereden temanın yaşayan sahnesi görünür), pencerenin önünde masa ve sandalyede kullanıcının avatarı. Oda başlangıçta neredeyse boştur (sadece masa ve sandalye), eşyalar puanla açılır. Renkler temadan türetilir. Gündüz (sabah, öğleden sonra) pencereden ışık girer; akşam ışık turuncuya döner ve lamba yanar; gece oda kararır ve lambanın sıcak ışığı odaya yayılır. Konteyner ekranının üstünde odanın büyük hali, Kişisel Alanım kartında küçük hali durur.
- Avatarlar kullanıcının elementinin küçük ve sevimli bir ruhudur: Ateş için alev, Su için damla, Toprak için filiz, Hava için bulut (`core/avatar/ElementSpirit`). Etrafında hafif bir hale ve dönen minik yakamoz ışıltıları vardır. Boştayken (`AvatarMood.IDLE`) yavaşça nefes alır ve ara sıra göz kırpar; dokununca zıplar ve başının üstünde küçük bir kalp çıkar. Pomodoro odak süresi çalışırken avatar çalışma halindedir (`AvatarMood.FOCUSING`: masaya dönük, kitaba bakan gözler, güçlü hale, masada lamba varsa gündüz de yanar). Mola çalışırken dinlenme halindedir (`AvatarMood.RESTING`: gözler kapalı, hafif sallanma, ara sıra gerinme). Sayaç durmuşken veya duraklatılmışken boştadır. Avatar hali `FocusTimer.avatarMood` ile hesaplanır ve Odak sekmesi, Kişisel Alanım kartı ve konteyner ekranındaki odaların hepsine aynı yerden (`MainScreenViewModel.avatarMood`) gider.
- Pomodoro (`feature/focus`, `core/focus`): Odak sekmesinde üstte oda, altta büyük bir halka vardır. Halka odakta boşalır, molada dolar. Hazır süreler 25/5 ve 50/10, özel süre odak için 5-60, mola için 1-30 dakikadır. 4 odaktan sonra 15 dakikalık uzun mola önerilir. Mola ve sonraki odak kendiliğinden başlamaz, kullanıcı başlatır; molalar atlanabilir. Kişisel konteynerden isteğe bağlı bir görev seçilebilir ("Şu an: görev"), görev listesi önbellekten okunur. Bitir onay sorar. Erken bitirilen odak "tamamlanmadı" sayılır: soru ve kutlama yoktur, döngü ilerlemez, ama gerçekte çalışılan süre rapora yazılır. Süresi dolan odakta elementin kutlaması oynar ve "Çalıştın mı?" sorulur.
- Sayaç saniye saymaz, bitiş anını saklar: çalışırken `endsAt` (duvar saati, açılıştan beri geçen süre ve açılış sayısı), duraklatılınca kalan süre DataStore'a ("focus" dosyası, JSON) yazılır. Kalan süre aynı açılışta `elapsedRealtime` ile, telefon yeniden başlamışsa duvar saatiyle hesaplanır. Bu yüzden arka plan, ekran kapanması ve uygulamanın kapatılması sayacı bozmaz. Kurallar saf Kotlin olarak `domain/usecase/FocusTimerRules` içindedir ve birim testleri vardır. Tüm değişiklikler `FocusRepositoryImpl` içinde bir Mutex ile sırayla yapılır.
- Arka plan: Sayaç çalışırken `specialUse` türünde bir ön plan servisi (`FocusTimerService`) kalan süreyi geri sayan bir bildirim ve Duraklat düğmesi gösterir; bildirimi sistem saniye saniye kendisi günceller. Duraklatılınca servis kapanır, yerine "Devam et" düğmeli normal bir bildirim çıkar. Bitiş anı için AlarmManager kurulur: "Alarmlar ve hatırlatıcılar" izni varsa tam vaktinde, yoksa sıradan alarm (ekran kapalıyken birkaç dakika gecikebilir, kullanıcıya bir kez kapatılabilir bir açıklama gösterilir). Süre bitince titreşim ve bildirim gelir, bildirime dokununca Odak sekmesi açılır. Android 13 ve sonrasında bildirim izni ilk Başlat'ta bir açıklamayla istenir, izin verilmese de sayaç çalışır. Telefon yeniden başlarsa alarm silinir, sayaç uygulama açılınca doğru durumu hesaplar.
- Seans raporları (`FocusSessionReport`: başlangıç, bitiş, planlanan süre, çalışılan süre, görev, tamamlandı mı, çalıştın mı cevabı, Firestore seans kimliği) telefonda DataStore'da tutulur (en fazla 50). Firestore'daki seans bu rapora göre kapatılır.
- Avatar verisi `users/{uid}` içindeki `avatar` haritasında sadece seçenek adlarıyla tutulur: `{tone, eyes, expression, accessory}`. Seçenekler: tone `SOFT/BRIGHT/DEEP/PASTEL`, eyes `ROUND/SPARKLE/HAPPY`, expression `SMILE/GRIN/CALM`, accessory `NONE/LEAF/BOW/STAR/GLASSES/HEADPHONES`. Ton, göz ve ifade baştan açıktır; aksesuarlar puanla açılır. Listeler `domain/model/Avatar.kt` ile `firestore.rules` içindeki `isValidAvatar` arasında birebir aynı tutulmalıdır. Yeni profiller rastgele bir başlangıç avatarıyla oluşturulur (`GenerateStarterAvatarUseCase`), başlangıç avatarında aksesuar yoktur. Avatar alanı olmayan eski profillere hiçbir şey yazılmaz, onlara varsayılan avatar (`Avatar.Default`) gösterilir; alan, özelleştirme editöründe ilk kayıtta yazılır. Uygulama tanımadığı bir seçenek adı okursa o parça için varsayılanı kullanır. Güncelleme kuralı nick, avatar, desk ve room alanlarına izin verir ve her alanı sadece değişiyorsa doğrular, böylece avatarı, masası veya odası olmayan eski profiller nick ve avatar değiştirebilir.
- Seviyeler toplam puana göre belirlenir: 1. seviye 0, 2. seviye 300, 3. seviye 900, 4. seviye 2400, 5. seviye 6000 puan. Eşikler tek yerde tanımlıdır (`domain/model/Level.kt`). 4. seviye (`Level.ELEMENT_CHANGE`) element değiştirme hakkını açar. Seviye adları elemente göre değişir:
  - Ateş: Kıvılcım, Kor, Alev, Ocak, Yanardağ
  - Su: Damla, Pınar, Dere, Irmak, Derya
  - Toprak: Tohum, Filiz, Fidan, Ağaç, Çınar
  - Hava: Esinti, Meltem, Rüzgar, Poyraz, Fırtına
- Kilit açılımları: Her eşyanın kalıcı bir toplam puan eşiği vardır, puan harcanmaz. Toplam puan eşiğe ulaşınca eşya sonsuza kadar açılır. Eşikler (puan: eşya): 30 masa lambası, 40 gözlük, 60 saksı çiçeği, 80 yuvarlak halı, 100 kitap yığını, 150 kulaklık, 160 tablo, 200 çay kupası, 250 sıcak duvar, 350 duvar rafı, 400 yaprak, 450 masa saati, 600 poster, 700 kaktüs, 900 serin duvar, 1000 fiyonk, 1200 mum, 1400 yıldızlı halı, 1600 ay lambası, 2000 küre, 2400 kitaplık, 2500 yıldız, 3000 derin duvar, 3500 köşe bitkisi, 4500 kristal, 6000 Yakamoz ışıkları. Eşikler enumların `cost` alanındadır (`Avatar.kt`, `DeskSetup.kt`, `RoomSetup.kt`, ortak arayüz `Unlockable.kt`) ve `firestore.rules` içindeki eşik tablolarıyla birebir aynı tutulmalıdır.
- Yuvalar: Masa eşyaları (`desk`: lamp, plant, books, mug, clock, deco) kişiyle birlikte her odaya gider. Oda eşyaları (`room`: wall, rug, wallArt, shelf, cornerPlant, lights) sadece kişisel odada görünür. Seçenek adları: lamp `NONE/CLASSIC/MOON`, plant `NONE/POT/CACTUS`, books `NONE/STACK`, mug `NONE/TEA`, clock `NONE/CLOCK`, deco `NONE/CANDLE/GLOBE/CRYSTAL`, wall `THEME/WARM/COOL/DEEP`, rug `NONE/ROUND/STARRY`, wallArt `NONE/PAINTING/POSTER`, shelf `NONE/WALL_SHELF/BOOKCASE`, cornerPlant `NONE/PLANT`, lights `NONE/STRING`. Yuvaların listesi `domain/model/Customization.kt` içindeki `CustomizationSlot` enumundadır.
- Özelleştirme verisi `users/{uid}` içindeki `avatar`, `desk` ve `room` haritalarında sadece seçenek adlarıyla tutulur. Alan yoksa her yuva otomatik olarak açık olan en ucuz eşyasını gösterir (`autoPick`), böylece puan arttıkça oda kendiliğinden dolar. Kayıtlı bir seçim kilitliyse (ör. puan elle düşürüldüyse) o yuva otomatik seçimi, kilitli aksesuar ise NONE gösterir. Bu çözümleme mapper'da aynı dokümandaki `totalPoints` ile yapılır, ek okuma harcanmaz. Güvenlik kuralları eşiği `totalPoints` değerinden büyük olan her seçimi (aksesuarlar dahil) reddeder.
- "Odamı düzenle" ekranı (`feature/room/RoomEditorScreen`): Avatara, masaya veya odaya uzun basınca açılır ve sırasıyla Avatar, Masa veya Oda bölümüyle başlar; Profil'deki "Odamı düzenle" butonu da açar. Üstte odanın canlı önizlemesi, altta üç sekme (Avatar, Masa, Oda) ve her yuva için yatay seçenek kartları vardır. Kilitli seçenekler soluk görünür, kilit ikonu ve eşik puanı taşır; basılınca kaç puanda açılacağı söylenir. Değişiklikler önizlemeye anında yansır, Firestore'a sadece Kaydet ile ve sadece değişen alanlar tek yazmayla yazılır. Kaydetmeden çıkılırsa onay sorulur.
- Profil sekmesinin üstünde büyük avatar, seviye adı ve numarası, ilerleme çubuğu ve bir sonraki seviyeye kalan puan gösterilir.
- Kutlamalar: Ana iskelet (`MainScreenViewModel`) canlı dinlenen profildeki `totalPoints` değişimini izler. Puan artınca önce seviye atlandıysa seviye kutlaması (`feature/profile/LevelUpCelebration`), sonra yeni eşya açıldıysa eşya kutlaması (`feature/room/UnlockCelebration`, `DetectNewUnlocksUseCase`) sırayla gösterilir; eşya kutlamasındaki "Odamı düzenle" butonu editörü açar. İlk okumada ve kullanıcı değişince kutlama yapılmaz. Kutlama kartları `core/ui/celebration/CelebrationCard` kullanır. Test için Firebase konsolunda `totalPoints` elle değiştirilip kutlamalar görülebilir. Profil'deki seviye çubuğu yeni değere yumuşakça kayar.
- Kişisel Alanım kartı: odanın küçük hali, yanında sıradaki görev ("Sıradaki", görev adı, "Son tarih: Bugün"; gecikmişse en eski gecikmiş görev öne çıkar ve gecikme etiketi alır), yapılacak görev yoksa avatarın konuşma balonu ("Bugün ne yapıyoruz?") ve bugünkü ilerleme halkası. Sıradaki görev ve halka, Firestore önbelleğinden okunur, okuma harcanmaz.
- Kullanıcı bir element seçer (Ateş, Su, Toprak, Hava). Element kimliktir, tema görünümdür, ikisi ayrı seçilebilir.
- Element profil oluşturulurken seçilir ve kilitlenir. Kullanıcı 4. seviyeye (2400 puan) ulaştığında elementini sadece bir kez değiştirebilir. `users/{uid}` dokümanındaki `elementChanged` alanı bu hakkın kullanılıp kullanılmadığını tutar, başlangıçta false. Puan sistemi Faz 2'de geleceği için şimdilik element güvenlik kurallarında tamamen değiştirilemez. Tema elementten bağımsızdır, istendiği zaman değişebilir.
- Puan sistemi (Cloud Functions olmadan): Puanı uygulama önerir, `firestore.rules` "bu puan mümkün mü" diye bakar; tek güvenilir saat `request.time`'dır. Her puan iki dokümanı aynı transaction'da değiştirir (seans veya görev + profil) ve kurallar iki tarafı `get`/`getAfter` ile birbirine bağlar. Puan başka hiçbir yolla değişemez (`users` güncellemesi dört yoldan birine uymalı: profil düzenleme, seans başlatma, seans kapatma, görev puanı). Puan yazmaları transaction olduğu için internet yoksa yapılmaz, sıraya alınıp sonra da gönderilmez. Kod: `data/remote/FirestorePointsDataSource`, `PointsRepository`, `domain/usecase/SessionPointsRules`, `CompleteTaskUseCase`, sabitler `domain/model/Points.kt` (`PointLimits`, kurallardaki sabitlerle aynı tutulmalı).
- Odak puanı: 1 dakika = 1 puan. Seans `users/{uid}/sessions/{id}` altında tutulur: `plannedMinutes` (5-60), `startedAt` (sunucu saati), `endedAt` (kapanınca sunucu saati), `points`, `outcome` (`COMPLETED`, `EARLY`, `NOT_WORKED`, `ABANDONED`), `taskId`. Odak başlayınca seans açılır ve profildeki `openSession` bu seansı gösterir (aynı anda tek açık seans). "Evet, çalıştım" tam puan, "Pek sayılmaz" 0, erken bitirilen seans en az 10 dakikaysa çalışılan dakika kadar puan alır. Seans "Çalıştın mı?" cevabı verilince (erken bitirmede hemen) kapanır. Kural puanın planlanan süreyi ve başlangıçtan bu yana sunucu saatine göre geçen süreyi aşmasına izin vermez; kapalı seans değiştirilemez ve silinemez. Seans açılırken internet yoksa sayaç yine çalışır ama ekranda "bu seans puan almayacak" notu çıkar; kapanırken internet yoksa puan verilmez ve söylenir, seans açık kalır ve bir sonraki başlatmada `ABANDONED` ve 0 puanla kapatılır. Odak bitince halkanın üstünde "+25 puan" rozeti belirir.
- Günlük tavanlar: odak 600 puan, görev 50 puan. Sayaçlar profilde tutulur (`pointsDay`, `dayFocusPoints`, `dayTaskPoints`) ve arkadaşlara da görünür (motivasyon fikrine uygun). Gün Türkiye saatine göre döner: Türkiye 2016'dan beri sabit UTC+3 olduğu için kural günü `request.time`'dan hesaplar (`today()`), kullanıcı telefon saatini veya saat dilimini değiştirerek sayacı sıfırlayamaz. Uygulama günü telefonun saatinden tahmin eder, kural reddederse komşu günlerle bir kez daha dener. Tavana takılan seans kalan kadar puan alır.
- Görev puanı: Görev başına 5 puan, ilk tamamlamada ve internet varken tamamlama anında verilir (`doneAt == request.time`). Görevdeki `pointsAwarded` alanı sadece false'tan true'ya dönebilir, bu yüzden tamamla ve geri al döngüsü puan kazandırmaz; geri alınan görevin puanı da geri alınmaz. Profildeki `lastTaskReward` puan veren görevi gösterir. Görev puan alamıyorsa veya internet yoksa görev normal şekilde puansız tamamlanır, puan hakkı yanmaz.
- Seri (streak): Kullanıcının üst üste kaç gün çalıştığını gösterir. Bir gün sayılması için o gün en az bir odak seansından puan kazanılmış olmalıdır, görev puanı seriyi etkilemez. Gün puan sistemindeki gibi Türkiye saatine göredir. Profilde `streakDays` (uzunluk) ve `streakLastDay` (son sayılan gün numarası) alanlarında tutulur ve sadece seans kapatma transaction'ında güncellenir: son gün bugünse değişmez, dünse bir artar, değilse 1'den başlar. Kural (`validStreak`, `isSessionClose` içinde) aynı hesabı `today()` ile yapar, puansız seans seri alanlarına dokunamaz. Ek okuma ve yazma yoktur (profil zaten okunup yazılıyor, ekranda canlı dinlenen profilden gösterilir). Kurallar `domain/usecase/StreakRules` içindedir ve birim testleri vardır, `firestore.rules` ile birebir aynı tutulmalıdır. Ekranda: son gün bugün veya dünse seri sürer; daha eskiyse ara vermiş sayılır, 0 görünür ve suçlamayan, yeniden başlamaya teşvik eden bir mesaj gösterilir. Seri kapsülü (`core/ui/StreakBadge`, elementin simgesi: Ateş alev, Su dalga, Toprak filiz, Hava rüzgar) Profil'deki seviye kartında mesajla birlikte, Kişisel Alanım kartında başlığın yanında durur (hiç seri yoksa kartta gösterilmez, ara verdiyse "Yeniden başla" yazar).
- Seviyeler 5 basamaktır ve her elementin kendi isimleri vardır (eşikler ve adlar yukarıda). Arka planda basamak numarası tutulur.
- Unvanlar davranışla kazanılır, bazıları gizlidir, nadirlik seviyeleri vardır, profilde vitrinde gösterilir.

## Geliştirme fazları

1. Temel: Auth, profil (nick, element, arkadaşlık kodu), tema sistemi, alt navigasyon, kişisel konteyner, görevler, Pomodoro.
2. Zaman takibi: Aktivite günlüğü, isteğe bağlı UsageStats, seri, doğrulanmış puan.
3. Sosyal: Arkadaşlık, ortak konteynerlar, gizlilik geçişi, canlı durum, dürtme.
4. Topluluk: Herkese açık konteynerlar, giriş seviyesi, keşfet, sohbet, raporlama ve engelleme.
5. Koç ve cila: AI koç (önce kural tabanlı), haftalık özet, etkinlikler, odak sesleri, unvanlar, widget, Play Store hazırlığı.

Oda ve avatar sırası: Kişisel oda ve kullanıcının avatarı Pomodoro'dan önce yapıldı. Ardından seviyeler, puanla açılan eşyalar ve "Odamı düzenle" editörü yapıldı. Ardından Pomodoro yapıldı ve avatar çalışma ve dinlenme hallerine bağlandı. Ardından puan sistemi, doğrulanmış seans kaydı ve kutlamalar yapıldı. Çok koltuklu oda (her koltukta üyenin kendi masası) Faz 3'te ortak konteynerlarla birlikte gelir.

Şu an Faz 1'deyiz.

## Açık konular

Henüz çözülmemiş, ileride ele alınacak konular. Bir konu çözülünce bu listeden silinir.

- Su temasında primary ve accent benzerliği: Açık indigo ana renk (`#A29CFF`) ile lavanta vurgu (`#B9A8F5`) birbirine yakın. Ayrışması istenirse accent başka bir tona kaydırılabilir, karar bekliyor.
- Şifre kuralı sadece uygulamada: En az 8 karakter kuralı uygulama içinde kontrol ediliyor, Firebase'in kendi alt sınırı 6 karakter. Sunucu tarafında da zorlamak istenirse Firebase konsolundaki şifre politikası ayarına bakılmalı (ücretsiz planda kullanılabilir olduğu doğrulanmalı).
- Kayıtta e-posta varlığının belli olması: Kayıt ekranında "Bu e-posta adresiyle zaten bir hesap var" mesajı bir adresin kayıtlı olduğunu ele verir. Giriş ve şifre sıfırlama ekranlarında bu bilgi gizleniyor, kayıtta pratik bir çözümü yok. Bilinçli olarak kabul edildi.
- Element değiştirme hakkını Faz 2'de aç: Şu an güvenlik kurallarında element tamamen değiştirilemez. Faz 2'de puan sistemi gelince `firestore.rules` içindeki `users` güncelleme kuralına şu izin eklenmeli: kullanıcının seviyesi 4 veya üstüyse (`Level.FOUR`, `totalPoints` 2400 veya üstü) ve `elementChanged` false ise element bir kez değişebilir ve aynı yazmada `elementChanged` true yapılmalı. Seviye puandan hesaplandığı için kural doğrudan `totalPoints >= 2400` kontrolü yapabilir. Uygulamada da profil ekranına element değiştirme seçeneği eklenmeli.
- Release imzasının SHA-1 değeri: Google ile giriş, Firebase'e kayıtlı imza parmak izleriyle çalışır. Şu an sadece debug imzasının SHA-1 değeri ekli. Play Store'a çıkarken Play Console > Uygulama bütünlüğü > Uygulama imzalama sayfasındaki "Uygulama imzalama anahtarı" SHA-1 (ve SHA-256) değeri Firebase konsolundaki Android uygulamasına eklenmeli. Play'e yüklemeden önce release APK ile test edilecekse yükleme anahtarının SHA-1 değeri de eklenmeli. Ekledikten sonra `google-services.json` yeniden indirilip `app/` klasörüne konmalı. Eklenmezse yayındaki uygulamada Google ile giriş çalışmaz.
- Google butonunda resmi logo: "Google ile devam et" butonu şimdilik sadece yazı (`feature/auth/GoogleSignIn.kt` içindeki `GoogleSignInSection`). Google'ın marka kurallarına göre butonda resmi "G" logosu kullanılmalı. Logo, Google'ın marka sayfasından (Sign in with Google Branding Guidelines) indirilen resmi SVG'den Android Studio'nun Vector Asset aracıyla `res/drawable` altına vektör olarak eklenmeli ve butonun soluna konmalı. Logo kafadan çizilmemeli. Play Store'a çıkmadan önce yapılmalı.
- Google girişinin release sürümünde test edilmesi: Release sürümünde R8 kodu küçültür ve kullanılmadığını düşündüğü sınıfları atar (`app/build.gradle.kts` içinde `optimization` açık). Credential Manager'ın Google Play Hizmetleri parçası (`androidx.credentials.playservices`) yansıma (reflection) ile yüklendiği için R8 bunu silebilir ve Google girişi sadece release sürümünde sessizce bozulabilir. Şu ana kadar sadece debug sürümü derlendi ve test edildi. Play Store'dan önce release sürümü derlenip gerçek cihazda Google ile giriş denenmeli (release imzasının SHA-1 değeri Firebase'e eklenmiş olmalı). Sorun çıkarsa `app/src/main/keepRules/rules.keep` dosyasına Credential Manager belgelerindeki koruma kuralı eklenmeli.
- Aktif puan hesaplanmıyor: `activePoints` alanı profilde 0 olarak duruyor, puan sistemi sadece `totalPoints` değerini artırıyor. Son 30 günlük aktif puan herkese açık konteynerlar (Faz 4) gelince ele alınacak; o zaman nasıl hesaplanacağı (ör. günlük sayaçlardan) ve kurallarla nasıl doğrulanacağı kararlaştırılmalı.
- Sunucu gerçek odaklanmayı doğrulayamaz: Kurallar sadece üst sınırları garanti eder (planlanan süre, sunucu saatine göre geçen süre, günlük tavan). Sayacı başlatıp telefonu bırakan veya uzun süre duraklatıp erken bitiren biri geçen süre kadar puan alabilir; uygulamanın kendisi değiştirilirse "Evet, çalıştım" her zaman seçilebilir. Günlük 600 tavanı toplam kazancı sınırlar.
- Çok cihazda açık seans: Aynı anda tek açık seans olabildiği için iki telefonda aynı hesapla odak başlatılırsa ikinci telefondaki başlatma birinci seansı puansız (`ABANDONED`) kapatır. Nadir bir durum, bilinçli olarak kabul edildi.
- Günlük çalışma bilgisinin gizliliği: Günlük sayaçlar (`dayFocusPoints`, `dayTaskPoints`) profil dokümanında, yani giriş yapmış herkesin okuyabildiği yerde duruyor. İleride günlük çalışma bilgisini arkadaşlardan gizlemek isteyenler için bir gizlilik ayarı düşünülmeli (ör. sayaçları ayrı ve sadece sahibinin okuyabildiği bir dokümana taşımak; bu her puan işleminde 1 okuma ve 1 yazma ekler).
- Haftada bir seri dondurma hakkı: Kullanıcı bir gün çalışamazsa serisi bozulmasın diye haftada bir kez kullanılabilen bir "dondurma" hakkı düşünülüyor. Karar verilmesi gerekenler: hak otomatik mi kullanılır (bir gün boşluk olunca kendiliğinden) yoksa kullanıcı mı seçer, "hafta" Türkiye saatine göre pazartesi mi başlar, hak birikir mi. Kurallarla doğrulanabilmesi için profilde son kullanım gününü tutan bir alan (ör. `streakFreezeDay`) gerekir; `validStreak` boşluk tam bir günse ve son dondurmadan bu yana en az 7 gün geçtiyse seriyi bozmadan uzatmaya izin verir. Ek okuma veya yazma gerektirmez.
- Kuralların otomatik testi: Rules Playground transaction'ları ve `request.time` değerini deneyemediği için puan kurallarının "izin verilmeli" durumları şimdilik uygulamayla elle test ediliyor. İleride ücretsiz Firebase Local Emulator (Node.js ve firebase-tools gerekir) ile tekrar çalıştırılabilir kural testleri ayrı bir adımda kurulabilir.
- Firestore bileşik indexi: "Yaptıklarım" sorgusu (`ownerId ==`, `done ==`, `doneAt >=`, `doneAt` azalan sıralı) ve Arşiv sorgusu (`ownerId ==`, `done ==`, `doneAt <`, `doneAt` azalan sıralı) aynı bileşik indexi kullanır. Firebase konsolu > Firestore > Indexes > Composite bölümünde, Collection ID `items`, Query scope Collection, alanlar `ownerId` Ascending, `done` Ascending, `doneAt` Descending olacak şekilde oluşturulmalı. Daha önce oluşturulan `doneAt` Ascending index artık kullanılmıyor, yeni index hazır olduktan sonra silinebilir. Index yokken konteyner ekranı "Görevlerin yüklenemedi", arşiv ekranı "Arşiv yüklenemedi" hatası verir ve Logcat'e içinde hazır index linki olan bir hata yazılır. Faz 3'te "başkalarının gruba açık ögeleri" sorguları (`ContainerRepository.observeItems` içindeki `includeOthersShared`) ilk kez çalışacak, onların istediği indexler o zaman eklenmeli ve bu sorgular gerçek iki kişilik bir konteynerda test edilmeli.
- Kişisel Alanım halkası sadece önbellekten okur: Konteynerlar sekmesindeki "Bugün 2/5" halkası Firestore'un telefondaki önbelleğini dinler (`ListenSource.CACHE`), sunucudan okuma yapmaz. Bu yüzden başka bir cihazda yapılan değişiklikler veya uygulama yeniden kurulduktan sonraki durum, kişisel konteyner ekranı bir kez açılana kadar halkaya yansımaz. Faz 2'de özet verileri tutan bir doküman (ör. günlük sayaç) eklenirse halka oradan okunabilir.
- Açık kaynak lisansları ekranı: Play Store'dan önce açık kaynak lisansları ekranı eklenmeli (Material Symbols Apache 2.0 dahil). İkonlar `res/drawable/ic_*.xml` dosyalarıdır, her dosyanın ilk satırında kaynağı ve lisansı yazılıdır.
- Play Console'da ön plan servisi beyanı: Pomodoro servisi `specialUse` türündedir (`AndroidManifest.xml` içindeki `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` değeri "pomodoro_focus_timer"). Play Store'a yüklerken Play Console > Uygulama içeriği > Ön plan hizmetleri formunda bu tür seçilip neden gerektiği (kullanıcının başlattığı odak sayacının kalan süresini bildirimde göstermek ve süre bitince haber vermek) açıklanmalı, kısa bir video istenebilir. Form doldurulmazsa uygulama incelemede reddedilebilir.
- Tam vaktinde alarm izni: Uygulama `SCHEDULE_EXACT_ALARM` iznini kullanıyor ve kullanıcı açmazsa sıradan alarma düşüyor. Google Play bu izni sadece alarm ve takvim uygulamalarına uygun görüyor; Play Console beyanında sorun çıkarsa izin kaldırılıp yalnızca sıradan alarm kullanılabilir (servis çalışırken bildirim zaten doğru süreyi gösterir).
- Otomatik doldurmaya erken haber verilmesi: Giriş ve kayıt ekranları, ekran kapanırken istek hâlâ sürüyorsa işlemin başarılı olduğunu varsayıp otomatik doldurma sistemine `commit()` çağırıyor (`LoginScreen.kt` ve `RegisterScreen.kt` içindeki `DisposableEffect`). İstek sürerken telefon döndürülürse ekran yeniden oluşturulduğu için bu çağrı erken yapılabilir ve "Şifre kaydedilsin mi?" sorusu, giriş henüz bitmeden ya da başarısız olacak bir girişte çıkabilir. Pratikte nadir bir durum. Çözüm için, başarılı girişin ekran kapanmadan önce kesin olarak bilinmesi (ör. ViewModel'in tek seferlik bir "başarılı" olayı yayması) veya ekranın döndürmeden mi yoksa gerçekten kalktığı için mi kapandığının ayırt edilmesi gerekir.

