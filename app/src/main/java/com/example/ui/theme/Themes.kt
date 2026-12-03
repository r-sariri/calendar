package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.calendar.AppLanguage
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Immutable
data class MahnegarThemeTokens(
    val id: String,
    val nameFa: String,
    val nameAr: String,
    val nameEn: String,
    val assetPath: String,
    val thumbAssetPath: String,
    val textPrimary: Color,
    val textMuted: Color,
    val holiday: Color,
    val holidaySoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val panelBg: Color,
    val panelBorder: Color,
    val titleColor: Color,
    val titleGlow: Color,
    val todayRing: Color,
    val todayHighlight: Color,
    val selectedHighlight: Color,
    val weekdayColor: Color,
    val fridayColor: Color,
    val gearBg: Color,
    val buttonBg: Color,
    val buttonText: Color,
    val cardBg: Color,
    val surfaceSoft: Color,
    val drawerBg: Color,
    val toastBg: Color,
    val backdropColor: Color,
    val shadowColor: Color,
    val goldHighlight: Color
) {
    val widgetStartHex: Int get() = cardBg.copy(alpha = 1f).toArgbInt()
    val widgetEndHex: Int get() = surfaceSoft.copy(alpha = 1f).toArgbInt()
    val widgetBorderHex: Int get() = panelBorder.copy(alpha = 1f).toArgbInt()
    val widgetTextHex: Int get() = textPrimary.toArgbInt()
    val widgetMutedHex: Int get() = textMuted.toArgbInt()
    val widgetAccentHex: Int get() = accent.toArgbInt()

    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> nameFa
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
    }
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

object MahnegarThemes {
    const val DEFAULT_THEME_ID = "teddy"

