# WP Mini Plus v0.3.11 Sürüm Notları

**Uygulama Adı:** WP Mini Plus  
**Paket Kimliği (`applicationId`):** `com.wupp.app` *(yerinde güncelleme/veri uyumu için kullanıcı onayı gelene kadar korundu; güvenli geçiş için `DataMigrationManager` eklendi)*  
**Sürüm:** `0.3.11` (`versionCode: 31199`)  
**Hedef GitHub Deposu:** https://github.com/sgsoftware04-coder/Wp-Mini-Plus  
**Geliştirici / Kredi:** CEZALI 1GENÇ [S-G] ꪜ · SeRHaT GüNeR · CEZALI GENÇ (SG)  

---

## Yenilikler (Aşama 2)

### 1. Özgün WP Mini Plus Tasarımı ve Tema Deneyimi
- Özgün `wp_mini_plus_mark` launcher ikonu (adaptive XML + tüm mipmap yoğunlukları) ve `img_wp_mini_hero` açılış banner'ı oluşturuldu; önceki `wupp_logo` referansları kaldırıldı.
- Material 3 **Premium Dark Mode**, **Light Mode** ve **AMOLED Black** hızlı geçişleri ile güncellenmiş splash ekranı eklendi.

### 2. Güncelleme Merkezi (`UpdateCenterScreen` & `WpUpdateManager`)
- Yalnızca `https://api.github.com/repos/sgsoftware04-coder/Wp-Mini-Plus/releases/latest` ve `/releases` uç noktalarına **HTTPS** üzerinden bağlanır (gömülü API anahtarı / token yoktur).
- Otomatik ve manuel sürüm kontrolü, indirme ilerleme göstergesi, sürüm geçmişi/notları, güncelleme bildirimi ve **SHA-256 + APK imza sertifikası** doğrulaması eklendi.

### 3. Destek Merkezi, İzin Yönetimi ve Veri Geçişi
- **SupportCenterScreen:** GitHub hata/öneri/geri bildirim akışı, tanılama günlükleri ve `DataMigrationManager` üzerinden SHA-256 doğrulamalı yerel ZIP yedek dışa/içe aktarma aracı.
- **PermissionManagerScreen:** Bildirim, medya, mikrofon, kamera, kişi rehberi, konum ve pil optimizasyonu yönetimi.
- **AboutScreen:** Geliştirici profili, tıklanabilir iletişim (`mailto:`, `tel:`, web), KVKK/telif/kullanım koşulları, açık kaynak lisansları (BSL-1.0 + MIT), harici bağlantı ve App Links ayarları.

### 4. Korunan Çekirdek Özellikler
- Rust JNI (`rustbridge/` / `libwhatsbridge_rs.so`), QR ve telefon numarasıyla eşleştirme, sohbetler, gruplar, kanallar, durumlar, medya, sesli notlar, bildirimler, arka plan servisi, gizlilik modları, Room v10 DB ve VoIP aramaları eksiksiz korundu.
