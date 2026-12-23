package com.example.ui.owner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.components.ComponentThumbnail
import com.example.ui.components.PackingSlipDialog
import com.example.ui.components.ParchaAttachmentPreview
import com.example.ui.components.QualityBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun OwnerControlRoomScreen(
    components: List<ComponentEntity>,
    pendingComponents: List<ComponentEntity>,
    orders: List<CustomerOrderEntity>,
    restocks: List<RestockOrderEntity>,
    partners: List<PartnerEntity>,
    staffList: List<StaffEntity>,
    missingRequests: List<MissingPartRequestEntity>,
    rules: BusinessRulesEntity,
    onDispatchByMart: (String, String) -> Unit,
    onAcceptByMainMart: (String) -> Unit = { code -> onDispatchByMart(code, "Main Mughal Mart") },
    onUpdateMartStatus: (String, DispatchStatus, String) -> Unit = { _, _, _ -> },
    onMarkDelivered: (String) -> Unit,
    onUpdateRestock: (RestockOrderEntity, RestockStatus, String, String) -> Unit,
    onUpdatePrice: (Long, Int) -> Unit,
    onToggleStock: (ComponentEntity) -> Unit,
    onUpdatePhoto: (ComponentEntity, String) -> Unit = { _, _ -> },
    onDeleteComponent: (ComponentEntity) -> Unit,
    onApproveComponent: (Long) -> Unit,
    onRejectComponent: (Long) -> Unit,
    onBulkCategoryPercent: (String, Double) -> Unit,
    onAddComponentOwner: (String, String, String, String, String, String, String, Int, Int, String, (Boolean, String) -> Unit) -> Unit,
    onImportCatalogFromUri: (Uri) -> Unit,
    onExportCatalogCsvToUri: (Uri) -> Unit,
    onExportMasterJsonToUri: (Uri) -> Unit,
    catalogIndex: FastCatalogIndex?,
    onSaveStaff: (StaffEntity) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onSavePartner: (PartnerEntity) -> Unit,
    onDeletePartner: (String) -> Unit,
    onSaveRules: (BusinessRulesEntity) -> Unit,
    onResolveMissing: (Long) -> Unit,
    onExportBackupToUri: (Uri) -> Unit,
    onRestoreBackupFromUri: (Uri) -> Unit
) {
    val tabLabels = listOf(
        "Dashboard",
        "Orders",
        "Restocks",
        "Catalog",
        "Staff",
        "Partners",
        "Rules"
    )
    EnsureNotificationPermissionEffect()
    var selectedTab by remember { mutableStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SoftLightGray)) {
        // Horizontal scrollable Bykea pill tabs for 7 sections
        Surface(color = CrispWhite, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    val sel = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(50),
                        color = if (sel) BykeaGreen else SoftLightGray,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("owner_tab_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (sel) CrispWhite else DarkCharcoal
                                )
                            )
                            if (idx == 3 && pendingComponents.isNotEmpty()) {
                                Spacer(Modifier.width(4.dp))
                                StatusBadge("${pendingComponents.size}", StatusWarningBg, StatusWarning)
                            }
                            if (idx == 1 && orders.any { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.BROADCAST_OPEN }) {
                                Spacer(Modifier.width(4.dp))
                                StatusBadge(
                                    "${orders.count { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.BROADCAST_OPEN }}",
                                    StatusDangerBg,
                                    StatusDanger
                                )
                            }
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> OwnerDashboardTab(orders, restocks, components, pendingComponents, missingRequests, onResolveMissing)
            1 -> OwnerOrdersTab(
                orders = orders,
                nowMillis = nowMillis,
                fallbackTimeoutMinutes = rules.fallbackTimeoutMinutes,
                onAcceptByMainMart = onAcceptByMainMart,
                onUpdateMartStatus = onUpdateMartStatus,
                onMarkDelivered = onMarkDelivered
            )
            2 -> OwnerRestocksTab(restocks, onUpdateRestock)
            3 -> OwnerCatalogTab(
                components = components,
                pendingComponents = pendingComponents,
                onUpdatePrice = onUpdatePrice,
                onToggleStock = onToggleStock,
                onUpdatePhoto = onUpdatePhoto,
                onDeleteComponent = onDeleteComponent,
                onApprove = onApproveComponent,
                onReject = onRejectComponent,
                onBulkPercent = onBulkCategoryPercent,
                onAddComponentOwner = onAddComponentOwner,
                onImportCatalogFromUri = onImportCatalogFromUri,
                onExportCsvToUri = onExportCatalogCsvToUri,
                onExportMasterJsonToUri = onExportMasterJsonToUri,
                catalogIndex = catalogIndex
            )
            4 -> OwnerStaffManagerTab(staffList, onSaveStaff, onDeleteStaff)
            5 -> OwnerPartnersManagerTab(partners, onSavePartner, onDeletePartner)
            6 -> OwnerRulesAndBackupTab(rules, onSaveRules, onExportBackupToUri, onRestoreBackupFromUri)
        }
    }
}

