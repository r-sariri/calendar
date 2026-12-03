package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.i18n.AppStrings
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor

/**
 * Full-screen, 2-step first-launch onboarding shown only once on fresh install:
 * Step 1 -> Language (فارسی / العربية / English) with instant live preview
 * Step 2 -> Primary Calendar Type (Jalali / Hijri / Gregorian) with live today preview
 */
@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    initialCalendarType: CalendarType,
    todayJdn: Int,
    reduceMotion: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onComplete: (AppLanguage, CalendarType) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    var step by remember { mutableIntStateOf(1) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    var selectedCal by remember { mutableStateOf(initialCalendarType) }

    val strings = remember(selectedLang) { AppStrings.forLanguage(selectedLang) }
    val dir = if (selectedLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    BackHandler(enabled = step == 2) {
        step = 1
    }

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        ThemedScreenBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("onboarding_screen"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header: logo + app title + step indicator
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mahnegar_logo),
                            contentDescription = AppConstants.appNameFull(selectedLang),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = AppConstants.appNameFull(selectedLang),
                            style = TextStyle(
                                fontFamily = displayFontFamilyFor(selectedLang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                color = theme.backdropTextColor()
                            ),
                            textAlign = TextAlign.Center
                        )

                        // Step badge & progress dots
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.cardBg)
                                .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (step == 1) theme.accent else theme.accent.copy(alpha = 0.35f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (step == 2) theme.accent else theme.accent.copy(alpha = 0.35f))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = CalendarMath.formatNumber(strings.stepOf(step, 2), selectedLang),
                                style = TextStyle(
                                    fontFamily = fontFamilyFor(selectedLang),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = theme.textPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step Body Card
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                            }
                        },
                        label = "onboarding_step"
                    ) { currentStep ->
                        ThemedCard(showAccentDivider = false) {
                            if (currentStep == 1) {
                                Text(
                                    text = strings.onboardingStep1Title,
                                    style = TextStyle(
                                        fontFamily = displayFontFamilyFor(selectedLang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = theme.textPrimary
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.onboardingStep1Subtitle,
                                    style = TextStyle(
                                        fontFamily = fontFamilyFor(selectedLang),
                                        fontSize = 13.5.sp,
                                        color = theme.textMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OnboardingOptionCard(
                                        title = "فارسی",
                                        subtitle = "Persian • راست‌به‌چپ",
                                        icon = Icons.Outlined.Translate,
                                        titleFont = EstedadFontFamily,
                                        subtitleFont = fontFamilyFor(AppLanguage.PERSIAN),
                                        selected = selectedLang == AppLanguage.PERSIAN,
                                        tag = "onboarding_lang_fa",
                                        onClick = {
                                            selectedLang = AppLanguage.PERSIAN
                                            onSelectLanguage(AppLanguage.PERSIAN)
                                        }
                                    )
                                    OnboardingOptionCard(
                                        title = "العربية",
                                        subtitle = "Arabic • من اليمين لليسار",
                                        icon = Icons.Outlined.Language,
                                        titleFont = CairoFontFamily,
                                        subtitleFont = CairoFontFamily,
                                        selected = selectedLang == AppLanguage.ARABIC,
                                        tag = "onboarding_lang_ar",
                                        onClick = {
                                            selectedLang = AppLanguage.ARABIC
                                            onSelectLanguage(AppLanguage.ARABIC)
                                        }
                                    )
                                    OnboardingOptionCard(
                                        title = "English",
                                        subtitle = "Left-to-Right • 0-9",
                                        icon = Icons.Outlined.Public,
                                        titleFont = PlusJakartaSansFontFamily,
                                        subtitleFont = PlusJakartaSansFontFamily,
                                        selected = selectedLang == AppLanguage.ENGLISH,
                                        tag = "onboarding_lang_en",
                                        onClick = {
                                            selectedLang = AppLanguage.ENGLISH
                                            onSelectLanguage(AppLanguage.ENGLISH)
                                        }
                                    )
                                }
                            } else {
                                Text(
                                    text = strings.onboardingStep2Title,
                                    style = TextStyle(
                                        fontFamily = displayFontFamilyFor(selectedLang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = theme.textPrimary
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.onboardingStep2Subtitle,
                                    style = TextStyle(
                                        fontFamily = fontFamilyFor(selectedLang),
                                        fontSize = 13.5.sp,
                                        color = theme.textMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OnboardingOptionCard(
                                        title = CalendarSystem.fullCalendarTitle(CalendarType.JALALI, selectedLang),
                                        subtitle = strings.onboardingCalendarDescJalali,
                                        preview = strings.onboardingTodayPreviewPrefix +
                                            CalendarSystem.formatFullDate(CalendarType.JALALI, todayJdn, selectedLang),
                                        icon = Icons.Outlined.WbSunny,
                                        titleFont = displayFontFamilyFor(selectedLang),
                                        subtitleFont = fontFamilyFor(selectedLang),
                                        selected = selectedCal == CalendarType.JALALI,
                                        tag = "onboarding_cal_jalali",
                                        onClick = { selectedCal = CalendarType.JALALI }
                                    )
                                    OnboardingOptionCard(
                                        title = CalendarSystem.fullCalendarTitle(CalendarType.HIJRI, selectedLang),
                                        subtitle = strings.onboardingCalendarDescHijri,
                                        preview = strings.onboardingTodayPreviewPrefix +
                                            CalendarSystem.formatFullDate(CalendarType.HIJRI, todayJdn, selectedLang),
                                        icon = Icons.Outlined.Brightness3,
                                        titleFont = displayFontFamilyFor(selectedLang),
                                        subtitleFont = fontFamilyFor(selectedLang),
                                        selected = selectedCal == CalendarType.HIJRI,
                                        tag = "onboarding_cal_hijri",
                                        onClick = { selectedCal = CalendarType.HIJRI }
                                    )
                                    OnboardingOptionCard(
                                        title = CalendarSystem.fullCalendarTitle(CalendarType.GREGORIAN, selectedLang),
                                        subtitle = strings.onboardingCalendarDescGregorian,
                                        preview = strings.onboardingTodayPreviewPrefix +
                                            CalendarSystem.formatFullDate(CalendarType.GREGORIAN, todayJdn, selectedLang),
                                        icon = Icons.Outlined.CalendarMonth,
                                        titleFont = displayFontFamilyFor(selectedLang),
                                        subtitleFont = fontFamilyFor(selectedLang),
                                        selected = selectedCal == CalendarType.GREGORIAN,
                                        tag = "onboarding_cal_gregorian",
                                        onClick = { selectedCal = CalendarType.GREGORIAN }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.onboardingHintLater,
                                    style = TextStyle(
                                        fontFamily = fontFamilyFor(selectedLang),
                                        fontSize = 12.sp,
                                        color = theme.textMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom Action Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step == 2) {
                            RoyalPillButton(
                                text = strings.backBtn,
                                selected = false,
                                onClick = { step = 1 },
                                modifier = Modifier.weight(0.9f),
                                testTag = "onboarding_back_btn"
                            )
                        }
                        RoyalPillButton(
                            text = strings.continueBtn,
                            selected = true,
                            onClick = {
                                if (step == 1) {
                                    step = 2
                                } else {
                                    onComplete(selectedLang, selectedCal)
                                }
                            },
                            modifier = Modifier.weight(1.3f),
                            testTag = "onboarding_continue_btn"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    titleFont: androidx.compose.ui.text.font.FontFamily,
    subtitleFont: androidx.compose.ui.text.font.FontFamily,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    preview: String? = null
) {
    val theme = LocalMahnegarTheme.current
    val bg = if (selected) {
        Brush.horizontalGradient(listOf(theme.selectedHighlight, theme.cardBg))
    } else {
        Brush.horizontalGradient(listOf(theme.surfaceSoft, theme.cardBg))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .shadow(if (selected) 5.dp else 1.dp, RoundedCornerShape(18.dp), ambientColor = theme.shadowColor)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) theme.accent else theme.panelBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (selected) theme.buttonBg else theme.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) theme.buttonText else theme.accent,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = titleFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = theme.textPrimary
                )
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = subtitleFont,
                    fontSize = 12.5.sp,
                    color = theme.textMuted
                )
            )
            if (preview != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = preview,
                    style = TextStyle(
                        fontFamily = subtitleFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = theme.accent
                    )
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(theme.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = theme.buttonText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
