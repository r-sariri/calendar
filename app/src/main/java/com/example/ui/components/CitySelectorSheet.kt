package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.LocationMode
import com.example.data.UserSettings
import com.example.prayer.IranCities
import com.example.prayer.IranCity
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import java.util.Locale

/**
 * Full-screen searchable Iranian city picker grouped by province,
 * shared by both Prayer Times and 7-day Weather.
 */
@Composable
fun CitySelectorSheet(
    settings: UserSettings,
    locationFeedback: String?,
    onClearLocationFeedback: () -> Unit,
    onSelectCity: (IranCity) -> Unit,
    onRequestGpsLocation: () -> Unit,
    onSaveManualCoordinates: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val dir = if (lang == AppLanguage.PERSIAN) LayoutDirection.Rtl else LayoutDirection.Ltr
    var query by remember { mutableStateOf("") }
    var showManualCoordsDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestGpsLocation()
        }
    }

    val groupedCities = remember(query, lang) {
        val normQuery = IranCities.normalizePersian(query)
        val filtered = if (normQuery.isEmpty()) {
            IranCities.all
        } else {
            IranCities.all.filter { city ->
                IranCities.normalizePersian(city.nameFa).contains(normQuery) ||
                    city.nameEn.lowercase(Locale.US).contains(normQuery) ||
                    IranCities.normalizePersian(city.provinceFa).contains(normQuery) ||
                    city.provinceEn.lowercase(Locale.US).contains(normQuery)
            }
        }
        filtered.groupBy { city ->
            if (lang == AppLanguage.PERSIAN) city.provinceFa else city.provinceEn
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides dir) {
            ThemedScreenBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    RoyalTopBar(
                        title = if (lang == AppLanguage.PERSIAN) "انتخاب شهر" else "Select City",
                        subtitle = if (lang == AppLanguage.PERSIAN) {
                            "مشترک برای آب‌وهوا و اوقات شرعی • فعلی: ${settings.activeLocationLabel()}"
                        } else {
                            "Shared for Weather & Prayer • Current: ${settings.activeLocationLabel()}"
                        },
                        onBack = onDismiss,
                        backContentDescription = if (lang == AppLanguage.PERSIAN) "بستن" else "Close"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Search box + GPS & Manual buttons inside themed header card
                        ThemedCard(showAccentDivider = false) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = theme.accent
                                    )
                                },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = if (lang == AppLanguage.PERSIAN) "پاک کردن" else "Clear",
                                                tint = theme.textMuted
                                            )
                                        }
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = if (lang == AppLanguage.PERSIAN) {
                                            "جستجوی شهر یا استان (مثلاً تهران، شیراز)..."
                                        } else {
                                            "Search city or province..."
                                        },
                                        color = theme.textMuted
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = theme.accent,
                                    unfocusedBorderColor = theme.panelBorder,
                                    focusedTextColor = theme.textPrimary,
                                    unfocusedTextColor = theme.textPrimary,
                                    focusedContainerColor = theme.cardBg,
                                    unfocusedContainerColor = theme.surfaceSoft
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("city_search_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Brush.horizontalGradient(listOf(theme.buttonBg, theme.accent)))
                                        .border(1.dp, theme.goldHighlight.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                                        .clickable {
                                            onClearLocationFeedback()
                                            val hasPerm = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPerm) {
                                                onRequestGpsLocation()
                                            } else {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
                                                )
                                            }
                                        }
                                        .testTag("city_current_location_button")
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = null,
                                        tint = theme.buttonText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (lang == AppLanguage.PERSIAN) "موقعیت فعلی من" else "My Location",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = theme.buttonText,
                                        maxLines = 1
                                    )
                                }

                                RoyalPillButton(
                                    text = if (lang == AppLanguage.PERSIAN) "مختصات دستی" else "Coordinates",
                                    selected = settings.locationMode == LocationMode.MANUAL,
                                    onClick = { showManualCoordsDialog = true },
                                    modifier = Modifier.weight(0.9f),
                                    testTag = "city_manual_coords_button"
                                )
                            }

                            if (locationFeedback != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = locationFeedback,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.accent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Grouped Cities List
                        if (groupedCities.isEmpty()) {
                            ThemedCard(showAccentDivider = true) {
                                Text(
                                    text = if (lang == AppLanguage.PERSIAN) {
                                        "شهری با این نام پیدا نشد"
                                    } else {
                                        "No matching city found"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                groupedCities.forEach { (provinceName, cities) ->
                                    item(key = "prov_$provinceName") {
                                        Text(
                                            text = if (lang == AppLanguage.PERSIAN) {
                                                "استان $provinceName"
                                            } else {
                                                "$provinceName Province"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = theme.backdropTextColor(),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    items(cities, key = { it.id }) { city ->
                                        val isSelected = settings.locationMode == LocationMode.CITY &&
                                            settings.selectedCityId == city.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (isSelected) {
                                                        Brush.horizontalGradient(
                                                            listOf(theme.cardBg, theme.selectedHighlight)
                                                        )
                                                    } else {
                                                        Brush.horizontalGradient(
                                                            listOf(theme.cardBg, theme.surfaceSoft)
                                                        )
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected) 1.6.dp else 1.dp,
                                                    color = if (isSelected) theme.accent else theme.panelBorder,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .clickable {
                                                    onClearLocationFeedback()
                                                    onSelectCity(city)
                                                }
                                                .testTag("city_item_${city.id}")
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) theme.buttonBg else theme.surfaceSoft
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSelected) Icons.Outlined.Check else Icons.Outlined.LocationOn,
                                                        contentDescription = null,
                                                        tint = if (isSelected) theme.buttonText else theme.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = if (lang == AppLanguage.PERSIAN) city.nameFa else city.nameEn,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                        ),
                                                        color = theme.textPrimary
                                                    )
                                                    Text(
                                                        text = if (lang == AppLanguage.PERSIAN) {
                                                            "${city.provinceFa} • ارتفاع ${CalendarMath.formatInt(city.elevationMeters, settings.digitStyle)} متر"
                                                        } else {
                                                            "${city.provinceEn} • ${city.elevationMeters} m"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = theme.textMuted
                                                    )
                                                }
                                            }
                                            Text(
                                                text = CalendarMath.formatDigits(
                                                    String.format(Locale.US, "%.2f, %.2f", city.latitude, city.longitude),
                                                    settings.digitStyle
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = theme.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualCoordsDialog) {
        val (curLat, curLon) = settings.activeCoordinates()
        ManualCoordinatesDialog(
            initialLat = curLat,
            initialLon = curLon,
            language = lang,
            onDismiss = { showManualCoordsDialog = false },
            onSave = { newLat, newLon ->
                onSaveManualCoordinates(newLat, newLon)
                showManualCoordsDialog = false
                onDismiss()
            }
        )
    }
}

@Composable
fun ManualCoordinatesDialog(
    initialLat: Double,
    initialLon: Double,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.4f", initialLat)) }
    var lonText by remember { mutableStateOf(String.format(Locale.US, "%.4f", initialLon)) }

    Dialog(onDismissRequest = onDismiss) {
        ThemedCard {
            Text(
                text = if (language == AppLanguage.PERSIAN) "مختصات جغرافیایی دستی" else "Custom Coordinates",
                fontFamily = EstedadFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text(if (language == AppLanguage.PERSIAN) "عرض جغرافیایی (Latitude)" else "Latitude") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = lonText,
                onValueChange = { lonText = it },
                label = { Text(if (language == AppLanguage.PERSIAN) "طول جغرافیایی (Longitude)" else "Longitude") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoyalPillButton(
                    text = if (language == AppLanguage.PERSIAN) "انصراف" else "Cancel",
                    selected = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                RoyalPillButton(
                    text = if (language == AppLanguage.PERSIAN) "ذخیره" else "Save",
                    selected = true,
                    onClick = {
                        val parsedLat = latText.toDoubleOrNull() ?: initialLat
                        val parsedLon = lonText.toDoubleOrNull() ?: initialLon
                        onSave(parsedLat, parsedLon)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
