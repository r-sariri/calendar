package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarSystem
import com.example.data.EventType
import com.example.data.InputSanitizer
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.DayDetailState
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.displayFontFamilyFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GreetingCardMakerScreen(
    settings: UserSettings,
    selectedDayDetail: DayDetailState,
    initialEventType: EventType = EventType.BIRTHDAY,
    initialRecipient: String = "",
    initialDateLine: String? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val displayFont = displayFontFamilyFor(lang)
    val scope = rememberCoroutineScope()

    var eventType by remember { mutableStateOf(initialEventType) }
    var templateId by remember { mutableStateOf(settings.selectedThemeId) }
    var recipient by remember { mutableStateOf(initialRecipient) }
    val defaultDateStr = remember(selectedDayDetail, lang, settings.calendarType) {
        initialDateLine?.takeIf { it.isNotBlank() } ?: CalendarSystem.formatFullDate(
            settings.calendarType,
            selectedDayDetail.cell.jdn,
            lang
        )
    }
    var dateLine by remember { mutableStateOf(defaultDateStr) }
    val presets = remember(eventType, lang) {
        GreetingCardRenderer.presetMessages(eventType, lang)
    }
    var messageText by remember { mutableStateOf(presets.first()) }
    var inkChoice by remember { mutableStateOf(CardInkChoice.INK_WHITE) }
    var fontChoice by remember { mutableStateOf(CardFontChoice.ESTEDAD) }
    var sizeOption by remember { mutableStateOf(CardSizeOption.PORTRAIT_4_5) }

    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }

    val safSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        true
                    }.getOrDefault(false)
                }
                statusMessage = if (ok) {
                    strings.cardSavedMsg
                } else {
                    when (lang) {
                        AppLanguage.PERSIAN -> "ذخیره‌سازی تصویر ناموفق بود."
                        AppLanguage.ARABIC -> "تعذّر حفظ الصورة."
                        AppLanguage.ENGLISH -> "Could not save image."
                    }
                }
            }
        }
    }

    val currentRequest = GreetingCardRequest(
        templateId = templateId,
        message = InputSanitizer.sanitizeNote(messageText),
        recipient = InputSanitizer.sanitizeSingleLine(recipient, 60),
        dateLine = InputSanitizer.sanitizeSingleLine(dateLine, 80),
        eventType = eventType,
        inkChoice = inkChoice,
        fontChoice = fontChoice,
        sizeOption = sizeOption,
        language = lang
    )

    LaunchedEffect(
        templateId,
        messageText,
        recipient,
        dateLine,
        eventType,
        inkChoice,
        fontChoice,
        sizeOption,
        lang
    ) {
        val rendered = withContext(Dispatchers.Default) {
            GreetingCardRenderer.renderGreetingCardBitmap(context, currentRequest, previewScale = 0.48f)
        }
        previewBitmap = rendered.asImageBitmap()
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                RoyalTopBar(
                    title = strings.cardMakerTitle,
                    subtitle = when (lang) {
                        AppLanguage.PERSIAN -> "طراحی کارت تبریک با تم‌های ماه‌نگار"
                        AppLanguage.ARABIC -> "تصميم بطاقات التهنئة بسمات ماه‌نغار"
                        AppLanguage.ENGLISH -> "Design & share greeting cards"
                    },
                    onBack = onBack,
                    backContentDescription = strings.backBtn
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Live Card Preview
                    val ratio = sizeOption.widthPx.toFloat() / sizeOption.heightPx.toFloat()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(20.dp))
                            .background(theme.surfaceSoft)
                            .border(1.5.dp, theme.panelBorder, RoundedCornerShape(20.dp))
                            .testTag("card_maker_preview"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = strings.cardMakerTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = when (lang) {
                                    AppLanguage.PERSIAN -> "در حال آماده‌سازی..."
                                    AppLanguage.ARABIC -> "جاري التحضير..."
                                    AppLanguage.ENGLISH -> "Preparing..."
                                },
                                color = theme.textMuted
                            )
                        }
                    }

                    // Template Picker (11 templates: 9 themes + 2 solid neutral)
                    ThemedCard {
                        Text(
                            text = strings.cardTemplateLabel,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(GreetingCardRenderer.allTemplates, key = { it.id }) { tpl ->
                                val selected = tpl.id == templateId
                                val thumb = tpl.themeTokens?.let { rememberLazyThemeThumb(it.id) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (selected) 2.2.dp else 1.dp,
                                            color = if (selected) theme.accent else theme.panelBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            templateId = tpl.id
                                            inkChoice = tpl.recommendedInk
                                        }
                                        .padding(4.dp)
                                        .testTag("card_tpl_${tpl.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp, 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(tpl.solidBgStart), Color(tpl.solidBgEnd))
                                                )
                                            )
                                    ) {
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = tpl.localizedName(lang),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tpl.localizedName(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) theme.accent else theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Text, Occasion Type & Preset Messages
                    ThemedCard {
                        Text(
                            text = when (lang) {
                                AppLanguage.PERSIAN -> "متن و مشخصات کارت"
                                AppLanguage.ARABIC -> "محتوى البطاقة والمناسبة"
                                AppLanguage.ENGLISH -> "Card Content"
                            },
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                EventType.BIRTHDAY,
                                EventType.WEDDING,
                                EventType.ANNIVERSARY,
                                EventType.CUSTOM
                            ).forEach { type ->
                                RoyalPillButton(
                                    text = "${type.emoji} ${type.localizedLabel(lang)}",
                                    selected = eventType == type,
                                    onClick = {
                                        eventType = type
                                        messageText = GreetingCardRenderer.presetMessages(type, lang).first()
                                    },
                                    testTag = "card_type_${type.name.lowercase()}"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.PERSIAN -> "پیام‌های آماده:"
                                AppLanguage.ARABIC -> "رسائل جاهزة:"
                                AppLanguage.ENGLISH -> "Preset wishes:"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            presets.forEachIndexed { idx, preset ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (messageText == preset) theme.selectedHighlight else theme.surfaceSoft)
                                        .border(1.dp, theme.panelBorder, RoundedCornerShape(10.dp))
                                        .clickable { messageText = preset }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("card_preset_$idx")
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { if (it.length <= 60) recipient = it },
                            label = { Text(strings.cardRecipientLabel) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent,
                                unfocusedBorderColor = theme.panelBorder,
                                focusedTextColor = theme.textPrimary,
                                unfocusedTextColor = theme.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_recipient_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { if (it.length <= 280) messageText = it },
                            label = { Text(strings.cardMessageLabel) },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent,
                                unfocusedBorderColor = theme.panelBorder,
                                focusedTextColor = theme.textPrimary,
                                unfocusedTextColor = theme.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_message_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = dateLine,
                            onValueChange = { if (it.length <= 80) dateLine = it },
                            label = { Text(strings.cardDateLineLabel) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent,
                                unfocusedBorderColor = theme.panelBorder,
                                focusedTextColor = theme.textPrimary,
                                unfocusedTextColor = theme.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_date_input")
                        )
                    }

                    // Typography, Color & Size Options
                    ThemedCard {
                        Text(
                            text = when (lang) {
                                AppLanguage.PERSIAN -> "فونت، رنگ متن و ابعاد"
                                AppLanguage.ARABIC -> "الخط واللون والحجم"
                                AppLanguage.ENGLISH -> "Style & Size"
                            },
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.cardInkLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textMuted
                            )
                            CardInkChoice.entries.forEach { ink ->
                                val selected = ink == inkChoice
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(ink.colorInt))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) theme.accent else theme.panelBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { inkChoice = ink }
                                        .testTag("card_ink_${ink.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardFontChoice.entries.forEach { font ->
                                RoyalPillButton(
                                    text = font.localizedLabel(lang),
                                    selected = font == fontChoice,
                                    onClick = { fontChoice = font },
                                    testTag = "card_font_${font.name.lowercase()}"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardSizeOption.entries.forEach { sz ->
                                RoyalPillButton(
                                    text = sz.localizedLabel(lang),
                                    selected = sz == sizeOption,
                                    onClick = { sizeOption = sz },
                                    testTag = "card_size_${sz.name.lowercase()}"
                                )
                            }
                        }
                    }

                    if (statusMessage != null) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = SuccessMint
                        )
                    }

                    // Export & Share Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val fullBmp = withContext(Dispatchers.Default) {
                                        GreetingCardRenderer.renderGreetingCardBitmap(context, currentRequest, previewScale = 1f)
                                    }
                                    GreetingCardRenderer.shareBitmapViaChooser(
                                        context = context,
                                        bitmap = fullBmp,
                                        prefix = "mahnegar_card",
                                        chooserTitle = strings.cardShareBtn
                                    )
                                    fullBmp.recycle()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.buttonBg,
                                contentColor = theme.buttonText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("card_share_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.share)
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val fullBmp = withContext(Dispatchers.Default) {
                                        GreetingCardRenderer.renderGreetingCardBitmap(context, currentRequest, previewScale = 1f)
                                    }
                                    val savedDirectly = withContext(Dispatchers.IO) {
                                        GreetingCardRenderer.saveBitmapToGalleryQPlus(
                                            context,
                                            fullBmp,
                                            "mahnegar_card_${System.currentTimeMillis()}"
                                        )
                                    }
                                    if (savedDirectly) {
                                        fullBmp.recycle()
                                        statusMessage = strings.cardSavedMsg
                                    } else {
                                        pendingSaveBytes = withContext(Dispatchers.Default) {
                                            GreetingCardRenderer.compressUnderLimitJpeg(fullBmp)
                                        }
                                        fullBmp.recycle()
                                        safSaveLauncher.launch("mahnegar-card-${System.currentTimeMillis()}.jpg")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("card_save_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, tint = theme.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.cardSaveBtn, color = theme.textPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
