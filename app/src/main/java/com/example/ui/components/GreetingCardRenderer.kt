package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.data.EventType
import com.example.data.UserSettings
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.DayDetailState
import com.example.ui.theme.MahnegarThemeTokens
import com.example.ui.theme.MahnegarThemes
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min

enum class CardSizeOption(
    val widthPx: Int,
    val heightPx: Int,
    val labelFa: String,
    val labelAr: String,
    val labelEn: String
) {
    PORTRAIT_4_5(1080, 1350, "پست (۴:۵)", "منشور (٤:٥)", "Portrait (4:5)"),
    STORY_9_16(1080, 1920, "استوری (۹:۱۶)", "قصة (٩:١٦)", "Story (9:16)");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }
}

enum class CardFontChoice(
    val fontRes: Int,
    val labelFa: String,
    val labelAr: String,
    val labelEn: String
) {
    ESTEDAD(R.font.estedad_semibold, "استعداد (فانتزی)", "كايرو (عرض)", "Estedad / Display"),
    VAZIRMATN_BOLD(R.font.vazirmatn_bold, "وزیرمتن ضخیم", "وزيرمتن عريض", "Bold"),
    VAZIRMATN_REGULAR(R.font.vazirmatn_regular, "وزیرمتن ساده", "وزيرمتن عادي", "Regular");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }
}

enum class CardInkChoice(
    val colorInt: Int,
    val labelFa: String,
    val labelAr: String,
    val labelEn: String
) {
    INK_WHITE(0xFFFFFFFF.toInt(), "سفید روشن", "أبيض ناصع", "Pure White"),
    INK_CHARCOAL(0xFF1A2233.toInt(), "سرمه‌ای تیره", "حبر داكن", "Deep Ink"),
    INK_GOLD(0xFFF6D377.toInt(), "طلایی سلطنتی", "ذهبي ملكي", "Royal Gold");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }
}

data class CardTemplateOption(
    val id: String,
    val nameFa: String,
    val nameAr: String,
    val nameEn: String,
    val themeTokens: MahnegarThemeTokens?,
    val solidBgStart: Int,
    val solidBgEnd: Int,
    val defaultAccentInt: Int,
    val recommendedInk: CardInkChoice
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> nameFa
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
    }
}

data class GreetingCardRequest(
    val templateId: String,
    val message: String,
    val recipient: String,
    val dateLine: String,
    val eventType: EventType,
    val inkChoice: CardInkChoice,
    val fontChoice: CardFontChoice,
    val sizeOption: CardSizeOption,
    val language: AppLanguage
)

object GreetingCardRenderer {
    const val MAX_CARD_BYTES = 400 * 1024

    val allTemplates: List<CardTemplateOption> = buildList {
        add(
            CardTemplateOption(
                id = "cream",
                nameFa = "کرم کلاسیک",
                nameAr = "كريمي كلاسيكي",
                nameEn = "Warm Cream",
                themeTokens = null,
                solidBgStart = 0xFFFFF8EE.toInt(),
                solidBgEnd = 0xFFF3E4CE.toInt(),
                defaultAccentInt = 0xFF9C6B2F.toInt(),
                recommendedInk = CardInkChoice.INK_CHARCOAL
            )
        )
        add(
            CardTemplateOption(
                id = "slate",
                nameFa = "سرمه‌ای شب",
                nameAr = "أزرق ليلي",
                nameEn = "Neutral Slate",
                themeTokens = null,
                solidBgStart = 0xFF1E293B.toInt(),
                solidBgEnd = 0xFF0F172A.toInt(),
                defaultAccentInt = 0xFFF3C969.toInt(),
                recommendedInk = CardInkChoice.INK_WHITE
            )
        )
        MahnegarThemes.all.forEach { t ->
            add(
                CardTemplateOption(
                    id = t.id,
                    nameFa = t.nameFa,
                    nameAr = t.nameAr,
                    nameEn = t.nameEn,
                    themeTokens = t,
                    solidBgStart = t.backdropColor.toArgb(),
                    solidBgEnd = t.accent.toArgb(),
                    defaultAccentInt = t.goldHighlight.toArgb(),
                    recommendedInk = CardInkChoice.INK_WHITE
                )
            )
        }
    }

