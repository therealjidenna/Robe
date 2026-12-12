package com.therealjidenna.robe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RobeBlack = Color(0xFF000000)
val RobeBar = Color(0xFF0F0F0F)
val RobeCard = Color(0xFF1C1C1E)
val RobeCardHigh = Color(0xFF2C2C2E)
val RobeYellow = Color(0xFFFFD60A)
val RobeGray = Color(0xFF8E8E93)
val RobeDivider = Color(0xFF38383A)
val RobeWhite = Color(0xFFFFFFFF)
val RobeRed = Color(0xFFFF453A)

private val RobeColors = darkColorScheme(
    primary = RobeYellow,
    onPrimary = RobeBlack,
    secondary = RobeYellow,
    onSecondary = RobeBlack,
    background = RobeBlack,
    onBackground = RobeWhite,
    surface = RobeCard,
    onSurface = RobeWhite,
    surfaceVariant = RobeCardHigh,
    onSurfaceVariant = RobeGray
)

@Composable
fun RobeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RobeColors, content = content)
}

@Composable
fun Gap(height: Int) {
    Spacer(modifier = Modifier.height(height.dp))
}

@Composable
fun LargeTitle(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 16.dp)
    ) {
        Text(
            text = subtitle.uppercase(),
            color = RobeGray,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = title,
            color = RobeYellow,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        color = RobeGray,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun GroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RobeCard),
        content = content
    )
}

@Composable
fun CardRow(
    label: String,
    value: String,
    valueColor: Color = RobeYellow,
    sub: String? = null,
    onClick: (() -> Unit)? = null
) {
    val base = Modifier.fillMaxWidth()
    val clickable = if (onClick != null) base.clickable { onClick() } else base
    Row(
        modifier = clickable.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = RobeWhite, fontSize = 17.sp)
            if (sub != null) {
                Text(text = sub, color = RobeGray, fontSize = 13.sp)
            }
        }
        Text(
            text = value,
            color = valueColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(0.5.dp)
            .background(RobeDivider)
    )
}

@Composable
fun FootNote(text: String) {
    Text(
        text = text,
        color = RobeGray,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
    )
}

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (filled) RobeYellow else RobeCard)
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) RobeBlack else RobeYellow,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(RobeCard)
            .padding(3.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) RobeYellow else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (on) RobeBlack else RobeWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun robeFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RobeYellow,
    unfocusedBorderColor = RobeDivider,
    focusedTextColor = RobeWhite,
    unfocusedTextColor = RobeWhite,
    cursorColor = RobeYellow,
    focusedLabelColor = RobeYellow,
    unfocusedLabelColor = RobeGray
)
