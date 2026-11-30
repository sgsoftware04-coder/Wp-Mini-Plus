package com.wa.beastclient.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.core.links.ExternalLinkCoordinator
import com.wa.beastclient.domain.legal.LegalContentRepository
import com.wa.beastclient.domain.legal.LegalParagraphSection
import com.wa.beastclient.ui.screens.legal.AppInfoDetailView
import com.wa.beastclient.ui.screens.legal.ContactInfoDetailView
import com.wa.beastclient.ui.screens.legal.DefaultLinkSettingsView
import com.wa.beastclient.ui.screens.legal.DeveloperProfileDetailView
import com.wa.beastclient.ui.screens.legal.ExternalLinkPreferencesView
import com.wa.beastclient.ui.screens.legal.LegalDirectoryMenuView
import com.wa.beastclient.ui.screens.legal.LegalMenuSection
import com.wa.beastclient.ui.screens.legal.LegalParagraphListView
import com.wa.beastclient.ui.screens.legal.LiabilityAndComplianceView
import com.wa.beastclient.ui.screens.legal.OpenSourceLicensesView
import com.wa.beastclient.ui.theme.LocalWaColors

@Composable
fun AboutScreen(
    initialSectionKey: String? = null,
    onBack: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    var activeSectionKey by rememberSaveable(initialSectionKey) {
        mutableStateOf(LegalMenuSection.fromKey(initialSectionKey)?.key)
    }
    val activeSection = LegalMenuSection.fromKey(activeSectionKey)

    BackHandler {
        if (activeSection != null) {
            activeSectionKey = null
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("about_screen_root")
    ) {
        Surface(
            color = colors.elevatedBar,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (activeSection != null) activeSectionKey = null else onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("about_legal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri",
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activeSection?.title ?: "Hakkında ve Yasal Bilgiler",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
            ) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 6 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "about_legal_section_nav"
                ) { section ->
                    when (section) {
                        null -> LegalDirectoryMenuView(
                            onSelectSection = { chosen -> activeSectionKey = chosen.key }
                        )
                        LegalMenuSection.DEVELOPER_PROFILE -> DeveloperProfileDetailView(
                            onOpenContact = { activeSectionKey = LegalMenuSection.CONTACT_INFO.key },
                            onOpenWebsite = {
                                ExternalLinkCoordinator.openUrl(
                                    context = context,
                                    rawUrl = LegalContentRepository.contactInfo.websiteUrl
                                )
                            }
                        )
                        LegalMenuSection.CONTACT_INFO -> ContactInfoDetailView()
                        LegalMenuSection.APP_INFO -> AppInfoDetailView()
                        LegalMenuSection.EXTERNAL_LINK_PREFS -> ExternalLinkPreferencesView()
                        LegalMenuSection.DEFAULT_LINK_SETTINGS -> DefaultLinkSettingsView()
                        LegalMenuSection.TERMS_OF_USE -> LegalParagraphListView(
                            introTitle = "WP Mini Plus Kullanım Koşulları",
                            introBody = "WP Mini Plus uygulamasını kullanarak aşağıdaki şartları kabul etmiş sayılırsınız.",
                            sections = LegalContentRepository.termsOfUseClauses,
                            fullCopyText = LegalContentRepository.termsOfUseClauses.joinToString("\n\n") {
                                "${it.title}\n${it.body}"
                            }
                        )
                        LegalMenuSection.PRIVACY_POLICY -> LegalParagraphListView(
                            introTitle = "WP Mini Plus Gizlilik Politikası",
                            introBody = "Bu gizlilik politikası uygulamanın gerçek çalışma biçimine göre hazırlanmıştır; yapılmayan hiçbir veri işleme faaliyeti varmış gibi gösterilmez.",
                            sections = LegalContentRepository.privacyPolicySections,
                            fullCopyText = LegalContentRepository.privacyPolicySections.joinToString("\n\n") {
                                "${it.title}\n${it.body}"
                            }
                        )
                        LegalMenuSection.COPYRIGHT_IP -> LegalParagraphListView(
                            sections = listOf(
                                LegalParagraphSection(
                                    title = "Telif Hakkı ve Fikrî Mülkiyet Politikası",
                                    body = LegalContentRepository.copyrightPolicyText
                                )
                            ),
                            fullCopyText = LegalContentRepository.copyrightPolicyText
                        )
                        LegalMenuSection.OPEN_SOURCE_LICENSES -> OpenSourceLicensesView()
                        LegalMenuSection.THIRD_PARTY_SERVICES -> LegalParagraphListView(
                            sections = LegalContentRepository.thirdPartyServicesSections,
                            fullCopyText = LegalContentRepository.thirdPartyServicesSections.joinToString("\n\n") {
                                "${it.title}\n${it.body}"
                            }
                        )
                        LegalMenuSection.LIABILITY_NOTICES -> LiabilityAndComplianceView()
                    }
                }
            }
        }
    }
}
