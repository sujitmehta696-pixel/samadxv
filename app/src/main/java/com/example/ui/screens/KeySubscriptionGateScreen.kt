package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SubscriptionPlan
import com.example.ui.components.formatRemainingCountdown
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGold
import com.example.ui.viewmodel.CheckoutUiState
import com.example.ui.viewmodel.VipAccessUiState

@Composable
fun KeySubscriptionGateScreen(
    uiState: VipAccessUiState,
    userEmail: String,
    onUnlockExisting: () -> Unit,
    onRedeemKey: (String) -> Unit,
    onSelectPlanAndPay: (SubscriptionPlan) -> Unit,
    onSignOut: () -> Unit
) {
    var keyInput by remember(uiState.license?.keyCode) {
        mutableStateOf(
            if (uiState.hasValidLicense) uiState.license?.keyCode.orEmpty() else ""
        )
    }
    var selectedPlanId by remember(uiState.plans) {
        mutableStateOf(uiState.plans.firstOrNull()?.id.orEmpty())
    }
    val selectedPlan = uiState.plans.firstOrNull { it.id == selectedPlanId }
        ?: uiState.plans.firstOrNull()

    val isCreatingOrder = uiState.checkoutState is CheckoutUiState.CreatingOrder

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF3D061A), ObsidianBg),
                    radius = 1400f
                )
            )
            .systemBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF130912),
            border = BorderStroke(1.dp, Color(0x88FF285A)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bmw_brand_logo),
                    contentDescription = "BMW V6 VIP logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.dp, CrimsonPrimary, RoundedCornerShape(22.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.brand_title),
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = 2.4.sp,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.key_gate_subtitle),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${userEmail.ifBlank { "Signed-In User" }} · DEVICE ${uiState.deviceId.take(10)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = CyberCyan
                )

                // Status / Lock Banner
                if (uiState.lockReason != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x2AFF003F),
                        border = BorderStroke(1.dp, ElectricRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = ElectricRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.lockReason.orEmpty(),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = ElectricRed
                            )
                        }
                    }
                }

                // Active License Card (if user already has an active non-expired key)
                if (uiState.hasValidLicense && uiState.license != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x1C00EF89),
                        border = BorderStroke(1.dp, NeonGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ACTIVE VIP KEY",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NeonGreen
                                )
                                Text(
                                    text = "TTL ${formatRemainingCountdown(uiState.remainingMillis)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = VipGold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.license.keyCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onUnlockExisting,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonGreen,
                                    contentColor = Color(0xFF001C10)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("unlock_active_key_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ENTER VIP PREDICTOR",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Manual / Voucher Key Entry
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.uppercase() },
                    singleLine = true,
                    label = {
                        Text(
                            "VIP ACCESS KEY (1 USER = 1 KEY)",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp
                        )
                    },
                    placeholder = {
                        Text(
                            stringResource(R.string.key_input_placeholder),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = VipGold
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonPrimary,
                        unfocusedBorderColor = Color(0xFF773148),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF0D070D),
                        unfocusedContainerColor = Color(0xFF0D070D)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vip_key_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { onRedeemKey(keyInput) },
                    enabled = keyInput.isNotBlank() && !uiState.isRedeemingKey,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2B1022),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, CrimsonPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("redeem_key_button")
                ) {
                    if (uiState.isRedeemingKey) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.unlock_access_btn),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                if (!uiState.keyActionMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.keyActionMessage,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = if (uiState.keyActionError) ElectricRed else NeonGreen,
                        textAlign = TextAlign.Center
                    )
                }

                // 4 Admin-Controlled Subscription Plans + Famgateway Checkout
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.plans_section_title),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = VipGold
                    )
                    Text(
                        text = if (uiState.gatewayConfig.isReadyForCheckout) "FAMGATEWAY LIVE" else "ADMIN SETUP REQUIRED",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = if (uiState.gatewayConfig.isReadyForCheckout) NeonGreen else TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.plans.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF190E1A),
                        border = BorderStroke(1.dp, CrimsonBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Subscription plans are controlled from the Admin APK. Open BMW V6 Admin to publish plans and Famgateway credentials.",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            lineHeight = 16.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.plans.chunked(2).forEach { rowPlans ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPlans.forEach { plan ->
                                    val isSelected = selectedPlan?.id == plan.id
                                    PlanGridCard(
                                        plan = plan,
                                        selected = isSelected,
                                        onClick = { selectedPlanId = plan.id },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("plan_card_${plan.id}")
                                    )
                                }
                                if (rowPlans.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { selectedPlan?.let(onSelectPlanAndPay) },
                        enabled = selectedPlan != null && !isCreatingOrder && uiState.gatewayConfig.isReadyForCheckout,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF331825),
                            disabledContentColor = Color(0x88FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pay_famgateway_button")
                    ) {
                        if (isCreatingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "INITIATING IN-APP GATEWAY...",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Payment,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedPlan?.let {
                                    "PAY ₹${it.priceInr} · ${it.title} (IN-APP)"
                                } ?: stringResource(R.string.pay_via_famgateway),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    if (!uiState.gatewayConfig.isReadyForCheckout) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Waiting for Admin to enable Famgateway API key & backend URL in the Admin APK.",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0x44FF003F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("key_gate_sign_out")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sign_out),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanGridCard(
    plan: SubscriptionPlan,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0x2EFF164E) else Color(0xFF190E1B),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CrimsonPrimary else Color(0x44FF4B6F)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.badge.ifBlank { "VIP" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = VipGold
                )
                Text(
                    text = "${plan.durationHours}H",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = CyberCyan
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = plan.title,
                fontFamily = RajdhaniFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "₹${plan.priceInr}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (selected) NeonGreen else Color.White
            )
        }
    }
}
