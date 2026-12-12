package com.wordsprout.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.data.Word
import com.wordsprout.app.handwriting.HandwritingMatcher
import com.wordsprout.app.ui.theme.Handwriting
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.SunnyInk
import com.wordsprout.app.ui.theme.SunnyLight
import com.wordsprout.app.viewmodel.AppViewModel
import kotlinx.coroutines.launch

private sealed interface CheckState {
    data object Idle : CheckState
    data object Checking : CheckState
    data class Pass(val word: String) : CheckState
    data class Fail(val hint: String) : CheckState
    data class Revealed(val word: String) : CheckState
}

@Composable
fun HandwritingScreen(vm: AppViewModel) {
    val books = vm.books
    if (books.isEmpty()) return
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    var bookIndex by rememberSaveable {
        mutableStateOf(vm.progress.settings.startBookIndex.coerceIn(0, books.lastIndex))
    }
    val pool = remember(bookIndex) { vm.handwritingWords(bookIndex) }
    var index by rememberSaveable { mutableStateOf(0) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var currentStroke by remember { mutableStateOf<List<Offset>?>(null) }
    var state by remember { mutableStateOf<CheckState>(CheckState.Idle) }
    var attempts by rememberSaveable { mutableStateOf(0) }
    var successes by rememberSaveable { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val matcher = remember(context) { HandwritingMatcher(context) }

    val word = if (pool.isEmpty()) null else pool[index.coerceIn(0, pool.lastIndex)]

    LaunchedEffect(word?.id) {
        strokes = emptyList()
        currentStroke = null
        state = CheckState.Idle
        word?.let { vm.speak(it.text) }
    }

    fun clearInk() {
        strokes = emptyList()
        currentStroke = null
    }

    fun check() {
        val w = word ?: return
        if (strokes.isEmpty() || state is CheckState.Checking) return
        val ink = strokes
        state = CheckState.Checking
        scope.launch {
            val result = matcher.match(ink, w.text)
            attempts += 1
            state = if (result.passed) {
                successes += 1
                vm.markHandwritingCorrect(w)
                vm.speak(w.text)
                CheckState.Pass(w.text)
            } else {
                CheckState.Fail("首字母是「${w.text.first()}」，一共 ${w.text.length} 个字母")
            }
        }
    }

    fun reveal() {
        val w = word ?: return
        vm.speak(w.text)
        state = CheckState.Revealed(w.text)
    }

    fun next() {
        if (pool.isNotEmpty()) index = (index + 1) % pool.size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (wide) 28.dp else 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("手写练习", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("看中文写单词，写完点检查", fontSize = 12.sp, color = SoftGray)
            }
            Surface(color = SunnyLight, shape = RoundedCornerShape(50)) {
                Text(
                    "✅ $successes / 检查 $attempts",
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
                    onClick = {
                        bookIndex = i
                        index = 0
                        clearInk()
                        state = CheckState.Idle
                    },
                    label = { Text(book.title, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LeafGreenLight,
                        selectedLabelColor = LeafGreenDark,
                    ),
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (pool.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("这一册暂时没有可以手写的单词", fontSize = 14.sp, color = SoftGray)
            }
        } else if (word != null) {
            if (wide) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(Modifier.width(390.dp).fillMaxHeight()) {
                        PromptCard(word, onSpeak = { vm.speak(word.text) }, onSkip = ::next)
                        Spacer(Modifier.height(12.dp))
                        FeedbackCard(state, onReveal = ::reveal)
                        Spacer(Modifier.weight(1f))
                        ActionRow(
                            state = state,
                            hasInk = strokes.isNotEmpty(),
                            onUndo = { strokes = strokes.dropLast(1) },
                            onClear = ::clearInk,
                            onCheck = ::check,
                            onNext = ::next,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    WritingPad(
                        strokes = strokes,
                        currentStroke = currentStroke,
                        enabled = state is CheckState.Idle || state is CheckState.Fail,
                        onStart = { currentStroke = listOf(it) },
                        onPoint = { currentStroke = (currentStroke ?: emptyList()) + it },
                        onEnd = {
                            currentStroke?.let { strokes = strokes + listOf(it) }
                            currentStroke = null
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    PromptCard(word, onSpeak = { vm.speak(word.text) }, onSkip = ::next)
                    Spacer(Modifier.height(10.dp))
                    WritingPad(
                        strokes = strokes,
                        currentStroke = currentStroke,
                        enabled = state is CheckState.Idle || state is CheckState.Fail,
                        onStart = { currentStroke = listOf(it) },
                        onPoint = { currentStroke = (currentStroke ?: emptyList()) + it },
                        onEnd = {
                            currentStroke?.let { strokes = strokes + listOf(it) }
                            currentStroke = null
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    FeedbackCard(state, onReveal = ::reveal)
                    Spacer(Modifier.height(10.dp))
                    ActionRow(
                        state = state,
                        hasInk = strokes.isNotEmpty(),
                        onUndo = { strokes = strokes.dropLast(1) },
                        onClear = ::clearInk,
                        onCheck = ::check,
                        onNext = ::next,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun PromptCard(word: Word, onSpeak: () -> Unit, onSkip: () -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(24.dp), shadowElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiBadge(
                emoji = word.emoji,
                letter = word.text.take(1),
                size = 62.dp,
                fontSize = 30.sp,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(word.meaning, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text("请写出这个单词", fontSize = 12.sp, color = SoftGray)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onSpeak) {
                    Text("🔊 听", fontSize = 13.sp, color = LeafGreenDark)
                }
                TextButton(onClick = onSkip) {
                    Text("换一个", fontSize = 13.sp, color = SoftGray)
                }
            }
        }
    }
}

@Composable
private fun FeedbackCard(state: CheckState, onReveal: () -> Unit) {
    when (state) {
        CheckState.Idle -> Text(
            "小提示：字母之间稍微分开一点，写完点「检查」",
            fontSize = 12.sp,
            color = SoftGray,
        )

        CheckState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = LeafGreen,
            )
            Spacer(Modifier.width(8.dp))
            Text("正在检查…", fontSize = 13.sp, color = SoftGray)
        }

        is CheckState.Pass -> Surface(
            modifier = Modifier.fillMaxWidth(),
            color = LeafGreenLight,
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    "✅ 写对啦！${state.word}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = LeafGreenDark,
                )
                Spacer(Modifier.height(3.dp))
                Text("发音已经播放，点「下一个」继续", fontSize = 12.sp, color = LeafGreenDark)
            }
        }

        is CheckState.Fail -> Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SunnyLight,
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    "还不太像，再试一次 💪",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunnyInk,
                )
                Spacer(Modifier.height(3.dp))
                Text(state.hint, fontSize = 12.sp, color = SunnyInk)
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onReveal,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("实在想不起来？看答案", fontSize = 12.sp, color = SoftGray)
                }
            }
        }

        is CheckState.Revealed -> Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("正确写法", fontSize = 12.sp, color = SoftGray)
                Spacer(Modifier.height(2.dp))
                Text(
                    state.word,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Normal,
                    color = Ink,
                    fontFamily = Handwriting,
                )
                Spacer(Modifier.height(3.dp))
                Text("可以照着再写一遍，然后点「下一个」", fontSize = 12.sp, color = SoftGray)
            }
        }
    }
}

@Composable
private fun ActionRow(
    state: CheckState,
    hasInk: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is CheckState.Pass, is CheckState.Revealed -> Button(
            onClick = onNext,
            modifier = modifier.height(54.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text("下一个 →", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        else -> Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = hasInk,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text("撤销", fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = onClear,
                enabled = hasInk,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text("清空", fontSize = 14.sp)
            }
            Button(
                onClick = onCheck,
                enabled = hasInk && state !is CheckState.Checking,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    if (state is CheckState.Checking) "检查中…" else "检查",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun WritingPad(
    strokes: List<List<Offset>>,
    currentStroke: List<Offset>?,
    enabled: Boolean,
    onStart: (Offset) -> Unit,
    onPoint: (Offset) -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 6.dp,
    ) {
        Box(Modifier.fillMaxSize().padding(14.dp)) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFFDFBF4))
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                onStart(down.position)
                                var pressed = true
                                while (pressed) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    pressed = change.pressed
                                    if (pressed) {
                                        onPoint(change.position)
                                        change.consume()
                                    }
                                }
                                onEnd()
                            }
                        }
                    },
            ) {
                val guide = Color(0xFFE7E1D2)
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
                drawLine(
                    guide,
                    Offset(20f, size.height * 0.20f),
                    Offset(size.width - 20f, size.height * 0.20f),
                    strokeWidth = 2f,
                    pathEffect = dash,
                )
                drawLine(
                    guide,
                    Offset(20f, size.height * 0.78f),
                    Offset(size.width - 20f, size.height * 0.78f),
                    strokeWidth = 2f,
                    pathEffect = dash,
                )
                val inkColor = Color(0xFF2B2B2B)
                fun paint(points: List<Offset>) {
                    if (points.isEmpty()) return
                    if (points.size == 1) {
                        drawCircle(inkColor, radius = 4.5f, center = points[0])
                        return
                    }
                    val path = Path()
                    path.moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) {
                        path.lineTo(points[i].x, points[i].y)
                    }
                    drawPath(
                        path,
                        inkColor,
                        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                strokes.forEach { paint(it) }
                currentStroke?.let { paint(it) }
            }
            if (strokes.isEmpty() && currentStroke == null) {
                Text(
                    "用手指或手写笔在这里写 ✍️",
                    fontSize = 14.sp,
                    color = SoftGray,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}
