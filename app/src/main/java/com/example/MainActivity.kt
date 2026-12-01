package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.PersonalEvent
import com.example.data.SettingsRepository
import com.example.ui.BanooViewModel
import com.example.ui.components.BackgroundPickerScreen
import com.example.ui.components.CalendarGrid
import com.example.ui.components.CitySelectorSheet
import com.example.ui.components.Converter
import com.example.ui.components.DayInfoPanel
import com.example.ui.components.MahnegarPersistentBackground
import com.example.ui.components.Occasions
import com.example.ui.components.PersonalEventDialog
import com.example.ui.components.RoyalCalendarStage
import com.example.ui.components.RoyalMonthYearPickerDialog
import com.example.ui.components.RoyalPillButton
import com.example.ui.components.SettingsDrawerOverlay
import com.example.ui.components.ThemedCard
import com.example.ui.components.WidgetPreviewScreen
import com.example.ui.theme.BanooRoyalTheme
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.MahnegarThemes
import com.example.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object BanooRoutes {
    const val HOME = "home"
    const val CONVERTER = "converter"
    const val OCCASIONS = "occasions"
    const val WIDGET_PREVIEW = "widget_preview"
    const val BACKGROUNDS = "backgrounds"
}

class MainActivity : ComponentActivity() {
    private var launchActionState by mutableStateOf<String?>(null)
    private var launchActionNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        launchActionState = intent?.action
        setContent {
            val viewModel: BanooViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activeTheme = remember(settings.selectedThemeId) {
                MahnegarThemes.byId(settings.selectedThemeId)
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            var effectiveReduceMotion by remember {
                mutableStateOf(SettingsRepository.isSystemReducedMotion(this@MainActivity))
            }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        effectiveReduceMotion = SettingsRepository.isSystemReducedMotion(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            BanooRoyalTheme(
                themeTokens = activeTheme,
                textScale = settings.textScale.factor,
                reduceMotion = effectiveReduceMotion
            ) {
                BanooApp(
                    viewModel = viewModel,
                    effectiveReduceMotion = effectiveReduceMotion,
                    shortcutAction = launchActionState,
                    shortcutNonce = launchActionNonce
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchActionState = intent.action
        launchActionNonce++
    }
}

@Composable
fun BanooApp(
    viewModel: BanooViewModel = viewModel(),
    effectiveReduceMotion: Boolean = false,
    shortcutAction: String? = null,
    shortcutNonce: Int = 0
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val calState by viewModel.calendarState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val locationFeedback by viewModel.locationFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val forecastMap = remember(weatherState) {
        (weatherState as? WeatherUiState.Ready)?.snapshot?.days?.associateBy { it.jdn }.orEmpty()
    }

    val theme = LocalMahnegarTheme.current
    var showSplash by remember { mutableStateOf(!effectiveReduceMotion) }
    LaunchedEffect(effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            showSplash = false
        } else {
            delay(380L)
            showSplash = false
        }
    }
    var requestedImmersive by remember { mutableStateOf(false) }
    var showCitySelector by remember { mutableStateOf(false) }
    var isSettingsDrawerOpen by remember { mutableStateOf(false) }

    // Personal Event dialog state
    var isEventDialogOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<PersonalEvent?>(null) }

    // Controlled daily note draft + unsaved confirmation guard
    var noteDraft by remember(calState.selectedJdn, calState.selectedDayDetail.noteText) {
        mutableStateOf(calState.selectedDayDetail.noteText)
    }
    var focusNoteNonce by remember { mutableIntStateOf(0) }
    var pendingUnsavedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val hasUnsavedNote = noteDraft != calState.selectedDayDetail.noteText
    val guardUnsavedNote: (() -> Unit) -> Unit = { action ->
        if (hasUnsavedNote) {
            pendingUnsavedAction = action
        } else {
            action()
        }
    }

    LaunchedEffect(shortcutAction, shortcutNonce) {
        when (shortcutAction) {
            "com.example.mahnegar.ACTION_TODAY" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
            }
            "com.example.mahnegar.ACTION_ADD_EVENT" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
                editingEvent = null
                isEventDialogOpen = true
            }
            "com.example.mahnegar.ACTION_ADD_NOTE" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
                focusNoteNonce++
            }
        }
    }

    val enterFullscreenIfNeeded = {
        if (!requestedImmersive) {
            requestedImmersive = true
            val activity = context as? Activity
            activity?.window?.let { win ->
                val controller = WindowCompat.getInsetsController(win, win.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val showToastMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = theme.toastBg,
                    contentColor = theme.textPrimary,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Mounted once at root outside NavHost so returning from any route never flashes/reloads
            MahnegarPersistentBackground(
                language = settings.language,
                reduceMotion = effectiveReduceMotion,
                showHotspotHint = !settings.hasSeenHotspotHint,
                onHotspotInteracted = { viewModel.markHotspotHintSeen() }
            )

            NavHost(
                navController = navController,
                startDestination = BanooRoutes.HOME,
                enterTransition = {
                    if (effectiveReduceMotion) EnterTransition.None else fadeIn(tween(180))
                },
                exitTransition = {
                    if (effectiveReduceMotion) ExitTransition.None else fadeOut(tween(150))
                }
            ) {
                composable(BanooRoutes.HOME) {
                    RoyalCalendarStage(
                        language = settings.language,
                        onFirstTapFullscreen = enterFullscreenIfNeeded,
                        onHotspotInteracted = { viewModel.markHotspotHintSeen() },
                        onBowSettingsTap = {
                            isSettingsDrawerOpen = true
                        },
                        onHeartPillowTap = {
                            guardUnsavedNote { navController.navigate(BanooRoutes.CONVERTER) }
                        },
                        onGiftBoxTap = {
                            guardUnsavedNote { navController.navigate(BanooRoutes.OCCASIONS) }
                        },
                        showBottomNav = settings.showBottomNav,
                        onTodayNav = {
                            guardUnsavedNote { viewModel.jumpToToday() }
                        },
                        onSettingsNav = {
                            isSettingsDrawerOpen = true
                        },
                        bottomInfoPanel = { contentWidthDp, _ ->
                            val cqw = contentWidthDp / 100f
                            DayInfoPanel(
                                detail = calState.selectedDayDetail,
                                todayJdn = calState.todayJdn,
                                settings = settings,
                                weatherState = weatherState,
                                forecastMap = forecastMap,
                                noteDraft = noteDraft,
                                focusNoteNonce = focusNoteNonce,
                                cqw = cqw,
                                reduceMotion = effectiveReduceMotion,
                                onNoteDraftChange = { noteDraft = it },
                                onSelectWeatherDay = { targetJdn ->
                                    enterFullscreenIfNeeded()
                                    guardUnsavedNote { viewModel.jumpToDate(targetJdn) }
                                },
                                onRefreshWeather = { viewModel.refreshWeather(force = true) },
                                onOpenCitySelector = { showCitySelector = true },
                                onSaveNote = { date, text -> viewModel.saveNote(date, text) },
                                onDeleteNote = { date -> viewModel.deleteNote(date) },
                                onOpenAddEvent = {
                                    editingEvent = null
                                    isEventDialogOpen = true
                                },
                                onOpenEditEvent = { ev ->
                                    editingEvent = ev
                                    isEventDialogOpen = true
                                },
                                onDeleteEvent = { id -> viewModel.deletePersonalEvent(id) },
                                onOpenConverter = {
                                    guardUnsavedNote { navController.navigate(BanooRoutes.CONVERTER) }
                                },
                                onOpenOccasions = {
                                    guardUnsavedNote { navController.navigate(BanooRoutes.OCCASIONS) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    ) { contentWidthDp, stageHDp, statusBarTopDp ->
                        CalendarGrid(
                            state = calState,
                            settings = settings,
                            forecastMap = forecastMap,
                            stageWidthDp = contentWidthDp,
                            stageHeightDp = stageHDp,
                            statusBarTopDp = statusBarTopDp,
                            reduceMotion = effectiveReduceMotion,
                            onPreviousMonth = {
                                viewModel.previousMonth()
                            },
                            onNextMonth = {
                                viewModel.nextMonth()
                            },
                            onMonthTitleClick = {
                                viewModel.openMonthPicker()
                            },
                            onSelectedDateStripClick = {
                                guardUnsavedNote { navController.navigate(BanooRoutes.CONVERTER) }
                            },
                            onDayClick = { day ->
                                enterFullscreenIfNeeded()
                                if (day.jdn != calState.selectedJdn) {
                                    guardUnsavedNote { viewModel.selectDay(day.jdn) }
                                }
                            },
                            onAdjacentDayClick = { day ->
                                enterFullscreenIfNeeded()
                                guardUnsavedNote {
                                    viewModel.jumpToDate(day.jdn)
                                }
                            }
                        )
                    }
                }

                composable(BanooRoutes.CONVERTER) {
                    Converter(
                        settings = settings,
                        initialJdn = calState.selectedJdn,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(BanooRoutes.OCCASIONS) {
                    Occasions(
                        settings = settings,
                        displayedYear = calState.displayedYear,
                        displayedMonth = calState.displayedMonth,
                        upcomingOccasions = viewModel.getUpcomingOccasions(),
                        monthOccasions = viewModel.getMonthOccasions(calState.displayedYear, calState.displayedMonth),
                        onSelectDate = { targetJdn ->
                            viewModel.jumpToDate(targetJdn)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(BanooRoutes.WIDGET_PREVIEW) {
                    WidgetPreviewScreen(
                        todayDetail = viewModel.todayDetail(),
                        settings = settings,
                        onSetWidgetStyle = { viewModel.setWidgetStyle(it) },
                        onSetWidgetCustomColor = { viewModel.setWidgetCustomColorArgb(it) },
                        onSetWidgetOpacity = { viewModel.setWidgetOpacityPercent(it) },
                        onSetWidgetCornerSize = { viewModel.setWidgetCornerSize(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(BanooRoutes.BACKGROUNDS) {
                    BackgroundPickerScreen(
                        settings = settings,
                        onSelectTheme = { picked ->
                            viewModel.setSelectedThemeId(picked.id)
                            val msg = if (settings.language == AppLanguage.PERSIAN) {
                                "پس‌زمینه تغییر کرد ✓"
                            } else {
                                "Background updated ✓"
                            }
                            showToastMessage(msg)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Slide-in Themed Settings Drawer
            SettingsDrawerOverlay(
                isOpen = isSettingsDrawerOpen,
                settings = settings,
                reduceMotion = effectiveReduceMotion,
                onClose = { isSettingsDrawerOpen = false },
                onOpenBackgroundPicker = {
                    guardUnsavedNote { navController.navigate(BanooRoutes.BACKGROUNDS) }
                },
                onOpenCitySelector = { showCitySelector = true },
                onSetStatusNotification = { viewModel.setStatusNotificationEnabled(it) },
                onSetNotifications = { viewModel.setNotificationsEnabled(it) },
                onOpenWidgetPreview = {
                    guardUnsavedNote { navController.navigate(BanooRoutes.WIDGET_PREVIEW) }
                },
                onSetTextScale = { viewModel.setTextScale(it) },
                onSetShowWeatherOnGrid = { viewModel.setShowWeatherOnGrid(it) },
                onSetLanguage = { viewModel.setLanguage(it) },
                onSetShowBottomNav = { viewModel.setShowBottomNav(it) },
                onShowFeedback = showToastMessage
            )

            if (calState.isMonthPickerOpen) {
                RoyalMonthYearPickerDialog(
                    currentYear = calState.displayedYear,
                    currentMonth = calState.displayedMonth,
                    digitStyle = settings.digitStyle,
                    language = settings.language,
                    onDismiss = { viewModel.closeMonthPicker() },
                    onSelect = { y, m ->
                        viewModel.setMonthYear(y, m)
                    }
                )
            }

            if (showCitySelector) {
                CitySelectorSheet(
                    settings = settings,
                    locationFeedback = locationFeedback,
                    onClearLocationFeedback = { viewModel.clearLocationFeedback() },
                    onSelectCity = { city ->
                        viewModel.selectCity(city.id)
                        showCitySelector = false
                    },
                    onRequestGpsLocation = { viewModel.detectDeviceLocation() },
                    onSaveManualCoordinates = { lat, lon ->
                        viewModel.setManualCoordinates(lat, lon)
                    },
                    onDismiss = {
                        viewModel.clearLocationFeedback()
                        showCitySelector = false
                    }
                )
            }

            if (isEventDialogOpen) {
                PersonalEventDialog(
                    initialEvent = editingEvent,
                    defaultJalaliDate = calState.selectedDayDetail.cell.jalali,
                    settings = settings,
                    onSave = { event ->
                        viewModel.upsertPersonalEvent(event)
                        isEventDialogOpen = false
                        editingEvent = null
                    },
                    onDismiss = {
                        isEventDialogOpen = false
                        editingEvent = null
                    }
                )
            }

            // Unsaved note confirmation dialog («ذخیره شود؟»)
            pendingUnsavedAction?.let { action ->
                val isRtl = settings.language == AppLanguage.PERSIAN
                Dialog(onDismissRequest = { pendingUnsavedAction = null }) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        ThemedCard {
                            Text(
                                text = if (isRtl) "ذخیره شود؟" else "Save changes?",
                                fontFamily = EstedadFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = theme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isRtl) {
                                    "یادداشت این روز هنوز ذخیره نشده است. قبل از جابه‌جایی ذخیره شود؟"
                                } else {
                                    "You have unsaved changes to today's note. Save before leaving?"
                                },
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
                                        text = if (isRtl) "لغو تغییرات" else "Discard",
                                        selected = false,
                                        onClick = {
                                            noteDraft = calState.selectedDayDetail.noteText
                                            pendingUnsavedAction = null
                                            action()
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "unsaved_discard_button"
                                    )
                                    RoyalPillButton(
                                        text = if (isRtl) "ذخیره" else "Save",
                                        selected = true,
                                        onClick = {
                                            viewModel.saveNote(calState.selectedDayDetail.cell.jalali, noteDraft)
                                            pendingUnsavedAction = null
                                            action()
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "unsaved_save_button"
                                    )
                                }
                                RoyalPillButton(
                                    text = if (isRtl) "ماندن در این روز" else "Stay",
                                    selected = false,
                                    onClick = { pendingUnsavedAction = null },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "unsaved_cancel_button"
                                )
                            }
                        }
                    }
                }
            }
            // Clean Compose Splash Overlay on cold launch (auto-fades quickly, no tagline)
            androidx.compose.animation.AnimatedVisibility(
                visible = showSplash,
                enter = EnterTransition.None,
                exit = fadeOut(tween(durationMillis = if (effectiveReduceMotion) 0 else 280))
            ) {
                MahnegarSplashOverlay(language = settings.language)
            }
        }
    }
}

@Composable
private fun MahnegarSplashOverlay(language: AppLanguage) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0xFF2F6FE0),
                        androidx.compose.ui.graphics.Color(0xFF5C8DFF)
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
                contentDescription = if (language == AppLanguage.PERSIAN) AppConstants.APP_NAME_FA else AppConstants.APP_NAME_EN,
                modifier = Modifier.size(112.dp)
            )
            Text(
                text = if (language == AppLanguage.PERSIAN) AppConstants.APP_NAME_FA else AppConstants.APP_NAME_EN,
                fontFamily = EstedadFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
                color = androidx.compose.ui.graphics.Color.White
            )
        }
    }
}
