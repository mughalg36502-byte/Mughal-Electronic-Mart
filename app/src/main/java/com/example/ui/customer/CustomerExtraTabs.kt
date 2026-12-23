package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.CartEntry
import com.example.ui.components.ComponentThumbnail
import com.example.ui.components.ParchaAttachmentPreview
import com.example.ui.components.StatusBadge
import com.example.ui.components.studioPhotoForCategoryName
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun extraCategoryIcon(cat: String): ImageVector = when {
    cat.contains("SMPS") -> Icons.Rounded.Memory
    cat.contains("MOSFET") -> Icons.Rounded.Bolt
    cat.contains("MPPT") -> Icons.Rounded.WbSunny
    cat.contains("UPS") -> Icons.Rounded.Power
    cat.contains("Battery") -> Icons.Rounded.BatteryChargingFull
    cat.contains("Resistor") -> Icons.Rounded.LinearScale
    cat.contains("Capacitor") -> Icons.Rounded.FilterHdr
    cat.contains("Diode") -> Icons.Rounded.SwapHoriz
    cat.contains("Transistor") -> Icons.Rounded.GraphicEq
    cat.contains("Chopper") -> Icons.Rounded.AllInclusive
    cat.contains("Relay") -> Icons.Rounded.ToggleOn
    else -> Icons.Rounded.Build
}

