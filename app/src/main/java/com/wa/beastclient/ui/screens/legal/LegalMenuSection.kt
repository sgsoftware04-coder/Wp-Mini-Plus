package com.wa.beastclient.ui.screens.legal

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AppShortcut
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.R
import com.wa.beastclient.core.links.ExternalLinkCoordinator
import com.wa.beastclient.domain.legal.LegalContentRepository
import com.wa.beastclient.domain.legal.LegalParagraphSection
import com.wa.beastclient.ui.components.ExpressiveSegmentPosition
import com.wa.beastclient.ui.components.ExpressiveSegmentedActionRow
import com.wa.beastclient.ui.components.ExpressiveSegmentedGroup
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import com.wa.bridge.whatsbridge.Whatsbridge

enum class LegalMenuSection(
    val key: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    DEVELOPER_PROFILE(
        key = "developer_profile",
        number = 1,
        title = "Geliştirici Profili",
        subtitle = "CEZALI 1GENÇ [S-G] ꪜ · SeRhAt GüNeR",
        icon = Icons.Rounded.Person
    ),
    CONTACT_INFO(
        key = "contact_info",
        number = 2,
        title = "İletişim Bilgileri",
        subtitle = "E-posta, telefon ve resmî web sitesi",
        icon = Icons.Rounded.ContactPhone
    ),
    APP_INFO(
        key = "app_info",
        number = 3,
        title = "Uygulama Bilgileri",
        subtitle = "WP Mini Plus v${BuildConfig.VERSION_NAME} · Paket ve motor durumu",
        icon = Icons.Rounded.Info
    ),
    EXTERNAL_LINK_PREFS(
        key = "external_link_prefs",
        number = 4,
        title = "Harici Bağlantı Tercihleri",
        subtitle = "Chrome, Firefox, Edge, uygulama içi veya sistem seçimi",
        icon = Icons.Rounded.Language
    ),
    DEFAULT_LINK_SETTINGS(
        key = "default_link_settings",
        number = 5,
        title = "Varsayılan Bağlantı Ayarları",
        subtitle = "App Links, Digital Asset Links ve sistem ayarları",
        icon = Icons.Rounded.AppShortcut
    ),
    TERMS_OF_USE(
        key = "terms_of_use",
        number = 6,
        title = "Kullanım Koşulları",
        subtitle = "Hukuka uygun kullanım ve kullanıcı sorumlulukları",
        icon = Icons.Rounded.Gavel
    ),
    PRIVACY_POLICY(
        key = "privacy_policy",
        number = 7,
        title = "Gizlilik Politikası",
        subtitle = "KVKK, yerel veri saklama, izinler ve silme hakları",
        icon = Icons.Rounded.PrivacyTip
    ),
    COPYRIGHT_IP(
        key = "copyright_ip",
        number = 8,
        title = "Telif Hakkı ve Fikrî Mülkiyet",
        subtitle = "© 2026 CEZALI 1GENÇ [S-G] ꪜ hak koruması",
        icon = Icons.Rounded.Copyright
    ),
    OPEN_SOURCE_LICENSES(
        key = "open_source_licenses",
        number = 9,
        title = "Açık Kaynak Lisansları",
        subtitle = "Android, Compose ve Rust kütüphane lisansları",
        icon = Icons.Rounded.Code
    ),
    THIRD_PARTY_SERVICES(
        key = "third_party_services",
        number = 10,
        title = "Üçüncü Taraf Hizmetleri",
        subtitle = "Harici bağlantılar ve marka hakları bildirimi",
        icon = Icons.Rounded.Public
    ),
    LIABILITY_NOTICES(
        key = "liability_notices",
        number = 11,
        title = "Sorumluluk ve Yasal Bildirimler",
        subtitle = "Hizmet sınırları, mağaza uyumluluk özeti ve tüketici hakları",
        icon = Icons.Rounded.Balance
    );

    companion object {
        fun fromKey(key: String?): LegalMenuSection? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

@Composable
fun LegalDirectoryMenuView(
    onSelectSection: (LegalMenuSection) -> Unit
) {
    val colors = LocalWaColors.current
    val items = LegalMenuSection.entries

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "legal_menu_header") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.7.dp, colors.divider, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.wp_mini_plus_mark),
                        contentDescription = "WP Mini Plus logosu",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WP Mini Plus · Hakkında ve Yasal Bilgiler",
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Geliştirici profili, iletişim, bağlantı yönetimi ve yasal bildirimler",
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        item(key = "legal_menu_items") {
            ExpressiveSegmentedGroup(title = "Bölümler") {
                items.forEachIndexed { index, section ->
                    val pos = when {
                        items.size == 1 -> ExpressiveSegmentPosition.SINGLE
                        index == 0 -> ExpressiveSegmentPosition.TOP
                        index == items.lastIndex -> ExpressiveSegmentPosition.BOTTOM
                        else -> ExpressiveSegmentPosition.MIDDLE
                    }
                    Box(modifier = Modifier.testTag("legal_menu_item_${section.key}")) {
                        ExpressiveSegmentedActionRow(
                            icon = section.icon,
                            title = "${section.number}. ${section.title}",
                            subtitle = section.subtitle,
                            position = pos,
                            onClick = { onSelectSection(section) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperProfileDetailView(
    onOpenContact: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    val colors = LocalWaColors.current
    val profile = LegalContentRepository.developerProfile
    val gradientColors = if (colors.isDark) {
        listOf(colors.elevatedBar, colors.pillActiveBg.copy(alpha = 0.42f))
    } else {
        listOf(colors.elevatedBar, colors.pillActiveBg.copy(alpha = 0.65f))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, colors.accentGreen.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(gradientColors))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(colors.accentGreen.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "Geliştirici simgesi",
                                tint = colors.accentGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.brandTitle,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = profile.roleTitle,
                                color = colors.accentGreen,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colors.divider, thickness = 0.6.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    listOf(
                        profile.platformsLine,
                        profile.aiLine,
                        profile.gamingLine
                    ).forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.appSurface.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = badge,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = profile.visionLine,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 21.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.pillActiveBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile.pipelineLine,
                                color = colors.pillActiveText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = profile.sloganLine,
                                color = colors.accentGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = profile.developerCredit,
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenContact,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentGreen,
                        contentColor = colors.accentGreen.contrastingContentColor()
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dev_profile_contact_button")
                ) {
                    Icon(Icons.Rounded.ContactPhone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("İletişim", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenWebsite,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dev_profile_website_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = colors.accentGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Web Sitesi", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ContactInfoDetailView() {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val contact = LegalContentRepository.contactInfo

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ContactActionCard(
                icon = Icons.Rounded.AlternateEmail,
                label = "E-posta",
                value = contact.email,
                actionLabel = "Mail Uygulamasını Aç",
                testTag = "contact_email_button",
                onPrimaryClick = {
                    ExternalLinkCoordinator.openEmail(
                        context = context,
                        email = contact.email,
                        subject = "WP Mini Plus İletişim"
                    )
                },
                onCopyClick = { ExternalLinkCoordinator.copyLink(context, contact.email) }
            )
        }
        item {
            ContactActionCard(
                icon = Icons.Rounded.Phone,
                label = "Telefon",
                value = contact.phoneDisplay,
                actionLabel = "Arama Ekranını Aç",
                testTag = "contact_phone_button",
                onPrimaryClick = {
                    ExternalLinkCoordinator.openDialer(context, contact.phoneDialable)
                },
                onCopyClick = { ExternalLinkCoordinator.copyLink(context, contact.phoneDisplay) }
            )
        }
        item {
            ContactActionCard(
                icon = Icons.Rounded.Language,
                label = "Web Sitesi",
                value = contact.websiteUrl,
                actionLabel = "Tarayıcıda Aç",
                testTag = "contact_website_button",
                onPrimaryClick = {
                    ExternalLinkCoordinator.openUrl(context, contact.websiteUrl)
                },
                onCopyClick = { ExternalLinkCoordinator.copyLink(context, contact.websiteUrl) },
                onShareClick = { ExternalLinkCoordinator.shareLink(context, contact.websiteUrl, "CEZALI 1GENÇ Web Sitesi") }
            )
        }
    }
}

@Composable
private fun ContactActionCard(
    icon: ImageVector,
    label: String,
    value: String,
    actionLabel: String,
    testTag: String,
    onPrimaryClick: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: (() -> Unit)? = null
) {
    val colors = LocalWaColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.elevatedBar,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.6.dp, colors.divider, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPrimaryClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accentGreen.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = colors.accentGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = value,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onCopyClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "$label kopyala",
                        tint = colors.textSecondary
                    )
                }
                if (onShareClick != null) {
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "$label paylaş",
                            tint = colors.textSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = actionLabel,
                color = colors.accentGreen,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AppInfoDetailView() {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val abis = Build.SUPPORTED_ABIS.joinToString(", ")
    val nativeLoaded = Whatsbridge.isNativeLoaded

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.6.dp, colors.divider, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.wp_mini_plus_mark),
                        contentDescription = "WP Mini Plus uygulama ikonu",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "WP Mini Plus",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sürüm ${BuildConfig.VERSION_NAME} (Derleme ${BuildConfig.VERSION_CODE})",
                        color = colors.accentGreen,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.elevatedBar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoMetaRow("Paket Kimliği", BuildConfig.APPLICATION_ID)
                    InfoMetaRow("Kaynak Deposu", "https://github.com/${BuildConfig.GITHUB_REPO}")
                    InfoMetaRow(
                        "Rust Yerel Köprüsü",
                        if (nativeLoaded) "Yüklü ve Aktif (libwhatsbridge_rs.so)" else "Yüklenemedi (Desteklenmeyen ABI)"
                    )
                    InfoMetaRow("Cihaz Mimarisi", abis)
                    InfoMetaRow("Android API", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                }
            }
        }

        item {
            Button(
                onClick = {
                    ExternalLinkCoordinator.openUrl(
                        context = context,
                        rawUrl = "https://github.com/${BuildConfig.GITHUB_REPO}"
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentGreen,
                    contentColor = colors.accentGreen.contrastingContentColor()
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("app_info_github_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("GitHub Deposunu Aç", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun InfoMetaRow(label: String, value: String) {
    val colors = LocalWaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        Text(text = value, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun LegalParagraphListView(
    introTitle: String? = null,
    introBody: String? = null,
    sections: List<LegalParagraphSection>,
    fullCopyText: String
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!introBody.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.pillActiveBg.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (!introTitle.isNullOrBlank()) {
                            Text(
                                text = introTitle,
                                color = colors.pillActiveText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = introBody,
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        sections.forEach { sec ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.elevatedBar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, colors.divider, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = sec.title,
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sec.body,
                            color = colors.textSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { ExternalLinkCoordinator.copyLink(context, fullCopyText) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.accentGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Metni Panoya Kopyala", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
