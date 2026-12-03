package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor

@Composable
fun PrivacyPolicyDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val isRtl = language.isRtl

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            ThemedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .heightIn(max = 620.dp)
                    .testTag("privacy_policy_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.PERSIAN -> "حریم خصوصی در ${AppConstants.APP_NAME_SHORT_FA}"
                                AppLanguage.ARABIC -> "سياسة الخصوصية في ${AppConstants.APP_NAME_SHORT_AR}"
                                AppLanguage.ENGLISH -> "${AppConstants.APP_NAME_SHORT_EN} Privacy Policy"
                            },
                            fontFamily = displayFontFamilyFor(language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = theme.textPrimary
                        )
                    }

                    PrivacySection(
                        title = when (language) {
                            AppLanguage.PERSIAN -> "۱. نگهداری داده‌ها روی دستگاه شما"
                            AppLanguage.ARABIC -> "١. حفظ البيانات على جهازك"
                            AppLanguage.ENGLISH -> "1. On-Device Data Storage"
                        },
                        body = when (language) {
                            AppLanguage.PERSIAN -> "تمام یادداشت‌های روزانه، رویدادهای شخصی، شهر انتخابی و تنظیمات ظاهری به‌صورت محلی در حافظه امن دستگاه ذخیره می‌شوند و به هیچ سروری ارسال نمی‌گردند. پشتیبان‌گیری خودکار ابری اندروید نیز برای محافظت از حریم خصوصی شما غیرفعال شده است."
                            AppLanguage.ARABIC -> "تُحفظ جميع الملاحظات اليومية والأحداث الشخصية والمدينة المختارة وإعدادات المظهر محليًا على جهازك ولا تُرسل إلى أي خادم. تم تعطيل النسخ الاحتياطي السحابي التلقائي لحماية خصوصيتك."
                            AppLanguage.ENGLISH -> "All daily notes, personal events, selected city, and appearance settings are stored locally on your device. Cloud auto-backup is disabled to keep private entries on your device."
                        }
                    )

                    PrivacySection(
                        title = when (language) {
                            AppLanguage.PERSIAN -> "۲. دسترسی موقعیت مکانی"
                            AppLanguage.ARABIC -> "٢. إذن الموقع التقريبي"
                            AppLanguage.ENGLISH -> "2. Coarse Location Permission"
                        },
                        body = when (language) {
                            AppLanguage.PERSIAN -> "دسترسی تقریبی به موقعیت مکانی فقط زمانی و با رضایت مستقیم شما درخواست می‌شود که دکمه «موقعیت فعلی من» را بزنید تا نزدیک‌ترین شهر برای اوقات شرعی و آب‌وهوا پیدا شود. بدون انتخاب شما، موقعیت مکانی خوانده نمی‌شود."
                            AppLanguage.ARABIC -> "يُطلب الوصول التقريبي إلى الموقع فقط بموافقتك عند الضغط على «موقعي الحالي» لتحديد أقرب مدينة لمواقيت الصلاة والطقس. لا يُقرأ الموقع في الخلفية أبدًا."
                            AppLanguage.ENGLISH -> "Approximate location access is requested only when you tap 'My Location' to match the nearest city for prayer times and weather. Location is never read in the background."
                        }
                    )

                    PrivacySection(
                        title = when (language) {
                            AppLanguage.PERSIAN -> "۳. پیش‌بینی آب‌وهوا و ارتباط امن"
                            AppLanguage.ARABIC -> "٣. توقعات الطقس والاتصال الآمن"
                            AppLanguage.ENGLISH -> "3. Weather Requests & HTTPS"
                        },
                        body = when (language) {
                            AppLanguage.PERSIAN -> "درخواست پیش‌بینی ۷ روزه آب‌وهوا تنها مختصات جغرافیایی شهر انتخاب‌شده را از طریق ارتباط رمزنگاری‌شده HTTPS به سرویس Open-Meteo (و در صورت اختلال شبکه به wttr.in) ارسال می‌کند و هیچ شناسه دستگاه، تبلیغ یا ابزار ردیابی در برنامه وجود ندارد."
                            AppLanguage.ARABIC -> "ترسل طلبات توقعات الطقس لـ ٧ أيام إحداثيات المدينة فقط عبر HTTPS مشفر إلى Open-Meteo (أو wttr.in كبديل). لا توجد أي إعلانات أو أدوات تتبع في التطبيق."
                            AppLanguage.ENGLISH -> "7-day weather forecasts send only city coordinates over encrypted HTTPS to Open-Meteo (or wttr.in as fallback). There are zero ads, analytics SDKs, or device trackers."
                        }
                    )

                    PrivacySection(
                        title = when (language) {
                            AppLanguage.PERSIAN -> "۴. اعلان‌ها و ویجت"
                            AppLanguage.ARABIC -> "٤. الإشعارات والودجت"
                            AppLanguage.ENGLISH -> "4. Notifications & Widget"
                        },
                        body = when (language) {
                            AppLanguage.PERSIAN -> "مجوز اعلان تنها در صورت فعال‌سازی هشدار اذان، یادآوری رویدادها یا نوار وضعیت درخواست می‌شود و همه زمان‌بندی‌ها به‌صورت آفلاین روی دستگاه انجام می‌گیرد."
                            AppLanguage.ARABIC -> "يُطلب إذن الإشعارات فقط عند تفعيل تنبيهات الأذان أو تذكير الأحداث أو الإشعار الدائم، وتتم جميع الجدولة محليًا دون اتصال."
                            AppLanguage.ENGLISH -> "Notification permission is requested only if you enable prayer alerts, event reminders, or the ongoing status shade. All scheduling runs locally on your device."
                        }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    RoyalPillButton(
                        text = when (language) {
                            AppLanguage.PERSIAN -> "متوجه شدم"
                            AppLanguage.ARABIC -> "إغلاق"
                            AppLanguage.ENGLISH -> "Close"
                        },
                        selected = true,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "close_privacy_policy_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacySection(
    title: String,
    body: String
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.surfaceSoft)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = theme.accent,
            textAlign = TextAlign.Start
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textPrimary,
            lineHeight = 20.sp
        )
    }
}
