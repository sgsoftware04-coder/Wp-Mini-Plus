package com.wa.beastclient.domain.legal

data class DeveloperProfileData(
    val brandTitle: String,
    val roleTitle: String,
    val platformsLine: String,
    val aiLine: String,
    val gamingLine: String,
    val visionLine: String,
    val pipelineLine: String,
    val sloganLine: String,
    val developerCredit: String
)

data class ContactInfoData(
    val email: String,
    val phoneDisplay: String,
    val phoneDialable: String,
    val websiteUrl: String
)

data class LegalParagraphSection(
    val title: String,
    val body: String
)

data class OpenSourceComponent(
    val name: String,
    val version: String,
    val licenseType: String,
    val copyrightNotice: String,
    val sourceUrl: String,
    val category: String
)

data class PolicyComplianceItem(
    val framework: String,
    val statusLabel: String,
    val summary: String
)

object LegalContentRepository {
    val developerProfile = DeveloperProfileData(
        brandTitle = "\uD83D\uDC68\u200D\uD83D\uDCBB CEZALI 1GENÇ [S-G] ꪜ",
        roleTitle = "Yazılım ve Teknoloji Geliştirici",
        platformsLine = "\uD83D\uDCF1 Android • iOS • Web",
        aiLine = "\uD83E\uDD16 Yapay Zeka",
        gamingLine = "\uD83C\uDFAE Oyun • Yazılım • Teknoloji",
        visionLine = "⚡ Fikirleri teknolojiye, kodları projelere dönüştürüyorum.",
        pipelineLine = "FİKİR → KOD → PROJE → GELECEK",
        sloganLine = "\uD83D\uDE80 GELECEĞİ KODLA, SINIRLARI AŞ!",
        developerCredit = "Developer: SeRhAt GüNeR"
    )

    val contactInfo = ContactInfoData(
        email = "cezali.1genc@gmail.com",
        phoneDisplay = "+90 546 856 55 38",
        phoneDialable = "+905468565538",
        websiteUrl = "https://website-with-animated-background-rzvm.b12sites.com/"
    )

    val copyrightPolicyText: String = """
        © 2026 CEZALI 1GENÇ [S-G] ꪜ – Tüm Hakları Saklıdır.

        Bu yazılım ve uygulama, ilgili hak sahiplerine ait özgün içerikler ve bileşenler içerebilir.
        Uygulamaya ait geliştirici tarafından oluşturulan özgün yazılım kodları, tasarımlar, grafikler, arayüzler ve diğer korunan çalışmalar ilgili mevzuat hükümleri çerçevesinde korunmaktadır.
        Üçüncü taraflara ait marka, logo, yazılım, görsel, içerik ve bileşenlerin hakları ilgili sahiplerine aittir.
        İzinsiz kopyalama, çoğaltma, değiştirme, dağıtma, yeniden yayımlama ve ticari kullanım, hak sahibinin izni veya geçerli lisans koşulları kapsamında izin verilmediği sürece yasaktır.
        Açık kaynaklı yazılımlar ve üçüncü taraf bileşenleri kendi lisans hükümlerine tabidir.
        Tüm haklar, ilgili lisans ve mevzuat hükümleri saklı kalmak kaydıyla korunmaktadır.
    """.trimIndent()

    val termsOfUseClauses: List<LegalParagraphSection> = listOf(
        LegalParagraphSection(
            title = "1. Hukuka Uygun Kullanım",
            body = "Uygulama hukuka uygun amaçlarla kullanılmalıdır."
        ),
        LegalParagraphSection(
            title = "2. Yetkisiz Erişim Yasağı",
            body = "Yetkisiz erişim ve kötüye kullanım yasaktır."
        ),
        LegalParagraphSection(
            title = "3. Güvenlik ve Bütünlük",
            body = "Uygulamanın güvenliğini veya çalışmasını bozacak işlemler yapılmamalıdır."
        ),
        LegalParagraphSection(
            title = "4. Üçüncü Taraf Koşulları",
            body = "Üçüncü taraf hizmetlerinin kullanım koşullarına uyulmalıdır."
        ),
        LegalParagraphSection(
            title = "5. Kullanıcı Sorumluluğu",
            body = "Kullanıcı kendi işlemlerinden ve paylaştığı içeriklerden sorumludur."
        ),
        LegalParagraphSection(
            title = "6. Platform Sınırları",
            body = "Uygulamanın teknik özellikleri ilgili platformların sınırlarına tabidir."
        ),
        LegalParagraphSection(
            title = "7. Zorunlu Yasal Haklar",
            body = "Kullanıcıların kanundan doğan zorunlu hakları saklıdır."
        )
    )

