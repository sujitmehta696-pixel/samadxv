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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.data.model.AdminPlan
import com.example.admin.ui.theme.AdminCyan
import com.example.admin.ui.theme.AdminGold
import com.example.admin.ui.theme.AdminGreen
import com.example.admin.ui.theme.AdminMono
import com.example.admin.ui.theme.AdminMuted
import com.example.admin.ui.theme.AdminPanel
import com.example.admin.ui.theme.AdminPanelBorder
import com.example.admin.ui.theme.AdminRajdhani

@Composable
fun PlansControlTab(
    plans: List<AdminPlan>,
    isBusy: Boolean,
    onUpdatePlan: (id: String, title: String, price: Long, hours: Long, badge: String, active: Boolean) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SUBSCRIPTION TIERS",
                    fontFamily = AdminRajdhani,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = AdminGold
                )
                Text(
                    text = "Control prices, hours & availability shown in User App.",
                    fontFamily = AdminMono,
                    fontSize = 9.sp,
                    color = AdminMuted
                )
            }
            OutlinedButton(
                onClick = onRestoreDefaults,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AdminCyan),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("admin_restore_plans_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = AdminCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SEED 4 DEFAULTS",
                    fontFamily = AdminMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = AdminCyan
                )
            }
        }

        plans.forEach { plan ->
            EditablePlanCard(
                plan = plan,
                isBusy = isBusy,
                onSave = { title, price, hours, badge, active ->
                    onUpdatePlan(plan.id, title, price, hours, badge, active)
                }
            )
        }
    }
}

@Composable
private fun EditablePlanCard(
    plan: AdminPlan,
    isBusy: Boolean,
    onSave: (title: String, price: Long, hours: Long, badge: String, active: Boolean) -> Unit
) {
    var title by remember(plan.id, plan.title) { mutableStateOf(plan.title) }
    var priceText by remember(plan.id, plan.priceInr) { mutableStateOf(plan.priceInr.toString()) }
    var hoursText by remember(plan.id, plan.durationHours) { mutableStateOf(plan.durationHours.toString()) }
    var badge by remember(plan.id, plan.badge) { mutableStateOf(plan.badge) }
    var active by remember(plan.id, plan.active) { mutableStateOf(plan.active) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AdminPanel,
        border = BorderStroke(1.dp, if (active) AdminPanelBorder else Color(0x33FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${plan.id.uppercase()} · ₹$priceText / ${hoursText}H",
                    fontFamily = AdminMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (active) AdminGreen else AdminMuted
                )
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF001C10),
                        checkedTrackColor = AdminGreen
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("TITLE", fontFamily = AdminMono, fontSize = 8.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = AdminPanelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it.uppercase() },
                    label = { Text("BADGE", fontFamily = AdminMono, fontSize = 8.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = AdminPanelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("PRICE (₹)", fontFamily = AdminMono, fontSize = 8.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = AdminPanelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("HOURS", fontFamily = AdminMono, fontSize = 8.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = AdminPanelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val p = priceText.toLongOrNull() ?: plan.priceInr
                        val h = hoursText.toLongOrNull() ?: plan.durationHours
                        onSave(title, p, h, badge, active)
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminGold,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("save_plan_${plan.id}")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save plan", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
