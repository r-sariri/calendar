# تقویم ماه‌نگار (Mahnegar Calendar) — تقویم فارسی و اوقات شرعی

**تقویم ماه‌نگار** یک تقویم آفلاین و کامل اندروید (Kotlin + Jetpack Compose + Material 3) است که تاریخ‌های **شمسی (جلالی)**، **هجری قمری (ام‌القری)** و **میلادی** را همراه با **مناسبت‌ها و تعطیلات رسمی ایران**، **اوقات شرعی دقیق**، **یادداشت روزانه**، **رویدادهای شخصی**، **پیش‌بینی ۷ روزه آب‌وهوا**، **قطب‌نما و قبله‌نما**، **کارت تبریک**، **شمارش معکوس مناسبت‌ها**، **پشتیبان‌گیری و بازیابی**، **ویجت صفحه اصلی** و **۹ پس‌زمینه اختصاصی** ارائه می‌دهد.

## ویژگی‌ها و معماری پروژه

### ساختار ماژول‌ها (`app/src/main/java/com/example/`)
- `calendar/` (`CalendarMath.kt`): تبدیل دقیق سه‌گانه شمسی / قمری / میلادی، محاسبه سال کبیسه و قالب‌بندی دوزبانه (فارسی RTL و انگلیسی LTR).
- `prayer/` (`PrayerTimeCalculator.kt`, `IranCities.kt`): محاسبه آفلاین اوقات شرعی به روش مؤسسه ژئوفیزیک دانشگاه تهران، قوانین تاریخی تغییر ساعت و نبود تغییر ساعت پس از ۱۴۰۲، و فهرست کامل شهرهای ایران.
- `data/` (`MahnegarDatabase.kt`, `NotesRepository.kt`, `EventsRepository.kt`, `OccasionsRepository.kt`, `SettingsRepository.kt`, `InputSanitizer.kt`):
  - نگهداری یادداشت‌های روزانه و رویدادهای شخصی در پایگاه‌داده نسخه دار SQLite (`mahnegar.db` با مسیر ارتقای `v1 -> v2` و مهاجرت خودکار از نسخه‌های قبلی).
  - اعتبارسنجی و پاک‌سازی ورودی‌ها (`InputSanitizer`)، محدودسازی حجم فایل‌های ایمپورت و استفاده از پرس‌وجوهای پارامتریک.
- `weather/` (`WeatherRepository.kt`): دریافت پیش‌بینی ۷ روزه روی HTTPS با تلاش مجدد نمایی، پشتیبانی از سرویس جایگزین (`Open-Meteo -> wttr.in`) و کش ۳ ساعته آفلاین.
- `billing/` (`StoreBilling.kt`): لایه انتزاعی پرداخت و تشخیص خودکار فروشگاه (**Google Play**، **کافه‌بازار**، **مایکت**) با شناسه بسته یکسان (`com.aistudio.banoocalendar.rlvkpw`).
- `widget/` و `notifications/`: ویجت صفحه اصلی (`MahnegarWidgetProvider`)، اعلان مداوم تاریخ و اوقات شرعی (`StatusWidgetNotifier`) بدون بیدارباش مداوم (به‌روزرسانی فقط هنگام تغییر روز، زمان اذان و باز شدن برنامه)، و میانبرهای لانچر (`shortcuts.xml`).
- `ui/`: رابط کاربری Jetpack Compose با ۹ تم رنگی منطبق با کنتراست WCAG، گفت‌وگوی «حریم خصوصی» درون‌برنامه‌ای و انیمیشن‌های سازگار با Reduce Motion.

## امنیت و حریم خصوصی (OWASP MASVS)
- ترافیک غیرامن HTTP در `network_security_config.xml` مسدود شده و ارتباطات شبکه فقط از طریق HTTPS انجام می‌شوند.
- `android:allowBackup="false"` همراه با `backup_rules.xml` و `data_extraction_rules.xml` برای جلوگیری از خروج داده‌های شخصی.
- بدون کلید API یا توکن سخت‌کدشده در مخزن و بدون تبلیغات یا ردیاب.
- مجوزهای حداقلی: `ACCESS_COARSE_LOCATION` فقط با لمس «موقعیت فعلی من» و `POST_NOTIFICATIONS` فقط هنگام فعال‌سازی یادآوری‌ها.

## ساخت و اجرا (Build & Release)

- **ساخت نسخه دیباگ:**
  ```bash
  gradle :app:assembleDebug
  ```
- **ساخت نسخه انتشار با بهینه‌سازی R8 و Shrink Resources:**
  متغیرهای امضای انتشار را در محیط CI تنظیم کنید (`KEYSTORE_PATH`، `STORE_PASSWORD`، `KEY_PASSWORD`) و اجرا کنید:
  ```bash
  gradle :app:assembleRelease
  gradle :app:bundleRelease
  ```
- **اجرای تست‌های واحد و Robolectric:**
  ```bash
  gradle :app:testDebugUnitTest
  ```

## دارایی‌های انتشار در فروشگاه (`/store/`)
فایل‌های آماده انتشار برای **Google Play**، **کافه‌بازار** و **مایکت** در پوشه `/store/` قرار دارند:
- `store/listing-fa.md` و `store/listing-en.md`
- `store/screenshots.md` و `store/promo-video-script.md`
- `store/data-safety-and-checklist.md` و `store/privacy-policy.html`
- `store/icon-512.png` و `store/feature-graphic.png` (`1024x500`)