    val privacyPolicySections: List<LegalParagraphSection> = listOf(
        LegalParagraphSection(
            title = "1. Toplanan ve İşlenen Veriler",
            body = "WP Mini Plus, bağımsız bir bağlı cihaz (companion) mesajlaşma istemcisi olarak çalışır. Uygulama; yalnızca kullanıcının cihazı üzerinde sohbet mesajları, kişi adları/JID bilgileri, durum güncellemeleri, çağrı geçmişi, yerel medya dosyaları, taslaklar, açılan harici bağlantılara ait başlık/favicon/erişim zamanı meta verileri ve uygulama tercihlerini (tema, gizlilik ayarları, harici bağlantı tercihleri) işler. Geliştirici tarafından yönetilen ayrı bir kullanıcı takip sunucusuna kişisel veri toplanmaz."
        ),
        LegalParagraphSection(
            title = "2. Veri İşleme Amaçları",
            body = "İşlenen veriler yalnızca bağlı cihaz oturumunu sürdürmek, mesajları ve medyaları cihaz içinde önbelleğe almak, sesli/görüntülü görüşmeleri gerçekleştirmek, bildirim göstermek, yerel uygulama kilidini çalıştırmak ve kullanıcının talep ettiği harici bağlantıları başlık/site simgesi önizlemesiyle açmak amacıyla kullanılır."
        ),
        LegalParagraphSection(
            title = "3. Cihaz İzinleri",
            body = "Uygulama, yalnızca ilgili özellik kullanıldığında şu Android izinlerini talep eder: İnternet/Ağ Erişimi (bağlı cihaz oturumu, GitHub sürüm denetimi ve kullanıcının açtığı harici bağlantılar), Bildirimler (yeni mesaj/çağrı ve sürüm uyarıları), Mikrofon ve Kamera (sesli not ve aramalar), Kişiler (isteğe bağlı yerel rehber adı eşleme), Konum (isteğe bağlı konum paylaşımı), Medya/Depolama (fotoğraf, video ve belge gönderimi/kaydı), Biyometrik/Cihaz Kilidi (yerel uygulama kilidi) ve Tam Zamanlı Alarm/Ön Plan Servisi (zamanlanmış mesajlar ve kesintisiz eşitleme)."
        ),
        LegalParagraphSection(
            title = "4. Verilerin Saklanması (Cihaz ve İletişim)",
            body = "Mesaj geçmişi, medya kasası, çıkartmalar, bağlantı meta verileri ve oturum anahtarları yalnızca kullanıcının kendi cihazındaki yerel SQLite / Room veritabanında ve uygulama içi özel depolama alanında tutulur. Geliştirici tarafından işletilen merkezi bir bulut veritabanında kullanıcı verisi depolanmaz."
        ),
        LegalParagraphSection(
            title = "5. Üçüncü Taraflarla Veri Paylaşımı",
            body = "Kullanıcı mesajları ve çağrıları, bağlı cihaz protokolü kapsamında uçtan uca şifreli oturum üzerinden doğrudan ilgili mesajlaşma sunucularıyla haberleşir. Harici bir bağlantı açıldığında ilgili URL kullanıcının seçtiği tarayıcıya veya uygulama içi görüntüleyiciye iletilir ve sayfa başlığı/favicon önbelleği için yalnızca ilgili hedef siteye bağlantı kurulur. Veriler reklam ağlarına veya veri aracılarına satılmaz."
        ),
        LegalParagraphSection(
            title = "6. Analiz ve Çerez Kullanımı",
            body = "WP Mini Plus uygulamasında üçüncü taraf reklam SDK'sı, kullanıcı davranış izleme analitiği veya takip çerezi bulunmamaktadır. Uygulama içi WebView görüntüleyici yalnızca kullanıcının açtığı web sayfasının standart tarama çalışması için geçici web oturumu kullanır."
        ),
        LegalParagraphSection(
            title = "7. Veri Saklama Süreleri",
            body = "Yerel veritabanı ve medya dosyaları kullanıcı tarafından silinene, önbellek temizlenene veya uygulama cihazdan kaldırılana kadar cihazda saklanır."
        ),
        LegalParagraphSection(
            title = "8. Veri Silme Yöntemleri",
            body = "Kullanıcılar Ayarlar > Depolama ve Önbelleği Yönet menüsünden geçici önbelleği temizleyebilir, sohbet kopyalarını veya medya kasasını silebilir, bağlı oturumu kapatabilir ya da Android Uygulama Ayarları üzerinden tüm uygulama verilerini temizleyip uygulamayı kaldırarak cihazdaki tüm verileri kalıcı olarak silebilir."
        ),
        LegalParagraphSection(
            title = "9. KVKK (6698 Sayılı Kanun) Kapsamındaki Haklar",
            body = "6698 sayılı Kişisel Verilerin Korunması Kanunu'nun 11. maddesi uyarınca kullanıcılar; kişisel verilerinin işlenip işlenmediğini öğrenme, işlenmişse bilgi talep etme, işlenme amacını ve amaca uygun kullanılıp kullanılmadığını öğrenme, verilerin silinmesini veya düzeltilmesini isteme ve kanuna aykırı işleme halinde zararın giderilmesini talep etme haklarına sahiptir."
        ),
        LegalParagraphSection(
            title = "10. Veri Sorumlusu ve İletişim Bilgileri",
            body = "Geliştirici ve kredi: CEZALI 1GENÇ [S-G] ꪜ · SeRHaT GüNeR · CEZALI GENÇ (SG)\nE-posta: cezali.1genc@gmail.com\nTelefon: +90 546 856 55 38\nWeb sitesi: https://website-with-animated-background-rzvm.b12sites.com/"
        )
    )

