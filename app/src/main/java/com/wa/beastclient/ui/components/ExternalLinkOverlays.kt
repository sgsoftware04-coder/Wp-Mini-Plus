package com.wa.beastclient.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.wa.beastclient.core.links.ExternalLinkCoordinator
import com.wa.beastclient.core.links.ExternalLinkPreferences
import com.wa.beastclient.core.links.LinkValidator
import com.wa.beastclient.data.db.LinkMetadataEntity
import com.wa.beastclient.data.links.LinkMetadataFetcher
import com.wa.beastclient.data.links.LinkMetadataRepository
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.launch

@Composable
fun ExternalLinkOverlayHost() {
    val overlayState by ExternalLinkCoordinator.overlayState.collectAsState()
    val context = LocalContext.current

    overlayState.inAppViewerUrl?.let { url ->
        InAppLinkViewerDialog(
            initialUrl = url,
            onOpenExternal = { currentUrl ->
                ExternalLinkCoordinator.dismissInAppViewer()
                ExternalLinkCoordinator.openInExternalBrowser(
                    context = context,
                    normalizedUrl = currentUrl,
                    browserPackage = ExternalLinkPreferences.state.value.preferredBrowserPackage
                )
            },
            onCopy = { currentUrl -> ExternalLinkCoordinator.copyLink(context, currentUrl) },
            onShare = { currentUrl -> ExternalLinkCoordinator.shareLink(context, currentUrl) },
            onDismiss = { ExternalLinkCoordinator.dismissInAppViewer() }
        )
    }

    overlayState.chooserUrl?.let { url ->
        LinkActionChooserSheet(
            url = url,
            onDismiss = { ExternalLinkCoordinator.dismissChooser() }
        )
    }

    overlayState.invalidLinkReason?.let { reason ->
        val colors = LocalWaColors.current
        AlertDialog(
            onDismissRequest = { ExternalLinkCoordinator.dismissInvalidDialog() },
            containerColor = colors.elevatedBar,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Geçersiz bağlantı uyarısı",
                    tint = colors.antiDeleteRed
                )
            },
            title = {
                Text(
                    text = "Geçersiz veya Güvenli Olmayan Bağlantı",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = reason,
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { ExternalLinkCoordinator.dismissInvalidDialog() },
                    modifier = Modifier.testTag("invalid_link_ok_button")
                ) {
                    Text("Tamam", color = colors.accentGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
fun SiteFaviconBadge(
    faviconUrl: String?,
    isHttps: Boolean,
    size: Dp = 28.dp
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val cleanUrl = faviconUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accentGreen.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (cleanUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Site simgesi",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.72f)
                    .clip(CircleShape),
                error = {
                    Icon(
                        imageVector = if (isHttps) Icons.Rounded.Public else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isHttps) colors.accentGreen else colors.antiDeleteRed,
                        modifier = Modifier.size(size * 0.56f)
                    )
                },
                loading = {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(size * 0.56f)
                    )
                }
            )
        } else {
            Icon(
                imageVector = if (isHttps) Icons.Rounded.Public else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isHttps) colors.accentGreen else colors.antiDeleteRed,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppLinkViewerDialog(
    initialUrl: String,
    onOpenExternal: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val metadataRepo = remember(context) { LinkMetadataRepository(context.applicationContext) }
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var pageTitle by remember(initialUrl) { mutableStateOf("") }
    var cachedFaviconUrl by remember(initialUrl) {
        mutableStateOf(LinkMetadataFetcher.defaultFaviconUrl(initialUrl))
    }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(currentUrl) {
        val cached = runCatching { metadataRepo.getByUrl(currentUrl) }.getOrNull()
        if (cached != null) {
            if (cached.title.isNotBlank() && pageTitle.isBlank()) {
                pageTitle = cached.title
            }
            if (cached.faviconUrl.isNotBlank()) {
                cachedFaviconUrl = cached.faviconUrl
            }
        } else {
            cachedFaviconUrl = LinkMetadataFetcher.defaultFaviconUrl(currentUrl)
        }
    }

    val parsedUri = remember(currentUrl) { runCatching { Uri.parse(currentUrl) }.getOrNull() }
    val isHttps = parsedUri?.scheme.equals("https", ignoreCase = true)
    val hostDisplay = parsedUri?.host ?: currentUrl

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.appSurface)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = colors.elevatedBar,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("inapp_browser_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Uygulama içi tarayıcıyı kapat",
                                tint = colors.textPrimary
                            )
                        }
                        SiteFaviconBadge(
                            faviconUrl = cachedFaviconUrl,
                            isHttps = isHttps,
                            size = 30.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pageTitle.ifBlank { hostDisplay },
                                color = colors.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.WarningAmber,
                                    contentDescription = if (isHttps) "HTTPS Güvenli" else "HTTP Bağlantısı",
                                    tint = if (isHttps) colors.accentGreen else colors.antiDeleteRed,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = hostDisplay,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Yenile",
                                tint = colors.textPrimary
                            )
                        }
                        IconButton(
                            onClick = { onCopy(currentUrl) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Bağlantıyı kopyala",
                                tint = colors.textPrimary
                            )
                        }
                        IconButton(
                            onClick = { onShare(currentUrl) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Bağlantıyı paylaş",
                                tint = colors.textPrimary
                            )
                        }
                        IconButton(
                            onClick = { onOpenExternal(currentUrl) },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("inapp_browser_open_external_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Harici tarayıcıda aç",
                                tint = colors.accentGreen
                            )
                        }
                    }
                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            color = colors.accentGreen,
                            trackColor = colors.divider,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        )
                    } else {
                        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    }
                }
            }

            AndroidView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.setSupportMultipleWindows(false)
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) {
                                    pageTitle = title
                                    val urlSnapshot = currentUrl
                                    scope.launch {
                                        runCatching {
                                            metadataRepo.updateLiveMetadata(
                                                normalizedUrl = urlSnapshot,
                                                title = title
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrBlank() && LinkValidator.isSafeHttpOrHttps(url)) {
                                    currentUrl = url
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val nextUrl = request?.url?.toString().orEmpty()
                                return !LinkValidator.isSafeHttpOrHttps(nextUrl)
                            }
                        }
                        loadUrl(initialUrl)
                        webViewRef = this
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkActionChooserSheet(
    url: String,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val installedBrowsers = remember(context) {
        ExternalLinkPreferences.queryInstalledBrowsers(context)
    }
    val metadataRepo = remember(context) { LinkMetadataRepository(context.applicationContext) }
    var cachedMeta by remember(url) { mutableStateOf<LinkMetadataEntity?>(null) }
    LaunchedEffect(url) {
        cachedMeta = runCatching { metadataRepo.getByUrl(url) }.getOrNull()
    }
    val isHttps = url.startsWith("https://", ignoreCase = true)
    val displayFavicon = cachedMeta?.faviconUrl?.takeIf { it.isNotBlank() }
        ?: LinkMetadataFetcher.defaultFaviconUrl(url)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.elevatedBar,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SiteFaviconBadge(
                    faviconUrl = displayFavicon,
                    isHttps = isHttps,
                    size = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cachedMeta?.title?.takeIf { it.isNotBlank() }
                            ?: if (isHttps) "Bağlantıyı Aç" else "Şifrelenmemiş HTTP Bağlantısı",
                        color = colors.textPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = url,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    ChooserRowItem(
                        icon = Icons.Rounded.Public,
                        title = "Uygulama İçinde Aç",
                        subtitle = "Güvenli WebView görüntüleyicide önizle",
                        testTag = "link_chooser_in_app",
                        onClick = {
                            onDismiss()
                            ExternalLinkCoordinator.openInAppViewer(url, context)
                        }
                    )
                }
                item {
                    ChooserRowItem(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = "Sistem Varsayılan Tarayıcısı",
                        subtitle = "Android'in varsayılan tarayıcısını kullan",
                        testTag = "link_chooser_system_default",
                        onClick = {
                            onDismiss()
                            ExternalLinkCoordinator.openInExternalBrowser(context, url, null)
                        }
                    )
                }
                items(installedBrowsers, key = { it.packageName }) { browser ->
                    ChooserRowItem(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = browser.displayName,
                        subtitle = browser.packageName,
                        testTag = "link_chooser_browser_${browser.packageName}",
                        onClick = {
                            onDismiss()
                            ExternalLinkCoordinator.openInExternalBrowser(
                                context = context,
                                normalizedUrl = url,
                                browserPackage = browser.packageName
                            )
                        }
                    )
                }
                item {
                    HorizontalDivider(
                        color = colors.divider,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pillInactiveBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    ExternalLinkCoordinator.copyLink(context, url)
                                    onDismiss()
                                }
                                .testTag("link_chooser_copy")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Bağlantıyı kopyala",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kopyala", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pillActiveBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    ExternalLinkCoordinator.shareLink(context, url)
                                    onDismiss()
                                }
                                .testTag("link_chooser_share")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Bağlantıyı paylaş",
                                    tint = colors.pillActiveText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paylaş", color = colors.pillActiveText, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ChooserRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.appSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.accentGreen.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
