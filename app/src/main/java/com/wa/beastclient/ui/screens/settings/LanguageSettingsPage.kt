package com.wa.beastclient.ui.screens.settings

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.components.findFragmentActivity
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocaleHelper
import java.util.Locale

@Composable
fun DilSubPage(
    bottomPadding: Dp,
    viewModel: MainViewModel,
    currentLanguage: String,
    onBack: () -> Unit
) {
    DilSubPage(
        bottomPadding = bottomPadding,
        currentLanguage = currentLanguage,
        onSelectLanguage = { code -> viewModel.setAppLanguage(code) },
        onBack = onBack
    )
}

@Composable
fun DilSubPage(
    bottomPadding: Dp,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) LocaleHelper.SUPPORTED_LANGUAGES
        else LocaleHelper.SUPPORTED_LANGUAGES.filter { lang ->
            lang.code.lowercase(Locale.ROOT).contains(q) ||
                lang.nativeName.lowercase(Locale.ROOT).contains(q) ||
                lang.turkishName.lowercase(Locale.ROOT).contains(q)
        }
    }

    WpSettingsSubPageScaffold(
        title = "Dil ve Yerelleştirme",
        subtitle = "${LocaleHelper.SUPPORTED_LANGUAGES.size} desteklenen dil · Türkçe merkezde",
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.elevatedBar,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, colors.divider, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.brightGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Dil ara (Türkçe, English, Deutsch...)", color = colors.textSecondary, fontSize = 13.5.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(colors.brightGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        WpLuxurySectionCard(title = "Sistem ve Varsayılan") {
            LanguagePageRow(
                code = LocaleHelper.LANG_SYSTEM,
                primary = stringResource(R.string.language_system),
                secondary = "Cihazın sistem dilini otomatik takip et",
                selected = currentLanguage == LocaleHelper.LANG_SYSTEM,
                isCenterHighlight = false,
                onClick = {
                    val changed = currentLanguage != LocaleHelper.LANG_SYSTEM
                    onSelectLanguage(LocaleHelper.LANG_SYSTEM)
                    Toast.makeText(context, "Dil sistem ayarına alındı", Toast.LENGTH_SHORT).show()
                    if (changed) context.findFragmentActivity()?.recreate()
                }
            )
        }

        WpLuxurySectionCard(title = "Desteklenen Diller (${filteredLanguages.size} · TR Ortada)") {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredLanguages.forEach { lang ->
                    val selected = currentLanguage == lang.code
                    LanguagePageRow(
                        code = lang.code,
                        primary = lang.nativeName,
                        secondary = if (lang.code == LocaleHelper.LANG_TR) {
                            "Merkez Dil · Varsayılan Türkçe"
                        } else {
                            lang.turkishName
                        },
                        selected = selected,
                        isCenterHighlight = lang.code == LocaleHelper.LANG_TR,
                        onClick = {
                            val changed = currentLanguage != lang.code
                            onSelectLanguage(lang.code)
                            Toast.makeText(context, "${lang.nativeName} seçildi", Toast.LENGTH_SHORT).show()
                            if (changed) context.findFragmentActivity()?.recreate()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePageRow(
    code: String,
    primary: String,
    secondary: String,
    selected: Boolean,
    isCenterHighlight: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    selected -> colors.brightGreen.copy(alpha = 0.16f)
                    isCenterHighlight -> colors.brightGreen.copy(alpha = 0.08f)
                    else -> colors.appSurface
                }
            )
            .border(
                width = if (selected || isCenterHighlight) 1.dp else 0.7.dp,
                color = when {
                    selected -> colors.brightGreen
                    isCenterHighlight -> colors.brightGreen.copy(alpha = 0.45f)
                    else -> colors.divider
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("lang_page_option_$code"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.elevatedBar)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (code == LocaleHelper.LANG_SYSTEM) "SYS" else code.uppercase(Locale.ROOT),
                color = colors.brightGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primary,
                color = if (selected) colors.brightGreen else colors.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = if (selected || isCenterHighlight) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondary,
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = colors.brightGreen, modifier = Modifier.size(18.dp))
        } else if (isCenterHighlight) {
            Icon(Icons.Rounded.Translate, contentDescription = "Merkez Dil", tint = colors.brightGreen.copy(alpha = 0.7f), modifier = Modifier.size(17.dp))
        }
    }
}
