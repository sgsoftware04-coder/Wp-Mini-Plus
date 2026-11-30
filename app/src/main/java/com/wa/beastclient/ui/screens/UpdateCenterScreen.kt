package com.wa.beastclient.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.wa.beastclient.core.update.SignatureCheckStatus
import com.wa.beastclient.core.update.WpReleaseInfo
import com.wa.beastclient.core.update.WpUpdateManager
import com.wa.beastclient.core.update.WpUpdateUiState
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWaMonoFamily
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdateCenterScreen(
    onBack: () -> Unit
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by WpUpdateManager.state.collectAsState()
    val history by WpUpdateManager.releaseHistory.collectAsState()
    val autoCheck by WpUpdateManager.autoCheckEnabled.collectAsState()
    val includePreReleases by WpUpdateManager.includePreReleases.collectAsState()
    val lastCheckedMs by WpUpdateManager.lastCheckedMs.collectAsState()

    val installedCertFingerprint = remember(context) {
        WpUpdateManager.verifier.getInstalledSigningCertSha256(context)
    }

    var pendingExportApkPath by remember { mutableStateOf<String?>(null) }
    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val path = pendingExportApkPath
        pendingExportApkPath = null
        if (uri != null && !path.isNullOrBlank()) {
            scope.launch {
                val ok = WpUpdateManager.exportVerifiedApkToUri(context, path, uri)
                Toast.makeText(
                    context,
                    if (ok) "Doğrulanmış APK kaydedildi. Dosyalarım üzerinden kurabilirsiniz." else "APK kaydedilemedi.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        WpUpdateManager.init(context)
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("update_center_screen")
    ) {
        Surface(color = colors.elevatedBar, tonalElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("update_center_back_button")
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
                            text = "Güncelleme Merkezi",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "GitHub Releases • ${WpUpdateManager.REPO_SLUG}",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { scope.launch { WpUpdateManager.checkForUpdates(context, manual = true) } },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("update_center_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Güncellemeleri Denetle",
                            tint = colors.accentGreen
                        )
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.6.dp)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.elevatedBar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.7.dp, colors.divider, RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_wp_mini_hero),
                                    contentDescription = "WP Mini Plus Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.42f))
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.wp_mini_plus_mark),
                                        contentDescription = "WP Mini Plus",
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "WP MINI PLUS",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Yüklü Sürüm: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                            color = Color(0xFFD1FAE5),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Paket: ${BuildConfig.APPLICATION_ID}",
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 11.sp,
                                            fontFamily = mono
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "İmza Sertifikası (SHA-256)",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = installedCertFingerprint ?: "Okunamadı",
                                    color = colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontFamily = mono
                                )
                                Text(
                                    text = if (lastCheckedMs > 0L) {
                                        "Son denetim: ${formatUpdateTimestamp(lastCheckedMs)}"
                                    } else {
                                        "Henüz sürüm denetimi yapılmadı"
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp
                                )

                                Button(
                                    onClick = {
                                        scope.launch { WpUpdateManager.checkForUpdates(context, manual = true) }
                                    },
                                    enabled = uiState !is WpUpdateUiState.Checking && uiState !is WpUpdateUiState.Downloading,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGreen,
                                        contentColor = colors.accentGreen.contrastingContentColor()
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("update_check_now_button")
                                ) {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Manuel Güncelleme Kontrolü", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    UpdateStatusCard(
                        uiState = uiState,
                        onDownload = { release -> WpUpdateManager.startDownloadAndVerify(context, release) },
                        onCancelDownload = { WpUpdateManager.cancelDownload() },
                        onSaveApk = { apkPath, fileName ->
                            pendingExportApkPath = apkPath
                            saveApkLauncher.launch(fileName)
                        },
                        onOpenReleasePage = { url -> ExternalLinkCoordinator.openUrl(context, url) }
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.elevatedBar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, colors.divider, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Otomatik Sürüm Kontrolü",
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Uygulama açılışında HTTPS üzerinden GitHub Releases kontrolü yapar",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Switch(
                                    checked = autoCheck,
                                    onCheckedChange = { WpUpdateManager.setAutoCheckEnabled(context, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accentGreen)
                                )
                            }
                            HorizontalDivider(color = colors.divider, thickness = 0.6.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ön Sürümleri (Pre-release) Dahil Et",
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Beta ve test sürümlerini de güncelleme olarak öner",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Switch(
                                    checked = includePreReleases,
                                    onCheckedChange = { WpUpdateManager.setIncludePreReleases(context, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accentGreen)
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sürüm Geçmişi",
                                color = colors.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${history.size} sürüm",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (history.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.elevatedBar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.6.dp, colors.divider, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NewReleases,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Sürüm geçmişi henüz yüklenmedi",
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${WpUpdateManager.REPO_HTML_URL}/releases kaynağından sürümleri çekmek için yukarıdaki butona dokunun.",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    items(history, key = { it.tagName }) { release ->
                        ReleaseHistoryItemCard(
                            release = release,
                            onDownload = { WpUpdateManager.startDownloadAndVerify(context, release) },
                            onOpenBrowser = { ExternalLinkCoordinator.openUrl(context, release.htmlUrl) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    uiState: WpUpdateUiState,
    onDownload: (WpReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onSaveApk: (String, String) -> Unit,
    onOpenReleasePage: (String) -> Unit
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.elevatedBar,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.7.dp, colors.accentGreen.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (uiState) {
                is WpUpdateUiState.Idle -> {
                    Text(
                        text = "HTTPS Güncelleme Denetimi Hazır",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sürüm denetimi, SHA-256 doğrulaması ve APK imza kontrolü GitHub Releases üzerinden gerçekleştirilir.",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp
                    )
                }
                is WpUpdateUiState.Checking -> {
                    Text(
                        text = "GitHub Releases denetleniyor...",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        color = colors.accentGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is WpUpdateUiState.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.brightGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Uygulamanız güncel (v${uiState.currentVersion})",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                is WpUpdateUiState.UpdateAvailable -> {
                    val rel = uiState.release
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = colors.brightGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Yeni Sürüm Mevcut: ${rel.title} (v${rel.versionName})",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = rel.changelog,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                    rel.selectedApk?.let { apk ->
                        Text(
                            text = "Paket: ${apk.name} (${formatBytes(apk.sizeBytes)})",
                            color = colors.accentGreen,
                            fontSize = 12.sp,
                            fontFamily = mono
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDownload(rel) },
                            enabled = rel.selectedApk != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentGreen,
                                contentColor = colors.accentGreen.contrastingContentColor()
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("update_download_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("APK İndir ve Doğrula", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenReleasePage(rel.htmlUrl) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Tarayıcıda Aç")
                        }
                    }
                }
                is WpUpdateUiState.Downloading -> {
                    Text(
                        text = "İndiriliyor: ${uiState.release.selectedApk?.name ?: "APK"} (${uiState.progressPercent}%)",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { (uiState.progressPercent / 100f).coerceIn(0f, 1f) },
                        color = colors.brightGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_download_progress")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatBytes(uiState.downloadedBytes)} / ${formatBytes(uiState.totalBytes)}",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = mono
                        )
                        OutlinedButton(onClick = onCancelDownload) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("İptal")
                        }
                    }
                }
                is WpUpdateUiState.Verifying -> {
                    Text(
                        text = "SHA-256 ve APK İmzası Doğrulanıyor...",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        color = colors.accentGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is WpUpdateUiState.ReadyToInstall -> {
                    val v = uiState.verification
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = colors.brightGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "APK Doğrulandı ve Hazır",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    VerificationBadgeRow("SHA-256 Bütünlüğü", v.sha256Verified, v.actualSha256)
                    VerificationBadgeRow(
                        label = "İmza Kontrolü",
                        passed = v.signatureStatus == SignatureCheckStatus.MATCHED,
                        detail = when (v.signatureStatus) {
                            SignatureCheckStatus.MATCHED -> "Yüklü sürüm sertifikası ile eşleşti (${v.archiveCertSha256?.take(16)}...)"
                            SignatureCheckStatus.MISMATCHED -> "Sertifika uyuşmuyor!"
                            SignatureCheckStatus.UNAVAILABLE -> "Sistem arşivi imzası okunamadı"
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val fileName = uiState.release.selectedApk?.name
                                    ?: "WP-Mini-Plus-${uiState.release.versionName}.apk"
                                onSaveApk(v.apkPath, fileName)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentGreen,
                                contentColor = colors.accentGreen.contrastingContentColor()
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("APK'yı Kaydet", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenReleasePage(uiState.release.htmlUrl) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("GitHub")
                        }
                    }
                }
                is WpUpdateUiState.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = colors.antiDeleteRed
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Güncelleme Hatası",
                            color = colors.antiDeleteRed,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = uiState.message,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp
                    )
                    OutlinedButton(
                        onClick = { onOpenReleasePage(uiState.release?.htmlUrl ?: "${WpUpdateManager.REPO_HTML_URL}/releases") }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("GitHub Releases Sayfasını Aç")
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationBadgeRow(
    label: String,
    passed: Boolean,
    detail: String
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (passed) colors.accentGreen.copy(alpha = 0.12f) else colors.warningAmber.copy(alpha = 0.12f))
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (passed) Icons.Rounded.Shield else Icons.Rounded.Security,
            contentDescription = null,
            tint = if (passed) colors.brightGreen else colors.warningAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = "$label: ${if (passed) "BAŞARILI" else "UYARI"}",
                color = colors.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detail,
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = mono,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReleaseHistoryItemCard(
    release: WpReleaseInfo,
    onDownload: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    val colors = LocalWaColors.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedBar,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.6.dp, colors.divider, RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.accentGreen.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NewReleases,
                        contentDescription = null,
                        tint = colors.accentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = release.title,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(release.tagName)
                            if (release.isPreRelease) append(" • Ön Sürüm")
                            if (release.publishedAt.isNotBlank()) {
                                append(" • ")
                                append(release.publishedAt.take(10))
                            }
                        },
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Text(
                    text = if (expanded) "Gizle" else "Notlar",
                    color = colors.accentGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    Text(
                        text = release.changelog,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (release.selectedApk != null) {
                            Button(
                                onClick = onDownload,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentGreen,
                                    contentColor = colors.accentGreen.contrastingContentColor()
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("İndir & Doğrula", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(onClick = onOpenBrowser) {
                            Text("GitHub", fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun formatUpdateTimestamp(ms: Long): String {
    return runCatching {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ms))
    }.getOrDefault("-")
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.2f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}
