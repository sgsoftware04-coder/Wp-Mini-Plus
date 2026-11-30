package com.wa.beastclient.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.wa.beastclient.R
import com.wa.beastclient.domain.accounts.AccountSlot
import com.wa.beastclient.domain.security.AppLockConfig
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.domain.security.AppLockMode
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.components.OwnProfileUi

@Composable
fun HesapSubPage(
    bottomPadding: Dp,
    accounts: List<AccountSlot>,
    activeAccountId: String,
    ownProfile: OwnProfileUi,
    onBack: () -> Unit,
    onOpenProfileEditor: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenAccountPrivacy: () -> Unit,
    onOpenBlockedContacts: () -> Unit,
    onOpenCompanionScope: () -> Unit,
    onOpenQr: () -> Unit
) {
    val activeAccount = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()
    val acctSubtitle = buildString {
        if (activeAccount != null) {
            append(activeAccount.displayTitle)
            val phone = activeAccount.displayPhone
            if (phone.isNotBlank()) append(" ($phone)")
            append(" · ")
        }
        append(if (accounts.size == 1) "1 hesap · Eklemek için dokun" else "${accounts.size} hesap")
    }

    WpSettingsSubPageScaffold(
        title = "Hesap",
        subtitle = "Profil, çoklu hesap ve WhatsApp hesap gizliliği",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Profil ve Kimlik") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Person,
                title = "WhatsApp Profilini Düzenle",
                subtitle = ownProfile.pushName.ifBlank { "Görünen ad ve hakkımda bilgisini güncelle" },
                onClick = onOpenProfileEditor
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.QrCode2,
                title = "QR Kodum ve Tarayıcı",
                subtitle = "Kişi QR kodunu paylaş veya yeni kişi tara",
                showDivider = false,
                onClick = onOpenQr
            )
        }

        WpLuxurySectionCard(title = "Hesap Yönetimi") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.ManageAccounts,
                title = "Hesap Değiştir veya Ekle",
                subtitle = acctSubtitle,
                badgeText = "${accounts.size}",
                onClick = onOpenAccountSwitcher
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.AdminPanelSettings,
                title = stringResource(R.string.settings_wa_privacy_title),
                subtitle = stringResource(R.string.settings_wa_privacy_subtitle),
                onClick = onOpenAccountPrivacy
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Block,
                title = stringResource(R.string.settings_blocked_contacts_title),
                subtitle = stringResource(R.string.settings_blocked_contacts_subtitle),
                onClick = onOpenBlockedContacts
            )
            WpLuxuryActionRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.settings_account_limits_title),
                subtitle = stringResource(R.string.settings_account_limits_subtitle),
                showDivider = false,
                onClick = onOpenCompanionScope
            )
        }
    }
}

