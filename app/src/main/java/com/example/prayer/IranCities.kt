package com.example.prayer

import android.content.Context
import com.example.calendar.AppLanguage
import org.json.JSONArray
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class IranCity(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val provinceFa: String,
    val provinceEn: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int
)

data class GlobalCity(
    val id: String,
    val nameFa: String,
    val nameAr: String,
    val nameEn: String,
    val regionOrCountryFa: String,
    val regionOrCountryAr: String,
    val regionOrCountryEn: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int,
    val timezoneId: String,
    val isIran: Boolean
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> nameFa
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
    }

    fun localizedRegionOrCountry(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> regionOrCountryFa
        AppLanguage.ARABIC -> regionOrCountryAr
        AppLanguage.ENGLISH -> regionOrCountryEn
    }
}

object IranCities {
    val all: List<IranCity> = listOf(
        IranCity("tehran", "تهران", "Tehran", "تهران", "Tehran", 35.6892, 51.3890, 1189),
        IranCity("mashhad", "مشهد", "Mashhad", "خراسان رضوی", "Razavi Khorasan", 36.2605, 59.6168, 995),
        IranCity("neyshabur", "نیشابور", "Neyshabur", "خراسان رضوی", "Razavi Khorasan", 36.2133, 58.7958, 1213),
        IranCity("sabzevar", "سبزوار", "Sabzevar", "خراسان رضوی", "Razavi Khorasan", 36.2126, 57.6819, 977),
        IranCity("isfahan", "اصفهان", "Isfahan", "اصفهان", "Isfahan", 32.6539, 51.6660, 1574),
        IranCity("kashan", "کاشان", "Kashan", "اصفهان", "Isfahan", 33.9850, 51.4100, 982),
        IranCity("shiraz", "شیراز", "Shiraz", "فارس", "Fars", 29.5918, 52.5837, 1486),
        IranCity("tabriz", "تبریز", "Tabriz", "آذربایجان شرقی", "East Azerbaijan", 38.0962, 46.2738, 1351),
        IranCity("maragheh", "مراغه", "Maragheh", "آذربایجان شرقی", "East Azerbaijan", 37.3921, 46.2391, 1477),
        IranCity("karaj", "کرج", "Karaj", "البرز", "Alborz", 35.8400, 50.9391, 1312),
        IranCity("qom", "قم", "Qom", "قم", "Qom", 34.6416, 50.8746, 932),
        IranCity("ahvaz", "اهواز", "Ahvaz", "خوزستان", "Khuzestan", 31.3183, 48.6706, 20),
        IranCity("abadan", "آبادان", "Abadan", "خوزستان", "Khuzestan", 30.3392, 48.3043, 6),
        IranCity("dezful", "دزفول", "Dezful", "خوزستان", "Khuzestan", 32.3811, 48.4058, 143),
        IranCity("kermanshah", "کرمانشاه", "Kermanshah", "کرمانشاه", "Kermanshah", 34.3142, 47.0650, 1350),
        IranCity("urmia", "ارومیه", "Urmia", "آذربایجان غربی", "West Azerbaijan", 37.5527, 45.0761, 1332),
        IranCity("mahabad", "مهاباد", "Mahabad", "آذربایجان غربی", "West Azerbaijan", 36.7631, 45.7222, 1320),
        IranCity("rasht", "رشت", "Rasht", "گیلان", "Gilan", 37.2808, 49.5832, 4),
        IranCity("lahijan", "لاهیجان", "Lahijan", "گیلان", "Gilan", 37.2071, 50.0034, 24),
        IranCity("zahedan", "زاهدان", "Zahedan", "سیستان و بلوچستان", "Sistan and Baluchestan", 29.4963, 60.8629, 1352),
        IranCity("chabahar", "چابهار", "Chabahar", "سیستان و بلوچستان", "Sistan and Baluchestan", 25.2919, 60.6430, 8),
        IranCity("kerman", "کرمان", "Kerman", "کرمان", "Kerman", 30.2839, 57.0834, 1755),
        IranCity("hamedan", "همدان", "Hamedan", "همدان", "Hamedan", 34.7983, 48.5146, 1850),
        IranCity("yazd", "یزد", "Yazd", "یزد", "Yazd", 31.8974, 54.3569, 1216),
        IranCity("ardabil", "اردبیل", "Ardabil", "اردبیل", "Ardabil", 38.2498, 48.2933, 1351),
        IranCity("bandar_abbas", "بندرعباس", "Bandar Abbas", "هرمزگان", "Hormozgan", 27.1865, 56.2808, 9),
        IranCity("kish", "کیش", "Kish Island", "هرمزگان", "Hormozgan", 26.5325, 53.9868, 12),
        IranCity("qeshm", "قشم", "Qeshm", "هرمزگان", "Hormozgan", 26.9581, 56.2719, 10),
        IranCity("arak", "اراک", "Arak", "مرکزی", "Markazi", 34.0954, 49.7013, 1708),
        IranCity("zanjan", "زنجان", "Zanjan", "زنجان", "Zanjan", 36.6736, 48.4787, 1663),
        IranCity("sanandaj", "سنندج", "Sanandaj", "کردستان", "Kurdistan", 35.3219, 46.9862, 1480),
        IranCity("qazvin", "قزوین", "Qazvin", "قزوین", "Qazvin", 36.2797, 50.0049, 1278),
        IranCity("gorgan", "گرگان", "Gorgan", "گلستان", "Golestan", 36.8456, 54.4393, 155),
        IranCity("sari", "ساری", "Sari", "مازندران", "Mazandaran", 36.5659, 53.0586, 43),
        IranCity("ramsar", "رامسر", "Ramsar", "مازندران", "Mazandaran", 36.9025, 50.6480, 21),
        IranCity("bojnord", "بجنورد", "Bojnord", "خراسان شمالی", "North Khorasan", 37.4747, 57.3290, 1070),
        IranCity("birjand", "بیرجند", "Birjand", "خراسان جنوبی", "South Khorasan", 32.8663, 59.2211, 1491),
        IranCity("ilam", "ایلام", "Ilam", "ایلام", "Ilam", 33.6374, 46.4227, 1420),
        IranCity("khorramabad", "خرم‌آباد", "Khorramabad", "لرستان", "Lorestan", 33.4878, 48.3558, 1147),
        IranCity("yasuj", "یاسوج", "Yasuj", "کهگیلویه و بویراحمد", "Kohgiluyeh & Boyer-Ahmad", 30.6682, 51.5880, 1810),
        IranCity("shahrekord", "شهرکرد", "Shahrekord", "چهارمحال و بختیاری", "Chaharmahal & Bakhtiari", 32.3256, 50.8644, 2061),
        IranCity("bushehr", "بوشهر", "Bushehr", "بوشهر", "Bushehr", 28.9234, 50.8203, 8),
        IranCity("semnan", "سمنان", "Semnan", "سمنان", "Semnan", 35.5769, 53.3921, 1138)
    )

