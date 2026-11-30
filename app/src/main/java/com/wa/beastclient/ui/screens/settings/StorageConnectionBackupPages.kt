package com.wa.beastclient.ui.screens.settings

import android.content.Intent
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.core.backup.DataMigrationManager
import com.wa.beastclient.core.calling.CallStateManager
import com.wa.beastclient.core.service.BridgeStatus
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.domain.accounts.BackupCenterManager
import com.wa.beastclient.domain.accounts.BackupScheduleInterval
import com.wa.beastclient.domain.stealth.CallBackendMode
import com.wa.beastclient.domain.stealth.CallPipTapAction
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.PrimaryHeartbeatStatus
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.domain.storage.DetailedStorageBreakdown
import com.wa.beastclient.domain.storage.StoragePerformanceManager
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DepolamaSubPage(
    bottomPadding: Dp,
    isBatteryUnrestricted: Boolean,
    onBack: () -> Unit,
    onOpenStorageDialog: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    StoragePerformanceManager.init(context)
    val perfCfg by StoragePerformanceManager.perfConfig.collectAsState()

    var breakdown by remember { mutableStateOf<DetailedStorageBreakdown?>(null) }
    var memTelemetry by remember { mutableStateOf(StoragePerformanceManager.getMemoryTelemetry()) }
    var busy by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshNonce) {
        breakdown = StoragePerformanceManager.computeDetailedBreakdown(context)
        memTelemetry = StoragePerformanceManager.getMemoryTelemetry()
    }

    val totalBytes = breakdown?.totalAppBytes?.coerceAtLeast(1L) ?: 1L
    val ramUsedMb = (memTelemetry.first / (1024 * 1024)).coerceAtLeast(1L)
    val ramMaxMb = (memTelemetry.second / (1024 * 1024)).coerceAtLeast(1L)
    val ramProgress = (memTelemetry.first.toFloat() / memTelemetry.second.toFloat()).coerceIn(0f, 1f)

    WpSettingsSubPageScaffold(
        title = "Depolama ve Performans",
        subtitle = breakdown?.let { "Toplam kullanım: ${Formatter.formatShortFileSize(context, it.totalAppBytes)}" } ?: "Analiz ediliyor...",
        bottomPadding = bottomPadding,
        onBack = onBack,
        headerAction = {
            IconButton(onClick = { refreshNonce++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = colors.brightGreen)
            }
        }
    ) {
        WpLuxurySectionCard(title = "Disk Dağılımı") {
            val data = breakdown
            if (data == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.brightGreen, modifier = Modifier.size(28.dp))
                }
            } else {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StorageBarRow(context, "Sohbet & Room Veritabanı", data.roomDbBytes + data.rustDbBytes, totalBytes, colors.brightGreen)
                    StorageBarRow(context, "Fotoğraflar", data.mediaPhotosBytes, totalBytes, Color(0xFF38BDF8))
                    StorageBarRow(context, "Videolar", data.mediaVideosBytes, totalBytes, Color(0xFFA78BFA))
                    StorageBarRow(context, "Ses & Arama Kayıtları", data.mediaAudioBytes, totalBytes, Color(0xFFFBBF24))
                    StorageBarRow(context, "Medya Kasası & Çıkartmalar", data.vaultSavedBytes + data.stickersBytes, totalBytes, Color(0xFF34D399))
                    StorageBarRow(context, "Yerel Yedekler", data.backupsBytes, totalBytes, Color(0xFF60A5FA))
                    StorageBarRow(context, "Günlükler & Önbellek", data.logsBytes + data.cacheBytes, totalBytes, Color(0xFFFB7185))
                    Text(
                        text = "Cihazda boş alan: ${Formatter.formatShortFileSize(context, data.freeDiskBytes)}",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val freed = StoragePerformanceManager.runCacheAndMemoryClean(context)
                                    refreshNonce++
                                    busy = false
                                    Toast.makeText(
                                        context,
                                        "${Formatter.formatShortFileSize(context, freed)} önbellek temizlendi",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brightGreen,
                                contentColor = colors.brightGreen.contrastingContentColor()
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clean_cache_now_button")
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Önbelleği Temizle", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val freed = StoragePerformanceManager.clearLogsOnly(context)
                                    refreshNonce++
                                    busy = false
                                    Toast.makeText(
                                        context,
                                        "${Formatter.formatShortFileSize(context, freed)} günlük silindi",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) {
                            Text("Günlükleri Sil", color = colors.textPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        WpLuxurySectionCard(title = "Bellek (RAM) ve Performans Ayarları") {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Aktif Bellek Kullanımı", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("$ramUsedMb MB / $ramMaxMb MB", color = colors.brightGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { ramProgress },
                    color = colors.brightGreen,
                    trackColor = colors.divider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Speed,
                title = "Azaltılmış Hareket (Akıcı Mod)",
                subtitle = "Ağır geçiş animasyonlarını sadeleştirerek pil ve GPU tasarrufu sağlar",
                checked = perfCfg.reducedMotionUi,
                onCheckedChange = { enabled ->
                    StoragePerformanceManager.updatePerfConfig(context) { it.copy(reducedMotionUi = enabled) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Schedule,
                title = "Otomatik Önbellek Temizliği (JobScheduler)",
                subtitle = "Her ${perfCfg.autoCachePurgeIntervalHours} saatte bir geçici dosyaları temizle",
                checked = perfCfg.autoCachePurgeEnabled,
                onCheckedChange = { enabled ->
                    StoragePerformanceManager.updatePerfConfig(context) { it.copy(autoCachePurgeEnabled = enabled) }
                }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Storage,
                title = "Klasör Bazlı Detaylı Depolama",
                subtitle = "Eski yönetici diyaloğunu aç",
                onClick = onOpenStorageDialog
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Kısıtlamasız Pil (7/24 Senkronizasyon)",
                subtitle = if (isBatteryUnrestricted) "İzinli · Android arka plan senkronizasyonunu kapatmaz" else "Arka plan pil kısıtlamasını kaldır",
                badgeText = if (isBatteryUnrestricted) "AKTİF" else "İZİN VER",
                showDivider = false,
                onClick = { WaRealtimeService.openBatteryOptimizationSettings(context) }
            )
        }
    }
}

@Composable
private fun StorageBarRow(
    context: android.content.Context,
    label: String,
    bytes: Long,
    totalBytes: Long,
    barColor: Color
) {
    val colors = LocalWaColors.current
    val frac = (bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Text(Formatter.formatShortFileSize(context, bytes), color = colors.textSecondary, fontSize = 12.sp)
        }
        LinearProgressIndicator(
            progress = { frac },
            color = barColor,
            trackColor = colors.divider.copy(alpha = 0.6f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun BaglantiSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    bridgeStatus: BridgeStatus,
    heartbeat: PrimaryHeartbeatStatus,
    onBack: () -> Unit,
    onOpenPairingDialog: () -> Unit,
    onOpenCallingSetup: () -> Unit,
    onOpenAntiCallDialog: () -> Unit,
    onOpenAboutLegal: (String?) -> Unit,
    onOpenPermissionManager: () -> Unit
) {
    val colors = LocalWaColors.current
    WpSettingsSubPageScaffold(
        title = "Bağlantı ve Aramalar",
        subtitle = "Durum: ${bridgeStatus.connectionState} · 14 gün cihaz penceresi",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "WhatsApp Eşlikçi Bağlantısı") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Wifi,
                title = "Bağlantıyı Yenile (Reconnect)",
                subtitle = if (bridgeStatus.isLoggedIn) {
                    "Bağlı hesap: ${bridgeStatus.ownJid.substringBefore("@")}"
                } else "Yeniden el sıkışmayı başlat",
                badgeText = bridgeStatus.connectionState,
                onClick = { viewModel.reconnectSocket() }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.QrCode2,
                title = "Bağlı Cihazlar / QR ve Telefon Eşleştirme",
                subtitle = "WhatsApp eşlikçi bağlantısını yönet",
                onClick = onOpenPairingDialog
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Schedule,
                title = "14 Günlük Ana Cihaz Kalp Atışı",
                subtitle = "${heartbeat.elapsedDays} gün geçti · ${heartbeat.remainingDays} gün (${heartbeat.remainingHours} sa) kaldı",
                badgeText = "SIFIRLA",
                showDivider = false,
                onClick = { viewModel.recordPrimaryHeartbeatNow() }
            )
        }

        WpLuxurySectionCard(title = "Uygulama İçi Sesli ve Görüntülü Aramalar") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Call,
                title = "Arama Motoru Kurulumu",
                subtitle = "Aktif mod: ${stealth.callBackendMode.title}",
                badgeText = if (stealth.callBackendMode != CallBackendMode.OFF) "VoIP" else "Resmi",
                onClick = onOpenCallingSetup
            )
            listOf(CallBackendMode.ALWAYS_READY, CallBackendMode.SMART_WARM, CallBackendMode.OFF).forEach { mode ->
                val selected = stealth.callBackendMode == mode
                WpLuxurySwitchRow(
                    icon = Icons.Rounded.Call,
                    title = mode.title,
                    subtitle = mode.subtitle,
                    checked = selected,
                    onCheckedChange = { checked ->
                        if (checked) viewModel.updateGlobalStealth { c -> c.copy(callBackendMode = mode) }
                        else if (selected && mode != CallBackendMode.OFF) viewModel.updateGlobalStealth { c -> c.copy(callBackendMode = CallBackendMode.OFF) }
                    }
                )
            }
            WpLuxurySwitchRow(
                icon = Icons.Rounded.NotificationsOff,
                title = "Resmi WhatsApp Çalsın",
                subtitle = "Resmi WhatsApp kuruluysa Wp Mini Plus zil sesini sustur",
                checked = stealth.suppressIncomingRingWhenOfficialInstalled,
                onCheckedChange = { enabled ->
                    viewModel.updateGlobalStealth { c ->
                        c.copy(
                            suppressIncomingRingWhenOfficialInstalled = enabled,
                            officialCallMuteConfirmed = if (enabled) false else c.officialCallMuteConfirmed
                        )
                    }
                    CallStateManager.onConfigChanged(StealthMatrixManager.config.value)
                }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Block,
                title = "Arama Engelleme (Anti-Call)",
                subtitle = stealth.antiCallMode.subtitle,
                badgeText = stealth.antiCallMode.badgeLabel.ifBlank { null },
                onClick = onOpenAntiCallDialog
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Videocam,
                title = "Video Önizleme Dokunuşu",
                subtitle = stealth.callPipTapAction.title,
                onClick = {
                    val next = if (stealth.callPipTapAction == CallPipTapAction.SWAP_LAYOUT) {
                        CallPipTapAction.FLIP_CAMERA
                    } else CallPipTapAction.SWAP_LAYOUT
                    viewModel.updateGlobalStealth { c -> c.copy(callPipTapAction = next) }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.FiberManualRecord,
                title = "Uygulama İçi Aramaları Otomatik Kaydet",
                checked = stealth.autoRecordCalls,
                showDivider = false,
                onCheckedChange = { viewModel.setAutoRecordCalls(it) }
            )
        }

        WpLuxurySectionCard(title = "Harici Bağlantı ve Deep Link") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Language,
                title = "Harici Bağlantı Tercihleri",
                subtitle = "Chrome, Firefox, Edge ve varsayılan tarayıcı seçimi",
                onClick = { onOpenAboutLegal("external_link_prefs") }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Link,
                title = "Android App Links ve Varsayılanlar",
                subtitle = "Digital Asset Links ve sistem bağlantı işleyicisi",
                onClick = { onOpenAboutLegal("default_link_settings") }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.VerifiedUser,
                title = "İzin Yönetimi Ekranı",
                subtitle = "Ağ, bildirim ve donanım izinlerini kontrol et",
                showDivider = false,
                onClick = onOpenPermissionManager
            )
        }
    }
}

