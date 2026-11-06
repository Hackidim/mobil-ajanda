# MOBİL AJANDA
## Güncellenmiş Derin Araştırma ve Uygulama Tasarım Dokümanı

**Belge sürümü:** 2.1  
**Revizyon tarihi:** 07.11.2026  
**Platform:** Android  
**Hedef cihaz:** Xiaomi Redmi Note 13 Pro 5G / HyperOS  
**Veri yaklaşımı:** Tek kullanıcı, tamamen yerel, çevrimdışı  
**Durum:** Geliştirme sürümü — kararlar kesinleşti, uygulama çalışmaları başladı

> Bu belge önceki tasarımın devamıdır. 07.11.2026 tarihli uygulama kararları Bölüm 19’da kaydedilmiştir; geliştirme bu kararlarla yürütülür.

---

# 0. Yönetici özeti ve alınan tasarım kararları

Mobil Ajanda, kâğıt defterde tutulan şantiye, müşteri, tahsilat, taşeron, malzeme ve yevmiye kayıtlarını tek Android cihazında birleştiren kişisel iş defteri olacaktır. Uygulamanın ana farkı, yalnızca “gelir-gider” veya yalnızca “puantaj” tutmaması; **kendi işlerinin proje maliyetini** ve **başkasının yanında çalışıldığında kazanılan yevmiyeyi** ayrı muhasebe akışlarıyla yönetmesidir.

| Konu | Güncellenmiş karar |
|---|---|
| Yazılım teknolojisi | Kotlin + Jetpack Compose. Sadece Android hedeflendiği için yerel Android çözümü seçildi. |
| Veri tabanı | Room + SQLite; şema sürümlenecek ve tüm migration'lar test edilecek. |
| Verinin gizliliği | İnternet izni verilmeyecek; hesap, sunucu, reklam ve bulut senkronizasyonu olmayacak. |
| Veritabanı şifrelemesi | **SQLCipher kullanılmayacak.** Room/SQLite, Android uygulama özel alanı ve isteğe bağlı PIN/biometri yeterlidir. Yedekleme/geri yükleme tek dosya üzerinden sade tutulur. |
| Yedek | V1.0'da parola korumalı, cihazdan bağımsız biçimde geri yüklenebilir dosya. Android Dosya Seçici kullanılır. |
| PIN / biyometri | V1.0'da PIN ve cihaz destekliyorsa parmak izi/biometri. |
| Tema | V1.0'da açık, koyu ve sistemi takip et seçenekleri. |
| Para | V1.0'da Türkçe giriş biçimi; ekranda nokta binlik, virgül kuruş ayracı; veritabanında kuruş cinsinden tam sayı. |
| Yevmiye | İki ayrı yön: **Ben başkasının yanında çalıştım (gelir)** ve **Kendi işimde işçi çalıştırdım (gider)**. |
| “Ben” hesabı | Kişi rehberinde tek bir kişi `isMe=true` olarak işaretlenir. “Benim payım” yalnızca bu işaretten hesaplanır. |
| Taşeron malzemesi | Her malzeme kalemi için sözleşmeye dâhil, taşerona avans/mahsup veya ilave iş gideri şeklinde açık muhasebe davranışı seçilir. Böylece çift sayım engellenir. |
| İkon / tasarım | Üç özgün tasarım konsepti ve üç ikon yönü sunulmuştur. Görsel kimlik onaydan sonra sabitlenecektir. |

## Önemli varsayımlar

1. Uygulama bir Android telefonda, tek kişi tarafından kullanılacaktır. Birden çok kullanıcının aynı anda veri girmesi veya cihazlar arası senkronizasyon yoktur.
2. Ana tutarlar Türk lirası ve iki ondalık haneye kadar tutulur. Veritabanında kayan noktalı sayı kullanılmaz.
3. İşveren, müşteriden farklı bir kavramdır: müşteri kendi işimizi yaptığımız kişi/kurum; işveren ise başkasının yanında yevmiye ile çalıştığımız kişi/ustadır.
4. Yevmiye kayıtları birden çok kişiyi içerebilir. Her kişi için günlük ücret, gün miktarı ve ödeme durumu bağımsızdır.
5. Kendi işinde çalıştırılan diğer kişilerin yevmiyesi proje maliyetidir. `persons.is_me=true` olan kullanıcının kendi emeği proje maliyetine hiçbir koşulda eklenmez. Özel gün miktarı kesirli gün katsayısıdır (ör. 0,75 veya 1,25 gün).
6. Bu uygulama resmî muhasebe, bordro, vergi veya SGK sistemi değildir; kişisel operasyon ve hesap takibi aracıdır.

---

# ADIM 1 — ARAŞTIRMA BULGULARI

## 1. Benzer Türkiye uygulamaları

Aşağıdaki tablo, erişilebilen Google Play mağaza açıklamaları ve ürün sayfalarından doğrulanabilen özellikleri özetler. Mağaza açıklaması, geliştiricinin beyanıdır; uygulamanın her özelliğinin bağımsız olarak test edildiği anlamına gelmez. Kullanıcı şikâyeti yalnızca gerçek yorum kaynağı görülebildiğinde belirtilmiştir.