    val thirdPartyServicesSections: List<LegalParagraphSection> = listOf(
        LegalParagraphSection(
            title = "Harici Web Siteleri ve Bağlantılar",
            body = "Uygulama, kullanıcının talebi doğrultusunda harici internet sitelerine ve hizmetlere bağlantı sağlayabilir. Harici internet sitelerinin içerikleri, güvenliği, kullanılabilirliği ve gizlilik uygulamaları ilgili site sahiplerinin sorumluluğundadır."
        ),
        LegalParagraphSection(
            title = "Bağımsız İstemci ve Marka Bildirimi",
            body = "WP Mini Plus tamamen bağımsız bir istemci yazılımıdır; WhatsApp LLC veya Meta Platforms, Inc. ile herhangi bir resmî ortaklığı, sponsorluğu, onayı veya yetkili iş birliği bulunmamaktadır. WhatsApp adı ve ilgili markalar hak sahiplerine aittir."
        ),
        LegalParagraphSection(
            title = "GitHub Kaynak Deposu, Sürüm Kontrolü ve Destek",
            body = "Sürüm güncellemeleri, hata/öneri bildirimleri ve kaynak kodu bağlantıları yalnızca https://github.com/sgsoftware04-coder/Wp-Mini-Plus deposu üzerinden HTTPS ile çalışır. İndirilen APK paketleri SHA-256 özeti ve imzalama sertifikası ile doğrulanır; uygulamanın kendisinde gizli token veya otomatik sessiz yükleme bulunmaz."
        ),
        LegalParagraphSection(
            title = "Marka Hakları ve Beyan Sınırı",
            body = "Üçüncü taraf markalarının ve hizmetlerinin hakları ilgili sahiplerine aittir. Doğrulanmamış sponsorluk, ortaklık veya resmî iş birliği iddiaları kullanılmaz."
        )
    )

