package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.calendar.CalendarMath
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.prayer.QiblaCalculator
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassScreen(
    settings: UserSettings,
    hasSeenGuide: Boolean = false,
    onSetGuideSeen: (Boolean) -> Unit = {},
    onRequestGps: () -> Unit,
    onBack: () -> Unit,
    overrideHeadingState: TrueHeadingState? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)
    val (lat, lon) = settings.activeCoordinates()

    val qiblaBearing = remember(lat, lon) { QiblaCalculator.calculateQiblaBearing(lat, lon) }
    val distanceKm = remember(lat, lon) { QiblaCalculator.distanceToKaabaKm(lat, lon) }
    val cardinal = remember(qiblaBearing, lang) {
        QiblaCalculator.cardinalDirection(qiblaBearing, lang)
    }

    val liveHeadingState = rememberTrueNorthHeading(lat = lat, lon = lon)
    val headingState = overrideHeadingState ?: liveHeadingState
    var showGuide by rememberSaveable(hasSeenGuide) { mutableStateOf(!hasSeenGuide) }
    var dontShowAgain by rememberSaveable(hasSeenGuide) { mutableStateOf(hasSeenGuide) }
    var calibrationDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(headingState.needsCalibration) {
        if (!headingState.needsCalibration) {
            calibrationDismissed = false
        }
    }

    val signedDelta = remember(headingState.smoothedHeadingDeg, qiblaBearing) {
        QiblaCalculator.shortestSignedAngleDelta(headingState.smoothedHeadingDeg, qiblaBearing)
    }
    val isFlat = headingState.isFlat
    val aligned = remember(signedDelta, headingState.hasCompassSensor, headingState.needsCalibration, isFlat) {
        headingState.hasCompassSensor && !headingState.needsCalibration && isFlat && abs(signedDelta) <= 3.0
    }
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(aligned) {
        if (aligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = aligned
    }

    val isDarkCard = theme.cardBg.luminance() < 0.35f
    val alignedGreen = if (isDarkCard) Color(0xFF34D399) else SuccessMint
    val flatWarningAccent = if (isDarkCard) Color(0xFFFB923C) else Color(0xFFC2410C)
    val flatWarningBg = if (isDarkCard) Color(0xFF431407) else Color(0xFFFFEDD5)

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRequestGps()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = strings.qiblaTitle,
                    subtitle = settings.activeLocationLabel(),
                    onBack = onBack,
                    backContentDescription = strings.backBtn,
                    trailing = {
                        IconButton(
                            onClick = { showGuide = !showGuide },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(theme.gearBg)
                                .border(1.4.dp, theme.panelBorder, CircleShape)
                                .testTag("qibla_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = strings.qiblaHelpDesc,
                                tint = theme.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showGuide) {
                        ThemedCard(
                            showAccentDivider = false,
                            modifier = Modifier.testTag("qibla_guide_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.qiblaGuideTitle,
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = theme.accent
                                )

                                QiblaHoldIllustration(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(114.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(theme.surfaceSoft)
                                        .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                                        .testTag("qibla_guide_diagram")
                                )

                                Text(
                                    text = strings.qiblaGuideSteps,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = theme.textPrimary
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { dontShowAgain = !dontShowAgain }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("qibla_guide_dont_show_checkbox"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = dontShowAgain,
                                        onCheckedChange = { dontShowAgain = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = theme.accent,
                                            uncheckedColor = theme.textMuted
                                        )
                                    )
                                    Text(
                                        text = strings.qiblaDontShowAgain,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textPrimary
                                    )
                                }

                                RoyalPillButton(
                                    text = strings.qiblaGotItBtn,
                                    selected = true,
                                    onClick = {
                                        showGuide = false
                                        onSetGuideSeen(dontShowAgain)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "qibla_guide_dismiss"
                                )
                            }
                        }
                    }

                    if (headingState.hasCompassSensor) {
                        ThemedCard(showAccentDivider = false) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Strictly 3 mutually-exclusive states for the one-sentence status banner:
                                // 1) tilted > 35° -> orange flat-phone warning
                                // 2) |diff| <= 3° and flat and reliable -> green "Facing Qibla ✓"
                                // 3) otherwise -> shortest turn direction + angle
                                val deltaDeg = CalendarMath.formatInt(abs(signedDelta).roundToInt(), settings.digitStyle)
                                val bannerBg: Color
                                val bannerBorder: Color
                                val bannerTextColor: Color
                                val statusMessage: String

                                when {
                                    !isFlat -> {
                                        bannerBg = flatWarningBg
                                        bannerBorder = flatWarningAccent
                                        bannerTextColor = flatWarningAccent
                                        statusMessage = strings.qiblaHoldFlatWarning
                                    }
                                    aligned -> {
                                        bannerBg = alignedGreen.copy(alpha = 0.16f)
                                        bannerBorder = alignedGreen
                                        bannerTextColor = alignedGreen
                                        statusMessage = "${strings.qiblaAlignedMsg} ✓"
                                    }
                                    else -> {
                                        bannerBg = theme.surfaceSoft
                                        bannerBorder = theme.panelBorder
                                        bannerTextColor = theme.accent
                                        val dirText = if (signedDelta > 0) strings.qiblaTurnRight else strings.qiblaTurnLeft
                                        statusMessage = "$dirText ($deltaDeg°)"
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bannerBg)
                                        .border(1.2.dp, bannerBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = statusMessage,
                                        fontFamily = displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = bannerTextColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("qibla_alignment_status")
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .aspectRatio(1f)
                                        .padding(4.dp)
                                        .testTag("qibla_compass_dial"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val dialBg = theme.surfaceSoft
                                    val ringColor = if (aligned) alignedGreen else theme.panelBorder
                                    val tickColor = theme.textMuted
                                    val northColor = theme.holiday
                                    val qiblaGold = theme.goldHighlight
                                    val accentColor = theme.accent
                                    val markerColor = if (aligned) alignedGreen else accentColor

                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = minOf(size.width, size.height) * 0.41f
                                        val cx = size.width / 2f
                                        val cy = size.height * 0.54f

                                        if (aligned) {
                                            drawCircle(
                                                color = alignedGreen.copy(alpha = 0.22f),
                                                radius = r * 1.10f,
                                                center = Offset(cx, cy)
                                            )
                                        }
                                        drawCircle(
                                            color = dialBg,
                                            radius = r,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(
                                            color = ringColor,
                                            radius = r,
                                            center = Offset(cx, cy),
                                            style = Stroke(width = if (aligned) 6.5f else 3.2f)
                                        )

                                        // Subtle True North reference ring
                                        rotate(degrees = -headingState.smoothedHeadingDeg.toFloat(), pivot = Offset(cx, cy)) {
                                            for (deg in 0 until 360 step 15) {
                                                val rad = (deg - 90.0) * PI / 180.0
                                                val isCardinal = deg % 90 == 0
                                                val innerR = if (isCardinal) r * 0.82f else r * 0.90f
                                                val outerR = r * 0.96f
                                                drawLine(
                                                    color = if (deg == 0) northColor else tickColor.copy(alpha = if (isCardinal) 0.75f else 0.35f),
                                                    start = Offset(cx + innerR * cos(rad).toFloat(), cy + innerR * sin(rad).toFloat()),
                                                    end = Offset(cx + outerR * cos(rad).toFloat(), cy + outerR * sin(rad).toFloat()),
                                                    strokeWidth = if (isCardinal) 3.5f else 1.5f,
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                        }

                                        // Hero Qibla arrow + Kaaba emblem
                                        val pointerAngle = (qiblaBearing - headingState.smoothedHeadingDeg).toFloat()
                                        rotate(degrees = pointerAngle, pivot = Offset(cx, cy)) {
                                            val arrowPath = Path().apply {
                                                moveTo(cx, cy - r * 0.82f)
                                                lineTo(cx - r * 0.13f, cy - r * 0.42f)
                                                lineTo(cx - r * 0.045f, cy - r * 0.42f)
                                                lineTo(cx - r * 0.045f, cy + r * 0.24f)
                                                lineTo(cx + r * 0.045f, cy + r * 0.24f)
                                                lineTo(cx + r * 0.045f, cy - r * 0.42f)
                                                lineTo(cx + r * 0.13f, cy - r * 0.42f)
                                                close()
                                            }
                                            drawPath(
                                                path = arrowPath,
                                                color = if (aligned) alignedGreen else qiblaGold
                                            )
                                            // Kaaba emblem at arrow head
                                            val kSize = r * 0.14f
                                            drawRect(
                                                color = Color(0xFF141820),
                                                topLeft = Offset(cx - kSize / 2f, cy - r * 0.56f),
                                                size = Size(kSize, kSize)
                                            )
                                            drawLine(
                                                color = Color(0xFFF6D377),
                                                start = Offset(cx - kSize / 2f, cy - r * 0.56f + kSize * 0.28f),
                                                end = Offset(cx + kSize / 2f, cy - r * 0.56f + kSize * 0.28f),
                                                strokeWidth = 3f
                                            )
                                        }

                                        drawCircle(color = accentColor, radius = 9.dp.toPx() * 0.5f, center = Offset(cx, cy))

                                        // Fixed 14dp solid triangle outside top of dial pointing down into the dial
                                        val triHeightPx = 14.dp.toPx()
                                        val triHalfBasePx = 8.5.dp.toPx()
                                        val tipY = cy - r - 2.dp.toPx()
                                        val baseY = tipY - triHeightPx
                                        val topTriangle = Path().apply {
                                            moveTo(cx, tipY)
                                            lineTo(cx - triHalfBasePx, baseY)
                                            lineTo(cx + triHalfBasePx, baseY)
                                            close()
                                        }
                                        drawPath(path = topTriangle, color = markerColor)
                                    }
                                }

                                // Tiny label under the dial indicating the top marker meaning
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    val labelMarkerColor = if (aligned) alignedGreen else theme.accent
                                    Canvas(modifier = Modifier.size(10.dp)) {
                                        val p = Path().apply {
                                            moveTo(size.width / 2f, size.height)
                                            lineTo(0f, 0f)
                                            lineTo(size.width, 0f)
                                            close()
                                        }
                                        drawPath(p, color = labelMarkerColor)
                                    }
                                    Text(
                                        text = strings.qiblaPhoneFrontLabel,
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (aligned) alignedGreen else theme.textMuted,
                                        modifier = Modifier.testTag("qibla_phone_front_label")
                                    )
                                }
                            }
                        }

                        if (headingState.needsCalibration && !calibrationDismissed) {
                            DismissibleCalibrationBanner(
                                text = strings.qiblaCalibrationTip,
                                dismissContentDescription = strings.dismiss,
                                onDismiss = { calibrationDismissed = true },
                                testTag = "qibla_calibration_banner"
                            )
                        }
                    } else {
                        ThemedCard(showAccentDivider = true) {
                            Icon(
                                imageVector = Icons.Outlined.Explore,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.qiblaNoSensorError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Qibla Bearing & Distance Card
                    ThemedCard(showAccentDivider = true) {
                        val degInt = qiblaBearing.roundToInt()
                        val degFormatted = CalendarMath.formatInt(degInt, settings.digitStyle)
                        val distFormatted = CalendarMath.formatInt(distanceKm, settings.digitStyle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.qiblaBearingLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textMuted
                                )
                                Text(
                                    text = "$degFormatted° ($cardinal)",
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = theme.accent,
                                    modifier = Modifier.testTag("qibla_bearing_text")
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.qiblaDistanceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textMuted
                                )
                                Text(
                                    text = "$distFormatted ${strings.kmUnit}",
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = theme.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onRequestGps()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.buttonBg,
                                contentColor = theme.buttonText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("qibla_use_gps_button")
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.myCurrentLocation)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top-down Compose Canvas illustration showing a hand holding a flat, screen-up phone
 * whose top edge points forward away from the user's chest.
 */
@Composable
private fun QiblaHoldIllustration(modifier: Modifier = Modifier) {
    val theme = LocalMahnegarTheme.current
    val palmFill = theme.accent.copy(alpha = 0.14f)
    val palmStroke = theme.accent.copy(alpha = 0.55f)
    val phoneBody = theme.cardBg
    val phoneBorder = theme.textPrimary
    val arrowColor = theme.accent
    val goldColor = theme.goldHighlight
    val mutedColor = theme.textMuted

    Canvas(modifier = modifier.padding(8.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        val phoneW = 46.dp.toPx()
        val phoneH = 66.dp.toPx()

        // User chest arc at very bottom
        drawArc(
            color = mutedColor.copy(alpha = 0.35f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - 54.dp.toPx(), size.height - 14.dp.toPx()),
            size = Size(108.dp.toPx(), 26.dp.toPx()),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Open palm & fingers under the flat phone
        drawRoundRect(
            color = palmFill,
            topLeft = Offset(cx - phoneW * 0.72f, cy - phoneH * 0.36f),
            size = Size(phoneW * 1.44f, phoneH * 0.86f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        drawRoundRect(
            color = palmStroke,
            topLeft = Offset(cx - phoneW * 0.72f, cy - phoneH * 0.36f),
            size = Size(phoneW * 1.44f, phoneH * 0.86f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Flat screen-up smartphone
        val phoneTop = cy - phoneH / 2f
        val phoneLeft = cx - phoneW / 2f
        drawRoundRect(
            color = phoneBody,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawRoundRect(
            color = phoneBorder,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )

        // Front camera dot at TOP edge of the phone screen
        drawCircle(
            color = phoneBorder,
            radius = 2.2.dp.toPx(),
            center = Offset(cx, phoneTop + 6.dp.toPx())
        )

        // Mini dial circle + gold needle inside the flat screen
        drawCircle(
            color = arrowColor.copy(alpha = 0.25f),
            radius = 12.dp.toPx(),
            center = Offset(cx, cy + 2.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawLine(
            color = goldColor,
            start = Offset(cx, cy + 2.dp.toPx()),
            end = Offset(cx + 6.dp.toPx(), cy - 6.dp.toPx()),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Prominent forward arrow from the TOP edge pointing straight ahead (away from chest)
        val arrowStartY = phoneTop - 4.dp.toPx()
        val arrowEndY = 4.dp.toPx()
        drawLine(
            color = arrowColor,
            start = Offset(cx, arrowStartY),
            end = Offset(cx, arrowEndY + 5.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        val tipPath = Path().apply {
            moveTo(cx, arrowEndY)
            lineTo(cx - 6.dp.toPx(), arrowEndY + 9.dp.toPx())
            lineTo(cx + 6.dp.toPx(), arrowEndY + 9.dp.toPx())
            close()
        }
        drawPath(tipPath, color = arrowColor)
    }
}
