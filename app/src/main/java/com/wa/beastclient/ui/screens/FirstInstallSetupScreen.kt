package com.wa.beastclient.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.wa.beastclient.R
import com.wa.beastclient.core.calling.OfficialWhatsAppHelper
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.calling.OfficialWhatsAppCallCoexistenceSection
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.WuppThemeMode

private data class SetupPermissionSnapshot(
    val notificationsGranted: Boolean,
    val mediaGranted: Boolean,
    val micGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val officialWhatsAppPkg: String?
) {
    val allRuntimeGranted: Boolean
        get() = notificationsGranted && mediaGranted && micGranted

    val allReady: Boolean
        get() = allRuntimeGranted && batteryUnrestricted
}

private fun readSetupSnapshot(context: Context): SetupPermissionSnapshot {
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    val mediaGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
    }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    return SetupPermissionSnapshot(
        notificationsGranted = notifGranted,
        mediaGranted = mediaGranted,
        micGranted = micGranted,
        batteryUnrestricted = batteryOk,
        officialWhatsAppPkg = OfficialWhatsAppHelper.findInstalledPackage(context)
    )
}

private fun missingRuntimePermissions(snapshot: SetupPermissionSnapshot): List<String> {
    val missing = mutableListOf<String>()
    if (!snapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        missing.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    if (!snapshot.mediaGranted) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            missing.add(Manifest.permission.READ_MEDIA_IMAGES)
            missing.add(Manifest.permission.READ_MEDIA_VIDEO)
            missing.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            missing.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    if (!snapshot.micGranted) {
        missing.add(Manifest.permission.RECORD_AUDIO)
    }
    return missing
}

private fun openBatteryOptimizationPrompt(context: Context) {
    WaRealtimeService.openBatteryOptimizationSettings(context)
}

private fun openAppPermissionSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
}

