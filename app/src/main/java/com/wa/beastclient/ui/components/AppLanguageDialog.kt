package com.wa.beastclient.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocaleHelper
import java.util.Locale

@Composable
fun AppLanguageDialog(
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    var searchQuery by remember { mutableStateOf("") }
    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            LocaleHelper.SUPPORTED_LANGUAGES
        } else {
            LocaleHelper.SUPPORTED_LANGUAGES.filter { lang ->
                lang.code.lowercase(Locale.ROOT).contains(q) ||
                    lang.nativeName.lowercase(Locale.ROOT).contains(q) ||
                    lang.turkishName.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        val selectedIndex = LocaleHelper.SUPPORTED_LANGUAGES.indexOfFirst { it.code == currentLanguage }
        val trIndex = LocaleHelper.SUPPORTED_LANGUAGES.indexOfFirst { it.code == LocaleHelper.LANG_TR }
        val focusIndex = when {
            selectedIndex >= 0 -> selectedIndex
            trIndex >= 0 -> trIndex
            else -> 0
        }
        listState.scrollToItem((focusIndex - 2).coerceAtLeast(0))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.language_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "${LocaleHelper.SUPPORTED_LANGUAGES.size} dil · Türkçe ortada",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageOptionRow(
                    code = LocaleHelper.LANG_SYSTEM,
                    primaryLabel = stringResource(R.string.language_system),
                    secondaryLabel = "Android cihaz dili",
                    selected = currentLanguage == LocaleHelper.LANG_SYSTEM,
                    onClick = {
                        onSelectLanguage(LocaleHelper.LANG_SYSTEM)
                        onDismiss()
                    }
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Dil ara",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    placeholder = { Text("Dil ara…", fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_search_input")
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .testTag("language_options_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredLanguages, key = { it.code }) { lang ->
                        val selected = currentLanguage == lang.code
                        LanguageOptionRow(
                            code = lang.code,
                            primaryLabel = lang.nativeName,
                            secondaryLabel = if (lang.nativeName == lang.turkishName) {
                                "Varsayılan Merkez Dil"
                            } else {
                                lang.turkishName
                            },
                            selected = selected,
                            isCenterHighlight = lang.code == LocaleHelper.LANG_TR,
                            onClick = {
                                onSelectLanguage(lang.code)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun LanguageOptionRow(
    code: String,
    primaryLabel: String,
    secondaryLabel: String,
    selected: Boolean,
    isCenterHighlight: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selected -> colors.accentGreen.copy(alpha = 0.16f)
                    isCenterHighlight -> colors.pillActiveBg.copy(alpha = 0.45f)
                    else -> colors.pillInactiveBg
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    selected -> colors.accentGreen
                    isCenterHighlight -> colors.accentGreen.copy(alpha = 0.45f)
                    else -> colors.divider
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("language_option_$code"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.appSurface)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (code == LocaleHelper.LANG_SYSTEM) "SYS" else code.uppercase(Locale.ROOT),
                    color = colors.accentGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = primaryLabel,
                    color = if (selected) colors.accentGreen else colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = if (selected || isCenterHighlight) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = secondaryLabel,
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.accentGreen,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