    fun findById(id: String): IranCity = all.firstOrNull { it.id == id } ?: all.first()

    /**
     * Normalizes Arabic/Persian variants (ي/ی, ك/ک, ة/ه, ZWNJ, diacritics) for accurate search.
     */
    fun normalizePersian(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text.trim().lowercase()) {
            when (ch) {
                '\u064A', '\u0626', '\u06D2', '\u0649' -> sb.append('\u06CC')
                '\u0643' -> sb.append('\u06A9')
                '\u0629' -> sb.append('\u0647')
                '\u0622', '\u0623', '\u0625' -> sb.append('\u0627')
                '\u200C', '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun findNearestCity(lat: Double, lon: Double, maxDistanceKm: Double = 90.0): IranCity? {
        var best: IranCity? = null
        var bestDist = Double.MAX_VALUE
        for (city in all) {
            val d = haversineKm(lat, lon, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return if (bestDist <= maxDistanceKm) best else null
    }

    internal fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}

object WorldCities {
    private val iranGlobalCities: List<GlobalCity> by lazy {
        IranCities.all.map { c ->
            GlobalCity(
                id = c.id,
                nameFa = c.nameFa,
                nameAr = c.nameFa, // Iranian city names are identical in Arabic script
                nameEn = c.nameEn,
                regionOrCountryFa = c.provinceFa,
                regionOrCountryAr = "إيران • ${c.provinceFa}",
                regionOrCountryEn = "Iran • ${c.provinceEn}",
                countryCode = "IR",
                latitude = c.latitude,
                longitude = c.longitude,
                elevationMeters = c.elevationMeters,
                timezoneId = "Asia/Tehran",
                isIran = true
            )
        }
    }

    @Volatile
    private var cachedInternational: List<GlobalCity>? = null

    fun ensureLoaded(context: Context): List<GlobalCity> {
        cachedInternational?.let { return iranGlobalCities + it }
        synchronized(this) {
            cachedInternational?.let { return iranGlobalCities + it }
            val loaded = runCatching {
                val raw = context.assets.open("world_cities.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            GlobalCity(
                                id = obj.getString("id"),
                                nameFa = obj.getString("nameFa"),
                                nameAr = obj.getString("nameAr"),
                                nameEn = obj.getString("nameEn"),
                                regionOrCountryFa = obj.getString("countryFa"),
                                regionOrCountryAr = obj.getString("countryAr"),
                                regionOrCountryEn = obj.getString("countryEn"),
                                countryCode = obj.getString("countryCode"),
                                latitude = obj.getDouble("lat"),
                                longitude = obj.getDouble("lon"),
                                elevationMeters = obj.optInt("elev", 0),
                                timezoneId = obj.getString("tz"),
                                isIran = false
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
            cachedInternational = loaded
            return iranGlobalCities + loaded
        }
    }

    fun all(context: Context? = null): List<GlobalCity> =
        if (context != null) ensureLoaded(context) else iranGlobalCities + cachedInternational.orEmpty()

    fun iranOnly(): List<GlobalCity> = iranGlobalCities

    fun internationalOnly(context: Context? = null): List<GlobalCity> =
        (if (context != null) ensureLoaded(context) else all()).filterNot { it.isIran }

    fun findById(id: String, context: Context? = null): GlobalCity =
        all(context).firstOrNull { it.id == id } ?: iranGlobalCities.first()

    fun findByIdOrNull(id: String, context: Context? = null): GlobalCity? =
        all(context).firstOrNull { it.id == id }

    fun findNearestCity(
        lat: Double,
        lon: Double,
        maxDistanceKm: Double = 120.0,
        context: Context? = null
    ): GlobalCity? {
        var best: GlobalCity? = null
        var bestDist = Double.MAX_VALUE
        for (city in all(context)) {
            val d = IranCities.haversineKm(lat, lon, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return if (bestDist <= maxDistanceKm) best else null
    }

    fun search(query: String, cities: List<GlobalCity>): List<GlobalCity> {
        val q = IranCities.normalizePersian(query)
        if (q.isEmpty()) return cities
        return cities.filter { c ->
            IranCities.normalizePersian(c.nameFa).contains(q) ||
                IranCities.normalizePersian(c.nameAr).contains(q) ||
                c.nameEn.contains(q, ignoreCase = true) ||
                IranCities.normalizePersian(c.regionOrCountryFa).contains(q) ||
                IranCities.normalizePersian(c.regionOrCountryAr).contains(q) ||
                c.regionOrCountryEn.contains(q, ignoreCase = true)
        }
    }
}
