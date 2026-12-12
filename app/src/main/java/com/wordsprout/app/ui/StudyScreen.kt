package com.wordsprout.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.data.StudySession
import com.wordsprout.app.data.Word
import com.wordsprout.app.ui.theme.Handwriting
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.SunnyInk
import com.wordsprout.app.ui.theme.SunnyLight
import com.wordsprout.app.ui.theme.SunnyYellow
import com.wordsprout.app.viewmodel.AppViewModel

@Composable
fun StudyScreen(vm: AppViewModel, onExit: () -> Unit) {
    LaunchedEffect(Unit) {
        if (vm.session == null && !vm.startStudy()) {
            onExit()
        }
    }
    val session = vm.session ?: return
    if (session.finished) {
        FinishedContent(vm, session, onExit)
    } else {
        StudyContent(vm, session, onExit)
    }
}

@Composable
private fun StudyContent(vm: AppViewModel, session: StudySession, onExit: () -> Unit) {
    val card = session.current ?: return
    LaunchedEffect(session.index) {
        vm.speak(card.word.text)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxHeight()
                .padding(horizontal = 24.dp),
        ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) {
                Icon(Icons.Filled.Close, contentDescription = "退出学习", tint = SoftGray)
            }
            Column(Modifier.weight(1f)) {
                Text(modeLabel(session), fontSize = 12.sp, color = SoftGray)
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { session.done.toFloat() / session.total.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = LeafGreen,
                    trackColor = LeafGreenLight,
                )
            }
            Text(
                "${(session.done + 1).coerceAtMost(session.total)}/${session.total}",
                fontSize = 13.sp,
                color = SoftGray,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            FlipCard(
                word = card.word,
                revealed = session.revealed,
                onFlip = vm::reveal,
                onSpeak = { vm.speak(card.word.text) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 760.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 20.dp),
        ) {
            if (!session.revealed) {
                Button(
                    onClick = vm::reveal,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("看答案", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = { vm.assess(false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, SunnyYellow),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SunnyInk),
                ) {
                    Text("还不熟 😅", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { vm.assess(true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("记住了 👍", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        }
    }
}

private fun modeLabel(session: StudySession): String = when {
    session.totalNew > 0 && session.totalReview > 0 -> "新词 + 复习"
    session.totalNew > 0 -> "学习新词"
    else -> "复习巩固"
}

@Composable
private fun FlipCard(
    word: Word,
    revealed: Boolean,
    onFlip: () -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(380),
        label = "flip",
    )
    val density = LocalDensity.current.density
    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 16f * density
            }
            .clickable(enabled = !revealed) { onFlip() },
        shape = RoundedCornerShape(32.dp),
        color = Color.White,
        shadowElevation = 8.dp,
    ) {
        if (rotation <= 90f) {
            CardFront(word = word, onSpeak = onSpeak)
        } else {
            Box(
                modifier = Modifier.graphicsLayer { rotationY = 180f },
                contentAlignment = Alignment.Center,
            ) {
                CardBack(word = word, onSpeak = onSpeak)
            }
        }
    }
}

@Composable
private fun CardFront(word: Word, onSpeak: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (word.emoji.isNotBlank()) {
            Text(word.emoji, fontSize = 68.sp)
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(32.dp))
                    .background(LeafGreenLight)
                    .padding(horizontal = 32.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    word.text.take(1).uppercase(),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LeafGreen,
                    fontFamily = Handwriting,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            word.text,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            fontFamily = Handwriting,
            textAlign = TextAlign.Center,
        )
        if (word.unit.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(word.unit, fontSize = 12.sp, color = SoftGray)
        }
        Spacer(Modifier.height(22.dp))
        AssistChip(
            onClick = onSpeak,
            label = { Text("听发音", fontSize = 14.sp) },
            leadingIcon = {
                Text("🔊", fontSize = 14.sp)
            },
        )
        Spacer(Modifier.height(14.dp))
        Text("点击卡片，看看它的意思", fontSize = 12.sp, color = SoftGray)
    }
}

@Composable
private fun CardBack(word: Word, onSpeak: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            word.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = SoftGray,
            fontFamily = Handwriting,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            word.meaning,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
            lineHeight = 44.sp,
        )
        Spacer(Modifier.height(22.dp))
        AssistChip(
            onClick = onSpeak,
            label = { Text("再听一遍", fontSize = 14.sp) },
            leadingIcon = {
                Text("🔊", fontSize = 14.sp)
            },
        )
        Spacer(Modifier.height(14.dp))
        Text("记住了选绿色，忘了选黄色", fontSize = 12.sp, color = SoftGray)
    }
}

@Composable
private fun FinishedContent(vm: AppViewModel, session: StudySession, onExit: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
        Text("🎉", fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "今天的任务完成啦！",
            fontSize = 25.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "新学 ${session.totalNew} 个单词 · 复习 ${session.totalReview} 个单词",
            fontSize = 14.sp,
            color = SoftGray,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Surface(color = SunnyLight, shape = RoundedCornerShape(50)) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔥", fontSize = 15.sp)
                Spacer(Modifier.width(5.dp))
                Text(
                    "已连续打卡 ${vm.progress.streak} 天",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunnyInk,
                )
            }
        }
        Spacer(Modifier.height(36.dp))
        Button(
            onClick = {
                vm.quitStudy()
                onExit()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LeafGreenDark),
        ) {
            Text("回到首页", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
    }
}
