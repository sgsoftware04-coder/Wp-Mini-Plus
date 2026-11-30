package com.wa.beastclient.ui.screens.settings

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.text.format.Formatter
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.data.media.UltraMediaCategory
import com.wa.beastclient.data.media.UltraMediaIndexer
import com.wa.beastclient.data.media.UltraMediaItem
import com.wa.beastclient.domain.stealth.AutoDownloadNetwork
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedyaSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    customStickerCount: Int,
    onBack: () -> Unit,
    onEditAutoDownload: (AutoDownloadNetwork) -> Unit,
    onOpenGalleryContacts: () -> Unit,
    onOpenMediaVault: () -> Unit,
    onOpenStickerStudio: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    var mediaItems by remember { mutableStateOf<List<UltraMediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(UltraMediaCategory.ALL) }
    var previewItem by remember { mutableStateOf<UltraMediaItem?>(null) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    val activePlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activePlayer.value?.stop() }
            runCatching { activePlayer.value?.release() }
            activePlayer.value = null
        }
    }

    LaunchedEffect(refreshNonce) {
        loading = true
        mediaItems = UltraMediaIndexer.scanLocalMedia(context)
        loading = false
    }

    val filteredItems = remember(mediaItems, selectedCategory) {
        if (selectedCategory == UltraMediaCategory.ALL) mediaItems
        else mediaItems.filter { it.category == selectedCategory }
    }
    val totalMediaBytes = remember(mediaItems) { mediaItems.sumOf { it.sizeBytes } }
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    fun toggleAudioPlay(item: UltraMediaItem) {
        val currentPath = playingPath
        runCatching { activePlayer.value?.stop() }
        runCatching { activePlayer.value?.release() }
        activePlayer.value = null
        if (currentPath == item.file.absolutePath) {
            playingPath = null
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(item.file.absolutePath)
                setOnCompletionListener {
                    playingPath = null
                    runCatching { release() }
                    activePlayer.value = null
                }
                prepare()
                start()
            }
            activePlayer.value = mp
            playingPath = item.file.absolutePath
        }.onFailure {
            playingPath = null
            Toast.makeText(context, "Ses dosyası oynatılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    WpSettingsSubPageScaffold(
        title = "Ultra Medya Merkezi",
        subtitle = "${mediaItems.size} dosya · ${Formatter.formatShortFileSize(context, totalMediaBytes)}",
        bottomPadding = bottomPadding,
        onBack = onBack,
        headerAction = {
            IconButton(
                onClick = { refreshNonce++ },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = colors.brightGreen)
            }
        }
    ) {
        WpLuxurySectionCard(title = "Medya Kasası ve İndirme Ayarları") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Shield,
                title = "Medya Kasası ve Arama Kayıtları",
                subtitle = "Bir Kez, Durum ve arama ses kayıtları klasörü",
                badgeText = if (stealth.vaultLockEnabled) "KİLİTLİ" else "AÇIK",
                onClick = onOpenMediaVault
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.AutoFixHigh,
                title = "Çıkartma Stüdyosu",
                subtitle = "Şeffaf WebP çıkartmalar oluştur",
                badgeText = if (customStickerCount > 0) "$customStickerCount" else null,
                onClick = onOpenStickerStudio
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.CloudDownload,
                title = "Medya Otomatik İndirme",
                checked = stealth.autoDownloadEnabled,
                onCheckedChange = { viewModel.setAutoDownloadEnabled(it) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.SignalCellularAlt,
                title = "Mobil Veri Kullanırken",
                subtitle = if (stealth.autoDownloadEnabled) {
                    StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadMobileMask)
                } else "Ayarlamak için otomatik indirmeyi açın",
                enabled = stealth.autoDownloadEnabled,
                onClick = { onEditAutoDownload(AutoDownloadNetwork.MOBILE) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Wifi,
                title = "Wi-Fi Bağlıyken",
                subtitle = if (stealth.autoDownloadEnabled) {
                    StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadWifiMask)
                } else "Ayarlamak için otomatik indirmeyi açın",
                enabled = stealth.autoDownloadEnabled,
                onClick = { onEditAutoDownload(AutoDownloadNetwork.WIFI) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Flight,
                title = "Dolaşımda (Roaming)",
                subtitle = if (stealth.autoDownloadEnabled) {
                    StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadRoamingMask)
                } else "Ayarlamak için otomatik indirmeyi açın",
                enabled = stealth.autoDownloadEnabled,
                onClick = { onEditAutoDownload(AutoDownloadNetwork.ROAMING) }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Collections,
                title = "Galeri Medya Görünürlüğü",
                subtitle = "Yeni indirilen medyayı telefon galerisinde göster",
                checked = stealth.mediaVisibilityInGallery,
                onCheckedChange = { viewModel.setMediaVisibilityInGallery(it) }
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.VisibilityOff,
                title = "Kişi Medyasını Galeriden Gizle",
                subtitle = if (stealth.hiddenGalleryJids.isEmpty()) "Belirli sohbetleri galeriden gizle"
                else "${stealth.hiddenGalleryJids.size} sohbet galeriden gizleniyor",
                enabled = stealth.mediaVisibilityInGallery,
                showDivider = false,
                onClick = onOpenGalleryContacts
            )
        }

        WpLuxurySectionCard(title = "Yerel Medya Gezgini") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(UltraMediaCategory.entries) { cat ->
                    val count = if (cat == UltraMediaCategory.ALL) mediaItems.size else mediaItems.count { it.category == cat }
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) colors.brightGreen.copy(alpha = 0.2f) else colors.appSurface)
                            .border(1.dp, if (active) colors.brightGreen else colors.divider, CircleShape)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("media_cat_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = "${cat.label} ($count)",
                            color = if (active) colors.brightGreen else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.brightGreen, modifier = Modifier.size(28.dp))
                }
            } else if (filteredItems.isEmpty()) {
                Text(
                    text = "Bu kategoride henüz yerel medya dosyası bulunamadı.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                filteredItems.take(50).forEach { item ->
                    val isAudio = item.mimeType.startsWith("audio/") || item.category == UltraMediaCategory.CALL_RECORDING
                    val isPlaying = playingPath == item.file.absolutePath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isAudio) toggleAudioPlay(item) else previewItem = item
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UltraMediaThumbnail(item = item, isPlaying = isPlaying)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.sourceBucket} · ${Formatter.formatShortFileSize(context, item.sizeBytes)} · ${dateFmt.format(Date(item.modifiedAtMs))}",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isAudio) {
                            IconButton(
                                onClick = { toggleAudioPlay(item) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                    tint = colors.brightGreen
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val res = UltraMediaIndexer.exportItemToGallery(context, item)
                                    val msg = if (res.isSuccess) "Galeriye kaydedildi" else "Kaydedilemedi"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Galeriye kaydet", tint = colors.brightGreen, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (playingPath == item.file.absolutePath) toggleAudioPlay(item)
                                runCatching { item.file.delete() }
                                refreshNonce++
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        AlertDialog(
            onDismissRequest = { previewItem = null },
            containerColor = colors.elevatedBar,
            title = {
                Text(
                    text = item.name,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (item.mimeType.startsWith("image/")) {
                        var bmp by remember(item.file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
                        LaunchedEffect(item.file.absolutePath) {
                            bmp = withContext(Dispatchers.IO) {
                                runCatching { BitmapFactory.decodeFile(item.file.absolutePath) }.getOrNull()
                            }
                        }
                        bmp?.let { decoded ->
                            Image(
                                bitmap = decoded.asImageBitmap(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                    Text(
                        text = "Kategori: ${item.category.label} (${item.sourceBucket})\nBoyut: ${Formatter.formatShortFileSize(context, item.sizeBytes)}\nTarih: ${dateFmt.format(Date(item.modifiedAtMs))}",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val res = UltraMediaIndexer.exportItemToGallery(context, item)
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Galeriye aktarıldı" else "Aktarılamadı",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text("Galeriye Kaydet", color = colors.brightGreen)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewItem = null }) {
                    Text("Kapat", color = colors.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun UltraMediaThumbnail(item: UltraMediaItem, isPlaying: Boolean) {
    val colors = LocalWaColors.current
    val icon = when (item.category) {
        UltraMediaCategory.VIDEO -> Icons.Rounded.Videocam
        UltraMediaCategory.AUDIO, UltraMediaCategory.CALL_RECORDING ->
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.Audiotrack
        UltraMediaCategory.DOCUMENT -> Icons.Rounded.Description
        else -> Icons.Rounded.PermMedia
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.brightGreen.copy(alpha = if (isPlaying) 0.25f else 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(21.dp))
    }
}
