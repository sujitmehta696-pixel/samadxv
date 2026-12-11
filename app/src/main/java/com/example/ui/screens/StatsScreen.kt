package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.VipPanelCard
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PredictorUiState

@Composable
fun StatsScreen(
    state: PredictorUiState,
    onCyclePeriod: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "ANALYTICS / LIVE SESSION",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Engine Stats",
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = Color(0xFFF4EAFF)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .border(1.dp, CrimsonBorder, RoundedCornerShape(8.dp))
                    .background(Color(0x148E43FF), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = null,
                    tint = CrimsonPrimary
                )
            }
        }

        // Session Accuracy Card
        VipPanelCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SESSION ACCURACY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            letterSpacing = 1.8.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.accuracyPercent?.let { "$it%" } ?: "—",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, CrimsonBorder, RoundedCornerShape(8.dp))
                            .background(Color(0x14A155FF))
                            .clickable(onClick = onCyclePeriod)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("stats_period_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Color(0xFFDFCAFF),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.statsPeriod.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = Color(0xFFDFCAFF)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFFDFCAFF),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                PatternCurveCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }

        // 2x2 Summary Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                label = "TOTAL WINS",
                value = state.winsCount.toString(),
                subtitle = "Settled in this session",
                color = NeonGreen,
                modifier = Modifier.weight(1f)
            )
            SummaryStatCard(
                label = "TOTAL LOSSES",
                value = state.lossCount.toString(),
                subtitle = "Settled in this session",
                color = ElectricRed,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                label = "CURRENT STREAK",
                value = state.currentStreak.toString(),
                subtitle = "Consecutive wins",
                color = Color(0xFFE0BAFF),
                modifier = Modifier.weight(1f)
            )
            SummaryStatCard(
                label = "PENDING PERIOD",
                value = state.currentPeriod?.takeLast(6) ?: "WAITING",
                subtitle = "Not counted as a result",
                color = CyberCyan,
                valueFontSize = 18,
                modifier = Modifier.weight(1f)
            )
        }

        // Outcome Distribution Bar Chart
        VipPanelCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "OUTCOME DISTRIBUTION",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.6.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = "${state.settledHistory.size} SETTLED",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                val recent = state.settledHistory.take(12).reversed()
                if (recent.isEmpty()) {
                    Text(
                        text = "Settled results will appear here after the first official outcome.",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        recent.forEachIndexed { index, item ->
                            val frac = if (item.isWin) {
                                (0.82f + (index % 3) * 0.05f)
                            } else {
                                (0.27f + (index % 3) * 0.05f)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((90 * frac).dp)
                                        .background(
                                            Brush.verticalGradient(
                                                if (item.isWin) {
                                                    listOf(CyberPurple, Color(0xFF7130CB))
                                                } else {
                                                    listOf(ElectricRed, Color(0xFF70001C))
                                                }
                                            ),
                                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                        )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    subtitle: String,
    color: Color,
    valueFontSize: Int = 26,
    modifier: Modifier = Modifier
) {
    VipPanelCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 8.sp,
                letterSpacing = 1.4.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = valueFontSize.sp,
                color = color,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = TextSecondary
            )
        }
    }
}
