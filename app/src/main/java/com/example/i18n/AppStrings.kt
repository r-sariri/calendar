package com.example.i18n

import androidx.compose.runtime.Immutable
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarType
import com.example.calendar.WeekStartDay
import com.example.data.BackupParseResult

@Immutable
class AppStrings(
    val language: AppLanguage,
    // Onboarding
    val onboardingStep1Title: String,
    val onboardingStep1Subtitle: String,
    val onboardingStep2Title: String,
    val onboardingStep2Subtitle: String,
    val onboardingCalendarDescJalali: String,
    val onboardingCalendarDescHijri: String,
    val onboardingCalendarDescGregorian: String,
    val onboardingTodayPreviewPrefix: String,
    val onboardingHintLater: String,
    val continueBtn: String,
    val backBtn: String,
    val stepOf: (Int, Int) -> String,

    // App & General
    val appNameFull: String,
    val appNameShort: String,
    val today: String,
    val goToToday: String,
    val goToTodayDesc: String,
    val close: String,
    val cancel: String,
    val apply: String,
    val save: String,
    val savedBadge: String,
    val delete: String,
    val add: String,
    val edit: String,
    val retry: String,
    val search: String,
    val clear: String,
    val active: String,
    val holidayBadge: String,
    val share: String,
    val copy: String,
    val copiedMsg: String,

    // Calendar & Navigation
    val prevMonth: String,
    val nextMonth: String,
    val prevYear: String,
    val nextYear: String,
    val pickMonthYear: String,
    val navToday: String,
    val navPrayerWeather: String,
    val navTools: String,
    val navNotes: String,
    val navConvert: String,
    val navEvents: String,
    val navSettings: String,
    val hijriCaveat: String,

    // DayInfoPanel, Weather, Prayer, Notes
    val noOccasionsToday: String,
    val noOccasionsShort: String,
    val todayPrayerTimes: String,
    val dayPrayerTimes: String,
    val changeCity: String,
    val untilLabel: (String, String) -> String,
    val remainingShort: (String) -> String,
    val hourlyUpdatedPrefix: String,
    val weatherToday: String,
    val weatherWeek: String,
    val forecast7Day: String,
    val noSavedCityFallback: String,
    val weatherNoInternet: String,
    val weatherUnavailable: String,
    val dailyNoteTitle: String,
    val writeNoteHint: String,
    val focusNoteDesc: String,
    val deleteNoteDesc: String,
    val deleteNoteTitle: String,
    val deleteNoteMessage: String,
    val unsavedNoteTitle: String,
    val unsavedNoteMessage: String,
    val discard: String,
    val personalEventsTitle: String,
    val addEventShort: String,
    val addEventTitle: String,
    val editEventTitle: String,
    val deleteEventTitle: String,
    val deleteEventMessage: (String) -> String,
    val toolsSectionHint: String,
    val shareTodayCard: String,
    val greetingCardLabel: String,
    val qiblaCompassLabel: String,
    val countdownBannerTitle: String,
    val pinnedCountdownsTitle: String,
    val addNoteOrEventCta: String,
    val openPrayerWeather: String,
    val notesSearchPlaceholder: String,
    val notesAllSavedTitle: String,
    val notesEmptySearch: String,
    val notesEmptyAll: String,
    val todayOccasionsMore: (Int) -> String,

    // Converter & Occasions
    val converterTitle: String,
    val converterSubtitle: String,
    val converterPickAnyDate: String,
    val converterYearLabel: String,
    val converterMonthLabel: String,
    val converterDayLabel: String,
    val converterConvertBtn: String,
    val converterConvertedHeader: String,
    val converterCopySummary: String,
    val occasionsTitle: String,
    val occasionsFilterAll: String,
    val occasionsUpcomingTab: String,
    val occasionsMonthTab: String,
    val occasionsDaysUntil: (Int) -> String,
    val occasionsNoItems: String,

    // Settings Drawer & Sub-screens
    val settingsTitle: String,
    val languageAndCalendarSection: String,
    val languageLabel: String,
    val calendarTypeLabel: String,
    val weekStartLabel: String,
    val backgroundSection: String,
    val currentBackgroundLabel: String,
    val chooseBackgroundBtn: String,
    val backgroundPickerTitle: String,
    val backgroundActivePrefix: String,
    val prayerWeatherSection: String,
    val prayerCityLabel: String,
    val autoPrayerMethodNote: String,
    val showWeatherGridToggle: String,
    val notificationsSection: String,
    val prayerAlertsToggle: String,
    val statusNotificationToggle: String,
    val notificationPermissionTitle: String,
    val notificationPermissionBody: String,
    val notNow: String,
    val notificationBlockedHint: String,
    val openNotificationSettings: String,
    val displaySection: String,
    val textSizeLabel: String,
    val textSmall: String,
    val textMedium: String,
    val textLarge: String,
    val textExtraLarge: String,
    val toolsSectionTitle: String,
    val toolDateConverter: String,
    val toolOccasions: String,
    val toolEventsAndCountdowns: String,
    val toolGreetingCard: String,
    val toolQiblaCompass: String,
    val toolWidgetSettings: String,
    val backupSectionTitle: String,
    val exportBackupBtn: String,
    val restoreBackupBtn: String,
    val weeklyAutoBackupToggle: String,
    val weeklyAutoBackupNote: String,
    val backupSavedSuccess: String,
    val backupSaveFailed: String,
    val backupTooLarge: String,
    val backupFileUnreadable: String,
    val restoreDialogTitle: String,
    val restoreDialogSummary: (String, String, String) -> String,
    val restoreMergeBtn: String,
    val restoreReplaceBtn: String,
    val restoreMergeSuccess: String,
    val restoreReplaceSuccess: String,
    val versionPrefix: (String) -> String,
    val privacyPolicyBtn: String,
    val aboutNameFull: String,

    // City Selector
    val citySelectorTitle: String,
    val citySearchPlaceholder: String,
    val cityTabAll: String,
    val cityTabIran: String,
    val cityTabWorld: String,
    val myCurrentLocation: String,
    val gpsLocating: String,
    val customCoordinates: String,
    val manualCoordinatesTitle: String,
    val latitudeLabel: String,
    val longitudeLabel: String,
    val applyCoordinatesBtn: String,
    val invalidCoordinatesErr: String,
    val gpsOutsideRangeNote: String,
    val gpsAppliedSuccess: String,
    val noCityFound: String,
    val locationPermissionDenied: String,

    // Personal Events & Countdowns
    val eventTitleLabel: String,
    val eventTitlePlaceholder: String,
    val eventTitleRequiredErr: String,
    val eventTypeLabel: String,
    val eventCalendarLabel: String,
    val eventYearLabel: String,
    val eventMonthLabel: String,
    val eventDayLabel: String,
    val eventTimeLabel: String,
    val eventRepeatLabel: String,
    val eventRemindDayBefore: String,
    val eventPinToBanner: String,
    val eventNoteLabel: String,
    val eventsScreenTitle: String,
    val eventsEmptyMessage: String,
    val countdownLimitReached: String,

    // Qibla & Compass
    val qiblaTitle: String,
    val compassTitle: String,
    val compassTrueNorthNote: String,
    val compassMagneticHeadingLabel: String,
    val cardinalNorthShort: String,
    val cardinalEastShort: String,
    val cardinalSouthShort: String,
    val cardinalWestShort: String,
    val qiblaAlignedMsg: String,
    val qiblaTurnRight: String,
    val qiblaTurnLeft: String,
    val qiblaTurnMoreRight: String,
    val qiblaTurnMoreLeft: String,
    val qiblaGuideTitle: String,
    val qiblaGuideSteps: String,
    val qiblaHelpDesc: String,
    val dismiss: String,
    val qiblaHeadingLabel: String,
    val qiblaBearingLabel: String,
    val qiblaDistanceLabel: String,
    val qiblaCalibrationTip: String,
    val qiblaNoSensorError: String,
    val kmUnit: String,

    // Greeting Card Maker
    val cardMakerTitle: String,
    val cardTemplateLabel: String,
    val cardSizeLabel: String,
    val cardFontLabel: String,
    val cardInkLabel: String,
    val cardMessageLabel: String,
    val cardRecipientLabel: String,
    val cardDateLineLabel: String,
    val cardShareBtn: String,
    val cardSaveBtn: String,
    val cardSavedMsg: String,

    // Widget Settings
    val widgetSettingsTitle: String,
    val widgetPreviewTitle: String,
    val widgetStyleLabel: String,
    val widgetStyleWhite: String,
    val widgetStyleDark: String,
    val widgetStyleAppTheme: String,
    val widgetStyleCustom: String,
    val widgetOpacityLabel: String,
    val widgetCornerLabel: String,
    val widgetCornerSmall: String,
    val widgetCornerMedium: String,
    val widgetCornerLarge: String,
    val widgetTextSizeLabel: String,
    val widgetTextNormal: String,
    val widgetTextLarge: String,
    val widgetTextExtraLarge: String,
    val widgetShowCountdownToggle: String,
    val widgetAddToHomeBtn: String,
    val widgetPinRequestedMsg: String,
    val widgetPinUnsupportedMsg: String
) {
    override fun equals(other: Any?): Boolean = other is AppStrings && other.language == language
    override fun hashCode(): Int = language.hashCode()

    val toolConverterSubtitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "شمسی، قمری، میلادی"
            AppLanguage.ARABIC -> "شمسي، هجري، ميلادي"
            AppLanguage.ENGLISH -> "Jalali, Hijri, Gregorian"
        }

    val toolQiblaSubtitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "جهت کعبه"
            AppLanguage.ARABIC -> "اتجاه الكعبة"
            AppLanguage.ENGLISH -> "Direction to Kaaba"
        }

    val toolOccasionsSubtitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "تعطیلات و روزهای خاص"
            AppLanguage.ARABIC -> "العطلات والأيام الخاصة"
            AppLanguage.ENGLISH -> "Holidays & special days"
        }

    val toolGreetingCardSubtitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "تولد و سالگرد"
            AppLanguage.ARABIC -> "أعياد الميلاد والذكرى"
            AppLanguage.ENGLISH -> "Birthdays & anniversaries"
        }

    val toolWidgetTitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "ویجت صفحه اصلی"
            AppLanguage.ARABIC -> "ويدجت الشاشة"
            AppLanguage.ENGLISH -> "Home Widget"
        }

    val toolWidgetSubtitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "پیش‌نمایش و چیدمان"
            AppLanguage.ARABIC -> "معاينة وتخصيص"
            AppLanguage.ENGLISH -> "Preview & customize"
        }

    val backupShareFileBtn: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "اشتراک‌گذاری فایل"
            AppLanguage.ARABIC -> "مشاركة الملف"
            AppLanguage.ENGLISH -> "Share File"
        }

    val okBtn: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "باشه"
            AppLanguage.ARABIC -> "حسناً"
            AppLanguage.ENGLISH -> "OK"
        }

    val restorePickHint: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "فایل پشتیبان را از پوشه Download/Mahnegar یا از تلگرام/ایتا انتخاب کنید."
            AppLanguage.ARABIC -> "اختر ملف النسخ الاحتياطي من مجلد Download/Mahnegar أو من تيليغرام/إيتا."
            AppLanguage.ENGLISH -> "Select the backup file from Download/Mahnegar or from Telegram/Eitaa."
        }

    val autoBackupsListTitle: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "پشتیبان‌های خودکار"
            AppLanguage.ARABIC -> "النسخ الاحتياطية التلقائية"
            AppLanguage.ENGLISH -> "Auto-Backups"
        }

    val autoBackupsEmpty: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "هنوز پشتیبان خودکاری ذخیره نشده است."
            AppLanguage.ARABIC -> "لا توجد نسخ تلقائية محفوظة بعد."
            AppLanguage.ENGLISH -> "No auto-backups saved yet."
        }

    val restoreShortBtn: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "بازیابی"
            AppLanguage.ARABIC -> "استعادة"
            AppLanguage.ENGLISH -> "Restore"
        }

    val lastManualBackupNever: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "هنوز ذخیره نشده"
            AppLanguage.ARABIC -> "لم يُحفظ بعد"
            AppLanguage.ENGLISH -> "Not saved yet"
        }

    fun backupSavedDialogPublicMsg(name: String): String = when (language) {
        AppLanguage.PERSIAN ->
            "پشتیبان ذخیره شد. مسیر: حافظه داخلی ‹ Download ‹ Mahnegar ‹ $name. برای پیدا کردن، اپ «فایل‌ها» یا «My Files» را باز کنید و به پوشه Download بروید."
        AppLanguage.ARABIC ->
            "تم حفظ النسخة الاحتياطية. المسار: وحدة التخزين الداخلية ‹ Download ‹ Mahnegar ‹ $name. للعثور عليه، افتح تطبيق «الملفات» أو «My Files» وانتقل إلى مجلد Download."
        AppLanguage.ENGLISH ->
            "Backup saved. Path: Internal Storage › Download › Mahnegar › $name. To find it, open the Files or My Files app and go to Download."
    }

    fun backupSavedDialogPickedMsg(loc: String): String = when (language) {
        AppLanguage.PERSIAN -> "پشتیبان ذخیره شد. مسیر: $loc"
        AppLanguage.ARABIC -> "تم حفظ النسخة الاحتياطية. المسار: $loc"
        AppLanguage.ENGLISH -> "Backup saved. Saved location: $loc"
    }

    fun lastManualBackupLabel(value: String): String = when (language) {
        AppLanguage.PERSIAN -> "آخرین پشتیبان دستی: $value"
        AppLanguage.ARABIC -> "آخر نسخ احتياطي يدوي: $value"
        AppLanguage.ENGLISH -> "Last manual backup: $value"
    }

    val qiblaHoldFlatWarning: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "گوشی را افقی (خوابیده روی کف دست) نگه دارید"
            AppLanguage.ARABIC -> "أمسك الهاتف بشكل أفقي (مسطحًا على راحة اليد)"
            AppLanguage.ENGLISH -> "Hold the phone flat (level on your palm)"
        }

    val qiblaPhoneFrontLabel: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "جلوی گوشی"
            AppLanguage.ARABIC -> "مقدمة الهاتف"
            AppLanguage.ENGLISH -> "Front of phone"
        }

    val qiblaDontShowAgain: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "دوباره نشان نده"
            AppLanguage.ARABIC -> "عدم الإظهار مجددًا"
            AppLanguage.ENGLISH -> "Don't show again"
        }

    val qiblaGotItBtn: String
        get() = when (language) {
            AppLanguage.PERSIAN -> "فهمیدم"
            AppLanguage.ARABIC -> "فهمت"
            AppLanguage.ENGLISH -> "Got it"
        }

    fun calendarLabelShort(type: CalendarType): String = when (type) {
        CalendarType.JALALI -> when (language) {
            AppLanguage.PERSIAN -> "شمسی"
            AppLanguage.ARABIC -> "شمسي"
            AppLanguage.ENGLISH -> "Jalali"
        }
        CalendarType.HIJRI -> when (language) {
            AppLanguage.PERSIAN -> "قمری"
            AppLanguage.ARABIC -> "هجري"
            AppLanguage.ENGLISH -> "Hijri"
        }
        CalendarType.GREGORIAN -> when (language) {
            AppLanguage.PERSIAN -> "میلادی"
            AppLanguage.ARABIC -> "ميلادي"
            AppLanguage.ENGLISH -> "Gregorian"
        }
    }

    fun weekStartLabel(day: WeekStartDay): String = when (day) {
        WeekStartDay.SATURDAY -> when (language) {
            AppLanguage.PERSIAN -> "شنبه"
            AppLanguage.ARABIC -> "السبت"
            AppLanguage.ENGLISH -> "Sat"
        }
        WeekStartDay.SUNDAY -> when (language) {
            AppLanguage.PERSIAN -> "یکشنبه"
            AppLanguage.ARABIC -> "الأحد"
            AppLanguage.ENGLISH -> "Sun"
        }
        WeekStartDay.MONDAY -> when (language) {
            AppLanguage.PERSIAN -> "دوشنبه"
            AppLanguage.ARABIC -> "الاثنين"
            AppLanguage.ENGLISH -> "Mon"
        }
    }

    fun backupErrorReason(reason: BackupParseResult.Reason): String = when (reason) {
        BackupParseResult.Reason.MALFORMED_JSON -> when (language) {
            AppLanguage.PERSIAN -> "ساختار فایل پشتیبان نامعتبر است."
            AppLanguage.ARABIC -> "تنسيق ملف النسخ الاحتياطي غير صالح."
            AppLanguage.ENGLISH -> "Invalid backup file structure."
        }
        BackupParseResult.Reason.WRONG_APP -> when (language) {
            AppLanguage.PERSIAN -> "این فایل متعلق به ${AppConstants.APP_NAME_SHORT_FA} نیست."
            AppLanguage.ARABIC -> "هذا الملف لا ينتمي إلى ${AppConstants.APP_NAME_SHORT_AR}."
            AppLanguage.ENGLISH -> "This file does not belong to Mahnegar."
        }
        BackupParseResult.Reason.UNSUPPORTED_VERSION -> when (language) {
            AppLanguage.PERSIAN -> "نسخه فایل پشتیبان پشتیبانی نمی‌شود."
            AppLanguage.ARABIC -> "إصدار ملف النسخ الاحتياطي غير مدعوم."
            AppLanguage.ENGLISH -> "Unsupported backup file version."
        }
        BackupParseResult.Reason.CHECKSUM_MISMATCH -> when (language) {
            AppLanguage.PERSIAN -> "فایل پشتیبان تغییر کرده یا خراب است (عدم تطابق امضای SHA-256)."
            AppLanguage.ARABIC -> "تم تعديل ملف النسخ الاحتياطي أو تلفه (فشل التحقق)."
            AppLanguage.ENGLISH -> "Backup file appears altered or corrupted (checksum mismatch)."
        }
        BackupParseResult.Reason.TOO_LARGE -> backupTooLarge
    }

    companion object {
        fun forLanguage(lang: AppLanguage): AppStrings = when (lang) {
            AppLanguage.PERSIAN -> PERSIAN
            AppLanguage.ARABIC -> ARABIC
            AppLanguage.ENGLISH -> ENGLISH
        }

        val PERSIAN = AppStrings(
            language = AppLanguage.PERSIAN,
            onboardingStep1Title = "زبان برنامه را انتخاب کنید",
            onboardingStep1Subtitle = "هر زمان می‌توانید از تنظیمات زبان را تغییر دهید",
            onboardingStep2Title = "تقویم اصلی را انتخاب کنید",
            onboardingStep2Subtitle = "این تقویم در صفحه اصلی، ویجت و اعلان‌ها نمایش داده می‌شود",
            onboardingCalendarDescJalali = "تقویم رسمی هجری شمسی با مناسبت‌ها و تعطیلات ایران",
            onboardingCalendarDescHijri = "تقویم هجری قمری با مناسبت‌ها و اعیاد اسلامی",
            onboardingCalendarDescGregorian = "تقویم میلادی بین‌المللی با تعطیلات جهانی",
            onboardingTodayPreviewPrefix = "امروز: ",
            onboardingHintLater = "این تنظیم را همیشه می‌توانید در بخش تنظیمات تغییر دهید.",
            continueBtn = "ادامه",
            backBtn = "بازگشت",
            stepOf = { step, total -> "مرحله $step از $total" },

            appNameFull = AppConstants.APP_NAME_FULL_FA,
            appNameShort = AppConstants.APP_NAME_SHORT_FA,
            today = "امروز",
            goToToday = "برو به امروز",
            goToTodayDesc = "بازگشت به امروز",
            close = "بستن",
            cancel = "انصراف",
            apply = "تأیید",
            save = "ذخیره",
            savedBadge = "ذخیره شد ✓",
            delete = "حذف",
            add = "افزودن",
            edit = "ویرایش",
            retry = "تلاش مجدد",
            search = "جستجو",
            clear = "پاک کردن",
            active = "فعال",
            holidayBadge = "تعطیل",
            share = "اشتراک‌گذاری",
            copy = "کپی",
            copiedMsg = "در حافظه کپی شد",

            prevMonth = "ماه قبل",
            nextMonth = "ماه بعد",
            prevYear = "سال قبل",
            nextYear = "سال بعد",
            pickMonthYear = "انتخاب ماه و سال",
            navToday = "امروز",
            navPrayerWeather = "اذان و هوا",
            navTools = "ابزارها",
            navNotes = "یادداشت‌ها",
            navConvert = "تبدیل",
            navEvents = "مناسبت",
            navSettings = "تنظیمات",
            hijriCaveat = "تاریخ قمری بر اساس تقویم ام‌القری محاسبه شده و ممکن است با رؤیت هلال ماه ±۱ روز تفاوت داشته باشد.",

            noOccasionsToday = "مناسبتی برای این روز ثبت نشده است",
            noOccasionsShort = "بدون مناسبت",
            todayPrayerTimes = "اوقات شرعی امروز",
            dayPrayerTimes = "اوقات شرعی این روز",
            changeCity = "تغییر شهر",
            untilLabel = { hms, slot -> "$hms تا $slot" },
            remainingShort = { hms -> "$hms مانده" },
            hourlyUpdatedPrefix = "به‌روزرسانی ",
            weatherToday = "امروز",
            weatherWeek = "هفته",
            forecast7Day = "پیش‌بینی ۷ روزه",
            noSavedCityFallback = "بدون حافظه",
            weatherNoInternet = "اتصال اینترنت برقرار نیست و پیش‌بینی ذخیره شده‌ای وجود ندارد",
            weatherUnavailable = "پیش‌بینی موقتاً در دسترس نیست",
            dailyNoteTitle = "یادداشت روزانه",
            writeNoteHint = "برای این روز یادداشتی بنویس…",
            focusNoteDesc = "نوشتن یادداشت",
            deleteNoteDesc = "حذف یادداشت",
            deleteNoteTitle = "حذف یادداشت",
            deleteNoteMessage = "آیا از حذف یادداشت این روز مطمئن هستید؟",
            unsavedNoteTitle = "یادداشت ذخیره‌نشده",
            unsavedNoteMessage = "تغییرات یادداشت این روز هنوز ذخیره نشده است.",
            discard = "صرف‌نظر",
            personalEventsTitle = "رویدادهای شخصی",
            addEventShort = "رویداد جدید",
            addEventTitle = "افزودن رویداد شخصی",
            editEventTitle = "ویرایش رویداد شخصی",
            deleteEventTitle = "حذف رویداد",
            deleteEventMessage = { title -> "«$title» برای همیشه حذف شود؟" },
            toolsSectionHint = "ابزارها و کارت‌ها",
            shareTodayCard = "اشتراک‌گذاری امروز",
            greetingCardLabel = "کارت تبریک",
            qiblaCompassLabel = "قبله‌نما",
            countdownBannerTitle = "شمارش معکوس",
            pinnedCountdownsTitle = "رویدادهای سنجاق‌شده",
            addNoteOrEventCta = "افزودن یادداشت یا رویداد",
            openPrayerWeather = "اوقات شرعی و هوا",
            notesSearchPlaceholder = "جستجو در یادداشت‌ها و رویدادها…",
            notesAllSavedTitle = "یادداشت‌ها و رویدادهای ذخیره‌شده",
            notesEmptySearch = "موردی یافت نشد.",
            notesEmptyAll = "هنوز یادداشت یا رویدادی ثبت نشده است.",
            todayOccasionsMore = { n -> "+$n مورد دیگر" },

            converterTitle = "تبدیل تاریخ",
            converterSubtitle = "تبدیل دقیق شمسی، قمری و میلادی",
            converterPickAnyDate = "یکی از تاریخ‌ها را وارد کنید",
            converterYearLabel = "سال",
            converterMonthLabel = "ماه",
            converterDayLabel = "روز",
            converterConvertBtn = "تبدیل کن",
            converterConvertedHeader = "تاریخ‌های معادل",
            converterCopySummary = "کپی متن تاریخ",
            occasionsTitle = "مناسبت‌ها و تعطیلات",
            occasionsFilterAll = "همه",
            occasionsUpcomingTab = "پیشِ‌رو",
            occasionsMonthTab = "این ماه",
            occasionsDaysUntil = { d -> if (d == 0) "امروز" else if (d == 1) "فردا" else "$d روز دیگر" },
            occasionsNoItems = "مناسبتی یافت نشد",

            settingsTitle = "تنظیمات ${AppConstants.APP_NAME_SHORT_FA}",
            languageAndCalendarSection = "زبان و نوع تقویم",
            languageLabel = "زبان",
            calendarTypeLabel = "نوع تقویم",
            weekStartLabel = "شروع هفته",
            backgroundSection = "پس‌زمینه و تم",
            currentBackgroundLabel = "تم فعال",
            chooseBackgroundBtn = "انتخاب پس‌زمینه",
            backgroundPickerTitle = "انتخاب پس‌زمینه",
            backgroundActivePrefix = "فعلی: ",
            prayerWeatherSection = "شهر، اوقات شرعی و آب‌وهوا",
            prayerCityLabel = "شهر انتخابی",
            autoPrayerMethodNote = "روش محاسبه اوقات شرعی و منطقه زمانی به‌صورت خودکار بر اساس شهر شما تنظیم می‌شود.",
            showWeatherGridToggle = "نمایش آب‌وهوا و جزئیات در صفحه",
            notificationsSection = "اعلان‌ها و یادآوری",
            prayerAlertsToggle = "یادآوری اذان و رویدادها",
            statusNotificationToggle = "نمایش تاریخ و اوقات شرعی در نوار اعلان",
            notificationPermissionTitle = "اجازه نمایش اعلان",
            notificationPermissionBody = "${AppConstants.APP_NAME_SHORT_FA} برای نمایش تاریخ روز و اوقات شرعی در نوار اعلان و یادآوری رویدادهای شما به مجوز اعلان نیاز دارد.",
            notNow = "فعلاً نه",
            notificationBlockedHint = "مجوز اعلان در تنظیمات گوشی مسدود شده است.",
            openNotificationSettings = "تنظیمات اعلان گوشی",
            displaySection = "نمایش و اندازه متن",
            textSizeLabel = "اندازه متن",
            textSmall = "کوچک",
            textMedium = "متوسط",
            textLarge = "بزرگ",
            textExtraLarge = "بسیار بزرگ",
            toolsSectionTitle = "ابزارهای تقویم",
            toolDateConverter = "تبدیل تاریخ",
            toolOccasions = "مناسبت‌ها و تعطیلات",
            toolEventsAndCountdowns = "رویدادهای شخصی و شمارش معکوس",
            toolGreetingCard = "ساخت کارت تبریک",
            toolQiblaCompass = "قبله‌نما",
            toolWidgetSettings = "تنظیمات ویجت صفحه اصلی",
            backupSectionTitle = "پشتیبان‌گیری و بازیابی",
            exportBackupBtn = "ذخیره پشتیبان",
            restoreBackupBtn = "بازیابی از پشتیبان",
            weeklyAutoBackupToggle = "پشتیبان‌گیری خودکار هفتگی",
            weeklyAutoBackupNote = "پشتیبان خودکار فقط داخل خود برنامه نگهداری می‌شود و با حذف برنامه پاک می‌شود. برای نگه‌داری همیشگی، «ذخیره پشتیبان» را بزنید.",
            backupSavedSuccess = "فایل پشتیبان ذخیره شد ✓",
            backupSaveFailed = "ذخیره فایل پشتیبان انجام نشد.",
            backupTooLarge = "حجم فایل انتخاب‌شده بیش از حد مجاز است.",
            backupFileUnreadable = "خواندن فایل پشتیبان ممکن نیست.",
            restoreDialogTitle = "بازیابی نسخه پشتیبان",
            restoreDialogSummary = { n, e, c -> "این فایل شامل $n یادداشت، $e رویداد و $c شمارش معکوس است. روش بازیابی را انتخاب کنید:" },
            restoreMergeBtn = "ادغام با داده‌های فعلی",
            restoreReplaceBtn = "جایگزینی کامل",
            restoreMergeSuccess = "اطلاعات با داده‌های فعلی ادغام شد ✓",
            restoreReplaceSuccess = "تمام داده‌ها با نسخه پشتیبان جایگزین شد ✓",
            versionPrefix = { v -> "نسخه $v" },
            privacyPolicyBtn = "حریم خصوصی",
            aboutNameFull = AppConstants.APP_NAME_FULL_FA,

            citySelectorTitle = "انتخاب شهر",
            citySearchPlaceholder = "جستجوی شهر یا کشور…",
            cityTabAll = "همه",
            cityTabIran = "ایران",
            cityTabWorld = "جهان",
            myCurrentLocation = "موقعیت فعلی من",
            gpsLocating = "در حال دریافت موقعیت…",
            customCoordinates = "مختصات دستی",
            manualCoordinatesTitle = "مختصات جغرافیایی",
            latitudeLabel = "عرض جغرافیایی (Lat)",
            longitudeLabel = "طول جغرافیایی (Lon)",
            applyCoordinatesBtn = "اعمال مختصات",
            invalidCoordinatesErr = "مختصات واردشده معتبر نیست.",
            gpsOutsideRangeNote = "موقعیت GPS دریافت و ذخیره شد.",
            gpsAppliedSuccess = "موقعیت فعلی اعمال شد ✓",
            noCityFound = "شهری با این نام یافت نشد",
            locationPermissionDenied = "مجوز دسترسی به موقعیت مکانی داده نشد.",

            eventTitleLabel = "عنوان رویداد",
            eventTitlePlaceholder = "مثلاً تولد، سالگرد، قرار ملاقات",
            eventTitleRequiredErr = "لطفاً عنوان رویداد را وارد کنید.",
            eventTypeLabel = "نوع رویداد",
            eventCalendarLabel = "تقویم رویداد",
            eventYearLabel = "سال",
            eventMonthLabel = "ماه",
            eventDayLabel = "روز",
            eventTimeLabel = "ساعت یادآور (اختیاری)",
            eventRepeatLabel = "تکرار",
            eventRemindDayBefore = "یادآوری یک روز قبل",
            eventPinToBanner = "نمایش در شمارش معکوس صفحه اصلی",
            eventNoteLabel = "توضیحات (اختیاری)",
            eventsScreenTitle = "رویدادها و شمارش معکوس",
            eventsEmptyMessage = "هنوز رویداد شخصی ثبت نکرده‌اید.",
            countdownLimitReached = "حداکثر ۵ رویداد سنجاق‌شده مجاز است.",

            qiblaTitle = "قبله‌نما",
            compassTitle = "قطب‌نما",
            compassTrueNorthNote = "صفحه بر اساس اختلاف مغناطیسی موقعیت شما به شمال جغرافیایی (حقیقی) تراز شده است.",
            compassMagneticHeadingLabel = "شمال حقیقی",
            cardinalNorthShort = "شمال",
            cardinalEastShort = "شرق",
            cardinalSouthShort = "جنوب",
            cardinalWestShort = "غرب",
            qiblaAlignedMsg = "رو به قبله هستید",
            qiblaTurnRight = "به راست بچرخید",
            qiblaTurnLeft = "به چپ بچرخید",
            qiblaTurnMoreRight = "به راست بچرخید",
            qiblaTurnMoreLeft = "به چپ بچرخید",
            qiblaGuideTitle = "راهنمای قبله‌نما",
            qiblaGuideSteps = "۱. گوشی را افقی روی کف دست بگیرید، صفحه رو به بالا، و سر گوشی (جایی که دوربین جلو است) رو به جلو.\n۲. فلش طلایی (کعبه) جهت قبله را نشان می‌دهد.\n۳. بدن خود را آهسته به سمت فلش بچرخانید تا فلش بالا و زیر مثلث دایره قرار بگیرد.\n۴. وقتی همه‌چیز سبز شد، دقیقاً رو به قبله هستید.\n۵. از آهن‌ربا و فلز دور بمانید. اگر هشدار کالیبراسیون دیدید، گوشی را چند بار به شکل عدد ۸ در هوا حرکت دهید.",
            qiblaHelpDesc = "راهنما",
            dismiss = "بستن",
            qiblaHeadingLabel = "جهت فعلی",
            qiblaBearingLabel = "زاویه قبله",
            qiblaDistanceLabel = "فاصله تا کعبه",
            qiblaCalibrationTip = "برای دقت بیشتر گوشی را چند بار به شکل عدد ۸ در هوا حرکت دهید و از آهن‌ربا دور نگه دارید.",
            qiblaNoSensorError = "حسگر قطب‌نما در این دستگاه در دسترس نیست؛ زاویه قبله بر اساس مختصات محاسبه شده است.",
            kmUnit = "کیلومتر",

            cardMakerTitle = "کارت تبریک",
            cardTemplateLabel = "طرح کارت",
            cardSizeLabel = "ابعاد",
            cardFontLabel = "فونت",
            cardInkLabel = "رنگ متن",
            cardMessageLabel = "متن پیام",
            cardRecipientLabel = "نام مخاطب (اختیاری)",
            cardDateLineLabel = "خط تاریخ",
            cardShareBtn = "اشتراک‌گذاری",
            cardSaveBtn = "ذخیره تصویر",
            cardSavedMsg = "کارت در گالری ذخیره شد ✓",

            widgetSettingsTitle = "تنظیمات ویجت",
            widgetPreviewTitle = "پیش‌نمایش ویجت",
            widgetStyleLabel = "سبک رنگ ویجت",
            widgetStyleWhite = "روشن",
            widgetStyleDark = "تیره",
            widgetStyleAppTheme = "هماهنگ با تم",
            widgetStyleCustom = "سفارشی",
            widgetOpacityLabel = "شفافیت پس‌زمینه",
            widgetCornerLabel = "گوشه‌های ویجت",
            widgetCornerSmall = "کم",
            widgetCornerMedium = "متوسط",
            widgetCornerLarge = "زیاد",
            widgetTextSizeLabel = "اندازه متن ویجت و اعلان",
            widgetTextNormal = "عادی",
            widgetTextLarge = "بزرگ",
            widgetTextExtraLarge = "بسیار بزرگ",
            widgetShowCountdownToggle = "نمایش شمارش معکوس در ویجت",
            widgetAddToHomeBtn = "افزودن به صفحه اصلی",
            widgetPinRequestedMsg = "درخواست افزودن ویجت ارسال شد ✓",
            widgetPinUnsupportedMsg = "لطفاً ویجت را از منوی ویجت‌های صفحه اصلی اضافه کنید."
        )

        val ARABIC = AppStrings(
            language = AppLanguage.ARABIC,
            onboardingStep1Title = "اختر لغة التطبيق",
            onboardingStep1Subtitle = "يمكنك تغيير اللغة في أي وقت من الإعدادات",
            onboardingStep2Title = "اختر التقويم الرئيسي",
            onboardingStep2Subtitle = "سيظهر هذا التقويم في الشاشة الرئيسية والويدجت والإشعارات",
            onboardingCalendarDescJalali = "التقويم الهجري الشمسي مع المناسبات والعطلات الإيرانية",
            onboardingCalendarDescHijri = "التقويم الهجري القمري مع المناسبات والأعياد الإسلامية",
            onboardingCalendarDescGregorian = "التقويم الميلادي العالمي مع العطلات الدولية",
            onboardingTodayPreviewPrefix = "اليوم: ",
            onboardingHintLater = "يمكنك تغيير هذا الإعداد لاحقاً من الإعدادات.",
            continueBtn = "متابعة",
            backBtn = "رجوع",
            stepOf = { step, total -> "الخطوة $step من $total" },

            appNameFull = AppConstants.APP_NAME_FULL_AR,
            appNameShort = AppConstants.APP_NAME_SHORT_AR,
            today = "اليوم",
            goToToday = "انتقل إلى اليوم",
            goToTodayDesc = "العودة إلى اليوم",
            close = "إغلاق",
            cancel = "إلغاء",
            apply = "تطبيق",
            save = "حفظ",
            savedBadge = "تم الحفظ ✓",
            delete = "حذف",
            add = "إضافة",
            edit = "تعديل",
            retry = "إعادة المحاولة",
            search = "بحث",
            clear = "مسح",
            active = "نشط",
            holidayBadge = "عطلة رسمية",
            share = "مشاركة",
            copy = "نسخ",
            copiedMsg = "تم النسخ إلى الحافظة",

            prevMonth = "الشهر السابق",
            nextMonth = "الشهر التالي",
            prevYear = "العام السابق",
            nextYear = "العام التالي",
            pickMonthYear = "اختر الشهر والسنة",
            navToday = "اليوم",
            navPrayerWeather = "الصلاة والطقس",
            navTools = "الأدوات",
            navNotes = "الملاحظات",
            navConvert = "التحويل",
            navEvents = "المناسبات",
            navSettings = "الإعدادات",
            hijriCaveat = "يُحسب التاريخ الهجري وفق تقويم أم القرى وقد يختلف ±١ يوم حسب رؤية الهلال.",

            noOccasionsToday = "لا توجد مناسبات مسجلة لهذا اليوم",
            noOccasionsShort = "لا مناسبات",
            todayPrayerTimes = "مواقيت الصلاة اليوم",
            dayPrayerTimes = "مواقيت الصلاة لهذا اليوم",
            changeCity = "تغيير المدينة",
            untilLabel = { hms, slot -> "$hms حتى $slot" },
            remainingShort = { hms -> "المتبقي $hms" },
            hourlyUpdatedPrefix = "تحديث ",
            weatherToday = "اليوم",
            weatherWeek = "الأسبوع",
            forecast7Day = "توقعات ٧ أيام",
            noSavedCityFallback = "غير محفوظ",
            weatherNoInternet = "لا يوجد اتصال بالإنترنت ولا توجد بيانات محفوظة",
            weatherUnavailable = "بيانات الطقس غير متاحة مؤقتاً",
            dailyNoteTitle = "ملاحظة يومية",
            writeNoteHint = "اكتب ملاحظة لهذا اليوم…",
            focusNoteDesc = "كتابة ملاحظة",
            deleteNoteDesc = "حذف الملاحظة",
            deleteNoteTitle = "حذف الملاحظة",
            deleteNoteMessage = "هل تريد حذف ملاحظة هذا اليوم؟",
            unsavedNoteTitle = "ملاحظة غير محفوظة",
            unsavedNoteMessage = "التعديلات على ملاحظة هذا اليوم لم تُحفظ بعد.",
            discard = "تجاهل",
            personalEventsTitle = "المناسبات الشخصية",
            addEventShort = "حدث جديد",
            addEventTitle = "إضافة مناسبة شخصية",
            editEventTitle = "تعديل المناسبة الشخصية",
            deleteEventTitle = "حذف المناسبة",
            deleteEventMessage = { title -> "هل تريد حذف «$title» نهائياً؟" },
            toolsSectionHint = "الأدوات والبطاقات",
            shareTodayCard = "مشاركة اليوم",
            greetingCardLabel = "بطاقة تهنئة",
            qiblaCompassLabel = "اتجاه القبلة",
            countdownBannerTitle = "العد التنازلي",
            pinnedCountdownsTitle = "المناسبات المثبتة",
            addNoteOrEventCta = "إضافة ملاحظة أو حدث",
            openPrayerWeather = "مواقيت الصلاة والطقس",
            notesSearchPlaceholder = "ابحث في الملاحظات والمناسبات…",
            notesAllSavedTitle = "الملاحظات والمناسبات المحفوظة",
            notesEmptySearch = "لا توجد نتائج مطابقة.",
            notesEmptyAll = "لا توجد ملاحظات أو مناسبات محفوظة بعد.",
            todayOccasionsMore = { n -> "+$n أخرى" },

            converterTitle = "محول التاريخ",
            converterSubtitle = "تحويل دقيق بين الهجري الشمسي والقمري والميلادي",
            converterPickAnyDate = "أدخل التاريخ في أي تقويم",
            converterYearLabel = "السنة",
            converterMonthLabel = "الشهر",
            converterDayLabel = "اليوم",
            converterConvertBtn = "تحويل",
            converterConvertedHeader = "التواريخ المقابلة",
            converterCopySummary = "نسخ ملخص التاريخ",
            occasionsTitle = "المناسبات والعطلات",
            occasionsFilterAll = "الكل",
            occasionsUpcomingTab = "القادمة",
            occasionsMonthTab = "هذا الشهر",
            occasionsDaysUntil = { d -> if (d == 0) "اليوم" else if (d == 1) "غداً" else "بعد $d أيام" },
            occasionsNoItems = "لا توجد مناسبات",

            settingsTitle = "إعدادات ${AppConstants.APP_NAME_SHORT_AR}",
            languageAndCalendarSection = "اللغة ونوع التقويم",
            languageLabel = "اللغة",
            calendarTypeLabel = "نوع التقويم",
            weekStartLabel = "بداية الأسبوع",
            backgroundSection = "الخلفية والمظهر",
            currentBackgroundLabel = "المظهر النشط",
            chooseBackgroundBtn = "اختر الخلفية",
            backgroundPickerTitle = "اختر الخلفية",
            backgroundActivePrefix = "النشط: ",
            prayerWeatherSection = "المدينة، مواقيت الصلاة والطقس",
            prayerCityLabel = "المدينة المختارة",
            autoPrayerMethodNote = "يتم ضبط طريقة حساب الصلاة والمنطقة الزمنية تلقائياً حسب مدينتك.",
            showWeatherGridToggle = "عرض الطقس وتفاصيل اليوم",
            notificationsSection = "الإشعارات والتنبيهات",
            prayerAlertsToggle = "تنبيهات الأذان والمناسبات",
            statusNotificationToggle = "عرض التاريخ والمواقيت في شريط الإشعارات",
            notificationPermissionTitle = "إذن الإشعارات",
            notificationPermissionBody = "يحتاج تطبيق ${AppConstants.APP_NAME_SHORT_AR} إلى إذن الإشعارات لعرض التاريخ اليومي ومواقيت الصلاة وتذكيرك بمناسباتك.",
            notNow = "ليس الآن",
            notificationBlockedHint = "تم حظر إذن الإشعارات في إعدادات الجهاز.",
            openNotificationSettings = "فتح إعدادات الإشعارات",
            displaySection = "العرض وحجم النص",
            textSizeLabel = "حجم النص",
            textSmall = "صغير",
            textMedium = "متوسط",
            textLarge = "كبير",
            textExtraLarge = "كبير جداً",
            toolsSectionTitle = "أدوات التقويم",
            toolDateConverter = "محول التاريخ",
            toolOccasions = "المناسبات والعطلات",
            toolEventsAndCountdowns = "المناسبات الشخصية والعد التنازلي",
            toolGreetingCard = "تصميم بطاقة تهنئة",
            toolQiblaCompass = "بوصلة القبلة",
            toolWidgetSettings = "إعدادات الويدجت",
            backupSectionTitle = "النسخ الاحتياطي والاستعادة",
            exportBackupBtn = "حفظ نسخة احتياطية",
            restoreBackupBtn = "استعادة من نسخة",
            weeklyAutoBackupToggle = "نسخ احتياطي أسبوعي تلقائي",
            weeklyAutoBackupNote = "يتم الاحتفاظ بالنسخ التلقائي داخل التطبيق فقط ويُحذف عند إزالة التطبيق. للحفظ الدائم، اضغط «حفظ نسخة احتياطية».",
            backupSavedSuccess = "تم حفظ النسخة الاحتياطية ✓",
            backupSaveFailed = "تعذر حفظ ملف النسخة الاحتياطية.",
            backupTooLarge = "حجم الملف يتجاوز الحد المسموح.",
            backupFileUnreadable = "تعذر قراءة ملف النسخة الاحتياطية.",
            restoreDialogTitle = "استعادة النسخة الاحتياطية",
            restoreDialogSummary = { n, e, c -> "يحتوي الملف على $n ملاحظات و$e مناسبات و$c عدادات. اختر طريقة الاستعادة:" },
            restoreMergeBtn = "دمج مع البيانات الحالية",
            restoreReplaceBtn = "استبدال جميع البيانات",
            restoreMergeSuccess = "تم دمج البيانات بنجاح ✓",
            restoreReplaceSuccess = "تم استبدال جميع البيانات ✓",
            versionPrefix = { v -> "الإصدار $v" },
            privacyPolicyBtn = "سياسة الخصوصية",
            aboutNameFull = AppConstants.APP_NAME_FULL_AR,

            citySelectorTitle = "اختيار المدينة",
            citySearchPlaceholder = "ابحث عن مدينة أو دولة…",
            cityTabAll = "الكل",
            cityTabIran = "إيران",
            cityTabWorld = "العالم",
            myCurrentLocation = "موقعي الحالي",
            gpsLocating = "جارٍ تحديد الموقع…",
            customCoordinates = "إحداثيات مخصصة",
            manualCoordinatesTitle = "إدخال الإحداثيات يدوياً",
            latitudeLabel = "خط العرض (Lat)",
            longitudeLabel = "خط الطول (Lon)",
            applyCoordinatesBtn = "تطبيق الإحداثيات",
            invalidCoordinatesErr = "الإحداثيات المدخلة غير صالحة.",
            gpsOutsideRangeNote = "تم تحديد وحفظ إحداثيات موقعك الحالي.",
            gpsAppliedSuccess = "تم تطبيق الموقع الحالي ✓",
            noCityFound = "لم يتم العثور على مدينة مطابقة",
            locationPermissionDenied = "لم يُمنح إذن الوصول إلى الموقع.",

            eventTitleLabel = "عنوان المناسبة",
            eventTitlePlaceholder = "مثال: عيد ميلاد، ذكرى، موعد",
            eventTitleRequiredErr = "يرجى إدخال عنوان المناسبة.",
            eventTypeLabel = "نوع المناسبة",
            eventCalendarLabel = "التقويم",
            eventYearLabel = "السنة",
            eventMonthLabel = "الشهر",
            eventDayLabel = "اليوم",
            eventTimeLabel = "وقت التذكير (اختياري)",
            eventRepeatLabel = "التكرار",
            eventRemindDayBefore = "تذكير قبل يوم واحد",
            eventPinToBanner = "تثبيت في شريط العد التنازلي",
            eventNoteLabel = "ملاحظة (اختياري)",
            eventsScreenTitle = "المناسبات والعد التنازلي",
            eventsEmptyMessage = "لم تضف أي مناسبات شخصية بعد.",
            countdownLimitReached = "الحد الأقصى ٥ عدادات مثبتة.",

            qiblaTitle = "بوصلة القبلة",
            compassTitle = "البوصلة",
            compassTrueNorthNote = "تتم محاذاة القرص نحو الشمال الجغرافي (الحقيقي) مع تعويض الانحراف المغناطيسي لموقعك.",
            compassMagneticHeadingLabel = "الشمال الحقيقي",
            cardinalNorthShort = "شمال",
            cardinalEastShort = "شرق",
            cardinalSouthShort = "جنوب",
            cardinalWestShort = "غرب",
            qiblaAlignedMsg = "أنت متجه نحو القبلة",
            qiblaTurnRight = "استدر إلى اليمين",
            qiblaTurnLeft = "استدر إلى اليسار",
            qiblaTurnMoreRight = "استدر إلى اليمين",
            qiblaTurnMoreLeft = "استدر إلى اليسار",
            qiblaGuideTitle = "دليل بوصلة القبلة",
            qiblaGuideSteps = "١. أمسك الهاتف أفقيًا على راحة اليد، الشاشة للأعلى، وأعلى الهاتف (جهة الكاميرا الأمامية) متجهًا للأمام.\n٢. يشير السهم الذهبي (الكعبة) إلى اتجاه القبلة.\n٣. أدر جسمك ببطء نحو السهم حتى يقف السهم في الأعلى وتحت مثلث الدائرة تمامًا.\n٤. عندما يصبح كل شيء أخضر، فأنت متجه نحو القبلة تمامًا.\n٥. ابتعد عن المغناطيس والمعادن. إذا رأيت تنبيه المعايرة، حرّك الهاتف عدة مرات في الهواء على شكل الرقم ٨.",
            qiblaHelpDesc = "مساعدة",
            dismiss = "إغفاء",
            qiblaHeadingLabel = "الاتجاه الحالي",
            qiblaBearingLabel = "زاوية القبلة",
            qiblaDistanceLabel = "المسافة إلى الكعبة",
            qiblaCalibrationTip = "لتحسين الدقة حرّك الهاتف على شكل الرقم ٨ في الهواء وأبعده عن المعادن.",
            qiblaNoSensorError = "مستشعر البوصلة غير متوفر؛ تم حساب زاوية القبلة حسب الإحداثيات.",
            kmUnit = "كم",

            cardMakerTitle = "بطاقة تهنئة",
            cardTemplateLabel = "التصميم",
            cardSizeLabel = "الحجم",
            cardFontLabel = "الخط",
            cardInkLabel = "لون النص",
            cardMessageLabel = "نص التهنئة",
            cardRecipientLabel = "اسم المستلم (اختياري)",
            cardDateLineLabel = "سطر التاريخ",
            cardShareBtn = "مشاركة",
            cardSaveBtn = "حفظ الصورة",
            cardSavedMsg = "تم حفظ البطاقة في المعرض ✓",

            widgetSettingsTitle = "إعدادات الويدجت",
            widgetPreviewTitle = "معاينة الويدجت",
            widgetStyleLabel = "نمط الويدجت",
            widgetStyleWhite = "فاتح",
            widgetStyleDark = "داكن",
            widgetStyleAppTheme = "مطابق للمظهر",
            widgetStyleCustom = "مخصص",
            widgetOpacityLabel = "شفافية الخلفية",
            widgetCornerLabel = "زوايا الويدجت",
            widgetCornerSmall = "صغيرة",
            widgetCornerMedium = "متوسطة",
            widgetCornerLarge = "كبيرة",
            widgetTextSizeLabel = "حجم نص الويدجت والإشعار",
            widgetTextNormal = "عادي",
            widgetTextLarge = "كبير",
            widgetTextExtraLarge = "كبير جداً",
            widgetShowCountdownToggle = "عرض العد التنازلي في الويدجت",
            widgetAddToHomeBtn = "إضافة إلى الشاشة الرئيسية",
            widgetPinRequestedMsg = "تم إرسال طلب تثبيت الويدجت ✓",
            widgetPinUnsupportedMsg = "يرجى إضافة الويدجت من قائمة الويدجت في شاشتك الرئيسية."
        )

        val ENGLISH = AppStrings(
            language = AppLanguage.ENGLISH,
            onboardingStep1Title = "Choose your language",
            onboardingStep1Subtitle = "You can change this anytime in Settings",
            onboardingStep2Title = "Choose your primary calendar",
            onboardingStep2Subtitle = "Used on the home screen, widget, and notifications",
            onboardingCalendarDescJalali = "Official Solar Hijri (Jalali) calendar with Iranian holidays",
            onboardingCalendarDescHijri = "Lunar Hijri (Islamic) calendar with Islamic holidays",
            onboardingCalendarDescGregorian = "International Gregorian calendar with global holidays",
            onboardingTodayPreviewPrefix = "Today: ",
            onboardingHintLater = "You can change this later in settings.",
            continueBtn = "Continue",
            backBtn = "Back",
            stepOf = { step, total -> "Step $step of $total" },

            appNameFull = AppConstants.APP_NAME_FULL_EN,
            appNameShort = AppConstants.APP_NAME_SHORT_EN,
            today = "Today",
            goToToday = "Today",
            goToTodayDesc = "Go to today",
            close = "Close",
            cancel = "Cancel",
            apply = "Apply",
            save = "Save",
            savedBadge = "Saved ✓",
            delete = "Delete",
            add = "Add",
            edit = "Edit",
            retry = "Retry",
            search = "Search",
            clear = "Clear",
            active = "Active",
            holidayBadge = "Holiday",
            share = "Share",
            copy = "Copy",
            copiedMsg = "Copied to clipboard",

            prevMonth = "Previous month",
            nextMonth = "Next month",
            prevYear = "Previous year",
            nextYear = "Next year",
            pickMonthYear = "Choose Month & Year",
            navToday = "Today",
            navPrayerWeather = "Prayer",
            navTools = "Tools",
            navNotes = "Notes",
            navConvert = "Convert",
            navEvents = "Events",
            navSettings = "Settings",
            hijriCaveat = "Hijri dates follow the Umm al-Qura calculation and may vary by ±1 day based on local moon sighting.",

            noOccasionsToday = "No occasions recorded for this day",
            noOccasionsShort = "No occasions",
            todayPrayerTimes = "Today's Prayer Times",
            dayPrayerTimes = "Prayer Times",
            changeCity = "Change City",
            untilLabel = { hms, slot -> "$hms until $slot" },
            remainingShort = { hms -> "$hms left" },
            hourlyUpdatedPrefix = "Updated ",
            weatherToday = "Today",
            weatherWeek = "Week",
            forecast7Day = "7-Day Forecast",
            noSavedCityFallback = "No cache",
            weatherNoInternet = "No internet connection and no saved forecast available",
            weatherUnavailable = "Weather forecast is temporarily unavailable",
            dailyNoteTitle = "Daily Note",
            writeNoteHint = "Write a note for this day…",
            focusNoteDesc = "Focus note",
            deleteNoteDesc = "Delete note",
            deleteNoteTitle = "Delete Note",
            deleteNoteMessage = "Are you sure you want to delete this day's note?",
            unsavedNoteTitle = "Unsaved Note",
            unsavedNoteMessage = "Your changes to today's note haven't been saved yet.",
            discard = "Discard",
            personalEventsTitle = "Personal Events",
            addEventShort = "New Event",
            addEventTitle = "Add Personal Event",
            editEventTitle = "Edit Personal Event",
            deleteEventTitle = "Delete Event",
            deleteEventMessage = { title -> "Delete \"$title\" permanently?" },
            toolsSectionHint = "Tools & Cards",
            shareTodayCard = "Share today",
            greetingCardLabel = "Greeting Card",
            qiblaCompassLabel = "Qibla Compass",
            countdownBannerTitle = "Countdown",
            pinnedCountdownsTitle = "Pinned Countdowns",
            addNoteOrEventCta = "Add note or event",
            openPrayerWeather = "Prayer & Weather",
            notesSearchPlaceholder = "Search notes and events…",
            notesAllSavedTitle = "Saved Notes & Events",
            notesEmptySearch = "No matching notes or events.",
            notesEmptyAll = "No saved notes or events yet.",
            todayOccasionsMore = { n -> "+$n more" },

            converterTitle = "Date Converter",
            converterSubtitle = "Accurate Jalali, Hijri, and Gregorian conversion",
            converterPickAnyDate = "Pick a date in any calendar",
            converterYearLabel = "Year",
            converterMonthLabel = "Month",
            converterDayLabel = "Day",
            converterConvertBtn = "Convert",
            converterConvertedHeader = "Equivalent Dates",
            converterCopySummary = "Copy Summary",
            occasionsTitle = "Holidays & Occasions",
            occasionsFilterAll = "All",
            occasionsUpcomingTab = "Upcoming",
            occasionsMonthTab = "This Month",
            occasionsDaysUntil = { d -> if (d == 0) "Today" else if (d == 1) "Tomorrow" else "In $d days" },
            occasionsNoItems = "No occasions found",

            settingsTitle = "${AppConstants.APP_NAME_SHORT_EN} Settings",
            languageAndCalendarSection = "Language & Calendar",
            languageLabel = "Language",
            calendarTypeLabel = "Calendar Type",
            weekStartLabel = "Week Start",
            backgroundSection = "Background Theme",
            currentBackgroundLabel = "Active Theme",
            chooseBackgroundBtn = "Choose Background",
            backgroundPickerTitle = "Background Theme",
            backgroundActivePrefix = "Active: ",
            prayerWeatherSection = "City, Prayer Times & Weather",
            prayerCityLabel = "Selected City",
            autoPrayerMethodNote = "Prayer calculation method and timezone are set automatically from your city.",
            showWeatherGridToggle = "Show weather & day details",
            notificationsSection = "Notifications & Reminders",
            prayerAlertsToggle = "Prayer & event reminders",
            statusNotificationToggle = "Ongoing date & prayer shade",
            notificationPermissionTitle = "Notification Permission",
            notificationPermissionBody = "${AppConstants.APP_NAME_SHORT_EN} needs notification permission to show the ongoing daily calendar shade and remind you of prayer times and personal events.",
            notNow = "Not now",
            notificationBlockedHint = "Notifications are blocked in device settings.",
            openNotificationSettings = "Notification Settings",
            displaySection = "Display & Text Size",
            textSizeLabel = "Text Size",
            textSmall = "Small",
            textMedium = "Medium",
            textLarge = "Large",
            textExtraLarge = "Extra Large",
            toolsSectionTitle = "Calendar Tools",
            toolDateConverter = "Date Converter",
            toolOccasions = "Holidays & Occasions",
            toolEventsAndCountdowns = "Personal Events & Countdowns",
            toolGreetingCard = "Greeting Card Maker",
            toolQiblaCompass = "Qibla Compass",
            toolWidgetSettings = "Home Widget Settings",
            backupSectionTitle = "Backup & Restore",
            exportBackupBtn = "Export Backup",
            restoreBackupBtn = "Restore Backup",
            weeklyAutoBackupToggle = "Weekly Auto-Backup",
            weeklyAutoBackupNote = "Auto-backups are saved inside private app storage and removed on uninstall. Tap Export Backup for permanent keeping.",
            backupSavedSuccess = "Backup saved cleanly ✓",
            backupSaveFailed = "Could not save backup file.",
            backupTooLarge = "Selected file exceeds the maximum allowed size.",
            backupFileUnreadable = "Unable to read the selected backup file.",
            restoreDialogTitle = "Restore Backup",
            restoreDialogSummary = { n, e, c -> "This backup contains $n notes, $e events, and $c countdowns. Choose restore mode:" },
            restoreMergeBtn = "Merge with Current Data",
            restoreReplaceBtn = "Replace All Data",
            restoreMergeSuccess = "Backup merged cleanly ✓",
            restoreReplaceSuccess = "All data replaced from backup ✓",
            versionPrefix = { v -> "v$v" },
            privacyPolicyBtn = "Privacy Policy",
            aboutNameFull = AppConstants.APP_NAME_FULL_EN,

            citySelectorTitle = "Select City",
            citySearchPlaceholder = "Search city or country…",
            cityTabAll = "All",
            cityTabIran = "Iran",
            cityTabWorld = "World",
            myCurrentLocation = "My Current Location",
            gpsLocating = "Getting location…",
            customCoordinates = "Custom Coordinates",
            manualCoordinatesTitle = "Custom Coordinates",
            latitudeLabel = "Latitude",
            longitudeLabel = "Longitude",
            applyCoordinatesBtn = "Apply Coordinates",
            invalidCoordinatesErr = "Invalid latitude or longitude.",
            gpsOutsideRangeNote = "GPS coordinates saved for prayer times & weather.",
            gpsAppliedSuccess = "Current location applied ✓",
            noCityFound = "No matching city found",
            locationPermissionDenied = "Location permission was denied.",

            eventTitleLabel = "Event Title",
            eventTitlePlaceholder = "e.g., Birthday, Anniversary, Appointment",
            eventTitleRequiredErr = "Please enter an event title.",
            eventTypeLabel = "Event Type",
            eventCalendarLabel = "Calendar",
            eventYearLabel = "Year",
            eventMonthLabel = "Month",
            eventDayLabel = "Day",
            eventTimeLabel = "Reminder Time (Optional)",
            eventRepeatLabel = "Repeat",
            eventRemindDayBefore = "Remind 1 day before",
            eventPinToBanner = "Pin to home countdown banner",
            eventNoteLabel = "Notes (Optional)",
            eventsScreenTitle = "Events & Countdowns",
            eventsEmptyMessage = "You haven't added any personal events yet.",
            countdownLimitReached = "Up to 5 pinned countdowns are allowed.",

            qiblaTitle = "Qibla Compass",
            compassTitle = "Compass",
            compassTrueNorthNote = "Dial is aligned to True North using local magnetic declination for your coordinates.",
            compassMagneticHeadingLabel = "True North",
            cardinalNorthShort = "N",
            cardinalEastShort = "E",
            cardinalSouthShort = "S",
            cardinalWestShort = "W",
            qiblaAlignedMsg = "Facing Qibla",
            qiblaTurnRight = "Turn right",
            qiblaTurnLeft = "Turn left",
            qiblaTurnMoreRight = "Turn right",
            qiblaTurnMoreLeft = "Turn left",
            qiblaGuideTitle = "Qibla Guide",
            qiblaGuideSteps = "1. Hold the phone flat on your palm, screen facing up, with the top edge (where the front camera is) pointing forward.\n2. The gold arrow (Kaaba) points toward the Qibla.\n3. Slowly turn your body toward the arrow until it lines up at the top right under the dial triangle.\n4. When everything turns green, you are facing the Qibla accurately.\n5. Stay away from magnets and metal. If you see a calibration warning, wave the phone several times in a figure-8 motion.",
            qiblaHelpDesc = "Help",
            dismiss = "Dismiss",
            qiblaHeadingLabel = "Heading",
            qiblaBearingLabel = "Qibla Bearing",
            qiblaDistanceLabel = "Distance to Kaaba",
            qiblaCalibrationTip = "Wave your phone in a figure-8 motion to calibrate and keep away from magnets and metal.",
            qiblaNoSensorError = "Compass sensor is unavailable; showing calculated Qibla bearing.",
            kmUnit = "km",

            cardMakerTitle = "Greeting Card",
            cardTemplateLabel = "Template",
            cardSizeLabel = "Size",
            cardFontLabel = "Font",
            cardInkLabel = "Text Color",
            cardMessageLabel = "Message",
            cardRecipientLabel = "Recipient (Optional)",
            cardDateLineLabel = "Date Line",
            cardShareBtn = "Share",
            cardSaveBtn = "Save Image",
            cardSavedMsg = "Card saved to gallery ✓",

            widgetSettingsTitle = "Widget Settings",
            widgetPreviewTitle = "Widget Preview",
            widgetStyleLabel = "Widget Style",
            widgetStyleWhite = "Light",
            widgetStyleDark = "Dark",
            widgetStyleAppTheme = "Match Theme",
            widgetStyleCustom = "Custom",
            widgetOpacityLabel = "Background Opacity",
            widgetCornerLabel = "Corner Radius",
            widgetCornerSmall = "Small",
            widgetCornerMedium = "Medium",
            widgetCornerLarge = "Large",
            widgetTextSizeLabel = "Widget & Notification Text Size",
            widgetTextNormal = "Normal",
            widgetTextLarge = "Large",
            widgetTextExtraLarge = "Extra Large",
            widgetShowCountdownToggle = "Show countdown in widget",
            widgetAddToHomeBtn = "Add to Home Screen",
            widgetPinRequestedMsg = "Widget pin request sent ✓",
            widgetPinUnsupportedMsg = "Please add the widget from your home screen widget picker."
        )
    }
}
