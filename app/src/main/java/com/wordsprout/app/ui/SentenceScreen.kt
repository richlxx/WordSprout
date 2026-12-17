package com.wordsprout.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.R
import com.wordsprout.app.data.Book
import com.wordsprout.app.data.DialogueLine
import com.wordsprout.app.data.SentenceModule
import com.wordsprout.app.ui.theme.Handwriting
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.SunnyInk
import com.wordsprout.app.ui.theme.SunnyLight
import com.wordsprout.app.viewmodel.AppViewModel

private val RightBubble = Color(0xFFEDF6E3)
private val ActiveBubble = SunnyLight
private val BubblePanel = Color(0xFFFBF7EC)

@Composable
fun SentenceScreen(vm: AppViewModel) {
    val books = vm.books
    val sBooks = vm.sentenceBooks
    if (books.isEmpty() || sBooks.isEmpty()) return
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    var bookIndex by rememberSaveable {
        mutableStateOf(vm.progress.settings.startBookIndex.coerceIn(0, books.lastIndex))
    }
    var moduleIndex by rememberSaveable { mutableStateOf(0) }
    var practiceIndex by remember { mutableStateOf<Int?>(null) }

    val book = books[bookIndex.coerceIn(0, books.lastIndex)]
    val modules = sBooks.firstOrNull { it.id == book.id }?.modules.orEmpty()
    val mIndex = moduleIndex.coerceIn(0, (modules.size - 1).coerceAtLeast(0))

    val active = practiceIndex
    if (active != null && modules.isNotEmpty()) {
        DialoguePractice(
            vm = vm,
            bookId = book.id,
            module = modules[mIndex],
            startIndex = active.coerceIn(0, modules[mIndex].lines.lastIndex),
            wide = wide,
            onExit = { practiceIndex = null },
        )
    } else if (modules.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("这一册暂时没有对话内容", fontSize = 14.sp, color = SoftGray)
        }
    } else {
        DialogueList(
            vm = vm,
            books = books,
            bookIndex = bookIndex,
            onBookChange = {
                bookIndex = it
                moduleIndex = 0
            },
            bookId = book.id,
            modules = modules,
            moduleIndex = mIndex,
            onModuleChange = { moduleIndex = it },
            wide = wide,
            onOpen = { practiceIndex = it },
        )
    }
}

