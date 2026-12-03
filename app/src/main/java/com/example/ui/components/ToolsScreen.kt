package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.CalendarSystem
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor

private data class ToolTileItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun ToolsScreen(
    settings: UserSettings,
    selectedJdn: Int,
    bottomBarPadding: Dp,
    onOpenConverter: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenCompass: () -> Unit,
    onOpenOccasions: () -> Unit,
    onOpenCardMaker: () -> Unit,
    onShareTodayImage: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)
    val selectedCompactDate = remember(settings.calendarType, selectedJdn, lang) {
        CalendarSystem.formatCompactDate(settings.calendarType, selectedJdn, lang)
    }

    val tiles = listOf(
        ToolTileItem(
            title = strings.toolDateConverter,
            subtitle = strings.converterSubtitle,
            icon = Icons.Outlined.SwapHoriz,
            testTag = "tool_card_converter",
            onClick = onOpenConverter
        ),
        ToolTileItem(
            title = strings.qiblaTitle,
            subtitle = strings.qiblaBearingLabel,
            icon = Icons.Outlined.Explore,
            testTag = "tool_card_qibla",
            onClick = onOpenQibla
        ),
        ToolTileItem(
            title = strings.compassTitle,
            subtitle = strings.compassMagneticHeadingLabel,
            icon = Icons.Outlined.MyLocation,
            testTag = "tool_card_compass",
            onClick = onOpenCompass
        ),
        ToolTileItem(
            title = strings.toolOccasions,
            subtitle = strings.occasionsTitle,
            icon = Icons.Outlined.EventAvailable,
            testTag = "tool_card_occasions",
            onClick = onOpenOccasions
        ),
        ToolTileItem(
            title = strings.toolGreetingCard,
            subtitle = strings.greetingCardLabel,
            icon = Icons.Outlined.CardGiftcard,
            testTag = "tool_card_card_maker",
            onClick = onOpenCardMaker
        ),
        ToolTileItem(
            title = strings.shareTodayCard,
            subtitle = selectedCompactDate,
            icon = Icons.Outlined.Share,
            testTag = "tool_card_share_today",
            onClick = onShareTodayImage
        )
    )

    CompositionLocalProvider(LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomBarPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .testTag("tools_screen")
            ) {
                item(span = { GridItemSpan(2) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = strings.navTools,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = theme.backdropTextColor()
                        )
                        Text(
                            text = strings.toolsSectionHint,
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                color = theme.backdropTextColor().copy(alpha = 0.88f)
                            )
                        )
                    }
                }

                items(tiles, key = { it.testTag }) { tile ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 136.dp)
                            .minimumInteractiveComponentSize()
                            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = theme.shadowColor)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(theme.cardBg, theme.surfaceSoft)
                                )
                            )
                            .border(1.3.dp, theme.panelBorder, RoundedCornerShape(20.dp))
                            .clickable(onClick = tile.onClick)
                            .padding(14.dp)
                            .testTag(tile.testTag),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(theme.accentSoft)
                                .border(1.dp, theme.accent.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = theme.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = tile.title,
                                style = TextStyle(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tile.subtitle,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                    color = theme.textMuted
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