    val liabilityNoticeSections: List<LegalParagraphSection> = listOf(
        LegalParagraphSection(
            title = "Teknik Özellikler ve Hizmet Sınırları",
            body = "Uygulama, mevcut teknik özellikleri ve işlevleri kapsamında sunulmaktadır."
        ),
        LegalParagraphSection(
            title = "Dış Etkenler ve Kesintiler",
            body = "Üçüncü taraf hizmetlerdeki değişiklikler, internet kesintileri ve desteklenmeyen cihazlar uygulamanın çalışmasını etkileyebilir."
        ),
        LegalParagraphSection(
            title = "Üçüncü Taraf Sahiplik Reddi",
            body = "Uygulama, üçüncü taraf sitelerin veya hizmetlerin sahibi olduğunu iddia etmez."
        ),
        LegalParagraphSection(
            title = "Tüketici ve Kullanıcı Hakları",
            body = "Tüketicilerin ve kullanıcıların yürürlükteki mevzuattan doğan zorunlu hakları saklıdır."
        )
    )

    val complianceAuditItems: List<PolicyComplianceItem> = listOf(
        PolicyComplianceItem(
            framework = "Google Play Politikaları",
            statusLabel = "Uyumlu Yapılandırıldı (Yan Yükleme Dışı)",
            summary = "Gizlilik politikası, harici bağlantı güvenliği, geliştirici iletişim bilgileri ve bağımsız marka reddi entegre edildi. REQUEST_INSTALL_PACKAGES izni ve dinamik kod yükleme kesinlikle bulunmaz; GitHub sürüm doğrulaması yalnızca SHA-256 ve sertifika kontrolü ile güvenli APK dışa aktarımı sunar."
        ),
        PolicyComplianceItem(
            framework = "Apple App Store Politikaları",
            statusLabel = "Uygulanabilir Değil (Yalnızca Android Projesi)",
            summary = "Kaynak depo yalnızca Android (Kotlin/Compose + Rust JNI) hedefi içermektedir; iOS hedefi veya Xcode projesi bulunmadığından iOS derlemesi üretilmemiştir. iOS dağıtımı planlanırsa Universal Links ve App Privacy Details ayrıca yapılandırılmalıdır."
        ),
        PolicyComplianceItem(
            framework = "Türkiye Mevzuatı (5846 FSEK, 6698 KVKK, 6502 TKHK)",
            statusLabel = "Uyumlu Yapılandırıldı",
            summary = "5846 sayılı Fikir ve Sanat Eserleri Kanunu kapsamında telif bildirimleri ve açık kaynak atıfları; 6698 sayılı KVKK kapsamında şeffaf veri işleme, saklama, silme ve veri sorumlusu iletişim bilgileri; 6502 sayılı kanun kapsamında tüketici hakları saklı tutma bildirimi entegre edildi."
        )
    )

