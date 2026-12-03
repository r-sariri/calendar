package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor

enum class MainTab(val testTag: String) {
    TODAY("nav_today"),
    PRAYER_WEATHER("nav_prayer_weather"),
    TOOLS("nav_tools"),
    NOTES("nav_notes"),
    SETTINGS("nav_settings")
}

@Composable
fun MahnegarBottomBar(
    activeTab: MainTab,
    language: AppLanguage,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val strings = AppStrings.forLanguage(language)
    val bodyFont = fontFamilyFor(language)

    val items: List<Triple<MainTab, ImageVector, String>> = listOf(
        Triple(MainTab.TODAY, Icons.Outlined.Today, strings.navToday),
        Triple(MainTab.PRAYER_WEATHER, Icons.Outlined.WbSunny, strings.navPrayerWeather),
        Triple(MainTab.TOOLS, Icons.Outlined.Widgets, strings.navTools),
        Triple(MainTab.NOTES, Icons.Outlined.EditNote, strings.navNotes),
        Triple(MainTab.SETTINGS, Icons.Outlined.Settings, strings.navSettings)
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = theme.panelBorder
            )
            NavigationBar(
                containerColor = theme.cardBg,
                contentColor = theme.textPrimary,
                tonalElevation = 4.dp,
                windowInsets = WindowInsets.navigationBars,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mahnegar_bottom_nav")
            ) {
                items.forEach { (tab, icon, label) ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        alwaysShowLabel = true,
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = theme.accent,
                            selectedTextColor = theme.accent,
                            indicatorColor = theme.accentSoft,
                            unselectedIconColor = theme.textMuted,
                            unselectedTextColor = theme.textMuted
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    }
}

@Composable
fun MahnegarSplashOverlay(language: AppLanguage) {
    val fullName = AppConstants.appNameFull(language)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2F6FE0),
                        Color(0xFF5C8DFF)
                    )
                )
            )
            .testTag("mahnegar_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.mahnegar_logo),
                contentDescription = fullName,
                modifier = Modifier.size(112.dp)
            )
            Text(
                text = fullName,
                fontFamily = displayFontFamilyFor(language),
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
                color = Color.White
            )
        }
    }
}

@Composable
fun UnsavedNoteConfirmDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val strings = AppStrings.forLanguage(language)
    val stayLabel = when (language) {
        AppLanguage.PERSIAN -> "ماندن در این روز"
        AppLanguage.ARABIC -> "البقاء في هذا اليوم"
        AppLanguage.ENGLISH -> "Stay"
    }
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            ThemedCard {
                Text(
                    text = strings.unsavedNoteTitle,
                    fontFamily = displayFontFamilyFor(language),
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.unsavedNoteMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.discard,
                            selected = false,
                            onClick = onDiscard,
                            modifier = Modifier.weight(1f),
                            testTag = "unsaved_discard_button"
                        )
                        RoyalPillButton(
                            text = strings.save,
                            selected = true,
                            onClick = onSave,
                            modifier = Modifier.weight(1f),
                            testTag = "unsaved_save_button"
                        )
                    }
                    RoyalPillButton(
                        text = stayLabel,
                        selected = false,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "unsaved_cancel_button"
                    )
                }
            }
        }
    }
}
