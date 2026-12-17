package com.wordsprout.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.ui.theme.Coral
import com.wordsprout.app.ui.theme.Ink
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    var showReset by remember { mutableStateOf(false) }
    var bookMenuOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
        Text(
            "设置",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            modifier = Modifier.padding(top = 20.dp, bottom = 16.dp),
        )

        SectionCard("每日新词") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 8, 10, 12, 15).forEach { count ->
                    FilterChip(
                        selected = vm.progress.settings.newPerDay == count,
                        onClick = { vm.setNewPerDay(count) },
                        label = { Text("$count 个", fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LeafGreenLight,
                            selectedLabelColor = LeafGreenDark,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("少量多次记得更牢，建议每天 8 个左右", fontSize = 12.sp, color = SoftGray)
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("新词起点") {
            ExposedDropdownMenuBox(
                expanded = bookMenuOpen,
                onExpandedChange = { bookMenuOpen = it },
            ) {
                OutlinedTextField(
                    value = vm.books.getOrNull(vm.progress.settings.startBookIndex)?.title ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("从这一册开始学新词") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bookMenuOpen) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = bookMenuOpen,
                    onDismissRequest = { bookMenuOpen = false },
                ) {
                    vm.books.forEachIndexed { i, book ->
                        DropdownMenuItem(
                            text = { Text(book.title) },
                            onClick = {
                                vm.setStartBook(i)
                                bookMenuOpen = false
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("已学过的单词不会因为切换起点而丢失", fontSize = 12.sp, color = SoftGray)
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("发音") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("语速", fontSize = 13.sp, color = Ink)
                Slider(
                    value = vm.progress.settings.speechRate,
                    onValueChange = { vm.setSpeechRate(it) },
                    valueRange = 0.5f..1.2f,
                    steps = 6,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                )
                Text(
                    "${(vm.progress.settings.speechRate * 100).toInt()}%",
                    fontSize = 13.sp,
                    color = SoftGray,
                    modifier = Modifier.width(44.dp),
                )
            }
            Text("内置英式发音（离线），可调节语速", fontSize = 12.sp, color = SoftGray)
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("学习数据") {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("已掌握", fontSize = 12.sp, color = SoftGray)
                    Spacer(Modifier.height(3.dp))
                    Text("${vm.masteredCount} / ${vm.totalWords}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Column(Modifier.weight(1f)) {
                    Text("连续打卡", fontSize = 12.sp, color = SoftGray)
                    Spacer(Modifier.height(3.dp))
                    Text("${vm.progress.streak} 天", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        SectionCard("关于") {
            Text("单词小芽 · 1.4.0", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "词表：外研版（三年级起点）3-6 年级\n对话：按各模块词汇编写的示范对话\n完全离线运行，无广告、无网络请求\n单词与对话发音已内置，手写检查在本地完成\n手写字体：Patrick Hand（OFL 许可）",
                fontSize = 12.sp,
                color = SoftGray,
                lineHeight = 18.sp,
            )
        }

        Spacer(Modifier.height(18.dp))
        TextButton(
            onClick = { showReset = true },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text("重置全部学习进度", color = Coral, fontSize = 13.sp)
        }
        Spacer(Modifier.height(24.dp))
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("重置学习进度？") },
            text = { Text("所有掌握记录、打卡天数和每日任务都会清空，且无法恢复。", fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetProgress()
                    showReset = false
                }) {
                    Text("确认重置", color = Coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) {
                    Text("取消", color = SoftGray)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
        )
    }
}