@Composable
fun FirstInstallSetupScreen(
    onCompleteSetup: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    remember(context) { StealthMatrixManager.init(context); true }
    val stealth by StealthMatrixManager.config.collectAsState()
    var refreshTick by remember { mutableIntStateOf(0) }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snapshot = remember(refreshTick) { readSetupSnapshot(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    val mediaPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
    ) {
        if (colors.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.accentGreen.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Centered Royal Luxury Logo + SG Edition Badge (Left Reference Phone)
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.elevatedBar)
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                listOf(colors.brightGreen, colors.accentGreen.copy(alpha = 0.45f))
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.wp_mini_plus_mark),
                        contentDescription = "Wp Mini Plus Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Wp Mini Plus",
                        color = colors.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x26FFD54F),
                        modifier = Modifier.border(
                            width = 0.9.dp,
                            color = Color(0xAAFFD54F),
                            shape = RoundedCornerShape(999.dp)
                        )
                    ) {
                        Text(
                            text = "SG EDITION",
                            color = Color(0xFFFFD54F),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "FİKİR → KOD → PROJE → GELECEK",
                    color = colors.brightGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Başlamadan önce mesajların anlık iletilmesi, medyanın kaydedilmesi ve arka plan senkronizasyonu için izinleri onaylayın.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        WuppThemeMode.AMOLED to "AMOLED Royal",
                        WuppThemeMode.DARK to "Premium Dark",
                        WuppThemeMode.LIGHT to "Light Mode"
                    ).forEach { (mode, label) ->
                        val active = stealth.themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.accentGreen.copy(alpha = 0.18f) else colors.elevatedBar,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (active) 1.2.dp else 0.7.dp,
                                    color = if (active) colors.accentGreen else colors.divider,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    StealthMatrixManager.updateConfig { cfg ->
                                        cfg.copy(
                                            themeMode = mode,
                                            pureBlackOled = mode == WuppThemeMode.AMOLED
                                        )
                                    }
                                }
                                .testTag("setup_theme_chip_${mode.storageKey}")
                        ) {
                            Text(
                                text = label,
                                color = if (active) colors.brightGreen else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accentGreen.copy(alpha = 0.10f))
                        .border(1.dp, colors.accentGreen.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.brightGreen,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "WhatsApp ile birlikte çalışır — bağımsız istemci",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Wp Mini Plus bağlı yardımcı istemci olarak çalışır; WhatsApp LLC veya Meta ile bağlantılı değildir. Aramalar, Bir Kez medya ve 14 günlük cihaz bağlantısı için resmi WhatsApp'ı yüklü tutun.",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val setupCardBorder = colors.accentGreen.copy(alpha = if (colors.isDark) 0.22f else 0.18f)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.elevatedBar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.85.dp, setupCardBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SetupChecklistRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Bildirimler",
                            subtitle = "Yeni mesaj uyarılarını anlık göster (senkronizasyon bildirimini Ayarlar'dan gizleyebilirsin)",
                            granted = snapshot.notificationsGranted,
                            actionLabel = "İzin Ver",
                            onActionClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                } else {
                                    refreshTick++
                                }
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        SetupChecklistRow(
                            icon = Icons.Rounded.PermMedia,
                            title = "Fotoğraf, Video ve Ses",
                            subtitle = "Medya ve durum güncellemelerini yerel olarak görüntüle, gönder ve kaydet",
                            granted = snapshot.mediaGranted,
                            actionLabel = "İzin Ver",
                            onActionClick = { permissionLauncher.launch(mediaPermissions) }
                        )
                        HorizontalDivider(color = colors.divider)
                        SetupChecklistRow(
                            icon = Icons.Rounded.Mic,
                            title = "Mikrofon",
                            subtitle = "Sohbetlerde ve gruplarda sesli mesaj kaydet ve gönder",
                            granted = snapshot.micGranted,
                            actionLabel = "İzin Ver",
                            onActionClick = {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        SetupChecklistRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            title = "Arka Plan Çalışması",
                            subtitle = "Ekran kilitliyken bile mesajların anlık gelmesi için pil kısıtlamasını kaldır",
                            granted = snapshot.batteryUnrestricted,
                            actionLabel = "Etkinleştir",
                            onActionClick = { openBatteryOptimizationPrompt(context) }
                        )
                    }
                }

                if (snapshot.officialWhatsAppPkg != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OfficialWhatsAppCallCoexistenceSection(
                        officialPkg = snapshot.officialWhatsAppPkg,
                        stealth = stealth
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!snapshot.allRuntimeGranted) {
                    Text(
                        text = "Yanlışlıkla reddettiysen Uygulama Ayarlarını Aç",
                        color = colors.accentGreen,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { openAppPermissionSettings(context) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val missing = missingRuntimePermissions(snapshot)
                val primaryLabel = when {
                    missing.isNotEmpty() -> "İzinleri Ver (${missing.size})"
                    !snapshot.batteryUnrestricted -> "Arka Plan Çalışmasına İzin Ver"
                    else -> "Wp Mini Plus'a Devam Et"
                }

                Button(
                    onClick = {
                        when {
                            missing.isNotEmpty() -> permissionLauncher.launch(missing.toTypedArray())
                            !snapshot.batteryUnrestricted -> openBatteryOptimizationPrompt(context)
                            else -> onCompleteSetup()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentGreen,
                        contentColor = Color(0xFF020805)
                    ),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("setup_primary_button")
                ) {
                    Text(
                        text = primaryLabel,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(onClick = onCompleteSetup) {
                    Text(
                        text = if (snapshot.allReady) "Wp Mini Plus'a Gir" else "Yine de devam et",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupChecklistRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onActionClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (granted) colors.pillActiveBg else colors.accentGreen.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (granted) colors.brightGreen else colors.accentGreen,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "İzin Verildi",
                tint = colors.brightGreen,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accentGreen.copy(alpha = 0.16f))
                    .border(0.8.dp, colors.accentGreen.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = colors.brightGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
