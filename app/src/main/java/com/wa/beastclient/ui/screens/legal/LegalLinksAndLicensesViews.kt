package com.wa.beastclient.ui.screens.legal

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wa.beastclient.core.links.DefaultLinkHelper
import com.wa.beastclient.core.links.ExternalLinkCoordinator
import com.wa.beastclient.core.links.ExternalLinkPreferences
import com.wa.beastclient.core.links.LinkOpenMode
import com.wa.beastclient.core.links.LinkValidationResult
import com.wa.beastclient.core.links.LinkValidator
import com.wa.beastclient.domain.legal.LegalContentRepository
import com.wa.beastclient.ui.components.ExpressiveSegmentPosition
import com.wa.beastclient.ui.components.ExpressiveSegmentedGroup
import com.wa.beastclient.ui.components.ExpressiveSegmentedSwitchRow
import com.wa.beastclient.ui.components.SiteFaviconBadge
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExternalLinkPreferencesView(
    linkMetadataViewModel: LinkMetadataViewModel = viewModel()
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    LaunchedEffect(context) {
        ExternalLinkPreferences.init(context)
    }
    val prefs by ExternalLinkPreferences.state.collectAsState()
    val recentLinks by linkMetadataViewModel.recentLinks.collectAsStateWithLifecycle()
    val installedBrowsers = remember(context) {
        ExternalLinkPreferences.queryInstalledBrowsers(context)
    }
    var testUrlInput by remember { mutableStateOf(LegalContentRepository.contactInfo.websiteUrl) }
    val testValidation = remember(testUrlInput) { LinkValidator.validateAndNormalizeUrl(testUrlInput) }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ExpressiveSegmentedGroup(title = "Bağlantı Açma Davranışı") {
                LinkOpenMode.entries.forEachIndexed { idx, mode ->
                    val selected = prefs.openMode == mode
                    Surface(
                        color = colors.elevatedBar,
                        shape = when (idx) {
                            0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                            LinkOpenMode.entries.lastIndex -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                            else -> RoundedCornerShape(0.dp)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                ExternalLinkPreferences.update(context) { it.copy(openMode = mode) }
                            }
                            .testTag("link_mode_${mode.storageKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    ExternalLinkPreferences.update(context) { it.copy(openMode = mode) }
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accentGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title,
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = mode.subtitle,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            ExpressiveSegmentedGroup(title = "Güvenlik ve Doğrulama") {
                ExpressiveSegmentedSwitchRow(
                    icon = Icons.Rounded.Security,
                    title = "Şifrelenmemiş HTTP Bağlantılarında Uyar",
                    subtitle = "http:// bağlantıları açılmadan önce tarayıcı seçicide uyarı gösterir",
                    checked = prefs.warnOnUnencryptedHttp,
                    position = ExpressiveSegmentPosition.SINGLE,
                    onCheckedChange = { checked ->
                        ExternalLinkPreferences.update(context) { it.copy(warnOnUnencryptedHttp = checked) }
                    }
                )
            }
        }

        item {
            ExpressiveSegmentedGroup(title = "Desteklenen ve Yüklü Tarayıcılar") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBar,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (installedBrowsers.isEmpty()) {
                            Text(
                                text = "Cihazda ek harici tarayıcı algılanmadı. Sistem varsayılanı kullanılacaktır.",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        } else {
                            Text(
                                text = "Tercih edilen tarayıcıyı seçin (Chrome, Firefox, Edge ve diğer uyumlu tarayıcılar):",
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                            installedBrowsers.forEach { browser ->
                                val selected = prefs.preferredBrowserPackage == browser.packageName
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.pillActiveBg else colors.appSurface)
                                        .clickable {
                                            ExternalLinkPreferences.update(context) {
                                                it.copy(
                                                    preferredBrowserPackage = browser.packageName,
                                                    openMode = LinkOpenMode.PREFERRED_BROWSER
                                                )
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            ExternalLinkPreferences.update(context) {
                                                it.copy(
                                                    preferredBrowserPackage = browser.packageName,
                                                    openMode = LinkOpenMode.PREFERRED_BROWSER
                                                )
                                            }
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = colors.accentGreen)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = browser.displayName,
                                            color = if (selected) colors.pillActiveText else colors.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = browser.packageName,
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bağlantı Doğrulama ve Açma Testi",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = testUrlInput,
                        onValueChange = { testUrlInput = it },
                        singleLine = true,
                        label = { Text("HTTP veya HTTPS URL") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("link_test_input")
                    )
                    when (testValidation) {
                        is LinkValidationResult.Valid -> {
                            Text(
                                text = "Geçerli bağlantı (${testValidation.scheme.uppercase()} · ${testValidation.host})",
                                color = colors.accentGreen,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        is LinkValidationResult.Invalid -> {
                            Text(
                                text = testValidation.reason,
                                color = colors.antiDeleteRed,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ExternalLinkCoordinator.openUrl(context, testUrlInput) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentGreen,
                                contentColor = colors.accentGreen.contrastingContentColor()
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("link_test_open_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aç", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { ExternalLinkCoordinator.copyLink(context, testUrlInput) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = { ExternalLinkCoordinator.shareLink(context, testUrlInput) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Paylaş", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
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
                    .testTag("link_metadata_history_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bağlantı Geçmişi ve Meta Verileri",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Başlık, site simgesi (Coil) ve son erişim zamanı yerel Room veritabanında saklanır.",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                        if (recentLinks.isNotEmpty()) {
                            TextButton(
                                onClick = { linkMetadataViewModel.clearHistory() },
                                modifier = Modifier.testTag("clear_link_history_button")
                            ) {
                                Text("Temizle", color = colors.antiDeleteRed, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (recentLinks.isEmpty()) {
                        Text(
                            text = "Henüz kaydedilmiş bağlantı geçmişi yok. Açtığınız bağlantılar burada başlık, site simgesi ve son erişim zamanıyla görünür.",
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    } else {
                        recentLinks.forEach { entry ->
                            val isHttps = entry.scheme.equals("https", ignoreCase = true)
                            val accessedText = if (entry.lastAccessedAt > 0L) {
                                dateFormatter.format(Date(entry.lastAccessedAt))
                            } else {
                                "Bilinmiyor"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.appSurface)
                                    .clickable { ExternalLinkCoordinator.openUrl(context, entry.normalizedUrl) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SiteFaviconBadge(
                                    faviconUrl = entry.faviconUrl,
                                    isHttps = isHttps,
                                    size = 34.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title.ifBlank { entry.host },
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.normalizedUrl,
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Son erişim: $accessedText · ${entry.accessCount} kez",
                                        color = colors.accentGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                IconButton(
                                    onClick = { linkMetadataViewModel.deleteLink(entry.normalizedUrl) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Bağlantı kaydını sil",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DefaultLinkSettingsView() {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val snapshot = remember(context) { DefaultLinkHelper.getDomainVerificationSnapshot(context) }
    val assetLinksJson = remember(snapshot.signingSha256, context.packageName) {
        DefaultLinkHelper.buildAssetLinksJson(context.packageName, snapshot.signingSha256)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.6.dp, colors.divider, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Android Varsayılan Bağlantı Yönetimi",
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Android işletim sistemi, kullanıcı onayı olmadan varsayılan bağlantı uygulamasını değiştirmeye izin vermez. Desteklenen bağlantıları (wupp:// ve bildirilen App Links alan adları) yönetmek için aşağıdaki sistem ayarları ekranını kullanabilirsiniz.",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Button(
                        onClick = { DefaultLinkHelper.openDefaultLinkSettings(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentGreen,
                            contentColor = colors.accentGreen.contrastingContentColor()
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_default_link_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Varsayılan Bağlantı Ayarlarını Aç", fontWeight = FontWeight.SemiBold)
                    }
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
                    Text(
                        text = "Digital Asset Links & Alan Adı Doğrulama Durumu",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (snapshot.isLinkHandlingAllowed) {
                            "Sistem bağlantı işleme izni: Etkin"
                        } else {
                            "Sistem bağlantı işleme izni: Kullanıcı tarafından devre dışı bırakılmış"
                        },
                        color = if (snapshot.isLinkHandlingAllowed) colors.accentGreen else colors.antiDeleteRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    snapshot.items.forEach { domainItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.appSurface)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (domainItem.isVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = if (domainItem.isVerified) colors.accentGreen else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = domainItem.domain,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = domainItem.stateLabel,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Text(
                        text = "Özel URL Şeması: wupp://about · wupp://legal · wupp://links · wupp://chat/<numara>",
                        color = colors.textSecondary,
                        fontSize = 12.sp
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Digital Asset Links (assetlinks.json)",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Alan adının /.well-known/assetlinks.json konumunda yayımlanması için aktif imza SHA-256 özeti:",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.appSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = assetLinksJson,
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { ExternalLinkCoordinator.copyLink(context, assetLinksJson) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.accentGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("assetlinks.json Kopyala", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun OpenSourceLicensesView() {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) LegalContentRepository.openSourceComponents
        else LegalContentRepository.openSourceComponents.filter {
            it.name.lowercase().contains(q) ||
                it.licenseType.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text("Bileşen veya lisans ara (MIT, Apache, Rust...)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oss_search_input")
            )
        }

        items(filtered, key = { "${it.name}_${it.version}" }) { comp ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, colors.divider, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = comp.name,
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.pillActiveBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = comp.licenseType,
                                color = colors.pillActiveText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = "Sürüm: ${comp.version} · ${comp.category}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = comp.copyrightNotice,
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { ExternalLinkCoordinator.openUrl(context, comp.sourceUrl) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = comp.sourceUrl,
                            color = colors.accentGreen,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Kaynak bağlantısını aç",
                            tint = colors.accentGreen,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiabilityAndComplianceView() {
    val colors = LocalWaColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LegalContentRepository.liabilityNoticeSections.forEach { sec ->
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
            Text(
                text = "MAĞAZA VE MEVZUAT DENETİM DURUMU",
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp)
            )
        }

        items(LegalContentRepository.complianceAuditItems) { audit ->
            val isCompliant = audit.statusLabel.startsWith("Uyumlu")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.elevatedBar,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, colors.divider, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCompliant) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isCompliant) colors.accentGreen else colors.antiDeleteRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = audit.framework,
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = audit.statusLabel,
                        color = if (isCompliant) colors.accentGreen else colors.antiDeleteRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = audit.summary,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        item {
            val fullText = buildString {
                LegalContentRepository.liabilityNoticeSections.forEach {
                    appendLine(it.title)
                    appendLine(it.body)
                    appendLine()
                }
            }
            OutlinedButton(
                onClick = { ExternalLinkCoordinator.copyLink(context, fullText) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.accentGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yasal Bildirimleri Kopyala", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
