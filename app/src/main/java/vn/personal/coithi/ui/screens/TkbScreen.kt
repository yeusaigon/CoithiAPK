package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.data.TkbRow
import vn.personal.coithi.ui.theme.LocalCoithiPalette

private enum class TkbPageTab(val label: String) {
    STUDY("Lý thuyết"),
    EXAM_60("Lịch thi 60 phút"),
    EXAM_90("Lịch thi 90 phút")
}

/**
 * Mirrors Web `src/app/admin/tkb/page.tsx`: 3 pill tabs (Lý thuyết, Lịch thi 60 phút,
 * Lịch thi 90 phút) and 3 session cards (Ca Sáng Amber, Ca Chiều Blue, Ca Tối Indigo).
 */
@Composable
fun TkbScreen() {
    val palette = LocalCoithiPalette.current
    var activeTab by remember { mutableStateOf(TkbPageTab.STUDY) }

    val rows = when (activeTab) {
        TkbPageTab.STUDY -> TkbDefaults.studyRows
        TkbPageTab.EXAM_60 -> TkbDefaults.exam60Rows
        TkbPageTab.EXAM_90 -> TkbDefaults.exam90Rows
    }
    val grouped = remember(rows) { rows.groupBy { it.session } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.pillTrack,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TkbPageTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.card else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier.clickable { activeTab = tab }
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        grouped.forEach { (sessionName, sessionRows) ->
            item(key = "${activeTab.name}_$sessionName") {
                val badgeText = when (activeTab) {
                    TkbPageTab.STUDY -> when (sessionName) {
                        "Sáng" -> "Tiết 1 – 6"
                        "Chiều" -> "Tiết 7 – 12"
                        else -> "Tiết 13 – 16"
                    }
                    TkbPageTab.EXAM_60 -> "Thi 60 Phút"
                    TkbPageTab.EXAM_90 -> "Thi 90 Phút"
                }
                TkbWebSessionCard(
                    sessionName = sessionName,
                    badgeText = badgeText,
                    rows = sessionRows,
                    isStudy = activeTab == TkbPageTab.STUDY
                )
            }
        }
    }
}

@Composable
private fun TkbWebSessionCard(
    sessionName: String,
    badgeText: String,
    rows: List<TkbRow>,
    isStudy: Boolean
) {
    val palette = LocalCoithiPalette.current
    val (headerBg, headerText, pillBg) = when (sessionName) {
        "Sáng" -> Triple(Color(0xFFFFFBEB), Color(0xFF92400E), Color(0xFFFEF3C7))
        "Chiều" -> Triple(Color(0xFFEFF6FF), Color(0xFF1E40AF), Color(0xFFDBEAFE))
        else -> Triple(Color(0xFFEEF2FF), Color(0xFF3730A3), Color(0xFFE0E7FF))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isDark) palette.cardAlt else headerBg)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CA $sessionName".uppercase(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = if (palette.isDark) palette.textPrimary else headerText
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (palette.isDark) palette.card else pillBg
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (palette.isDark) palette.blue else headerText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = palette.separator)

            rows.forEachIndexed { idx, row ->
                if (row.isBreak) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF59E0B).copy(alpha = 0.06f))
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = row.periodLabel.uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = palette.gold
                        )
                    }
                } else if (isStudy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.periodLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = row.timeLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = row.periodLabel,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            val caText = row.subLabel.substringBefore("•").trim()
                            Text(
                                text = caText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = row.timeLabel,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.navy.let { if (palette.isDark) palette.blue else it },
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "GIỜ PHÁT ĐỀ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = palette.gold
                            )
                        }
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = palette.separator)
                }
            }
        }
    }
}