@Composable
fun GizlilikSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    onBack: () -> Unit
) {
    WpSettingsSubPageScaffold(
        title = "Gizlilik",
        subtitle = "Hayalet mod, okundu bilgisi ve koruma kalkanları",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Çevrimiçi ve Varlık Gizliliği") {
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Flight,
                title = "Çevrimdışı Mod (Senkronizasyonu Duraklat)",
                subtitle = "Diğer uygulamalar açık kalırken WhatsApp bağlantısını duraklatır",
                checked = stealth.offlineMode,
                onCheckedChange = { viewModel.setOfflineMode(it) }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.VisibilityOff,
                title = "Hayalet Mod (Son Görülmeyi Dondur)",
                subtitle = "Çevrimiçi durumunu gizler ve son görülmeyi sabit tutar",
                checked = stealth.ghostPresence,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(ghostPresence = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Shield,
                title = "Giden Etkinlik Onayı",
                subtitle = "Hayalet mod açıkken mesaj/tepki göndermeden önce onay ister",
                checked = stealth.ghostOutboundGuardPrompt,
                enabled = stealth.ghostPresence,
                showDivider = false,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(ghostOutboundGuardPrompt = it) } }
            )
        }

        WpLuxurySectionCard(title = "Okundu ve Etkileşim Kalkanları") {
            WpLuxurySwitchRow(
                icon = Icons.Rounded.CheckCircle,
                title = "Okundu Bilgisini Gizle (Mavi Tik)",
                subtitle = "Gelen mesajları gönderene mavi tik gitmeden oku",
                checked = stealth.hideReadReceipts,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(hideReadReceipts = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Campaign,
                title = "Sesli Mesaj Dinlendi Bilgisini Gizle",
                subtitle = "Sesli mesajları oynatıldı işareti göndermeden dinle",
                checked = stealth.hidePlayedReceipts,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(hidePlayedReceipts = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Shield,
                title = "Yazıyor ve Ses Kaydediyor Gizle",
                subtitle = "Sohbetlerde yazıyor ve ses kaydediyor bildirimini engeller",
                checked = stealth.hideTypingRecording,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(hideTypingRecording = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.DeleteSweep,
                title = "Silinen Mesaj ve Durum Koruması",
                subtitle = "Herkesten silinen mesajları, medyayı ve durumları saklar",
                checked = stealth.antiDeleteEnabled,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(antiDeleteEnabled = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Lock,
                title = "Süreli Mesaj Bağışıklığı",
                subtitle = "Kaybolan mesajların yerel sohbetlerden silinmesini önler",
                checked = stealth.disappearingImmunity,
                showDivider = false,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(disappearingImmunity = it) } }
            )
        }

        WpLuxurySectionCard(title = "Sohbet İçi Mahremiyet Maskeleme") {
            WpLuxurySwitchRow(
                icon = Icons.Rounded.VisibilityOff,
                title = "Sohbette İsim ve Profil Fotoğrafını Gizle",
                subtitle = "Hem kişi adlarını hem profil resimlerini maskeler",
                checked = stealth.hideChatContactNames && stealth.hideChatProfilePictures,
                onCheckedChange = { enabled ->
                    viewModel.updateGlobalStealth { c ->
                        c.copy(hideChatContactNames = enabled, hideChatProfilePictures = enabled)
                    }
                }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Person,
                title = "Sohbette Kişi İsimlerini Gizle",
                checked = stealth.hideChatContactNames,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(hideChatContactNames = it) } }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Image,
                title = "Sohbette Profil Fotoğraflarını Gizle",
                checked = stealth.hideChatProfilePictures,
                showDivider = false,
                onCheckedChange = { viewModel.updateGlobalStealth { c -> c.copy(hideChatProfilePictures = it) } }
            )
        }
    }
}

@Composable
fun GuvenlikSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    stealth: GlobalStealthConfig,
    appLockConfig: AppLockConfig,
    onBack: () -> Unit,
    onOpenAppLockDialog: () -> Unit,
    onOpenPermissionManager: () -> Unit
) {
    val lockSubtitle = when {
        appLockConfig.mode == AppLockMode.DEVICE -> stringResource(R.string.settings_applock_row_subtitle_device)
        appLockConfig.mode == AppLockMode.CUSTOM_PIN -> stringResource(R.string.settings_applock_row_subtitle_pin)
        appLockConfig.hasSecretCode -> stringResource(R.string.settings_applock_row_subtitle_secret)
        else -> stringResource(R.string.settings_applock_row_subtitle_off)
    }

    WpSettingsSubPageScaffold(
        title = "Güvenlik",
        subtitle = "Uygulama kilidi, biyometrik ve kasa koruması",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        WpLuxurySectionCard(title = "Erişim ve Biyometrik Kilit") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.settings_applock_row_title),
                subtitle = lockSubtitle,
                badgeText = if (appLockConfig.mode != AppLockMode.OFF || appLockConfig.hasSecretCode) "AKTİF" else null,
                onClick = onOpenAppLockDialog
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Shield,
                title = "Medya Kasası Kilidi",
                subtitle = "Bir Kez ve gizli durum klasörlerini cihaz/PIN kilidiyle koru",
                checked = stealth.vaultLockEnabled,
                onCheckedChange = { viewModel.setVaultLockEnabled(it) }
            )
            WpLuxurySwitchRow(
                icon = Icons.Rounded.Image,
                title = stringResource(R.string.settings_allow_screenshots_title),
                subtitle = stringResource(R.string.settings_allow_screenshots_subtitle),
                checked = appLockConfig.allowScreenshots,
                showDivider = appLockConfig.mode != AppLockMode.OFF,
                onCheckedChange = { AppLockManager.setAllowScreenshots(it) }
            )
            if (appLockConfig.mode != AppLockMode.OFF) {
                WpLuxuryActionRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.settings_lock_now_title),
                    subtitle = stringResource(R.string.settings_lock_now_subtitle),
                    showDivider = false,
                    onClick = { AppLockManager.lockNow() }
                )
            }
        }

        WpLuxurySectionCard(title = "Sistem İzinleri") {
            WpLuxuryActionRow(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "İzin Yönetimi Ekranı",
                subtitle = "Tüm cihaz izinlerini tek merkezden incele ve yönet",
                showDivider = false,
                onClick = onOpenPermissionManager
            )
        }
    }
}