    fun compositeOver(foreground: Color, background: Color): Color {
        val fgA = foreground.alpha
        val invA = 1f - fgA
        val outR = foreground.red * fgA + background.red * invA
        val outG = foreground.green * fgA + background.green * invA
        val outB = foreground.blue * fgA + background.blue * invA
        return Color(
            red = outR.coerceIn(0f, 1f),
            green = outG.coerceIn(0f, 1f),
            blue = outB.coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    private fun linearize(channel: Float): Double {
        val c = channel.toDouble().coerceIn(0.0, 1.0)
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(color: Color): Double {
        val r = linearize(color.red)
        val g = linearize(color.green)
        val b = linearize(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(foreground: Color, background: Color): Float {
        val fgSolid = if (foreground.alpha < 1f) compositeOver(foreground, background) else foreground
        val l1 = relativeLuminance(fgSolid)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    fun ensureAccessibleText(
        fg: Color,
        panelBg: Color,
        backdrop: Color,
        minRatio: Float = 4.5f
    ): Color {
        val effectivePanel = compositeOver(panelBg, backdrop)
        val effectiveOnWhite = compositeOver(panelBg, Color.White)
        var candidate = fg.copy(alpha = 1f)
        repeat(16) {
            val ratioBackdrop = contrastRatio(candidate, effectivePanel)
            val ratioWhite = contrastRatio(candidate, effectiveOnWhite)
            if (ratioBackdrop >= minRatio && ratioWhite >= minRatio) {
                return candidate
            }
            candidate = Color(
                red = (candidate.red * 0.86f).coerceIn(0f, 1f),
                green = (candidate.green * 0.86f).coerceIn(0f, 1f),
                blue = (candidate.blue * 0.86f).coerceIn(0f, 1f),
                alpha = 1f
            )
        }
        return candidate
    }

    private fun createTheme(
        id: String,
        nameFa: String,
        nameAr: String,
        nameEn: String,
        textPrimaryRaw: Color,
        textMutedRaw: Color,
        holidayRaw: Color,
        accent: Color,
        panelBg: Color,
        titleColor: Color,
        titleGlow: Color,
        backdropColor: Color,
        todayRing: Color = accent,
        goldHighlight: Color = Color(0xFFD6AE63)
    ): MahnegarThemeTokens {
        val safePrimary = ensureAccessibleText(textPrimaryRaw, panelBg, backdropColor, 4.5f)
        val safeMuted = ensureAccessibleText(textMutedRaw, panelBg, backdropColor, 4.5f)
        val safeHoliday = ensureAccessibleText(holidayRaw, panelBg, backdropColor, 4.5f)
        val opaquePanelBase = panelBg.copy(alpha = 1f)
        val cardBg = lerp(opaquePanelBase, Color.White, 0.45f)
        val surfaceSoft = lerp(opaquePanelBase, accent, 0.09f)
        val drawerBg = lerp(opaquePanelBase, Color.White, 0.25f)
        val panelBorder = lerp(accent, opaquePanelBase, 0.42f).copy(alpha = 0.88f)
        val accentSoft = lerp(cardBg, accent, 0.16f)
        val holidaySoft = lerp(Color.White, safeHoliday, 0.13f)
        val selectedHighlight = lerp(cardBg, accent, 0.20f)
        val todayHighlight = lerp(cardBg, todayRing, 0.22f)
        val buttonBg = ensureAccessibleText(accent, Color.White, Color.White, 4.5f)
        val buttonText = if (contrastRatio(Color.White, buttonBg) >= 4.5f) Color.White else safePrimary

        return MahnegarThemeTokens(
            id = id,
            nameFa = nameFa,
            nameAr = nameAr,
            nameEn = nameEn,
            assetPath = "backgrounds/$id.webp",
            thumbAssetPath = "backgrounds/${id}_thumb.webp",
            textPrimary = safePrimary,
            textMuted = safeMuted,
            holiday = safeHoliday,
            holidaySoft = holidaySoft,
            accent = accent,
            accentSoft = accentSoft,
            panelBg = panelBg,
            panelBorder = panelBorder,
            titleColor = titleColor,
            titleGlow = titleGlow,
            todayRing = todayRing,
            todayHighlight = todayHighlight,
            selectedHighlight = selectedHighlight,
            weekdayColor = safePrimary,
            fridayColor = safeHoliday,
            gearBg = cardBg.copy(alpha = 0.92f),
            buttonBg = buttonBg,
            buttonText = buttonText,
            cardBg = cardBg.copy(alpha = 0.96f),
            surfaceSoft = surfaceSoft,
            drawerBg = drawerBg,
            toastBg = cardBg.copy(alpha = 0.98f),
            backdropColor = backdropColor,
            shadowColor = safePrimary.copy(alpha = 0.24f),
            goldHighlight = goldHighlight
        )
    }

    val all: List<MahnegarThemeTokens> = listOf(
        createTheme(
            id = "teddy",
            nameFa = "خرس سلطنتی",
            nameAr = "الدبدوب الملكي",
            nameEn = "Royal Teddy",
            textPrimaryRaw = Color(0xFF4A1F5E),
            textMutedRaw = Color(0xFF7A5A8C),
            holidayRaw = Color(0xFFC2185B),
            accent = Color(0xFFB14FD6),
            panelBg = Color(0xE0FFEEF6),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFFFF9BD2),
            backdropColor = Color(0xFFE8A4C8),
            todayRing = Color(0xFFC78B36),
            goldHighlight = Color(0xFFE6B668)
        ),
        createTheme(
            id = "galaxy",
            nameFa = "شب کهکشانی",
            nameAr = "ليلة المجرة",
            nameEn = "Galaxy Night",
            textPrimaryRaw = Color(0xFF1E2A5E),
            textMutedRaw = Color(0xFF4A5585),
            holidayRaw = Color(0xFFC2185B),
            accent = Color(0xFF4F6FD6),
            panelBg = Color(0xE0EEF0FF),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFF9DB4FF),
            backdropColor = Color(0xFF2B2E66),
            todayRing = Color(0xFF4F6FD6),
            goldHighlight = Color(0xFFD6BC74)
        ),
        createTheme(
            id = "emerald",
            nameFa = "باغ زمردی",
            nameAr = "حديقة الزمرد",
            nameEn = "Emerald Garden",
            textPrimaryRaw = Color(0xFF13463A),
            textMutedRaw = Color(0xFF46705F),
            holidayRaw = Color(0xFFC2185B),
            accent = Color(0xFF1FA37C),
            panelBg = Color(0xE0E8F8F0),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFF6BFFC9),
            backdropColor = Color(0xFF174F40),
            todayRing = Color(0xFFC6973E),
            goldHighlight = Color(0xFFE5C16C)
        ),
        createTheme(
            id = "bride",
            nameFa = "عروس گل",
            nameAr = "عروس الزهور",
            nameEn = "Floral Bride",
            textPrimaryRaw = Color(0xFF6A2338),
            textMutedRaw = Color(0xFF8E5A6A),
            holidayRaw = Color(0xFFC2185B),
            accent = Color(0xFFE0577E),
            panelBg = Color(0xE0FFEEE4),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFFFFB199),
            backdropColor = Color(0xFFEBC3BA),
            todayRing = Color(0xFFD69445),
            goldHighlight = Color(0xFFE8BE74)
        ),
        createTheme(
            id = "wolf",
            nameFa = "گرگ جنگل",
            nameAr = "ذئب الغابة",
            nameEn = "Forest Wolf",
            textPrimaryRaw = Color(0xFF17382E),
            textMutedRaw = Color(0xFF46665B),
            holidayRaw = Color(0xFFB3003F),
            accent = Color(0xFF2F9E78),
            panelBg = Color(0xE0E8F4EE),
            titleColor = Color(0xFFE8FFF4),
            titleGlow = Color(0xFF4DFFB2),
            backdropColor = Color(0xFF152C25),
            todayRing = Color(0xFF2F9E78),
            goldHighlight = Color(0xFFC4A867)
        ),
        createTheme(
            id = "supercar",
            nameFa = "ماشین شبانه",
            nameAr = "سيارة الليل",
            nameEn = "Night Supercar",
            textPrimaryRaw = Color(0xFF112238),
            textMutedRaw = Color(0xFF44556B),
            holidayRaw = Color(0xFFD32F2F),
            accent = Color(0xFF1E88FF),
            panelBg = Color(0xE0ECF2F8),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFF4DB2FF),
            backdropColor = Color(0xFF101C30),
            todayRing = Color(0xFF1E88FF),
            goldHighlight = Color(0xFFE0B450)
        ),
        createTheme(
            id = "knight",
            nameFa = "قلعه شوالیه",
            nameAr = "قلعة الفارس",
            nameEn = "Knight Castle",
            textPrimaryRaw = Color(0xFF2B2A33),
            textMutedRaw = Color(0xFF5A5866),
            holidayRaw = Color(0xFFB3003F),
            accent = Color(0xFFB8892B),
            panelBg = Color(0xE0F4F0E6),
            titleColor = Color(0xFFFFF3D6),
            titleGlow = Color(0xFFFFC857),
            backdropColor = Color(0xFF2B2E3B),
            todayRing = Color(0xFFB8892B),
            goldHighlight = Color(0xFFE3B754)
        ),
        createTheme(
            id = "cyber",
            nameFa = "شهر سایبری",
            nameAr = "مدينة السايبر",
            nameEn = "Cyber City",
            textPrimaryRaw = Color(0xFF1F1A3D),
            textMutedRaw = Color(0xFF50497A),
            holidayRaw = Color(0xFFE0006E),
            accent = Color(0xFFA64DFF),
            panelBg = Color(0xE0F0EEFC),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFF36E5FF),
            backdropColor = Color(0xFF191338),
            todayRing = Color(0xFF00A8CC),
            goldHighlight = Color(0xFF36E5FF)
        ),
        createTheme(
            id = "space",
            nameFa = "ماجراجوی فضا",
            nameAr = "مستكشف الفضاء",
            nameEn = "Space Explorer",
            textPrimaryRaw = Color(0xFF0E2A3F),
            textMutedRaw = Color(0xFF3F5E78),
            holidayRaw = Color(0xFFE65100),
            accent = Color(0xFF12B5E5),
            panelBg = Color(0xE0EAF4FA),
            titleColor = Color(0xFFFFFFFF),
            titleGlow = Color(0xFF5FE3FF),
            backdropColor = Color(0xFF0C1D33),
            todayRing = Color(0xFF12B5E5),
            goldHighlight = Color(0xFFF0B84D)
        )
    )

    val defaultTheme: MahnegarThemeTokens = all.first { it.id == DEFAULT_THEME_ID }

    fun byId(id: String?): MahnegarThemeTokens {
        if (id.isNullOrBlank()) return defaultTheme
        return all.firstOrNull { it.id == id } ?: defaultTheme
    }
}

val LocalMahnegarTheme = staticCompositionLocalOf { MahnegarThemes.defaultTheme }
