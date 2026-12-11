package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VipPanelCard
import com.example.ui.components.formatRemainingCountdown
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBorderSoft
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGold
import com.example.ui.viewmodel.PredictorUiState
import com.example.ui.viewmodel.VipAccessUiState

@Composable
fun ProfileScreen(
    displayName: String,
    userEmail: String,
    accessState: VipAccessUiState,
    predictorState: PredictorUiState,
    onToggleNotifications: () -> Unit,
    onToggleSound: () -> Unit,
    onResetSession: () -> Unit,
    onSignOut: () -> Unit,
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
                    text = "OPERATOR CONSOLE / SESSION",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Account Profile",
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
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = CrimsonPrimary
                )
            }
        }

        // Profile & License Info Card
        VipPanelCard {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .border(1.dp, Color(0x80D6ABFF), RoundedCornerShape(14.dp))
                            .background(Color(0x269647FF), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "V6",
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                            color = Color(0xFFE4CAFF)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = displayName.ifBlank { "BMW V6 VIP Operator" },
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(NeonGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ONLINE / V6 VIP · $userEmail",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = NeonGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                ProfileDetailRow("ACTIVE KEY", accessState.license?.keyCode ?: "NONE", VipGold)
                ProfileDetailRow("PLAN TIER", accessState.license?.planTitle ?: "UNLICENSED", Color.White)
                ProfileDetailRow(
                    "VALIDITY LEFT",
                    formatRemainingCountdown(accessState.remainingMillis),
                    NeonGreen
                )
                ProfileDetailRow("BOUND DEVICE", accessState.deviceId.take(12), CyberCyan)
                ProfileDetailRow("LAST SYNC", predictorState.lastSyncTime, Color(0xFFE0D1F7))
                ProfileDetailRow("ENGINE SOURCE", "ORIGINAL API", Color(0xFFE0D1F7))
            }
        }

        // Console Controls
        VipPanelCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CONSOLE CONTROLS",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                ControlToggleRow(
                    icon = Icons.Default.Notifications,
                    title = "NOTIFICATIONS",
                    subtitle = "Prediction alerts",
                    checked = predictorState.notificationsEnabled,
                    onCheckedChange = { onToggleNotifications() },
                    tag = "toggle_notifications"
                )
                ControlToggleRow(
                    icon = Icons.Default.VolumeUp,
                    title = "ENGINE SOUND",
                    subtitle = "Synthesized V6 rev on run",
                    checked = predictorState.soundEnabled,
                    onCheckedChange = { onToggleSound() },
                    tag = "toggle_sound"
                )
            }
        }

        OutlinedButton(
            onClick = onResetSession,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0x40FF668D)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricRed),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_stats_button")
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.reset_local_stats),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CrimsonBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_sign_out_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.sign_out),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String, valueColor: Color) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CrimsonBorderSoft)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = TextSecondary
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = valueColor
            )
        }
    }
}

@Composable
private fun ControlToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CrimsonBorderSoft)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .border(1.dp, CrimsonBorder, RoundedCornerShape(8.dp))
                        .background(Color(0x149647FF), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFFD2B1FF),
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color(0xFFEDE2FF)
                    )
                    Text(
                        text = subtitle,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = CrimsonPrimary
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}
