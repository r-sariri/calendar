package com.example.ui.components

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.prayer.QiblaCalculator
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class TrueHeadingState(
    val hasCompassSensor: Boolean,
    val smoothedHeadingDeg: Double,
    val declinationDeg: Double,
    val sensorAccuracy: Int,
    val tiltFromHorizontalDeg: Double = 0.0
) {
    val needsCalibration: Boolean
        get() = hasCompassSensor && sensorAccuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    val isFlat: Boolean
        get() = !hasCompassSensor || QiblaCalculator.isPhoneFlat(tiltFromHorizontalDeg)
}

@Composable
internal fun rememberTrueNorthHeading(lat: Double, lon: Double): TrueHeadingState {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val rotationSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    val accelSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    val magSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }
    val hasCompassSensor = rotationSensor != null || (accelSensor != null && magSensor != null)

    var smoothedHeading by remember { mutableDoubleStateOf(0.0) }
    var smoothedTiltDeg by remember { mutableDoubleStateOf(0.0) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    val declinationDeg = remember(lat, lon) {
        runCatching {
            GeomagneticField(
                lat.toFloat(),
                lon.toFloat(),
                1200f,
                System.currentTimeMillis()
            ).declination.toDouble()
        }.getOrDefault(0.0)
    }

    DisposableEffect(sensorManager, rotationSensor, accelSensor, magSensor, declinationDeg) {
        if (sensorManager == null || !hasCompassSensor) {
            onDispose { }
        } else {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)
            val accelValues = FloatArray(3)
            val magValues = FloatArray(3)
            var hasAccel = false
            var hasMag = false

            var hasHeadingSample = false
            var hasTiltSample = false

            fun applyTrueHeading(magneticAzimuthDeg: Double) {
                val trueHeading = ((magneticAzimuthDeg + declinationDeg) % 360.0 + 360.0) % 360.0
                smoothedHeading = if (!hasHeadingSample) {
                    hasHeadingSample = true
                    trueHeading
                } else {
                    QiblaCalculator.smoothAzimuth(smoothedHeading, trueHeading, alpha = 0.16)
                }
            }

            fun mapMatrixToDisplayAndReadAzimuth() {
                val rawTilt = QiblaCalculator.tiltDegreesFromRotationMatrixZ(rotationMatrix[8].toDouble())
                smoothedTiltDeg = if (!hasTiltSample) {
                    hasTiltSample = true
                    rawTilt
                } else {
                    smoothedTiltDeg * 0.72 + rawTilt * 0.28
                }
                val rotation = currentDisplayRotationCompat(context)
                val (axisX, axisY) = when (rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientationAngles)
                val deg = ((Math.toDegrees(orientationAngles[0].toDouble()) % 360.0) + 360.0) % 360.0
                applyTrueHeading(deg)
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            mapMatrixToDisplayAndReadAzimuth()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, accelValues, 0, minOf(3, event.values.size))
                            hasAccel = true
                            if (rotationSensor == null && hasMag &&
                                SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)
                            ) {
                                mapMatrixToDisplayAndReadAzimuth()
                            }
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, magValues, 0, minOf(3, event.values.size))
                            hasMag = true
                            if (rotationSensor == null && hasAccel &&
                                SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)
                            ) {
                                mapMatrixToDisplayAndReadAzimuth()
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                        sensorAccuracy = accuracy
                    }
                }
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
                magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return TrueHeadingState(
        hasCompassSensor = hasCompassSensor,
        smoothedHeadingDeg = smoothedHeading,
        declinationDeg = declinationDeg,
        sensorAccuracy = sensorAccuracy,
        tiltFromHorizontalDeg = smoothedTiltDeg
    )
}