@Composable
private fun OwnerDashboardTab(
    orders: List<CustomerOrderEntity>,
    restocks: List<RestockOrderEntity>,
    components: List<ComponentEntity>,
    pendingComponents: List<ComponentEntity>,
    missingRequests: List<MissingPartRequestEntity>,
    onResolveMissing: (Long) -> Unit
) {
    val startOfTodayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val revenue = remember(orders, startOfTodayMillis) {
        orders.filter { it.createdAtMillis >= startOfTodayMillis }.sumOf { it.totalPkr }
    }
    val unclaimed = orders.count { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.BROADCAST_OPEN }
    val partnerAccepted = orders.count {
        val d = DispatchStatus.fromRaw(it.dispatchStatus)
        d == DispatchStatus.CLAIMED_BY_PARTNER || d == DispatchStatus.CLAIMED_BY_MART || d == DispatchStatus.PACKED || d == DispatchStatus.OUT_FOR_DELIVERY
    }
    val pendingRestocks = restocks.count { it.status == RestockStatus.PENDING.name }
    val cityDemand = orders.groupingBy { it.city }.eachCount().entries.sortedByDescending { it.value }
    val topParts = components.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }.sortedByDescending { it.soldCount }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Today's Revenue", formatPkr(revenue), DeepEmerald, SoftMintSurface, Modifier.weight(1f))
                KpiCard("Unclaimed Alert", "$unclaimed Order(s)", StatusDanger, StatusDangerBg, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Partner Accepted", "$partnerAccepted Live", StatusInfo, StatusInfoBg, Modifier.weight(1f))
                KpiCard("Pending Restocks", "$pendingRestocks Req", StatusWarning, StatusWarningBg, Modifier.weight(1f))
            }
        }
        if (pendingComponents.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = StatusWarningBg, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Approval, contentDescription = null, tint = StatusWarning)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${pendingComponents.size} new partner item(s) awaiting Owner Approval in Catalog tab.",
                            style = MaterialTheme.typography.bodySmall.copy(color = DarkCharcoal, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("City Demand Breakdown", style = MaterialTheme.typography.titleMedium)
                    val maxCount = (cityDemand.maxOfOrNull { it.value } ?: 1).toFloat()
                    cityDemand.forEach { (city, count) ->
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(city, style = MaterialTheme.typography.bodySmall)
                                Text("$count order(s)", style = MaterialTheme.typography.labelSmall.copy(fontFamily = BrandMono, color = DeepEmerald))
                            }
                            LinearProgressIndicator(
                                progress = { count / maxCount },
                                color = BykeaGreen,
                                trackColor = SoftLightGray,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Top Selling Parts", style = MaterialTheme.typography.titleMedium)
                    topParts.forEach { c ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${c.partNumber} (${c.packageType})", style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono))
                            Text("${c.soldCount} sold", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald, fontFamily = BrandMono))
                        }
                    }
                }
            }
        }
        if (missingRequests.any { !it.resolved }) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Missing Part Requests", style = MaterialTheme.typography.titleMedium)
                        missingRequests.filter { !it.resolved }.forEach { req ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.queryText, style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                    Text("${req.requestedByRole} • ${req.city}", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                                }
                                TextButton(onClick = { onResolveMissing(req.id) }) {
                                    Text("Resolve", color = BykeaGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(color = fg))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(color = fg, fontFamily = BrandMono, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun OwnerOrdersTab(
    orders: List<CustomerOrderEntity>,
    nowMillis: Long,
    fallbackTimeoutMinutes: Int,
    onAcceptByMainMart: (String) -> Unit,
    onUpdateMartStatus: (String, DispatchStatus, String) -> Unit,
    onMarkDelivered: (String) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var slipOrder by remember { mutableStateOf<CustomerOrderEntity?>(null) }
    var statusDialogTarget by remember { mutableStateOf<Pair<CustomerOrderEntity, DispatchStatus>?>(null) }

    val openBroadcastOrders = remember(orders) {
        orders.filter { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.BROADCAST_OPEN }
            .sortedBy { it.createdAtMillis }
    }

    val filtered = remember(orders, filter) {
        when (filter) {
            "OPEN" -> orders.filter { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.BROADCAST_OPEN }
            "PARTNER" -> orders.filter {
                DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.CLAIMED_BY_PARTNER ||
                    (!it.acceptedByPartnerName.isNullOrBlank() && DispatchStatus.fromRaw(it.dispatchStatus) != DispatchStatus.DELIVERED)
            }
            "MART" -> orders.filter {
                DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.CLAIMED_BY_MART ||
                    it.martDispatchedBy != null
            }
            "PARCHA" -> orders.filter { it.isParchaOrder }
            "DELIVERED" -> orders.filter { DispatchStatus.fromRaw(it.dispatchStatus) == DispatchStatus.DELIVERED || it.status == OrderStatus.DELIVERED.name }
            else -> orders
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Dedicated Unclaimed / Main Mughal Mart Fallback Section
        if (openBroadcastOrders.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, StatusWarning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Unclaimed / Mart Fallback Orders",
                                style = MaterialTheme.typography.titleSmall.copy(color = DarkCharcoal, fontWeight = FontWeight.Bold)
                            )
                            StatusBadge("Timeout ${fallbackTimeoutMinutes}m", StatusDangerBg, StatusDanger)
                        }
                        Text(
                            "Claim any open order atomically for Main Mughal Mart to lock it from partners.",
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                        )
                        openBroadcastOrders.forEach { o ->
                            val elapsedMins = ((nowMillis - o.createdAtMillis).coerceAtLeast(0L)) / 60_000L
                            val isOverdue = elapsedMins >= fallbackTimeoutMinutes
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CrispWhite,
                                border = if (isOverdue) BorderStroke(1.dp, StatusDanger) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${o.orderCode} • ${o.city}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                        StatusBadge(
                                            formatElapsedMinutes(o.createdAtMillis, nowMillis) + if (isOverdue) " OVERDUE" else "",
                                            if (isOverdue) StatusDangerBg else StatusInfoBg,
                                            if (isOverdue) StatusDanger else StatusInfo
                                        )
                                    }
                                    Text("${o.customerName} • ${o.area} • ${formatPkr(o.totalPkr)}", style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { onAcceptByMainMart(o.orderCode) },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isOverdue) StatusDanger else BykeaGreen
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("accept_mart_fallback_${o.orderCode}")
                                    ) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Accept by Mughal Mart", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "OPEN", "PARTNER", "MART", "PARCHA", "DELIVERED").forEach { f ->
                    Surface(
                        onClick = { filter = f },
                        shape = RoundedCornerShape(50),
                        color = if (filter == f) DeepEmerald else CrispWhite,
                        border = BorderStroke(1.dp, CardBorderGray),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(f, style = MaterialTheme.typography.labelSmall.copy(color = if (filter == f) CrispWhite else DarkCharcoal), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }
        items(filtered, key = { it.orderCode }) { o ->
            val dispatch = DispatchStatus.fromRaw(o.dispatchStatus)
            val isMartOwned = o.martDispatchedBy != null && o.acceptedByPartnerId == null
            val martNextStep = if (isMartOwned) {
                when (dispatch) {
                    DispatchStatus.CLAIMED_BY_MART -> DispatchStatus.PACKED
                    DispatchStatus.PACKED -> DispatchStatus.OUT_FOR_DELIVERY
                    DispatchStatus.OUT_FOR_DELIVERY -> DispatchStatus.DELIVERED
                    else -> null
                }
            } else null

            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${o.orderCode} • ${o.city}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                        StatusBadge(
                            dispatch.label,
                            when (dispatch) {
                                DispatchStatus.BROADCAST_OPEN -> StatusWarningBg
                                DispatchStatus.DELIVERED -> SoftMintSurface
                                else -> StatusInfoBg
                            },
                            when (dispatch) {
                                DispatchStatus.BROADCAST_OPEN -> StatusWarning
                                DispatchStatus.DELIVERED -> DeepEmerald
                                else -> StatusInfo
                            }
                        )
                    }
                    Text("${o.customerName} (${o.customerPhone}) • ${o.area}", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${o.paymentMethod} • ${formatPkr(o.totalPkr)}", style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald, fontFamily = BrandMono))
                        Text("Comm: ${o.commissionPercentSnapshot}%", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono))
                    }
                    if (o.isParchaOrder) {
                        ParchaAttachmentPreview(
                            photoUri = o.parchaPhotoUri,
                            rawText = o.parchaRawText
                        )
                    }
                    if (o.acceptedByPartnerName != null && dispatch != DispatchStatus.DELIVERED) {
                        Text(
                            "Partner: ${o.acceptedByPartnerName} • SLA: ${formatSlaCountdown(o.slaDeadlineMillis, nowMillis)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = StatusInfo, fontFamily = BrandMono)
                        )
                    } else if (o.martDispatchedBy != null && dispatch != DispatchStatus.DELIVERED) {
                        Text(
                            "Handler: ${o.martDispatchedBy} • ${formatElapsedMinutes(o.createdAtMillis, nowMillis)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                        )
                    }
                    if (o.deliveryNote.isNotBlank()) {
                        Text("Note: ${o.deliveryNote}", style = MaterialTheme.typography.labelSmall.copy(color = DarkCharcoal))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { slipOrder = o },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BykeaGreen),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Slip", color = DeepEmerald, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        if (dispatch == DispatchStatus.BROADCAST_OPEN) {
                            Button(
                                onClick = { onAcceptByMainMart(o.orderCode) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Accept by Mughal Mart", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        } else if (martNextStep != null) {
                            Button(
                                onClick = { statusDialogTarget = o to martNextStep },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    when (martNextStep) {
                                        DispatchStatus.PACKED -> "Mark Packed"
                                        DispatchStatus.OUT_FOR_DELIVERY -> "Out for Delivery"
                                        DispatchStatus.DELIVERED -> "Mark Delivered"
                                        else -> martNextStep.label
                                    },
                                    maxLines = 1
                                )
                            }
                        } else if (dispatch != DispatchStatus.DELIVERED) {
                            Button(
                                onClick = { onMarkDelivered(o.orderCode) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Mark Delivered")
                            }
                        }
                    }
                }
            }
        }
    }

    slipOrder?.let { order ->
        PackingSlipDialog(
            order = order,
            partnerName = order.acceptedByPartnerName ?: order.martDispatchedBy ?: "Main Mughal Mart",
            onDismiss = { slipOrder = null }
        )
    }

    statusDialogTarget?.let { (order, nextStatus) ->
        var noteText by remember(order.orderCode, nextStatus) { mutableStateOf(order.deliveryNote) }
        AlertDialog(
            onDismissRequest = { statusDialogTarget = null },
            title = { Text("Main Mart: ${nextStatus.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${order.orderCode} • ${order.customerName}", style = MaterialTheme.typography.bodySmall.copy(color = MutedGray))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(200) },
                        label = { Text("Optional rider / courier note") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMartStatus(order.orderCode, nextStatus, noteText.trim())
                        statusDialogTarget = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { statusDialogTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OwnerRestocksTab(
    restocks: List<RestockOrderEntity>,
    onUpdateRestock: (RestockOrderEntity, RestockStatus, String, String) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(restocks, key = { it.restockCode }) { r ->
            var courier by remember(r.courierName) { mutableStateOf(r.courierName) }
            var biltee by remember(r.bilteeTracking) { mutableStateOf(r.bilteeTracking) }
            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.restockCode} • ${r.partnerShopName}", style = MaterialTheme.typography.titleSmall)
                        StatusBadge(
                            r.status,
                            when (r.status) {
                                RestockStatus.COMPLETED.name -> SoftMintSurface
                                RestockStatus.DISPATCHED.name -> StatusInfoBg
                                else -> StatusWarningBg
                            },
                            when (r.status) {
                                RestockStatus.COMPLETED.name -> DeepEmerald
                                RestockStatus.DISPATCHED.name -> StatusInfo
                                else -> StatusWarning
                            }
                        )
                    }
                    Text("${r.partnerCity} • Wholesale Total: ${formatPkr(r.totalPkr)} (-${r.discountPercent}%)", style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono, color = DeepEmerald))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = courier, onValueChange = { courier = it }, label = { Text("Courier / Adda") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = biltee, onValueChange = { biltee = it }, label = { Text("Biltee #") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateRestock(r, RestockStatus.INVOICED, courier, biltee) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, StatusInfo),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Approve / Invoice", color = StatusInfo, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = { onUpdateRestock(r, RestockStatus.DISPATCHED, courier, biltee) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Dispatch", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateRestock(r, RestockStatus.COMPLETED, courier, biltee) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Complete", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                WhatsAppHelper.openWhatsApp(context, r.partnerPhone, WhatsAppHelper.buildRestockDispatchMessage(r.copy(courierName = courier, bilteeTracking = biltee)))
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("WhatsApp", color = CrispWhite, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerCatalogTab(
    components: List<ComponentEntity>,
    pendingComponents: List<ComponentEntity>,
    onUpdatePrice: (Long, Int) -> Unit,
    onToggleStock: (ComponentEntity) -> Unit,
    onUpdatePhoto: (ComponentEntity, String) -> Unit,
    onDeleteComponent: (ComponentEntity) -> Unit,
    onApprove: (Long) -> Unit,
    onReject: (Long) -> Unit,
    onBulkPercent: (String, Double) -> Unit,
    onAddComponentOwner: (String, String, String, String, String, String, String, Int, Int, String, (Boolean, String) -> Unit) -> Unit,
    onImportCatalogFromUri: (Uri) -> Unit,
    onExportCsvToUri: (Uri) -> Unit,
    onExportMasterJsonToUri: (Uri) -> Unit,
    catalogIndex: FastCatalogIndex?
) {
    var search by remember { mutableStateOf("") }
    var bulkCategory by remember { mutableStateOf(MartConstants.CATEGORIES.first()) }
    var bulkPct by remember { mutableStateOf("5") }
    var showAddDialog by remember { mutableStateOf(false) }
    var photoTargetComponent by remember { mutableStateOf<ComponentEntity?>(null) }

    val componentPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTargetComponent
        if (uri != null && target != null) {
            onUpdatePhoto(target, uri.toString())
        }
        photoTargetComponent = null
    }

    val exportMasterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportMasterJsonToUri(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsvToUri(uri)
    }

    val importCatalogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCatalogFromUri(uri)
    }

    val approved = remember(search, catalogIndex, components.size) {
        if (catalogIndex != null) {
            catalogIndex.search(search, limit = 60).map { it.component }
        } else {
            SmartSearchEngine.search(search, components.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }, limit = 60).map { it.component }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pending Partner Items Approval Queue
        if (pendingComponents.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = StatusWarningBg, border = BorderStroke(1.dp, StatusWarning), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pending Partner Items (${pendingComponents.size})", style = MaterialTheme.typography.titleMedium)
                        pendingComponents.forEach { p ->
                            Surface(shape = RoundedCornerShape(12.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${p.partNumber} • ${p.title} • ${formatPkr(p.pricePkr)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                    Text("By: ${p.submittedBy} • ${p.packageType} • ${p.specs}", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApprove(p.id) },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { onReject(p.id) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, StatusDanger),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("Reject", color = StatusDanger) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bulk Rate Engine & Import/Export
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Category-Wise % Bulk Price Updater", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MartConstants.CATEGORIES.forEach { cat ->
                            Surface(
                                onClick = { bulkCategory = cat },
                                shape = RoundedCornerShape(50),
                                color = if (bulkCategory == cat) BykeaGreen else SoftLightGray,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(cat.substringBefore(" ("), style = MaterialTheme.typography.labelSmall.copy(color = if (bulkCategory == cat) CrispWhite else DarkCharcoal), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = bulkPct,
                            onValueChange = { bulkPct = it },
                            label = { Text("% Change (+/-)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onBulkPercent(bulkCategory, bulkPct.toDoubleOrNull() ?: 0.0) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Apply %") }
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_add_component_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add New Component")
                    }
                    Button(
                        onClick = { exportMasterLauncher.launch("mughal_master_catalog_${components.size}.json") },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_master_json_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Export ${components.size} Master JSON",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                importCatalogLauncher.launch(
                                    arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("import_catalog_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import File", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("mughal_catalog_${components.size}.csv") },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_file_button")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export CSV File", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ${components.size} indexed items (top 60 shown)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(approved, key = { it.id }) { c ->
            var priceDraft by remember(c.pricePkr) { mutableStateOf(c.pricePkr.toString()) }
            Surface(shape = RoundedCornerShape(16.dp), color = CrispWhite, border = BorderStroke(1.dp, CardBorderGray), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        ComponentThumbnail(component = c, size = 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(c.partNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                                QualityBadge(c.qualityTag)
                            }
                            Text(c.title, style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                        }
                        IconButton(onClick = {
                            photoTargetComponent = c
                            componentPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Upload real photo", tint = BykeaGreen)
                        }
                        IconButton(onClick = { onDeleteComponent(c) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete (Owner only)", tint = StatusDanger)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceDraft,
                            onValueChange = { priceDraft = it.filter(Char::isDigit) },
                            label = { Text("PKR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        Button(
                            onClick = { onUpdatePrice(c.id, priceDraft.toIntOrNull() ?: c.pricePkr) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Save", style = MaterialTheme.typography.labelSmall) }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            onClick = { onToggleStock(c) },
                            shape = RoundedCornerShape(50),
                            color = if (c.inStock) SoftMintSurface else StatusDangerBg,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                if (c.inStock) "In Stock" else "Out",
                                style = MaterialTheme.typography.labelSmall.copy(color = if (c.inStock) DeepEmerald else StatusDanger),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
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
        var errMsg by remember { mutableStateOf<String?>(null) }

        val liveDup = remember(partNumber, components) {
            val key = SecurityHelper.normalizePartKey(partNumber)
            if (key.length >= 3) {
                components.firstOrNull {
                    it.normalizedKey == key || SecurityHelper.normalizePartKey(it.partNumber) == key
                }
            } else null
        }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Add New Component", style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { showAddDialog = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = partNumber,
                            onValueChange = { partNumber = it; errMsg = null },
                            label = { Text("Part Number *") },
                            isError = liveDup != null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (liveDup != null) {
                            Text(
                                "Duplicate: ${liveDup.partNumber} already exists (${liveDup.approvalStatus})",
                                style = MaterialTheme.typography.labelSmall.copy(color = StatusDanger)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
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
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = packageType, onValueChange = { packageType = it }, label = { Text("Package") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Price PKR *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = equiv, onValueChange = { equiv = it }, label = { Text("Equivalent") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedTextField(value = specs, onValueChange = { specs = it }, label = { Text("Specs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Search Keywords") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MartConstants.QUALITY_TAGS.forEach { q ->
                                val sel = quality == q
                                Surface(
                                    onClick = { quality = q },
                                    shape = RoundedCornerShape(50),
                                    color = if (sel) SoftMintSurface else SoftLightGray,
                                    border = if (sel) BorderStroke(1.dp, BykeaGreen) else null,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(q, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) DeepEmerald else DarkCharcoal), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                    item {
                        errMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall.copy(color = StatusDanger)) }
                        Button(
                            onClick = {
                                onAddComponentOwner(
                                    partNumber, title, category, packageType, specs, equiv, quality,
                                    price.toIntOrNull() ?: 100, qty.toIntOrNull() ?: 50, keywords
                                ) { ok, msg ->
                                    if (ok) showAddDialog = false else errMsg = msg
                                }
                            },
                            enabled = liveDup == null && partNumber.isNotBlank() && price.isNotBlank(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish to Live Catalog") }
                    }
                }
            }
        }
    }
}
