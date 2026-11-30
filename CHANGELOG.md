# Changelog

Tüm önemli değişiklikler bu dosyada belgelenir.

## [0.3.11] - 2026-11-30 — WP Mini Plus (Aşama 2)

### Eklenenler
- **Bağımsız WP Mini Plus Markası ve Özgün Varlıklar:** Özgün `wp_mini_plus_mark` uygulama ikonu (tüm mipmap yoğunlukları + adaptive XML), `img_wp_mini_hero` açılış banner'ı, Light / Dark / AMOLED Black tema çipleri ve güncellenmiş splash ekranı.
- **Güncelleme Merkezi (`UpdateCenterScreen` & `WpUpdateManager`):**
  - Yalnızca `https://api.github.com/repos/sgsoftware04-coder/Wp-Mini-Plus/releases/latest` ve `/releases` uç noktaları.
  - Otomatik ve manuel sürüm kontrolü, indirme ilerleme göstergesi, sürüm geçmişi/notları, güncelleme bildirimi.
  - İndirilen APK için **SHA-256** (`SHA256SUMS.txt` / GitHub `digest`) ve **APK imza sertifikası** doğrulaması.
- **Destek ve Geçiş Merkezi (`SupportCenterScreen` & `DataMigrationManager`):**
  - GitHub hata/öneri/geri bildirim entegrasyonu (`sgsoftware04-coder/Wp-Mini-Plus`), tanılama günlükleri ve SHA-256 doğrulamalı yerel ZIP veri dışa/içe aktarma aracı.
- **İzin Yönetimi Ekranı (`PermissionManagerScreen`):**
  - Bildirimler, medya, mikrofon, kamera, kişiler, konum ve pil optimizasyonu için gerçek zamanlı izin durumu ve izin isteme akışları.
- **GitHub Actions CI/CD:** `.github/workflows/ci.yml` ve `.github/workflows/release.yml` (Rust `cargo check` + Android build, JNI sembol kontrolü, Robolectric testleri, Debug/Release APK, `SHA256SUMS.txt`, kalıcı keystore secret desteği).
- **Derin Bağlantı & Harici Tarayıcı Desteği:** `AndroidManifest.xml` ve `LinkValidator` içine `wpminiplus://` ile GitHub/web intent filtreleri eklendi.

### Korunanlar
- WhatsApp bağlı cihaz protokolü (`rustbridge` / `libwhatsbridge_rs.so`), QR ve telefon numarasıyla eşleştirme, sohbetler, gruplar, kanallar, durumlar, medya, sesli notlar, bildirimler, arka plan senkronizasyonu, gizlilik özellikleri, Room v10 DB ve VoIP aramaları.
- `applicationId = "com.wupp.app"` paket kimliği, mevcut kurulu sürümlerin veri ve yerinde güncelleme uyumluluğunu korumak için kullanıcı onayı beklemek üzere değiştirilmeden korundu.
- Upstream MIT (`hanzalaramz/Wupp`, `oxidezap/whatsapp-rust`) ve hedef BSL-1.0 lisans bildirimleri korundu.
