package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.AppLanguage
import com.example.data.UserSettings
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.MahnegarThemeTokens
import com.example.ui.theme.MahnegarThemes

@Composable
fun BackgroundPickerScreen(
    settings: UserSettings,
    onSelectTheme: (MahnegarThemeTokens) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val isRtl = lang == AppLanguage.PERSIAN

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = if (isRtl) "انتخاب پس‌زمینه" else "Background Theme",
                    subtitle = if (isRtl) {
                        "فعلی: ${theme.nameFa}"
                    } else {
                        "Active: ${theme.nameEn}"
                    },
                    onBack = onBack,
                    backContentDescription = if (isRtl) "بازگشت" else "Back"
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("background_picker_grid")
                ) {
                    items(MahnegarThemes.all, key = { it.id }) { item ->
                        ThemePreviewCard(
                            item = item,
                            isSelected = item.id == settings.selectedThemeId,
                            isRtl = isRtl,
                            onClick = { onSelectTheme(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    item: MahnegarThemeTokens,
    isSelected: Boolean,
    isRtl: Boolean,
    onClick: () -> Unit
) {
    val activeTheme = LocalMahnegarTheme.current
    val thumbBitmap = rememberLazyThemeThumb(item.id)
    val ringColor = if (isSelected) item.goldHighlight else activeTheme.panelBorder

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = if (isSelected) 10.dp else 4.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = activeTheme.shadowColor
            )
            .clip(RoundedCornerShape(20.dp))
            .background(item.backdropColor)
            .border(
                width = if (isSelected) 2.6.dp else 1.2.dp,
                color = ringColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("theme_card_${item.id}")
    ) {
        if (thumbBitmap != null) {
            Image(
                bitmap = thumbBitmap,
                contentDescription = if (isRtl) item.nameFa else item.nameEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom readable scrim + theme name
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.62f),
                            Color.Black.copy(alpha = 0.84f)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (isRtl) item.nameFa else item.nameEn,
                fontFamily = EstedadFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(item.accent)
                    .border(1.5.dp, Color.White, CircleShape)
                    .testTag("theme_selected_badge_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = if (isRtl) "فعال" else "Active",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
