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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Wallpaper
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.TextScale
import com.example.data.UserSettings
import com.example.notifications.NotificationDiagnosticStatus
import com.example.notifications.StatusWidgetNotifier
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint
import kotlin.math.roundToInt

/**
 * Slide-in themed Settings Drawer (~86% width), with prominent «پس‌زمینه» selector row
 * at the top, city selector, notification controls + test trigger, display & typography controls.
 */
@Composable
fun SettingsDrawerOverlay(
    isOpen: Boolean,
    settings: UserSettings,
    reduceMotion: Boolean,
    onClose: () -> Unit,
    onOpenBackgroundPicker: () -> Unit,
    onOpenCitySelector: () -> Unit,
    onSetStatusNotification: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onOpenWidgetPreview: () -> Unit,
    onSetTextScale: (TextScale) -> Unit,
    onSetShowWeatherOnGrid: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetShowBottomNav: (Boolean) -> Unit,
    onShowFeedback: (String) -> Unit = {}
) {
    BackHandler(enabled = isOpen, onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val isRtl = lang == AppLanguage.PERSIAN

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
        notifRefreshTick,
        isOpen
    ) {
        StatusWidgetNotifier.inspectStatus(context, settings)
    }

    var notifFeedback by remember { mutableStateOf<String?>(null) }
    var notifFeedbackIsError by remember { mutableStateOf(false) }
    var offerOpenOsNotifSettings by remember { mutableStateOf(false) }
    var pendingPermissionTarget by remember { mutableStateOf<String?>(null) }
    var showPermissionExplanation by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifRefreshTick++
        if (granted) {
            offerOpenOsNotifSettings = false
            when (pendingPermissionTarget) {
                "status" -> {
                    onSetStatusNotification(true)
                    val msg = if (isRtl) "اعلان مداوم تاریخ و اوقات شرعی فعال شد ✓" else "Ongoing status notification enabled ✓"
                    notifFeedback = msg
                    notifFeedbackIsError = false
                    onShowFeedback(msg)
                }
                "alarm" -> {
                    onSetNotifications(true)
                    val msg = if (isRtl) "هشدار اذان و یادآوری‌ها فعال شد ✓" else "Prayer & event alerts enabled ✓"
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
            val msg = if (isRtl) {
                if (offerOpenOsNotifSettings) {
                    "مجوز اعلان رد شده است؛ لطفاً از تنظیمات گوشی اجازه دهید."
                } else {
                    "مجوز اعلان صادر نشد."
                }
            } else {
                if (offerOpenOsNotifSettings) {
                    "Notification permission is blocked; please allow it in device settings."
                } else {
                    "Notification permission was not granted."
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
            val msg = if (isRtl) {
                "اعلان‌های برنامه در تنظیمات گوشی خاموش است. لطفاً آن را فعال کنید."
            } else {
                "Notifications are turned off for this app in device settings."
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

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            notifFeedback = null
            offerOpenOsNotifSettings = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isOpen,
            enter = if (reduceMotion) EnterTransition.None else fadeIn(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.backdropColor.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                    .testTag("settings_drawer_scrim")
            )
        }

        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            AnimatedVisibility(
                visible = isOpen,
                enter = if (reduceMotion) {
                    EnterTransition.None
                } else {
                    slideInHorizontally(initialOffsetX = { fullW -> if (isRtl) fullW else -fullW })
                },
                exit = if (reduceMotion) {
                    ExitTransition.None
                } else {
                    slideOutHorizontally(targetOffsetX = { fullW -> if (isRtl) fullW else -fullW })
                },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                var dragAccum by remember { mutableFloatStateOf(0f) }

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.86f)
                        .shadow(18.dp, RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp), ambientColor = theme.shadowColor)
                        .clip(RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(theme.cardBg, theme.drawerBg, theme.surfaceSoft)
                            )
                        )
                        .border(
                            width = 1.6.dp,
                            color = theme.panelBorder,
                            shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                        )
                        .pointerInput(isRtl) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if ((isRtl && dragAccum > 90f) || (!isRtl && dragAccum < -90f)) {
                                        onClose()
                                    }
                                    dragAccum = 0f
                                },
                                onDragCancel = { dragAccum = 0f },
                                onHorizontalDrag = { _, delta -> dragAccum += delta }
                            )
                        }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("settings_drawer")
                ) {
                    // Drawer header (no tagline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mahnegar_logo),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (isRtl) {
                                    "تنظیمات ${AppConstants.APP_NAME_FA}"
                                } else {
                                    "${AppConstants.APP_NAME_EN} Settings"
                                },
                                fontFamily = EstedadFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = theme.textPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(theme.cardBg)
                                .border(1.2.dp, theme.panelBorder, CircleShape)
                                .clickable(onClick = onClose)
                                .testTag("close_settings_drawer"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isRtl) "بستن تنظیمات" else "Close Settings",
                                tint = theme.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1) Background Theme («پس‌زمینه»)
                        DrawerSectionCard(title = if (isRtl) "پس‌زمینه و تم رنگ" else "Background & Theme") {
                            val activeThumb = rememberLazyThemeThumb(theme.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.cardBg)
                                    .border(1.3.dp, theme.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        onClose()
                                        onOpenBackgroundPicker()
                                    }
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
                                            text = if (isRtl) "پس‌زمینه" else "Background",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = theme.textMuted
                                        )
                                        Text(
                                            text = if (isRtl) theme.nameFa else theme.nameEn,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                            color = theme.textPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = if (isRtl) "تغییر ▾" else "Change ▾",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accent
                                )
                            }
                        }

                        // 2) City selection («شهر من»)
                        DrawerSectionCard(title = if (isRtl) "شهر من (آب‌وهوا و اوقات شرعی)" else "My City (Weather & Prayer)") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.cardBg)
                                    .border(1.2.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenCitySelector)
                                    .testTag("settings_my_city_button")
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    text = if (isRtl) "تغییر ▾" else "Change ▾",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accent
                                )
                            }
                        }

                        // 3) Notification-shade widget, status check, test notification & Home-Screen Widget
                        DrawerSectionCard(title = if (isRtl) "ویجت اعلان‌ها و صفحه اصلی" else "Status Shade & Home Widget") {
                            DrawerToggleRow(
                                title = if (isRtl) "نمایش تاریخ و اوقات شرعی در اعلان‌ها" else "Show date & prayer times in notifications",
                                checked = settings.statusNotificationEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        requestNotificationThenRun("status") {
                                            onSetStatusNotification(true)
                                            val msg = if (isRtl) {
                                                "اعلان مداوم تاریخ و اوقات شرعی فعال شد ✓"
                                            } else {
                                                "Ongoing status notification enabled ✓"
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
                                    text = if (isRtl) {
                                        "برای نمایش اعلان، دسترسی اعلان را در تنظیمات گوشی فعال کنید."
                                    } else {
                                        "To show notifications, enable notification access in device settings."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.holiday,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .testTag("notification_permission_hint")
                                )
                            }

                            DrawerToggleRow(
                                title = if (isRtl) "هشدار اذان و یادآوری رویدادها" else "Prayer & personal event alerts",
                                checked = settings.notificationsEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        requestNotificationThenRun("alarm") {
                                            onSetNotifications(true)
                                            val msg = if (isRtl) {
                                                "هشدار اذان و یادآوری‌ها فعال شد ✓"
                                            } else {
                                                "Prayer & event alerts enabled ✓"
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
                                    text = if (isRtl) "باز کردن تنظیمات اعلان گوشی" else "Open Device Notification Settings",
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
                                text = if (isRtl) {
                                    "برای به‌روزرسانی خودکار در پس‌زمینه، در گوشی‌های شیائومی/سامسونگ محدودیت باتری اپلیکیشن را روی «بدون محدودیت» بگذارید."
                                } else {
                                    "For reliable background updates, exclude ${AppConstants.APP_NAME_EN} from battery optimization on Xiaomi/Samsung devices."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textMuted
                            )

                            RoyalPillButton(
                                text = if (isRtl) "افزودن ویجت به صفحه اصلی" else "Add Widget to Home Screen",
                                selected = true,
                                onClick = {
                                    onClose()
                                    onOpenWidgetPreview()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "open_widget_preview_button"
                            )
                        }

                        // 4) Display, Text Scale Slider, Digits, Language
                        DrawerSectionCard(title = if (isRtl) "نمایش و زبان" else "Display & Language") {
                            val scaleLabel = when (settings.textScale) {
                                TextScale.SMALL -> if (isRtl) "کوچک" else "Small"
                                TextScale.MEDIUM -> if (isRtl) "متوسط" else "Medium"
                                TextScale.LARGE -> if (isRtl) "بزرگ" else "Large"
                                TextScale.EXTRA_LARGE -> if (isRtl) "خیلی بزرگ" else "Extra Large"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRtl) "اندازه نوشته‌ها" else "Text Size",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = scaleLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accent
                                )
                            }
                            Slider(
                                value = settings.textScale.stepIndex.toFloat(),
                                onValueChange = { raw ->
                                    onSetTextScale(TextScale.fromStepIndex(raw.roundToInt().coerceIn(0, 3)))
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoyalPillButton(
                                    text = "فارسی",
                                    selected = settings.language == AppLanguage.PERSIAN,
                                    onClick = { onSetLanguage(AppLanguage.PERSIAN) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "lang_persian"
                                )
                                RoyalPillButton(
                                    text = "English",
                                    selected = settings.language == AppLanguage.ENGLISH,
                                    onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "lang_english"
                                )
                            }

                            DrawerToggleRow(
                                title = if (isRtl) "نمایش آب‌وهوا روی خانه‌های تقویم" else "Show weather icons on calendar",
                                checked = settings.showWeatherOnGrid,
                                onCheckedChange = onSetShowWeatherOnGrid,
                                tag = "toggle_weather_grid"
                            )
                            DrawerToggleRow(
                                title = if (isRtl) "نوار ناوبری پایین" else "Show bottom bar",
                                checked = settings.showBottomNav,
                                onCheckedChange = onSetShowBottomNav,
                                tag = "toggle_bottom_nav"
                            )
                        }

                        // 5) About (logo + name + version only, no tagline)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mahnegar_logo),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (isRtl) AppConstants.APP_NAME_FA else AppConstants.APP_NAME_EN,
                                fontFamily = EstedadFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                color = theme.accent
                            )
                            Text(
                                text = if (isRtl) {
                                    "نسخه ${CalendarMath.formatDigits(AppConstants.APP_VERSION, settings.digitStyle)}"
                                } else {
                                    "v${AppConstants.APP_VERSION}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPermissionExplanation) {
        Dialog(onDismissRequest = { showPermissionExplanation = false }) {
            ThemedCard {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isRtl) "اجازه نمایش اعلان" else "Notification Permission",
                    fontFamily = EstedadFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isRtl) {
                        "${AppConstants.APP_NAME_FA} برای نمایش تاریخ روز و اوقات شرعی در نوار اعلان و یادآوری رویدادهای شما به مجوز اعلان نیاز دارد."
                    } else {
                        "${AppConstants.APP_NAME_EN} needs notification permission to show the ongoing daily calendar shade and remind you of prayer times and personal events."
                    },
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
                        text = if (isRtl) "فعلاً نه" else "Not now",
                        selected = false,
                        onClick = {
                            pendingPermissionTarget = null
                            showPermissionExplanation = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    RoyalPillButton(
                        text = if (isRtl) "ادامه" else "Continue",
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
private fun DrawerSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.cardBg)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontFamily = EstedadFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = theme.textPrimary
        )
        content()
    }
}

@Composable
private fun DrawerToggleRow(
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
