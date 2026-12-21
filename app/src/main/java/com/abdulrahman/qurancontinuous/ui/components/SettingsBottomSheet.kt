package com.abdulrahman.qurancontinuous.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.qurancontinuous.data.model.AppSettings
import com.abdulrahman.qurancontinuous.ui.theme.MonochromePalette
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: AppSettings,
    palette: MonochromePalette,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetAutoScrollSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
        scrimColor = palette.background.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Theme (Dark #000000 / Light #FFFFFF)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "المظهر",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.muted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.background)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeOptionButton(
                        label = "أسود",
                        selected = settings.isDarkTheme,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetDarkTheme(true) }
                    )
                    ThemeOptionButton(
                        label = "أبيض",
                        selected = !settings.isDarkTheme,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetDarkTheme(false) }
                    )
                }
            }

            // 2. Font Size (18sp..34sp cap for crisp Mushaf justification)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حجم الخط",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.muted
                    )
                    Text(
                        text = "${settings.fontSizeSp.roundToInt()}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text
                    )
                }
                Slider(
                    value = settings.fontSizeSp.coerceIn(18f, 34f),
                    onValueChange = { onSetFontSize(it) },
                    valueRange = 18f..34f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.text,
                        activeTrackColor = palette.text,
                        inactiveTrackColor = palette.border
                    )
                )
            }

            // 3. Auto-Scroll Speed
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سرعة التمرير التلقائي",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.muted
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", settings.autoScrollSpeed),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text
                    )
                }
                Slider(
                    value = settings.autoScrollSpeed,
                    onValueChange = { onSetAutoScrollSpeed(it) },
                    valueRange = 0.3f..3.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.text,
                        activeTrackColor = palette.text,
                        inactiveTrackColor = palette.border
                    )
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ThemeOptionButton(
    label: String,
    selected: Boolean,
    palette: MonochromePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.text else palette.background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.background else palette.text
        )
    }
}