| Uygulama ve kaynak | Doğrulanabilen özellikler / güçlü taraf | Zayıf yön veya sınır | Mobil Ajanda'nın farkı |
|---|---|---|---|
| [Kişisel Yevmiye Puantaj Takibi / Yevmiye Defteri — Google Play](https://play.google.com/store/apps/details?id=com.nisanci.yevmiye_defterim&hl=tr) | Günlük/saatlik yevmiye, tam/yarım gün, işyeri/şantiye bazlı kayıt, avans ve masraf, net alacak, aylık puantaj, PDF raporu ve Google Drive yedekleme. Mağaza açıklamasında ücretsiz planda 1 işyeri, 30 kayıt ve son 2 aya erişim; Pro planda daha geniş kullanım yazıyor. | Kişisel yevmiye/işçi perspektifine odaklı. Kendi şantiyemizdeki müşteri tahsilatı, taşeron sözleşme bakiyesi, taşeron hesabına yazılan malzeme ve proje kârı bir arada görünmüyor. Ücretsiz kullanım sınırları var. | Her iki yevmiye yönünü, iş defterini, taşeron borcunu ve malzeme hesabını aynı veri modelinde birleştirir. Buluta yedekleme yerine kullanıcı kontrollü yerel dosya yedeği sunar. |
| [Yevmiye 365 — Google Play](https://play.google.com/store/apps/details?id=com.yevmiye365.app&hl=tr) | Personel bazlı yevmiye, tam/yarım/özel yevmiye, toplu kayıt, puantaj, mesai, personel maliyeti ve PDF raporu. Mağaza açıklamasında çevrimdışı kullanım ve yedekleme özellikleri de belirtiliyor. | Personel çalıştıran işletme / personel maliyeti odağı ağır basıyor. Kullanıcının başkasının yanında çalışırken kendi ve arkadaşlarının paylarını tahsil etmesi ile “benim payım” ayrımı, ayrıca taşeron sözleşme ve malzeme mahsup hesabı açıklamada net biçimde gösterilmiyor. Mağaza veri güvenliği beyanında dosya/doküman, uygulama etkinliği ve cihaz kimlikleri kategorileri yer alıyor; uygulamanın veri davranışı mağaza beyanına göre tekrar kontrol edilmelidir. | `isMe` işaretiyle benim payımı otomatik belirler; işverenin kişilere doğrudan ödeme yapması ile parayı topluca bana vermesini ayrı ödeme akışlarıyla tutar. |
| [Yevmiye Plus — Google Play](https://play.google.com/store/apps/details?id=com.yevmiyeplus.app) | Ürün açıklaması kişisel yevmiye ve işveren/usta tarafında ödeme yapan kullanım senaryolarını iki mod olarak anlatıyor. Kazanç, tahsil edilen ve bekleyen tutarların takibini vurguluyor. | Bir iş kaydının aynı anda çok sayıda kişi, ayrı ücretler, toplu ödeme tahsilatı ve sonradan dağıtım borçlarını nasıl modellediği mağaza açıklamasından tüm ayrıntılarıyla doğrulanamıyor. Taşeron sözleşme türü ve proje malzeme hesabı ana odak değil. | Yevmiye kaydı içinde kişi satırları, tahsilat dağıtımları ve dağıtım ödemeleri için ayrı ilişkisel kayıtlar vardır. Kendi işindeki işçi maliyeti de aynı modülde ayrı yöndür. |
| [Esnaf Defteri Pro — Google Play](https://play.google.com/store/apps/details?id=com.esnaf.defteri&hl=tr) | Günlük gelir-gider, borç-alacak, müşteri notu, aylık ve genel bakiye; mağaza açıklamasında internet olmadan kullanım vurgulanıyor. | Genel esnaf defteri yaklaşımı. Şantiye, iş kalemi, taşeron anlaşması, bir taşerona yazılan malzeme ve çok kişili yevmiye tahsilat/dağıtım akışı açıklamada bulunmuyor. | Sadece cari bakiye değil, iş/taşeron/yevmiye kaynaklarının her birini ayrı ve ilişkilendirilmiş tutar. |
| [Dijital Esnaf Defteri — Google Play](https://play.google.com/store/apps/details?id=com.softappglobal.easyledger&hl=tr) | Gelir-gider, borç-alacak, stok/envanter ve çevrimdışı kullanım mağaza açıklamasında yer alıyor. | Stok ve genel esnaf hesabı öne çıkıyor; alçıpan/asma tavan iş kalemleri, taşeron sözleşme türleri, malzeme mahsup mantığı ve iki yönlü yevmiye için özel yapı açıklamada görünmüyor. | Genel stok yönetimi yerine işe bağlanan, taşerona bağlanabilen ve kâr hesabında çift sayılmayan malzeme kalemleri. |
| [Usta Defter — Google Play](https://play.google.com/store/apps/details?id=com.iskap.ustadefter) | İş, müşteri, randevu, gelir-gider/kasa, stok/depo, cari hesap, teklif, sipariş, ödeme, proje ve ekip süreçlerini ERP benzeri bir kapsamda sunuyor. Mağaza açıklamasında bulut yedekleme ve şirket bazlı veri yönetimi belirtiliyor. | Kapsamı kişisel tek-usta defterinden daha geniş; stok, sabit kıymet, barkod ve şirket süreçleri gereksiz kurulum/menü yükü yaratabilir. Bulut yedekleme beyanı, tamamen yerel kalma isteğiyle aynı yaklaşım değildir. | Tek kişinin günlük iş akışına göre daha az menü, daha derin taşeron/yevmiye hesapları ve verinin cihazda kalması. |

**Türkiye uygulamaları hakkında yorum notu:** Bu taramada yukarıdaki uygulamaların mağaza açıklamalarından özellikler doğrulanabildi. Her biri için aynı kalitede, doğrudan erişilebilir ve somut kullanıcı şikâyeti örneği doğrulanamadığından uygulama bazında olumsuz yorum uydurulmamıştır. Özellik ve plan sınırları uygulama sürümüyle değişebileceğinden mağaza sayfaları geliştirme başlamadan önce tekrar kontrol edilmelidir.

## 2. Dünya çapındaki inşaat ve saha uygulamaları

| Uygulama ve kaynak | Özellikler / güçlü taraf | Zayıf yön veya kullanıcı yorumlarında görülen örnek | Mobil Ajanda'nın farkı |
|---|---|---|---|
| [Jobber — ürün ve fiyatlandırma](https://www.getjobber.com/pricing/) · [Capterra kullanıcı yorumları](https://www.capterra.com/p/127994/Jobber/reviews/) | Müşteri yönetimi, iş planlama, teklif, fatura, online ödeme, mobil uygulama ve çok sayıda entegrasyon. Küçük saha hizmeti işletmeleri için güçlü iş akışı. | Fiyatlar ABD doları ve abonelik esaslı. Capterra'da örnek kullanıcı yorumları mobil uygulamada not/fotoğraf/form yükleme-senkronizasyon sorunları, büyük müşteri listelerinde gecikme, sınırlı rapor/filtre esnekliği gibi konular bildiriyor. Bunlar bireysel yorum örnekleridir; tüm kullanıcıları temsil etmez. | Çevrimdışı ve yerel kullanım; abonelik/online ödeme/CRM işlevleri yerine kişisel finans, taşeron ve yevmiye hesaplarına odaklanma. |
| [Buildertrend — ürün/fiyat bilgisi](https://www.buildertrend.com/pricing/) · [Capterra kullanıcı yorumları](https://www.capterra.com/p/70092/Buildertrend/reviews/) | İnşaat proje yönetimi, takvim, günlük saha kayıtları, görevler, değişiklik emirleri, müşteri portalı, bütçe, teklif, ödeme ve alt yüklenici iş akışları. | Fiyat için satış ekibiyle görüşme isteniyor. Capterra yorumlarında geniş özellik setinin öğrenme eğrisi, uygulamada menü/filtrelerin bulunmasının zor olması, arayüz hantallığı ve bazı kullanıcılarca bildirilen performans/otomatik kaydetme sorunları yer alıyor. | Daha küçük kapsam: tek kullanıcının temel proje finansı, taşeron borcu ve yevmiye gelir-gideri; müşteri portalı ve takım koordinasyonu yok. |
| [Tradify — özellikler](https://www.tradifyhq.com/features) · [fiyat](https://www.tradifyhq.com/pricing) · [çevrimdışı çalışma açıklaması](https://help.tradifyhq.com/hc/en-us/articles/360026848353-Does-Tradify-Work-Offline) · [Capterra yorumları](https://www.capterra.com/p/152413/Tradify/reviews/) | İş yönetimi, müşteri, teklif/fatura, planlama, malzeme fiyatlandırması, zaman çizelgesi, taşeron planlama, maliyet ve fatura takibi. | Tradify yardım merkezi web konsolu ve mobil uygulamanın canlı internet bağlantısına bağlı olduğunu, çevrimdışı çalışmadığını açıkça belirtiyor. Fiyatlandırma kullanıcı başı aylık ABD doları. Capterra'daki bir örnek yorum, teklifin açılmış görünmesi fakat müşteriye ulaşmamış olabilmesi sorununu bildiriyor. | İnternet olmadan kayıt ve rapor. Teklif/fatura otomasyonu yerine yerel defter ve hesap tutarlılığı. |
| [Fieldwire — fiyatlandırma](https://www.fieldwire.com/pricing/) · [çevrimdışı kullanım](https://help.fieldwire.com/hc/en-us/articles/202631944-Q-A-Can-I-use-Fieldwire-while-offline) · [Capterra yorumları](https://www.capterra.com/p/142801/Fieldwire/reviews/) | Plan/çizim görüntüleme, görev, fotoğraf/dosya, kontrol listesi, saha raporu ve ekip koordinasyonu. Mobilde cihaza önceden indirilen proje içeriği çevrimdışı kullanılabilir; yeniden bağlantı sonrası senkronizasyon yapılır. | Çevrimdışı kullanım için önce çevrimiçi oturum açılmış ve içerik cihaza indirilmiş olmalıdır. Ücretsiz plan sınırları: 3 proje, 100 sayfa ve 5 kullanıcı. Ücretli katmanlarda kullanıcı başı ücret vardır. Capterra yorumlarında entegrasyon, özelleştirme ve mobil/masaüstü işlev farkı hakkında eleştiriler görülüyor. | Çizim/şantiye koordinasyonu yerine finansal hesap defteri. Hesap açma ve daha sonra senkronizasyon gerektirmeyen cihaz içi yapı. |
| [Houzz Pro — ürün özellikleri](https://pro.houzz.com/for-pros/houzz-pro-features) · [fiyatlandırma](https://www.houzz.com/houzz-pro/pricing) · [mobil çevrimdışı destek](https://pro.houzz.com/pro-help/r/how-do-i-use-the-houzz-pro-app) · [Capterra yorumları](https://www.capterra.com/p/199689/Houzz-Pro/reviews/) | Müşteri/proje, teklif, fatura, ödeme, 3D plan, seçim panosu, dosya, görev, zaman, gider, günlük saha kaydı ve taşeron yönetimi. Resmî yardım sayfası, internet kesildiğinde indirilen proje verilerinin offline erişilebildiğini belirtiyor. | Çok geniş ürün kapsamı; fiyatlandırma sayfasında Pro için 199 ABD doları/ay, Teams için 399 ABD doları/ay+ gösteriliyor (sayfa ve bölgeye göre değişebilir). Capterra yorumlarında fiyat, öğrenme eğrisi, müşteri desteği ve bazı mobil işlev/performans sorunları eleştiriliyor. | Ücretli tasarım/CRM/3D özelliklerini taşımadan yalnızca sahada ihtiyaç duyulan hesap işlevlerini sunma; tüm kayıtları yerelde saklama. |
| [Workyard — fiyatlandırma ve özellikler](https://www.workyard.com/pricing) | GPS zaman takibi, personel çalışma saati, vardiya, saha konumu, proje zamanı, fotoğraf/not ve bordro entegrasyonları. | GPS ve ekip konumu tek kullanıcı için gereksiz; çalışan ve konum takibine dayalı işletme platformudur. Fiyat kullanıcı başı aylık olarak başlar ve plan/ödeme dönemine göre değişir. | Konum izleme ve bordro entegrasyonu olmadan, manuel ama hassas yevmiye ve ödeme kaydı. |

### Araştırmadan çıkarılan ürün gereksinimleri

**Mutlaka olmalı**

- İş/şantiye, müşteri, konum, durum ve anlaşılan ücret takibi.
- Tahsilatın tek bir toplam alanı olarak değil, tarih/tutar/not içeren çoklu ödeme satırları olarak tutulması.
- İş kalemlerinin çoklu seçimi ve kullanıcının kendi kalemlerini ekleyebilmesi.
- Taşeron sözleşme tutarı, sözleşme türü, tek tek ödeme kayıtları ve taşeron hesabına yazılan her malzeme alımının izlenmesi.
- İki ayrı yevmiye akışı; kişi bazlı ücret, gün ve ödeme kaydı.
- “Ben” işaretinin kişi rehberinde tutulması ve benim payımın otomatik hesaplanması.
- Çevrimdışı çalışma, yerel arama/filtre, rapor ve yedekleme/geri yükleme.
- Sahada büyük dokunma alanları, tek elle erişim, hızlı kayıt ve okunaklı tutarlar.

**Şimdilik gereksiz veya kapsam dışı**

- Müşteri portalı, online teklif onayı, online tahsilat ve kartla ödeme.
- Bulut hesap, birden çok kullanıcı, ekip içi mesajlaşma, GPS personel takibi.
- 3D oda tarama, BIM/çizim yönetimi, stok deposu/barkod ve sabit kıymet ERP'si.
- Çok para birimi, bordro/SGK, resmî muhasebe entegrasyonu.
- Sosyal medya, reklam, abonelik, web paneli.

Bu özellikler kötü olduğu için değil, tek kullanıcılı ve internet bağlantısına bağlı olmaması gereken bir ustanın günlük kayıt sürecini uzatacağı için kapsam dışında tutulmuştur.

## 3. Mobil arayüz ve hareket yaklaşımı

Uygulama, sahada tozlu/acele kullanımda bile okunaklı ve tek elle kullanılabilir olmalıdır. Hareket, yalnızca estetik değil; kullanıcının “ödeme kaydedildi”, “kalan borç düştü”, “kişi eklendi” gibi değişiklikleri fark etmesini sağlayan kısa geri bildirim olacaktır.

- Ana etkileşim alanları en az 48 dp dokunma hedefi olacak; kritik kayıt ve ödeme butonları daha büyük tutulacaktır.
- Ekran yenilenirken büyük görsel/blur katmanları ve uzun parçacık animasyonları kullanılmayacaktır.
- Animasyonlar mümkün olduğunca `alpha`, `scale`, `translation`, renk ve clip gibi GPU dostu özelliklerle yapılacaktır.
- Kullanıcı ayarından **Tam / Azaltılmış / Kapalı** seçilebilir; Android'in sistem animasyon azaltma ayarı da dikkate alınacaktır.
- 60 Hz ekranda yaklaşık 16,7 ms, 120 Hz ekranda yaklaşık 8,3 ms kare bütçesi vardır. Tasarım hedefi her iki modda akıcı çalışmak; 120 fps garanti etmek değil, gerçek cihazda ölçüp gereksiz animasyonu azaltmaktır.

Resmî Android Compose belgeleri animasyon API'lerini ve state tabanlı metin girişini destekler. Bu nedenle tasarım, ek animasyon çatısı zorunlu kılmadan Compose ile kurulabilir: [Compose animasyon belgeleri](https://developer.android.com/develop/ui/compose/animation) ve [Compose metin alanı belgeleri](https://developer.android.com/develop/ui/compose/text/user-input).

## 4. Yerel veri saklama, yedekleme ve güvenlik araştırması

- Android'in Room kütüphanesi SQLite üzerinde çalışır; sorguları derleme sırasında kontrol eder ve veritabanı migration'larını düzenler. Android dokümantasyonu, yapılandırılmış yerel veriler için Room kullanılmasını önerir: [Room](https://developer.android.com/training/data-storage/room).
- Room migration belgeleri, şema değişimlerinde mevcut kullanıcı verisinin korunmasını ve her migration'ın test edilmesini açıkça ister: [Room migration](https://developer.android.com/training/data-storage/room/migrating-db-versions).
- Android Auto Backup, uygulama verilerinin belirli koşullarda bulut veya cihazdan cihaza yedeklere girebileceğini belirtir; dosya/dizin bazında dahil etme ve dışlama kuralları vardır: [Auto Backup](https://developer.android.com/identity/data/autobackup).
- Kullanıcı “yalnızca telefonda kalsın” dediğinden Android otomatik bulut yedeği kapatılacak; yedekleme sadece kullanıcının açıkça başlattığı dosya işlemi olacaktır.
- Android Storage Access Framework, kullanıcıya dosyanın kaydedileceği yeri seçtiren `ACTION_CREATE_DOCUMENT` ve geri yüklenecek dosyayı seçtiren `ACTION_OPEN_DOCUMENT` akışlarını sağlar: [Dosya seçici](https://developer.android.com/training/data-storage/shared/documents-files).
- Android Keystore, anahtar malzemesinin uygulama sürecine çıkarılmasını engelleyebilir ve uygun cihazlarda güvenli donanımla ilişkilendirebilir: [Android Keystore](https://developer.android.com/privacy-and-security/keystore).
- PIN/biometri arayüzü Android BiometricPrompt ile kurulabilir; biyometri kullanılamadığında cihaz PIN'i/şifresiyle geri dönüş politikası tanımlanabilir: [BiometricPrompt](https://developer.android.com/identity/sign-in/biometric-auth).

## 5. Teknoloji karşılaştırması

| Ölçüt | Kotlin + Jetpack Compose | Flutter | React Native |
|---|---|---|---|
| Android uyumu | Doğrudan Android API'leri; Room, Keystore, BiometricPrompt, dosya seçici ile doğal uyum. | Android'e derlenir; bazı Android sistem özelliklerinde platform kanalı/köprü gerekebilir. | Android'e derlenir; yerel özellikler için native modül/bağlantı katmanı gerekebilir. |
| UI ve animasyon | Compose'un yerel çizim ve animasyon altyapısı. | Kendi çizim motoru ve widget sistemi; gelişmiş animasyon araçları mevcut. | Native bileşenler ve JavaScript/React mimarisi; animasyon kalitesi kullanılan API ve mimariye bağlı. |
| Yerel veritabanı | Room, SQLite ile doğrudan entegre. | SQLite paketleri/yerel eklentiler. | SQLite paketleri/yerel modüller. |
| Tek platform için bakım | Android tek hedef olduğundan en az ek katman. | iOS hedefi yoksa çapraz platform avantajı kullanılmayacak. | iOS hedefi yoksa çapraz platform avantajı kullanılmayacak. |
| Otomatik APK | Gradle + GitHub Actions ile standart Android derlemesi. | Flutter SDK kurulumu + Gradle derlemesi. | Node/JavaScript araç zinciri + Gradle derlemesi. |
| Risk | Kotlin/Compose sürüm uyumluluklarını takip etmek gerekir. | Eklenti ve Flutter sürüm uyumluluğu; ek runtime/araç zinciri. | JS/Native bağımlılıkları ve üçüncü taraf modül uyumluluğu. |

**Öneri: Kotlin + Jetpack Compose.** Bu seçim “her ölçütte daha hızlıdır” gibi kaynaksız bir yüzde iddiasına dayanmaz. Uygulama Android dışında çalışmayacağı için Android'in kendi veri tabanı, güvenlik, biyometri, dosya ve UI araçlarıyla doğrudan ilerlemek daha sade bir mimari sağlar. Performans kararı, gerçek Redmi Note 13 Pro 5G cihazında ölçümle doğrulanacaktır.

---

# ADIM 2 — MOBİL AJANDA UYGULAMA TASARIM DOKÜMANI

## 1. Vizyon, hedef kullanıcı ve kapsam

### Vizyon

“Mobil Ajanda”, ustanın kendi işini, işveren yanında kazandığı yevmiyeyi ve kendi şantiyesinde yaptığı harcamaları aynı defterde karıştırmadan takip etmesini sağlar. Kâğıt defterdeki dağınık sayfalar yerine her tutarın hangi işe, kişiye, tarihe ve ödeme hareketine ait olduğu açıkça görülebilir.

### Hedef kullanıcı

Alçıpan, asma tavan, LED tavan, karopan, klipin, boya, TV ünitesi ve iç mekân işleri yapan; iş sahibi, taşeron ve usta/işçi olarak farklı rollerde çalışabilen tek kullanıcı.

### Yapılacaklar

- İş/şantiye ve müşteri kayıtları.
- İş kalemi kataloğu ve işe çoklu kalem atama.
- İş tahsilatları, işçi/taşeron atamaları, taşeron sözleşmeleri ve ödemeleri.
- Malzeme ve diğer giderlerin tek tek kaydı.
- Başkasının yanında kazanılan yevmiye ve kendi işinde ödenen işçi yevmiyesi.
- Kişi/işveren/iş/proje bazlı raporlar.
- Yerel arama, filtre, sıralama, PDF/XLSX dışa aktarma.
- Tek dosyalı yedek/geri yükleme, isteğe bağlı PIN/biometri, açık/koyu tema.

### Bilinçli olarak yapılmayacaklar

Bulut hesap/senkronizasyonu, çoklu kullanıcı, işçilerin uygulamaya giriş yapması, online ödeme, e-fatura, resmî bordro, GPS izleme, müşteri portalı, reklam ve abonelik. Bunlar için başka bir ürün sınıfı gerekir.

## 2. Özellik öncelikleri

| Öncelik | Özellikler |
|---|---|
| **V1.0 — olmazsa olmaz** | İşler/müşteriler; iş kalemleri; iş tahsilatları; işçi ve taşeron rehberi; taşeron anlaşması/ödemesi; malzeme ve genel gider; yevmiye gelir ve gider modları; “ben” işareti; toplu/kişiye ayrı yevmiye tahsilatı ve dağıtımı; kişi bazlı kısmi ödeme; ana ekran; temel raporlar; PDF ve XLSX dışa aktarma; para formatı; açık/koyu/sistem teması; PIN/biometri; tek dosyalık yedekleme/geri yükleme; aranabilir ayarlar. |
| **V1.1 — iyileştirme** | İş fotoğrafları, fiş fotoğrafı, sesle hızlı not, gelişmiş rapor filtreleri, CSV dışa aktarma, ana ekranda kart düzenleme, widget. |
| **V1.2 — isteğe bağlı** | Malzeme birim katalogları, basit metraj/alan hesapları, tekrar eden gider hatırlatıcıları, dönemsel arşiv. |
| **Kapsam dışı** | GPS personel takibi, ekip hesabı, bulut, canlı senkronizasyon, muhasebe/bordro, depo/barkod ERP'si, müşteri portalı, 3D çizim. |

## 3. Sayfa listesi ve ekran akışları

| Sayfa | Amaç ve içerik | Ana butonlar / etkileşim |
|---|---|---|
| Ana Sayfa | Aktif iş sayısı, müşterilerden kalan alacak, bu ayın dış yevmiye geliri, kendi işindeki bekleyen işçi ödemesi, taşeron borcu ve son hareketler. | `+ İş`, `+ Yevmiye`, `+ Ödeme`, `Tüm hareketler`. |
| İşler | Aktif/tamamlanan/iptal filtreleri; iş adı, müşteri, adres, tarih, kalan alacak. | Yeni iş, arama, durum filtresi, sıralama. |
| Yeni İş / İş Düzenle | İş adı, müşteri, adres, tarih, durum, toplam anlaşılan ücret, iş kalemleri, not. | Kaydet, müşteri ekle, kalem ekle. |
| İş Detayı | Genel bakış, tahsilatlar, iş kalemleri, işçi/taşeron, malzeme, gider ve kâr özeti. | Tahsilat ekle, taşeron ekle, malzeme ekle, yevmiye gideri ekle, düzenle. |
| Rehber | Kişiler, işverenler ve müşteriler ayrı filtrelerde. Kişi kaydında “Ben” sabitleme işareti. | Kişi ekle/düzenle, işveren ekle, müşteri ekle, ara. |
| Taşeron Detayı | Anlaşma türü, anlaşılan tutar, ödemeler, taşerona yazılan malzeme, kalan borç. | Ödeme ekle, malzeme kaydet, mahsup türü seç. |
| Yevmiye Kayıtları | Gelir ve gider sekmeleri, gün/ay filtresi, işveren/iş/kişi araması. | Yeni gelir kaydı, yeni gider kaydı, rapor. |
| Yevmiye Girişi | Kayıt yönü, tarih, işveren veya kendi işim, konum, iş kalemleri, kişi satırları, not. | Kişi ekle, satır kopyala, kaydet. |
| Yevmiye Ödeme Detayı | İşverenin herkese ayrı mı yoksa toplu mu ödediği; dağıtım ve bekleyen kişi payları. | Tahsilat ekle, dağıtım ekle, kısmi ödeme kaydet. |
| Raporlar | İş, taşeron, kişi, işveren, aylık/yıllık gelir-gider ve nakit hareketleri. | Tarih aralığı, PDF, Excel (XLSX), paylaş. |
| Ayarlar | Aranabilir ve kategorilere ayrılmış uygulama ayarları. | Ayar arama, yedekle, geri yükle, tema, kilit. |

### Temel akışlar

**Kendi işimi açma:** Ana Sayfa → İşler → `+` → Müşteri seç/ekle → İş bilgileri ve ücret → İş kalemlerini çoklu seç → Kaydet → İş Detayı.

**Taşeron ödemesi:** İş Detayı → Taşeron → Taşeron seç/ekle → Sözleşme türü ve toplam → Ödeme ekle (tarih/tutar/not) → Kalan otomatik hesaplanır.

**Malzeme alımı:** İş Detayı → Malzeme → Kalem/tutar/tarih/not → İlgili taşeron seç (opsiyonel) → Muhasebe davranışı seç → Kaydet.

**Başkasının yanında çalıştım:** Yevmiye → `Gelir: Ben çalıştım` → İşveren → tarih/yer/iş kalemleri → kişi satırları → işverenin ödeme biçimi → tahsilat ve gerekiyorsa dağıtım → Kaydet.

**Kendi işimde işçi çalıştırdım:** İş Detayı veya Yevmiye → `Gider: İşçi çalıştırdım` → kendi işim → tarih/yer/iş kalemleri → kişi ve yevmiye satırları → işçiye yapılan kısmi/tam ödemeler → Kaydet.

## 4. Üç özgün görsel kimlik konsepti

Her konsept açık ve koyu tema için ayrı yüzey, metin ve vurgu renkleriyle tasarlanır. Renkler öneridir; seçilecek konsept daha sonra erişilebilirlik ve gerçek cihaz ekranında kontrast kontrolünden geçirilir.

### Konsept A — Şantiye Grafit

**Ruh hâli:** Güçlü, profesyonel, endüstriyel, sakin ve güven veren. Beton, çelik profil ve bakır tonlarından ilham alır.

| Renk rolü | Açık tema | Koyu tema |
|---|---|---|
| Ana arka plan | `#F3F1EC` | `#111820` |
| Kart yüzeyi | `#FFFFFF` | `#1B2630` |
| Ana metin | `#1C252C` | `#F3F0E9` |
| İkincil metin | `#66717A` | `#A8B1B8` |
| Vurgu / işlem | `#B7653B` | `#E08B5D` |
| Başarılı / tahsilat | `#2D7764` | `#69B79D` |
| Uyarı / borç | `#A84B43` | `#E27E73` |

**Tipografi:** Başlıklarda Manrope, gövde ve sayılarda Roboto. Sayısal tutarlar tabular rakamla, yüksek okunaklılıkta.  
**Kart stili:** Köşeler 16 dp; sol kenarda ince durum rengi şeridi; büyük tutar, altında kısa açıklama; düz yüzey ve çok hafif derinlik. Kartlar “beton levha” gibi ağır değil, ince ve temiz görünür.

### Konsept B — Kireç & Petrol

**Ruh hâli:** Mimari, aydınlık, düzenli, rafine ve doğal. Kireç sıva, koyu petrol ve açık ahşap hissi.

| Renk rolü | Açık tema | Koyu tema |
|---|---|---|
| Ana arka plan | `#F4F2EA` | `#122725` |
| Kart yüzeyi | `#FFFFFF` | `#1B3532` |
| Ana metin | `#1C302D` | `#F1F0E7` |
| İkincil metin | `#65736D` | `#A6B8AF` |
| Vurgu / işlem | `#1F6962` | `#79C7B6` |
| İkincil vurgu | `#B1A06C` | `#D2BD83` |
| Uyarı / borç | `#A65345` | `#E58A79` |

**Tipografi:** IBM Plex Sans. Başlıklarda yarı kalın; uzun listelerde orta ağırlık.  
**Kart stili:** Açık kireç yüzey, petrol başlık/etiket, ince çizgilerle ayrılmış içerik. Fotoğraf kullanılacaksa düşük doygunluk; veri kartları sade kalır.

### Konsept C — Bakır Plan

**Ruh hâli:** Teknolojik, modern, yeni nesil, kontrollü enerji. Teknik çizim ve ölçüm araçlarından ilham alır.

| Renk rolü | Açık tema | Koyu tema |
|---|---|---|
| Ana arka plan | `#F2F4F6` | `#101827` |
| Kart yüzeyi | `#FFFFFF` | `#1A2638` |
| Ana metin | `#172337` | `#F2F5FA` |
| İkincil metin | `#66758A` | `#A8B4C5` |
| Vurgu / işlem | `#147F91` | `#43C4D2` |
| İkincil vurgu | `#B66A42` | `#E19566` |
| Uyarı / borç | `#A74750` | `#EA7B83` |

**Tipografi:** Space Grotesk başlıklarda, Roboto gövde metninde.  
**Kart stili:** Daha kare, teknik panel hissi; grid hizası, net sayısal hiyerarşi, ince ölçü çizgisi ayrıntıları. Parlak neon kullanılmaz.

**Başlangıç önerim:** Konsept A, “Şantiye Grafit”. İnşaat sektörüyle güçlü bağ kurar, açık temada da koyu temada da yüksek kontrast verir. Nihai karar kullanıcıya aittir.

## 5. Özgün sayfa geçişleri ve mikro animasyonlar

Aşağıdaki süreler ilk tasarım hedefidir. Gerçek cihazda kare süresi ve dokunma gecikmesi ölçülerek ayarlanır.

| # | Nerede | Animasyon adı ve çalışma şekli | Süre | Performans maliyeti |
|---|---|---|---:|---|
| 1 | Ana Sayfa → İş Detayı | **Plan Levhası Açılımı:** Seçilen iş kartı, başlık ve ana tutar konumlarını koruyarak detayın üst bölümüne genişler; arka plan katmanı kısa süre sabit kalır. | 320–380 ms | Orta. Paylaşılan öğe dönüşümü; yalnızca kart ve başlıkta kullanılır. |
| 2 | İş Detayı → Tahsilatlar / Taşeron / Malzeme | **Kayıt Katmanı:** İçerik, ince bir yatay çizginin arkasından açılan teknik pafta katmanı gibi görünür; büyük ekran kaydırması yerine kısa clip + opacity. | 220–260 ms | Düşük. Küçük alan ve az sayıda animasyonlu öğe. |
| 3 | Ödeme Kaydet → İş Detayı | **Defter Damgası:** Yeni ödeme satırı kısa bir mühür/çek işaretiyle belirir; “Alınan” artar, “Kalan” sayısı yumuşakça yeni tutara geçer. | 300–360 ms | Düşük-orta. Sayı geçişi ve tek satır vurgusu. |
| 4 | İş kalemi çoklu seçim | **Profil Kilidi:** Seçilen kalemin kenarı kapanan bir köşe çizgisiyle belirir; tik işareti 120–160 ms çizilerek tamamlanır. | 150–190 ms | Düşük. Vektör çizgi/renk animasyonu. |
| 5 | Yevmiye Gelir ↔ Gider | **İki Yönlü Hesap:** Üstteki yön anahtarı merkezdeki küçük bir okla tersine döner; form alanları içerik değiştirme animasyonuyla yeni moda geçer. | 200–240 ms | Düşük. Yalnızca küçük ikon ve alan grubu. |
| 6 | Yevmiye girişinde kişi ekleme | **Ekip Satırı:** Yeni kişi satırı listenin altından genişleyerek gelir; kişi sayısı göstergesi küçük bir vurgu halkası yapar. | 180–220 ms | Düşük. Tek satırlı liste animasyonu. |
| 7 | Tarih seçici açılışı | **Takvim Katlanması:** Tarih alanı kartı kısa bir yükseklik genişlemesiyle mini takvime dönüşür; seçilen gün dairesel vurguyla sabitlenir. | 220–260 ms | Düşük-orta. Takvim hücreleri sınırlı animasyon alır. |
| 8 | Rapor filtreleri | **Pafta Çekmecesi:** Filtre paneli alttan yükselirken arka plan yalnızca hafif kararır; seçim değişince sonuç sayısı kısa bir sayı geçişi yapar. | 220–280 ms | Düşük. Blur kullanılmaz; karartma düz renktir. |
| 9 | Yedekleme / geri yükleme | **Arşiv Mührü:** Dosya hazırlanırken dairesel ilerleme halkası tamamlanır; başarılı işlemde kilit simgesi kapanır. Geri yükleme öncesi dosya doğrulama adımı ayrı gösterilir. | 300 ms + gerçek işlem süresi | Düşük. Sürekli ağır animasyon yok; işlem durumuna bağlı sade ilerleme. |
| 10 | Alt gezinme menüsü | **Ölçü İbreli Menü:** Aktif sekmenin altında ince bir işaretçi yeni sekmeye akar; ikon çizgisi kısa süre kalınlaşır, sayfa içeriği hafif çapraz dissolve ile değişir. | 180–220 ms | Düşük. Küçük ikon ve renk değişimleri. |

### Mikro etkileşim kuralları

- Buton basımı: 0,98 ölçek ve hafif dokunsal geri bildirim; sürekli zıplama yok.
- Kayıt tamamlandı: kısa onay işareti, ardından form kapanır; kaydedilmemiş veri varsa çıkış onayı gösterilir.
- Çoklu seçim: seçim rengi ve tik aynı anda değişir; liste sırası zıplamaz.
- Tutar düzenleme: rakam girildikçe değer doğru biçimlenir; kalan bakiye yalnızca geçerli sayısal değer oluştuğunda güncellenir.
- Boş durum: hareketli büyük illüstrasyon yerine küçük, tek seferlik çizgi animasyonu ve net `İlk işini ekle` çağrısı.
- Animasyon kapalı: yalnızca anlık renk ve içerik değişimi; bilgi kaybı olmaz.

## 6. Veri modeli — tablolar, alanlar, tipler ve ilişkiler

### 6.1. Veri tabanı ortak kuralları

- Veritabanı: SQLite + Room.
- Birincil anahtar: UUID metin (`TEXT`), dış anahtarlar aynı biçimde.
- Para: **kuruş cinsinden `INTEGER` / Kotlin `Long`**. Örnek `1.250,50 TL` → `125050` kuruş. `REAL`/`FLOAT` kullanılmaz.
- Tarih: `TEXT` olarak ISO `yyyy-MM-dd`; ekranda `gg.aa.yyyy` gösterilir.
- Zaman damgası: `INTEGER` epoch milisaniye.
- Silme: finans hareketleri doğrudan fiziksel silinmek yerine varsayılan olarak iptal/soft-delete ve düzeltme hareketiyle yönetilir. Yanlış kayıt düzeltmesi iz bırakır.
- İlişkilerde yabancı anahtar kontrolü, uygun `ON DELETE RESTRICT` ve indeksler kullanılır. Finans kaydı varken ana kişi/iş kaydı sessizce silinemez.
- Tüm hesaplanan toplamlar, ödeme hareketlerinden türetilir; aynı toplamı birden fazla tabloda elle güncellemekten kaçınılır.

### 6.2. Tablo sözlüğü

Aşağıdaki tabloda `PK` birincil anahtar, `FK` başka tabloya bağlantı anlamına gelir. `NULL` alanın boş bırakılabileceğini belirtir.

#### A. Müşteri, işveren ve kişi rehberi

**`customers` — kendi işimizin müşterileri**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Müşteri kimliği. |
| `name` | TEXT | Evet | Kişi/şirket adı. |
| `phone` | TEXT | Hayır | Telefon. |
| `email` | TEXT | Hayır | E-posta. |
| `address` | TEXT | Hayır | Fatura/iletişim adresi. |
| `notes` | TEXT | Hayır | Müşteri notu. |
| `is_active` | INTEGER BOOL | Evet | Rehberde aktif/pasif. |
| `created_at` | INTEGER | Evet | Oluşturulma zamanı. |

**`employers` — başkasının yanında yevmiye ile çalışılan işveren/usta**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | İşveren kimliği. |
| `name` | TEXT | Evet | Usta, müteahhit veya şirket adı. |
| `contact_name` | TEXT | Hayır | İlgili kişi. |
| `phone` | TEXT | Hayır | Telefon. |
| `address` | TEXT | Hayır | İşveren adresi. |
| `notes` | TEXT | Hayır | Çalışma/ödeme notu. |
| `is_active` | INTEGER BOOL | Evet | Aktif/pasif. |
| `created_at` | INTEGER | Evet | Oluşturulma zamanı. |

**`persons` — işçi, usta, taşeron ve kullanıcı kişi rehberi**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Kişi kimliği. |
| `name` | TEXT | Evet | Kişi adı. |
| `phone` | TEXT | Hayır | Telefon. |
| `role_type` | TEXT ENUM | Evet | `OWNER`, `WORKER`, `SUBCONTRACTOR`, `MIXED`. |
| `is_me` | INTEGER BOOL | Evet | **Ben işareti.** Yalnızca bir aktif kişi için `true` olabilir. |
| `notes` | TEXT | Hayır | Kişi notu. |
| `is_active` | INTEGER BOOL | Evet | Rehber durumu. |
| `created_at` | INTEGER | Evet | Oluşturulma zamanı. |

**Kural:** İlk kurulumda kullanıcı kendi kişi kaydını seçer veya oluşturur; bu kişi `is_me=true` olur. Başka bir kişiye “Ben” işareti verilirse önceki işaret aynı işlem içinde kaldırılır. Bu alanın yerine isimde “Yusuf” veya “ben” kelimesi aramak gibi kırılgan bir yöntem kullanılmaz.

#### B. İş, iş kalemi ve tahsilat

**`jobs` — iş/şantiye ana tablosu**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | İş kimliği. |
| `customer_id` | TEXT FK | Hayır | `customers.id`; müşteri sonradan atanabilir. |
| `name` | TEXT | Evet | İş/şantiye adı. |
| `address` | TEXT | Hayır | İş adresi. |
| `start_date` | TEXT DATE | Hayır | Başlangıç. |
| `planned_end_date` | TEXT DATE | Hayır | Planlanan bitiş. |
| `actual_end_date` | TEXT DATE | Hayır | Gerçek bitiş. |
| `status` | TEXT ENUM | Evet | `PLANNED`, `ACTIVE`, `ON_HOLD`, `COMPLETED`, `CANCELLED`. |
| `agreed_amount_kurus` | INTEGER | Evet | İş için anlaşılan toplam ücret. |
| `notes` | TEXT | Hayır | İş notu. |
| `created_at` | INTEGER | Evet | Oluşturulma zamanı. |
| `updated_at` | INTEGER | Evet | Son güncelleme. |

**`work_categories` — düzenlenebilir iş kalemi kataloğu**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Kalem kimliği; eski kayıtlar bu kimliğe bağlı kalır. |
| `name` | TEXT UNIQUE (normalize) | Evet | Örn. Alçıpan, Asma Tavan, LED, Karopan, Klipin, TV Ünitesi, Boya. Büyük/küçük harf ve baş/son boşluklar normalize edilerek yinelenen ad engellenir. |
| `group_name` | TEXT | Hayır | Tavan, duvar, dekorasyon vb. |
| `color_hex` | TEXT | Hayır | Kullanıcı seçerse etiket rengi. |
| `sort_order` | INTEGER | Evet | Sürükle-bırak sırası. |
| `is_favorite` | INTEGER BOOL | Evet | Sık kullanılanlar seçim ekranında üstte gösterilir. |
| `is_active` | INTEGER BOOL | Evet | `false` ise arşivde; yeni seçimlerde görünmez. Fiziksel silme yerine arşivleme. |
| `created_at` | INTEGER | Evet | Oluşturulma zamanı. |
| `updated_at` | INTEGER | Evet | Son değişiklik. |

**`job_work_categories` — iş ile çoklu iş kalemi bağlantısı**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `job_id` | TEXT FK | Evet | `jobs.id`. |
| `category_id` | TEXT FK | Evet | `work_categories.id`. |
| `note` | TEXT | Hayır | Bu işteki kaleme özel kısa not. |
| `PRIMARY KEY` | `(job_id, category_id)` | Evet | Aynı iş kalemi aynı işe iki kez eklenmez. |

**`job_payments` — müşteriden alınan her tahsilat ayrı satır**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Tahsilat kimliği. |
| `job_id` | TEXT FK | Evet | `jobs.id`. |
| `payment_date` | TEXT DATE | Evet | Tahsilat tarihi. |
| `amount_kurus` | INTEGER | Evet | Tahsil edilen tutar. |
| `method` | TEXT ENUM | Hayır | Nakit, havale, diğer. |
| `note` | TEXT | Hayır | Ödeme notu. |
| `created_at` | INTEGER | Evet | Kayıt zamanı. |
| `is_void` | INTEGER BOOL | Evet | Yanlış işlem iptali; geçmiş korunur. |

#### C. İşte çalışanlar ve taşeron sözleşmeleri

**`job_person_assignments` — işe bağlanan kişi listesi**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Atama kimliği. |
| `job_id` | TEXT FK | Evet | `jobs.id`. |
| `person_id` | TEXT FK | Evet | `persons.id`. |
| `assignment_role` | TEXT ENUM | Evet | İşçi, usta, taşeron, yardımcı vb. |
| `start_date` | TEXT DATE | Hayır | İşe katılma tarihi. |
| `end_date` | TEXT DATE | Hayır | İşten ayrılma tarihi. |
| `note` | TEXT | Hayır | Atama notu. |

**`subcontract_agreements` — taşeronla iş bazlı anlaşma**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Taşeron anlaşması. |
| `job_id` | TEXT FK | Evet | `jobs.id`. |
| `person_id` | TEXT FK | Evet | Taşeron kişi kaydı `persons.id`. |
| `scope_type` | TEXT ENUM | Evet | `LABOR_ONLY` (sadece işçilik), `LABOR_AND_MATERIAL` (işçilik + malzeme). |
| `agreed_amount_kurus` | INTEGER | Evet | Bu taşeron için toplam anlaşılan tutar. |
| `agreement_date` | TEXT DATE | Hayır | Anlaşma tarihi. |
| `notes` | TEXT | Hayır | Anlaşma/iş kapsamı. |
| `status` | TEXT ENUM | Evet | Aktif, tamamlandı, iptal. |

**`subcontractor_payments` — taşerona yapılan her ödeme ayrı satır**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Ödeme kimliği. |
| `agreement_id` | TEXT FK | Evet | `subcontract_agreements.id`. |
| `payment_date` | TEXT DATE | Evet | Ödeme tarihi. |
| `amount_kurus` | INTEGER | Evet | Ödenen tutar; kısmi ödemeye izin verir. |
| `method` | TEXT ENUM | Hayır | Nakit, havale, diğer. |
| `note` | TEXT | Hayır | Ödeme notu. |
| `is_void` | INTEGER BOOL | Evet | İptal işareti. |

#### D. Malzeme ve diğer giderler

**`material_expenses` — her malzeme alımı ayrı satır**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Malzeme hareketi. |
| `job_id` | TEXT FK | Evet | `jobs.id`. |
| `agreement_id` | TEXT FK | Hayır | İlgili taşeron sözleşmesi; boşsa genel iş malzemesi. |
| `item_name` | TEXT | Evet | Alınan malzeme adı. |
| `quantity` | REAL | Hayır | Miktar; rapor kolaylığı için isteğe bağlı. |
| `unit` | TEXT | Hayır | Adet, metre, paket vb. |
| `unit_price_kurus` | INTEGER | Hayır | Birim fiyat; girilirse miktarla kontrol edilir. |
| `amount_kurus` | INTEGER | Evet | İşlem tutarı; kuruş cinsinden. |
| `purchase_date` | TEXT DATE | Evet | Alım tarihi. |
| `accounting_treatment` | TEXT ENUM | Evet | `DEDUCT_FROM_SUBCONTRACT` veya `SEPARATE_JOB_EXPENSE`. |
| `paid_by` | TEXT ENUM | Evet | Kullanıcı, taşeron veya diğer. |
| `note` | TEXT | Hayır | Fiş/alış notu. |

`accounting_treatment` anlamı (yalnızca iki seçenek):

- `DEDUCT_FROM_SUBCONTRACT`: Malzeme taşeronun hesabından düşülür; taşerona kalan ödeme azalır. Bu malzeme ayrıca proje giderine eklenmez. Varsayılan: `LABOR_AND_MATERIAL` sözleşme türü.
- `SEPARATE_JOB_EXPENSE`: Malzeme ayrı proje gideri olur; taşeronun sözleşme bakiyesini azaltmaz. Varsayılan: `LABOR_ONLY` sözleşme türü.
- Her kayıt için varsayılan değiştirilebilir. `agreement_id` boşsa doğrudan iş malzemesi olarak proje gideri sayılır. Eski/yanlış `ADVANCE_AND_EXTRA_COST` davranışı tamamen kaldırılmıştır; bu iki davranış birlikte uygulanamaz.

**`other_expenses` — malzeme dışı giderler**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Gider kimliği. |
| `job_id` | TEXT FK | Hayır | İlgili iş; boşsa genel gider. |
| `expense_date` | TEXT DATE | Evet | Gider tarihi. |
| `category` | TEXT ENUM/TEXT | Evet | Yakıt, yemek, ulaşım, otopark, ekipman, diğer. |
| `description` | TEXT | Evet | Gider açıklaması. |
| `amount_kurus` | INTEGER | Evet | Tutar. |
| `note` | TEXT | Hayır | Ek not. |

#### E. Yevmiye kaydı — iki ayrı yön

**`daily_wage_records` — yevmiye üst kaydı**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Yevmiye kaydı. |
| `direction` | TEXT ENUM | Evet | `INCOME_FROM_EMPLOYER` veya `COST_FOR_OWN_JOB`. |
| `record_date` | TEXT DATE | Evet | Çalışma tarihi. |
| `employer_id` | TEXT FK | Koşullu | Gelir yönünde `employers.id`; gider yönünde boş. |
| `job_id` | TEXT FK | Koşullu | Gider yönünde `jobs.id`; gelir yönünde isteğe bağlı (başkasının işi için iş adı referansı gerekirse). |
| `work_location` | TEXT | Evet | Nerede çalışıldı. |
| `notes` | TEXT | Hayır | Günlük not. |
| `created_at` | INTEGER | Evet | Kayıt zamanı. |

**`daily_wage_lines` — her kişi için ayrı yevmiye satırı**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Kişi satırı. |
| `record_id` | TEXT FK | Evet | `daily_wage_records.id`. |
| `person_id` | TEXT FK | Evet | `persons.id`; `is_me` bu kişiden okunur. |
| `day_kind` | TEXT ENUM | Evet | `FULL`, `HALF`, `CUSTOM`. |
| `day_factor_bps` | INTEGER | Evet | Gün katsayısı; 10.000 = 1 gün, 5.000 = yarım gün. Özel gün için kullanıcı girer. |
| `daily_rate_kurus` | INTEGER | Evet | Kişiye özel günlük ücret. |
| `earned_amount_kurus` | INTEGER | Evet | Günlük ücret × gün katsayısı; kuruşa yuvarlanmış kayıt anı tutarı. |
| `counts_as_project_cost` | INTEGER BOOL | Evet | `person.is_me=true` ise daima `false`; diğer kişilerde gider yönünde `true`. Kullanıcının kendi emeği maliyete eklenmez. |
| `note` | TEXT | Hayır | Kişi satırına özel not. |

**`daily_wage_work_categories` — yevmiye kaydındaki çoklu iş seçimi**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `record_id` | TEXT FK | Evet | `daily_wage_records.id`. |
| `category_id` | TEXT FK | Evet | `work_categories.id`. |
| `PRIMARY KEY` | `(record_id, category_id)` | Evet | Çoktan çoğa ilişki. |

#### F. Yevmiye gelir tahsilatı ve toplu dağıtım

**`wage_collections` — işverenden gelen ödeme olayı**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Tahsilat olayı. |
| `record_id` | TEXT FK | Evet | `daily_wage_records.id`; yalnızca gelir yönü. |
| `payment_mode` | TEXT ENUM | Evet | `DIRECT_TO_PERSON` (kişiye ayrı) veya `BULK_TO_ME` (toplu bana verildi). |
| `payment_date` | TEXT DATE | Evet | İşverenin ödeme tarihi. |
| `total_amount_kurus` | INTEGER | Evet | Bu ödeme olayının toplamı. |
| `note` | TEXT | Hayır | Ödeme notu. |

**`wage_collection_allocations` — tahsilatın hangi kişi satırına ait olduğu**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Dağılım kimliği. |
| `collection_id` | TEXT FK | Evet | `wage_collections.id`. |
| `wage_line_id` | TEXT FK | Evet | `daily_wage_lines.id`. |
| `allocated_amount_kurus` | INTEGER | Evet | Bu kişiye ait tahsil edilen tutar. Kısmi olabilir. |

**Kurallar:** `DIRECT_TO_PERSON` modunda her ödeme olayı tek kişi satırına bağlanır; farklı günlerdeki ödemeler ayrı satırlardır. `BULK_TO_ME` modunda tek tahsilat olayı birden fazla kişi satırına dağıtılabilir. Tahsilat toplamı, dağılım satırlarının toplamına eşit olmalıdır.

**`wage_distributions` — kullanıcının toplu aldığı paradan diğer kişilere dağıttığı tutarlar**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Dağıtım ödemesi. |
| `collection_allocation_id` | TEXT FK | Evet | `wage_collection_allocations.id`; toplu tahsilatla ilişki. |
| `payment_date` | TEXT DATE | Evet | Kişiye para verildiği tarih. |
| `amount_kurus` | INTEGER | Evet | Ödenen tutar; kısmi ödeme olabilir. |
| `note` | TEXT | Hayır | Elden/havale/not. |

#### G. Kendi işinde işçi çalıştırma ödemeleri

**`daily_wage_cost_payments` — kullanıcının işçiye yaptığı ödeme**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `id` | TEXT PK | Evet | Ödeme kimliği. |
| `wage_line_id` | TEXT FK | Evet | `daily_wage_lines.id`; yönü `COST_FOR_OWN_JOB` olmalı. |
| `payment_date` | TEXT DATE | Evet | Ödeme tarihi. |
| `amount_kurus` | INTEGER | Evet | Ödenen tutar; kısmi ödeme desteklenir. |
| `method` | TEXT ENUM | Hayır | Nakit, havale, diğer. |
| `note` | TEXT | Hayır | Ödeme notu. |

#### H. Uygulama ayarları

**`app_settings` — tek kullanıcı ayarları**

| Alan | Tip | Zorunlu | Açıklama / ilişki |
|---|---|---:|---|
| `key` | TEXT PK | Evet | Ayar anahtarı. |
| `value` | TEXT | Evet | JSON veya basit değer. PIN özeti gibi hassas değerler burada düz metin tutulmaz. |
| `updated_at` | INTEGER | Evet | Son değişiklik. |

### 6.3. İlişki özeti

- Bir müşteri → birçok iş (`customers 1—N jobs`).
- Bir iş → birçok tahsilat (`jobs 1—N job_payments`).
- Bir iş ↔ çok iş kalemi (`jobs N—N work_categories`, `job_work_categories` üzerinden).
- Bir iş → birçok kişi ataması ve taşeron anlaşması.
- Bir taşeron anlaşması → birçok taşeron ödemesi ve sıfır/birçok malzeme kalemi.
- Bir yevmiye kaydı → birçok kişi satırı ve birçok iş kalemi.
- Bir gelir yevmiyesi → birçok işveren tahsilatı; her tahsilat bir veya daha fazla kişi satırına dağıtılabilir.
- Toplu alınan kişi payı → sıfır/birçok sonradan dağıtım ödemesi.
- Gider yevmiyesindeki kişi satırı → birçok kısmi işçi ödemesi.
- `persons.is_me=true` yalnızca bir kişide bulunur; benim payım tüm raporlarda bu işarete göre hesaplanır.

## 7. Matematik sistemi ve örnek hesaplar

### 7.1. İşveren/müşteri alacağı

`İşten kalan alacak = Anlaşılan iş tutarı − geçerli tahsilatların toplamı`

Örnek: 150.000,00 TL anlaşma, 10.000,00 TL ve 25.000,00 TL tahsilat → toplam tahsilat 35.000,00 TL; kalan alacak 115.000,00 TL.

Fazla tahsilat olursa sistem negatif bakiyeyi gizlemez; “fazla tahsilat / müşteriye iade veya sonraki işe aktarım” olarak gösterir.

### 7.2. Taşeron bakiyesi

`Taşerona kalan nakit ödeme = Anlaşılan tutar − taşerona yapılan ödemeler − bakiyeden düşülecek malzeme/avanslar`

Örnek: 10.000,00 TL anlaşma, 2.000,00 TL taşeron ödemesi, 5.000,00 TL taşeron hesabına mahsup edilen malzeme → kalan nakit ödeme 3.000,00 TL.

Malzeme davranışı iki seçeneklidir ve aynı kayıtta iki kez sayım yapılamaz:

- `DEDUCT_FROM_SUBCONTRACT`: 10.000 TL sözleşme, 2.000 TL ödeme ve 5.000 TL malzeme mahsup → taşerona kalan 3.000 TL; proje maliyetine sözleşme tutarı olan 10.000 TL eklenmiştir, 5.000 TL tekrar eklenmez.
- `SEPARATE_JOB_EXPENSE`: 10.000 TL işçilik-only sözleşme, 2.000 TL ödeme ve 5.000 TL malzeme gideri → taşerona kalan 8.000 TL; proje maliyeti 15.000 TL (10.000 + 5.000).
- Kayıt başına seçenek değiştirilebilir; bir malzeme kaydı iki davranışta birden yer alamaz.

### 7.3. Yevmiye gelir — başkasının yanında çalıştım

Her kişi satırı:

`Kişinin yevmiye kazancı = Günlük ücreti × gün katsayısı`

Örnek: Ben 1.500 TL tam gün, Ali 1.000 TL yarım gün, Mehmet 1.200 TL tam gün.

- Benim payım: 1.500 TL.
- Ali'nin payı: 500 TL.
- Mehmet'in payı: 1.200 TL.
- Toplam kişi sayısı: 3.
- Toplam yevmiye: 3.200 TL.
- Benim dışımdaki kişilerin toplamı: 1.700 TL.

**Benim payım formülü:** `SUM(earned_amount_kurus WHERE person.is_me = true)`.

#### İşveren herkese ayrı ödeme yaptıysa

Her kişi için `DIRECT_TO_PERSON` tahsilatı açılır. Kişinin kalan alacağı = hak ettiği tutar − kendi adına işverenden tahsil edilen toplam. Kullanıcı başkalarının parasını dağıtmakla yükümlü olmaz.

#### İşveren toplam parayı bana verdiyse

Tek `BULK_TO_ME` tahsilatı ve kişi başına tahsilat dağılımı girilir. Kullanıcının kendi payı kendisinin geliri olarak görünür. Diğer kişilerin toplu tahsil edilmiş ancak henüz dağıtılmamış tutarları “Dağıtılacak para / benim başkalarına borcum” olarak gösterilir.

`Kişiye dağıtılacak kalan = Toplu tahsilat içinde o kişiye ayrılan tutar − o kişiye daha önce yapılan dağıtım ödemeleri`

Bu tutar, işverenin hâlâ ödemediği alacakla karıştırılmaz:

- **İşverenden kalan:** Kişinin hak ettiği tutar − işveren kaynaklı doğrudan veya toplu tahsilat dağılımı.
- **Benim dağıtmam gereken:** Yalnızca toplu olarak bana tahsil edilmiş diğer kişi payı − o kişiye yaptığım dağıtımlar.

### 7.4. Yevmiye gider — kendi işimde işçi çalıştırdım

`İşçi yevmiye gideri = Günlük ücret × gün katsayısı`

`İşçiye kalan borç = Hak ettiği toplam − işçiye yaptığım ödeme kayıtlarının toplamı`

Örnek: Ali 1.200 TL tam gün, Mehmet 1.000 TL yarım gün → toplam işçilik gideri 1.700 TL. Ali'ye 700 TL ve Mehmet'e 500 TL ödeme yapıldıysa kalan işçi borcu 500 TL'dir. Bu kayıt, başkasının yanında kazanılan yevmiye gelirinden tamamen ayrıdır.

### 7.5. Proje tahmini kârı

`Proje tahmini kârı = İş anlaşma bedeli − taşeron anlaşma toplamları − kendi işindeki işçi yevmiyesi maliyeti − ilave/genel malzeme giderleri − diğer proje giderleri`

Dikkat:

- `SEPARATE_JOB_EXPENSE` malzeme tutarı proje maliyetine eklenir ve taşeron bakiyesini değiştirmez.
- `DEDUCT_FROM_SUBCONTRACT` malzeme tutarı taşeron bakiyesinden düşer, proje maliyetine ayrıca eklenmez.
- `persons.is_me=true` olan kişinin kendi işindeki emeği proje maliyetine hiçbir zaman eklenmez; bu kural kullanıcı arayüzünden değiştirilemez.
- Taşerona henüz ödeme yapılmamış olması proje maliyetini ortadan kaldırmaz. Proje kârı tahakkuk eden iş/maliyet bazında; nakit akışı ise gerçekten giren/çıkan para bazında raporlanır.

Örnek: 150.000 TL iş bedeli; 25.000 TL taşeron anlaşması; 12.000 TL işçi yevmiyesi; 18.000 TL ilave malzeme ve 5.000 TL diğer gider → tahmini proje kârı 90.000 TL.

### 7.6. Genel tahmini çalışma sonucu

Kullanıcının iki farklı çalışma biçimi tek bir “yevmiye gideri” altında birleştirilmez. Genel tahmini çalışma sonucu şu şekilde okunur:

`Genel tahmini çalışma sonucu = Kendi işlerimin tahmini proje kârları + başkasının yanında çalıştığım kayıtlardaki benim yevmiye hak edişlerim − işlere bağlanmamış genel giderler`

Bu hesapta yalnızca `persons.is_me=true` olan kişinin dış yevmiye satırları gelir kabul edilir. Diğer kişilerin payları kullanıcı kazancı değildir. Kendi işinde çalıştırılan işçilerin yevmiyesi ise ilgili projenin maliyetidir. Genel giderler, proje maliyetine zaten eklenmiş bir giderse ikinci kez çıkarılmaz.

Bu toplam, seçili işler ve kayıtların tamamı için tahmini/gerçekleşmiş çalışma sonucudur; aylık nakit hareketi ile aynı şey değildir. Bir işin toplam sözleşme bedelini hangi aya gelir olarak dağıtacağımızı belirleyecek hakediş aşamaları tutulmadığından, aylık raporda proje kârını aylara bölerek yapay bir kâr üretmeyiz. Bunun yerine proje kârını iş bazında; aylık raporda ise tarihine göre tahsilat, ödeme ve yevmiye hak edişlerini ayrı gösteririz.

### 7.7. Dönem net nakit hareketi

Proje tahmini kârı ile aylık nakit hareketi aynı değildir. Aylık nakit raporu, o ay gerçekten tahsil edilen ve ödenen hareketleri kullanır:

`Dönem net nakit = Müşteri tahsilatları + benim dış yevmiye payı tahsilatlarım − taşeron ödemeleri − işçi ödemeleri − malzeme alımları − diğer gider ödemeleri`

Toplu yevmiye tahsilatında diğer kişilerin payı benim kazancım olarak yazılmaz; o tutar dağıtılacak emanet bakiyesi olarak ayrı gösterilir. Başkasına ait paranın bana gelmesi, benim kârımı artırmaz.

**Rapor ayrımı:** Proje bazında “tahmini kâr”; ay/yıl bazında “tahsilat, ödeme, bekleyen alacak/borç ve net nakit”; kişi bazında “hak edilen, tahsil edilen ve dağıtılacak” ayrı alanlar olarak gösterilir. Böylece aynı gelir iki kez sayılmaz.

## 8. Para girişi biçimlendirme kuralları

### Görüntü örnekleri

| Kullanıcının girişi | Alanın gösterimi | Veritabanı |
|---|---|---:|
| `1000` | `1.000` | `100000` kuruş |
| `1500000` | `1.500.000` | `150000000` kuruş |
| `1250,50` | `1.250,50` | `125050` kuruş |
| `1.250,50` yapıştırma | `1.250,50` | `125050` kuruş |

### Compose uygulama yaklaşımı

- Compose'un state tabanlı `TextFieldState` yapısı kullanılacaktır.
- `InputTransformation`, yalnızca rakam ve tek bir ondalık virgül kabul ederek hatalı karakterleri engeller.
- `OutputTransformation`, kullanıcı metninin saklanan ham değerini değiştirmeden binlik noktalarını ekler. Compose'un bu dönüşümü imleç konumunu eşleme kodunu geliştiricinin ayrıca yazmasını gerektirmeyecek şekilde destekler.
- Kullanıcı yazarken ham metin korunur; her tuş vuruşunda metni baştan değiştirmek ve imleci sona taşımak yapılmaz.
- Türkçe girişte virgül ondalık ayracıdır; nokta binlik ayıracıdır. Panodan `1.250,50` gibi yapıştırmalar normalize edilir.
- Veritabanına `Long` kuruş değeri yazılır. `Double` kullanılmaz; böylece kayan nokta yuvarlama hataları önlenir.
- Tüm tutar alanları aynı `MoneyInput` bileşenini ve aynı formatlayıcıyı kullanır.
- Geçersiz/boş alan kaydedilmez; negatif tutar girişi yerine işlem türü (tahsilat/ödeme/iadeye ilişkin hareket) seçilir.

Resmî Compose metin alanı dokümanı, `TextFieldState`, `InputTransformation` ve `OutputTransformation` kullanımını ve dönüşümde imleç konumunun yönetimini açıklar: [Compose state-based text fields](https://developer.android.com/develop/ui/compose/text/user-input).

## 9. Ana sayfa, raporlar, arama ve sıralama

### Ana sayfa kartları

1. **Aktif İşler:** Devam eden şantiye sayısı.
2. **Müşterilerden Alacak:** Aktif işlerdeki toplam kalan alacak.
3. **Bu Ay Benim Yevmiyem:** Başkasının yanında çalıştığınız kayıtlarda `is_me=true` satırlarının hak edişi ve tahsilatı.
4. **Taşeronlara Kalan:** Taşeron anlaşmalarından kalan ödeme.
5. **İşçilerime Kalan:** Kendi işinizde çalışan kişilere kalan yevmiye borcu.
6. **Dağıtılacak Yevmiye:** İşverenin toplu olarak size verdiği ve diğer kişilere henüz dağıtılmamış tutar.
7. **Son Hareketler:** En son tahsilat, ödeme, malzeme ve yevmiye kayıtları.

Ana sayfada aynı türdeki bütün borçlar tek bir “borç” kartında karıştırılmaz. “İşveren bana borçlu”, “ben işçiye borçluyum” ve “başkasına dağıtmam gereken para” farklı etiketlerle gösterilir.

### Raporlar

| Rapor | Filtreler | Gösterilecek ölçüler |
|---|---|---|
| İş raporu | İş, müşteri, durum, tarih | Anlaşma bedeli, tahsilat, kalan, maliyet kalemleri, tahmini kâr. |
| Taşeron raporu | Kişi, iş, tarih | Anlaşma türü, ücret, ödemeler, mahsup malzeme, kalan nakit borç. |
| Malzeme raporu | İş, kategori, taşeron, tarih | Malzeme adı, tarih, miktar, tutar, muhasebe türü. |
| Kişi yevmiye raporu | Kişi, gelir/gider, ay/yıl | Gün sayısı, hak edilen, tahsil edilen/ödenen, kalan, benim payım. |
| İşveren raporu | İşveren, ay/yıl | Benim ve diğer kişilerin hak edişleri, işveren tahsilatı, kalan alacak. |
| İşçi borç raporu | Kişi, iş, dönem | Kendi işimde çalıştırdığım kişinin toplam hak edişi, ödemeler ve kalan borç. |
| Aylık/yıllık özet | Dönem | Müşteri tahsilatı, dış yevmiye payım, taşeron/işçi/malzeme/diğer ödemeler, net nakit. |

### Arama/filtre/sıralama

- Tek arama kutusu iş adı, müşteri, adres, işveren, kişi ve taşeron adına göre arar.
- Liste filtreleri: tarih aralığı, durum, gelir/gider yönü, ödeme durumu, işveren, iş ve kişi.
- Varsayılan sıralama: en yeni kayıt en üstte; işler için aktifler önce.
- Raporlarda tarih aralığı hızlı seçimleri: Bu ay, geçen ay, bu yıl, geçen yıl ve özel aralık.
- Kişi ve işveren isimleri kayıt sırasında rehberden seçilir; yeni isim eklemek aynı formdan mümkündür.

## 10. Ayarlar sayfası — tam harita

Ayarlar ekranı kategori başlıkları ve üstte sabit arama alanıyla çalışır. Arama “PIN”, “yedek”, “renk”, “iş kalemi” gibi sözcüklerle ilgili ayarı doğrudan bulur.

| Grup | Ayarlar |
|---|---|
| **Görünüm** | Tema: Açık / Koyu / Sistemi takip et; vurgu rengi; yazı boyutu: Küçük / Standart / Büyük; kart yoğunluğu; ana sayfa kart sırası; para ve bakiye gösterim biçimi. |
| **Hareket** | Animasyon yoğunluğu: Tam / Azaltılmış / Kapalı; dokunsal geri bildirim aç/kapat; sistem animasyon azaltma tercihini takip et. |
| **Dil ve biçim** | Dil Türkçe (sabit); para birimi TL (sabit); binlik `.` ve ondalık `,`; tarih `gg.aa.yyyy`; haftanın ilk günü; yuvarlama: kuruş hassasiyeti. |
| **Varsayılanlar** | Yeni iş varsayılan durumu; varsayılan iş kalemi; varsayılan yevmiye yönü; varsayılan günlük ücret (kişi bazında son kullanılan ücret önerisi); varsayılan ödeme yöntemi. |
| **İş kalemleri** | Kalem ekle/düzenle/arşivle; grup oluştur; sıralama; varsayılan seçili kalemler. |
| **Rehber** | Kişiler, işverenler ve müşteriler; “Ben” kişisini seç; varsayılan kişi sırası; pasif kişileri gizle. |
| **Bildirimler** | Gün sonu yevmiye hatırlatması; bekleyen alacak/borç hatırlatması; haftalık özet; hatırlatma saati. Bildirimler isteğe bağlı ve cihaz içinde çalışır. |
| **Güvenlik** | PIN oluştur/değiştir; parmak izi/biometri aç/kapat; uygulama arka plana geçince kilitleme süresi; başarısız PIN denemelerinde bekleme; hassas tutarları ekran görüntüsünde gizleme seçeneği. |
| **Yedekleme / geri yükleme** | Tek dokunuşla yedek al; dosya seçerek geri yükle; geri yükleme öncesi mevcut veriyi koruma amaçlı yedekle. |
| **Dışa aktarma** | PDF rapor; Excel uyumlu XLSX; CSV; tarih aralığı; seçili iş/kişi; dosya adlandırma tercihi. |
| **Veri yönetimi** | İptal edilmiş kayıtları görüntüle; arşivlenen iş/kişi kayıtları; veri bütünlüğü kontrolü; tüm verileri sıfırla (PIN ve iki aşamalı onay). |
| **Liste tercihleri** | İş kartı görünümü; son kullanılan filtreleri hatırla; varsayılan sıralama; tamamlanan işleri gizle/göster. |
| **Hakkında** | Uygulama sürümü, veritabanı sürümü, lisanslar, gizlilik ilkesi, destek/geri bildirim notu. |

## 11. Yedekleme, geri yükleme, dışa aktarma ve güvenlik

### 11.1. SQLCipher gerekli mi?

**Net karar: SQLCipher kullanılmayacak.** Uygulama tek cihaz/tek kullanıcı içindir; veri Room/SQLite ile Android uygulama özel alanında saklanır. SQLCipher bu ilk sürümde native kitaplık, Room entegrasyonu, anahtar üretimi/saklama/kurtarma ve yedek dosyası şifreleme akışlarını büyütür. Kullanıcının istediği sade yedek al/geri yükle akışı için bu karmaşıklık gerekli görülmemiştir.

Risk sınırı: PIN/biometri uygulama arayüzünü korur; SQLite dosyasını ayrıca şifrelemez. Cihaz kilidi kullanılmalı, telefon root edilmemeli ve yedek dosyası güvenli konumda tutulmalıdır. SQLCipher ileride ayrı bir güvenlik gereksinimi oluşursa yeniden değerlendirilebilir; mevcut mimaride zorunlu bağımlılık değildir.

### 11.2. Yalnızca yerel veri ilkesi

- Uygulamada `INTERNET` izni bulunmaz; analitik, reklam, uzaktan hata raporlama ve bulut SDK'sı eklenmez.
- Android Auto Backup bulut aktarımı kapatılır. Cihazdan cihaza otomatik geri yükleme de uygulama politikasına uygun şekilde sınırlandırılır.
- Kullanıcının kendi başlattığı şifreli `.mja` yedeği, telefon dışına çıkarılabilecek tek tam veri taşıma yöntemidir.
- Kullanıcı PDF/XLSX dışa aktarımında dosyanın kendisinin de telefondan çıkabileceğini açıkça bilir.

### 11.3. PIN ve biyometri

- PIN 6 haneli veya daha güçlü kullanıcı seçimi; kaba kuvvet denemelerine karşı gecikmeli kilit.
- PIN düz metin saklanmaz; salt + güvenli özet yöntemi kullanılır.
- Biyometri, Android BiometricPrompt ile açılır; cihazda biyometri yoksa PIN kullanılabilir.
- Uygulama arka plana geçince kilitlenme süresi ayarlanabilir: hemen, 30 saniye, 1 dakika.
- Telefonun ekran kilidi önerilir. Uygulama PIN'i, cihazın sistem kilidinin yerine geçmez.

### 11.4. PDF ve Excel dışa aktarma

- PDF: seçilen tarih aralığına göre okunaklı başlık, toplam, alt toplam ve sayfa numarası.
- XLSX: iş/ödeme/taşeron/yevmiye satırlarını ayrı sayfalara yazan Excel çalışma kitabı.
- XLSX için büyük ve ağır bir elektronik tablo motoru yerine, gerekli hücre/tablo stillerini üreten küçük OOXML yazıcısı değerlendirilecektir; Excel ve LibreOffice uyumluluk testinden geçmeden yayınlanmaz.
- CSV, ek alternatif olarak sunulabilir; Türkçe Excel uyumu için UTF-8 BOM ve uygun ayırıcı kullanılmalıdır.
- PDF/XLSX dosyaları yalnızca kullanıcının seçtiği konuma kaydedilir; otomatik gönderim yapılmaz.

## 12. Kod mimarisi ve kütüphaneler

### Mimari yaklaşım

Temiz ve test edilebilir üç ana katman:

1. **Sunum (Presentation):** Jetpack Compose ekranları, UI state ve ViewModel.
2. **İş mantığı (Domain):** Bakiye, kâr, kişi payı ve ödeme dağıtımı hesapları; saf Kotlin fonksiyonları ve kullanım senaryoları.
3. **Veri (Data):** Room/SQLite, DAO, repository, şifreleme, yedekleme ve dışa aktarma.

Hesaplama kodu UI bileşenlerinin içine yazılmaz. Aynı formüller birim testleriyle doğrulanabilir.

### Önerilen klasör yapısı

```text
mobil-ajanda/
├── app/
│   ├── src/main/
│   │   ├── java/.../mobilajanda/
│   │   │   ├── app/                 # Uygulama, navigasyon, başlangıç
│   │   │   ├── core/
│   │   │   │   ├── design/          # Renk, tipografi, bileşenler, tema
│   │   │   │   ├── money/            # TL biçimleme ve kuruş dönüştürme
│   │   │   │   ├── security/         # PIN, Keystore, biyometri
│   │   │   │   ├── backup/           # Tek dosyalı yedek/geri yükleme
│   │   │   │   └── export/           # PDF, XLSX, CSV
│   │   │   ├── data/
│   │   │   │   ├── local/            # Room Entity, DAO, Database
│   │   │   │   ├── migration/        # Sürümler arası geçişler
│   │   │   │   └── repository/       # Veri erişim uygulamaları
│   │   │   ├── domain/
│   │   │   │   ├── model/            # İş, kişi, yevmiye modelleri
│   │   │   │   ├── calculation/      # Kâr/bakiye/yevmiye hesapları
│   │   │   │   └── usecase/          # İş akışları
│   │   │   └── feature/
│   │   │       ├── dashboard/
│   │   │       ├── jobs/
│   │   │       ├── subcontractors/
│   │   │       ├── materials/
│   │   │       ├── wages/
│   │   │       ├── contacts/
│   │   │       ├── reports/
│   │   │       └── settings/
│   │   └── res/                      # İkon, adaptive icon, tema kaynakları
│   ├── src/test/                     # Saf Kotlin birim testleri
│   └── src/androidTest/              # Compose UI, Room ve cihaz testleri
├── gradle/
├── .github/workflows/                # Test, APK derle, imzala, Release
├── docs/                             # Şema, sürüm notları, mimari belgeler
└── README.md
```

### Kütüphaneler

| Araç/kütüphane | Kullanım | Neden |
|---|---|---|
| Kotlin | Ana dil | Android uygulaması için yerel dil. |
| Jetpack Compose + Material 3 temeli | UI | Deklaratif, test edilebilir ekranlar; tasarım sistemini özelleştirmeye uygun. |
| Room | Yerel veritabanı | SQLite üzerinde derleme zamanı sorgu kontrolü ve migration. |
| Kotlin Coroutines + Flow | Asenkron iş ve veri akışı | Veritabanı değişince ekranın güncellenmesi; uzun işlerin UI'ı kilitlememesi. |
| ViewModel | Ekran durumu | Ekran döndürme/yeniden oluşturma sırasında UI state yönetimi. |
| AndroidX Navigation Compose | Sayfa akışı | Tipli ve tek merkezli gezinme. |
| Android Keystore + BiometricPrompt | Anahtar koruma ve uygulama kilidi | PIN/biometri ve anahtar yönetimi. |
| JUnit | Birim testleri | Hesaplama ve formatlama testleri. |
| Compose UI Test | Arayüz testi | Kullanıcı etkileşimlerini otomatik kontrol. |
| Android PdfDocument | PDF | Basit rapor PDF'lerini yerel API ile üretme. |
| Kotlin ZIP/XML yardımcıları | XLSX | Excel OOXML dosyasını kontrollü ve küçük kapsamda üretme. |

**Animasyon yaklaşımı:** Gereken hareketler Compose'un kendi API'leriyle geliştirilecek; ek çalışma zamanı bağımlılıkları ancak belirgin bir fayda sağlarsa eklenecek.

## 13. GitHub Actions, APK derleme ve imzalama planı

### Depo ve erişim

- Depo adı: `mobil-ajanda`.
- Depo görünürlüğü: **Private**.
- Kaynak kod, belgeler, workflow ve release notları bu depoda tutulur.
- Erişim yalnızca depo sahibi ve kullanıcının açıkça yetkilendirdiği hesaplarda bulunur. Private depo, GitHub hizmet sağlayıcısının altyapısına erişimini ortadan kaldırmaz.

### Paket adı ve güncelleme uyumluluğu

- `applicationId` ilk dağıtılan APK'dan önce kesinleştirilecek ve kalıcı tutulacaktır.
- Her sürümde aynı paket adı ve aynı imza sertifikası kullanılır.
- Her yeni APK'da `versionCode` bir öncekinden büyük olur; `versionName` kullanıcıya görünen sürümdür.
- Böylece Android, aynı imza ile gelen daha yüksek sürümlü APK'yı mevcut uygulamanın üzerine kurabilir; uygulama veritabanı korunur ve Room migration çalışır.
- İmza anahtarı kaybolursa aynı uygulamayı güncellemek ciddi biçimde zorlaşır; yeni sertifikayla APK mevcut kurulumun üstüne kurulamaz. Kullanıcı verisi yedeklenmemişse ayrıca veri kaybı riski oluşur.

### İmzalama anahtarı koruması

- Release imza anahtarı bir kez oluşturulur.
- Keystore ve parolalar repoya açık dosya olarak eklenmez.
- GitHub Actions repository secrets kullanılır: `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- Workflow bu gizli değerleri yalnızca korumalı `main` veya sürüm etiketi bağlamında okur. Pull request derlemeleri imzalı release üretmez.
- Secret değerleri Actions loglarına yazdırılmaz; imzalama adımı başarısızsa işlem durur.
- Ek kurtarma riski: GitHub hesabına veya secret'lara erişim kaybedilirse imzalama anahtarını kurtarmak sorun olabilir. Bu yüzden anahtarın şifreli ikinci kopyası, kullanıcı tarafından kontrol edilen güvenli bir yedek konumunda saklanmalıdır. “Hiçbir koşulda anahtar kaybolmaz” garantisi verilemez.

### Workflow akışı

1. Kod ana dala alınır veya sürüm etiketi oluşturulur.
2. GitHub Actions Gradle wrapper ile derleme ortamını kurar.
3. Birim testleri, Compose UI testleri ve migration testleri çalışır.
4. APK release derlemesi yapılır.
5. Release anahtarıyla imzalanır; imza doğrulaması yapılır.
6. APK, sürüm notlarıyla birlikte private repository Releases bölümüne eklenir.
7. Başarısız testte yayın adımı çalışmaz.

Önerilen tetikleme: Her değişiklikte hızlı test; sürüm etiketi veya onaylı ana dal birleştirmesinde imzalı Release APK. İstenirse ana daldaki her önemli sürüm için de ön sürüm Release yapılır.

GitHub'ın Free planı için fiyatlandırma sayfası aylık 2.000 Actions dakika kotası gösteriyor; private depo kullanımı, runner türü ve hesabın güncel planına göre ücretlendirme/limit kontrolü yapılmalıdır. Bu nedenle “sınırsız ve ücretsiz” varsayımı yapılmaz: [GitHub fiyatlandırma](https://github.com/pricing) ve [Actions kullanım/billing dokümanı](https://docs.github.com/en/actions/concepts/billing-and-usage). Secret yönetimi için: [GitHub Actions secrets](https://docs.github.com/en/actions/concepts/security/secrets).

## 14. İkon konseptleri, test planı ve riskler

### Üç ikon yönü

1. **Defter + Profil:** Yuvarlatılmış kare içinde açık bir defter formu; sayfaların ortasından geçen CD/UD metal profil çizgisi. “Ajanda + inşaat”ı tek sembolde anlatır.
2. **Mührü Basılmış M:** İki dikey profilin birleşmesiyle oluşan geometrik `M`; alt köşede küçük onay/işaret çizgisi. Küçük uygulama boyutunda güçlü siluet verir.
3. **Metraj Karesi:** İç içe iki ölçü karesi, bir köşede kıvrılmış defter sayfası ve merkezde nokta. İş hesabı ve proje defterini çağrıştırır.

Seçilen ikon Android adaptive icon için foreground/background katmanlarına ayrılır; ayrıca Android temalı ikon için tek renkli monochrome sürüm hazırlanır. Gerekli yoğunluk boyutları Android kaynaklarına eklenir. İkon, konsept seçilmeden sabitlenmez.

### Test planı

| Alan | Test senaryoları |
|---|---|
| Para formatı | `1000`, `1500000`, `1250,50`, `1.250,50`, silme, ortadan düzenleme, yapıştırma, boş değer, iki virgül ve aşırı uzun sayı. |
| İş alacağı | Birden çok kısmi tahsilat; fazla tahsilat; iptal edilmiş tahsilatın toplamdan çıkarılması. |
| Taşeron | Sadece işçilik / işçilik+malzeme; birden fazla ödeme; mahsup malzeme; ilave malzeme; negatif/fazla ödeme. |
| Yevmiye gelir | Ben + farklı ücretli kişiler; tam/yarım/özel gün; işverenin herkese ayrı ödemesi; toplu ödeme; kısmi dağıtım; işveren bakiyesi ve benim dağıtım borcumun ayrılması. |
| Yevmiye gider | Aynı gün birden çok işçi; kişi bazında ücret; kısmi işçi ödemesi; kalan işçi borcu; proje maliyetine doğru eklenmesi. |
| `is_me` | Tek bir kayıt `true`; kullanıcı değiştirince bütün “benim payım” raporlarının güncellenmesi; kişi silme/arşivleme kısıtları. |
| Veritabanı | İlk kurulum, her migration zinciri, uygulama güncellemesi, transaction kesilmesi ve veritabanı bütünlük kontrolü. |
| Yedek/geri yükleme | Doğru parola, yanlış parola, bozuk dosya, eski şema sürümü, yeni cihaz, mevcut veriye geri yükleme ve geri dönüş yedeği. |
| PIN/biometri | Doğru/yanlış PIN, deneme beklemesi, biyometri yok, iptal, cihaz kilidiyle geri dönüş, arka plana geçiş. |
| Performans | Uzun iş/yevmiye listesi kaydırma, 60/120 Hz, düşük güç modu, açılış, arama ve filtre. |
| HyperOS | Redmi Note 13 Pro 5G gerçek cihazında arka plan, uygulama kilidi, dosya seçici, bildirim ve pil tasarrufu testleri. |
| Erişilebilirlik | Büyük yazı, yüksek kontrast, ekran okuyucu etiketleri, 48 dp dokunma hedefi. |

### Başlıca riskler ve azaltma planı

- **İmza anahtarı kaybı:** Anahtar ayrı ve güvenli yerde saklanmalı; yedek dosyası düzenli alınmalı.
- **Yanlış yevmiye muhasebesi:** Gelir/gider yönünü zorunlu seçim; kişi ve ödeme satırlarının ayrılması; örnekli birim testleri.
- **Taşeron malzemesinin iki kez maliyete yazılması:** Sadece iki karşılıklı dışlayan davranış vardır; ya taşeron bakiyesinden düşülür ve proje giderine tekrar eklenmez ya da ayrı proje gideridir ve taşeron bakiyesini etkilemez. Her davranış örnekli birim testleriyle doğrulanır.
- **Geri yükleme ile veri silinmesi:** Geri yükleme öncesi otomatik yedek, dosya doğrulama, transaction ve geri alma adımı.
- **Yedek dosyasının kaybı/bozulması:** Dosya bütünlük kontrolü, geri yükleme öncesi emniyet yedeği ve düzenli kullanıcı yedeği hatırlatması.
- **Güncelleme/migration hatası:** Room schema JSON dosyalarını repoda saklama, migration testleri ve her release öncesi test yedeği.
- **HyperOS arka plan kısıtlaması:** Zamanlanmış bildirimlerin kesin zaman garantisi vermediğinin belirtilmesi; ana kayıt akışının arka plan servisine bağımlı olmaması.
- **Aşırı tasarım/animasyon:** Performans testi ve animasyon azaltma seçeneği; bilgi hiçbir zaman animasyona bağlı olmamalı.

## 15. Sürüm yol haritası

Her ana aşama sonunda test edilmiş APK hazırlanması hedeflenir. `v1.0` ilk günlük kullanıma hazır, tam kapsamlı sürümdür.

| Sürüm | İçerik | Kullanıcıya verilecek sonuç |
|---|---|---|
| `v0.1` — Temel | Proje iskeleti, tasarım sistemi, navigasyon, Room veri tabanı, migration düzeni, ayarlar altyapısı, GitHub Actions test derlemesi. | Uygulama açılır; ana sayfa ve temel gezinme çalışır. |
| `v0.2` — İş defteri | Müşteriler, işler, iş kalemi çoklu seçimi, iş tahsilatları, iş detay sayfası. | Bir işi ve kısmi tahsilatlarını baştan sona kaydedebilir. |
| `v0.3` — Taşeron ve gider | Kişi rehberi, işçi/taşeron ataması, taşeron sözleşmeleri, kısmi ödemeler, malzeme ve diğer giderler, mahsup hesapları. | İşin taşeron ve malzeme borçlarını doğru izler. |
| `v0.4` — Çift yönlü yevmiye | Gelir/gider yevmiye türü, kişi satırları, “Ben” işareti, toplu/tekil tahsilat, dağıtım ve işçi ödemeleri. | Kendi yevmiye gelirini ve kendi işindeki işçilik giderini karıştırmadan takip eder. |
| `v0.5` — Raporlar | Ana sayfa göstergeleri, kişi/işveren/iş/ay/yıl raporları, PDF ve XLSX dışa aktarma. | Defter kayıtlarını raporlar ve dosya olarak alır. |
| `v0.9` — Sürüm adayı | Kapsamlı ayarlar, animasyonlar, seçilen ikon, PIN/biometri, açık/koyu tema son kontrolü ve saha testleri. Yedek/geri yükleme ve para biçimi bu aşamadan önce tamamlanmış olur. | V1.0 kapsamındaki bütün kritik kullanım özellikleri tamamlanır; saha testine hazır aday APK. |
| `v1.0` — İlk kararlı sürüm | v0.9 testlerinden geçen tüm özellikler; son hata düzeltmeleri, aynı imza/paket adı, release notları ve veri migration doğrulaması. | Günlük kullanıma hazır, yedeklenebilir ve güncellenebilir sürüm. |
| `v1.1+` | Kullanıcı geri bildirimine göre fiş/fotoğraf, sesli not, gelişmiş filtre, ek hesap araçları. | Yalnızca ihtiyaç duyulan özellikler eklenir; temel hesap yapısı bozulmaz. |

**Önemli:** Koyu tema, yedekleme/geri yükleme, PIN kilidi ve para formatlama v1.0 kapsamındadır. Yol haritasındaki v0.x sürümleri aşamalı geliştirme/test APK'larıdır. İkon konsepti ilk APK öncesi kullanıcıya sunulur; seçilen konsept son teslimde uygulanır.

---

# 16. Metin tabanlı ekran taslakları

Aşağıdaki taslaklar işlev ve hiyerarşi anlatır; seçilecek görsel konseptin nihai piksel tasarımı değildir.

## 16.1. Ana Sayfa

```text
┌──────────────────────────────────────────────┐
│ MOBİL AJANDA                   07.11.2026  ☼  │
│ Günaydın                                      │
│ İşlerinin ve hesaplarının özeti              │
├──────────────────────────────────────────────┤
│ [ + İŞ EKLE ]             [ + YEVMİYE ]       │
├──────────────────────────────────────────────┤
│ AKTİF İŞLER                  MÜŞTERİ ALACAĞI  │
│     4                           115.000 TL    │
├──────────────────────────────────────────────┤
│ BU AY BENİM YEVMİYEM         TAŞERONLARA KALAN│
│     18.500 TL                    22.000 TL    │
├──────────────────────────────────────────────┤
│ DAĞITILACAK YEVMİYE          İŞÇİLERİME KALAN │
│      1.700 TL                     3.500 TL    │
├──────────────────────────────────────────────┤
│ SON HAREKETLER                                │
│ 07.11  Karataş Daire — Tahsilat     +10.000 TL│
│ 06.11  Elektrikçi — Malzeme         - 5.000 TL│
│ 05.11  Ali — İşçi ödemesi           - 1.000 TL│
│                                              │
├──────────────────────────────────────────────┤
│  Ana Sayfa   İşler   Yevmiye   Rapor   Diğer  │
└──────────────────────────────────────────────┘
```

**Ekran notu:** “Dağıtılacak yevmiye” kullanıcıya ait kazanç değildir; toplu tahsil edilmiş diğer kişi payıdır. Bu kartın borç rengi, “Taşerona kalan” kartından ayrı etiketle gösterilir.

## 16.2. İş Detayı

```text
┌──────────────────────────────────────────────┐
│ ‹ İŞLER                    DÜZENLE        ⋮   │
│ YENİ MAHALLE DAİRE TADİLATI                  │
│ Müşteri: Ahmet Yılmaz                         │
│ Adres: Edirne / Merkez                        │
│ Durum: DEVAM EDİYOR                           │
├──────────────────────────────────────────────┤
│ ANLAŞMA BEDELİ       TAHSİL EDİLEN            │
│ 150.000 TL           35.000 TL                │
│ KALAN ALACAK: 115.000 TL                      │
│ [ + TAHSİLAT EKLE ]                            │
├──────────────────────────────────────────────┤
│ İŞ KALEMLERİ                                  │
│ [Alçıpan] [Asma Tavan] [LED] [Boya]           │