package com.abdulrahman.qurancontinuous.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.qurancontinuous.data.model.SurahInfo
import com.abdulrahman.qurancontinuous.ui.theme.MonochromePalette
import com.abdulrahman.qurancontinuous.util.ArabicTextUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahIndexBottomSheet(
    surahs: List<SurahInfo>,
    currentSurahId: Int,
    palette: MonochromePalette,
    onSelectSurah: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    // Pre-normalize all 114 surah names once for instant search
    val indexedSurahs = remember(surahs) {
        surahs.map { it to ArabicTextUtil.normalizeForSearch(it.name) }
    }

    val filtered = remember(query, indexedSurahs) {
        val normalizedQuery = ArabicTextUtil.normalizeForSearch(query)
        if (normalizedQuery.isEmpty()) {
            surahs
        } else {
            indexedSurahs
                .filter { (surah, normName) ->
                    normName.contains(normalizedQuery, ignoreCase = true) ||
                        surah.id.toString() == normalizedQuery ||
                        ArabicTextUtil.toArabicIndicDigits(surah.id) == normalizedQuery
                }
                .map { it.first }
        }
    }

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
                .fillMaxHeight(0.82f)
                .navigationBarsPadding()
        ) {
            // Search input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "بحث",
                    tint = palette.muted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "ابحث عن سورة (مثل: البقره، يس، الكهف)...",
                            fontSize = 14.sp,
                            color = palette.muted
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(palette.text),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "مسح",
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items = filtered, key = { it.id }) { surah ->
                    val isCurrent = surah.id == currentSurahId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) palette.background else palette.surface)
                            .clickable { onSelectSurah(surah.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) palette.text else palette.background)
                                    .border(1.dp, palette.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ArabicTextUtil.toArabicIndicDigits(surah.id),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) palette.background else palette.text
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "سورة ${surah.name}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.text
                                )
                                Text(
                                    text = "${surah.type} · ${ArabicTextUtil.toArabicIndicDigits(surah.ayahCount)} آية",
                                    fontSize = 12.sp,
                                    color = palette.muted
                                )
                            }
                        }
                        Text(
                            text = "الجزء ${ArabicTextUtil.toArabicIndicDigits(surah.juz)}",
                            fontSize = 12.sp,
                            color = palette.muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    HorizontalDivider(
                        color = palette.border.copy(alpha = 0.6f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}
