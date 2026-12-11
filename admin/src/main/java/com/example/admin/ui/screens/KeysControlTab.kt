package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.data.model.AdminLicenseRecord
import com.example.admin.data.model.AdminPlan
import com.example.admin.data.model.AdminVoucherRecord
import com.example.admin.ui.theme.AdminCrimson
import com.example.admin.ui.theme.AdminCyan
import com.example.admin.ui.theme.AdminGold
import com.example.admin.ui.theme.AdminGreen
import com.example.admin.ui.theme.AdminMono
import com.example.admin.ui.theme.AdminMuted
import com.example.admin.ui.theme.AdminPanel
import com.example.admin.ui.theme.AdminPanelBorder
import com.example.admin.ui.theme.AdminRajdhani
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KeysControlTab(
    plans: List<AdminPlan>,
    vouchers: List<AdminVoucherRecord>,
    licenses: List<AdminLicenseRecord>,
    isBusy: Boolean,
    onGenerateVoucher: (AdminPlan, String) -> Unit,
    onRevokeVoucher: (String) -> Unit,
    onToggleLicenseLock: (AdminLicenseRecord) -> Unit,
    onResetDevice: (String) -> Unit,
    onExtendHours: (AdminLicenseRecord, Long) -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedPlanId by remember(plans) { mutableStateOf(plans.firstOrNull()?.id.orEmpty()) }
    var noteText by remember { mutableStateOf("") }
    val selectedPlan = plans.firstOrNull { it.id == selectedPlanId } ?: plans.firstOrNull()
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Generator Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AdminPanel,
            border = BorderStroke(1.dp, AdminPanelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "GENERATE 1-USER ACCESS KEY",
                    fontFamily = AdminRajdhani,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = AdminGold
                )
                Text(
                    text = "Creates a single-use key bound on redemption to 1 user and 1 device.",
                    fontFamily = AdminMono,
                    fontSize = 9.sp,
                    color = AdminMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    plans.forEach { plan ->
                        val selected = selectedPlan?.id == plan.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AdminGold.copy(alpha = 0.2f) else Color(0xFF0E0815),
                            border = BorderStroke(1.dp, if (selected) AdminGold else AdminPanelBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedPlanId = plan.id }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${plan.durationHours}H",
                                    fontFamily = AdminMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selected) AdminGold else Color.White
                                )
                                Text(
                                    text = "₹${plan.priceInr}",
                                    fontFamily = AdminMono,
                                    fontSize = 9.sp,
                                    color = AdminMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("BUYER / NOTE (OPTIONAL)", fontFamily = AdminMono, fontSize = 9.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = AdminPanelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        selectedPlan?.let {
                            onGenerateVoucher(it, noteText)
                            noteText = ""
                        }
                    },
                    enabled = selectedPlan != null && !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminGold,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_generate_key_button")
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GENERATE KEY (${selectedPlan?.title ?: "SELECT PLAN"})",
                        fontFamily = AdminMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Active User Licenses
        Text(
            text = "USER LICENSES (${licenses.size})",
            fontFamily = AdminRajdhani,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )
        if (licenses.isEmpty()) {
            Text(
                text = "No user licenses activated yet.",
                fontFamily = AdminMono,
                fontSize = 10.sp,
                color = AdminMuted
            )
        } else {
            licenses.forEach { lic ->
                val isLocked = lic.status == "LOCKED"
                val expText = lic.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: "N/A"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminPanel,
                    border = BorderStroke(1.dp, if (isLocked) AdminCrimson else AdminPanelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lic.keyCode,
                                fontFamily = AdminMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AdminGold
                            )
                            Text(
                                text = lic.status,
                                fontFamily = AdminMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isLocked) AdminCrimson else AdminGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${lic.userEmail.ifBlank { lic.userId }} · ${lic.planTitle} (${lic.source})",
                            fontFamily = AdminMono,
                            fontSize = 9.sp,
                            color = Color.White
                        )
                        Text(
                            text = "EXP: $expText · DEV: ${lic.deviceId.ifBlank { "UNBOUND" }}",
                            fontFamily = AdminMono,
                            fontSize = 9.sp,
                            color = AdminCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleLicenseLock(lic) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isLocked) AdminGreen else AdminCrimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isLocked) AdminGreen else AdminCrimson,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isLocked) "UNLOCK" else "LOCK",
                                    fontFamily = AdminMono,
                                    fontSize = 9.sp,
                                    color = if (isLocked) AdminGreen else AdminCrimson
                                )
                            }
                            OutlinedButton(
                                onClick = { onExtendHours(lic, 24L) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AdminGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "+24H",
                                    fontFamily = AdminMono,
                                    fontSize = 9.sp,
                                    color = AdminGold
                                )
                            }
                            OutlinedButton(
                                onClick = { onResetDevice(lic.userId) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AdminCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.PhonelinkErase,
                                    contentDescription = null,
                                    tint = AdminCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "UNBIND",
                                    fontFamily = AdminMono,
                                    fontSize = 9.sp,
                                    color = AdminCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Voucher Keys
        Text(
            text = "ISSUED VOUCHER KEYS (${vouchers.size})",
            fontFamily = AdminRajdhani,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )
        vouchers.forEach { v ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AdminPanel,
                border = BorderStroke(1.dp, AdminPanelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = v.keyCode,
                            fontFamily = AdminMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = AdminGold
                        )
                        Text(
                            text = "${v.durationHours}H · ${v.status}${if (v.note.isNotBlank()) " · ${v.note}" else ""}",
                            fontFamily = AdminMono,
                            fontSize = 9.sp,
                            color = if (v.status == "UNCLAIMED") AdminGreen else AdminMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(v.keyCode))
                            onCopiedMessage("Copied ${v.keyCode}")
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy key", tint = AdminCyan)
                    }
                    if (v.status == "UNCLAIMED") {
                        IconButton(onClick = { onRevokeVoucher(v.keyCode) }) {
                            Icon(Icons.Default.Block, contentDescription = "Revoke key", tint = AdminCrimson)
                        }
                    }
                }
            }
        }
    }
}