@Composable
private fun DialogueList(
    vm: AppViewModel,
    books: List<Book>,
    bookIndex: Int,
    onBookChange: (Int) -> Unit,
    bookId: String,
    modules: List<SentenceModule>,
    moduleIndex: Int,
    onModuleChange: (Int) -> Unit,
    wide: Boolean,
    onOpen: (Int) -> Unit,
) {
    val module = modules[moduleIndex]
    val repeat = AppViewModel.SENTENCE_REPEAT
    val readsOf = { line: DialogueLine -> vm.sentenceReads(bookId, module.unit, line.en) }
    val doneCount = module.lines.count { readsOf(it) >= repeat }
    val started = module.lines.any { readsOf(it) > 0 }
    val firstUnfinished = module.lines.indexOfFirst { readsOf(it) < repeat }.takeIf { it >= 0 } ?: 0
    val allDone = doneCount == module.lines.size
    val firstSpeaker = module.lines.firstOrNull()?.speaker

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 1000.dp else 680.dp)
                .fillMaxSize()
                .padding(horizontal = if (wide) 28.dp else 20.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("对话朗读", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("点单词听发音，每句跟读 10 遍", fontSize = 12.sp, color = SoftGray)
                }
                Surface(color = SunnyLight, shape = RoundedCornerShape(50)) {
                    Text(
                        "本课已读完 $doneCount / ${module.lines.size} 句",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunnyInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(books) { i, book ->
                    FilterChip(
                        selected = i == bookIndex,
                        onClick = { onBookChange(i) },
                        label = { Text(book.title, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LeafGreenLight,
                            selectedLabelColor = LeafGreenDark,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(modules) { i, m ->
                    val done = m.lines.all { vm.sentenceReads(bookId, m.unit, it.en) >= repeat }
                    FilterChip(
                        selected = i == moduleIndex,
                        onClick = { onModuleChange(i) },
                        label = { Text(if (done) "${m.unit} ✓" else m.unit, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LeafGreenLight,
                            selectedLabelColor = LeafGreenDark,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onOpen(firstUnfinished) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    when {
                        allDone -> "再读一遍"
                        started -> "继续朗读"
                        else -> "开始朗读"
                    } + "（${module.unit} · ${module.lines.size} 句）",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                module.lines.forEachIndexed { i, line ->
                    val reads = readsOf(line)
                    val done = reads >= repeat
                    DialogueBubble(
                        line = line,
                        alignEnd = line.speaker != firstSpeaker,
                        bg = if (line.speaker != firstSpeaker) RightBubble else Color.White,
                        widthFraction = 0.64f,
                        active = false,
                        done = done,
                        onClick = { onOpen(i) },
                    ) {
                        DialogueText(line)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RepeatDots(reads = reads, dotSize = 7, spacing = 3)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (done) "已读满 10 遍" else "已读 $reads / 10",
                                fontSize = 11.sp,
                                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (done) LeafGreenDark else SoftGray,
                            )
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                onClick = { vm.speak(line.en) },
                                shape = CircleShape,
                                color = Color.White,
                            ) {
                                Text("🔊", fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DialogueText(line: DialogueLine) {
    Text(
        line.en,
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        color = Ink,
        fontFamily = Handwriting,
        lineHeight = 26.sp,
    )
    Spacer(Modifier.height(4.dp))
    Text(line.zh, fontSize = 12.sp, color = SoftGray, lineHeight = 18.sp)
}

@Composable
private fun DialogueBubble(
    line: DialogueLine,
    alignEnd: Boolean,
    bg: Color,
    widthFraction: Float,
    active: Boolean,
    done: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val firstLetter = line.speaker.firstOrNull()?.uppercase() ?: "A"
    val avatar = speakerAvatar(line.speaker)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            if (avatar != null) {
                Image(
                    painter = painterResource(avatar),
                    contentDescription = line.speaker,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(24.dp).clip(CircleShape),
                )
            } else {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (alignEnd) LeafGreenLight else SunnyLight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(firstLetter, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (alignEnd) LeafGreenDark else SunnyInk)
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                if (done) "${line.speaker} · ✓" else line.speaker,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (done) LeafGreenDark else SoftGray,
            )
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(widthFraction),
            shape = RoundedCornerShape(18.dp),
            color = bg,
            border = if (active) BorderStroke(2.dp, LeafGreen) else null,
        ) {
            Column(
                Modifier.padding(
                    horizontal = if (active) 14.dp else 12.dp,
                    vertical = if (active) 10.dp else 9.dp,
                ),
                content = content,
            )
        }
    }
}

@Composable
private fun RepeatDots(reads: Int, dotSize: Int, spacing: Int = 4) {
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
        repeat(AppViewModel.SENTENCE_REPEAT) { i ->
            Box(
                Modifier
                    .size(dotSize.dp)
                    .clip(CircleShape)
                    .background(if (i < reads) LeafGreen else Color(0xFFE6E9E1))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialoguePractice(
    vm: AppViewModel,
    bookId: String,
    module: SentenceModule,
    startIndex: Int,
    wide: Boolean,
    onExit: () -> Unit,
) {
    var index by remember(bookId, module.unit) { mutableStateOf(startIndex) }
    val line = module.lines.getOrNull(index) ?: return
    val tokens = remember(line.en) { tokenize(line.en) }
    var selectedWord by remember(bookId, module.unit, index) { mutableStateOf<Int?>(null) }
    val repeat = AppViewModel.SENTENCE_REPEAT
    val reads = vm.sentenceReads(bookId, module.unit, line.en)
    val done = reads >= repeat
    val isLast = index == module.lines.lastIndex
    val firstSpeaker = module.lines.first().speaker

    BackHandler(onBack = onExit)
    LaunchedEffect(bookId, module.unit, index) {
        vm.speak(line.en)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 900.dp else 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 28.dp else 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onExit, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("← 返回", fontSize = 13.sp, color = SoftGray)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${module.unit} · 对话朗读",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Text(
                        "第 ${index + 1} / ${module.lines.size} 句 · ${line.speaker}",
                        fontSize = 11.sp,
                        color = SoftGray,
                    )
                }
                RepeatDots(reads = reads, dotSize = 10, spacing = 4)
            }
            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BubblePanel)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                module.lines.forEachIndexed { i, item ->
                    val alignEnd = item.speaker != firstSpeaker
                    val itemDone = vm.sentenceReads(bookId, module.unit, item.en) >= repeat
                    if (i == index) {
                        DialogueBubble(
                            line = item,
                            alignEnd = alignEnd,
                            bg = ActiveBubble,
                            widthFraction = 1f,
                            active = true,
                            done = itemDone,
                            onClick = {},
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                tokens.forEachIndexed { ti, token ->
                                    val selected = selectedWord == ti
                                    Surface(
                                        onClick = {
                                            selectedWord = ti
                                            vm.speak(token.spoken)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Color.White else Color.Transparent,
                                    ) {
                                        Text(
                                            token.display,
                                            fontSize = if (wide) 28.sp else 24.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            fontFamily = Handwriting,
                                            color = if (selected) LeafGreenDark else Ink,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "点单词听发音；读熟后点「听整句」或直接跟读",
                                fontSize = 11.sp,
                                color = SoftGray,
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(color = Color(0xFFFDFBF4), shape = RoundedCornerShape(14.dp)) {
                                Text(
                                    item.zh,
                                    fontSize = 15.sp,
                                    color = Ink,
                                    lineHeight = 23.sp,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    } else {
                        DialogueBubble(
                            line = item,
                            alignEnd = alignEnd,
                            bg = if (alignEnd) RightBubble else Color.White,
                            widthFraction = 0.72f,
                            active = false,
                            done = itemDone,
                            onClick = { index = i },
                        ) {
                            Text(
                                item.en,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (itemDone) SoftGray else Ink,
                                fontFamily = Handwriting,
                                lineHeight = 22.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(color = Color.White, shape = RoundedCornerShape(24.dp), shadowElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("朗读计划", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.weight(1f))
                        Text("每句读 10 遍", fontSize = 12.sp, color = SoftGray)
                    }
                    Spacer(Modifier.height(8.dp))
                    RepeatDots(reads = reads, dotSize = 15, spacing = 8)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            done -> "🎉 这句对话读满 10 遍啦！"
                            else -> "第 ${reads + 1} / $repeat 遍 · 大声读出来，再点右边的按钮"
                        },
                        fontSize = 13.sp,
                        fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                        color = if (done) LeafGreenDark else SoftGray,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                selectedWord = null
                                vm.speak(line.en)
                            },
                            modifier = Modifier.weight(1f).height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Text("🔊 听整句", fontSize = 15.sp)
                        }
                        Button(
                            onClick = {
                                if (!done) {
                                    vm.recordSentenceRead(bookId, module.unit, line.en)
                                } else if (!isLast) {
                                    index += 1
                                } else {
                                    onExit()
                                }
                            },
                            modifier = Modifier.weight(1.3f).height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Text(
                                when {
                                    !done -> "我读了一遍（$reads/$repeat）"
                                    !isLast -> "下一句 →"
                                    else -> "完成对话 🎉"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun speakerAvatar(speaker: String): Int? = when (speaker) {
    "Sam" -> R.drawable.avatar_sam
    "Amy" -> R.drawable.avatar_amy
    "Lingling" -> R.drawable.avatar_lingling
    "Daming" -> R.drawable.avatar_daming
    "Ms Smart" -> R.drawable.avatar_ms_smart
    else -> null
}

private data class WordToken(val display: String, val spoken: String)

private fun tokenize(sentence: String): List<WordToken> =
    sentence.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.map { raw ->
        val spoken = raw.trim { !it.isLetterOrDigit() && it != '\'' }.trim('\'')
        WordToken(raw, spoken.ifEmpty { raw })
    }
