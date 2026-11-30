package com.wa.beastclient.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.R
import com.wa.beastclient.core.links.ExternalLinkCoordinator
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.core.update.WpUpdateManager
import com.wa.beastclient.core.update.WpUpdateUiState
import com.wa.beastclient.ui.components.GitHubFeedbackType
import com.wa.beastclient.ui.components.OwnProfileUi
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor

enum class WpSettingsCategory(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val searchKeywords: String
) {
    HESAP(
        key = "hesap",
        title = "Hesap",
        subtitle = "Gizlilik, güvenlik, numara değiştir",
        icon = Icons.Rounded.Person,
        searchKeywords = "hesap çoklu hesap profil gizlilik engellenen kişiler eşlikçi"
    ),
    GIZLILIK(
        key = "gizlilik",
        title = "Gizlilik",
        subtitle = "Son görülme, profil fotoğrafı",
        icon = Icons.Rounded.Lock,
        searchKeywords = "gizlilik hayalet mod çevrimdışı okundu bilgisi mavi tik anti silme kaybolan"
    ),
    GUVENLIK(
        key = "guvenlik",
        title = "Güvenlik",
        subtitle = "Uygulama kilidi, biyometrik",
        icon = Icons.Rounded.VerifiedUser,
        searchKeywords = "güvenlik uygulama kilidi pin parmak izi biyometrik ekran görüntüsü kasa"
    ),
    BILDIRIMLER(
        key = "bildirimler",
        title = "Bildirimler",
        subtitle = "Mesaj, grup ve kanal bildirimleri",
        icon = Icons.Rounded.Notifications,
        searchKeywords = "bildirimler akıllı bildirim dinleyici geçmiş titreşim ses senkronizasyon"
    ),
    GORUNUM(
        key = "gorunum",
        title = "Görünüm",
        subtitle = "Tema, duvar kağıdı, yazı tipi",
        icon = Icons.Rounded.Palette,
        searchKeywords = "görünüm tema 22 royal luxury oled material you palet renk duvar kağıdı yazı tipi saat"
    ),
    SOHBETLER(
        key = "sohbetler",
        title = "Sohbetler",
        subtitle = "Sohbet ayarları, geçmiş ve tepkiler",
        icon = Icons.Rounded.ChatBubble,
        searchKeywords = "sohbetler silinen düzenlenen yıldızlı zamanlanmış emoji tepki rehber enter"
    ),
    MEDYA(
        key = "medya",
        title = "Medya",
        subtitle = "Fotoğraf, video, dosya ayarları",
        icon = Icons.Rounded.PermMedia,
        searchKeywords = "medya merkezi fotoğraf video ses bir kez durum arama kaydı otomatik indirme galeri çıkartma"
    ),
    DEPOLAMA(
        key = "depolama",
        title = "Depolama",
        subtitle = "Depolama yönetimi ve performans",
        icon = Icons.Rounded.Storage,
        searchKeywords = "depolama önbellek temizle ram performans azaltılmış hareket pil veritabanı"
    ),
    BAGLANTI(
        key = "baglanti",
        title = "Bağlantı",
        subtitle = "Ağ, aramalar ve harici bağlantılar",
        icon = Icons.Rounded.Wifi,
        searchKeywords = "bağlantı ağ senkronizasyon voip arama kalp atışı 14 gün app links tarayıcı"
    ),
    GUNCELLEMELER(
        key = "guncellemeler",
        title = "Güncellemeler",
        subtitle = "Yeni sürüm kontrolü",
        icon = Icons.Rounded.SystemUpdate,
        searchKeywords = "güncellemeler sürüm github release sha256 kontrol"
    ),
    DIL(
        key = "dil",
        title = "Dil",
        subtitle = "25 dil · Türkçe ortada",
        icon = Icons.Rounded.Translate,
        searchKeywords = "dil language türkçe yerelleştirme"
    ),
    YEDEKLEME(
        key = "yedekleme",
        title = "Yedekleme",
        subtitle = "Yerel ve otomatik yedekleme",
        icon = Icons.Rounded.CloudUpload,
        searchKeywords = "yedekleme backup zip geri yükle dışa aktar sha256"
    ),
    HAKKINDA(
        key = "hakkinda",
        title = "Hakkında",
        subtitle = "CEZALI 1GENÇ [S-G] ꪜ · Yasal ve destek",
        icon = Icons.Rounded.Info,
        searchKeywords = "hakkında geliştirici serhat güner cezali genç yasal lisans destek izinler github"
    )
}

