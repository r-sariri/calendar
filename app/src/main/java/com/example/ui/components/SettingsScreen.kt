package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarType
import com.example.calendar.WeekStartDay
import com.example.data.AutoBackupEntry
import com.example.data.BackupManager
import com.example.data.BackupParseResult
import com.example.data.InputSanitizer
import com.example.data.ParsedBackupPayload
import com.example.data.TextScale
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.notifications.NotificationDiagnosticStatus
import com.example.notifications.StatusWidgetNotifier
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.displayFontFamilyFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.runtime.LaunchedEffect
import com.example.calendar.CalendarSystem

/**
 * Full-screen Settings tab (Tab 5) organized into 7 clean themed cards:
 * 1. Language & Calendar Type
 * 2. Background Theme
 * 3. City
 * 4. Notifications & Widget
 * 5. Display (collapsible, collapsed by default; local-draft slider commits on drag end)
 * 6. Backup & Restore (collapsible, collapsed by default)
 * 7. About & Privacy Policy
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    reduceMotion: Boolean,
    bottomBarPadding: Dp,
    onOpenBackgroundPicker: () -> Unit,
    onOpenCitySelector: () -> Unit,
    onSetStatusNotification: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onOpenWidgetPreview: () -> Unit,
    onSetTextScale: (TextScale) -> Unit,
    onSetShowWeatherOnGrid: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetCalendarType: (CalendarType) -> Unit = {},
    onSetGregorianWeekStart: (WeekStartDay) -> Unit = {},
    onSetAutoWeeklyBackup: (Boolean) -> Unit = {},
    onExportBackupJson: () -> String = { "" },
    onParseBackupJson: (String) -> BackupParseResult = {
        BackupParseResult.Invalid(BackupParseResult.Reason.MALFORMED_JSON)
    },
    onApplyBackup: (ParsedBackupPayload, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onShowFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val theme = LocalMahnegarTheme.current
    val scope = rememberCoroutineScope()
    val lang = settings.language
    val strings = AppStrings.forLanguage(lang)
    val isRtl = lang.isRtl
    val displayFont = displayFontFamilyFor(lang)

    var notifRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifStatus: NotificationDiagnosticStatus = remember(
        context,
        settings.statusNotificationEnabled,
        settings.notificationsEnabled,
        notifRefreshTick
    ) {
        StatusWidgetNotifier.inspectStatus(context, settings)
    }

    var notifFeedback by remember { mutableStateOf<String?>(null) }
    var notifFeedbackIsError by remember { mutableStateOf(false) }
    var offerOpenOsNotifSettings by remember { mutableStateOf(false) }
    var pendingPermissionTarget by remember { mutableStateOf<String?>(null) }
    var showPermissionExplanation by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    var displayExpanded by rememberSaveable { mutableStateOf(false) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }

    // Local draft state for smooth slider dragging; commits to DataStore ONLY in onValueChangeFinished
    var draftTextScaleIndex by remember(settings.textScale) {
        mutableIntStateOf(settings.textScale.stepIndex)
    }

    var backupStatusMsg by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }
    var pendingRestorePayload by remember { mutableStateOf<ParsedBackupPayload?>(null) }
    var backupSavedDialogMsg by remember { mutableStateOf<String?>(null) }
    var backupSavedShareUri by remember { mutableStateOf<Uri?>(null) }
    var pendingExportFileName by remember { mutableStateOf("mahnegar-backup.json") }
    var autoBackups by remember { mutableStateOf<List<AutoBackupEntry>>(emptyList()) }
    var autoBackupRefreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(backupExpanded, settings.autoWeeklyBackupEnabled, notifRefreshTick, autoBackupRefreshNonce) {
        if (settings.autoWeeklyBackupEnabled) {
            delay(150L)
        }
        autoBackups = withContext(Dispatchers.IO) {
            BackupManager.listAutoBackups(context)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val fileName = pendingExportFileName
            scope.launch {
                val json = onExportBackupJson()
                val exportOutcome = withContext(Dispatchers.IO) {
                    val ok = runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: return@runCatching false
                        true
                    }.getOrDefault(false)
                    if (!ok) return@withContext null
                    val loc = BackupManager.resolveDocumentDisplayLocation(context, uri, fileName)
                    val shareUri = BackupManager.writeShareableBackupCopy(context, fileName, json)
                    loc to shareUri
                }
                if (exportOutcome != null) {
                    backupStatusMsg = null
                    backupStatusIsError = false
                    backupSavedShareUri = exportOutcome.second
                    backupSavedDialogMsg = strings.backupSavedDialogPickedMsg(exportOutcome.first)
                } else {
                    val msg = strings.backupSaveFailed
                    backupStatusMsg = msg
                    backupStatusIsError = true
                    onShowFeedback(msg)
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    readBoundedText(context, uri, InputSanitizer.MAX_IMPORT_BYTES)
                }
                if (readResult == null) {
                    val msg = strings.backupFileUnreadable
                    backupStatusMsg = msg
                    backupStatusIsError = true
                    onShowFeedback(msg)
                    return@launch
                }
                if (readResult.tooLarge) {
                    val msg = strings.backupTooLarge
                    backupStatusMsg = msg
                    backupStatusIsError = true
                    onShowFeedback(msg)
                    return@launch
                }
                when (val parsed = onParseBackupJson(readResult.text)) {
                    is BackupParseResult.Valid -> {
                        backupStatusMsg = null
                        backupStatusIsError = false
                        pendingRestorePayload = parsed.payload
                    }
                    is BackupParseResult.Invalid -> {
                        val msg = strings.backupErrorReason(parsed.reason)
                        backupStatusMsg = msg
                        backupStatusIsError = true
                        onShowFeedback(msg)
                    }
                }
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifRefreshTick++
        if (granted) {
            offerOpenOsNotifSettings = false
            when (pendingPermissionTarget) {
                "status" -> {
                    onSetStatusNotification(true)
                    val msg = when (lang) {
                        AppLanguage.PERSIAN -> "اعلان مداوم تاریخ و اوقات شرعی فعال شد ✓"
                        AppLanguage.ARABIC -> "تم تفعيل الإشعار الدائم للتاريخ والمواقيت ✓"
                        AppLanguage.ENGLISH -> "Ongoing status notification enabled ✓"
                    }
                    notifFeedback = msg
                    notifFeedbackIsError = false
                    onShowFeedback(msg)
                }
                "alarm" -> {
                    onSetNotifications(true)
                    val msg = when (lang) {
                        AppLanguage.PERSIAN -> "هشدار اذان و یادآوری‌ها فعال شد ✓"
                        AppLanguage.ARABIC -> "تم تفعيل تنبيهات الأذان والمناسبات ✓"
                        AppLanguage.ENGLISH -> "Prayer & event alerts enabled ✓"
                    }
                    notifFeedback = msg
                    notifFeedbackIsError = false
                    onShowFeedback(msg)
                }
            }
        } else {
            val activity = context.findActivity()
            val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
            offerOpenOsNotifSettings = permanentlyDenied || !notifStatus.osNotificationsEnabled
            val msg = if (offerOpenOsNotifSettings) {
                when (lang) {
                    AppLanguage.PERSIAN -> "مجوز اعلان رد شده است؛ لطفاً از تنظیمات گوشی اجازه دهید."
                    AppLanguage.ARABIC -> "تم رفض إذن الإشعارات؛ يرجى تفعيله من إعدادات الجهاز."
                    AppLanguage.ENGLISH -> "Notification permission is blocked; please allow it in device settings."
                }
            } else {
                when (lang) {
                    AppLanguage.PERSIAN -> "مجوز اعلان صادر نشد."
                    AppLanguage.ARABIC -> "لم يتم منح إذن الإشعارات."
                    AppLanguage.ENGLISH -> "Notification permission was not granted."
                }
            }
            notifFeedback = msg
            notifFeedbackIsError = true
            onShowFeedback(msg)
        }
        pendingPermissionTarget = null
    }

    val requestNotificationThenRun: (String, () -> Unit) -> Unit = { target, action ->
        if (!notifStatus.osNotificationsEnabled && notifStatus.hasPostPermission) {
            val msg = when (lang) {
                AppLanguage.PERSIAN -> "اعلان‌های برنامه در تنظیمات گوشی خاموش است. لطفاً آن را فعال کنید."
                AppLanguage.ARABIC -> "إشعارات التطبيق معطلة في إعدادات الجهاز. يرجى تفعيلها."
                AppLanguage.ENGLISH -> "Notifications are turned off for this app in device settings."
            }
            notifFeedback = msg
            notifFeedbackIsError = true
            offerOpenOsNotifSettings = true
            onShowFeedback(msg)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingPermissionTarget = target
                showPermissionExplanation = true
            }
        } else {
            action()
        }
    }

    val changeChipText = when (lang) {
        AppLanguage.PERSIAN -> "تغییر ▾"
        AppLanguage.ARABIC -> "تغيير ▾"
        AppLanguage.ENGLISH -> "Change ▾"
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = bottomBarPadding + 16.dp
                    )
                    .testTag("settings_screen"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mahnegar_logo),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = strings.settingsTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = theme.backdropTextColor()
                    )
                }

                // 1) Language & Calendar Type
                SettingsSectionCard(title = strings.languageAndCalendarSection, language = lang) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SettingsSegmentChip(
                            text = "فارسی",
                            selected = settings.language == AppLanguage.PERSIAN,
                            onClick = { onSetLanguage(AppLanguage.PERSIAN) },
                            modifier = Modifier.weight(1f),
                            testTag = "lang_persian"
                        )
                        SettingsSegmentChip(
                            text = "العربية",
                            selected = settings.language == AppLanguage.ARABIC,
                            onClick = { onSetLanguage(AppLanguage.ARABIC) },
                            modifier = Modifier.weight(1f),
                            testTag = "lang_arabic"
                        )
                        SettingsSegmentChip(
                            text = "English",
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f),
                            testTag = "lang_english"
                        )
                    }

                    Text(
                        text = strings.calendarTypeLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalendarType.entries.forEach { calType ->
                            SettingsSegmentChip(
                                text = strings.calendarLabelShort(calType),
                                selected = settings.calendarType == calType,
                                onClick = { onSetCalendarType(calType) },
                                modifier = Modifier.weight(1f),
                                testTag = "cal_type_${calType.wire}"
                            )
                        }
                    }

                    if (settings.calendarType == CalendarType.GREGORIAN) {
                        Text(
                            text = strings.weekStartLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WeekStartDay.entries.forEach { day ->
                                SettingsSegmentChip(
                                    text = strings.weekStartLabel(day),
                                    selected = settings.gregorianWeekStart == day,
                                    onClick = { onSetGregorianWeekStart(day) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "week_start_${day.wire}"
                                )
                            }
                        }
                    }
                }

                // 2) Background Theme
                SettingsSectionCard(title = strings.backgroundSection, language = lang) {
                    val activeThumb = rememberLazyThemeThumb(theme.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.surfaceSoft)
                            .border(1.3.dp, theme.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenBackgroundPicker)
                            .testTag("settings_background_picker_button")
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.backdropColor)
                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (activeThumb != null) {
                                    Image(
                                        bitmap = activeThumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Wallpaper,
                                        contentDescription = null,
                                        tint = theme.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.currentBackgroundLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textMuted
                                )
                                Text(
                                    text = theme.localizedName(lang),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = theme.textPrimary
                                )
                            }
                        }
                        Text(
                            text = changeChipText,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.accent
                        )
                    }
                }

                // 3) City
                SettingsSectionCard(title = strings.prayerWeatherSection, language = lang) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.surfaceSoft)
                            .border(1.2.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenCitySelector)
                            .testTag("settings_my_city_button")
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = settings.activeLocationLabel(),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = theme.textPrimary
                            )
                        }
                        Text(
                            text = changeChipText,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.accent
                        )
                    }
                    Text(
                        text = strings.autoPrayerMethodNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted
                    )
                }

                // 4) Notifications & Widget
                SettingsSectionCard(title = strings.notificationsSection, language = lang) {
                    SettingsToggleRow(
                        title = strings.statusNotificationToggle,
                        checked = settings.statusNotificationEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                requestNotificationThenRun("status") {
                                    onSetStatusNotification(true)
                                    val msg = when (lang) {
                                        AppLanguage.PERSIAN -> "اعلان مداوم تاریخ و اوقات شرعی فعال شد ✓"
                                        AppLanguage.ARABIC -> "تم تفعيل الإشعار الدائم للتاريخ والمواقيت ✓"
                                        AppLanguage.ENGLISH -> "Ongoing status notification enabled ✓"
                                    }
                                    notifFeedback = msg
                                    notifFeedbackIsError = false
                                    offerOpenOsNotifSettings = false
                                    onShowFeedback(msg)
                                }
                            } else {
                                onSetStatusNotification(false)
                                notifFeedback = null
                            }
                        },
                        tag = "settings_status_notification_switch"
                    )

                    if (!notifStatus.canPostNotifications || notifStatus.statusChannelBlocked) {
                        Text(
                            text = strings.notificationBlockedHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.holiday,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .testTag("notification_permission_hint")
                        )
                    }

                    SettingsToggleRow(
                        title = strings.prayerAlertsToggle,
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                requestNotificationThenRun("alarm") {
                                    onSetNotifications(true)
                                    val msg = when (lang) {
                                        AppLanguage.PERSIAN -> "هشدار اذان و یادآوری‌ها فعال شد ✓"
                                        AppLanguage.ARABIC -> "تم تفعيل تنبيهات الأذان والمناسبات ✓"
                                        AppLanguage.ENGLISH -> "Prayer & event alerts enabled ✓"
                                    }
                                    notifFeedback = msg
                                    notifFeedbackIsError = false
                                    onShowFeedback(msg)
                                }
                            } else {
                                onSetNotifications(false)
                            }
                        },
                        tag = "settings_notifications_switch"
                    )

                    if (offerOpenOsNotifSettings || !notifStatus.osNotificationsEnabled || notifStatus.statusChannelBlocked) {
                        RoyalPillButton(
                            text = strings.openNotificationSettings,
                            selected = true,
                            onClick = { openAppNotificationSettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "open_os_notification_settings_button"
                        )
                    }

                    if (!notifFeedback.isNullOrBlank()) {
                        Text(
                            text = notifFeedback.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (notifFeedbackIsError) theme.holiday else SuccessMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notification_feedback_text")
                        )
                    }

                    Text(
                        text = when (lang) {
                            AppLanguage.PERSIAN ->
                                "برای به‌روزرسانی خودکار در پس‌زمینه، در گوشی‌های شیائومی/سامسونگ محدودیت باتری اپلیکیشن را روی «بدون محدودیت» بگذارید."
                            AppLanguage.ARABIC ->
                                "لضمان التحديث التلقائي في الخلفية على أجهزة شاومي وسامسونج، اضبط البطارية على «بدون قيود»."
                            AppLanguage.ENGLISH ->
                                "For reliable background updates, exclude ${AppConstants.APP_NAME_SHORT_EN} from battery optimization on Xiaomi/Samsung devices."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted
                    )

                    RoyalPillButton(
                        text = strings.widgetAddToHomeBtn,
                        selected = true,
                        onClick = onOpenWidgetPreview,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_widget_preview_button"
                    )
                }

                // 5) Display (collapsible, collapsed by default)
                CollapsibleSettingsSectionCard(
                    title = strings.displaySection,
                    expanded = displayExpanded,
                    onToggleExpand = { displayExpanded = !displayExpanded },
                    language = lang,
                    reduceMotion = reduceMotion,
                    headerTag = "settings_display_toggle"
                ) {
                    val draftTextScale = TextScale.fromStepIndex(draftTextScaleIndex)
                    val scaleLabel = when (draftTextScale) {
                        TextScale.SMALL -> strings.textSmall
                        TextScale.MEDIUM -> strings.textMedium
                        TextScale.LARGE -> strings.textLarge
                        TextScale.EXTRA_LARGE -> strings.textExtraLarge
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.textSizeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textPrimary
                        )
                        Text(
                            text = scaleLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.accent,
                            modifier = Modifier.testTag("text_scale_label")
                        )
                    }
                    Slider(
                        value = draftTextScaleIndex.toFloat(),
                        onValueChange = { raw ->
                            draftTextScaleIndex = raw.roundToInt().coerceIn(0, 3)
                        },
                        onValueChangeFinished = {
                            onSetTextScale(TextScale.fromStepIndex(draftTextScaleIndex))
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.accent,
                            activeTrackColor = theme.accent,
                            inactiveTrackColor = theme.panelBorder
                        ),
                        modifier = Modifier.testTag("text_scale_slider")
                    )

                    SettingsToggleRow(
                        title = strings.showWeatherGridToggle,
                        checked = settings.showWeatherOnGrid,
                        onCheckedChange = onSetShowWeatherOnGrid,
                        tag = "toggle_weather_grid"
                    )
                }

                // 6) Backup & Restore (collapsible, collapsed by default)
                CollapsibleSettingsSectionCard(
                    title = strings.backupSectionTitle,
                    expanded = backupExpanded,
                    onToggleExpand = { backupExpanded = !backupExpanded },
                    language = lang,
                    reduceMotion = reduceMotion,
                    headerTag = "settings_backup_toggle"
                ) {
                    if (BackupManager.isBackupOverdue(settings)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.holidaySoft)
                                .border(1.dp, theme.holiday.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("backup_overdue_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = theme.holiday,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.PERSIAN ->
                                        "بیش از ۳۰ روز از آخرین پشتیبان‌گیری گذشته است. بهتر است یک نسخه پشتیبان ذخیره کنید."
                                    AppLanguage.ARABIC ->
                                        "مرّ أكثر من ٣٠ يوماً على آخر نسخ احتياطي. يُنصح بتصدير نسخة جديدة."
                                    AppLanguage.ENGLISH ->
                                        "Over 30 days since your last backup. Export a fresh backup to keep your data safe."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary
                            )
                        }
                    }

                    val lastManualBackupFormatted = remember(
                        settings.lastBackupMillis,
                        settings.calendarType,
                        settings.language,
                        settings.digitStyle
                    ) {
                        formatBackupDateTime(settings.lastBackupMillis, settings)
                    }
                    Text(
                        text = strings.lastManualBackupLabel(lastManualBackupFormatted),
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_last_backup_label")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.buttonBg)
                                .clickable {
                                    val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    val fileName = "mahnegar-backup-$stamp.json"
                                    pendingExportFileName = fileName
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        scope.launch {
                                            val json = onExportBackupJson()
                                            val saved = withContext(Dispatchers.IO) {
                                                BackupManager.saveManualBackupToDownloads(context, fileName, json)
                                            }
                                            if (saved != null) {
                                                backupStatusMsg = null
                                                backupStatusIsError = false
                                                backupSavedShareUri = saved.shareUri
                                                backupSavedDialogMsg = strings.backupSavedDialogPublicMsg(saved.fileName)
                                            } else {
                                                exportBackupLauncher.launch(fileName)
                                            }
                                        }
                                    } else {
                                        exportBackupLauncher.launch(fileName)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("settings_export_backup_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = null,
                                tint = theme.buttonText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.exportBackupBtn,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = theme.buttonText
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.surfaceSoft)
                                .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("settings_restore_backup_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.restoreBackupBtn,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = theme.textPrimary
                            )
                        }
                    }

                    Text(
                        text = strings.restorePickHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_pick_hint")
                    )

                    if (!backupStatusMsg.isNullOrBlank()) {
                        Text(
                            text = backupStatusMsg.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (backupStatusIsError) theme.holiday else SuccessMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_status_text")
                        )
                    }

                    SettingsToggleRow(
                        title = strings.weeklyAutoBackupToggle,
                        checked = settings.autoWeeklyBackupEnabled,
                        onCheckedChange = { enabled ->
                            onSetAutoWeeklyBackup(enabled)
                            autoBackupRefreshNonce++
                        },
                        tag = "settings_auto_backup_switch"
                    )

                    Text(
                        text = strings.weeklyAutoBackupNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted,
                        modifier = Modifier.testTag("weekly_auto_backup_note")
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.surfaceSoft)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .padding(10.dp)
                            .testTag("auto_backups_section"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.autoBackupsListTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = theme.textPrimary
                        )
                        if (autoBackups.isEmpty()) {
                            Text(
                                text = strings.autoBackupsEmpty,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textMuted,
                                modifier = Modifier.testTag("auto_backups_empty")
                            )
                        } else {
                            autoBackups.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.cardBg)
                                        .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("auto_backup_item_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = formatBackupDateTime(entry.timestampMillis, settings),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = BackupManager.formatFileSize(
                                                bytes = entry.sizeBytes,
                                                language = lang,
                                                digitStyle = settings.digitStyle
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.textMuted
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(theme.accentSoft)
                                            .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                scope.launch {
                                                    val raw = withContext(Dispatchers.IO) {
                                                        BackupManager.readAutoBackupText(entry.file)
                                                    }
                                                    if (raw == null) {
                                                        val msg = strings.backupFileUnreadable
                                                        backupStatusMsg = msg
                                                        backupStatusIsError = true
                                                        onShowFeedback(msg)
                                                    } else {
                                                        when (val parsed = onParseBackupJson(raw)) {
                                                            is BackupParseResult.Valid -> {
                                                                backupStatusMsg = null
                                                                backupStatusIsError = false
                                                                pendingRestorePayload = parsed.payload
                                                            }
                                                            is BackupParseResult.Invalid -> {
                                                                val msg = strings.backupErrorReason(parsed.reason)
                                                                backupStatusMsg = msg
                                                                backupStatusIsError = true
                                                                onShowFeedback(msg)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("auto_backup_restore_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.restoreShortBtn,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = theme.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7) About & Privacy Policy
                ThemedCard(showAccentDivider = false) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mahnegar_logo),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = strings.aboutNameFull,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp,
                            color = theme.accent
                        )
                        Text(
                            text = strings.versionPrefix(
                                CalendarMath.formatDigits(AppConstants.APP_VERSION, settings.digitStyle)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.surfaceSoft)
                                .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                .clickable { showPrivacyPolicy = true }
                                .testTag("settings_privacy_policy_button")
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.privacyPolicyBtn,
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.accent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPermissionExplanation) {
        Dialog(onDismissRequest = { showPermissionExplanation = false }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                ThemedCard {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.notificationPermissionTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.notificationPermissionBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.notNow,
                            selected = false,
                            onClick = {
                                pendingPermissionTarget = null
                                showPermissionExplanation = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        RoyalPillButton(
                            text = strings.continueBtn,
                            selected = true,
                            onClick = {
                                showPermissionExplanation = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "confirm_notif_permission_explain"
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(
            language = lang,
            onDismiss = { showPrivacyPolicy = false }
        )
    }

    pendingRestorePayload?.let { payload ->
        Dialog(onDismissRequest = { pendingRestorePayload = null }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                ThemedCard(modifier = Modifier.testTag("restore_backup_confirm_dialog")) {
                    Text(
                        text = strings.restoreDialogTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val notesStr = CalendarMath.formatInt(payload.notesCount, settings.digitStyle)
                    val eventsStr = CalendarMath.formatInt(payload.eventsCount, settings.digitStyle)
                    val cdsStr = CalendarMath.formatInt(payload.countdownsCount, settings.digitStyle)
                    Text(
                        text = strings.restoreDialogSummary(notesStr, eventsStr, cdsStr),
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.restoreMergeBtn,
                            selected = true,
                            onClick = {
                                val target = payload
                                pendingRestorePayload = null
                                onApplyBackup(target, true) {
                                    val msg = strings.restoreMergeSuccess
                                    backupStatusMsg = msg
                                    backupStatusIsError = false
                                    onShowFeedback(msg)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "restore_merge_button"
                        )
                        RoyalPillButton(
                            text = strings.restoreReplaceBtn,
                            selected = false,
                            onClick = {
                                val target = payload
                                pendingRestorePayload = null
                                onApplyBackup(target, false) {
                                    val msg = strings.restoreReplaceSuccess
                                    backupStatusMsg = msg
                                    backupStatusIsError = false
                                    onShowFeedback(msg)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "restore_replace_button"
                        )
                        RoyalPillButton(
                            text = strings.cancel,
                            selected = false,
                            onClick = { pendingRestorePayload = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    backupSavedDialogMsg?.let { dialogMsg ->
        Dialog(onDismissRequest = {
            backupSavedDialogMsg = null
            backupSavedShareUri = null
        }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                ThemedCard(modifier = Modifier.testTag("backup_saved_dialog")) {
                    Icon(
                        imageVector = Icons.Outlined.Backup,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.backupSavedSuccess,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dialogMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val shareUri = backupSavedShareUri
                        if (shareUri != null) {
                            RoyalPillButton(
                                text = strings.backupShareFileBtn,
                                selected = false,
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, pendingExportFileName)
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    val chooser = Intent.createChooser(sendIntent, strings.backupShareFileBtn).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(chooser) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "backup_saved_share_button"
                            )
                        }
                        RoyalPillButton(
                            text = strings.okBtn,
                            selected = true,
                            onClick = {
                                backupSavedDialogMsg = null
                                backupSavedShareUri = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "backup_saved_ok_button"
                        )
                    }
                }
            }
        }
    }
}

private fun formatBackupDateTime(millis: Long, settings: UserSettings): String {
    if (millis <= 0L) return AppStrings.forLanguage(settings.language).lastManualBackupNever
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
    val jdn = CalendarMath.gregorianToJdn(
        cal.get(java.util.Calendar.YEAR),
        cal.get(java.util.Calendar.MONTH) + 1,
        cal.get(java.util.Calendar.DAY_OF_MONTH)
    )
    val dateStr = CalendarSystem.formatCompactDate(settings.calendarType, jdn, settings.language)
    val timeStr = CalendarMath.formatDigits(
        String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        ),
        settings.digitStyle
    )
    return "$dateStr • $timeStr"
}

private data class BoundedReadResult(val text: String, val tooLarge: Boolean)

private fun readBoundedText(context: Context, uri: Uri, maxBytes: Int): BoundedReadResult? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val baos = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    return@runCatching BoundedReadResult("", tooLarge = true)
                }
                baos.write(buf, 0, read)
            }
            BoundedReadResult(baos.toString(Charsets.UTF_8.name()), tooLarge = false)
        }
    }.getOrNull()
}

private fun openAppNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SettingsSectionCard(
    title: String,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.cardBg)
            .border(1.2.dp, theme.panelBorder, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontFamily = displayFontFamilyFor(language),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = theme.textPrimary
        )
        content()
    }
}

@Composable
private fun CollapsibleSettingsSectionCard(
    title: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    language: AppLanguage,
    reduceMotion: Boolean,
    headerTag: String,
    content: @Composable () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.cardBg)
            .border(1.2.dp, theme.panelBorder, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpand)
                .testTag(headerTag),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = displayFontFamilyFor(language),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = theme.textPrimary
            )
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = title,
                tint = theme.accent,
                modifier = Modifier.size(22.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reduceMotion) EnterTransition.None else androidx.compose.animation.expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else androidx.compose.animation.shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSegmentChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(theme.buttonBg, theme.accent))
    } else {
        Brush.horizontalGradient(listOf(theme.cardBg, theme.surfaceSoft))
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .shadow(if (selected) 3.dp else 1.dp, RoundedCornerShape(16.dp), ambientColor = theme.shadowColor)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(1.2.dp, if (selected) theme.accent else theme.panelBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.5.sp
            ),
            color = if (selected) theme.buttonText else theme.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val theme = LocalMahnegarTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.surfaceSoft)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.buttonText,
                checkedTrackColor = theme.accent,
                uncheckedThumbColor = theme.textPrimary,
                uncheckedTrackColor = theme.panelBorder
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