@Composable
fun YedeklemeSubPage(
    bottomPadding: Dp,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    BackupCenterManager.init(context)
    val history by BackupCenterManager.history.collectAsState()
    val schedule by BackupCenterManager.schedule.collectAsState()
    val lastBackupMs by BackupCenterManager.lastBackupMs.collectAsState()
    var working by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            working = true
            scope.launch {
                val res = BackupCenterManager.exportToExternalUri(context, uri)
                working = false
                Toast.makeText(
                    context,
                    res.fold(
                        onSuccess = { "${it.fileCount} dosya dışa aktarıldı" },
                        onFailure = { "Dışa aktarım başarısız: ${it.message}" }
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            working = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    DataMigrationManager.importBackupArchive(context, uri)
                }
                working = false
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    WpSettingsSubPageScaffold(
        title = "Yedekleme ve Geri Yükleme",
        subtitle = if (lastBackupMs > 0L) "Son yedek: ${dateFmt.format(Date(lastBackupMs))}" else "Henüz yerel yedek alınmadı",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Hızlı Yedekleme ve Aktarım") {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = !working,
                    onClick = {
                        working = true
                        scope.launch {
                            val res = BackupCenterManager.createLocalSnapshot(context)
                            working = false
                            Toast.makeText(
                                context,
                                res.fold(
                                    onSuccess = { "Yerel yedek alındı: ${it.fileName}" },
                                    onFailure = { "Yedek alınamadı: ${it.message}" }
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brightGreen,
                        contentColor = colors.brightGreen.contrastingContentColor()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_create_snapshot_button")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Şimdi Yerel Yedek Al (.zip)", fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !working,
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportZipLauncher.launch("wp_mini_plus_$stamp.zip")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dışa Aktar", color = colors.textPrimary, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        enabled = !working,
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Yedekten Yükle", color = colors.textPrimary, fontSize = 12.5.sp)
                    }
                }
            }
        }

        WpLuxurySectionCard(title = "Otomatik Yedekleme Zamanlayıcı (JobScheduler)") {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BackupScheduleInterval.entries.forEach { interval ->
                        val active = schedule == interval
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.brightGreen.copy(alpha = 0.2f) else colors.appSurface)
                                .border(
                                    width = if (active) 1.2.dp else 0.7.dp,
                                    color = if (active) colors.brightGreen else colors.divider,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { BackupCenterManager.setSchedule(context, interval) }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                                .testTag("backup_schedule_${interval.storageKey}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = interval.label,
                                color = if (active) colors.brightGreen else colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        WpLuxurySectionCard(title = "Yedek Geçmişi (${history.size})") {
            if (history.isEmpty()) {
                Text(
                    text = "Henüz kayıtlı yedek arşivi bulunmuyor.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                history.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.fileName,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.fileCount} dosya · ${Formatter.formatShortFileSize(context, entry.sizeBytes)} · ${dateFmt.format(Date(entry.createdAtMs))}",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                                if (entry.archiveSha256.isNotBlank()) {
                                    Text(
                                        text = "SHA-256: ${entry.archiveSha256.take(16)}...",
                                        color = colors.brightGreen.copy(alpha = 0.85f),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val res = BackupCenterManager.verifyEntry(context, entry)
                                        Toast.makeText(
                                            context,
                                            res.fold(
                                                onSuccess = { "Arşiv doğrulandı (${it.fileCount} dosya)" },
                                                onFailure = { "Doğrulama hatası: ${it.message}" }
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = colors.brightGreen, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Doğrula", color = colors.brightGreen, fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val res = BackupCenterManager.restoreFromEntry(context, entry)
                                        Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Restore, null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Geri Yükle", color = colors.textPrimary, fontSize = 12.sp)
                            }
                            BackupCenterManager.getShareUri(context, entry)?.let { shareUri ->
                                IconButton(
                                    onClick = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/zip"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(send, "Yedeği Paylaş")) }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Paylaş", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = { BackupCenterManager.deleteEntry(context, entry) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = colors.antiDeleteRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