    fun findTemplate(id: String): CardTemplateOption =
        allTemplates.firstOrNull { it.id == id } ?: allTemplates.first()

    fun presetMessages(type: EventType, lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.PERSIAN -> when (type) {
            EventType.BIRTHDAY -> listOf(
                "تولدت مبارک! برایت سالی سرشار از آرامش، لبخند و روزهای روشن آرزو دارم.",
                "میلادت خجسته باد؛ امیدوارم تمام آرزوهای قشنگت به زیباترین شکل برآورده شوند.",
                "یک سال دیگر به زیبایی عمرت اضافه شد؛ همیشه شاد، سلامت و درخشان بمانی."
            )
            EventType.WEDDING -> listOf(
                "پیوندتان مبارک! سال‌های باهم بودنتان سرشار از عشق، همدلی و برکت باد.",
                "سالگرد ازدواجتان خجسته و همیشه به همین گرمی و صمیمیت پایدار باشید.",
                "با بهترین آرزوها برای زندگی مشترک پُر از شادی و آرامشتان."
            )
            EventType.ANNIVERSARY -> listOf(
                "این روز ماندگار و زیبا خجسته باد! به امید خاطرات شیرین‌تر در سال‌های پیش رو.",
                "سالگردتان مبارک؛ همیشه در کنار هم سلامت و دلخوش باشید.",
                "تبریک صمیمانه به مناسبت این سالگرد فرخنده و خاطره‌انگیز."
            )
            else -> listOf(
                "با بهترین آرزوها برای روزگاری پر از نور، آرامش و موفقیت.",
                "به مناسبت این روز زیبا، برایتان شادی و لحظاتی به‌یادماندنی آرزومندم.",
                "روزگار به کام و لحظه‌هایتان سرشار از خیر و خوشی باد."
            )
        }
        AppLanguage.ARABIC -> when (type) {
            EventType.BIRTHDAY -> listOf(
                "عيد ميلاد سعيد! أتمنى لك عاماً مليئاً بالسكينة والفرح والأيام المشرقة.",
                "كل عام وأنت بخير، وأتمنى أن تتحقق كل أمانيك الجميلة بأجمل صورة.",
                "عام جديد يزداد فيه عمرك جمالاً؛ دمت بصحة وسعادة وإشراق."
            )
            EventType.WEDDING -> listOf(
                "زواج مبارك! دامت سنواتكما معاً مليئة بالمحبة والوئام والبركة.",
                "ذكرى زواج سعيدة، وأدام الله عليكما الدفء والمودة والهناء.",
                "أطيب التمنيات لحياة زوجية عامرة بالفرح والطمأنينة."
            )
            EventType.ANNIVERSARY -> listOf(
                "ذكرى جميلة مباركة! مع أجمل الأمنيات بذكريات أسعد في الأعوام القادمة.",
                "كل عام وأنتم بخير في هذه المناسبة السعيدة؛ دمتما معاً بصحة وعافية.",
                "تهنئة قلبية بمناسبة هذه الذكرى المميزة والرائعة."
            )
            else -> listOf(
                "مع أطيب التمنيات بأيام يغمرها النور والسكينة والتوفيق.",
                "في هذا اليوم الجميل، أتمنى لكم السعادة ولحظات لا تُنسى.",
                "دمتم في خير وسرور وطمأنينة دائمة."
            )
        }
        AppLanguage.ENGLISH -> when (type) {
            EventType.BIRTHDAY -> listOf(
                "Happy Birthday! Wishing you a year filled with joy, peace, and bright moments.",
                "Warmest wishes on your birthday — may every dream find its way to you.",
                "Cheers to another wonderful year ahead. Stay blessed and radiant!"
            )
            EventType.WEDDING -> listOf(
                "Happy Wedding Anniversary! May your journey together stay filled with love and grace.",
                "Wishing you endless harmony, laughter, and warmth together.",
                "Celebrating your beautiful bond and all the years ahead."
            )
            EventType.ANNIVERSARY -> listOf(
                "Happy Anniversary! Wishing you many more cherished memories together.",
                "Warm congratulations on this special milestone.",
                "May every year bring even brighter joy and peace."
            )
            else -> listOf(
                "Sending warmest wishes for a bright and blessed day!",
                "Celebrating this meaningful moment with heartfelt wishes.",
                "Wishing you peace, happiness, and memorable moments."
            )
        }
    }

