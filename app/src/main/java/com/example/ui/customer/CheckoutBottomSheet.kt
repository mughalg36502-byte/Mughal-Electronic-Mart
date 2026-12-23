package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.CartEntry
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutBottomSheet(
    cartEntries: List<CartEntry>,
    subtotalPkr: Int,
    selectedCity: String,
    rules: BusinessRulesEntity,
    activePartnerCities: Set<String>,
    onCityChange: (String) -> Unit,
    onQtyChange: (Long, Int) -> Unit,
    onClearCart: () -> Unit,
    onPlaceOrder: (String, String, String, String, String, PaymentMethod, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(selectedCity) }
    var area by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
    var policyAccepted by remember { mutableStateOf(false) }

    val isSameCity = city.equals(MartConstants.MAIN_MART_CITY, ignoreCase = true) ||
        activePartnerCities.any { it.equals(city, ignoreCase = true) }
    val deliveryFee = if (isSameCity) rules.sameCityDeliveryPkr else rules.interCityDeliveryPkr
    val totalPkr = subtotalPkr + deliveryFee
    val coinsEarned = ((subtotalPkr / 100) * rules.mughalCoinsPer100Pkr).coerceAtLeast(1)
    val meetsMinOrder = subtotalPkr >= rules.minOrderPkr
    val phoneValid = SecurityHelper.isValidPakistaniMobile(phone)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CrispWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Checkout Summary", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = { onClearCart(); onDismiss() }) {
                    Text("Clear Cart", color = StatusDanger)
                }
            }

            Text(
                "Min order ${formatPkr(rules.minOrderPkr)} • Max retail ${rules.maxRetailQty} pcs/item (Bulk Quote above)",
                style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
            )

            Spacer(Modifier.height(10.dp))

            // Cart items review
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftLightGray,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cartEntries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.component.partNumber,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono)
                                )
                                Text(
                                    "${formatPkr(entry.component.pricePkr)} × ${entry.quantity} = ${formatPkr(entry.lineTotalPkr)}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onQtyChange(entry.component.id, entry.quantity - 1) }) {
                                    Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Minus", tint = MutedGray)
                                }
                                Text("${entry.quantity}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = BrandMono))
                                IconButton(onClick = { onQtyChange(entry.component.id, entry.quantity + 1) }) {
                                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Plus", tint = BykeaGreen)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Customer Details Form
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Customer / Shop Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Pakistani Mobile (03xx-xxxxxxx) *") },
                placeholder = { Text("0300-1234567") },
                isError = phone.isNotBlank() && !phoneValid,
                supportingText = {
                    if (phone.isNotBlank() && !phoneValid) {
                        Text("Must be 11 digits starting with 03")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
            )

            Spacer(Modifier.height(4.dp))
            Text("Delivery City", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MartConstants.PAKISTAN_CITIES.forEach { c ->
                    val sel = city == c
                    Surface(
                        onClick = { city = c; onCityChange(c) },
                        shape = RoundedCornerShape(50),
                        color = if (sel) BykeaGreen else SoftLightGray,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            c,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sel) CrispWhite else DarkCharcoal
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = area,
                onValueChange = { area = it },
                label = { Text("Market / Area (e.g. Hall Road, Saddar)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Full Street / Shop Address *") },
                singleLine = false,
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
            )

            Spacer(Modifier.height(10.dp))
            Text("Payment Method", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    val sel = paymentMethod == method
                    Surface(
                        onClick = { paymentMethod = method },
                        shape = RoundedCornerShape(50),
                        color = if (sel) SoftMintSurface else SoftLightGray,
                        border = BorderStroke(1.dp, if (sel) BykeaGreen else CardBorderGray),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            method.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sel) DeepEmerald else DarkCharcoal
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // Mandatory Policy Checkbox
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = policyAccepted,
                    onCheckedChange = { policyAccepted = it },
                    colors = CheckboxDefaults.colors(checkedColor = BykeaGreen),
                    modifier = Modifier.testTag("checkout_policy_checkbox")
                )
                Text(
                    "I agree: No warranty after soldering on ICs/MOSFETs; 24-hr unboxing video required for damage/wrong item.",
                    style = MaterialTheme.typography.bodySmall.copy(color = DarkCharcoal),
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            // Fee Breakdown Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftMintSurface,
                border = BorderStroke(1.dp, SoftMintBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Items Subtotal", style = MaterialTheme.typography.bodySmall)
                        Text(formatPkr(subtotalPkr), style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (isSameCity) "Delivery (Same-City Partner Hub)" else "Delivery (Inter-City Courier)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(formatPkr(deliveryFee), style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono))
                    }
                    HorizontalDivider(color = SoftMintBorder, modifier = Modifier.padding(vertical = 4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Payable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatPkr(totalPkr),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = DeepEmerald,
                                fontFamily = BrandMono,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Toll, contentDescription = null, tint = CoinsGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "You'll earn +$coinsEarned Mughal Coins on this order!",
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onPlaceOrder(name, phone, city, area, address, paymentMethod, policyAccepted) },
                enabled = meetsMinOrder && policyAccepted && name.isNotBlank() && phoneValid && address.isNotBlank(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_order_button")
            ) {
                Text(
                    if (!meetsMinOrder) "Min Order ${formatPkr(rules.minOrderPkr)}" else "Confirm Order • ${formatPkr(totalPkr)}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun OrderSuccessDialog(
    order: CustomerOrderEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SoftMintSurface,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Order Dispatched to Radar!", style = MaterialTheme.typography.titleLarge)
                Text(
                    order.orderCode,
                    style = MaterialTheme.typography.headlineSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Nearby ${order.city} partners have received your order alert. You earned +${order.mughalCoinsEarned} Mughal Coins!",
                    style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                )
                Spacer(Modifier.height(16.dp))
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
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share WhatsApp Bill", color = CrispWhite)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Done", color = DeepEmerald)
                }
            }
        }
    }
}