@Composable
fun CategoriesTabScreen(
    components: List<ComponentEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenQuickAdd: () -> Unit
) {
    val countsByCat = remember(components) {
        components.groupingBy { it.category }.eachCount()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SoftLightGray),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("All Categories", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${MartConstants.CATEGORIES.size} families • ${components.size} live parts",
                        style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                    )
                }
                FilledTonalButton(
                    onClick = onOpenQuickAdd,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SoftMintSurface,
                        contentColor = DeepEmerald
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }

        items(MartConstants.CATEGORIES.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { cat ->
                    val count = countsByCat[cat] ?: 0
                    val catPhoto = remember(cat) { studioPhotoForCategoryName(cat) }
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(18.dp),
                        color = CrispWhite,
                        shadowElevation = 1.5.dp,
                        border = BorderStroke(1.dp, CardBorderGray),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SoftLightGray)
                            ) {
                                Image(
                                    painter = painterResource(id = catPhoto),
                                    contentDescription = cat,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    StatusBadge("$count parts", CrispWhite.copy(alpha = 0.94f), DeepEmerald)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                cat,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = DarkCharcoal,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.heightIn(min = 34.dp)
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CartTabScreen(
    cartEntries: List<CartEntry>,
    subtotalPkr: Int,
    rules: BusinessRulesEntity,
    onQtyChange: (Long, Int) -> Unit,
    onClearCart: () -> Unit,
    onOpenCheckout: () -> Unit,
    onBrowseHome: () -> Unit
) {
    if (cartEntries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SoftLightGray)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = SoftMintSurface, modifier = Modifier.size(80.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(38.dp))
                    }
                }
                Text("Your Cart is Empty", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Search from 11,462+ genuine components or paste your WhatsApp parts list on Home.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MutedGray),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onBrowseHome,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Start Shopping")
                }
            }
        }
        return
    }

    val coinsEarned = ((subtotalPkr / 100) * rules.mughalCoinsPer100Pkr).coerceAtLeast(1)
    val meetsMin = subtotalPkr >= rules.minOrderPkr

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SoftLightGray),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Cart (${cartEntries.sumOf { it.quantity }} pcs)", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClearCart, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Clear All", color = StatusDanger)
                }
            }
        }

        items(cartEntries, key = { it.component.id }) { entry ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CrispWhite,
                border = BorderStroke(1.dp, CardBorderGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ComponentThumbnail(component = entry.component, size = 56.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.component.partNumber,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "${entry.component.packageType} • ${formatPkr(entry.component.pricePkr)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                        )
                        Text(
                            formatPkr(entry.lineTotalPkr),
                            style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onQtyChange(entry.component.id, entry.quantity - 1) }) {
                            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Decrease", tint = MutedGray)
                        }
                        Text("${entry.quantity}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = BrandMono))
                        IconButton(onClick = { onQtyChange(entry.component.id, entry.quantity + 1) }) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Increase", tint = BykeaGreen)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SoftMintSurface,
                border = BorderStroke(1.dp, SoftMintBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Items Subtotal", style = MaterialTheme.typography.bodyMedium)
                        Text(formatPkr(subtotalPkr), style = MaterialTheme.typography.titleMedium.copy(fontFamily = BrandMono, color = DeepEmerald))
                    }
                    if (!meetsMin) {
                        LinearProgressIndicator(
                            progress = { (subtotalPkr.toFloat() / rules.minOrderPkr.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = StatusWarning,
                            trackColor = CrispWhite,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        Text(
                            "Add ${formatPkr(rules.minOrderPkr - subtotalPkr)} more to reach min order ${formatPkr(rules.minOrderPkr)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = StatusWarning)
                        )
                    } else {
                        Text(
                            "Eligible for checkout • Earn +$coinsEarned Mughal Coins!",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                        )
                    }
                    Button(
                        onClick = onOpenCheckout,
                        enabled = meetsMin,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("cart_tab_checkout_button")
                    ) {
                        Text("Proceed to Checkout", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrdersTabScreen(
    orders: List<CustomerOrderEntity>,
    onOpenParcha: () -> Unit
) {
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SoftLightGray),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Orders", style = MaterialTheme.typography.headlineSmall)
                    Text("${orders.size} order(s) tracked", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                }
                Button(
                    onClick = onOpenParcha,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Parcha")
                }
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MutedGray, modifier = Modifier.size(40.dp))
                        Text("No Orders Yet", style = MaterialTheme.typography.titleMedium)
                        Text("Placed orders and Parcha photo bills will show live status here.", style = MaterialTheme.typography.bodySmall.copy(color = MutedGray), textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(orders, key = { it.orderCode }) { order ->
                val dispatch = DispatchStatus.fromRaw(order.dispatchStatus)
                val (bg, fg) = when (dispatch) {
                    DispatchStatus.DELIVERED -> SoftMintSurface to DeepEmerald
                    DispatchStatus.CLAIMED_BY_PARTNER,
                    DispatchStatus.CLAIMED_BY_MART,
                    DispatchStatus.PACKED,
                    DispatchStatus.OUT_FOR_DELIVERY -> StatusInfoBg to StatusInfo
                    DispatchStatus.BROADCAST_OPEN -> StatusWarningBg to StatusWarning
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CrispWhite,
                    border = BorderStroke(1.dp, CardBorderGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(order.orderCode, style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                            StatusBadge(dispatch.label, bg, fg)
                        }
                        Text(
                            "${order.city} • ${order.itemCount} pcs • ${dateFmt.format(Date(order.createdAtMillis))}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                        )
                        // Live 5-step delivery progress bar
                        val steps = listOf("Broadcast", "Accepted", "Packed", "On Way", "Delivered")
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { (dispatch.stepIndex + 1) / 5f },
                                color = if (dispatch == DispatchStatus.DELIVERED) DeepEmerald else BykeaGreen,
                                trackColor = SoftLightGray,
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                steps.forEachIndexed { idx, label ->
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (idx <= dispatch.stepIndex) DeepEmerald else MutedGray,
                                            fontWeight = if (idx == dispatch.stepIndex) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                formatPkr(order.totalPkr),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = BrandMono, color = DeepEmerald)
                            )
                            Text(
                                "+${order.mughalCoinsEarned} Coins",
                                style = MaterialTheme.typography.labelSmall.copy(color = CoinsGold)
                            )
                        }
                        if (order.isParchaOrder) {
                            ParchaAttachmentPreview(photoUri = order.parchaPhotoUri, rawText = order.parchaRawText)
                        }
                        val handler = order.acceptedByPartnerName ?: order.martDispatchedBy
                        if (!handler.isNullOrBlank()) {
                            Text(
                                "Fulfilled by: $handler",
                                style = MaterialTheme.typography.labelSmall.copy(color = StatusInfo)
                            )
                        }
                        if (order.deliveryNote.isNotBlank()) {
                            Text(
                                "Delivery Note: ${order.deliveryNote}",
                                style = MaterialTheme.typography.labelSmall.copy(color = DarkCharcoal)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                WhatsAppHelper.openWhatsApp(
                                    context,
                                    order.customerPhone,
                                    WhatsAppHelper.buildCustomerBillMessage(order)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, WhatsAppGreen),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Bill on WhatsApp", color = WhatsAppGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountTabScreen(
    userEmail: String,
    userName: String,
    cloudSyncedCount: Int,
    isCloudSyncing: Boolean,
    mughalCoins: Int,
    isOwnerUnlocked: Boolean,
    isPartnerUnlocked: Boolean,
    isStaffUnlocked: Boolean,
    onOpenQuickAdd: () -> Unit,
    onSubmitMissingPart: (String) -> Unit,
    onSyncNow: () -> Unit,
    onOpenPortal: (UserRole) -> Unit,
    onLockAllPortals: () -> Unit,
    onSignOutGoogle: () -> Unit,
    isSignedIn: Boolean = true,
    onSignInGoogle: () -> Unit = {}
) {
    var showMissingDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SoftLightGray),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CrispWhite,
                border = BorderStroke(1.dp, CardBorderGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = SoftMintSurface, modifier = Modifier.size(52.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userName.ifBlank { "Mughal Mart Member" }, style = MaterialTheme.typography.titleMedium)
                            Text(userEmail.ifBlank { "Google Account" }, style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                        }
                        StatusBadge(
                            when {
                                !isSignedIn -> "PREVIEW"
                                isCloudSyncing -> "Syncing..."
                                else -> "ONLINE"
                            },
                            if (isSignedIn) SoftMintSurface else StatusWarningBg,
                            if (isSignedIn) DeepEmerald else StatusWarning
                        )
                    }
                    HorizontalDivider(color = CardBorderGray)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Toll, contentDescription = null, tint = CoinsGold, modifier = Modifier.size(20.dp))
                            Text("$mughalCoins Mughal Coins", style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                        }
                        Text(
                            "$cloudSyncedCount cloud items",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSyncNow,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BykeaGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Now", color = DeepEmerald)
                        }
                        if (isSignedIn) {
                            OutlinedButton(
                                onClick = onSignOutGoogle,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, StatusDanger),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sign Out", color = StatusDanger)
                            }
                        } else {
                            Button(
                                onClick = onSignInGoogle,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sign In", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Super Easy Add Item + Request Missing Part
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = onOpenQuickAdd,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("account_quick_add_button")
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add New Component (Easy)", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { showMissingDialog = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, DeepEmerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AddAlert, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Request Missing Part", color = DeepEmerald)
                    }
                }
            }
        }

        // High Security Locked Portals
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Protected Staff & Admin Portals", style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "Protected by salted PBKDF2 hashing, 5-try brute-force lockout, and 15-min auto-lock.",
                        style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                    )
                    PortalShortcutRow("Partner Captain Hub", Icons.Rounded.DeliveryDining, isPartnerUnlocked) {
                        onOpenPortal(UserRole.PARTNER)
                    }
                    PortalShortcutRow("Staff Panel (No Delete)", Icons.Rounded.Badge, isStaffUnlocked) {
                        onOpenPortal(UserRole.STAFF)
                    }
                    PortalShortcutRow("Owner Control Room", Icons.Rounded.AdminPanelSettings, isOwnerUnlocked) {
                        onOpenPortal(UserRole.OWNER)
                    }
                    if (isOwnerUnlocked || isPartnerUnlocked || isStaffUnlocked) {
                        TextButton(
                            onClick = onLockAllPortals,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lock All Open Portals Now", color = StatusDanger)
                        }
                    }
                }
            }
        }
    }

    if (showMissingDialog) {
        var partQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMissingDialog = false },
            title = { Text("Request Missing Part") },
            text = {
                OutlinedTextField(
                    value = partQuery,
                    onValueChange = { partQuery = it.take(120) },
                    label = { Text("Part Number / Spec") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitMissingPart(partQuery)
                        showMissingDialog = false
                    },
                    enabled = partQuery.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showMissingDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PortalShortcutRow(
    title: String,
    icon: ImageVector,
    unlocked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SoftLightGray,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            StatusBadge(
                if (unlocked) "OPEN" else "LOCKED",
                if (unlocked) SoftMintSurface else StatusWarningBg,
                if (unlocked) DeepEmerald else StatusWarning
            )
        }
    }
}
