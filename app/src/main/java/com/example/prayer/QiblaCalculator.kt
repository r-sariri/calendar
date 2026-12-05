package com.example.prayer

import com.example.calendar.AppLanguage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure offline Qibla & great-circle distance calculator to the Kaaba (21.4225° N, 39.8262° E).
 * Uses the spherical Earth model for bearing and Haversine formula for distance.
 */
object QiblaCalculator {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0088

    /**
     * Returns initial great-circle Qibla azimuth in degrees [0.0, 360.0) clockwise from true north.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        if (!latitude.isFinite() || !longitude.isFinite()) return 0.0
        val lat1 = Math.toRadians(latitude.coerceIn(-89.9999, 89.9999))
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return ((deg % 360.0) + 360.0) % 360.0
    }

    /**
     * Returns great-circle distance in kilometers from (latitude, longitude) to Kaaba.
     */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        if (!latitude.isFinite() || !longitude.isFinite()) return 0
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLat = lat2 - lat1
        val dLon = lon2 - lon1
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt().coerceAtLeast(0)
    }

    /**
     * Returns shortest signed angular difference in degrees in [-180.0, +180.0] from [currentDeg] to [targetDeg].
     */
    fun shortestSignedAngleDelta(currentDeg: Double, targetDeg: Double): Double {
        var delta = (targetDeg - currentDeg) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }

    fun isAligned(headingTrueDeg: Double, qiblaBearingDeg: Double, toleranceDeg: Double = 3.0): Boolean {
        return abs(shortestSignedAngleDelta(headingTrueDeg, qiblaBearingDeg)) <= toleranceDeg
    }

    /**
     * Circular moving smooth step for azimuth angles using sin/cos decomposition so 359° <-> 0°
     * wraps smoothly without needle jumping.
     */
    fun smoothAzimuth(previousDeg: Double, nextDeg: Double, alpha: Double = 0.16): Double {
        val prevRad = Math.toRadians(previousDeg)
        val nextRad = Math.toRadians(nextDeg)
        val sinVal = (1.0 - alpha) * sin(prevRad) + alpha * sin(nextRad)
        val cosVal = (1.0 - alpha) * cos(prevRad) + alpha * cos(nextRad)
        val deg = Math.toDegrees(atan2(sinVal, cosVal))
        return ((deg % 360.0) + 360.0) % 360.0
    }

    fun cardinalDirection(bearingDeg: Double, language: AppLanguage): String {
        val normalized = ((bearingDeg % 360.0) + 360.0) % 360.0
        val idx = (((normalized + 22.5) / 45.0).toInt()) % 8
        return when (language) {
            AppLanguage.PERSIAN -> when (idx) {
                0 -> "شمال"
                1 -> "شمال‌شرق"
                2 -> "شرق"
                3 -> "جنوب‌شرق"
                4 -> "جنوب"
                5 -> "جنوب‌غرب"
                6 -> "غرب"
                else -> "شمال‌غرب"
            }
            AppLanguage.ARABIC -> when (idx) {
                0 -> "الشمال"
                1 -> "الشمال الشرقي"
                2 -> "الشرق"
                3 -> "الجنوب الشرقي"
                4 -> "الجنوب"
                5 -> "الجنوب الغربي"
                6 -> "الغرب"
                else -> "الشمال الغربي"
            }
            AppLanguage.ENGLISH -> when (idx) {
                0 -> "North (N)"
                1 -> "Northeast (NE)"
                2 -> "East (E)"
                3 -> "Southeast (SE)"
                4 -> "South (S)"
                5 -> "Southwest (SW)"
                6 -> "West (W)"
                else -> "Northwest (NW)"
            }
        }
    }

    /**
     * Converts the z-world component (R[8]) of a 3x3 device-to-world rotation matrix into
     * degrees of tilt away from horizontal face-up (0° = flat screen up, 90° = upright).
     */
    fun tiltDegreesFromRotationMatrixZ(rz: Double): Double {
        if (!rz.isFinite()) return 0.0
        return Math.toDegrees(kotlin.math.acos(rz.coerceIn(-1.0, 1.0)))
    }

    /**
     * Returns true when the device is held within [maxTiltDeg] (default 35°) of horizontal.
     */
    fun isPhoneFlat(tiltDeg: Double, maxTiltDeg: Double = 35.0): Boolean {
        return tiltDeg.isFinite() && tiltDeg <= maxTiltDeg
    }
}
