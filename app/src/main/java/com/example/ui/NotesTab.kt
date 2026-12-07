package com.example.ui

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteEntry
import com.example.model.ScheduleEngine
import com.example.model.SimpleDate
import com.example.model.paletteFor
import com.example.ui.theme.LocalScheduleColors

private enum class NotesFilter(val label: String) {
    ALL("Все"),
    UPCOMING("Предстоящие"),
    PAST("Прошедшие"),
}

@Composable
fun NotesTab(
    notes: List<NoteEntry>,
    today: SimpleDate,
    onOpenDay: (SimpleDate) -> Unit,
    onDeleteNote: (SimpleDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NotesFilter.ALL) }

    val filtered = remember(notes, query, filter) {
        val q = query.trim().lowercase()
        notes.filter { entry ->
            val matchesFilter = when (filter) {
                NotesFilter.ALL -> true
                NotesFilter.UPCOMING -> !entry.isPast
                NotesFilter.PAST -> entry.isPast
            }
            val matchesQuery = q.isEmpty() ||
                entry.note.lowercase().contains(q) ||
                entry.date.fullDateRu().lowercase().contains(q) ||
                entry.type.labelRu.lowercase().contains(q)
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
            options = NotesFilter.entries.map { it.label },
            selectedIndex = NotesFilter.entries.indexOf(filter),
            onSelect = { idx -> filter = NotesFilter.entries[idx] },
        )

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
                        text = if (notes.isEmpty()) "Заметок пока нет" else "Ничего не найдено",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (notes.isEmpty()) {
                            "Нажмите «+ Сегодня» или выберите любой день в календаре, чтобы оставить заметку о смене или подмене."
                        } else {
                            "Попробуйте изменить поисковый запрос или переключить фильтр."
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
                        onDelete = { onDeleteNote(entry.date) },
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
    onDelete: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val palette = colors.paletteFor(entry.type)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
                            "${entry.type.shortRu} • ${ScheduleEngine.formatHours(entry.hours)}ч"
                        } else {
                            entry.type.shortRu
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
                            color = Color.White,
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
                color = colors.text,
                lineHeight = 19.sp,
            )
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
