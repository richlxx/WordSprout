package com.wordsprout.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.data.Book
import com.wordsprout.app.data.Word
import com.wordsprout.app.data.WordRecord
import com.wordsprout.app.ui.theme.Handwriting
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.viewmodel.AppViewModel

@Composable
fun LibraryScreen(vm: AppViewModel) {
    val books = vm.books
    if (books.isEmpty()) return
    var selected by rememberSaveable { mutableStateOf(0) }
    val index = selected.coerceIn(0, books.lastIndex)
    val records = vm.progress.records
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val onSpeak: (String) -> Unit = { vm.speak(it) }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight()
                    .padding(start = 24.dp, top = 24.dp, end = 12.dp, bottom = 12.dp),
            ) {
                Text(
                    "词库",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(books.size) { i ->
                        val book = books[i]
                        val mastered = book.words.count { (records[it.id]?.box ?: 0) >= AppViewModel.MASTERED_BOX }
                        BookSelectorItem(
                            book = book,
                            selected = i == index,
                            mastered = mastered,
                            onClick = { selected = i },
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                BookPane(
                    book = books[index],
                    records = records,
                    onSpeak = onSpeak,
                    horizontalPadding = 28.dp,
                    topPadding = 30.dp,
                )
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Text(
                "词库",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(books.size) { i ->
                    FilterChip(
                        selected = i == index,
                        onClick = { selected = i },
                        label = { Text(books[i].title, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LeafGreenLight,
                            selectedLabelColor = LeafGreenDark,
                        ),
                    )
                }
            }
            BookPane(
                book = books[index],
                records = records,
                onSpeak = onSpeak,
                horizontalPadding = 20.dp,
                topPadding = 14.dp,
            )
        }
    }
}

@Composable
private fun BookPane(
    book: Book,
    records: Map<String, WordRecord>,
    onSpeak: (String) -> Unit,
    horizontalPadding: Dp,
    topPadding: Dp,
) {
    val mastered = book.words.count { (records[it.id]?.box ?: 0) >= AppViewModel.MASTERED_BOX }
    val fraction = if (book.words.isEmpty()) 0f else mastered.toFloat() / book.words.size
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
                bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${book.title} · ${book.words.size} 个单词",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = LeafGreen,
                    trackColor = LeafGreenLight,
                )
            }
            Text(
                "已掌握 $mastered",
                fontSize = 12.sp,
                color = SoftGray,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 8.dp,
                bottom = 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(book.words, key = { it.id }) { word ->
                WordRow(word = word, box = records[word.id]?.box, onSpeak = { onSpeak(word.text) })
            }
        }
    }
}

@Composable
private fun BookSelectorItem(book: Book, selected: Boolean, mastered: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = if (selected) LeafGreenLight else Color.White,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                book.title,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) LeafGreenDark else Ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${book.words.size} 词 · 已掌握 $mastered",
                fontSize = 11.sp,
                color = SoftGray,
            )
        }
    }
}

@Composable
private fun WordRow(word: Word, box: Int?, onSpeak: () -> Unit) {
    Surface(
        onClick = onSpeak,
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiBadge(
                emoji = word.emoji,
                letter = word.text.take(1),
                size = 48.dp,
                fontSize = 24.sp,
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    word.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    fontFamily = Handwriting,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (word.unit.isBlank()) word.meaning else "${word.meaning} · ${word.unit}",
                    fontSize = 12.sp,
                    color = SoftGray,
                )
            }
            StatusPill(box)
            Text(
                "🔊",
                fontSize = 15.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
