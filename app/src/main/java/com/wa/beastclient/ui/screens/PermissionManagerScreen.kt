package com.wa.beastclient.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor

data class ManagedPermissionItem(
    val key: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val permissions: Array<String>,
    val granted: Boolean,
    val isSystemSetting: Boolean = false
)

internal fun evaluateManagedPermissions(context: Context): List<ManagedPermissionItem> {
    fun hasPerm(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val notifPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.POST_NOTIFICATIONS)
    } else emptyArray()
    val notifOk = notifPerms.isEmpty() || notifPerms.all(::hasPerm)

    val mediaPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    val mediaOk = mediaPerms.all(::hasPerm)

    val micOk = hasPerm(Manifest.permission.RECORD_AUDIO)
    val camOk = hasPerm(Manifest.permission.CAMERA)
    val contactsOk = hasPerm(Manifest.permission.READ_CONTACTS)
    val locationOk = hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)

    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    return listOf(
        ManagedPermissionItem(
            key = "notifications",
            title = "Bildirimler",
            description = "Yeni mesajlar, aramalar ve güncelleme uyarıları için gereklidir.",
            icon = Icons.Rounded.Notifications,
            permissions = notifPerms,
            granted = notifOk
        ),
        ManagedPermissionItem(
            key = "microphone",
            title = "Mikrofon",
            description = "Sesli mesaj kaydetme ve sesli/görüntülü aramalar için kullanılır.",
            icon = Icons.Rounded.Mic,
            permissions = arrayOf(Manifest.permission.RECORD_AUDIO),
            granted = micOk
        ),
        ManagedPermissionItem(
            key = "camera",
            title = "Kamera",
            description = "Görüntülü aramalar ve sohbet içi fotoğraf/video çekimi için kullanılır.",
            icon = Icons.Rounded.CameraAlt,
            permissions = arrayOf(Manifest.permission.CAMERA),
            granted = camOk
        ),
        ManagedPermissionItem(
            key = "media",
            title = "Medya ve Ses Dosyaları",
            description = "Fotoğraf, video, belge ve ses kayıtlarını sohbetlerde işlemek için gereklidir.",
            icon = Icons.Rounded.PermMedia,
            permissions = mediaPerms,
            granted = mediaOk
        ),
        ManagedPermissionItem(
            key = "contacts",
            title = "Kişiler (İsteğe Bağlı)",
            description = "Yalnızca cihazınızda kişi adlarını eşlemek için yerel olarak okunur.",
            icon = Icons.Rounded.Contacts,
            permissions = arrayOf(Manifest.permission.READ_CONTACTS),
            granted = contactsOk
        ),
        ManagedPermissionItem(
            key = "location",
            title = "Konum (İsteğe Bağlı)",
            description = "Sohbet içinde kendi isteğinizle konum paylaşırken kullanılır.",
            icon = Icons.Rounded.LocationOn,
            permissions = arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            ),
            granted = locationOk
        ),
        ManagedPermissionItem(
            key = "battery",
            title = "Kısıtlamasız Arka Plan Çalışması",
            description = "Arka plan senkronizasyonunun sistem tarafından durdurulmasını önler.",
            icon = Icons.Rounded.BatteryChargingFull,
            permissions = emptyArray(),
            granted = batteryOk,
            isSystemSetting = true
        )
    )
}

@Composable
fun PermissionManagerScreen(
    onBack: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val items = remember(refreshTick) { evaluateManagedPermissions(context) }
    val grantedCount = items.count { it.granted }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("permission_manager_screen")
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
                            .testTag("permission_manager_back_button")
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
                            text = "İzin Yönetimi",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$grantedCount / ${items.size} izin etkin",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Sistem Uygulama Ayarları",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.key }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.elevatedBar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, colors.divider, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !item.granted) {
                                    if (item.isSystemSetting) {
                                        WaRealtimeService.openBatteryOptimizationSettings(context)
                                    } else if (item.permissions.isNotEmpty()) {
                                        launcher.launch(item.permissions)
                                    }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.granted) colors.pillActiveBg else colors.quotedBg
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = if (item.granted) colors.brightGreen else colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.description,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            if (item.granted) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "İzin Verildi",
                                    tint = colors.brightGreen
                                )
                            } else {
                                Button(
                                    onClick = {
                                        if (item.isSystemSetting) {
                                            WaRealtimeService.openBatteryOptimizationSettings(context)
                                        } else if (item.permissions.isNotEmpty()) {
                                            launcher.launch(item.permissions)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGreen,
                                        contentColor = colors.accentGreen.contrastingContentColor()
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("İzin Ver", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Android Sistem İzin Ayarlarını Aç")
                    }
                }
            }
        }
    }
}
