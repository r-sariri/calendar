package com.example

import com.example.calendar.AppLanguage

object AppConstants {
    const val APP_NAME_FULL_FA = "تقویم ماه\u200Cنگار"
    const val APP_NAME_FULL_AR = "تقويم ماه\u200Cنغار"
    const val APP_NAME_FULL_EN = "Mahnegar Calendar"

    const val APP_NAME_SHORT_FA = "ماه\u200Cنگار"
    const val APP_NAME_SHORT_AR = "ماه\u200Cنغار"
    const val APP_NAME_SHORT_EN = "Mahnegar"

    const val APP_NAME_FA = APP_NAME_SHORT_FA
    const val APP_NAME_EN = APP_NAME_SHORT_EN
    const val APP_VERSION = "1.0"
    const val BRAND_BLUE_HEX = 0xFF2F6FE0L
    const val BRAND_LIGHT_BLUE_HEX = 0xFFEAF3FFL
    const val HIJRI_OFFSET = 0

    fun appNameFull(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> APP_NAME_FULL_FA
        AppLanguage.ARABIC -> APP_NAME_FULL_AR
        AppLanguage.ENGLISH -> APP_NAME_FULL_EN
    }

    fun appNameShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> APP_NAME_SHORT_FA
        AppLanguage.ARABIC -> APP_NAME_SHORT_AR
        AppLanguage.ENGLISH -> APP_NAME_SHORT_EN
    }
}
