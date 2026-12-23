package com.example.ui.partner

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.ComponentThumbnail
import com.example.ui.components.PackingSlipDialog
import com.example.ui.components.QualityBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun PartnerPortalScreen(
    activePartner: PartnerEntity?,
    allPartners: List<PartnerEntity>,
    orders: List<CustomerOrderEntity>,
    allComponents: List<ComponentEntity>,
    catalogIndex: FastCatalogIndex?,
    restockDraft: Map<Long, Int>,
    restocks: List<RestockOrderEntity>,
    rules: BusinessRulesEntity,
    soundAlertEnabled: Boolean,
    onToggleSound: () -> Unit,
    onLogout: () -> Unit,
    onAcceptOrder: (CustomerOrderEntity) -> Unit,
    onIgnoreOrder: (String) -> Unit = {},
    onReleaseOrder: (String) -> Unit = {},
    onUpdateDeliveryStatus: (String, DispatchStatus, String) -> Unit = { _, _, _ -> },
    onMarkDelivered: (String) -> Unit,
    onRestockQtyChange: (Long, Int) -> Unit,
    onParseWholesaleList: (String) -> ParsedListResult,
    onRepeatLastRestock: () -> Unit,
    onSubmitRestock: () -> Unit,
    onSubmitNewComponent: (String, String, String, String, String, String, String, Int, Int, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> }
) {
    if (activePartner == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Portal locked. Please sign in with your Partner ID & Password.")
        }
        return
    }

    EnsureNotificationPermissionEffect()
    var selectedTab by remember { mutableStateOf(0) }
    var slipOrder by remember { mutableStateOf<CustomerOrderEntity?>(null) }
    var statusDialogTarget by remember { mutableStateOf<Pair<CustomerOrderEntity, DispatchStatus>?>(null) }

    // Live 1-second ticker for 4-hr SLA countdown
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val newAlertsCount = remember(orders, activePartner.partnerId) {
        orders.count { order ->
            DispatchStatus.fromRaw(order.dispatchStatus) == DispatchStatus.BROADCAST_OPEN &&
                order.ignoredByPartnerIds.split(",").map { it.trim() }.none { it == activePartner.partnerId }
        }
    }
    val myActiveCount = remember(orders, activePartner.partnerId) {
        orders.count { order ->
            order.acceptedByPartnerId == activePartner.partnerId &&
                DispatchStatus.fromRaw(order.dispatchStatus) != DispatchStatus.DELIVERED
        }
    }

    val tabs = remember {
        listOf("New Order Alerts", "My Active Orders", "Buy Stock from Mart")
    }
    if (selectedTab >= tabs.size) selectedTab = 0

    // Pulse animation for Bykea Captain Online dot
    val infiniteTransition = rememberInfiniteTransition(label = "onlinePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Column(modifier = Modifier.fillMaxSize().background(SoftLightGray)) {
        // Bykea Captain Online Header Card
        Surface(
            color = CrispWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .alpha(if (activePartner.isActive) pulseAlpha else 0.4f)
                                .clip(CircleShape)
                                .background(if (activePartner.isActive) BykeaGreen else StatusDanger)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (activePartner.isActive) "ONLINE - RECEIVING ORDERS" else "ACCOUNT SUSPENDED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (activePartner.isActive) DeepEmerald else StatusDanger,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${activePartner.shopName} • ${activePartner.city}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleSound) {
                            Icon(
                                imageVector = if (soundAlertEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = "Order sound alert",
                                tint = if (soundAlertEnabled) BykeaGreen else MutedGray
                            )
                        }
                        IconButton(onClick = onLogout) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = "Lock Partner Portal",
                                tint = StatusDanger
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Commission Ledger Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftMintSurface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Mart Commission", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                            Text(
                                if (rules.globalCommissionPercent <= 0.0) "0% Launch Offer" else "${rules.globalCommissionPercent}% Fee",
                                style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftLightGray,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Commission Ledger", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                            Text(
                                formatPkrDouble(activePartner.totalCommissionOwedPkr),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoinsGoldBg
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rating", style = MaterialTheme.typography.labelSmall.copy(color = StatusWarning))
                            Text(
                                "${activePartner.rating}★ (${activePartner.strikes}/3)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = DarkCharcoal)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    "Signed in as ${activePartner.partnerId} • Private Partner Session",
                    style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono)
                )
            }
        }

        // Exact 3 Clean Partner Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CrispWhite,
            contentColor = BykeaGreen
        ) {
            tabs.forEachIndexed { idx, title ->
                val countBadge = when (idx) {
                    0 -> newAlertsCount
                    1 -> myActiveCount
                    else -> 0
                }
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("partner_tab_$idx"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (countBadge > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (idx == 0) StatusDanger else BykeaGreen
                                ) {
                                    Text(
                                        "$countBadge",
                                        style = MaterialTheme.typography.labelSmall.copy(color = CrispWhite, fontFamily = BrandMono),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> PartnerNewOrderAlertsTab(
                partner = activePartner,
                orders = orders,
                nowMillis = nowMillis,
                globalCommissionPct = rules.globalCommissionPercent,
                onAccept = onAcceptOrder,
                onIgnore = onIgnoreOrder
            )
            1 -> PartnerActiveOrdersTab(
                partner = activePartner,
                orders = orders,
                nowMillis = nowMillis,
                onRelease = onReleaseOrder,
                onRequestStatusChange = { order, next -> statusDialogTarget = order to next },
                onShowSlip = { slipOrder = it }
            )
            2 -> PartnerBulkRestockTab(
                partner = activePartner,
                catalog = allComponents,
                catalogIndex = catalogIndex,
                restockDraft = restockDraft,
                discountPct = rules.partnerWholesaleDiscountPercent,
                partnerRestocks = restocks.filter { it.partnerId == activePartner.partnerId },
                onQtyChange = onRestockQtyChange,
                onParseList = onParseWholesaleList,
                onRepeatLast = onRepeatLastRestock,
                onSubmitRestock = onSubmitRestock
            )
        }
    }

    slipOrder?.let { order ->
        PackingSlipDialog(
            order = order,
            partnerName = "${activePartner.shopName} (${activePartner.city})",
            onDismiss = { slipOrder = null }
        )
    }

    statusDialogTarget?.let { (order, nextStatus) ->
        var noteText by remember(order.orderCode, nextStatus) { mutableStateOf(order.deliveryNote) }
        AlertDialog(
            onDismissRequest = { statusDialogTarget = null },
            title = { Text("Update to ${nextStatus.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Order ${order.orderCode} • ${order.customerName}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(200) },
                        label = { Text("Optional rider / courier note") },
                        placeholder = { Text("e.g. Rider Ahmad 0300..., TCS #1234") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("partner_delivery_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDeliveryStatus(order.orderCode, nextStatus, noteText.trim())
                        statusDialogTarget = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                    modifier = Modifier.testTag("partner_confirm_status_button")
                ) {
                    Text("Confirm ${nextStatus.label}")
                }
            },
            dismissButton = {
                TextButton(onClick = { statusDialogTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PartnerNewOrderAlertsTab(
    partner: PartnerEntity,
    orders: List<CustomerOrderEntity>,
    nowMillis: Long,
    globalCommissionPct: Double,
    onAccept: (CustomerOrderEntity) -> Unit,
    onIgnore: (String) -> Unit
) {
    val openOrders = remember(orders, partner.city, partner.partnerId) {
        orders.filter { order ->
            DispatchStatus.fromRaw(order.dispatchStatus) == DispatchStatus.BROADCAST_OPEN &&
                order.ignoredByPartnerIds.split(",").map { it.trim() }.none { it == partner.partnerId }
        }.sortedWith(
            compareByDescending<CustomerOrderEntity> { it.city.equals(partner.city, ignoreCase = true) }
                .thenByDescending { it.createdAtMillis }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (openOrders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CrispWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No open order alerts right now", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "New customer orders broadcast here immediately in real time.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                        )
                    }
                }
            }
        }

        items(openOrders, key = { it.orderCode }) { order ->
            val isMyCity = order.city.equals(partner.city, ignoreCase = true)
            val commissionPct = if (order.commissionPercentSnapshot > 0.0) order.commissionPercentSnapshot else globalCommissionPct
            val commissionAmt = order.subtotalPkr * (commissionPct / 100.0)
            val lineItems = remember(order.itemsJson) { order.itemsJson.parseOrderLineItems() }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CrispWhite,
                border = BorderStroke(
                    width = if (isMyCity) 2.dp else 1.dp,
                    color = if (isMyCity) BykeaGreen else CardBorderGray
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(order.city, StatusInfoBg, StatusInfo)
                            if (isMyCity) {
                                StatusBadge("YOUR CITY", SoftMintSurface, DeepEmerald)
                            }
                            StatusBadge(formatElapsedMinutes(order.createdAtMillis, nowMillis), StatusWarningBg, StatusWarning)
                        }
                        Text(
                            order.orderCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = MutedGray)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(order.area, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${order.itemCount} item(s) • ${order.paymentMethod}",
                                style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatPkr(order.totalPkr),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = DeepEmerald,
                                    fontFamily = BrandMono,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                if (commissionPct <= 0.0) "Fee: Rs. 0 (0%)" else "Fee: ${formatPkrDouble(commissionAmt)} (${commissionPct}%)",
                                style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono)
                            )
                        }
                    }

                    if (lineItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftLightGray,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                lineItems.take(4).forEach { li ->
                                    Text(
                                        "• ${li.partNumber} (${li.packageType}) ×${li.quantity}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = DarkCharcoal),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (lineItems.size > 4) {
                                    Text(
                                        "+${lineItems.size - 4} more item(s)",
                                        style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = StatusWarning, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Phone & exact street unlock after you accept this order.",
                                style = MaterialTheme.typography.bodySmall.copy(color = DarkCharcoal)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onIgnore(order.orderCode) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CardBorderGray),
                            modifier = Modifier
                                .weight(0.38f)
                                .height(50.dp)
                                .testTag("ignore_order_${order.orderCode}")
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = MutedGray, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ignore", color = DarkCharcoal, maxLines = 1)
                        }
                        Button(
                            onClick = { onAccept(order) },
                            enabled = partner.isActive && partner.canAcceptOrders,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                            modifier = Modifier
                                .weight(0.62f)
                                .height(50.dp)
                                .testTag("accept_order_${order.orderCode}")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Accept Order", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerActiveOrdersTab(
    partner: PartnerEntity,
    orders: List<CustomerOrderEntity>,
    nowMillis: Long,
    onRelease: (String) -> Unit,
    onRequestStatusChange: (CustomerOrderEntity, DispatchStatus) -> Unit,
    onShowSlip: (CustomerOrderEntity) -> Unit
) {
    val context = LocalContext.current
    val myOrders = remember(orders, partner.partnerId) {
        orders.filter { it.acceptedByPartnerId == partner.partnerId }
            .sortedWith(
                compareBy<CustomerOrderEntity> { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.DELIVERED }
                    .thenByDescending { it.createdAtMillis }
            )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (myOrders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CrispWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No active accepted orders", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Accept an alert from New Order Alerts to start packing & delivery.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                        )
                    }
                }
            }
        }

        items(myOrders, key = { it.orderCode }) { order ->
            val dispatch = DispatchStatus.fromRaw(order.dispatchStatus)
            val isDelivered = dispatch == DispatchStatus.DELIVERED || order.status == OrderStatus.DELIVERED.name
            val nextStep = when (dispatch) {
                DispatchStatus.CLAIMED_BY_PARTNER -> DispatchStatus.PACKED
                DispatchStatus.PACKED -> DispatchStatus.OUT_FOR_DELIVERY
                DispatchStatus.OUT_FOR_DELIVERY -> DispatchStatus.DELIVERED
                else -> null
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CrispWhite,
                border = BorderStroke(1.dp, if (isDelivered) CardBorderGray else DeepEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(
                                dispatch.label,
                                if (isDelivered) SoftMintSurface else BykeaGreen,
                                if (isDelivered) DeepEmerald else CrispWhite
                            )
                            StatusBadge(order.city, StatusInfoBg, StatusInfo)
                        }
                        Text(order.orderCode, style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = MutedGray))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${order.itemCount} item(s) • ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall.copy(color = MutedGray))
                        Text(
                            formatPkr(order.totalPkr),
                            style = MaterialTheme.typography.titleMedium.copy(color = DeepEmerald, fontFamily = BrandMono, fontWeight = FontWeight.Bold)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftMintSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isDelivered) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("4-Hr Dispatch SLA", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                                    Text(
                                        formatSlaCountdown(order.slaDeadlineMillis, nowMillis),
                                        style = MaterialTheme.typography.labelLarge.copy(color = StatusDanger, fontFamily = BrandMono)
                                    )
                                }
                                HorizontalDivider(color = SoftMintBorder, modifier = Modifier.padding(vertical = 4.dp))
                            }
                            Text("Customer: ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                            Text("Phone: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono))
                            Text("Address: ${order.fullAddress}", style = MaterialTheme.typography.bodySmall.copy(color = MutedGray))
                            if (order.deliveryNote.isNotBlank()) {
                                Text("Note: ${order.deliveryNote}", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShowSlip(order) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BykeaGreen),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Packing Slip", color = DeepEmerald, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                WhatsAppHelper.openWhatsApp(
                                    context,
                                    order.customerPhone,
                                    WhatsAppHelper.buildCustomerBillMessage(order)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp Bill", color = CrispWhite, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (nextStep != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (dispatch == DispatchStatus.CLAIMED_BY_PARTNER) {
                                OutlinedButton(
                                    onClick = { onRelease(order.orderCode) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, StatusDanger),
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .height(48.dp)
                                        .testTag("release_order_${order.orderCode}")
                                ) {
                                    Text("Release", color = StatusDanger, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = { onRequestStatusChange(order, nextStep) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                modifier = Modifier
                                    .weight(if (dispatch == DispatchStatus.CLAIMED_BY_PARTNER) 0.58f else 1f)
                                    .height(48.dp)
                                    .testTag("progress_order_${order.orderCode}")
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when (nextStep) {
                                        DispatchStatus.PACKED -> "Mark Packed"
                                        DispatchStatus.OUT_FOR_DELIVERY -> "Out for Delivery"
                                        DispatchStatus.DELIVERED -> "Mark Delivered"
                                        else -> nextStep.label
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerBulkRestockTab(
    partner: PartnerEntity,
    catalog: List<ComponentEntity>,
    catalogIndex: FastCatalogIndex?,
    restockDraft: Map<Long, Int>,
    discountPct: Double,
    partnerRestocks: List<RestockOrderEntity>,
    onQtyChange: (Long, Int) -> Unit,
    onParseList: (String) -> ParsedListResult,
    onRepeatLast: () -> Unit,
    onSubmitRestock: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    var pasteWholesale by remember { mutableStateOf("") }
    var showPasteBox by remember { mutableStateOf(false) }

    val filtered = remember(filterQuery, catalogIndex, catalog.size) {
        if (catalogIndex != null) {
            catalogIndex.search(filterQuery, limit = 40).map { it.component }
        } else {
            SmartSearchEngine.search(filterQuery, catalog, limit = 40).map { it.component }
        }
    }
    val byId = remember(catalog) { catalog.associateBy { it.id } }
    val subtotal = restockDraft.entries.sumOf { (id, qty) -> (byId[id]?.pricePkr ?: 0) * qty }
    val netTotal = (subtotal * (1.0 - discountPct / 100.0)).toInt()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CrispWhite,
                    border = BorderStroke(1.dp, CardBorderGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRepeatLast,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = SoftMintSurface),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Repeat Last", color = DeepEmerald, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            Button(
                                onClick = { showPasteBox = !showPasteBox },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = SoftLightGray),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = DarkCharcoal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paste List", color = DarkCharcoal, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }

                        if (showPasteBox) {
                            OutlinedTextField(
                                value = pasteWholesale,
                                onValueChange = { pasteWholesale = it },
                                label = { Text("Paste wholesale list (e.g. IRFZ44N 100, SG3525 50)") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onParseList(pasteWholesale); pasteWholesale = ""; showPasteBox = false },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Load into Bulk Sheet")
                            }
                        }

                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("Filter parts for bulk sheet...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (partnerRestocks.isNotEmpty()) {
                item {
                    val last = partnerRestocks.first()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusInfoBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Latest: ${last.restockCode} (${last.status})", style = MaterialTheme.typography.labelMedium.copy(color = StatusInfo))
                                if (last.bilteeTracking.isNotBlank()) {
                                    Text("Biltee: ${last.courierName} • ${last.bilteeTracking}", style = MaterialTheme.typography.labelSmall.copy(color = DarkCharcoal))
                                }
                            }
                            Text(formatPkr(last.totalPkr), style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono, color = StatusInfo))
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { comp ->
                val curQty = restockDraft[comp.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CrispWhite,
                    border = BorderStroke(1.dp, if (curQty > 0) BykeaGreen else CardBorderGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ComponentThumbnail(component = comp, size = 48.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(comp.partNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                Text("${comp.packageType} • ${formatPkr(comp.pricePkr)}", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                            }
                            if (curQty > 0) {
                                StatusBadge("×$curQty", SoftMintSurface, DeepEmerald)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var customQtyText by remember(curQty) {
                                mutableStateOf(if (curQty > 0) curQty.toString() else "")
                            }
                            listOf(10, 50, 100).forEach { preset ->
                                Surface(
                                    onClick = { onQtyChange(comp.id, preset) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (curQty == preset) BykeaGreen else SoftLightGray,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        "$preset",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (curQty == preset) CrispWhite else DarkCharcoal,
                                            fontFamily = BrandMono
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customQtyText,
                                onValueChange = { raw ->
                                    val digits = raw.filter(Char::isDigit).take(5)
                                    customQtyText = digits
                                    onQtyChange(comp.id, digits.toIntOrNull() ?: 0)
                                },
                                placeholder = { Text("Custom", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono),
                                modifier = Modifier.weight(1f)
                            )
                            if (curQty > 0) {
                                IconButton(onClick = { onQtyChange(comp.id, 0) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear qty", tint = StatusDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Wholesale Checkout Bar
        Surface(
            color = CrispWhite,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${restockDraft.size} SKUs • ${discountPct}% Wholesale Off",
                        style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                    )
                    Text(
                        formatPkr(netTotal),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = BrandMono, color = DeepEmerald)
                    )
                }
                Button(
                    onClick = onSubmitRestock,
                    enabled = restockDraft.isNotEmpty() && partner.canBookRestock,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                    modifier = Modifier.height(50.dp).testTag("submit_restock_button")
                ) {
                    Text("Submit Restock")
                }
            }
        }
    }
}

@Composable
private fun PartnerAddItemTab(
    partner: PartnerEntity,
    existingCatalog: List<ComponentEntity>,
    catalogIndex: FastCatalogIndex?,
    onSubmit: (String, String, String, String, String, String, String, Int, Int, String, (Boolean, String) -> Unit) -> Unit
) {
    var partNumber by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MartConstants.CATEGORIES.first()) }
    var packageType by remember { mutableStateOf("TO-220") }
    var specs by remember { mutableStateOf("") }
    var equiv by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf(MartConstants.QUALITY_TAGS.first()) }
    var price by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("50") }
    var keywords by remember { mutableStateOf("") }
    var alertMsg by remember { mutableStateOf<String?>(null) }
    var alertError by remember { mutableStateOf(false) }

    val liveDuplicate = remember(partNumber, existingCatalog) {
        val key = SecurityHelper.normalizePartKey(partNumber)
        if (key.length >= 3) {
            existingCatalog.firstOrNull {
                it.normalizedKey == key || SecurityHelper.normalizePartKey(it.partNumber) == key
            }
        } else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Submit New Component", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "New submissions enter Pending Owner Approval. Anti-duplicate lock prevents double entries. Partners cannot delete or edit prices.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                    )

                    OutlinedTextField(
                        value = partNumber,
                        onValueChange = { partNumber = it; alertMsg = null },
                        label = { Text("Part Number * (e.g. HY3208)") },
                        isError = liveDuplicate != null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("partner_part_input")
                    )

                    if (liveDuplicate != null) {
                        Surface(
                            color = StatusDangerBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusDanger)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "DUPLICATE BLOCKED: \"${liveDuplicate.partNumber}\" already exists" +
                                        (if (liveDuplicate.approvalStatus == ApprovalStatus.PENDING.name) " (Pending Approval)" else "") +
                                        " (${formatPkr(liveDuplicate.pricePkr)})!",
                                    style = MaterialTheme.typography.bodySmall.copy(color = StatusDanger, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Component Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MartConstants.CATEGORIES.forEach { cat ->
                            val sel = category == cat
                            Surface(
                                onClick = { category = cat },
                                shape = RoundedCornerShape(50),
                                color = if (sel) BykeaGreen else SoftLightGray,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    cat.substringBefore(" ("),
                                    style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CrispWhite else DarkCharcoal),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = packageType,
                            onValueChange = { packageType = it },
                            label = { Text("Package (TO-220)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter(Char::isDigit) },
                            label = { Text("Suggested PKR *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = specs,
                        onValueChange = { specs = it },
                        label = { Text("Specs (e.g. 60V 190A)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = equiv,
                        onValueChange = { equiv = it },
                        label = { Text("Alternate / Equivalent Part") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it.filter(Char::isDigit) },
                            label = { Text("Initial Stock Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = keywords,
                            onValueChange = { keywords = it },
                            label = { Text("Search Keywords") },
                            placeholder = { Text("e.g. inverter ups 60v") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MartConstants.QUALITY_TAGS.forEach { q ->
                            val sel = quality == q
                            Surface(
                                onClick = { quality = q },
                                shape = RoundedCornerShape(50),
                                color = if (sel) SoftMintSurface else SoftLightGray,
                                border = if (sel) BorderStroke(1.dp, BykeaGreen) else null,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    q.substringAfter("Brand "),
                                    style = MaterialTheme.typography.labelSmall.copy(color = if (sel) DeepEmerald else DarkCharcoal),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    val bannerMsg = alertMsg
                    if (!bannerMsg.isNullOrBlank()) {
                        Surface(
                            color = if (alertError) StatusDangerBg else SoftMintSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                bannerMsg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (alertError) StatusDanger else DeepEmerald
                                ),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSubmit(
                                partNumber, title, category, packageType, specs, equiv, quality,
                                price.toIntOrNull() ?: 100, qty.toIntOrNull() ?: 50, keywords
                            ) { ok, msg ->
                                alertError = !ok
                                alertMsg = msg
                                if (ok) {
                                    partNumber = ""; title = ""; specs = ""; equiv = ""
                                    price = ""; qty = "50"; keywords = ""
                                }
                            }
                        },
                        enabled = liveDuplicate == null && partNumber.isNotBlank() && price.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Submit for Owner Approval")
                    }
                }
            }
        }
    }
}
