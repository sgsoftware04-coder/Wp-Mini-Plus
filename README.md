<p align="center">
  <img src="app/src/main/res/drawable/wp_mini_plus_mark.png" alt="WP Mini Plus logo" width="96">
</p>

<h1 align="center">WP Mini Plus</h1>

<p align="center">
  <b>Bağımsız Android Çoklu Cihaz Mesajlaşma İstemcisi — Jetpack Compose &amp; Rust JNI</b>
</p>

<p align="center">
  <b>Geliştirici:</b> CEZALI 1GENÇ [S-G] ꪜ · SeRHaT GüNeR &nbsp;|&nbsp; <b>Kredi:</b> CEZALI GENÇ (SG)
</p>

<p align="center">
  <a href="https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/latest"><img src="https://img.shields.io/github/v/release/sgsoftware04-coder/Wp-Mini-Plus?label=release&color=25D366" alt="WP Mini Plus release"></a>
  <a href="https://github.com/sgsoftware04-coder/Wp-Mini-Plus/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/sgsoftware04-coder/Wp-Mini-Plus/ci.yml?branch=main&label=CI" alt="CI status"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-BSL--1.0%20%2B%20MIT-blue" alt="License"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+">
</p>

---

**WP Mini Plus**, mevcut çalışan bağlı cihaz mesajlaşma altyapısını koruyarak baştan tasarlanmış; Material 3, **Premium Dark Mode**, **Light Mode** ve **AMOLED Black** temalı bağımsız bir Android istemcisidir.

> [!IMPORTANT]
> **Bağımsız İstemci ve Marka Bildirimi**
> WP Mini Plus bağımsız bir yazılımdır; WhatsApp LLC veya Meta Platforms, Inc. ile resmî bir ortaklığı, sponsorluğu veya yetkili iş birliği bulunmamaktadır. Resmî uygulamanın yanında eşlikçi cihaz olarak çalışır.

---

## Öne Çıkan Özellikler

- **Korunan Çekirdek İşlevler:** QR kod ve telefon numarasıyla cihaz eşleştirme, sohbetler, gruplar, kanallar, durumlar, medya görüntüleme/gönderme, sesli notlar, bildirimler, arka plan servisi (`WaRealtimeService`), gizlilik modları, yerel Room v10 veritabanı, sesli ve görüntülü aramalar.
- **Özgün WP Mini Plus Tasarımı:** Özel adaptive launcher ikonu ve hero banner, açılış ekranı, **İzin Yönetimi Ekranı**, **Güncelleme Merkezi**, **Destek ve Geçiş Merkezi** (`DataMigrationManager`), **Hakkında ve Yasal Bilgiler** (`AboutScreen.kt`).
- **Güvenli GitHub Releases Güncelleme Merkezi:**
  - Yalnızca `https://api.github.com/repos/sgsoftware04-coder/Wp-Mini-Plus/releases/latest` ve `/releases` uç noktalarına **HTTPS** üzerinden bağlanır (gömülü API anahtarı veya GitHub token içermez).
  - İndirilen APK dosyaları için **SHA-256** doğrulaması (`SHA256SUMS.txt` / GitHub `digest`) ve **APK imzalama sertifikası** eşleştirme denetimi yapar.
  - İndirme ilerleme çubuğu, sürüm notları, güncelleme bildirimi, manuel/otomatik sürüm denetimi ve doğrulanan APK'yı güvenli biçimde dışa aktarma (`SAF`) sunar.
- **Veri Dışa / İçe Aktarma (`DataMigrationManager`):** Paket kimliği değişikliği gerekmesi ihtimaline karşı Room veritabanlarını (`wa_ui.db`, `wa_rust.db`) ve ayarları SHA-256 doğrulamalı ZIP paketi olarak yedekleyip geri yükler.
- **Harici Bağlantı ve App Links Yönetimi:** Chrome, Firefox, Edge, uygulama içi WebView ve `link_metadata` Room önbelleği (Coil favicon desteği).

## Geliştirici & İletişim

- **Geliştirici:** CEZALI 1GENÇ [S-G] ꪜ · SeRHaT GüNeR
- **Kredi:** CEZALI GENÇ (SG)
- **E-posta:** `cezali.1genc@gmail.com`
- **Telefon:** `+90 546 856 55 38`
- **Web Sitesi:** https://website-with-animated-background-rzvm.b12sites.com/
- **GitHub Deposu:** https://github.com/sgsoftware04-coder/Wp-Mini-Plus

## Geliştirici Derleme ve CI/CD Kurulumu

### Gereksinimler
- JDK 21, Gradle 9.6.1+
- Android SDK & NDK (`27.0.12077973`)
- Rust (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`)

### Yerel Derleme
```bash
# 1. Rust JNI kütüphanesini derle
bash rustbridge/build-android.sh

# 2. Birim & Robolectric testlerini çalıştır
gradle :app:testDebugUnitTest

# 3. Debug APK üret
gradle assembleDebug
```

### Kalıcı İmzalama İçin GitHub Secrets
`.github/workflows/release.yml` iş akışında sürümlerin aynı anahtarla imzalanması için depo **Settings → Secrets and variables → Actions** altına şu gizli değişkenleri ekleyin:
- `ANDROID_KEYSTORE_BASE64` — Release keystore dosyasının Base64 çıktısı (`base64 -w0 release.jks`)
- `ANDROID_KEYSTORE_PASSWORD` — Keystore parolası
- `ANDROID_KEY_ALIAS` — Anahtar takma adı (varsayılan: `upload`)
- `ANDROID_KEY_PASSWORD` — Anahtar parolası

## Lisans ve Atıflar

- **WP Mini Plus** değişiklikleri ve yeni modüller: [Boost Software License 1.0 (BSL-1.0)](LICENSE)
- **Üst akım (upstream) taban bileşenleri:** [Wupp](https://github.com/hanzalaramz/Wupp) ve [whatsapp-rust](https://github.com/oxidezap/whatsapp-rust) (**MIT License**)
- Tüm üçüncü taraf açık kaynak lisans metinleri [`docs/LEGAL_AND_LICENSES.md`](docs/LEGAL_AND_LICENSES.md) ve uygulama içi **Ayarlar → Hakkında ve Yasal Bilgiler** ekranında yer almaktadır.
