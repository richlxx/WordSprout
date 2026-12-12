package com.wordsprout.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.data.TodayPlan
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.SunnyInk
import com.wordsprout.app.ui.theme.SunnyLight
import com.wordsprout.app.ui.theme.SunnyYellow
import com.wordsprout.app.viewmodel.AppViewModel
import java.time.LocalTime

@Composable
fun HomeScreen(vm: AppViewModel, onStart: () -> Unit, onHandwriting: () -> Unit) {
    val plan = vm.todayPlan()
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 1000.dp else 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 32.dp else 20.dp),
        ) {
            Spacer(Modifier.height(if (wide) 28.dp else 20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        greeting(),
                        fontSize = if (wide) 28.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("每天一点点，单词长成大树", fontSize = 13.sp, color = SoftGray)
                }
                StreakBadge(vm.progress.streak)
            }
            Spacer(Modifier.height(if (wide) 24.dp else 20.dp))
            if (wide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.weight(1.15f)) {
                        TaskCard(plan = plan, onStart = onStart)
                    }
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(
                                emoji = "🌱",
                                label = "已掌握",
                                value = "${vm.masteredCount}",
                                suffix = "共 ${vm.totalWords} 词",
                                modifier = Modifier.weight(1f),
                            )
                            StatCard(
                                emoji = "🔥",
                                label = "连续打卡",
                                value = "${vm.progress.streak}",
                                suffix = "天",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TipCard()
                        HandwritingEntryCard(onClick = onHandwriting)
                    }
                }
            } else {
                TaskCard(plan = plan, onStart = onStart)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        emoji = "🌱",
                        label = "已掌握",
                        value = "${vm.masteredCount}",
                        suffix = "共 ${vm.totalWords} 词",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        emoji = "🔥",
                        label = "连续打卡",
                        value = "${vm.progress.streak}",
                        suffix = "天",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                HandwritingEntryCard(onClick = onHandwriting)
                Spacer(Modifier.height(16.dp))
                TipCard()
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun greeting(): String {
    return when (LocalTime.now().hour) {
        in 5..10 -> "早上好，小朋友 ☀️"
        in 11..13 -> "中午好，小朋友 🌤️"
        in 14..18 -> "下午好，小朋友 🌳"
        else -> "晚上好，小朋友 🌙"
    }
}

@Composable
private fun StreakBadge(days: Int) {
    Surface(color = SunnyLight, shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🔥", fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text("${days}天", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SunnyInk)
        }
    }
}

@Composable
private fun TaskCard(plan: TodayPlan, onStart: () -> Unit) {
    val total = plan.newTarget + plan.reviewTarget
    val done = plan.newDone + plan.reviewDone
    val fraction = if (total <= 0) 1f else (done.toFloat() / total).coerceIn(0f, 1f)
    val started = done > 0
    val allMastered = total == 0 && !started
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(LeafGreen, Color(0xFF5FC777))))
            .padding(22.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            allMastered -> "词库全部掌握 🏆"
                            plan.complete -> "今日任务完成 🎉"
                            else -> "今日任务"
                        },
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            allMastered -> "太厉害了！明天再来复习吧"
                            plan.complete -> "太棒了，明天继续保持！"
                            else -> "新词 ${plan.newTarget} 个 · 复习 ${plan.reviewTarget} 个"
                        },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                }
                Text("🌱", fontSize = 34.sp)
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat("新词", plan.newDone, plan.newTarget, started)
                MiniStat("复习", plan.reviewDone, plan.reviewTarget, started)
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = SunnyYellow,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                onClick = onStart,
                enabled = !plan.complete,
                shape = RoundedCornerShape(18.dp),
                color = if (plan.complete) Color.White.copy(alpha = 0.55f) else Color.White,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        when {
                            allMastered -> "全部学完啦 👏"
                            plan.complete -> "今天已打卡，明天见 👋"
                            started -> "继续学习"
                            else -> "开始学习"
                        },
                        color = LeafGreenDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, done: Int, target: Int, started: Boolean) {
    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                if (started) "$done / $target" else "$target",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun StatCard(
    emoji: String,
    label: String,
    value: String,
    suffix: String,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, color = Color.White, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Spacer(Modifier.width(4.dp))
                Text(suffix, fontSize = 12.sp, color = SoftGray, modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(2.dp))
            Text(label, fontSize = 12.sp, color = SoftGray)
        }
    }
}

private val tips = listOf(
    "先听发音，再大声跟读 3 遍，记得更牢。",
    "想不起来的单词别着急，明天还会见到它。",
    "每天 10 分钟，比一次背很多更有用。",
    "看到单词先想意思，再翻面检查。",
    "把新学的单词说给爸爸妈妈听。",
)

@Composable
private fun TipCard() {
    val tip = tips[((java.time.LocalDate.now().toEpochDay()) % tips.size).toInt()]
    Surface(color = SunnyLight, shape = RoundedCornerShape(22.dp)) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text("💡", fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("小贴士", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SunnyInk)
                Spacer(Modifier.height(3.dp))
                Text(tip, fontSize = 12.sp, color = SunnyInk.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun HandwritingEntryCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("✍️", fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("手写练习", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(2.dp))
                Text("看中文写单词，写完自动检查", fontSize = 12.sp, color = SoftGray)
            }
            Text("去练习 →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LeafGreenDark)
        }
    }
}
