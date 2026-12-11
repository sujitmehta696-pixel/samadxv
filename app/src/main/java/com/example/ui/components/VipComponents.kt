package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderSoft
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonStrong
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianPanel
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGold

enum class VipTab(val label: String, val icon: ImageVector) {
    DASHBOARD("DASHBOARD", Icons.Default.Home),
    HISTORY("HISTORY", Icons.Default.History),
    STATS("STATS", Icons.Default.BarChart),
    PROFILE("PROFILE", Icons.Default.Person)
}

@Composable
fun VipPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CrimsonBorderSoft,
    backgroundColor: Color = ObsidianPanel.copy(alpha = 0.90f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun VipTopBar(
    onToast: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xE60C070B),
        border = BorderStroke(1.dp, Color(0x66FF003F))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bmw_brand_logo),
                    contentDescription = "BMW V6 VIP logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, ElectricRed, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.brand_title),
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 1.6.sp,
                        color = ElectricRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.brand_subtitle),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        letterSpacing = 2.4.sp,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .border(1.dp, CrimsonBorder, RoundedCornerShape(8.dp))
                        .background(Color(0x187A33D6), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.version_tag),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFFD7B6FF)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("overflow_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Open system menu",
                            tint = Color(0xFFD5B7FF)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = Color(0xFF17112F)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Console preferences", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToast("Console preferences are active in this session")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("License security", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToast("Device-bound single VIP license active")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sign Out", fontSize = 12.sp, color = CrimsonPrimary) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Logout,
                                    contentDescription = null,
                                    tint = CrimsonPrimary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSignOut()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VipStatusBar(
    remainingMillis: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(NeonGreen)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "SYSTEM STATUS / ONLINE",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                letterSpacing = 1.4.sp,
                color = TextSecondary
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "KEY TTL / ${formatRemainingCountdown(remainingMillis)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
                color = VipGold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CyberPurple)
            )
        }
    }
}

@Composable
fun VipPrimaryTabs(
    currentTab: VipTab,
    onSelectTab: (VipTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PrimaryTabPill(
            label = "⚡ PREDICTION",
            selected = currentTab == VipTab.DASHBOARD,
            onClick = { onSelectTab(VipTab.DASHBOARD) },
            modifier = Modifier
                .weight(1f)
                .testTag("primary_tab_prediction")
        )
        PrimaryTabPill(
            label = "◷ HISTORY",
            selected = currentTab == VipTab.HISTORY,
            onClick = { onSelectTab(VipTab.HISTORY) },
            modifier = Modifier
                .weight(1f)
                .testTag("primary_tab_history")
        )
    }
}

@Composable
private fun PrimaryTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(Color(0xFFD90038), Color(0xFFFF004C)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xE009050A), Color(0xE009050A)))
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (selected) Color(0xFFFF7594) else CrimsonBorder,
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = RajdhaniFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 1.4.sp,
            color = if (selected) Color.White else Color(0xFFC5AEBC)
        )
    }
}

@Composable
fun VipBottomNavBar(
    currentTab: VipTab,
    onSelectTab: (VipTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = Color(0xF50A050A),
        border = BorderStroke(1.dp, Color(0x44FF003F))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavTabItem(
                tab = VipTab.DASHBOARD,
                selected = currentTab == VipTab.DASHBOARD,
                onClick = { onSelectTab(VipTab.DASHBOARD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_dashboard")
            )
            NavTabItem(
                tab = VipTab.HISTORY,
                selected = currentTab == VipTab.HISTORY,
                onClick = { onSelectTab(VipTab.HISTORY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_history")
            )

            // Center Hex Home Button
            Box(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF240615))
                    .border(1.5.dp, ElectricRed, RoundedCornerShape(16.dp))
                    .clickable { onSelectTab(VipTab.DASHBOARD) }
                    .testTag("nav_home_hex"),
                contentAlignment = Alignment.Center
            ) {
                HexMarkIcon(modifier = Modifier.size(30.dp))
            }

            NavTabItem(
                tab = VipTab.STATS,
                selected = currentTab == VipTab.STATS,
                onClick = { onSelectTab(VipTab.STATS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_stats")
            )
            NavTabItem(
                tab = VipTab.PROFILE,
                selected = currentTab == VipTab.PROFILE,
                onClick = { onSelectTab(VipTab.PROFILE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_profile")
            )
        }
    }
}

@Composable
private fun NavTabItem(
    tab: VipTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) Color(0xFFFF4675) else Color(0x66DBC2FF)
    Column(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun HexMarkIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun hexPath(radius: Float): Path {
            val p = Path()
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 90).toDouble())
                val x = cx + radius * kotlin.math.cos(angle).toFloat()
                val y = cy + radius * kotlin.math.sin(angle).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            return p
        }
        drawPath(hexPath(size.minDimension * 0.46f), color = CrimsonPrimary, style = Stroke(width = 2.5f))
        drawPath(hexPath(size.minDimension * 0.30f), color = Color(0xFFDFBAFF), style = Stroke(width = 2.5f))
        drawPath(hexPath(size.minDimension * 0.14f), color = CrimsonStrong)
    }
}

fun formatRemainingCountdown(remainingMillis: Long): String {
    if (remainingMillis <= 0L) return "EXPIRED"
    val totalSec = remainingMillis / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        days > 0 -> "${days}d ${hours}h ${mins}m"
        hours > 0 -> "${hours}h ${mins}m ${secs}s"
        else -> "${mins}m ${secs}s"
    }
}
