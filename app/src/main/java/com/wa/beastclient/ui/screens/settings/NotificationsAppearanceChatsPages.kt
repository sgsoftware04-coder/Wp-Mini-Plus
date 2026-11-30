package com.wa.beastclient.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.wa.beastclient.R
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.domain.appearance.HomeAppearanceManager
import com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
import com.wa.beastclient.domain.notifications.SmartNotificationCategory
import com.wa.beastclient.domain.notifications.SmartNotificationManager
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.domain.stealth.WuppClockFormat
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.components.ThemeSelectorGrid
import com.wa.beastclient.ui.components.describeChatWallpaper
import com.wa.beastclient.ui.components.formatFontScaleLabel
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWuppUse24Hour
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BildirimlerSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    isSyncNotifHidden: Boolean,
    onBack: () -> Unit,
    onOpenHideNotifGuide: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    SmartNotificationManager.init(context)
    val smartCfg by SmartNotificationManager.config.collectAsState()
    val history by SmartNotificationManager.history.collectAsState()
    var selectedFilter by remember { mutableStateOf<SmartNotificationCategory?>(null) }
    var showListenerConsentDialog by remember { mutableStateOf(false) }
    var listenerEnabled by remember {
        mutableStateOf(SmartNotificationManager.isNotificationListenerEnabled(context))
    }

    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = SmartNotificationManager.isNotificationListenerEnabled(context)
            }
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs) }
    }

    val filteredHistory = remember(history, selectedFilter) {
        if (selectedFilter == null) history else history.filter { it.category == selectedFilter }
    }
    val timeFmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    WpSettingsSubPageScaffold(
        title = "Akıllı Bildirimler",
        subtitle = "Kategori filtreleri, bildirim geçmişi ve dinleyici",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Bildirim Kuralları ve Sesler") {
            WpLuxurySwitchRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Akıllı Bildirim Filtresi",
                subtitle = "Kategori bazlı sessize alma ve özetlemeyi etkinleştir",
                checked = smartCfg.smartFilteringEnabled,
                onCheckedChange = { enabled ->
                    SmartNotificationManager.updateConfig(context) { it.copy(smartFilteringEnabled = enabled) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.settings_notify_dm_title),
                checked = stealth.notifyDmEnabled && smartCfg.dmAlertsEnabled,
                onCheckedChange = { checked ->
                    viewModel.updateGlobalStealth { c -> c.copy(notifyDmEnabled = checked) }
                    SmartNotificationManager.updateConfig(context) { it.copy(dmAlertsEnabled = checked) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Groups,
                title = stringResource(R.string.settings_notify_group_title),
                checked = stealth.notifyGroupEnabled && smartCfg.groupAlertsEnabled,
                onCheckedChange = { checked ->
                    viewModel.updateGlobalStealth { c -> c.copy(notifyGroupEnabled = checked) }
                    SmartNotificationManager.updateConfig(context) { it.copy(groupAlertsEnabled = checked) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.VisibilityOff,
                title = stringResource(R.string.settings_notify_preview_title),
                checked = stealth.notifyShowPreview,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(notifyShowPreview = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Vibration,
                title = stringResource(R.string.settings_notify_vibrate_title),
                checked = stealth.notifyVibrateEnabled,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(notifyVibrateEnabled = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.VolumeUp,
                title = "Sohbet Sesleri",
                subtitle = "Gelen ve giden mesajlar için ses efektlerini çal",
                checked = stealth.chatSoundsEnabled,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(chatSoundsEnabled = it) } }
            )
            WpLuxuryActionRow(
                icon = if (isSyncNotifHidden) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                title = if (isSyncNotifHidden) "Kalıcı Senkronizasyon Bildirimi" else "Kalıcı Bildirimi Gizle",
                subtitle = if (isSyncNotifHidden) "Gizli · 7/24 senkronizasyon aktif" else "Senkronizasyonu bozmadan sabit bildirimi gizle",
                badgeText = if (isSyncNotifHidden) "GİZLİ" else "REHBER",
                showDivider = false,
                onClick = {
                    if (isSyncNotifHidden) {
                        WaRealtimeService.openNotificationChannelSettings(context, WaRealtimeService.CHANNEL_ID)
                    } else {
                        onOpenHideNotifGuide()
                    }
                }
            )
        }

        WpLuxurySectionCard(title = "Android Bildirim Dinleyicisi (İsteğe Bağlı)") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Sistem Bildirim Erişimi",
                subtitle = if (listenerEnabled) {
                    "Android bildirim erişimi aktif (yalnızca cihaz içinde saklanır)"
                } else {
                    "Diğer WhatsApp bildirimlerini yerel geçmişe almak için izin ver"
                },
                badgeText = if (listenerEnabled) "AKTİF" else "İZİN GEREKLİ",
                onClick = { showListenerConsentDialog = true }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.History,
                title = "Bildirim Dinleyici Kaydı",
                subtitle = "Sistem erişimi ve kullanıcı onayı olduğunda yerel geçmişe kaydet",
                checked = smartCfg.listenerCaptureEnabled && smartCfg.listenerConsentAccepted,
                showDivider = false,
                onCheckedChange = { enabled ->
                    if (enabled && !smartCfg.listenerConsentAccepted) {
                        showListenerConsentDialog = true
                    } else {
                        SmartNotificationManager.updateConfig(context) {
                            it.copy(listenerCaptureEnabled = enabled)
                        }
                        if (enabled && !listenerEnabled) {
                            SmartNotificationManager.openNotificationListenerSettings(context)
                        }
                    }
                }
            )
        }

        WpLuxurySectionCard(title = "Bildirim Geçmişi (${history.size})") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "notif_all") {
                    val active = selectedFilter == null
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) colors.brightGreen.copy(alpha = 0.2f) else colors.appSurface)
                            .border(1.dp, if (active) colors.brightGreen else colors.divider, CircleShape)
                            .clickable { selectedFilter = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Tümü (${history.size})",
                            color = if (active) colors.brightGreen else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(SmartNotificationCategory.entries) { cat ->
                    val active = selectedFilter == cat
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) colors.brightGreen.copy(alpha = 0.2f) else colors.appSurface)
                            .border(1.dp, if (active) colors.brightGreen else colors.divider, CircleShape)
                            .clickable { selectedFilter = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat.label,
                            color = if (active) colors.brightGreen else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { SmartNotificationManager.markAllRead(context) }) {
                        Icon(Icons.Rounded.DoneAll, null, tint = colors.brightGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tümünü Okundu İşaretle", color = colors.brightGreen, fontSize = 12.sp)
                    }
                    TextButton(onClick = { SmartNotificationManager.clearHistory(context) }) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = colors.antiDeleteRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Temizle", color = colors.antiDeleteRed, fontSize = 12.sp)
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                Text(
                    text = "Bu kategoride kayıtlı yerel bildirim bulunmuyor.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                filteredHistory.take(40).forEach { rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (rec.isUnread) colors.brightGreen else colors.textSecondary.copy(alpha = 0.4f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = rec.sender,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = timeFmt.format(Date(rec.timestampMs)),
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = rec.preview,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { SmartNotificationManager.deleteEntry(context, rec.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showListenerConsentDialog) {
        AlertDialog(
            onDismissRequest = { showListenerConsentDialog = false },
            containerColor = colors.elevatedBar,
            title = {
                Text(
                    text = "İsteğe Bağlı Bildirim Dinleyici",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Bu özellik yalnızca siz onay verirseniz aktifleşir. Yakalanan bildirim özetleri hiçbir sunucuya gönderilmez; yalnızca cihazınızdaki Wp Mini Plus bildirim geçmişinde saklanır ve istediğiniz zaman silinebilir.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showListenerConsentDialog = false }) {
                    Text("Vazgeç", color = colors.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showListenerConsentDialog = false
                        SmartNotificationManager.updateConfig(context) {
                            it.copy(listenerConsentAccepted = true, listenerCaptureEnabled = true)
                        }
                        SmartNotificationManager.openNotificationListenerSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brightGreen,
                        contentColor = colors.brightGreen.contrastingContentColor()
                    )
                ) {
                    Text("Onayla ve Ayarı Aç", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun GorunumSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    onBack: () -> Unit,
    onOpenHomeAppearance: () -> Unit,
    onOpenWallpaperDialog: () -> Unit,
    onOpenClockFormatDialog: () -> Unit,
    onOpenCustomizeNavBar: () -> Unit
) {
    val colors = LocalWaColors.current
    val navAppearance by HomeAppearanceManager.config.collectAsState()
    val navOrderAll = resolveSubTabCountAll(stealth)
    val navOrderVisible = navOrderAll.count { it !in navAppearance.hiddenNavTabs }.coerceAtLeast(1)

    val clockFormatSubtitle = when (stealth.clockFormat) {
        WuppClockFormat.SYSTEM -> "Cihaz ayarı (${if (LocalWuppUse24Hour.current) "24 saat" else "12 saat"})"
        WuppClockFormat.HOUR_24 -> "24 saat (14:30)"
        WuppClockFormat.HOUR_12 -> "12 saat (2:30 PM)"
    }

    WpSettingsSubPageScaffold(
        title = "Görünüm ve Tema",
        subtitle = "22 tema, özel renk paleti, duvar kağıdı ve yazı tipi",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "22 Lüks Tema ve Özel Renk Paleti") {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "${stealth.themeMode.label} — ${stealth.themeMode.tagline}",
                    color = colors.brightGreen,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                ThemeSelectorGrid(
                    selectedTheme = stealth.themeMode,
                    onSelectTheme = { viewModel.setThemeMode(it) },
                    selectedAccent = stealth.accentColor,
                    onSelectAccent = { viewModel.setAccentColor(it) },
                    pureBlackOled = stealth.pureBlackOled,
                    onTogglePureBlackOled = { viewModel.setPureBlackOled(it) },
                    dynamicMaterialYou = stealth.dynamicMaterialYou,
                    onToggleDynamicMaterialYou = { viewModel.setDynamicMaterialYou(it) },
                    bubbleCornerRadiusDp = stealth.bubbleCornerRadiusDp,
                    onBubbleCornerRadiusChange = { viewModel.setBubbleCornerRadiusDp(it) },
                    customOutgoingBubbleArgb = stealth.customOutgoingBubbleArgb,
                    customIncomingBubbleArgb = stealth.customIncomingBubbleArgb,
                    onCustomBubbleColorsChange = { o, i -> viewModel.setCustomBubbleColors(o, i) },
                    customAccentPrimaryArgb = stealth.customAccentPrimaryArgb,
                    customAccentSecondaryArgb = stealth.customAccentSecondaryArgb,
                    onCustomAccentColorsChange = { p, s -> viewModel.setCustomAccentColors(p, s) },
                    selectedFontStyle = stealth.fontStyle,
                    hasImportedFont = stealth.customFontPath.isNotBlank(),
                    onSelectFontStyle = { viewModel.setFontStyle(it) },
                    onImportCustomFontUri = { viewModel.importCustomFontFromUri(it) }
                )
            }
        }

        WpLuxurySectionCard(title = "Ana Ekran, Duvar Kağıdı ve Düzen") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Tune,
                title = "Ana Ekran Görünümü",
                subtitle = "Düzen: ${navAppearance.layoutPreset.label} · Yoğunluk: ${navAppearance.rowDensity.label}",
                onClick = onOpenHomeAppearance
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Image,
                title = stringResource(R.string.settings_wallpaper_title),
                subtitle = describeChatWallpaper(stealth.chatWallpaperUri),
                onClick = onOpenWallpaperDialog
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.TextFields,
                title = stringResource(R.string.settings_system_font_title),
                checked = stealth.useSystemFont,
                onCheckedChange = { viewModel.setUseSystemFont(it) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Schedule,
                title = "Saat Biçimi",
                subtitle = clockFormatSubtitle,
                onClick = onOpenClockFormatDialog
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.settings_look_seconds_title),
                checked = stealth.showSecondsInTimestamps,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(showSecondsInTimestamps = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.settings_look_classic_ui_title),
                checked = stealth.classicWhatsAppLook,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(classicWhatsAppLook = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.settings_look_compact_rows_title),
                checked = stealth.compactChatRows,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(compactChatRows = it) } }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Tune,
                title = "Alt Gezinme Çubuğunu Özelleştir",
                subtitle = "$navOrderVisible / ${navOrderAll.size} sekme görünür",
                showDivider = false,
                onClick = onOpenCustomizeNavBar
            )
        }
    }
}

