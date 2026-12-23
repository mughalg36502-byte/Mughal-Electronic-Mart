package com.example.ui.owner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun OwnerStaffManagerTab(
    staffList: List<StaffEntity>,
    onSaveStaff: (StaffEntity) -> Unit,
    onDeleteStaff: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var deletingStaff by remember { mutableStateOf<StaffEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = { showCreate = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Create New Staff ID")
            }
        }

        items(staffList, key = { it.staffId }) { s ->
            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall)
                            Text("ID: ${s.staffId}", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono))
                        }
                        IconButton(onClick = { editingStaff = s }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit staff", tint = DeepEmerald)
                        }
                        IconButton(onClick = { deletingStaff = s }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete staff", tint = StatusDanger)
                        }
                        Switch(
                            checked = s.isActive,
                            onCheckedChange = { onSaveStaff(s.copy(isActive = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = BykeaGreen)
                        )
                    }
                    HorizontalDivider(color = CardBorderGray)
                    PermToggleRow("Can Manage Orders & Parcha", s.canManageOrders) { onSaveStaff(s.copy(canManageOrders = it)) }
                    PermToggleRow("Can Manage Partner Restocks", s.canManageRestocks) { onSaveStaff(s.copy(canManageRestocks = it)) }
                    PermToggleRow("Can Add Items (No Delete)", s.canAddItems) { onSaveStaff(s.copy(canAddItems = it)) }
                    PermToggleRow("Can Edit Rates", s.canEditRates) { onSaveStaff(s.copy(canEditRates = it)) }
                }
            }
        }
    }

    if (showCreate) {
        var id by remember { mutableStateOf("STF-0${staffList.size + 1}") }
        var name by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        val passStrong = SecurityHelper.isValidPassword(pass)
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("New Staff Account", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = id, onValueChange = { id = it.take(24) }, label = { Text("Staff ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Full Name & Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it.take(40) },
                        label = { Text("Strong Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pass.isNotEmpty() && !passStrong,
                        supportingText = {
                            if (pass.isNotEmpty() && !passStrong) Text("Use 6+ chars (avoid 123456/staff123)")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveStaff(StaffEntity(id.trim().uppercase(), name.trim().ifBlank { id }, SecurityHelper.hashSecret(pass), true))
                            showCreate = false
                        },
                        enabled = id.isNotBlank() && passStrong,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Create Staff ID")
                    }
                }
            }
        }
    }

    editingStaff?.let { s ->
        var name by remember(s.staffId) { mutableStateOf(s.name) }
        var newPass by remember(s.staffId) { mutableStateOf("") }
        val passOk = newPass.isEmpty() || SecurityHelper.isValidPassword(newPass)
        Dialog(onDismissRequest = { editingStaff = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Edit Staff (${s.staffId})", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Full Name & Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it.take(40) },
                        label = { Text("New Password (optional, min 6)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = !passOk,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveStaff(
                                s.copy(
                                    name = name.trim().ifBlank { s.name },
                                    passwordHash = if (newPass.isNotBlank()) SecurityHelper.hashSecret(newPass) else s.passwordHash
                                )
                            )
                            editingStaff = null
                        },
                        enabled = passOk,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Changes") }
                }
            }
        }
    }

    deletingStaff?.let { s ->
        AlertDialog(
            onDismissRequest = { deletingStaff = null },
            title = { Text("Delete Staff Account?") },
            text = { Text("Remove ${s.name} (${s.staffId}) permanently?") },
            confirmButton = {
                TextButton(onClick = { onDeleteStaff(s.staffId); deletingStaff = null }) {
                    Text("Delete", color = StatusDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingStaff = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun OwnerPartnersManagerTab(
    partners: List<PartnerEntity>,
    onSavePartner: (PartnerEntity) -> Unit,
    onDeletePartner: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editingPartner by remember { mutableStateOf<PartnerEntity?>(null) }
    var deletingPartner by remember { mutableStateOf<PartnerEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = { showCreate = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Store, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Partner Hub (${partners.size} active)")
            }
        }

        items(partners, key = { it.partnerId }) { p ->
            Surface(shape = RoundedCornerShape(18.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(p.shopName, style = MaterialTheme.typography.titleSmall)
                                StatusBadge(p.city, StatusInfoBg, StatusInfo)
                            }
                            Text(
                                "${p.partnerId} • ${p.ownerName} • ${p.phone}",
                                style = MaterialTheme.typography.labelSmall.copy(color = MutedGray, fontFamily = BrandMono)
                            )
                            Text(
                                "Rating ${p.rating}★ • Strikes: ${p.strikes}/3 • Orders: ${p.totalOrdersAccepted} • Ledger: ${formatPkrDouble(p.totalCommissionOwedPkr)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald)
                            )
                        }
                        Switch(
                            checked = p.isActive,
                            onCheckedChange = { onSavePartner(p.copy(isActive = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = BykeaGreen)
                        )
                    }
                    HorizontalDivider(color = CardBorderGray)
                    PermToggleRow("Can Accept Customer Orders", p.canAcceptOrders) { onSavePartner(p.copy(canAcceptOrders = it)) }
                    PermToggleRow("Can Book Wholesale Restock", p.canBookRestock) { onSavePartner(p.copy(canBookRestock = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSavePartner(p.copy(strikes = (p.strikes + 1).coerceAtMost(3), isActive = p.strikes + 1 < 3)) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, StatusDanger),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("+1 Strike", color = StatusDanger, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onSavePartner(p.copy(strikes = 0, isActive = true)) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BykeaGreen),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Reset Strikes", color = DeepEmerald, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editingPartner = p },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, StatusInfo),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", color = StatusInfo, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { deletingPartner = p },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, StatusDanger),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = StatusDanger, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var id by remember { mutableStateOf("PTR-NEW-${(10..99).random()}") }
        var shop by remember { mutableStateOf("") }
        var owner by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Islamabad") }
        var phone by remember { mutableStateOf("0300-") }
        var pass by remember { mutableStateOf("") }
        val passStrong = SecurityHelper.isValidPassword(pass)
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Register New Partner", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = id, onValueChange = { id = it.take(24) }, label = { Text("Partner ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shop, onValueChange = { shop = it.take(60) }, label = { Text("Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = owner, onValueChange = { owner = it.take(60) }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MartConstants.PAKISTAN_CITIES.forEach { c ->
                            Surface(
                                onClick = { city = c },
                                shape = RoundedCornerShape(50),
                                color = if (city == c) BykeaGreen else SoftLightGray,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(c, style = MaterialTheme.typography.labelSmall.copy(color = if (city == c) CrispWhite else DarkCharcoal), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    OutlinedTextField(value = phone, onValueChange = { phone = it.take(15) }, label = { Text("Phone (03xx-xxxxxxx)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it.take(40) },
                        label = { Text("Strong Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pass.isNotEmpty() && !passStrong,
                        supportingText = {
                            if (pass.isNotEmpty() && !passStrong) Text("Use 6+ chars (avoid weak defaults)")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSavePartner(
                                PartnerEntity(
                                    partnerId = id.trim().uppercase(),
                                    shopName = shop.trim().ifBlank { id },
                                    ownerName = owner.trim().ifBlank { "Partner" },
                                    city = city,
                                    phone = phone.trim(),
                                    passwordHash = SecurityHelper.hashSecret(pass)
                                )
                            )
                            showCreate = false
                        },
                        enabled = id.isNotBlank() && shop.isNotBlank() && passStrong,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Create Partner Hub")
                    }
                }
            }
        }
    }

    editingPartner?.let { p ->
        var shop by remember(p.partnerId) { mutableStateOf(p.shopName) }
        var owner by remember(p.partnerId) { mutableStateOf(p.ownerName) }
        var city by remember(p.partnerId) { mutableStateOf(p.city) }
        var phone by remember(p.partnerId) { mutableStateOf(p.phone) }
        var newPass by remember(p.partnerId) { mutableStateOf("") }
        Dialog(onDismissRequest = { editingPartner = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Edit Partner (${p.partnerId})", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = shop, onValueChange = { shop = it }, label = { Text("Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MartConstants.PAKISTAN_CITIES.forEach { c ->
                            Surface(
                                onClick = { city = c },
                                shape = RoundedCornerShape(50),
                                color = if (city == c) BykeaGreen else SoftLightGray,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(c, style = MaterialTheme.typography.labelSmall.copy(color = if (city == c) CrispWhite else DarkCharcoal), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    val newPassValid = newPass.isEmpty() || SecurityHelper.isValidPassword(newPass)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(15) },
                        label = { Text("Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it.take(40) },
                        label = { Text("New Password (optional, 6+ chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = !newPassValid,
                        supportingText = {
                            if (!newPassValid) Text("Use 6+ chars (avoid weak defaults)")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSavePartner(
                                p.copy(
                                    shopName = shop.trim().ifBlank { p.shopName },
                                    ownerName = owner.trim().ifBlank { p.ownerName },
                                    city = city,
                                    phone = phone.trim().ifBlank { p.phone },
                                    passwordHash = if (newPass.isNotBlank()) SecurityHelper.hashSecret(newPass) else p.passwordHash
                                )
                            )
                            editingPartner = null
                        },
                        enabled = newPassValid,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Changes") }
                }
            }
        }
    }

    deletingPartner?.let { p ->
        AlertDialog(
            onDismissRequest = { deletingPartner = null },
            title = { Text("Delete Partner Hub?") },
            text = { Text("Remove ${p.shopName} (${p.partnerId}) permanently?") },
            confirmButton = {
                TextButton(onClick = { onDeletePartner(p.partnerId); deletingPartner = null }) {
                    Text("Delete", color = StatusDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPartner = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun OwnerRulesAndBackupTab(
    rules: BusinessRulesEntity,
    onSaveRules: (BusinessRulesEntity) -> Unit,
    onExportBackupToUri: (Uri) -> Unit,
    onRestoreBackupFromUri: (Uri) -> Unit
) {
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupToUri(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackupFromUri(uri)
    }

    var minOrder by remember(rules.minOrderPkr) { mutableStateOf(rules.minOrderPkr.toString()) }
    var maxQty by remember(rules.maxRetailQty) { mutableStateOf(rules.maxRetailQty.toString()) }
    var sameCity by remember(rules.sameCityDeliveryPkr) { mutableStateOf(rules.sameCityDeliveryPkr.toString()) }
    var interCity by remember(rules.interCityDeliveryPkr) { mutableStateOf(rules.interCityDeliveryPkr.toString()) }
    var discount by remember(rules.partnerWholesaleDiscountPercent) { mutableStateOf(rules.partnerWholesaleDiscountPercent.toString()) }
    var commission by remember(rules.globalCommissionPercent) { mutableStateOf(rules.globalCommissionPercent.toInt().toString()) }
    var fallbackTimeout by remember(rules.fallbackTimeoutMinutes) { mutableStateOf(rules.fallbackTimeoutMinutes.toString()) }
    var newPin by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Business Rules & Commission Switch", style = MaterialTheme.typography.titleMedium)

                    Surface(shape = RoundedCornerShape(14.dp), color = SoftMintSurface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Partner Commission (%) — Default 0% (Synced to store_config/public)", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("0", "2", "5", "8", "10").forEach { pct ->
                                    val sel = commission.toIntOrNull() == pct.toInt()
                                    Surface(
                                        onClick = { commission = pct },
                                        shape = RoundedCornerShape(50),
                                        color = if (sel) BykeaGreen else CrispWhite,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            "$pct%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (sel) CrispWhite else DeepEmerald,
                                                fontFamily = BrandMono
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter(Char::isDigit) }, label = { Text("Min Order PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxQty, onValueChange = { maxQty = it.filter(Char::isDigit) }, label = { Text("Max Retail Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sameCity, onValueChange = { sameCity = it.filter(Char::isDigit) }, label = { Text("Same-City Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = interCity, onValueChange = { interCity = it.filter(Char::isDigit) }, label = { Text("Inter-City Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Partner Wholesale %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = commission, onValueChange = { commission = it.filter(Char::isDigit).take(3) }, label = { Text("Partner Commission %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = fallbackTimeout,
                        onValueChange = { fallbackTimeout = it.filter(Char::isDigit).take(3) },
                        label = { Text("Main Mart Fallback Timeout (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val pinOk = newPin.isEmpty() || SecurityHelper.isValidOwnerPin(newPin)
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(8) },
                        label = { Text("New Owner PIN (optional, 6-8 strong digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = !pinOk,
                        supportingText = {
                            if (!pinOk) Text("Use 6-8 digits (avoid 123456, 000000, etc.)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveRules(
                                rules.copy(
                                    minOrderPkr = minOrder.toIntOrNull() ?: 500,
                                    maxRetailQty = maxQty.toIntOrNull() ?: 50,
                                    sameCityDeliveryPkr = sameCity.toIntOrNull() ?: 150,
                                    interCityDeliveryPkr = interCity.toIntOrNull() ?: 250,
                                    partnerWholesaleDiscountPercent = discount.toDoubleOrNull() ?: 12.0,
                                    globalCommissionPercent = (commission.toIntOrNull() ?: 0).coerceIn(0, 100).toDouble(),
                                    fallbackTimeoutMinutes = (fallbackTimeout.toIntOrNull() ?: 15).coerceIn(1, 240),
                                    ownerPinHash = if (newPin.isNotEmpty() && pinOk) SecurityHelper.hashSecret(newPin) else rules.ownerPinHash
                                )
                            )
                            newPin = ""
                        },
                        enabled = pinOk,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_rules_button")
                    ) {
                        Text("Save Business Rules")
                    }
                }
            }
        }

        // 1-Click Full System Backup & Restore (JSON)
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CrispWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1-Click Full System Backup & Restore (JSON)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stream all 11,462+ catalog items, partners, staff, orders, restocks, missing part requests, and business rules directly to/from a JSON file without clipboard limits.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                exportBackupLauncher.launch("mughal_mart_backup_${System.currentTimeMillis()}.json")
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_file_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export File", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, DeepEmerald),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("restore_backup_file_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore File", color = DeepEmerald, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = BykeaGreen)
        )
    }
}
