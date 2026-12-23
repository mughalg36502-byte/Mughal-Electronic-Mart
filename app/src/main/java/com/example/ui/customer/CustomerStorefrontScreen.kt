package com.example.ui.customer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.CartEntry
import com.example.ui.components.ComponentDetailPictureDialog
import com.example.ui.components.ComponentProductImage
import com.example.ui.components.ComponentThumbnail
import com.example.ui.components.QualityBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.studioPhotoForCategoryName
import com.example.ui.theme.*

private fun categoryIcon(cat: String): ImageVector = when {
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
fun CustomerStorefrontScreen(
    searchQuery: String,
    selectedCategory: String?,
    searchResults: List<SearchResult>,
    totalCatalogCount: Int,
    searchLatencyMs: Long,
    cartMap: Map<Long, Int>,
    cartEntries: List<CartEntry>,
    cartSubtotalPkr: Int,
    cartItemCount: Int,
    selectedCity: String,
    rules: BusinessRulesEntity,
    activePartnerCities: Set<String>,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onAddToCart: (ComponentEntity) -> Unit,
    onSetCartQty: (Long, Int) -> Unit,
    onClearCart: () -> Unit,
    onMissingPartSubmit: (String) -> Unit,
    onPasteListImport: (String) -> ParsedListResult,
    onSubmitParchaOrder: (String, String, String, String, String, String, String?, (CustomerOrderEntity) -> Unit) -> Unit,
    onPlaceOrder: (String, String, String, String, String, PaymentMethod, Boolean, (CustomerOrderEntity) -> Unit) -> Unit,
    onCityChange: (String) -> Unit,
    onOpenQuickAdd: () -> Unit = {},
    onOpenCategoriesTab: () -> Unit = {},
    externalOpenCheckout: Boolean = false,
    onExternalCheckoutConsumed: () -> Unit = {}
) {
    var showParchaDialog by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var lastPlacedOrder by remember { mutableStateOf<CustomerOrderEntity?>(null) }
    var previewComponent by remember { mutableStateOf<ComponentEntity?>(null) }
    var isGridView by remember { mutableStateOf(true) }

    LaunchedEffect(externalOpenCheckout) {
        if (externalOpenCheckout) {
            showCheckoutSheet = true
            onExternalCheckoutConsumed()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SoftLightGray)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartItemCount > 0) 98.dp else 24.dp)
        ) {
            // Floating Google-like Instant Smart Search Bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(BykeaGreen, BykeaGreen, SoftLightGray)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CrispWhite,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, CardBorderGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = BykeaGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            TextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                placeholder = {
                                    Text(
                                        "Try: irf z44, 10k quarter, 470 450...",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = MutedGray),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = CrispWhite,
                                    unfocusedContainerColor = CrispWhite,
                                    focusedIndicatorColor = CrispWhite,
                                    unfocusedIndicatorColor = CrispWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_search_input")
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = MutedGray)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Smart Search Try-Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("irf z44", "10k quarter", "470 450", "6 pin smps", "eg8010", "5200").forEach { tip ->
                            Surface(
                                onClick = { onSearchChange(tip) },
                                shape = RoundedCornerShape(50),
                                color = CrispWhite,
                                border = BorderStroke(1.dp, SoftMintBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = DeepEmerald,
                                        fontFamily = BrandMono
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Hero Artwork & Technician Paste List / Parcha Banner (shown when search is empty)
            if (searchQuery.isBlank() && selectedCategory == null) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CrispWhite,
                        border = BorderStroke(1.dp, CardBorderGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_store_banner_1797879358974),
                                contentDescription = "Electronic components banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                DeepEmerald.copy(alpha = 0.94f),
                                                BykeaGreen.copy(alpha = 0.72f),
                                                BykeaGreen.copy(alpha = 0.10f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(16.dp)
                                    .fillMaxWidth(0.76f)
                            ) {
                                Text(
                                    "Original Parts.\nSame-Day Dispatch.",
                                    style = MaterialTheme.typography.headlineSmall.copy(color = CrispWhite)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Min order ${formatPkr(rules.minOrderPkr)} • Earn Mughal Coins on every bill",
                                    style = MaterialTheme.typography.labelSmall.copy(color = CrispWhite.copy(alpha = 0.92f))
                                )
                            }
                        }
                    }
                }

                // Technician Paste List / Parcha Photo Quick Order Banner
                item {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { showParchaDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = BykeaGreen,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("parcha_quick_order_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CrispWhite.copy(alpha = 0.2f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = CrispWhite,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Paste List / Parcha Photo Order",
                                    style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite)
                                )
                                Text(
                                    "Auto-fill cart from WhatsApp text or upload handwritten slip",
                                    style = MaterialTheme.typography.bodySmall.copy(color = CrispWhite.copy(alpha = 0.9f))
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open quick order",
                                tint = CrispWhite
                            )
                        }
                    }
                }

                // Super-Easy Quick Add Item Pill (Anyone can contribute!)
                item {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onOpenQuickAdd,
                            shape = RoundedCornerShape(16.dp),
                            color = CrispWhite,
                            border = BorderStroke(1.dp, SoftMintBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("home_quick_add_item_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add New Item", style = MaterialTheme.typography.labelLarge.copy(color = DeepEmerald))
                            }
                        }
                        Surface(
                            onClick = onOpenCategoriesTab,
                            shape = RoundedCornerShape(16.dp),
                            color = CrispWhite,
                            border = BorderStroke(1.dp, CardBorderGray),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("home_browse_categories_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("All Categories", style = MaterialTheme.typography.labelLarge.copy(color = DarkCharcoal))
                            }
                        }
                    }
                }

                // Bykea-Style Service Category Grid
                item {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shop by Category", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (totalCatalogCount >= 1000) "12 Categories • $totalCatalogCount Parts" else "12 Categories",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MartConstants.CATEGORIES.chunked(3).forEach { rowCats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowCats.forEach { cat ->
                                    val catPhoto = remember(cat) { studioPhotoForCategoryName(cat) }
                                    Surface(
                                        onClick = { onCategoryChange(cat) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = CrispWhite,
                                        shadowElevation = 1.dp,
                                        border = BorderStroke(1.dp, CardBorderGray),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(106.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Top,
                                            modifier = Modifier.padding(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(58.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(SoftLightGray)
                                            ) {
                                                Image(
                                                    painter = painterResource(id = catPhoto),
                                                    contentDescription = cat,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = cat.substringBefore(" ("),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = DarkCharcoal,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Filter Pill, Section Header & Flagship Grid/List View Toggle
            item {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "Instant Matches (${searchResults.size})"
                                selectedCategory != null -> selectedCategory.substringBefore(" (")
                                else -> "Featured Parts"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "Found in ${searchLatencyMs}ms • Tap photo to zoom"
                                selectedCategory != null -> "${searchResults.size} items in category"
                                else -> if (totalCatalogCount > 0) "Showing top picks of $totalCatalogCount parts" else "Loading Catalog..."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selectedCategory != null || searchQuery.isNotBlank()) {
                            TextButton(
                                onClick = { onCategoryChange(null); onSearchChange("") },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Reset", color = BykeaGreen, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Sleek Segmented Grid / List View Switcher
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrispWhite,
                            border = BorderStroke(1.dp, CardBorderGray),
                            shadowElevation = 1.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isGridView) BykeaGreen else CrispWhite)
                                        .clickable { isGridView = true }
                                        .testTag("view_mode_grid")
                                ) {
                                    Icon(
                                        Icons.Rounded.GridView,
                                        contentDescription = "Grid view",
                                        tint = if (isGridView) CrispWhite else MutedGray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (!isGridView) BykeaGreen else CrispWhite)
                                        .clickable { isGridView = false }
                                        .testTag("view_mode_list")
                                ) {
                                    Icon(
                                        Icons.Rounded.ViewList,
                                        contentDescription = "List view",
                                        tint = if (!isGridView) CrispWhite else MutedGray,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Missing Part Request Box if No Match
            if (searchQuery.isNotBlank() && searchResults.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CrispWhite,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = StatusWarning,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "No match for \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Submit this part directly to Main Mart sourcing team and we'll arrange it.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MutedGray),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onMissingPartSubmit(searchQuery)
                                    onSearchChange("")
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("request_missing_part_button")
                            ) {
                                Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request Missing Part")
                            }
                        }
                    }
                }
            }

            // Component Result Cards — Flagship 2-Column Grid OR Compact List View
            if (isGridView) {
                items(
                    items = searchResults.chunked(2),
                    key = { row -> "grid_${row.first().component.id}_${row.last().component.id}" }
                ) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { res ->
                            val qtyInCart = cartMap[res.component.id] ?: 0
                            ComponentGridCard(
                                result = res,
                                qtyInCart = qtyInCart,
                                onAdd = { onAddToCart(res.component) },
                                onQtyChange = { q -> onSetCartQty(res.component.id, q) },
                                onPreview = { previewComponent = res.component },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(searchResults, key = { it.component.id }) { res ->
                    val qtyInCart = cartMap[res.component.id] ?: 0
                    ComponentCatalogCard(
                        result = res,
                        qtyInCart = qtyInCart,
                        onAdd = { onAddToCart(res.component) },
                        onQtyChange = { q -> onSetCartQty(res.component.id, q) },
                        onPreview = { previewComponent = res.component }
                    )
                }
            }
        }

        // Bottom Sticky Cart Action Bar (respects navigationBars inset)
        AnimatedVisibility(
            visible = cartItemCount > 0,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = CrispWhite,
                shadowElevation = 12.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.dp, CardBorderGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$cartItemCount pcs • ${cartEntries.size} line(s)",
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                        )
                        Text(
                            formatPkr(cartSubtotalPkr),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = DeepEmerald,
                                fontFamily = BrandMono
                            )
                        )
                        if (cartSubtotalPkr < rules.minOrderPkr) {
                            Text(
                                "Add ${formatPkr(rules.minOrderPkr - cartSubtotalPkr)} more (Min ${formatPkr(rules.minOrderPkr)})",
                                style = MaterialTheme.typography.labelSmall.copy(color = StatusWarning)
                            )
                        }
                    }

                    Button(
                        onClick = { showCheckoutSheet = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("open_checkout_button")
                    ) {
                        Text("Checkout", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showParchaDialog) {
        ParchaQuickOrderDialog(
            selectedCity = selectedCity,
            onPasteImport = onPasteListImport,
            onSubmitParcha = { name, phone, city, area, addr, text, uri ->
                onSubmitParchaOrder(name, phone, city, area, addr, text, uri) { order ->
                    lastPlacedOrder = order
                    showParchaDialog = false
                }
            },
            onDismiss = { showParchaDialog = false }
        )
    }

    if (showCheckoutSheet) {
        CheckoutBottomSheet(
            cartEntries = cartEntries,
            subtotalPkr = cartSubtotalPkr,
            selectedCity = selectedCity,
            rules = rules,
            activePartnerCities = activePartnerCities,
            onCityChange = onCityChange,
            onQtyChange = onSetCartQty,
            onClearCart = onClearCart,
            onPlaceOrder = { name, phone, city, area, addr, payment, policy ->
                onPlaceOrder(name, phone, city, area, addr, payment, policy) { order ->
                    showCheckoutSheet = false
                    lastPlacedOrder = order
                }
            },
            onDismiss = { showCheckoutSheet = false }
        )
    }

    lastPlacedOrder?.let { placed ->
        OrderSuccessDialog(
            order = placed,
            onDismiss = { lastPlacedOrder = null }
        )
    }

    previewComponent?.let { comp ->
        ComponentDetailPictureDialog(
            component = comp,
            onAdd = { onAddToCart(comp) },
            onDismiss = { previewComponent = null }
        )
    }
}

@Composable
fun ComponentGridCard(
    result: SearchResult,
    qtyInCart: Int,
    onAdd: () -> Unit,
    onQtyChange: (Int) -> Unit,
    onPreview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val c = result.component
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CrispWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(
            width = if (qtyInCart > 0) 1.5.dp else 1.dp,
            color = if (qtyInCart > 0) BykeaGreen else CardBorderGray
        ),
        modifier = modifier.clickable(onClick = onPreview)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            ComponentProductImage(
                component = c,
                showStockBadge = true
            )

            Spacer(Modifier.height(9.dp))

            Text(
                text = c.partNumber,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = BrandMono,
                    fontWeight = FontWeight.Bold,
                    color = DarkCharcoal
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = c.title,
                style = MaterialTheme.typography.bodySmall.copy(color = MutedGray),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(5.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QualityBadge(c.qualityTag)
                if (c.equivalentPart.isNotBlank() && c.equivalentPart != "-") {
                    Text(
                        text = "Alt",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = StatusInfo,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(7.dp))

            Text(
                text = formatPkr(c.pricePkr),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = BrandMono,
                    fontWeight = FontWeight.Bold,
                    color = DeepEmerald
                ),
                maxLines = 1
            )

            Spacer(Modifier.height(8.dp))

            if (qtyInCart > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(SoftMintSurface)
                ) {
                    IconButton(onClick = { onQtyChange(qtyInCart - 1) }) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = "Decrease quantity",
                            tint = DeepEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        "$qtyInCart",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = DeepEmerald,
                            fontFamily = BrandMono,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    IconButton(onClick = { onQtyChange(qtyInCart + 1) }) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Increase quantity",
                            tint = DeepEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Button(
                    onClick = onAdd,
                    enabled = c.inStock,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BykeaGreen,
                        disabledContainerColor = CardBorderGray
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_cart_grid_${c.normalizedKey}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (c.inStock) "Add" else "Sold Out",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ComponentCatalogCard(
    result: SearchResult,
    qtyInCart: Int,
    onAdd: () -> Unit,
    onQtyChange: (Int) -> Unit,
    onPreview: () -> Unit = {}
) {
    val c = result.component
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CrispWhite,
        shadowElevation = 1.5.dp,
        border = BorderStroke(
            width = if (qtyInCart > 0) 1.5.dp else 1.dp,
            color = if (qtyInCart > 0) BykeaGreen else CardBorderGray
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable(onClick = onPreview)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ComponentThumbnail(
                    component = c,
                    size = 84.dp,
                    onClick = onPreview
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = c.partNumber,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = BrandMono,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatPkr(c.pricePkr),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = BrandMono,
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${c.title} • ${c.specs}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QualityBadge(c.qualityTag)
                        if (c.inStock) {
                            StatusBadge("In Stock", SoftMintSurface, DeepEmerald)
                        } else {
                            StatusBadge("Out of Stock", StatusDangerBg, StatusDanger)
                        }
                    }
                }
            }

            if (c.equivalentPart.isNotBlank() && c.equivalentPart != "-") {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = StatusInfo,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Alt / Equiv: ${c.equivalentPart}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = StatusInfo,
                            fontFamily = BrandMono
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (result.matchReason != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result.matchReason,
                    style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(c.packageType, SoftLightGray, CharcoalSurface)
                }

                if (qtyInCart > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SoftMintSurface)
                    ) {
                        IconButton(onClick = { onQtyChange(qtyInCart - 1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = DeepEmerald, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "$qtyInCart",
                            style = MaterialTheme.typography.labelLarge.copy(color = DeepEmerald, fontFamily = BrandMono),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { onQtyChange(qtyInCart + 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = DeepEmerald, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        enabled = c.inStock,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BykeaGreen,
                            disabledContainerColor = CardBorderGray
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_cart_${c.normalizedKey}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ParchaQuickOrderDialog(
    selectedCity: String,
    onPasteImport: (String) -> ParsedListResult,
    onSubmitParcha: (String, String, String, String, String, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 = Paste WhatsApp Text, 1 = Upload Parcha Photo
    var rawText by remember { mutableStateOf("IRFZ44N 10, SG3525 5, 100uF 50V 20") }
    var parseFeedback by remember { mutableStateOf<ParsedListResult?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Technician Order", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { mode = 0 },
                        shape = RoundedCornerShape(50),
                        color = if (mode == 0) BykeaGreen else SoftLightGray,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                            Text(
                                "Paste List",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (mode == 0) CrispWhite else DarkCharcoal
                                )
                            )
                        }
                    }
                    Surface(
                        onClick = { mode = 1 },
                        shape = RoundedCornerShape(50),
                        color = if (mode == 1) BykeaGreen else SoftLightGray,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                            Text(
                                "Parcha Photo",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (mode == 1) CrispWhite else DarkCharcoal
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (mode == 0) {
                    Text(
                        "Paste raw WhatsApp list (e.g., \"IRFZ44N 10, SG3525 5, 100uF 50V 20\") to auto-populate cart in 1 second.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Parts & Quantities") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("paste_list_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val res = onPasteImport(rawText)
                            parseFeedback = res
                            if (res.matched.isNotEmpty() && res.unmatchedLines.isEmpty()) {
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auto_fill_cart_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Auto-Fill Cart Now")
                    }

                    parseFeedback?.let { fb ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Matched: ${fb.matched.size} item(s). Unmatched: ${fb.unmatchedLines.joinToString()}",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                        )
                    }
                } else {
                    Text(
                        "Upload a clear photo of your handwritten slip (parcha) for Admin/Staff billing.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = BykeaGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (photoUri == null) "Choose Parcha Photo" else "Change Photo",
                            color = DeepEmerald
                        )
                    }
                    if (photoUri != null) {
                        Spacer(Modifier.height(8.dp))
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected parcha photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile (03xx-xxxxxxx)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text("Market / Area") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Delivery Address") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Order Notes / Parts Summary (sent to Staff)") },
                        placeholder = { Text("e.g., Need original pulled MOSFETs, urgent") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("parcha_notes_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSubmitParcha(name, phone, selectedCity, area, address, notes, photoUri?.toString())
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Submit Parcha for Billing")
                    }
                }
            }
        }
    }
}
