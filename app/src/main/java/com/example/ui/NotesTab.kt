package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteEntry
import com.example.model.ScheduleEngine
import com.example.model.SimpleDate
import com.example.model.paletteFor
import com.example.ui.theme.LocalScheduleColors

private enum class NotesFilter(val label: String) {
    ALL("Все"),
    UNREAD("Новые"),
    UPCOMING("Будущие"),
    PAST("Прошлые"),
}

@Composable
fun NotesTab(
    notes: List<NoteEntry>,
    today: SimpleDate,
    onOpenDay: (SimpleDate) -> Unit,
    onToggleRead: (SimpleDate) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNote: (SimpleDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NotesFilter.ALL) }

    val unreadCount = remember(notes) { notes.count { !it.isRead } }

    val filtered = remember(notes, query, filter) {
        val q = query.trim().lowercase()
        notes.filter { entry ->
            val matchesFilter = when (filter) {
                NotesFilter.ALL -> true
                NotesFilter.UNREAD -> !entry.isRead
                NotesFilter.UPCOMING -> !entry.isPast
                NotesFilter.PAST -> entry.isPast
            }
            val matchesQuery = q.isEmpty() ||
                entry.note.lowercase().contains(q) ||
                entry.date.fullDateRu().lowercase().contains(q) ||
                entry.displayLabel.lowercase().contains(q)
            matchesFilter && matchesQuery
        }.let { list ->
            if (filter == NotesFilter.PAST) list.reversed() else list
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Search + Quick Add Today
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по заметкам...", fontSize = 13.sp, color = colors.muted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp),
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.card,
                    unfocusedContainerColor = colors.card,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("notes_search_input"),
            )

            ActionPillButton(
                text = "Сегодня",
                icon = Icons.Rounded.Add,
                onClick = { onOpenDay(today) },
                isPrimary = true,
                testTagName = "notes_add_today",
            )
        }

        // Filter Chips
        SegmentedModeBar(
            options = NotesFilter.entries.map { tab ->
                if (tab == NotesFilter.UNREAD && unreadCount > 0) "${tab.label} ($unreadCount)" else tab.label
            },
            selectedIndex = NotesFilter.entries.indexOf(filter),
            onSelect = { idx -> filter = NotesFilter.entries[idx] },
        )

        // Quick "Mark all read" strip when there are unread notes
        AnimatedVisibility(visible = unreadCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.primarySoft)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMarkAllRead()
                    }
                    .testTag("notes_mark_all_read")
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Непрочитанных заметок: $unreadCount",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Прочитать все",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = colors.muted.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = when {
                            notes.isEmpty() -> "Заметок пока нет"
                            filter == NotesFilter.UNREAD -> "Все заметки прочитаны"
                            else -> "Ничего не найдено"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            notes.isEmpty() -> "Нажмите «+ Сегодня» или выберите любой день в календаре, чтобы оставить заметку о смене или подмене."
                            filter == NotesFilter.UNREAD -> "Новых непрочитанных заметок нет."
                            else -> "Попробуйте изменить поисковый запрос или переключить фильтр."
                        },
                        fontSize = 13.sp,
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = filtered,
                    key = { it.date.toKey() },
                ) { entry ->
                    NoteItemCard(
                        entry = entry,
                        onClick = { onOpenDay(entry.date) },
                        onToggleRead = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleRead(entry.date)
                        },
                        onDelete = { onDeleteNote(entry.date) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteItemCard(
    entry: NoteEntry,
    onClick: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val palette = colors.paletteFor(entry.type, entry.customColorKey)
    val cardBorder by animateColorAsState(
        targetValue = if (!entry.isRead) colors.noteDot.copy(alpha = 0.55f) else colors.border,
        animationSpec = tween(220),
        label = "note_border",
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entry.isRead) 0.72f else 1f,
        animationSpec = tween(220),
        label = "note_alpha",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (entry.isRead) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "note_check_scale",
    )

    val cardMod = if (colors.isLiquidGlass) {
        modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .liquidGlassSurface(
                cornerRadius = 22.dp,
                tint = Color(0x30161E2B),
                highlightStrength = if (entry.isRead) 0.75f else 1.0f,
            )
            .springScaleClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(start = 4.dp, top = 8.dp, bottom = 10.dp, end = 4.dp)
    } else {
        modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
            .springScaleClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(start = 4.dp, top = 8.dp, bottom = 10.dp, end = 4.dp)
    }

    Row(
        modifier = cardMod,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Checkmark toggle button (48dp accessible touch target)
        IconButton(
            onClick = onToggleRead,
            modifier = Modifier.testTag("note_read_check_${entry.date.toKey()}"),
        ) {
            Icon(
                imageVector = if (entry.isRead) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = if (entry.isRead) {
                    "Отметить как непрочитанную"
                } else {
                    "Отметить как прочитанную"
                },
                tint = if (entry.isRead) colors.sharedDot else colors.noteDot,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    },
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.bg)
                        .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (entry.hours > 0) {
                            "${entry.displayShortLabel} • ${ScheduleEngine.formatHours(entry.hours)}ч"
                        } else {
                            entry.displayShortLabel
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                    )
                }

                if (entry.isToday) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.primary)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "Сегодня",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary,
                        )
                    }
                }

                Text(
                    text = entry.date.toDisplayDate(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.muted,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.note,
                fontSize = 14.sp,
                color = if (entry.isRead) colors.muted else colors.text,
                textDecoration = if (entry.isRead) TextDecoration.LineThrough else TextDecoration.None,
                lineHeight = 19.sp,
            )

            if (entry.isRead) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Прочитано",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.sharedDot,
                )
            }
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Удалить заметку",
                tint = colors.muted,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
