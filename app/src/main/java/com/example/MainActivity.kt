package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarSystem
import com.example.calendar.JalaliDate
import com.example.data.EventType
import com.example.data.PersonalEvent
import com.example.data.SettingsRepository
import com.example.ui.BanooViewModel
import com.example.ui.components.BackgroundPickerScreen
import com.example.ui.components.CalendarGrid
import com.example.ui.components.CitySelectorSheet
import com.example.ui.components.CompassScreen
import com.example.ui.components.Converter
import com.example.ui.components.GreetingCardMakerScreen
import com.example.ui.components.GreetingCardRenderer
import com.example.ui.components.HomeSummaryCard
import com.example.ui.components.MahnegarBottomBar
import com.example.ui.components.MahnegarPersistentBackground
import com.example.ui.components.MahnegarSplashOverlay
import com.example.ui.components.MainTab
import com.example.ui.components.NotesScreen
import com.example.ui.components.Occasions
import com.example.ui.components.OnboardingScreen
import com.example.ui.components.PersonalEventDialog
import com.example.ui.components.PrayerWeatherScreen
import com.example.ui.components.QiblaCompassScreen
import com.example.ui.components.RoyalCalendarStage
import com.example.ui.components.RoyalMonthYearPickerDialog
import com.example.ui.components.SettingsScreen
import com.example.ui.components.ToolsScreen
import com.example.ui.components.UnsavedNoteConfirmDialog
import com.example.ui.components.WidgetPreviewScreen
import com.example.ui.theme.BanooRoyalTheme
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.MahnegarThemes
import com.example.weather.WeatherUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object BanooRoutes {
    const val HOME = "home"
    const val CONVERTER = "converter"
    const val OCCASIONS = "occasions"
    const val WIDGET_PREVIEW = "widget_preview"
    const val BACKGROUNDS = "backgrounds"
    const val QIBLA = "qibla"
    const val COMPASS = "compass"
    const val CARD_MAKER = "card_maker"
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
                        viewModel.onAppForegrounded()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            BanooRoyalTheme(
                themeTokens = activeTheme,
                textScale = settings.textScale.factor,
                reduceMotion = effectiveReduceMotion,
                language = settings.language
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
    val notesMap by viewModel.notesMap.collectAsStateWithLifecycle()
    val eventsList by viewModel.eventsList.collectAsStateWithLifecycle()
    val locationFeedback by viewModel.locationFeedback.collectAsStateWithLifecycle()
    val resolvedCountdowns by viewModel.resolvedCountdowns.collectAsStateWithLifecycle()
    val nearestCountdown = remember(resolvedCountdowns) { resolvedCountdowns.firstOrNull() }
    val widgetCountdownLine = remember(settings, resolvedCountdowns) {
        viewModel.nearestWidgetCountdownLine(settings, resolvedCountdowns)
    }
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

    var activeTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var requestedImmersive by remember { mutableStateOf(false) }
    var showCitySelector by remember { mutableStateOf(false) }
    var isEventDialogOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<PersonalEvent?>(null) }

    var cardPresetType by remember { mutableStateOf(EventType.BIRTHDAY) }
    var cardPresetRecipient by remember { mutableStateOf("") }
    var cardPresetDateLine by remember { mutableStateOf<String?>(null) }

    var noteDraft by remember(calState.selectedJdn, calState.selectedDayDetail.noteText) {
        mutableStateOf(calState.selectedDayDetail.noteText)
    }
    var focusNoteNonce by remember { mutableIntStateOf(0) }
    var pendingUnsavedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val hasUnsavedNote = noteDraft != calState.selectedDayDetail.noteText
    val guardUnsavedNote: (() -> Unit) -> Unit = { action ->
        if (hasUnsavedNote) pendingUnsavedAction = action else action()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BanooRoutes.HOME
    val isOnHomeRoute = currentRoute == BanooRoutes.HOME
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showBottomBar = settings.hasCompletedOnboarding && isOnHomeRoute && !imeOpen

    BackHandler(enabled = settings.hasCompletedOnboarding && isOnHomeRoute && activeTab != MainTab.TODAY) {
        guardUnsavedNote { activeTab = MainTab.TODAY }
    }

    LaunchedEffect(shortcutAction, shortcutNonce) {
        when (shortcutAction) {
            "com.example.mahnegar.ACTION_TODAY" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
                activeTab = MainTab.TODAY
            }
            "com.example.mahnegar.ACTION_ADD_EVENT" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
                activeTab = MainTab.NOTES
                editingEvent = null
                isEventDialogOpen = true
            }
            "com.example.mahnegar.ACTION_ADD_NOTE" -> {
                viewModel.jumpToToday()
                navController.popBackStack(BanooRoutes.HOME, inclusive = false)
                activeTab = MainTab.NOTES
                focusNoteNonce++
            }
        }
    }

    val enterFullscreenIfNeeded = remember(context) {
        {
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
    }

    val showToastMessage: (String) -> Unit = remember(snackbarHostState, scope) {
        { msg ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val shareTodayImage: () -> Unit = remember(viewModel, context, scope) {
        {
            scope.launch {
                val detail = viewModel.calendarState.value.selectedDayDetail
                val curSettings = viewModel.settings.value
                val bmp = withContext(Dispatchers.Default) {
                    GreetingCardRenderer.renderTodayInfoCardBitmap(context, detail, curSettings)
                }
                val chooserTitle = when (curSettings.language) {
                    AppLanguage.PERSIAN -> "اشتراک‌گذاری تصویر امروز"
                    AppLanguage.ARABIC -> "مشاركة بطاقة اليوم"
                    AppLanguage.ENGLISH -> "Share Today's Summary"
                }
                GreetingCardRenderer.shareBitmapViaChooser(context, bmp, "mahnegar_today", chooserTitle)
                bmp.recycle()
            }
        }
    }

    val onPrevMonth = remember(viewModel) { { viewModel.previousMonth() } }
    val onNextMonth = remember(viewModel) { { viewModel.nextMonth() } }
    val onOpenMonthPicker = remember(viewModel) { { viewModel.openMonthPicker() } }
    val onRefreshWeather = remember(viewModel) { { viewModel.refreshWeather(force = true) } }
    val onSaveNoteCb = remember(viewModel) { { d: JalaliDate, t: String -> viewModel.saveNote(d, t) } }
    val onDeleteNoteCb = remember(viewModel) { { d: JalaliDate -> viewModel.deleteNote(d) } }
    val onDeleteEventCb = remember(viewModel) { { id: String -> viewModel.deletePersonalEvent(id) } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                MahnegarBottomBar(
                    activeTab = activeTab,
                    language = settings.language,
                    onSelectTab = { target ->
                        if (target != activeTab) {
                            guardUnsavedNote { activeTab = target }
                        }
                    }
                )
            }
        },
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
    ) { innerPadding ->
        val bottomBarPadding = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            MahnegarPersistentBackground(
                language = settings.language,
                reduceMotion = effectiveReduceMotion,
                showHotspotHint = !settings.hasSeenHotspotHint,
                onHotspotInteracted = { viewModel.markHotspotHintSeen() }
            )

            if (!settings.hasCompletedOnboarding) {
                OnboardingScreen(
                    initialLanguage = settings.language,
                    initialCalendarType = settings.calendarType,
                    todayJdn = calState.todayJdn,
                    reduceMotion = effectiveReduceMotion,
                    onSelectLanguage = { viewModel.setLanguage(it) },
                    onComplete = { lang, cal -> viewModel.completeOnboarding(lang, cal) }
                )
            } else {
                NavHost(
                    navController = navController,
                    startDestination = BanooRoutes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomBarPadding),
                    enterTransition = {
                        if (effectiveReduceMotion) EnterTransition.None else fadeIn(tween(180))
                    },
                    exitTransition = {
                        if (effectiveReduceMotion) ExitTransition.None else fadeOut(tween(150))
                    }
                ) {
                    composable(BanooRoutes.HOME) {
                        when (activeTab) {
                            MainTab.TODAY -> {
                                RoyalCalendarStage(
                                    language = settings.language,
                                    bottomBarPadding = 0.dp,
                                    onFirstTapFullscreen = enterFullscreenIfNeeded,
                                    onHotspotInteracted = { viewModel.markHotspotHintSeen() },
                                    onBowSettingsTap = {
                                        guardUnsavedNote { activeTab = MainTab.SETTINGS }
                                    },
                                    bottomInfoPanel = { contentWidthDp, _ ->
                                        val cqw = contentWidthDp / 100f
                                        HomeSummaryCard(
                                            detail = calState.selectedDayDetail,
                                            settings = settings,
                                            selectedForecast = forecastMap[calState.selectedJdn],
                                            nearestCountdown = nearestCountdown,
                                            cqw = cqw,
                                            onOpenCitySelector = { showCitySelector = true },
                                            onOpenPrayerWeather = {
                                                guardUnsavedNote { activeTab = MainTab.PRAYER_WEATHER }
                                            },
                                            onOpenOccasions = {
                                                guardUnsavedNote { navController.navigate(BanooRoutes.OCCASIONS) }
                                            },
                                            onOpenNotesTab = {
                                                guardUnsavedNote { activeTab = MainTab.NOTES }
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
                                        onPreviousMonth = onPrevMonth,
                                        onNextMonth = onNextMonth,
                                        onMonthTitleClick = onOpenMonthPicker,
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
                                            guardUnsavedNote { viewModel.jumpToDate(day.jdn) }
                                        }
                                    )
                                }
                            }

                            MainTab.PRAYER_WEATHER -> {
                                PrayerWeatherScreen(
                                    detail = calState.selectedDayDetail,
                                    todayJdn = calState.todayJdn,
                                    settings = settings,
                                    weatherState = weatherState,
                                    forecastMap = forecastMap,
                                    reduceMotion = effectiveReduceMotion,
                                    bottomBarPadding = 0.dp,
                                    onSelectWeatherDay = { targetJdn ->
                                        enterFullscreenIfNeeded()
                                        guardUnsavedNote { viewModel.jumpToDate(targetJdn) }
                                    },
                                    onRefreshWeather = onRefreshWeather,
                                    onOpenCitySelector = { showCitySelector = true }
                                )
                            }

                            MainTab.TOOLS -> {
                                ToolsScreen(
                                    settings = settings,
                                    todayJdn = calState.todayJdn,
                                    bottomBarPadding = 0.dp,
                                    onOpenConverter = { navController.navigate(BanooRoutes.CONVERTER) },
                                    onOpenQibla = { navController.navigate(BanooRoutes.QIBLA) },
                                    onOpenCompass = { navController.navigate(BanooRoutes.COMPASS) },
                                    onOpenOccasions = { navController.navigate(BanooRoutes.OCCASIONS) },
                                    onOpenCardMaker = {
                                        cardPresetType = EventType.BIRTHDAY
                                        cardPresetRecipient = ""
                                        cardPresetDateLine = CalendarSystem.formatFullDate(
                                            settings.calendarType,
                                            calState.selectedJdn,
                                            settings.language
                                        )
                                        navController.navigate(BanooRoutes.CARD_MAKER)
                                    },
                                    onShareTodayImage = shareTodayImage,
                                    onOpenWidgetPreview = { navController.navigate(BanooRoutes.WIDGET_PREVIEW) }
                                )
                            }

                            MainTab.NOTES -> {
                                NotesScreen(
                                    detail = calState.selectedDayDetail,
                                    todayJdn = calState.todayJdn,
                                    settings = settings,
                                    notesMap = notesMap,
                                    eventsList = eventsList,
                                    noteDraft = noteDraft,
                                    focusNoteNonce = focusNoteNonce,
                                    reduceMotion = effectiveReduceMotion,
                                    bottomBarPadding = 0.dp,
                                    onNoteDraftChange = { noteDraft = it },
                                    onSaveNote = onSaveNoteCb,
                                    onDeleteNote = onDeleteNoteCb,
                                    onOpenAddEvent = {
                                        editingEvent = null
                                        isEventDialogOpen = true
                                    },
                                    onOpenEditEvent = { ev ->
                                        editingEvent = ev
                                        isEventDialogOpen = true
                                    },
                                    onDeleteEvent = onDeleteEventCb,
                                    onOpenCardMaker = { evType, recipient, dateLine ->
                                        cardPresetType = evType
                                        cardPresetRecipient = recipient
                                        cardPresetDateLine = dateLine
                                        guardUnsavedNote { navController.navigate(BanooRoutes.CARD_MAKER) }
                                    },
                                    onSelectSavedDate = { jdn ->
                                        guardUnsavedNote {
                                            viewModel.jumpToDate(jdn)
                                            activeTab = MainTab.TODAY
                                        }
                                    }
                                )
                            }

                            MainTab.SETTINGS -> {
                                SettingsScreen(
                                    settings = settings,
                                    reduceMotion = effectiveReduceMotion,
                                    bottomBarPadding = 0.dp,
                                    onOpenBackgroundPicker = { navController.navigate(BanooRoutes.BACKGROUNDS) },
                                    onOpenCitySelector = { showCitySelector = true },
                                    onSetStatusNotification = { viewModel.setStatusNotificationEnabled(it) },
                                    onSetNotifications = { viewModel.setNotificationsEnabled(it) },
                                    onOpenWidgetPreview = { navController.navigate(BanooRoutes.WIDGET_PREVIEW) },
                                    onSetTextScale = { viewModel.setTextScale(it) },
                                    onSetShowWeatherOnGrid = { viewModel.setShowWeatherOnGrid(it) },
                                    onSetLanguage = { viewModel.setLanguage(it) },
                                    onSetCalendarType = { viewModel.setCalendarType(it) },
                                    onSetGregorianWeekStart = { viewModel.setGregorianWeekStart(it) },
                                    onSetAutoWeeklyBackup = { viewModel.setAutoWeeklyBackupEnabled(it) },
                                    onExportBackupJson = { viewModel.exportBackupJson() },
                                    onParseBackupJson = { viewModel.parseAndValidateBackup(it) },
                                    onApplyBackup = { payload, merge, done -> viewModel.applyBackup(payload, merge, done) },
                                    onShowFeedback = showToastMessage
                                )
                            }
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
                            todayJalali = calState.todayJalali,
                            upcomingOccasions = viewModel.getUpcomingOccasions(),
                            monthOccasions = viewModel.getMonthOccasions(calState.displayedYear, calState.displayedMonth),
                            resolvedCountdowns = resolvedCountdowns,
                            isOccasionPinned = { viewModel.isOccasionPinned(it) },
                            onToggleOccasionPin = { viewModel.toggleOccasionCountdown(it) },
                            onAddCustomCountdown = { viewModel.addCustomCountdown(it) },
                            onRemoveCountdown = { viewModel.removeCountdown(it) },
                            onSelectDate = { targetJdn ->
                                viewModel.jumpToDate(targetJdn)
                                activeTab = MainTab.TODAY
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BanooRoutes.WIDGET_PREVIEW) {
                        WidgetPreviewScreen(
                            todayDetail = viewModel.todayDetail(),
                            settings = settings,
                            pinnedCountdownLine = widgetCountdownLine,
                            onSetWidgetStyle = { viewModel.setWidgetStyle(it) },
                            onSetWidgetCustomColor = { viewModel.setWidgetCustomColorArgb(it) },
                            onSetWidgetOpacity = { viewModel.setWidgetOpacityPercent(it) },
                            onSetWidgetCornerSize = { viewModel.setWidgetCornerSize(it) },
                            onSetWidgetTextScale = { viewModel.setWidgetTextScale(it) },
                            onSetShowCountdownInWidget = { viewModel.setShowCountdownInWidget(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BanooRoutes.BACKGROUNDS) {
                        BackgroundPickerScreen(
                            settings = settings,
                            onSelectTheme = { picked ->
                                viewModel.setSelectedThemeId(picked.id)
                                val msg = when (settings.language) {
                                    AppLanguage.PERSIAN -> "پس‌زمینه تغییر کرد ✓"
                                    AppLanguage.ARABIC -> "تم تغيير الخلفية ✓"
                                    AppLanguage.ENGLISH -> "Background updated ✓"
                                }
                                showToastMessage(msg)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BanooRoutes.QIBLA) {
                        QiblaCompassScreen(
                            settings = settings,
                            hasSeenGuide = settings.hasSeenQiblaGuide,
                            onSetGuideSeen = { seen -> viewModel.setQiblaGuideSeen(seen) },
                            onRequestGps = { viewModel.detectDeviceLocation() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BanooRoutes.COMPASS) {
                        CompassScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BanooRoutes.CARD_MAKER) {
                        GreetingCardMakerScreen(
                            settings = settings,
                            selectedDayDetail = calState.selectedDayDetail,
                            initialEventType = cardPresetType,
                            initialRecipient = cardPresetRecipient,
                            initialDateLine = cardPresetDateLine,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                if (calState.isMonthPickerOpen) {
                    RoyalMonthYearPickerDialog(
                        calendarType = calState.calendarType,
                        currentYear = calState.displayedYear,
                        currentMonth = calState.displayedMonth,
                        digitStyle = settings.digitStyle,
                        language = settings.language,
                        onDismiss = { viewModel.closeMonthPicker() },
                        onSelect = { y, m -> viewModel.setMonthYear(y, m) }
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
                        onSaveManualCoordinates = { lat, lon -> viewModel.setManualCoordinates(lat, lon) },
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

                pendingUnsavedAction?.let { action ->
                    UnsavedNoteConfirmDialog(
                        language = settings.language,
                        onDismiss = { pendingUnsavedAction = null },
                        onDiscard = {
                            noteDraft = calState.selectedDayDetail.noteText
                            pendingUnsavedAction = null
                            action()
                        },
                        onSave = {
                            viewModel.saveNote(calState.selectedDayDetail.cell.jalali, noteDraft)
                            pendingUnsavedAction = null
                            action()
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showSplash && settings.hasCompletedOnboarding,
                enter = EnterTransition.None,
                exit = fadeOut(tween(durationMillis = if (effectiveReduceMotion) 0 else 280))
            ) {
                MahnegarSplashOverlay(language = settings.language)
            }
        }
    }
}
