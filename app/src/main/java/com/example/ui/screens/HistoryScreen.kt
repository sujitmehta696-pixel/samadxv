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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import com.example.data.model.HistoryFilter
import com.example.data.model.PredictionSize
import com.example.data.model.SettledPrediction
import com.example.ui.components.VipPanelCard
import com.example.ui.theme.CrimsonBorderSoft
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBallEnd
import com.example.ui.theme.VipGold
import com.example.ui.viewmodel.PredictorUiState

@Composable
fun HistoryScreen(
    state: PredictorUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = "BMW V6 VIP / SIGNAL ARCHIVE",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                letterSpacing = 1.6.sp,
                color = Color(0xFFC7A4B7)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "HISTORY",
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFFF4EAFF)
                )
                Box(
                    modifier = Modifier
                        .border(1.dp, NeonGreen, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = state.settledHistory.size.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = NeonGreen
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Only settled predictions appear here. Jackpot means an exact number hit, not a guaranteed payout.",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                lineHeight = 15.sp,
                color = TextSecondary
            )
        }

        // Filter Bar
        VipPanelCard(backgroundColor = Color(0xE60C050A)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val selected = state.activeFilter == filter
                    val icon = when (filter) {
                        HistoryFilter.ALL -> Icons.Default.List
                        HistoryFilter.WINS -> Icons.Default.Check
                        HistoryFilter.LOSSES -> Icons.Default.Close
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0x26FF003F) else Color.Transparent)
                            .clickable { onSelectFilter(filter) }
                            .testTag("filter_${filter.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFFF7EDFF) else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = filter.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (selected) Color(0xFFF7EDFF) else TextSecondary
                        )
                    }
                }
            }
        }

        val rows = state.filteredHistory
        if (rows.isEmpty()) {
            VipPanelCard {
                Text(
                    text = "No settled ${if (state.activeFilter == HistoryFilter.ALL) "outcomes" else state.activeFilter.label.lowercase()} yet.\nA row appears only after the next official result settles the pending period.",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    lineHeight = 18.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                rows.forEach { item ->
                    HistoryOutcomeCard(item)
                }
            }
        }
    }
}

@Composable
private fun HistoryOutcomeCard(item: SettledPrediction) {
    val accentColor = when {
        item.isJackpot -> VipGold
        item.isWin -> NeonGreen
        else -> ElectricRed
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xE6080408),
        border = BorderStroke(1.dp, CrimsonBorderSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(94.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "PERIOD » ${item.period.takeLast(6)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFF9D8494)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val badgeColor = if (item.prediction == PredictionSize.BIG) VipGold else CyberCyan
                    Box(
                        modifier = Modifier
                            .border(1.dp, badgeColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = item.prediction.name,
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = badgeColor
                        )
                    }

                    Text(
                        text = item.actualSize.name,
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFFF6EDF3)
                    )

                    NumberBall(number = item.number)

                    Box(
                        modifier = Modifier
                            .border(1.dp, Color(0xFF4B303E), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "L${item.level}",
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFBA9AAB)
                        )
                    }

                    val outcomeLabel = when {
                        item.isJackpot -> "♛ JACKPOT"
                        item.isWin -> "✓ WIN"
                        else -> "× LOSE"
                    }
                    Box(
                        modifier = Modifier
                            .border(1.5.dp, accentColor, RoundedCornerShape(24.dp))
                            .background(accentColor.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = outcomeLabel,
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (item.isJackpot) 12.sp else 13.sp,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberBall(number: Int) {
    val brush = when {
        number == 0 || number == 5 -> Brush.linearGradient(listOf(VioletBallEnd, Color(0xFFFF0057)))
        number % 2 == 1 -> Brush.linearGradient(listOf(Color(0xFF00CE71), Color(0xFF009B54)))
        else -> Brush.linearGradient(listOf(ElectricRed, Color(0xFFB80030)))
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            fontFamily = RajdhaniFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )
    }
}