@Composable
fun WpSettingsHubScreen(
    listState: LazyListState,
    bottomPadding: Dp,
    ownProfile: OwnProfileUi,
    ownJid: String,
    privacyActive: Boolean,
    appLockActive: Boolean,
    updateBadge: String?,
    onBackToChats: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenCategory: (WpSettingsCategory) -> Unit
) {
    val colors = LocalWaColors.current
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val visibleCategories = if (searchQuery.isBlank()) {
        WpSettingsCategory.entries
    } else {
        val q = searchQuery.trim().lowercase()
        WpSettingsCategory.entries.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.searchKeywords.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
    ) {
        // Top Header matching Royal Luxury Settings Reference
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToChats,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Ayarlar",
                color = colors.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("settings_search_toggle")
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Ayarlarda ara",
                    tint = if (searchOpen) colors.brightGreen else colors.textPrimary
                )
            }
        }

        if (searchOpen) {
            Surface(
                shape = CircleShape,
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, colors.brightGreen.copy(alpha = 0.45f), CircleShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.brightGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Ayar veya kategori ara...",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(colors.brightGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Temizle",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_hub_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Royal Luxury Profile Card matching Right Reference Phone
            if (searchQuery.isBlank()) {
                item(key = "luxury_profile_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.elevatedBar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        colors.brightGreen.copy(alpha = 0.55f),
                                        colors.divider
                                    )
                                ),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onEditProfile)
                            .testTag("settings_profile_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(60.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(colors.appSurface)
                                        .border(2.dp, colors.brightGreen, CircleShape)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.wp_mini_plus_mark),
                                        contentDescription = "SG Profil",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(colors.elevatedBar)
                                        .border(1.dp, colors.brightGreen, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Profili düzenle",
                                        tint = colors.brightGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CEZALI 1GENÇ [S-G] ꪜ",
                                    color = colors.textPrimary,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "SeRHaT GüNeR | Geliştirici",
                                    color = colors.brightGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val linkedTitle = ownProfile.pushName.ifBlank { ownProfile.phone.ifBlank { ownJid.substringBefore("@") } }
                                if (linkedTitle.isNotBlank()) {
                                    Text(
                                        text = linkedTitle,
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenQr,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.brightGreen.copy(alpha = 0.14f))
                                    .testTag("settings_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = "QR Kod",
                                    tint = colors.brightGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(visibleCategories, key = { it.key }) { category ->
                val badge = when (category) {
                    WpSettingsCategory.GIZLILIK -> if (privacyActive) "AKTİF" else null
                    WpSettingsCategory.GUVENLIK -> if (appLockActive) "KİLİTLİ" else null
                    WpSettingsCategory.GUNCELLEMELER -> updateBadge
                    else -> null
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBar.copy(alpha = if (colors.isDark) 0.92f else 0.98f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.7.dp, colors.divider, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenCategory(category) }
                        .testTag("settings_category_${category.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.brightGreen.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = colors.brightGreen,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.title,
                                color = colors.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = category.subtitle,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!badge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.brightGreen.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badge,
                                    color = colors.brightGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item(key = "settings_hub_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Wp Mini Plus · SG-SOFTWARE",
                        color = colors.brightGreen.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · CEZALI GENÇ (SG)",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun WpSettingsSubPageScaffold(
    title: String,
    subtitle: String? = null,
    bottomPadding: Dp = 24.dp,
    onBack: () -> Unit,
    headerAction: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = LocalWaColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("settings_subpage_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.brightGreen,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            headerAction?.invoke()
        }
        HorizontalDivider(color = colors.divider, thickness = 0.6.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "subpage_body") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun WpLuxurySectionCard(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalWaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                color = colors.brightGreen,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.elevatedBar,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, colors.divider, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun WpLuxuryActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    enabled: Boolean = true,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.brightGreen.copy(alpha = if (enabled) 0.14f else 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.brightGreen else colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (enabled) colors.textPrimary else colors.textSecondary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.brightGreen.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = colors.brightGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(19.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = colors.divider.copy(alpha = 0.7f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 62.dp)
            )
        }
    }
}

@Composable
fun WpLuxurySwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    showDivider: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalWaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.brightGreen.copy(alpha = if (checked && enabled) 0.18f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked && enabled) colors.brightGreen else colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    color = if (enabled) colors.textPrimary else colors.textSecondary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.brightGreen.contrastingContentColor(),
                    checkedTrackColor = colors.brightGreen
                )
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = colors.divider.copy(alpha = 0.7f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 62.dp)
            )
        }
    }
}

@Composable
fun WpLuxurySliderRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    showDivider: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalWaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.brightGreen.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = valueLabel,
                    color = colors.brightGreen,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                colors = SliderDefaults.colors(
                    thumbColor = colors.brightGreen,
                    activeTrackColor = colors.brightGreen
                )
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = colors.divider.copy(alpha = 0.7f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 62.dp)
            )
        }
    }
}

