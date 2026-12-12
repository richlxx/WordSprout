package com.wordsprout.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordsprout.app.ui.theme.LeafGreen
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.SunnyInk
import com.wordsprout.app.ui.theme.SunnyLight

@Composable
fun EmojiBadge(emoji: String, letter: String, size: Dp = 56.dp, fontSize: TextUnit = 28.sp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(LeafGreenLight),
        contentAlignment = Alignment.Center,
    ) {
        if (emoji.isNotBlank()) {
            Text(emoji, fontSize = fontSize)
        } else {
            Text(
                letter.uppercase(),
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = LeafGreen,
            )
        }
    }
}

@Composable
fun StatusPill(box: Int?) {
    val label: String
    val bg: Color
    val fg: Color
    when {
        box == null -> {
            label = "新词"
            bg = MaterialTheme.colorScheme.surfaceVariant
            fg = SoftGray
        }
        box >= 5 -> {
            label = "已掌握"
            bg = LeafGreenLight
            fg = LeafGreen
        }
        else -> {
            label = "复习中"
            bg = SunnyLight
            fg = SunnyInk
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .padding(18.dp),
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(14.dp))
        content()
    }
}
