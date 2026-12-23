package com.example.ui.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.ParchaAttachmentPreview
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun StaffPanelScreen(
    activeStaff: StaffEntity?,
    allStaff: List<StaffEntity>,
    orders: List<CustomerOrderEntity>,
    restocks: List<RestockOrderEntity>,
    components: List<ComponentEntity>,
    catalogIndex: FastCatalogIndex?,
    posBalances: List<PosSaleBalanceEntity> = emptyList(),
    onLogout: () -> Unit,
    onDispatchByMart: (String, String) -> Unit,
    onUpdateMartStatus: (String, DispatchStatus, String) -> Unit = { _, _, _ -> },
    onMarkDelivered: (String) -> Unit,
    onBillParcha: (CustomerOrderEntity, Int) -> Unit,
    onRecordPosSale: (String, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onCollectPosPayment: (PosSaleBalanceEntity, Int) -> Unit = { _, _ -> },
    onUpdateRestock: (RestockOrderEntity, RestockStatus, String, String) -> Unit,
    onAddComponentNoDelete: (String, String, String, String, String, String, Int, (Boolean, String) -> Unit) -> Unit,
    onUpdateRate: (Long, Int) -> Unit
) {
    if (activeStaff == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Portal locked. Please sign in with your Staff ID & Password.")
        }
        return
    }

    // Strictly restricted Staff tabs: POS Counter (balances), Mart Pack Queue, and Parcha Bills
    val availableTabs = remember {
        listOf("POS Balances", "Mart Pack Queue", "Parcha Bills")
    }
    var selectedTab by remember { mutableStateOf(0) }
    var noteDialogOrder by remember { mutableStateOf<Pair<CustomerOrderEntity, DispatchStatus>?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(SoftLightGray)) {
        Surface(color = CrispWhite, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp, 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeStaff.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "ID: ${activeStaff.staffId} • POS & Main Mart Packing Only",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge("RESTRICTED", StatusWarningBg, StatusWarning)
                        IconButton(onClick = onLogout) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = "Lock Staff Portal",
                                tint = StatusDanger
                            )
                        }
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = CrispWhite, contentColor = BykeaGreen) {
            availableTabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                )
            }
        }

        when (selectedTab) {
            0 -> StaffPosBalancesTab(
                posBalances = posBalances,
                onRecordSale = onRecordPosSale,
                onCollectPayment = onCollectPosPayment
            )
            1 -> {
                // Only orders claimed by Main Mughal Mart (or open for Main Mart packing)
                val martOrders = remember(orders) {
                    orders.filter {
                        val ds = DispatchStatus.fromRaw(it.dispatchStatus)
                        ds == DispatchStatus.CLAIMED_BY_MART ||
                            (!it.martDispatchedBy.isNullOrBlank() && ds != DispatchStatus.BROADCAST_OPEN && it.acceptedByPartnerId.isNullOrBlank())
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (martOrders.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No orders currently assigned to Main Mughal Mart packing queue.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = MutedGray),
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }
                    items(martOrders, key = { it.orderCode }) { order ->
                        val ds = DispatchStatus.fromRaw(order.dispatchStatus)
                        Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(order.orderCode, style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                    StatusBadge(ds.label, StatusInfoBg, StatusInfo)
                                }
                                Text("${order.customerName} • ${order.city}", style = MaterialTheme.typography.bodyMedium)
                                Text("${order.itemCount} item(s) • ${formatPkr(order.totalPkr)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = BrandMono, color = DeepEmerald))
                                if (order.deliveryNote.isNotBlank()) {
                                    Text("Note: ${order.deliveryNote}", style = MaterialTheme.typography.labelSmall.copy(color = DarkCharcoal))
                                }
                                when (ds) {
                                    DispatchStatus.CLAIMED_BY_MART -> Button(
                                        onClick = { noteDialogOrder = order to DispatchStatus.PACKED },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text("Mark Packed") }
                                    DispatchStatus.PACKED -> Button(
                                        onClick = { noteDialogOrder = order to DispatchStatus.OUT_FOR_DELIVERY },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text("Out for Delivery") }
                                    DispatchStatus.OUT_FOR_DELIVERY -> Button(
                                        onClick = { noteDialogOrder = order to DispatchStatus.DELIVERED },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text("Mark Delivered") }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val parchaOrders = orders.filter { it.isParchaOrder }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (parchaOrders.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No Parcha / Photo orders waiting for billing.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = MutedGray),
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }
                    items(parchaOrders, key = { it.orderCode }) { order ->
                        var billAmount by remember { mutableStateOf(order.subtotalPkr.takeIf { it > 0 }?.toString() ?: "") }
                        Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${order.orderCode} • ${order.customerName} (${order.city})", style = MaterialTheme.typography.titleSmall)
                                Text("Mobile: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono))
                                ParchaAttachmentPreview(
                                    photoUri = order.parchaPhotoUri,
                                    rawText = order.parchaRawText
                                )
                                OutlinedTextField(
                                    value = billAmount,
                                    onValueChange = { billAmount = it.filter(Char::isDigit) },
                                    label = { Text("Billed Subtotal PKR") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onBillParcha(order, billAmount.toIntOrNull() ?: 500) },
                                    enabled = billAmount.isNotBlank(),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Generate Final Bill")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    noteDialogOrder?.let { (order, nextStatus) ->
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { noteDialogOrder = null },
            title = { Text("Update to ${nextStatus.label}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(200) },
                    label = { Text("Optional rider / courier note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMartStatus(order.orderCode, nextStatus, noteText)
                        noteDialogOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen)
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogOrder = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StaffPosBalancesTab(
    posBalances: List<PosSaleBalanceEntity>,
    onRecordSale: (String, String, Int, Int, String) -> Unit,
    onCollectPayment: (PosSaleBalanceEntity, Int) -> Unit
) {
    var custName by remember { mutableStateOf("") }
    var custPhone by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    val totalOutstanding = remember(posBalances) { posBalances.sumOf { it.balancePkr } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = SoftMintSurface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("POS Outstanding Ledger", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                        Text("pos_sale_balances", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono))
                    }
                    Text(
                        formatPkr(totalOutstanding),
                        style = MaterialTheme.typography.titleLarge.copy(color = DeepEmerald, fontFamily = BrandMono, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("New Counter Sale (Full / Partial Payment)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = custName, onValueChange = { custName = it.take(80) }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = custPhone, onValueChange = { custPhone = it.take(15) }, label = { Text("Phone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = totalText, onValueChange = { totalText = it.filter(Char::isDigit) }, label = { Text("Total PKR *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = paidText, onValueChange = { paidText = it.filter(Char::isDigit) }, label = { Text("Paid PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it.take(160) }, label = { Text("Parts / Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onRecordSale(custName, custPhone, totalText.toIntOrNull() ?: 0, paidText.toIntOrNull() ?: 0, noteText)
                            custName = ""; custPhone = ""; totalText = ""; paidText = ""; noteText = ""
                        },
                        enabled = custName.isNotBlank() && (totalText.toIntOrNull() ?: 0) > 0,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pos_save_sale_button")
                    ) { Text("Record Counter Sale") }
                }
            }
        }
        items(posBalances, key = { it.id }) { entry ->
            var payAmount by remember(entry.balancePkr) { mutableStateOf(if (entry.balancePkr > 0) entry.balancePkr.toString() else "") }
            Surface(shape = RoundedCornerShape(16.dp), color = CrispWhite, border = BorderStroke(1.dp, CardBorderGray), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${entry.invoiceCode} • ${entry.customerName}", style = MaterialTheme.typography.titleSmall)
                        StatusBadge(
                            if (entry.balancePkr > 0) "DUE ${formatPkr(entry.balancePkr)}" else "CLEARED",
                            if (entry.balancePkr > 0) StatusWarningBg else SoftMintSurface,
                            if (entry.balancePkr > 0) StatusWarning else DeepEmerald
                        )
                    }
                    Text("Total: ${formatPkr(entry.totalPkr)} • Paid: ${formatPkr(entry.paidPkr)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = MutedGray))
                    if (entry.note.isNotBlank()) Text(entry.note, style = MaterialTheme.typography.labelSmall.copy(color = DarkCharcoal))
                    if (entry.balancePkr > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = payAmount,
                                onValueChange = { payAmount = it.filter(Char::isDigit) },
                                label = { Text("Collect PKR") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onCollectPayment(entry, payAmount.toIntOrNull() ?: 0) },
                                enabled = (payAmount.toIntOrNull() ?: 0) in 1..entry.balancePkr,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Collect") }
                        }
                    }
                }
            }
        }
    }
}