@Composable
internal fun DismissibleCalibrationBanner(
    text: String,
    dismissContentDescription: String,
    onDismiss: () -> Unit,
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(theme.holidaySoft)
            .border(1.2.dp, theme.holiday.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = theme.holiday,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("${testTag}_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = dismissContentDescription,
                    tint = theme.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CompassScreen(
    settings: UserSettings,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)
    val (lat, lon) = settings.activeCoordinates()

    val headingState = rememberTrueNorthHeading(lat = lat, lon = lon)
    var calibrationDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(headingState.needsCalibration) {
        if (!headingState.needsCalibration) {
            calibrationDismissed = false
        }
    }

    val headingDeg = (headingState.smoothedHeadingDeg.roundToInt() % 360 + 360) % 360
    val headingFormatted = CalendarMath.formatInt(headingDeg, settings.digitStyle)
    val cardinalName = QiblaCalculator.cardinalDirection(headingState.smoothedHeadingDeg, lang)
    val canvasTypeface = remember(context, lang) {
        val fontRes = when (lang) {
            AppLanguage.PERSIAN -> R.font.vazirmatn_bold
            AppLanguage.ARABIC -> R.font.cairo
            AppLanguage.ENGLISH -> R.font.plus_jakarta_sans
        }
        runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: android.graphics.Typeface.DEFAULT_BOLD
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = strings.compassTitle,
                    subtitle = settings.activeLocationLabel(),
                    onBack = onBack,
                    backContentDescription = strings.backBtn
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (headingState.hasCompassSensor) {
                        ThemedCard(showAccentDivider = false) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "$headingFormatted°  $cardinalName",
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    color = theme.accent,
                                    modifier = Modifier.testTag("compass_heading_text")
                                )
                                Text(
                                    text = strings.compassMagneticHeadingLabel,
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    color = theme.textMuted
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .aspectRatio(1f)
                                        .padding(6.dp)
                                        .testTag("compass_dial"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val dialBg = theme.surfaceSoft
                                    val ringColor = theme.panelBorder
                                    val tickColor = theme.textMuted
                                    val northColor = theme.holiday
                                    val primaryColor = theme.textPrimary
                                    val accentColor = theme.accent

                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = minOf(size.width, size.height) * 0.46f
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f

                                        drawCircle(
                                            color = dialBg,
                                            radius = r,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(
                                            color = ringColor,
                                            radius = r,
                                            center = Offset(cx, cy),
                                            style = Stroke(width = 3.5f)
                                        )

                                        val cardinalLabelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                            typeface = canvasTypeface
                                            textSize = r * 0.135f
                                            textAlign = android.graphics.Paint.Align.CENTER
                                        }

                                        // Rotate dial inversely by True North heading
                                        rotate(degrees = -headingState.smoothedHeadingDeg.toFloat(), pivot = Offset(cx, cy)) {
                                            for (deg in 0 until 360 step 10) {
                                                val rad = (deg - 90.0) * PI / 180.0
                                                val isCardinal = deg % 90 == 0
                                                val isMajor = deg % 30 == 0
                                                val innerR = when {
                                                    isCardinal -> r * 0.78f
                                                    isMajor -> r * 0.84f
                                                    else -> r * 0.90f
                                                }
                                                val outerR = r * 0.96f
                                                drawLine(
                                                    color = if (deg == 0) northColor else tickColor.copy(alpha = if (isMajor) 0.85f else 0.40f),
                                                    start = Offset(cx + innerR * cos(rad).toFloat(), cy + innerR * sin(rad).toFloat()),
                                                    end = Offset(cx + outerR * cos(rad).toFloat(), cy + outerR * sin(rad).toFloat()),
                                                    strokeWidth = if (isCardinal) 4f else if (isMajor) 2.5f else 1.4f,
                                                    cap = StrokeCap.Round
                                                )
                                            }

                                            // North needle triangle
                                            val northNeedle = Path().apply {
                                                moveTo(cx, cy - r * 0.56f)
                                                lineTo(cx - r * 0.08f, cy)
                                                lineTo(cx + r * 0.08f, cy)
                                                close()
                                            }
                                            drawPath(northNeedle, color = northColor)

                                            // South counterweight triangle
                                            val southNeedle = Path().apply {
                                                moveTo(cx, cy + r * 0.50f)
                                                lineTo(cx - r * 0.07f, cy)
                                                lineTo(cx + r * 0.07f, cy)
                                                close()
                                            }
                                            drawPath(southNeedle, color = accentColor.copy(alpha = 0.65f))

                                            // Cardinal text markers N / E / S / W
                                            val labelR = r * 0.65f
                                            val cardinals = listOf(
                                                0.0 to strings.cardinalNorthShort,
                                                90.0 to strings.cardinalEastShort,
                                                180.0 to strings.cardinalSouthShort,
                                                270.0 to strings.cardinalWestShort
                                            )
                                            cardinals.forEach { (deg, lbl) ->
                                                val rad = (deg - 90.0) * PI / 180.0
                                                val lx = cx + labelR * cos(rad).toFloat()
                                                val ly = cy + labelR * sin(rad).toFloat() + cardinalLabelPaint.textSize * 0.35f
                                                cardinalLabelPaint.color = if (deg == 0.0) northColor.toArgb() else primaryColor.toArgb()
                                                drawContext.canvas.nativeCanvas.drawText(lbl, lx, ly, cardinalLabelPaint)
                                            }
                                        }

                                        drawCircle(color = primaryColor, radius = 9f, center = Offset(cx, cy))
                                        // Fixed device-top lubber line
                                        drawLine(
                                            color = accentColor,
                                            start = Offset(cx, cy - r * 1.05f),
                                            end = Offset(cx, cy - r * 0.90f),
                                            strokeWidth = 5f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }

                        if (headingState.needsCalibration && !calibrationDismissed) {
                            DismissibleCalibrationBanner(
                                text = strings.qiblaCalibrationTip,
                                dismissContentDescription = strings.dismiss,
                                onDismiss = { calibrationDismissed = true },
                                testTag = "compass_calibration_banner"
                            )
                        }
                    } else {
                        ThemedCard(showAccentDivider = true) {
                            Icon(
                                imageVector = Icons.Outlined.Explore,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.qiblaNoSensorError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    ThemedCard(showAccentDivider = false) {
                        val decStr = CalendarMath.formatDigits("%.1f°".format(headingState.declinationDeg), settings.digitStyle)
                        Text(
                            text = "${strings.compassTrueNorthNote} ($decStr)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
internal fun currentDisplayRotationCompat(context: Context): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull()?.let { return it }
    }
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    return runCatching { wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0 }.getOrDefault(Surface.ROTATION_0)
}