    private fun canvasFontsForLanguage(context: Context, lang: AppLanguage): Triple<Typeface, Typeface, Typeface> {
        val display = when (lang) {
            AppLanguage.PERSIAN -> ResourcesCompat.getFont(context, R.font.estedad_bold)
            AppLanguage.ARABIC -> ResourcesCompat.getFont(context, R.font.cairo)
            AppLanguage.ENGLISH -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        } ?: Typeface.DEFAULT_BOLD
        val bodyBold = when (lang) {
            AppLanguage.PERSIAN -> ResourcesCompat.getFont(context, R.font.vazirmatn_bold)
            AppLanguage.ARABIC -> ResourcesCompat.getFont(context, R.font.cairo)
            AppLanguage.ENGLISH -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        } ?: Typeface.DEFAULT_BOLD
        val bodyReg = when (lang) {
            AppLanguage.PERSIAN -> ResourcesCompat.getFont(context, R.font.vazirmatn_regular)
            AppLanguage.ARABIC -> ResourcesCompat.getFont(context, R.font.cairo)
            AppLanguage.ENGLISH -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        } ?: Typeface.DEFAULT
        return Triple(display, bodyBold, bodyReg)
    }

    fun renderGreetingCardBitmap(
        context: Context,
        request: GreetingCardRequest,
        previewScale: Float = 1f
    ): Bitmap {
        val w = (request.sizeOption.widthPx * previewScale).toInt().coerceAtLeast(360)
        val h = (request.sizeOption.heightPx * previewScale).toInt().coerceAtLeast(450)
        val s = w / 1080f
        val template = findTemplate(request.templateId)

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background layer (theme WebP artwork or clean gradient)
        drawTemplateBackground(context, canvas, w, h, template, request.inkChoice == CardInkChoice.INK_CHARCOAL)

        // 2. Decorative frame border
        val margin = 52f * s
        val outerRect = RectF(margin, margin, w - margin, h - margin)
        val innerRect = RectF(margin + 14f * s, margin + 14f * s, w - margin - 14f * s, h - margin - 14f * s)
        val borderColor = if (request.inkChoice == CardInkChoice.INK_CHARCOAL) {
            template.defaultAccentInt
        } else {
            0xCCF6D377.toInt()
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            color = borderColor
        }
        canvas.drawRoundRect(outerRect, 44f * s, 44f * s, framePaint)
        framePaint.strokeWidth = 1.6f * s
        framePaint.alpha = 150
        canvas.drawRoundRect(innerRect, 36f * s, 36f * s, framePaint)

        // Inner frosted card backdrop for high contrast readability
        val panelFill = if (request.inkChoice == CardInkChoice.INK_CHARCOAL) {
            0xDDFFFBF4.toInt()
        } else {
            0x960F1524.toInt()
        }
        val panelRect = RectF(margin + 28f * s, margin + 120f * s, w - margin - 28f * s, h - margin - 150f * s)
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = panelFill }
        canvas.drawRoundRect(panelRect, 34f * s, 34f * s, panelPaint)

        val (langDisplay, langBold, langReg) = canvasFontsForLanguage(context, request.language)
        val mainFont = if (request.language == AppLanguage.PERSIAN) {
            runCatching { ResourcesCompat.getFont(context, request.fontChoice.fontRes) }.getOrNull() ?: langDisplay
        } else if (request.fontChoice == CardFontChoice.ESTEDAD) {
            langDisplay
        } else {
            runCatching { ResourcesCompat.getFont(context, request.fontChoice.fontRes) }.getOrNull() ?: langBold
        }

        val inkColor = request.inkChoice.colorInt

