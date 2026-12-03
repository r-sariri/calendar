package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppConstants
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.EventType
import com.example.data.EventsRepository
import com.example.data.InputSanitizer
import com.example.data.NotesRepository
import com.example.data.PersonalEvent
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.DayDetailState
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.LocalTextScale
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor

private sealed interface SavedNoteOrEventItem {
    val jdn: Int
    val dateLabel: String
    val sortKey: String

    data class NoteItem(
        override val jdn: Int,
        override val dateLabel: String,
        val text: String,
        override val sortKey: String
    ) : SavedNoteOrEventItem

    data class EventItem(
        override val jdn: Int,
        override val dateLabel: String,
        val event: PersonalEvent,
        val subtitle: String,
        override val sortKey: String
    ) : SavedNoteOrEventItem
}

@Composable
fun NotesScreen(
    detail: DayDetailState,
    todayJdn: Int,
    settings: UserSettings,
    notesMap: Map<String, String>,
    eventsList: List<PersonalEvent>,
    noteDraft: String,
    focusNoteNonce: Int,
    reduceMotion: Boolean,
    bottomBarPadding: Dp,
    onNoteDraftChange: (String) -> Unit,
    onSaveNote: (JalaliDate, String) -> Unit,
    onDeleteNote: (JalaliDate) -> Unit,
    onOpenAddEvent: () -> Unit,
    onOpenEditEvent: (PersonalEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onOpenCardMaker: (EventType, String, String?) -> Unit,
    onSelectSavedDate: (Int) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val scale = LocalTextScale.current
    val isRtl = lang.isRtl
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showDeleteNoteConfirm by remember { mutableStateOf(false) }
    var deleteEventCandidate by remember { mutableStateOf<PersonalEvent?>(null) }

    val allSavedItems = remember(notesMap, eventsList, settings.calendarType, lang, todayJdn) {
        val notes = NotesRepository.sortNotes(notesMap).map { (jDate, text) ->
            val jdn = CalendarMath.jalaliToJdn(jDate.year, jDate.month, jDate.day)
            val formatted = CalendarSystem.formatFullDate(settings.calendarType, jdn, lang)
            SavedNoteOrEventItem.NoteItem(
                jdn = jdn,
                dateLabel = formatted,
                text = text,
                sortKey = "note_${jdn}_${jDate.year}_${jDate.month}_${jDate.day}"
            )
        }
        val events = eventsList.map { ev ->
            val jdn = EventsRepository.findNextOccurrenceJdn(
                event = ev,
                fromJdn = todayJdn,
                hijriOffset = AppConstants.HIJRI_OFFSET,
                hijriType = HijriCalendarType.UMALQURA
            )
            val formatted = CalendarSystem.formatFullDate(settings.calendarType, jdn, lang)
            val timePart = ev.time?.let { "⏰ ${CalendarMath.formatDigits(it, settings.digitStyle)}" }
            val sub = listOfNotNull(
                ev.type.localizedLabel(lang),
                timePart,
                ev.note.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            SavedNoteOrEventItem.EventItem(
                jdn = jdn,
                dateLabel = formatted,
                event = ev,
                subtitle = sub,
                sortKey = "ev_${ev.id}"
            )
        }
        (notes + events).sortedBy { it.jdn }
    }

    val filteredItems = remember(allSavedItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            allSavedItems
        } else {
            allSavedItems.filter { item ->
                when (item) {
                    is SavedNoteOrEventItem.NoteItem ->
                        item.text.contains(q, ignoreCase = true) ||
                            item.dateLabel.contains(q, ignoreCase = true)
                    is SavedNoteOrEventItem.EventItem ->
                        item.event.title.contains(q, ignoreCase = true) ||
                            item.subtitle.contains(q, ignoreCase = true) ||
                            item.dateLabel.contains(q, ignoreCase = true)
                }
            }
        }
    }

    val cell = detail.cell
    val selectedFullDate = CalendarSystem.formatFullDate(settings.calendarType, cell.jdn, lang)

    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = bottomBarPadding + 16.dp
                    )
                    .testTag("notes_screen"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.navNotes,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = theme.backdropTextColor()
                    )
                    Text(
                        text = selectedFullDate,
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            color = theme.backdropTextColor().copy(alpha = 0.9f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Daily Note Editor for selected date (no '+' button)
                ThemedCard(showAccentDivider = false) {
                    DailyNoteEditor(
                        date = cell.jalali,
                        persistedNote = detail.noteText,
                        draft = noteDraft,
                        focusRequestNonce = focusNoteNonce,
                        cqw = 3.8f,
                        scale = scale,
                        language = lang,
                        reduceMotion = reduceMotion,
                        onDraftChange = onNoteDraftChange,
                        onSaveNote = onSaveNote,
                        onRequestDelete = { showDeleteNoteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Personal Events for selected date
                ThemedCard(showAccentDivider = false) {
                    PersonalEventsSection(
                        cell = cell,
                        settings = settings,
                        cqw = 3.8f,
                        scale = scale,
                        onOpenAddEvent = onOpenAddEvent,
                        onOpenEditEvent = onOpenEditEvent,
                        onRequestDeleteEvent = { deleteEventCandidate = it },
                        onOpenCardMaker = onOpenCardMaker,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Search Bar + Chronological List of All Saved Notes & Events
                ThemedCard(showAccentDivider = false) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.notesAllSavedTitle,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = theme.textPrimary
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = InputSanitizer
                                    .stripUnsafeControlChars(it, preserveNewlines = false)
                                    .take(80)
                            },
                            placeholder = {
                                Text(
                                    text = strings.notesSearchPlaceholder,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontSize = 14.sp,
                                        color = theme.textMuted
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = strings.search,
                                    tint = theme.accent
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("notes_search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.clear,
                                            tint = theme.textMuted
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 14.5.sp,
                                color = theme.textPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent,
                                unfocusedBorderColor = theme.panelBorder,
                                focusedContainerColor = theme.surfaceSoft,
                                unfocusedContainerColor = theme.surfaceSoft
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_search_input")
                        )

                        if (filteredItems.isEmpty()) {
                            Text(
                                text = if (searchQuery.isNotBlank()) strings.notesEmptySearch else strings.notesEmptyAll,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    color = theme.textMuted
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .testTag("notes_saved_empty")
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filteredItems.forEach { item ->
                                    when (item) {
                                        is SavedNoteOrEventItem.NoteItem -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(theme.surfaceSoft)
                                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                                                    .clickable { onSelectSavedDate(item.jdn) }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    .testTag("saved_note_item_${item.jdn}"),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(theme.accentSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.EditNote,
                                                        contentDescription = null,
                                                        tint = theme.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.dateLabel,
                                                        style = TextStyle(
                                                            fontFamily = bodyFont,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.5.sp,
                                                            color = theme.accent
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = item.text,
                                                        style = TextStyle(
                                                            fontFamily = bodyFont,
                                                            fontSize = 14.sp,
                                                            color = theme.textPrimary
                                                        ),
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        is SavedNoteOrEventItem.EventItem -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(theme.surfaceSoft)
                                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                                                    .clickable { onSelectSavedDate(item.jdn) }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    .testTag("saved_event_item_${item.event.id}"),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(theme.accentSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.EventAvailable,
                                                        contentDescription = null,
                                                        tint = theme.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${item.event.type.emoji} ${item.event.title}",
                                                        style = TextStyle(
                                                            fontFamily = bodyFont,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.5.sp,
                                                            color = theme.textPrimary
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = item.dateLabel,
                                                        style = TextStyle(
                                                            fontFamily = bodyFont,
                                                            fontWeight = FontWeight.Medium,
                                                            fontSize = 13.sp,
                                                            color = theme.accent
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (item.subtitle.isNotBlank()) {
                                                        Text(
                                                            text = item.subtitle,
                                                            style = TextStyle(
                                                                fontFamily = bodyFont,
                                                                fontSize = 13.sp,
                                                                color = theme.textMuted
                                                            ),
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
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
            }
        }
    }

    if (showDeleteNoteConfirm) {
        Dialog(onDismissRequest = { showDeleteNoteConfirm = false }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                ThemedCard {
                    Text(
                        text = strings.deleteNoteTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.deleteNoteMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.cancel,
                            selected = false,
                            onClick = { showDeleteNoteConfirm = false },
                            modifier = Modifier.weight(1f)
                        )
                        RoyalPillButton(
                            text = strings.delete,
                            selected = true,
                            onClick = {
                                onDeleteNote(detail.cell.jalali)
                                onNoteDraftChange("")
                                showDeleteNoteConfirm = false
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "confirm_delete_note"
                        )
                    }
                }
            }
        }
    }

    deleteEventCandidate?.let { ev ->
        Dialog(onDismissRequest = { deleteEventCandidate = null }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                ThemedCard {
                    Text(
                        text = strings.deleteEventTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.deleteEventMessage(ev.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.cancel,
                            selected = false,
                            onClick = { deleteEventCandidate = null },
                            modifier = Modifier.weight(1f)
                        )
                        RoyalPillButton(
                            text = strings.delete,
                            selected = true,
                            onClick = {
                                onDeleteEvent(ev.id)
                                deleteEventCandidate = null
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "confirm_delete_panel_event"
                        )
                    }
                }
            }
        }
    }
}