    val openSourceComponents: List<OpenSourceComponent> = listOf(
        OpenSourceComponent(
            name = "WP Mini Plus (Bağımsız Proje)",
            version = com.wa.beastclient.BuildConfig.VERSION_NAME,
            licenseType = "Boost Software License 1.0 (BSL-1.0)",
            copyrightNotice = "Copyright (c) 2026 CEZALI 1GENÇ [S-G] ꪜ · SeRHaT GüNeR · CEZALI GENÇ (SG)",
            sourceUrl = "https://github.com/sgsoftware04-coder/Wp-Mini-Plus",
            category = "Proje Deposu"
        ),
        OpenSourceComponent(
            name = "Wupp (Upstream Companion Client)",
            version = "0.3.11",
            licenseType = "MIT License",
            copyrightNotice = "Copyright (c) 2026 Wupp Contributors",
            sourceUrl = "https://github.com/hanzalaramz/Wupp",
            category = "Üst Akım Taban"
        ),
        OpenSourceComponent(
            name = "Jetpack Compose BOM & UI / Foundation / Animation",
            version = "2026.09.00",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/jetpack/androidx/releases/compose",
            category = "AndroidX / UI"
        ),
        OpenSourceComponent(
            name = "Jetpack Compose Material 3 & Material Icons",
            version = "1.5.0-rc01",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/jetpack/androidx/releases/compose-material3",
            category = "AndroidX / UI"
        ),
        OpenSourceComponent(
            name = "AndroidX Core KTX, Activity, Lifecycle, Navigation",
            version = "1.19.1 / 1.13.0 / 2.11.0 / 2.10.2",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/jetpack/androidx",
            category = "AndroidX"
        ),
        OpenSourceComponent(
            name = "AndroidX Room & Paging",
            version = "2.8.5 / 3.3.2",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/jetpack/androidx/releases/room",
            category = "Veritabanı"
        ),
        OpenSourceComponent(
            name = "AndroidX Biometric & Emoji2",
            version = "1.1.0 / 1.7.0",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/jetpack/androidx/releases/biometric",
            category = "AndroidX"
        ),
        OpenSourceComponent(
            name = "AndroidX Media3 (ExoPlayer)",
            version = "1.4.1",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) The Android Open Source Project",
            sourceUrl = "https://developer.android.com/media/media3",
            category = "Medya"
        ),
        OpenSourceComponent(
            name = "Coil & Coil GIF",
            version = "2.7.0",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) Coil Contributors",
            sourceUrl = "https://github.com/coil-kt/coil",
            category = "Medya"
        ),
        OpenSourceComponent(
            name = "Lottie Compose",
            version = "6.4.0",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) Airbnb, Inc.",
            sourceUrl = "https://github.com/airbnb/lottie-android",
            category = "Animasyon"
        ),
        OpenSourceComponent(
            name = "ZXing Core",
            version = "3.5.3",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) ZXing authors",
            sourceUrl = "https://github.com/zxing/zxing",
            category = "QR / Araçlar"
        ),
        OpenSourceComponent(
            name = "Kyant0 Backdrop & Shapes",
            version = "2.0.1 / 1.2.1",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) Kyant0",
            sourceUrl = "https://github.com/Kyant0/AndroidLiquidGlass",
            category = "AndroidX / UI"
        ),
        OpenSourceComponent(
            name = "Kotlinx Serialization JSON",
            version = "1.13.0",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) JetBrains s.r.o. and Kotlin Programming Language contributors",
            sourceUrl = "https://github.com/Kotlin/kotlinx.serialization",
            category = "Kotlin"
        ),
        OpenSourceComponent(
            name = "Roboto Font & Material Symbols",
            version = "Bundled",
            licenseType = "Apache License 2.0",
            copyrightNotice = "Copyright (c) Google LLC",
            sourceUrl = "https://fonts.google.com/specimen/Roboto",
            category = "Yazı Tipi & İkon"
        ),
        OpenSourceComponent(
            name = "whatsapp-rust & whatsapp-rust-sqlite-storage",
            version = "rev 1851635",
            licenseType = "MIT License",
            copyrightNotice = "Copyright (c) oxidezap / whatsapp-rust contributors",
            sourceUrl = "https://github.com/oxidezap/whatsapp-rust",
            category = "Rust Köprüsü"
        ),
        OpenSourceComponent(
            name = "Tokio, Serde, JNI-rs, Bytes, Anyhow, Futures, Log",
            version = "1.50 / 1.0 / 0.21 / 1.10",
            licenseType = "MIT / Apache-2.0",
            copyrightNotice = "Copyright (c) Tokio, Serde & Rust Crate Contributors",
            sourceUrl = "https://crates.io/",
            category = "Rust Köprüsü"
        ),
        OpenSourceComponent(
            name = "Diesel ORM & Rustls",
            version = "2.4.0 / latest",
            licenseType = "MIT / Apache-2.0 / ISC",
            copyrightNotice = "Copyright (c) Diesel & Rustls Contributors",
            sourceUrl = "https://github.com/rustls/rustls",
            category = "Rust Köprüsü"
        )
    )
}