        // 3. Occasion badge at top of panel
        val badgeText = "${request.eventType.emoji}  ${request.eventType.localizedLabel(request.language)}"
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = langBold
            textSize = 36f * s
            color = if (request.inkChoice == CardInkChoice.INK_CHARCOAL) template.defaultAccentInt else 0xFFF7D77E.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeText, w / 2f, panelRect.top + 82f * s, badgePaint)

        // Decorative divider line
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 2.5f * s
        }
        canvas.drawLine(w / 2f - 140f * s, panelRect.top + 112f * s, w / 2f + 140f * s, panelRect.top + 112f * s, divPaint)

        var cursorY = panelRect.top + 185f * s

        // 4. Recipient line if provided
        if (request.recipient.isNotBlank()) {
            val recPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = langBold
                textSize = 44f * s
                color = inkColor
                textAlign = Paint.Align.CENTER
            }
            val cleanRec = request.recipient.trim()
            val recLabel = when (request.language) {
                AppLanguage.PERSIAN -> "تقدیم به: $cleanRec"
                AppLanguage.ARABIC -> "إهداء إلى: $cleanRec"
                AppLanguage.ENGLISH -> "For $cleanRec"
            }
            canvas.drawText(elideText(recLabel, recPaint, panelRect.width() - 96f * s), w / 2f, cursorY, recPaint)
            cursorY += 86f * s
        }

        // 5. Main greeting message wrapped cleanly inside StaticLayout
        val msgBody = request.message.ifBlank {
            presetMessages(request.eventType, request.language).first()
        }
        val msgTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mainFont
            textSize = 50f * s
            color = inkColor
        }
        val textWidth = (panelRect.width() - 120f * s).toInt().coerceAtLeast(100)
        val staticLayout = StaticLayout.Builder
            .obtain(msgBody, 0, msgBody.length, msgTextPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(12f * s, 1.15f)
            .build()

        val availMsgHeight = (panelRect.bottom - 120f * s) - cursorY
        val msgOffsetY = cursorY + ((availMsgHeight - staticLayout.height) * 0.42f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(w / 2f - textWidth / 2f, msgOffsetY)
        staticLayout.draw(canvas)
        canvas.restore()

        // 6. Date line at bottom of panel
        if (request.dateLine.isNotBlank()) {
            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = langReg
                textSize = 33f * s
                color = if (request.inkChoice == CardInkChoice.INK_CHARCOAL) 0xFF475569.toInt() else 0xFFE2E8F0.toInt()
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                elideText(request.dateLine.trim(), datePaint, panelRect.width() - 80f * s),
                w / 2f,
                panelRect.bottom - 52f * s,
                datePaint
            )
        }

        // 7. Footer: Mahnegar logo + app attribution
        drawMahnegarFooter(
            context = context,
            canvas = canvas,
            w = w,
            yCenter = h - margin - 72f * s,
            s = s,
            isDarkText = request.inkChoice == CardInkChoice.INK_CHARCOAL,
            language = request.language
        )

        return bitmap
    }

    fun renderTodayInfoCardBitmap(
        context: Context,
        detail: DayDetailState,
        settings: UserSettings,
        previewScale: Float = 1f
    ): Bitmap {
        val w = (1080 * previewScale).toInt().coerceAtLeast(360)
        val h = (1350 * previewScale).toInt().coerceAtLeast(450)
        val s = w / 1080f
        val theme = MahnegarThemes.byId(settings.selectedThemeId)
        val template = findTemplate(theme.id)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawTemplateBackground(context, canvas, w, h, template, isLightTextCard = false)

        val (displayFont, bodyBold, bodyReg) = canvasFontsForLanguage(context, settings.language)

        val isRtl = settings.language.isRtl
        val cardRect = RectF(56f * s, 64f * s, w - 56f * s, h - 170f * s)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBA0F172A.toInt() }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * s
            color = 0xCCF6D377.toInt()
        }
        canvas.drawRoundRect(cardRect, 42f * s, 42f * s, cardBg)
        canvas.drawRoundRect(cardRect, 42f * s, 42f * s, cardStroke)

        val cell = detail.cell
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 62f * s
            color = if (cell.isHoliday) 0xFFFF98AA.toInt() else Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        val primaryFull = CalendarSystem.formatFullDate(settings.calendarType, cell.jdn, settings.language)
        canvas.drawText(
            elideText(primaryFull, titlePaint, cardRect.width() - 80f * s),
            w / 2f,
            cardRect.top + 128f * s,
            titlePaint
        )

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBold
            textSize = 36f * s
            color = 0xFFE2E8F0.toInt()
            textAlign = Paint.Align.CENTER
        }
        val subLine = CalendarSystem.otherCalendars(settings.calendarType)
            .joinToString("   •   ") { CalendarSystem.formatCompactDate(it, cell.jdn, settings.language) }
        canvas.drawText(elideText(subLine, subPaint, cardRect.width() - 80f * s), w / 2f, cardRect.top + 200f * s, subPaint)

        // Occasions box
        val occasionSummary = buildList {
            cell.occasions.forEach { add(it.localizedTitle(settings.language)) }
            cell.personalEvents.forEach { add("${it.event.type.emoji} ${it.event.title}") }
        }.joinToString("  ·  ").ifBlank {
            when (settings.language) {
                AppLanguage.PERSIAN -> "روز عادی • بدون مناسبت رسمی"
                AppLanguage.ARABIC -> "يوم عادي • لا توجد مناسبات"
                AppLanguage.ENGLISH -> "Regular day"
            }
        }

        val occRect = RectF(cardRect.left + 44f * s, cardRect.top + 245f * s, cardRect.right - 44f * s, cardRect.top + 385f * s)
        val occBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        canvas.drawRoundRect(occRect, 24f * s, 24f * s, occBg)
        val occPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyReg
            textSize = 33f * s
            color = if (cell.isHoliday) 0xFFFFB3C1.toInt() else Color.WHITE
        }
        val occLayout = StaticLayout.Builder
            .obtain(occasionSummary, 0, occasionSummary.length, occPaint, (occRect.width() - 48f * s).toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(occRect.left + 24f * s, occRect.centerY() - occLayout.height / 2f)
        occLayout.draw(canvas)
        canvas.restore()

        // Prayer times header
        val locLabel = when (settings.language) {
            AppLanguage.PERSIAN -> "اوقات شرعی ${settings.activeLocationLabel()}"
            AppLanguage.ARABIC -> "مواقيت الصلاة · ${settings.activeLocationLabel()}"
            AppLanguage.ENGLISH -> "Prayer Times · ${settings.activeLocationLabel()}"
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBold
            textSize = 34f * s
            color = 0xFFF6D377.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(locLabel, w / 2f, cardRect.top + 465f * s, sectionPaint)

        // 2x3 Prayer grid
        val slots = listOf(
            PrayerSlot.FAJR,
            PrayerSlot.SUNRISE,
            PrayerSlot.DHUHR,
            PrayerSlot.SUNSET,
            PrayerSlot.MAGHRIB,
            PrayerSlot.MIDNIGHT
        )
        val gridLeft = cardRect.left + 44f * s
        val gridWidth = cardRect.width() - 88f * s
        val gap = 22f * s
        val colW = (gridWidth - gap * 2f) / 3f
        val rowH = 190f * s
        val gridTop = cardRect.top + 505f * s

        val slotLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyReg
            textSize = 32f * s
            color = 0xFFCBD5E1.toInt()
            textAlign = Paint.Align.CENTER
        }
        val slotTimePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBold
            textSize = 46f * s
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
            color = 0x44F6D377
        }

        slots.chunked(3).forEachIndexed { rIdx, rowSlots ->
            val top = gridTop + rIdx * (rowH + gap)
            rowSlots.forEachIndexed { cIdx, slot ->
                val visualCol = if (isRtl) 2 - cIdx else cIdx
                val left = gridLeft + visualCol * (colW + gap)
                val rect = RectF(left, top, left + colW, top + rowH)
                canvas.drawRoundRect(rect, 24f * s, 24f * s, tilePaint)
                canvas.drawRoundRect(rect, 24f * s, 24f * s, tileStroke)
                val lbl = PrayerTimeCalculator.slotLabel(slot, settings.language)
                val timeStr = PrayerTimeCalculator.formatTime24h(detail.prayerTimes.minutesFor(slot), settings.digitStyle)
                canvas.drawText(lbl, rect.centerX(), rect.top + 74f * s, slotLabelPaint)
                canvas.drawText(timeStr, rect.centerX(), rect.top + 144f * s, slotTimePaint)
            }
        }

        drawMahnegarFooter(
            context = context,
            canvas = canvas,
            w = w,
            yCenter = h - 90f * s,
            s = s,
            isDarkText = false,
            language = settings.language
        )

        return bitmap
    }

    private fun drawTemplateBackground(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        template: CardTemplateOption,
        isLightTextCard: Boolean
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                template.solidBgStart,
                template.solidBgEnd,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val assetPath = template.themeTokens?.assetPath
        if (!assetPath.isNullOrBlank()) {
            val decoded = runCatching {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
            if (decoded != null) {
                val scale = max(w.toFloat() / decoded.width, h.toFloat() / decoded.height)
                val srcW = w / scale
                val srcH = h / scale
                val srcLeft = ((decoded.width - srcW) / 2f).toInt().coerceAtLeast(0)
                val srcTop = ((decoded.height - srcH) / 4f).toInt().coerceAtLeast(0)
                val srcRect = Rect(
                    srcLeft,
                    srcTop,
                    (srcLeft + srcW).toInt().coerceAtMost(decoded.width),
                    (srcTop + srcH).toInt().coerceAtMost(decoded.height)
                )
                val dstRect = Rect(0, 0, w, h)
                canvas.drawBitmap(decoded, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                decoded.recycle()

                val scrim = Paint().apply {
                    color = if (isLightTextCard) 0x55FFFFFF else 0x55000000
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrim)
            }
        }
    }

    private fun drawMahnegarFooter(
        context: Context,
        canvas: Canvas,
        w: Int,
        yCenter: Float,
        s: Float,
        isDarkText: Boolean,
        language: AppLanguage
    ) {
        val (_, footerFont, _) = canvasFontsForLanguage(context, language)
        val textColor = if (isDarkText) 0xFF1E293B.toInt() else Color.WHITE
        val footerText = when (language) {
            AppLanguage.PERSIAN -> "ساخته‌شده با ${AppConstants.APP_NAME_FULL_FA}"
            AppLanguage.ARABIC -> "صُنع بواسطة ${AppConstants.APP_NAME_FULL_AR}"
            AppLanguage.ENGLISH -> "Made with ${AppConstants.APP_NAME_FULL_EN}"
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = footerFont
            textSize = 30f * s
            color = textColor
            textAlign = Paint.Align.LEFT
        }
        val textW = paint.measureText(footerText)
        val logoSize = 46f * s
        val gap = 14f * s
        val totalW = logoSize + gap + textW
        val startX = (w - totalW) / 2f

        val logoBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.mahnegar_logo)
        }.getOrNull()
        if (logoBmp != null) {
            val logoRect = RectF(startX, yCenter - logoSize / 2f, startX + logoSize, yCenter + logoSize / 2f)
            canvas.drawBitmap(logoBmp, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
            logoBmp.recycle()
        }
        canvas.drawText(footerText, startX + logoSize + gap, yCenter + 11f * s, paint)
    }

    fun compressUnderLimitJpeg(bitmap: Bitmap, maxBytes: Int = MAX_CARD_BYTES): ByteArray {
        var quality = 90
        var bytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            bytes = baos.toByteArray()
            quality -= 7
        } while (bytes.size > maxBytes && quality >= 42)
        return bytes
    }

    fun writeCardToShareCache(context: Context, bitmap: Bitmap, prefix: String): File {
        val dir = File(context.cacheDir, "shared_cards")
        if (!dir.exists()) dir.mkdirs()
        // Keep cache bounded by cleaning older temp cards
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val bytes = compressUnderLimitJpeg(bitmap)
        file.writeBytes(bytes)
        return file
    }

    fun shareBitmapViaChooser(context: Context, bitmap: Bitmap, prefix: String, chooserTitle: String) {
        val file = writeCardToShareCache(context, bitmap, prefix)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    /**
     * Zero-permission save to Pictures/Mahnegar on Android 10+ (API 29+).
     * Returns true if saved directly, false on pre-Q where caller launches SAF CreateDocument.
     */
    fun saveBitmapToGalleryQPlus(context: Context, bitmap: Bitmap, displayName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val bytes = compressUnderLimitJpeg(bitmap)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Mahnegar")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    private fun elideText(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, min(text.length, end.coerceAtLeast(1))) + "…"
    }
}