@Composable
fun AboutSupportSubPage(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenAboutLegal: (String?) -> Unit,
    onOpenUpdateCenter: () -> Unit,
    onOpenSupportCenter: () -> Unit,
    onOpenPermissionManager: () -> Unit,
    onOpenFeedback: (GitHubFeedbackType) -> Unit,
    onOpenDiagnosticsLogs: () -> Unit
) {
    val context = LocalContext.current
    val updateState by WpUpdateManager.state.collectAsState()
    val updateBadge = when (updateState) {
        is WpUpdateUiState.UpdateAvailable -> "YENİ SÜRÜM"
        is WpUpdateUiState.ReadyToInstall -> "HAZIR"
        is WpUpdateUiState.Downloading -> "İNDİRİLİYOR"
        else -> null
    }
    val hasPendingCrash = AppLogManager.hasCrashLog(context)

    WpSettingsSubPageScaffold(
        title = "Hakkında ve Destek",
        subtitle = "CEZALI 1GENÇ [S-G] ꪜ · SG-SOFTWARE",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Geliştirici ve Yasal Bilgiler") {
            Box(modifier = Modifier.testTag("settings_about_legal_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.Info,
                    title = "Hakkında ve Yasal Bilgiler",
                    subtitle = "CEZALI 1GENÇ [S-G] ꪜ, iletişim, gizlilik politikası, kullanım koşulları ve telif",
                    onClick = { onOpenAboutLegal(null) }
                )
            }
            Box(modifier = Modifier.testTag("settings_external_links_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.Language,
                    title = "Harici Bağlantı Tercihleri",
                    subtitle = "Chrome, Firefox, Edge, uygulama içi görüntüleyici ve HTTP/HTTPS kontrolü",
                    onClick = { onOpenAboutLegal("external_link_prefs") }
                )
            }
            Box(modifier = Modifier.testTag("settings_default_links_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.Link,
                    title = "Varsayılan Bağlantı Ayarları",
                    subtitle = "App Links, Digital Asset Links ve Android varsayılan bağlantı tercihleri",
                    showDivider = false,
                    onClick = { onOpenAboutLegal("default_link_settings") }
                )
            }
        }

        WpLuxurySectionCard(title = "Wp Mini Plus Merkezleri") {
            Box(modifier = Modifier.testTag("settings_update_center_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Güncelleme Merkezi",
                    subtitle = "GitHub Releases, SHA-256 doğrulama ve sürüm notları",
                    badgeText = updateBadge,
                    onClick = onOpenUpdateCenter
                )
            }
            Box(modifier = Modifier.testTag("settings_support_center_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "Destek ve Geçiş Merkezi",
                    subtitle = "sgsoftware04-coder/Wp-Mini-Plus destek ve tanılama",
                    onClick = onOpenSupportCenter
                )
            }
            Box(modifier = Modifier.testTag("settings_permission_manager_row")) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.Lock,
                    title = "İzin Yönetimi Ekranı",
                    subtitle = "Bildirim, medya, mikrofon, kamera, rehber ve pil izinleri",
                    showDivider = false,
                    onClick = onOpenPermissionManager
                )
            }
        }

        WpLuxurySectionCard(title = "GitHub ve Tanılama") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.BugReport,
                title = "Hata Bildir",
                subtitle = "GitHub üzerinde önceden doldurulmuş hata kaydı aç",
                onClick = { onOpenFeedback(GitHubFeedbackType.BUG) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Lightbulb,
                title = "Özellik İste",
                subtitle = "Yeni özellik önerileri gönder",
                onClick = { onOpenFeedback(GitHubFeedbackType.FEATURE) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.BugReport,
                title = "Tanılama ve Çökme Günlükleri",
                subtitle = if (hasPendingCrash) "Çökme raporu hazır" else "Uygulama günlüklerini kaydet veya paylaş",
                badgeText = if (hasPendingCrash) "RAPOR" else null,
                onClick = onOpenDiagnosticsLogs
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Code,
                title = "GitHub Deposu",
                subtitle = "${BuildConfig.GITHUB_REPO} • v${BuildConfig.VERSION_NAME}",
                showDivider = false,
                onClick = {
                    val repo = BuildConfig.GITHUB_REPO.trim().trim('/')
                    ExternalLinkCoordinator.openUrl(context, "https://github.com/$repo")
                }
            )
        }
    }
}
