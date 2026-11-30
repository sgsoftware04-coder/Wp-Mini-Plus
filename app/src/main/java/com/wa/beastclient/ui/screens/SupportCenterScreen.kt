package com.wa.beastclient.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.core.update.WpUpdateManager
import com.wa.beastclient.domain.accounts.DataMigrationManager
import com.wa.beastclient.domain.legal.LegalContentRepository
import com.wa.beastclient.ui.components.DiagnosticsLogsDialog
import com.wa.beastclient.ui.components.GitHubFeedbackDialog
import com.wa.beastclient.ui.components.GitHubFeedbackType
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWaMonoFamily
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.launch

@Composable
fun SupportCenterScreen(
    onOpenUpdateCenter: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAboutLegal: (String?) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeFeedbackType by remember { mutableStateOf<GitHubFeedbackType?>(null) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var migrationStatus by remember { mutableStateOf<String?>(null) }
    var migrationBusy by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            migrationBusy = true
            scope.launch {
                runCatching {
                    DataMigrationManager.exportBackupArchive(context, uri)
                }.onSuccess { summary ->
                    migrationStatus =
                        "Dışa aktarma başarılı: ${summary.fileCount} dosya (${summary.totalBytes / 1024} KB), SHA-256 doğrulandı."
                }.onFailure { err ->
                    migrationStatus = "Dışa aktarma hatası: ${err.message}"
                }
                migrationBusy = false
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            migrationBusy = true
            scope.launch {
                val res = DataMigrationManager.importBackupArchive(context, uri)
                migrationStatus = res.message
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                migrationBusy = false
            }
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("support_center_screen")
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
                            .testTag("support_center_back_button")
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
                            text = "Destek Merkezi",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "WP MINI PLUS • CEZALI 1GENÇ [S-G] ꪜ",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp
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
                                    .height(100.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_wp_mini_hero),
                                    contentDescription = "WP Mini Plus Destek",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f))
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
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "WP MINI PLUS Destek",
                                            color = Color.White,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Geliştirici: SeRHaT GüNeR • Kredi: CEZALI GENÇ (SG)",
                                            color = Color(0xFFD1FAE5),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Resmi Proje Deposu: ${WpUpdateManager.REPO_HTML_URL}",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontFamily = mono
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            ExternalLinkCoordinator.openEmail(
                                                context,
                                                LegalContentRepository.contactInfo.email,
                                                "WP Mini Plus Destek"
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("E-posta")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ExternalLinkCoordinator.openDialer(
                                                context,
                                                LegalContentRepository.contactInfo.phoneDialable
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ara")
                                    }
                                }
                            }
                        }
                    }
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
                            SupportActionRow(
                                icon = Icons.Rounded.BugReport,
                                title = "Hata Bildir (GitHub Issues)",
                                subtitle = "${BuildConfig.GITHUB_REPO} deposunda hazır rapor aç",
                                onClick = { activeFeedbackType = GitHubFeedbackType.BUG }
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.Lightbulb,
                                title = "Özellik İste",
                                subtitle = "Yeni geliştirme önerilerini GitHub'a ilet",
                                onClick = { activeFeedbackType = GitHubFeedbackType.FEATURE }
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                title = "Geri Bildirim Gönder",
                                subtitle = "Arayüz ve performans görüşlerini paylaş",
                                onClick = { activeFeedbackType = GitHubFeedbackType.FEEDBACK }
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.Code,
                                title = "GitHub Proje Deposunu Aç",
                                subtitle = WpUpdateManager.REPO_HTML_URL,
                                onClick = { ExternalLinkCoordinator.openUrl(context, WpUpdateManager.REPO_HTML_URL) }
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.Info,
                                title = "Tanılama ve Çökme Kayıtları",
                                subtitle = if (AppLogManager.hasCrashLog(context)) {
                                    "Çökme raporu mevcut — dışa aktar veya paylaş"
                                } else {
                                    "Çalışma günlüklerini incele ve dışa aktar"
                                },
                                onClick = { showDiagnosticsDialog = true }
                            )
                        }
                    }
                }

                item {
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
                            Text(
                                text = "Veri Aktarımı & Kimlik Planı (${BuildConfig.APPLICATION_ID})",
                                color = colors.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Mevcut kurulum uyumluluğu için paket kimliği (${BuildConfig.APPLICATION_ID}) korunmaktadır. Gelecekte bağımsız paket kimliğine geçmek isterseniz önce yerel sohbet ve oturum verilerinizi SHA-256 doğrulamalı arşiv olarak dışa aktarabilirsiniz.",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                            migrationStatus?.let { msg ->
                                Text(
                                    text = msg,
                                    color = colors.brightGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        exportBackupLauncher.launch("wp-mini-plus-backup-${System.currentTimeMillis()}.zip")
                                    },
                                    enabled = !migrationBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGreen,
                                        contentColor = colors.accentGreen.contrastingContentColor()
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("support_export_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Dışa Aktar", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                    },
                                    enabled = !migrationBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("support_import_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("İçe Aktar")
                                }
                            }
                        }
                    }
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
                            SupportActionRow(
                                icon = Icons.Rounded.SystemUpdate,
                                title = "Güncelleme Merkezine Git",
                                subtitle = "Sürüm kontrolü, APK indirme, SHA-256 ve imza denetimi",
                                onClick = onOpenUpdateCenter
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.Security,
                                title = "İzin Yönetimi Ekranı",
                                subtitle = "Kamera, mikrofon, bildirim ve pil izinlerini yönet",
                                onClick = onOpenPermissions
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            SupportActionRow(
                                icon = Icons.Rounded.Info,
                                title = "Hakkında ve Yasal Bilgiler",
                                subtitle = "Gizlilik Politikası, Kullanım Koşulları, Telif ve MIT/BSL Lisansları",
                                onClick = { onOpenAboutLegal(null) }
                            )
                        }
                    }
                }
            }
        }
    }

    activeFeedbackType?.let { type ->
        GitHubFeedbackDialog(
            initialType = type,
            onDismiss = { activeFeedbackType = null }
        )
    }

    if (showDiagnosticsDialog) {
        DiagnosticsLogsDialog(
            onDismiss = { showDiagnosticsDialog = false }
        )
    }
}

@Composable
private fun SupportActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.accentGreen.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = colors.accentGreen,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}