private fun resolveSubTabCountAll(stealth: GlobalStealthConfig): List<Int> = buildList {
    add(0)
    if (stealth.separateGroupsAndChats) add(4)
    add(1)
    if (stealth.separateChannelsTab && !stealth.hideChannels) add(6)
    add(5)
    add(2)
    add(3)
}

@Composable
fun SohbetlerSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    savedHistoryCount: Int,
    hasContactsPermission: Boolean,
    onBack: () -> Unit,
    onOpenStarredChats: () -> Unit,
    onOpenMessageHistory: () -> Unit,
    onOpenScheduledMessages: () -> Unit,
    onOpenReactionDialog: () -> Unit,
    onOpenStickerStudio: () -> Unit,
    onRequestContactsPermission: () -> Unit
) {
    val context = LocalContext.current
    val reactionPreview = stealth.quickReactionEmojis
        .ifEmpty { StealthMatrixManager.DEFAULT_QUICK_REACTIONS }
        .joinToString("  ")
    val fallbackActive = stealth.localContactFallbackEnabled && hasContactsPermission

    WpSettingsSubPageScaffold(
        title = "Sohbetler",
        subtitle = "Mesaj geçmişi, zamanlama, yazı boyutu ve rehber",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Sohbet Araçları ve Geçmiş") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.StarOutline,
                title = "Yıldızlı Sohbetler",
                subtitle = "Favori ve yıldızlı sohbetleri görüntüle",
                onClick = onOpenStarredChats
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.History,
                title = "Silinen ve Düzenlenen Mesaj Geçmişi",
                subtitle = "Kurtarılan mesajlar ve düzenleme zaman çizelgesi",
                badgeText = if (savedHistoryCount > 0) "$savedHistoryCount" else null,
                onClick = onOpenMessageHistory
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Schedule,
                title = "Zamanlanmış Mesajlar",
                subtitle = "İleri tarihli gönderimleri planla ve yönet",
                onClick = onOpenScheduledMessages
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.AutoFixHigh,
                title = "Çıkartma Stüdyosu",
                subtitle = "Şeffaf WebP çıkartmalar oluştur",
                showDivider = false,
                onClick = onOpenStickerStudio
            )
        }

        WpLuxurySectionCard(title = "Mesajlaşma Tercihleri") {
            WpLuxurySliderRow(
                icon = Icons.Rounded.TextFields,
                title = stringResource(R.string.settings_font_size_title),
                valueLabel = formatFontScaleLabel(stealth.chatFontScale),
                value = stealth.chatFontScale.coerceIn(0.80f, 1.45f),
                valueRange = 0.80f..1.45f,
                steps = 12,
                onValueChange = { scale ->
                    viewModel.updateGlobalStealth { c -> c.copy(chatFontScale = scale) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.KeyboardReturn,
                title = stringResource(R.string.settings_enter_sends_title),
                checked = stealth.enterIsSend,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(enterIsSend = it) } }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.EmojiEmotions,
                title = stringResource(R.string.settings_reactions_title),
                subtitle = reactionPreview,
                onClick = onOpenReactionDialog
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Groups,
                title = stringResource(R.string.settings_look_separate_groups_title),
                checked = stealth.separateGroupsAndChats,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(separateGroupsAndChats = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Person,
                title = stringResource(R.string.settings_look_always_bio_title),
                checked = stealth.alwaysShowContactBio,
                showDivider = false,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(alwaysShowContactBio = it) } }
            )
        }

        WpLuxurySectionCard(title = "Rehber ve İsim Çözümleme") {
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Person,
                title = "Yerel Rehber İsim Yedeği",
                subtitle = "WhatsApp numara döndürdüğünde cihaz rehberinden ad eşleştirir",
                checked = fallbackActive,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (DeviceContactFallbackResolver.hasReadContactsPermission(context)) {
                            viewModel.setLocalContactFallbackEnabled(true)
                        } else {
                            onRequestContactsPermission()
                        }
                    } else {
                        viewModel.setLocalContactFallbackEnabled(false)
                    }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.CheckCircle,
                title = "Rehberdeki Kişi Adlarını Önceliklendir",
                checked = stealth.preferPhonebookContactNames,
                enabled = fallbackActive,
                onCheckedChange = { viewModel.setPreferPhonebookContactNames(it) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Person,
                title = "Rehberi Şimdi Yenile",
                subtitle = if (fallbackActive) "Cihaz rehberini tekrar tara ve sohbet adlarını güncelle" else "Önce rehber yedeğini açın",
                enabled = fallbackActive,
                showDivider = false,
                onClick = { viewModel.syncDeviceContactFallbacks(forceRefresh = true, notifyUser = true) }
            )
        }
    }
}
