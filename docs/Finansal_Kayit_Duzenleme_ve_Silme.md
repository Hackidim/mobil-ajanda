# Finansal Kayıtları Düzenleme ve Silme

**Karar tarihi:** 07.11.2026  
**Durum:** V1 kapsamına eklendi

## Amaç

Kullanıcı yanlış tutar, tarih, kişi veya açıklamayla bir ödeme/tahsilat kaydettiğinde kaydı düzeltebilmeli; yanlış kaydı da güvenli biçimde silebilmelidir. Bu özellik yalnızca iş tahsilatına değil, uygulamadaki tüm finansal hareketlere tutarlı şekilde uygulanır.

## Kapsam

- İş / müşteri tahsilatları
- Taşeron ödemeleri
- Malzeme ve diğer gider kayıtları
- Yevmiye gelir tahsilatları ve toplu tahsilat dağıtımları
- Kendi işimizde çalışanlara yapılan yevmiye ödemeleri
- Uygulamaya eklenecek diğer ödeme, tahsilat ve masraf hareketleri

## Kullanıcı akışı

1. Hareket listesinde her kayıt için **Düzenle** ve **Sil** seçenekleri bulunur.
2. Düzenle ekranı mevcut tarih, tutar, ilgili iş/kişi ve açıklamayı önceden doldurur.
3. Kaydetmeden önce tutar/tarih doğrulanır; işlem tek bir veritabanı transaction'ı içinde tamamlanır.
4. Sil seçildiğinde tarih, tutar ve ilgili kişi/iş adı gösterilen bir onay penceresi açılır.
5. Silme işlemi geri alınabilir olmalıdır: kayıt normal listelerden ve hesaplamalardan kaldırılır, ancak Ayarlar > İptal Edilen Kayıtlar bölümünde tutulur. Buradan geri yüklenebilir veya kalıcı olarak silinebilir.

## Hesaplama ve veri bütünlüğü

- Kayıt düzenlendiğinde veya silindiğinde müşteri alacağı, taşeron bakiyesi, proje gideri/kârı, işçi bakiyesi, yevmiye alacağı/dağıtım borcu, ana sayfa toplamları ve raporlar ilgili kaynak kayıtlardan yeniden hesaplanır.
- Hiçbir bakiye elle değiştirilerek düzeltilmez; bakiye, geçerli hareketlerin toplamından türetilir.
- Düzenleme ve silme işlemleri mevcut kayıt kimliğini korur; bağlı ilişkiler yanlışlıkla koparılmaz.
- Bir toplu yevmiye tahsilatına bağlı dağıtım ödemeleri varsa, ana tahsilatın tutarı dağıtılmış toplamın altına indirilemez. Dağıtılmış alt kayıtlar varken ana kayıt silinmek istenirse kullanıcıya hangi alt kayıtların önce düzeltilmesi gerektiği açıklanır; sessizce zincirleme silme yapılmaz.
- Bir kaydın silinmesi başka bir borç/alacak kaydını etkiliyorsa etki onay ekranında açıkça gösterilir.
- İşlem başarısız olursa hiçbir parçası kaydedilmez; yarım güncellenmiş bakiye veya kopuk hareket oluşmaz.

## Test kabul kriterleri

- İş tahsilatını düzenleyince kalan müşteri alacağı doğru güncellenir.
- İş tahsilatını silince tahsilat toplamdan çıkar ve kalan alacak geri artar.
- Taşeron ödemesi düzenlenince/silinince taşeron bakiyesi doğru hesaplanır.
- Ayrı gider olarak kaydedilmiş malzeme/masraf düzenlenince/silinince proje maliyeti ve kârı güncellenir; taşeron bakiyesi değişmemesi gereken durumda değişmez.
- Yevmiye tahsilatı ve dağıtım ödemesi düzenlenince/silinince ilgili kişi ve işveren bakiyeleri tutarlı kalır.
- Silinen kayıt normal listelerde ve raporlarda görünmez; iptal edilen kayıtlar alanında bulunur ve geri yüklenebilir.
- Geri yüklenen kayıt tüm ilgili hesaplara yalnızca bir kez dâhil edilir.
- Kayıt zincirindeki geçersiz işlem reddedilir ve kullanıcıya anlaşılır açıklama gösterilir.

## Sürüm

Düzenleme/silme altyapısı, yevmiye ve rapor modülleriyle birlikte tamamlanacak; mevcut ilk sürümdeki verileri koruyacak Room migration ile dağıtılacaktır. Hiçbir güncelleme mevcut kullanıcı verisini silerek uygulanamaz.
