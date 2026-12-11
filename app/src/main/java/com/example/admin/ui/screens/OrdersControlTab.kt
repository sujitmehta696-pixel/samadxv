package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.data.model.AdminOrderRecord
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
import java.util.Locale

@Composable
fun OrdersControlTab(
    orders: List<AdminOrderRecord>,
    modifier: Modifier = Modifier
) {
    val paidOrders = orders.filter { it.status == "PAID" }
    val totalRevenue = paidOrders.sumOf { it.amountInr }
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AdminPanel,
                border = BorderStroke(1.dp, AdminPanelBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("PAID REVENUE", fontFamily = AdminMono, fontSize = 9.sp, color = AdminMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("₹$totalRevenue", fontFamily = AdminMono, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AdminGreen)
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AdminPanel,
                border = BorderStroke(1.dp, AdminPanelBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("PAID / TOTAL", fontFamily = AdminMono, fontSize = 9.sp, color = AdminMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${paidOrders.size} / ${orders.size}", fontFamily = AdminMono, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AdminGold)
                }
            }
        }

        Text(
            text = "FAMGATEWAY ORDERS",
            fontFamily = AdminRajdhani,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )

        if (orders.isEmpty()) {
            Text(
                text = "No Famgateway orders recorded yet.",
                fontFamily = AdminMono,
                fontSize = 10.sp,
                color = AdminMuted
            )
        } else {
            orders.forEach { order ->
                val statusColor = when (order.status) {
                    "PAID" -> AdminGreen
                    "FAILED" -> AdminCrimson
                    else -> AdminGold
                }
                val timeStr = order.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "JUST NOW"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminPanel,
                    border = BorderStroke(1.dp, AdminPanelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₹${order.amountInr} · ${order.planId.uppercase()}",
                                fontFamily = AdminMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            Text(
                                text = order.status,
                                fontFamily = AdminMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${order.userEmail.ifBlank { order.userId }} · $timeStr",
                            fontFamily = AdminMono,
                            fontSize = 9.sp,
                            color = AdminMuted
                        )
                        if (order.gatewayTxId.isNotBlank()) {
                            Text(
                                text = "TX: ${order.gatewayTxId}",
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
}
