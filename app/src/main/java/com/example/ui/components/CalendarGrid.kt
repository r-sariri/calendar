package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.calendar.DigitStyle
import com.example.data.EventType
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.CalendarDayCell
import com.example.ui.CalendarUiState
import com.example.ui.GridCellEntry
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.LocalTextScale
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WeatherStormOrange
import com.example.ui.theme.WeatherSunGold
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import com.example.weather.DailyForecast

private data class ViewMonth(val calendarType: CalendarType, val year: Int, val month: Int)

/**
 * Renders inside the single unified vertical page scroll container:
 * 1) Open artwork space (~26% top viewport)
 * 2) Header: Display font Month & Year + Selected Day 3-Date Row
 * 3) Theme-adaptive calendar grid card with strict non-overlapping 3-row cells.
 */
@Composable
fun CalendarGrid(
    state: CalendarUiState,
    settings: UserSettings,
    forecastMap: Map<Int, DailyForecast>,
    stageWidthDp: Float,
    stageHeightDp: Float,
    statusBarTopDp: Float,
    reduceMotion: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthTitleClick: () -> Unit,
    onSelectedDateStripClick: () -> Unit,
    onDayClick: (CalendarDayCell) -> Unit,
    onAdjacentDayClick: (CalendarDayCell) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val cqw = stageWidthDp / 100f
    val textScale = LocalTextScale.current
    val lang = settings.language
    val strings = AppStrings.forLanguage(lang)
    val isRtl = lang.isRtl
    val bodyFont = fontFamilyFor(lang)
    val displayFont = displayFontFamilyFor(lang)

    val topSpacerDp = (stageHeightDp * 0.26f - statusBarTopDp - 4f).coerceIn(96f, 210f).dp

    val floatingTitleShadow = remember {
        Shadow(
            color = Color(0xCC000000),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    }
    val floatingGlowShadow = remember(theme.titleGlow) {
        Shadow(
            color = theme.titleGlow.copy(alpha = 0.85f),
            offset = Offset(0f, 0f),
            blurRadius = 12f
        )
    }
    val panelLightShadow = remember {
        Shadow(
            color = Color.White.copy(alpha = 0.65f),
            offset = Offset(0f, 1f),
            blurRadius = 0f
        )
    }

    val selectedCell = state.selectedDayDetail.cell

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(topSpacerDp))

        // 1) HEADER: Month Title + Year (with soft dark translucent backing for contrast) + 3-Date Row
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(stageWidthDp.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = (1.6f * cqw).dp, vertical = (1.0f * cqw).dp)
            ) {
                // Month title row with direction-aware arrows:
                // RTL (Persian): Left = Next Month, Right = Previous Month
                // LTR (English): Left = Previous Month, Right = Next Month
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ThemedArrowButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = if (isRtl) strings.nextMonth else strings.prevMonth,
                            cqw = cqw,
                            tag = if (isRtl) "next_month_arrow" else "prev_month_arrow",
                            onClick = if (isRtl) onNextMonth else onPreviousMonth
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onMonthTitleClick)
                                .testTag("month_title_button")
                                .padding(horizontal = 4.dp)
                        ) {
                            val monthName = CalendarSystem.monthName(state.calendarType, state.displayedMonth, lang)
                            Text(
                                text = monthName,
                                style = TextStyle(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = (8.4f * cqw).coerceIn(24f, 38f).sp,
                                    color = theme.titleGlow.copy(alpha = 0.58f),
                                    shadow = floatingGlowShadow
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = monthName,
                                style = TextStyle(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = (8.4f * cqw).coerceIn(24f, 38f).sp,
                                    color = theme.titleColor,
                                    shadow = floatingTitleShadow
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ThemedArrowButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (isRtl) strings.prevMonth else strings.nextMonth,
                            cqw = cqw,
                            tag = if (isRtl) "prev_month_arrow" else "next_month_arrow",
                            onClick = if (isRtl) onPreviousMonth else onNextMonth
                        )
                    }
                }

                // Year row with tabular figures
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .clickable(onClick = onMonthTitleClick)
                ) {
                    OrnamentLine(
                        color = theme.titleColor.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f),
                        diamondOnRight = true
                    )
                    Text(
                        text = CalendarMath.formatInt(state.displayedYear, settings.digitStyle),
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (4.4f * cqw * textScale).coerceIn(13f, 20f).sp,
                            fontFeatureSettings = "tnum",
                            color = theme.titleColor,
                            shadow = floatingTitleShadow
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = (2.0f * cqw).dp)
                    )
                    OrnamentLine(
                        color = theme.titleColor.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f),
                        diamondOnRight = false
                    )
                }
            }

            Spacer(modifier = Modifier.height((1.4f * cqw).dp))

            // Selected Day Three-Calendar Strip (active calendar centered & bold)
            val otherCalendars = CalendarSystem.otherCalendars(state.calendarType)
            val firstSideCal = otherCalendars[0]
            val secondSideCal = otherCalendars[1]
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = theme.shadowColor)
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.panelBg)
                        .border(1.4.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onSelectedDateStripClick)
                        .padding(horizontal = (1.4f * cqw).dp, vertical = (1.1f * cqw).dp)
                        .testTag("selected_dates_header_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CalendarSystem.shortCalendarLabel(firstSideCal, lang),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (3.0f * cqw * textScale).coerceIn(10f, 14f).sp,
                                color = theme.textMuted
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = CalendarSystem.formatNumericDate(firstSideCal, selectedCell.jdn, lang),
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.5f * cqw) * textScale).coerceIn(11f, 16f).sp,
                                    fontFeatureSettings = "tnum",
                                    color = theme.textPrimary,
                                    shadow = panelLightShadow
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier.testTag("header_${firstSideCal.wire}_date")
                            )
                        }
                    }

                    ThemedDiamondSeparator(cqw = cqw)

                    // Center: Active Calendar compact date
                    Column(
                        modifier = Modifier.weight(1.22f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CalendarSystem.formatCompactDate(state.calendarType, selectedCell.jdn, lang),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = ((3.8f * cqw) * textScale).coerceIn(12f, 17.5f).sp,
                                fontFeatureSettings = "tnum",
                                color = if (selectedCell.isHoliday) theme.holiday else theme.textPrimary,
                                shadow = panelLightShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("header_${state.calendarType.wire}_date")
                        )
                    }

                    ThemedDiamondSeparator(cqw = cqw)

                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CalendarSystem.shortCalendarLabel(secondSideCal, lang),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (3.0f * cqw * textScale).coerceIn(10f, 14f).sp,
                                color = theme.textMuted
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = CalendarSystem.formatNumericDate(secondSideCal, selectedCell.jdn, lang),
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.5f * cqw) * textScale).coerceIn(11f, 16f).sp,
                                    fontFeatureSettings = "tnum",
                                    color = theme.textPrimary,
                                    shadow = panelLightShadow
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier.testTag("header_${secondSideCal.wire}_date")
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2) CALENDAR GRID CARD matching DayInfoPanel card styling & aligned width
        var totalDrag by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .width(stageWidthDp.dp)
                .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = theme.shadowColor, spotColor = theme.shadowColor)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.panelBg)
                .border(1.4.dp, theme.panelBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = (1.8f * cqw).dp, vertical = (1.6f * cqw).dp)
                .pointerInput(isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                        onDragEnd = {
                            if (totalDrag > 55f) {
                                onPreviousMonth()
                            } else if (totalDrag < -55f) {
                                onNextMonth()
                            }
                        }
                    )
                }
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Weekday header row: same 7-column grid as date rows
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = (1.0f * cqw).dp),
                        horizontalArrangement = Arrangement.spacedBy((0.5f * cqw).dp)
                    ) {
                        val headerPairs = CalendarSystem.weekdayHeadersShort(lang, state.weekStart)
                        headerPairs.forEach { (dow, label) ->
                            val isWknd = CalendarSystem.isWeekend(state.calendarType, dow)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontFamily = displayFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = (if (isRtl) 3.45f * cqw * textScale else 3.7f * cqw * textScale)
                                            .coerceIn(9f, 15f).sp,
                                        color = if (isWknd) theme.fridayColor else theme.weekdayColor,
                                        shadow = panelLightShadow
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible
                                )
                                Spacer(modifier = Modifier.height((0.4f * cqw).dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .height((1.0f * cqw).dp)
                                ) {
                                    val cy = size.height * 0.45f
                                    val lineColor = if (isWknd) {
                                        theme.fridayColor.copy(alpha = 0.72f)
                                    } else {
                                        theme.weekdayColor.copy(alpha = 0.55f)
                                    }
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(0f, cy),
                                        end = Offset(size.width, cy),
                                        strokeWidth = 1.4f
                                    )
                                    drawDiamond(
                                        center = Offset(size.width / 2f, cy),
                                        radius = 2.6f,
                                        color = lineColor
                                    )
                                }
                            }
                        }
                    }

                    val currentViewMonth = ViewMonth(state.calendarType, state.displayedYear, state.displayedMonth)
                    val monthSnapshots = remember { mutableMapOf<ViewMonth, List<GridCellEntry>>() }
                    if (state.gridCells.isNotEmpty()) {
                        monthSnapshots[currentViewMonth] = state.gridCells
                    }

                    AnimatedContent(
                        targetState = currentViewMonth,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val isNext = (targetState.year * 100 + targetState.month) >=
                                    (initialState.year * 100 + initialState.month)
                                val dir = if (isRtl) {
                                    if (isNext) -1 else 1
                                } else {
                                    if (isNext) 1 else -1
                                }
                                (slideInHorizontally(tween(280)) { fullWidth -> dir * fullWidth / 3 } + fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally(tween(240)) { fullWidth -> -dir * fullWidth / 3 } + fadeOut(tween(180)))
                            }
                        },
                        label = "month_grid_transition",
                        modifier = Modifier.fillMaxWidth()
                    ) { renderedMonth ->
                        val gridCells = if (renderedMonth == currentViewMonth) {
                            state.gridCells
                        } else {
                            monthSnapshots[renderedMonth].orEmpty()
                        }
                        val rows = (gridCells.size / 7).coerceAtLeast(5)
                        val cellHeightToWidthRatio = if (rows >= 6) 1.18f else 1.24f
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy((0.5f * cqw).dp)
                        ) {
                            for (rowIndex in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy((0.5f * cqw).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (colIndex in 0 until 7) {
                                        val idx = rowIndex * 7 + colIndex
                                        if (idx in gridCells.indices) {
                                            val entry = gridCells[idx]
                                            val cell = entry.cell
                                            val cellKey = "${renderedMonth.calendarType.wire}_${cell.jdn}"
                                            key(cellKey) {
                                                DayGridCell(
                                                    cell = cell,
                                                    calendarType = renderedMonth.calendarType,
                                                    isAdjacentMonth = !entry.isCurrentMonth,
                                                    isSelected = entry.isCurrentMonth && cell.jdn == state.selectedJdn,
                                                    weatherForecast = if (settings.showWeatherOnGrid && entry.isCurrentMonth) {
                                                        forecastMap[cell.jdn]
                                                    } else {
                                                        null
                                                    },
                                                    digitStyle = settings.digitStyle,
                                                    language = settings.language,
                                                    stageWidthDp = stageWidthDp,
                                                    cqw = cqw,
                                                    textShadow = panelLightShadow,
                                                    onClick = {
                                                        if (entry.isCurrentMonth) {
                                                            onDayClick(cell)
                                                        } else {
                                                            onAdjacentDayClick(cell)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f / cellHeightToWidthRatio)
                                                        .heightIn(min = (13.0f * cqw).dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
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
private fun ThemedDiamondSeparator(cqw: Float) {
    val theme = LocalMahnegarTheme.current
    Canvas(
        modifier = Modifier
            .padding(horizontal = (0.5f * cqw).dp)
            .size((1.6f * cqw).dp, (3.8f * cqw).dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawDiamond(Offset(cx, cy), minOf(cx, cy) * 0.65f, theme.goldHighlight)
        drawCircle(color = theme.cardBg, radius = minOf(cx, cy) * 0.25f, center = Offset(cx, cy))
    }
}

/**
 * Strict 3-row stack calendar cell (no absolute icon positioning, zero overlaps):
 * - Background layer: Today ring + crown & Selected accent highlight behind all rows
 * - Row 1 (30%): Weather icon slot only (centered, <=90% cell width & <=100% row height)
 * - Row 2 (40%): Date number only (centered, bold, consistent horizontal baseline)
 * - Row 3 (30%): Single horizontal RTL row [occasion dot, note icon, event icon]
 */
@Composable
private fun DayGridCell(
    cell: CalendarDayCell,
    calendarType: CalendarType,
    isAdjacentMonth: Boolean,
    isSelected: Boolean,
    weatherForecast: DailyForecast?,
    digitStyle: DigitStyle,
    language: AppLanguage,
    stageWidthDp: Float,
    cqw: Float,
    textShadow: Shadow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val textScale = LocalTextScale.current
    val strings = AppStrings.forLanguage(language)
    val isRtl = language.isRtl
    val bodyFont = fontFamilyFor(language)
    val dayNum = cell.primaryDayNumber
    val dayNumberText = CalendarMath.formatInt(dayNum, digitStyle)
    val accessibilityDesc = CalendarSystem.formatFullDate(calendarType, cell.jdn, language) +
        if (cell.isHoliday) "، ${strings.holidayBadge}" else ""

    val numColor = if (cell.isHoliday) theme.holiday else theme.textPrimary
    val cellTag = if (isAdjacentMonth) {
        "adj_day_cell_${cell.jdn}"
    } else {
        "day_cell_$dayNum"
    }
    val isNarrowPhone = stageWidthDp < 330f

    Box(
        modifier = modifier
            .alpha(if (isAdjacentMonth) 0.38f else 1f)
            .clip(RoundedCornerShape(10.dp))
            .clipToBounds()
            .clickable(
                role = Role.Button,
                onClickLabel = accessibilityDesc,
                onClick = onClick
            )
            .testTag(cellTag)
            .semantics { contentDescription = accessibilityDesc },
        contentAlignment = Alignment.Center
    ) {
        // BACKGROUND LAYER: Selection highlight & Today ring strictly behind the 3-row stack
        if (isSelected && !isAdjacentMonth) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(theme.selectedHighlight.copy(alpha = 0.72f))
                    .border(1.4.dp, theme.accent.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
            )
        }

        if (cell.isToday) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = minOf(size.width, size.height) * 0.42f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.cardBg.copy(alpha = 0.94f), theme.todayHighlight.copy(alpha = 0.55f), Color.Transparent),
                        center = center,
                        radius = r * 1.22f
                    ),
                    center = center,
                    radius = r * 1.22f
                )
                drawCircle(
                    color = theme.todayRing,
                    radius = r,
                    center = center,
                    style = Stroke(width = 2.4f)
                )
                drawCircle(
                    color = theme.cardBg.copy(alpha = 0.92f),
                    radius = r * 0.86f,
                    center = center,
                    style = Stroke(width = 1.1f)
                )
                drawDiamond(
                    center = Offset(center.x, (center.y - r).coerceAtLeast(4f)),
                    radius = (1.1f * cqw).dp.toPx().coerceIn(2.5f, 4.5f),
                    color = theme.goldHighlight
                )
            }
        }

        // FOREGROUND: 3-Row Stack (30% Weather / 40% Number / 30% Markers)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (0.25f * cqw).dp, vertical = (0.2f * cqw).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ROW 1 (Top 30%): Weather icon only, centered, strictly contained within cell & row bounds
            BoxWithConstraints(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (!isAdjacentMonth && weatherForecast != null) {
                    val targetWeatherDp = (if (isNarrowPhone) 3.8f else 4.3f) * cqw
                    val maxAllowedDp = minOf(maxWidth.value * 0.90f, maxHeight.value)
                    val weatherSizeDp = targetWeatherDp.coerceAtMost(maxAllowedDp).coerceAtLeast(8f).dp
                    RoyalWeatherIcon(
                        kind = weatherForecast.kind,
                        outlineColor = theme.textPrimary,
                        modifier = Modifier
                            .size(weatherSizeDp)
                            .clipToBounds()
                            .testTag("grid_weather_$dayNum")
                    )
                }
            }

            // ROW 2 (Middle 40%): Date number only, centered, bold, line-height 1
            Box(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val effectiveCellScale = textScale.coerceAtMost(1.18f)
                val numberFontSp = 5.2f * cqw * effectiveCellScale
                Text(
                    text = dayNumberText,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = numberFontSp.coerceIn(13f, 22f).sp,
                        lineHeight = numberFontSp.coerceIn(13f, 22f).sp,
                        fontFeatureSettings = "tnum",
                        color = numColor,
                        shadow = textShadow,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // ROW 3 (Bottom 30%): Single non-wrapping row [occasion dot, note icon, event icon]
            BoxWithConstraints(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val hasOcc = cell.hasOccasions
                val hasNote = cell.hasNote
                val eventCount = cell.personalEvents.size
                val hasEvent = eventCount > 0
                val markerCount = (if (hasOcc) 1 else 0) + (if (hasNote) 1 else 0) + (if (hasEvent) 1 else 0)

                if (markerCount > 0) {
                    val baseMarkerCqw = if (isNarrowPhone) 3.1f else 3.5f
                    val shrink = if (markerCount > 2 || eventCount >= 2) 0.80f else 1f
                    val maxRowH = maxHeight.value * 0.90f
                    val maxItemByW = (maxWidth.value * 0.90f) / (markerCount + if (eventCount >= 2) 0.6f else 0f)
                    val markerSizeDp = (baseMarkerCqw * shrink * cqw)
                        .coerceAtMost(minOf(maxRowH, maxItemByW))
                        .coerceAtLeast(6.5f)
                        .dp
                    val dotSizeDp = ((if (isNarrowPhone) 1.6f else 1.85f) * shrink * cqw)
                        .coerceAtMost(maxRowH * 0.72f)
                        .coerceIn(4.2f, 7.2f)
                        .dp

                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(
                                    space = (0.4f * cqw).dp,
                                    alignment = Alignment.CenterHorizontally
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasOcc) {
                                    Box(
                                        modifier = Modifier
                                            .size(dotSizeDp)
                                            .clip(CircleShape)
                                            .background(if (cell.isHoliday) theme.holiday else theme.accent)
                                    )
                                }
                                if (hasNote) {
                                    ThemedNotePencilIcon(
                                        outlineColor = theme.textPrimary,
                                        paperColor = theme.cardBg,
                                        pencilColor = theme.goldHighlight,
                                        modifier = Modifier
                                            .size(markerSizeDp)
                                            .clipToBounds()
                                            .testTag(if (isAdjacentMonth) "adj_grid_note_icon_$dayNum" else "grid_note_icon_$dayNum")
                                    )
                                }
                                if (eventCount == 1) {
                                    ThemedEventTypeIcon(
                                        type = cell.personalEvents.first().event.type,
                                        outlineColor = theme.textPrimary,
                                        accentColor = theme.accent,
                                        holidayColor = theme.holiday,
                                        paperColor = theme.cardBg,
                                        goldColor = theme.goldHighlight,
                                        modifier = Modifier
                                            .size(markerSizeDp)
                                            .clipToBounds()
                                            .testTag(if (isAdjacentMonth) "adj_grid_event_icon_$dayNum" else "grid_event_icon_$dayNum")
                                    )
                                } else if (eventCount >= 2) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy((0.2f * cqw).dp),
                                        modifier = Modifier.testTag(
                                            if (isAdjacentMonth) "adj_grid_multi_event_$dayNum" else "grid_multi_event_$dayNum"
                                        )
                                    ) {
                                        ThemedMultiEventsIcon(
                                            outlineColor = theme.textPrimary,
                                            accentColor = theme.accent,
                                            paperColor = theme.cardBg,
                                            goldColor = theme.goldHighlight,
                                            modifier = Modifier
                                                .size(markerSizeDp)
                                                .clipToBounds()
                                        )
                                        Text(
                                            text = CalendarMath.formatInt(eventCount, digitStyle),
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = ((if (isNarrowPhone) 2.2f else 2.5f) * cqw).coerceIn(7f, 11f).sp,
                                                lineHeight = ((if (isNarrowPhone) 2.2f else 2.5f) * cqw).coerceIn(7f, 11f).sp,
                                                fontFeatureSettings = "tnum",
                                                color = theme.accent,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false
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
private fun ThemedEventTypeIcon(
    type: EventType,
    outlineColor: Color,
    accentColor: Color,
    holidayColor: Color,
    paperColor: Color,
    goldColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (type) {
            EventType.BIRTHDAY -> {
                drawRoundRect(
                    color = paperColor,
                    topLeft = Offset(w * 0.14f, h * 0.48f),
                    size = Size(w * 0.72f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.14f, h * 0.48f),
                    size = Size(w * 0.72f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(w * 0.14f, h * 0.48f),
                    size = Size(w * 0.72f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = Stroke(width = 1.2f)
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.50f, h * 0.48f),
                    end = Offset(w * 0.50f, h * 0.25f),
                    strokeWidth = w * 0.12f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = WeatherStormOrange, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.15f))
                drawCircle(color = WeatherSunGold, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.16f))
            }

            EventType.WEDDING -> {
                drawCircle(
                    color = goldColor,
                    radius = w * 0.30f,
                    center = Offset(w * 0.50f, h * 0.62f),
                    style = Stroke(width = w * 0.13f)
                )
                drawCircle(
                    color = outlineColor.copy(alpha = 0.55f),
                    radius = w * 0.36f,
                    center = Offset(w * 0.50f, h * 0.62f),
                    style = Stroke(width = 0.8f)
                )
                val gem = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.72f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.24f)
                    close()
                }
                drawPath(gem, color = accentColor)
                drawPath(gem, color = outlineColor, style = Stroke(width = 1.0f))
                drawCircle(color = paperColor, radius = w * 0.05f, center = Offset(w * 0.46f, h * 0.21f))
            }

            EventType.ANNIVERSARY -> {
                drawLine(
                    color = SuccessMint,
                    start = Offset(w * 0.50f, h * 0.55f),
                    end = Offset(w * 0.50f, h * 0.92f),
                    strokeWidth = w * 0.10f,
                    cap = StrokeCap.Round
                )
                val petals = listOf(
                    Offset(w * 0.50f, h * 0.22f),
                    Offset(w * 0.72f, h * 0.38f),
                    Offset(w * 0.64f, h * 0.60f),
                    Offset(w * 0.36f, h * 0.60f),
                    Offset(w * 0.28f, h * 0.38f)
                )
                petals.forEach { p ->
                    drawCircle(color = accentColor.copy(alpha = 0.78f), radius = w * 0.17f, center = p)
                }
                drawCircle(color = goldColor, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.42f))
                drawCircle(color = outlineColor.copy(alpha = 0.6f), radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.42f), style = Stroke(width = 0.8f))
            }

            EventType.REMINDER -> {
                drawCircle(color = goldColor, radius = w * 0.14f, center = Offset(w * 0.22f, h * 0.22f))
                drawCircle(color = goldColor, radius = w * 0.14f, center = Offset(w * 0.78f, h * 0.22f))
                drawCircle(color = paperColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.56f))
                drawCircle(color = outlineColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.56f), style = Stroke(width = 1.4f))
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.50f, h * 0.56f),
                    end = Offset(w * 0.50f, h * 0.34f),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = holidayColor,
                    start = Offset(w * 0.50f, h * 0.56f),
                    end = Offset(w * 0.68f, h * 0.56f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round
                )
            }

            EventType.CUSTOM -> {
                drawFourPointSparkle(center = Offset(w * 0.46f, h * 0.52f), radius = w * 0.40f, color = goldColor)
                drawFourPointSparkle(center = Offset(w * 0.46f, h * 0.52f), radius = w * 0.22f, color = accentColor)
                drawFourPointSparkle(center = Offset(w * 0.80f, h * 0.22f), radius = w * 0.16f, color = goldColor)
            }
        }
    }
}

/**
 * Distinct generic multi-event calendar card glyph (with top binder rings and a small star)
 * displayed whenever a day has 2+ personal events instead of stacking individual type icons.
 */
@Composable
private fun ThemedMultiEventsIcon(
    outlineColor: Color,
    accentColor: Color,
    paperColor: Color,
    goldColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Card body
        drawRoundRect(
            color = paperColor,
            topLeft = Offset(w * 0.12f, h * 0.24f),
            size = Size(w * 0.76f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Top accent header bar
        drawRoundRect(
            color = accentColor.copy(alpha = 0.75f),
            topLeft = Offset(w * 0.12f, h * 0.24f),
            size = Size(w * 0.76f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        // Outer outline
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(w * 0.12f, h * 0.24f),
            size = Size(w * 0.76f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = 1.2f)
        )
        // Two top binder rings
        drawLine(
            color = outlineColor,
            start = Offset(w * 0.34f, h * 0.12f),
            end = Offset(w * 0.34f, h * 0.30f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = outlineColor,
            start = Offset(w * 0.66f, h * 0.12f),
            end = Offset(w * 0.66f, h * 0.30f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
        // Star inside card
        drawFourPointSparkle(
            center = Offset(w * 0.50f, h * 0.64f),
            radius = minOf(w, h) * 0.20f,
            color = goldColor
        )
    }
}

@Composable
private fun ThemedNotePencilIcon(
    outlineColor: Color,
    paperColor: Color,
    pencilColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = paperColor,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.64f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.64f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = 1.4f)
        )
        drawLine(outlineColor.copy(alpha = 0.65f), Offset(w * 0.24f, h * 0.36f), Offset(w * 0.56f, h * 0.36f), strokeWidth = 1.1f)
        drawLine(outlineColor.copy(alpha = 0.65f), Offset(w * 0.24f, h * 0.56f), Offset(w * 0.50f, h * 0.56f), strokeWidth = 1.1f)
        drawLine(
            color = outlineColor,
            start = Offset(w * 0.48f, h * 0.68f),
            end = Offset(w * 0.88f, h * 0.22f),
            strokeWidth = w * 0.22f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = pencilColor,
            start = Offset(w * 0.50f, h * 0.65f),
            end = Offset(w * 0.86f, h * 0.24f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ThemedArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    cqw: Float,
    tag: String,
    onClick: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size((6.8f * cqw).dp.coerceIn(26.dp, 34.dp))
            .clip(CircleShape)
            .background(theme.gearBg)
            .border(1.dp, theme.panelBorder, CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = theme.textPrimary,
            modifier = Modifier.size((4.4f * cqw).dp.coerceIn(16.dp, 22.dp))
        )
    }
}

@Composable
private fun OrnamentLine(
    color: Color,
    modifier: Modifier = Modifier,
    diamondOnRight: Boolean
) {
    Canvas(modifier = modifier.height(8.dp)) {
        val cy = size.height / 2f
        drawLine(
            color = color.copy(alpha = 0.72f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.6f
        )
        val dx = if (diamondOnRight) size.width - 4f else 4f
        drawDiamond(Offset(dx, cy), 4f, color.copy(alpha = 0.88f))
    }
}

/**
 * Month/Year Picker Dialog styled with the active theme tokens.
 */
@Composable
fun RoyalMonthYearPickerDialog(
    calendarType: CalendarType = CalendarType.JALALI,
    currentYear: Int,
    currentMonth: Int,
    digitStyle: DigitStyle,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSelect: (year: Int, month: Int) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val bounds = remember(calendarType) { CalendarSystem.yearBounds(calendarType) }
    var pickedYear by remember(calendarType, currentYear) {
        mutableIntStateOf(currentYear.coerceIn(bounds.first, bounds.last))
    }
    var pickedMonth by remember(currentMonth) { mutableIntStateOf(currentMonth.coerceIn(1, 12)) }
    val strings = AppStrings.forLanguage(language)
    val isRtl = language.isRtl
    val monthNames = CalendarSystem.monthNames(calendarType, language)
    val displayFont = displayFontFamilyFor(language)

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            ThemedCard(showAccentDivider = true) {
                Text(
                    text = strings.pickMonthYear,
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = theme.textPrimary
                )

                Spacer(modifier = Modifier.height(10.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(theme.surfaceSoft)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        ThemedArrowButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = if (isRtl) strings.nextYear else strings.prevYear,
                            cqw = 4f,
                            tag = if (isRtl) "picker_year_next" else "picker_year_prev",
                            onClick = {
                                pickedYear = if (isRtl) {
                                    (pickedYear + 1).coerceAtMost(bounds.last)
                                } else {
                                    (pickedYear - 1).coerceAtLeast(bounds.first)
                                }
                            }
                        )
                        Text(
                            text = CalendarMath.formatInt(pickedYear, digitStyle),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = theme.textPrimary,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        ThemedArrowButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (isRtl) strings.prevYear else strings.nextYear,
                            cqw = 4f,
                            tag = if (isRtl) "picker_year_prev" else "picker_year_next",
                            onClick = {
                                pickedYear = if (isRtl) {
                                    (pickedYear - 1).coerceAtLeast(bounds.first)
                                } else {
                                    (pickedYear + 1).coerceAtMost(bounds.last)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(210.dp)
                ) {
                    items((1..12).toList()) { m ->
                        val isSelected = m == pickedMonth
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) theme.buttonBg else theme.surfaceSoft
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) theme.accent else theme.panelBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { pickedMonth = m }
                                .testTag("picker_month_$m")
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = monthNames[m - 1],
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) theme.buttonText else theme.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoyalPillButton(
                        text = strings.cancel,
                        onClick = onDismiss,
                        selected = false,
                        modifier = Modifier.weight(1f),
                        testTag = "picker_cancel"
                    )
                    RoyalPillButton(
                        text = strings.apply,
                        onClick = { onSelect(pickedYear, pickedMonth) },
                        selected = true,
                        modifier = Modifier.weight(1f),
                        testTag = "picker_apply"
                    )
                }
            }
        }
    }
}
