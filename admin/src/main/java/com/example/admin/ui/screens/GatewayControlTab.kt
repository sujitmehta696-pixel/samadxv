package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.ui.theme.AdminCyan
import com.example.admin.ui.theme.AdminGold
import com.example.admin.ui.theme.AdminGreen
import com.example.admin.ui.theme.AdminMono
import com.example.admin.ui.theme.AdminMuted
import com.example.admin.ui.theme.AdminPanel
import com.example.admin.ui.theme.AdminPanelBorder
import com.example.admin.ui.theme.AdminRajdhani
import com.example.admin.ui.viewmodel.AdminDashboardUiState

@Composable
fun GatewayControlTab(
    state: AdminDashboardUiState,
    onSave: (apiKey: String, secret: String, backendUrl: String, telegramUrl: String, enabled: Boolean) -> Unit,
    onTestUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKey by remember(state.gatewayConfig.famgatewayApiKey) {
        mutableStateOf(state.gatewayConfig.famgatewayApiKey)
    }
    var secret by remember(state.secrets.famgatewaySecret) {
        mutableStateOf(state.secrets.famgatewaySecret)
    }
    var backendUrl by remember(state.gatewayConfig.backendUrl) {
        mutableStateOf(state.gatewayConfig.backendUrl)
    }
    var telegramUrl by remember(state.gatewayConfig.telegramUrl) {
        mutableStateOf(state.gatewayConfig.telegramUrl)
    }
    var enabled by remember(state.gatewayConfig.gatewayEnabled) {
        mutableStateOf(state.gatewayConfig.gatewayEnabled)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AdminPanel,
            border = BorderStroke(1.dp, AdminPanelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "FAMGATEWAY & BACKEND CONTROL",
                    fontFamily = AdminRajdhani,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = AdminGold
                )
                Text(
                    text = "Changes saved here push immediately to all User App instances. Checkout opens strictly inside the User App WebView.",
                    fontFamily = AdminMono,
                    fontSize = 9.sp,
                    lineHeight = 15.sp,
                    color = AdminMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ENABLE FAMGATEWAY CHECKOUT",
                            fontFamily = AdminMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (enabled) "LIVE IN USER APP" else "PAUSED",
                            fontFamily = AdminMono,
                            fontSize = 9.sp,
                            color = if (enabled) AdminGreen else AdminMuted
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF1A1200),
                            checkedTrackColor = AdminGold
                        ),
                        modifier = Modifier.testTag("admin_gateway_toggle")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                AdminField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = "FAMGATEWAY API KEY",
                    placeholder = "Enter Famgateway Merchant / API Key...",
                    icon = Icons.Default.VpnKey,
                    tag = "admin_api_key_input"
                )

                Spacer(modifier = Modifier.height(10.dp))
                AdminField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = "MERCHANT SECRET (ADMIN-ONLY)",
                    placeholder = "Optional Famgateway Secret / Webhook Salt...",
                    icon = Icons.Default.VpnKey,
                    tag = "admin_secret_input"
                )

                Spacer(modifier = Modifier.height(10.dp))
                AdminField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = "PAYMENT BACKEND URL",
                    placeholder = "https://your-backend.com/api",
                    icon = Icons.Default.Link,
                    tag = "admin_backend_url_input"
                )

                Spacer(modifier = Modifier.height(10.dp))
                AdminField(
                    value = telegramUrl,
                    onValueChange = { telegramUrl = it },
                    label = "OFFICIAL TELEGRAM URL",
                    placeholder = "https://t.me/+GjK8Q57gdzMyMmJl",
                    icon = Icons.Default.Link,
                    tag = "admin_telegram_url_input"
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestUrl(backendUrl) },
                        enabled = backendUrl.isNotBlank() && !state.isBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AdminCyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_test_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AdminCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TEST URL",
                            fontFamily = AdminMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = AdminCyan
                        )
                    }

                    Button(
                        onClick = { onSave(apiKey, secret, backendUrl, telegramUrl, enabled) },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminGold,
                            contentColor = Color(0xFF1A1200)
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("admin_save_gateway_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SAVE & SYNC",
                            fontFamily = AdminMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label, fontFamily = AdminMono, fontSize = 9.sp) },
        placeholder = { Text(placeholder, fontFamily = AdminMono, fontSize = 10.sp) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = AdminGold) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AdminGold,
            unfocusedBorderColor = AdminPanelBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF0D0812),
            unfocusedContainerColor = Color(0xFF0D0812)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}
