package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VipPanelCard
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderSoft
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGold
import com.example.ui.viewmodel.PredictorUiState

@Composable
fun DashboardScreen(
    state: PredictorUiState,
    onRunPrediction: () -> Unit,
    onCopyPrediction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val orbAlpha by animateFloatAsState(
        targetValue = if (state.predictionRevealed) 1f else 0.72f,
        label = "orb_alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Joker Hero Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF09070D),
            border = BorderStroke(1.dp, Color(0x99FF003F)),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.bmw_joker_hero),
                    contentDescription = "VIP Joker artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.76f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x66050208),
                                    Color(0x33050208),
                                    Color(0xF5050208)
                                )
                            )
                        )
                )

                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.next_period_label),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                letterSpacing = 2.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.currentPeriod?.let { "NEXT / $it" }
                                    ?: stringResource(R.string.calculating),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }

                        Box(
                            modifier = Modifier
                                .border(1.dp, Color(0x4DF8D37B), RoundedCornerShape(8.dp))
                                .background(Color(0x14F8D37B), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (state.currentLevel == 1) "LEVEL: 1 / PRIMARY" else "LEVEL: 2 / RECOVERY",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = VipGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.hero_kicker),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            letterSpacing = 2.8.sp,
                            color = Color(0xFFF5BECC)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.hero_title),
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            letterSpacing = 1.6.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Central Prediction Orb
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(164.dp)
                                .border(1.dp, Color(0x7AFF003F), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .border(1.dp, Color(0x66FF4B6F), CircleShape)
                        )
                        Column(
                            modifier = Modifier
                                .size(124.dp)
                                .clip(CircleShape)
                                .background(Color(0xB808030A))
                                .alpha(orbAlpha),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.prediction_label),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.sp,
                                letterSpacing = 1.8.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val predText = when {
                                state.predictionRevealed && state.currentPrediction != null ->
                                    state.currentPrediction.name
                                state.currentPrediction != null -> "READY"
                                else -> "WAITING"
                            }
                            Text(
                                text = predText,
                                fontFamily = RajdhaniFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (state.predictionRevealed) 36.sp else 26.sp,
                                letterSpacing = 2.sp,
                                color = if (state.predictionRevealed) Color.White else Color(0xFFA897A3)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(CrimsonBorderSoft)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.level_numbers_label),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                letterSpacing = 1.8.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.currentNumbers.isNotEmpty()) {
                                    state.currentNumbers.joinToString("  /  ")
                                } else {
                                    "ANALYZING..."
                                },
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                letterSpacing = 1.5.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.syncNote,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.sp,
                                lineHeight = 12.sp,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = onRunPrediction,
                            enabled = !state.isEngineRunning,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEC0041),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color(0xFFFF648A)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("run_prediction_button")
                        ) {
                            if (state.isEngineRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.engine_running),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.predictionRevealed) Icons.Default.Check else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.predictionRevealed) {
                                        stringResource(R.string.prediction_ready)
                                    } else {
                                        stringResource(R.string.run_prediction)
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            val pred = state.currentPrediction
                            val period = state.currentPeriod
                            if (state.predictionRevealed && pred != null && period != null) {
                                val text = "🦅 𝐁𝐌𝐖 𝐕𝟔\n⚡ 𝐏𝐄𝐑𝐈𝐎𝐃 » ${period.takeLast(3).padStart(3, '0')}\n🎯 ${if (pred.name == "BIG") "𝐁𝐈𝐆" else "𝐒𝐌𝐀𝐋𝐋"} » ${state.currentNumbers.joinToString(" / ")}"
                                clipboard.setText(AnnotatedString(text))
                                onCopyPrediction("PREDICTION COPIED")
                            }
                        },
                        enabled = state.predictionRevealed && state.currentPrediction != null,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, Color(0x99FFCD38)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xA32D1B05),
                            contentColor = VipGold,
                            disabledContentColor = Color(0x55FFC928)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copy_prediction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.copy_prediction),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.disclaimer),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = Color(0xFFB69AA9),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Stats Strip
        VipPanelCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StripStatCell("WINS", state.winsCount.toString(), NeonGreen, Modifier.weight(1f))
                VerticalDivider(modifier = Modifier.height(36.dp), color = CrimsonBorderSoft)
                StripStatCell("LOSSES", state.lossCount.toString(), ElectricRed, Modifier.weight(1f))
                VerticalDivider(modifier = Modifier.height(36.dp), color = CrimsonBorderSoft)
                StripStatCell(
                    "ACCURACY",
                    state.accuracyPercent?.let { "$it%" } ?: "—",
                    VipGold,
                    Modifier.weight(1f)
                )
            }
        }

        // Pattern Analysis Chart Card
        VipPanelCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PATTERN ANALYSIS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.8.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = "ACCURACY ${state.accuracyPercent?.let { "$it%" } ?: "—"}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = NeonGreen
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                PatternCurveCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CrimsonBorderSoft)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TREND",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 8.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = "WEIGHTED / LOW VOLATILITY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Color(0xFFD9C9F6)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = CrimsonPrimary
                    )
                }
            }
        }

        // Metric Grid (3 tiles)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricMiniCard("PREDICTION ENGINE", "V6.0", "PRIMARY", 1.0f, Modifier.weight(1f))
            MetricMiniCard("DATA STREAM", "LIVE", "OPTIMAL", 0.92f, Modifier.weight(1f))
            MetricMiniCard(
                "RESPONSE TIME",
                state.responseTimeMs?.let { "${it}ms" } ?: "—",
                if (state.responseTimeMs != null) "MEASURED" else "WAITING",
                0.88f,
                Modifier.weight(1f)
            )
        }

        // Server Uptime Mini Bars
        VipPanelCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SERVER UPTIME",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ORIGINAL ENGINE",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Color(0xFFECE2FF)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(26.dp)
                ) {
                    listOf(10, 15, 11, 19, 14, 23, 20, 25).forEach { h ->
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(h.dp)
                                .background(Color(0xFFA85DFF), RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StripStatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.sp,
            letterSpacing = 1.6.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            color = valueColor
        )
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    footer: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    VipPanelCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 7.sp,
                letterSpacing = 1.sp,
                color = TextSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color(0xFFF2E9FF),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x24B879FF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF8F47FF), Color(0xFFE1A6FF))
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = footer,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 7.sp,
                color = TextSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PatternCurveCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 12f), 0f)
        listOf(0.9f, 0.64f, 0.38f, 0.12f).forEach { frac ->
            drawLine(
                color = Color(0x22A66EE4),
                start = Offset(0f, h * frac),
                end = Offset(w, h * frac),
                pathEffect = dash
            )
        }

        val pts = listOf(
            0f to 0.84f,
            0.13f to 0.70f,
            0.25f to 0.56f,
            0.35f to 0.43f,
            0.46f to 0.62f,
            0.57f to 0.45f,
            0.68f to 0.36f,
            0.78f to 0.43f,
            0.88f to 0.28f,
            1f to 0.15f
        )

        val linePath = Path().apply {
            moveTo(pts.first().first * w, pts.first().second * h)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val cx = (p0.first + p1.first) * w / 2f
                cubicTo(cx, p0.second * h, cx, p1.second * h, p1.first * w, p1.second * h)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(Color(0x55A967FF), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = CyberPurple,
            style = Stroke(width = 4f)
        )
        val dotX = pts[8].first * w
        val dotY = pts[8].second * h
        drawCircle(color = Color(0xFFA45CFF), radius = 9f, center = Offset(dotX, dotY))
        drawCircle(color = Color(0xFFF5E9FF), radius = 5f, center = Offset(dotX, dotY))
    }
}
