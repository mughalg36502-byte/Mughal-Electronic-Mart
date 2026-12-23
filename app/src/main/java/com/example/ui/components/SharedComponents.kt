package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun MartTopHeader(
    selectedCity: String,
    currentRole: UserRole,
    mughalCoins: Int,
    isOwnerUnlocked: Boolean,
    isPartnerUnlocked: Boolean,
    isStaffUnlocked: Boolean,
    onCityClick: () -> Unit,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onRoleQuickSwitch: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BykeaGreen,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mughal_icon_1797879358544),
                        contentDescription = "Mughal Electronic Mart logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Mughal Mart",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = CrispWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentRole.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CrispWhite.copy(alpha = 0.88f)
                            ),
                            maxLines = 1
                        )
                    }
                }

                // City Selector Pill
                Surface(
                    onClick = onCityClick,
                    shape = RoundedCornerShape(50),
                    color = CrispWhite.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CrispWhite.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("city_selector_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "City",
                            tint = CrispWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = selectedCity,
                            style = MaterialTheme.typography.labelMedium.copy(color = CrispWhite),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = CrispWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                if (currentRole == UserRole.CUSTOMER) {
                    IconButton(
                        onClick = onLoginClick,
                        modifier = Modifier.testTag("open_login_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Portal Sign In",
                            tint = CrispWhite
                        )
                    }
                } else {
                    IconButton(
                        onClick = onLogoutClick,
                        modifier = Modifier.testTag("logout_portal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = "Lock & Sign Out",
                            tint = CrispWhite
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Role Bar: Customer is open; Partner, Staff & Owner require ID/Password/PIN lock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserRole.entries.forEach { role ->
                    val selected = role == currentRole
                    val isUnlocked = when (role) {
                        UserRole.CUSTOMER -> true
                        UserRole.OWNER -> isOwnerUnlocked
                        UserRole.PARTNER -> isPartnerUnlocked
                        UserRole.STAFF -> isStaffUnlocked
                    }
                    Surface(
                        onClick = { onRoleQuickSwitch(role) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) CrispWhite else DeepEmerald.copy(alpha = 0.65f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("role_chip_${role.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = when (role) {
                                    UserRole.CUSTOMER -> Icons.Rounded.ShoppingBag
                                    UserRole.PARTNER -> Icons.Rounded.DeliveryDining
                                    UserRole.STAFF -> Icons.Rounded.Badge
                                    UserRole.OWNER -> Icons.Rounded.AdminPanelSettings
                                },
                                contentDescription = null,
                                tint = if (selected) BykeaGreen else CrispWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = role.shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) DeepEmerald else CrispWhite
                                ),
                                maxLines = 1
                            )
                            if (role != UserRole.CUSTOMER) {
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = if (isUnlocked) "Unlocked" else "Locked",
                                    tint = if (selected) BykeaGreen else CrispWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                // Coins pill visible in customer mode
                if (currentRole == UserRole.CUSTOMER) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CoinsGoldBg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Toll,
                                contentDescription = "Mughal Coins",
                                tint = CoinsGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$mughalCoins Coins",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = DarkCharcoal,
                                    fontFamily = BrandMono
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QualityBadge(tag: String) {
    val (bg, fg) = when {
        tag.contains("Brand New", ignoreCase = true) -> SoftMintSurface to DeepEmerald
        tag.contains("Pulled", ignoreCase = true) -> StatusInfoBg to StatusInfo
        else -> StatusWarningBg to StatusWarning
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall.copy(color = fg),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StatusBadge(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(color = fg),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun CityPickerDialog(
    selectedCity: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Delivery City", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MartConstants.PAKISTAN_CITIES.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { city ->
                                val selected = city == selectedCity
                                Surface(
                                    onClick = { onSelect(city); onDismiss() },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) SoftMintSurface else SoftLightGray,
                                    border = if (selected) BorderStroke(1.5.dp, BykeaGreen) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = BykeaGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = city,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (selected) DeepEmerald else DarkCharcoal
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RealLoginDialog(
    initialRole: UserRole,
    isOwnerSetupRequired: Boolean = false,
    currentUserEmail: String = "",
    onLogin: (UserRole, String, String, (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var role by remember(initialRole) { mutableStateOf(if (initialRole == UserRole.CUSTOMER) UserRole.OWNER else initialRole) }
    var idInput by remember { mutableStateOf("") }
    var secretInput by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = CircleShape, color = SoftMintSurface, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("Portal Locked", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Text(
                    "Enter your assigned ID & Password (or Owner PIN) to open your private portal.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                )
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(UserRole.OWNER, UserRole.PARTNER, UserRole.STAFF).forEach { r ->
                        val selected = role == r
                        Surface(
                            onClick = { role = r; errorMsg = null; idInput = ""; secretInput = ""; showSecret = false },
                            shape = RoundedCornerShape(50),
                            color = if (selected) BykeaGreen else SoftLightGray,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    r.shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) CrispWhite else DarkCharcoal
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (role != UserRole.OWNER) {
                    OutlinedTextField(
                        value = idInput,
                        onValueChange = { idInput = it; errorMsg = null },
                        label = { Text(if (role == UserRole.PARTNER) "Partner ID or Phone" else "Staff ID") },
                        placeholder = { Text(if (role == UserRole.PARTNER) "e.g. PTR-KHI-01" else "e.g. STF-01") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_id_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = secretInput,
                    onValueChange = { secretInput = it; errorMsg = null },
                    label = {
                        Text(
                            when {
                                role == UserRole.OWNER && isOwnerSetupRequired -> "Set New Owner Password / PIN (6+)"
                                role == UserRole.OWNER -> "Owner Password / PIN"
                                else -> "Password"
                            }
                        )
                    },
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showSecret = !showSecret }) {
                            Icon(
                                imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showSecret) "Hide password" else "Show password"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_secret_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(Modifier.height(6.dp))
                val hint = when {
                    role == UserRole.OWNER && isOwnerSetupRequired ->
                        "First-time setup: Sign in with ${SecurityHelper.OWNER_ADMIN_EMAIL} and set a strong 6+ char password (default 1234 disabled)."
                    role == UserRole.OWNER ->
                        "Requires Owner Google account (${SecurityHelper.OWNER_ADMIN_EMAIL}) + PBKDF2 password." +
                            (if (currentUserEmail.isNotBlank()) " Current: $currentUserEmail" else "")
                    role == UserRole.PARTNER -> "Use the Partner ID & Password assigned by Owner."
                    role == UserRole.STAFF -> "Use the Staff ID & Password created by Owner."
                    else -> ""
                }
                Text(hint, style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))

                val errText = errorMsg
                if (!errText.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = StatusDangerBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            errText,
                            style = MaterialTheme.typography.bodySmall.copy(color = StatusDanger),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        onLogin(role, idInput, secretInput) { ok, msg ->
                            if (ok) onDismiss() else errorMsg = msg
                        }
                    },
                    enabled = secretInput.isNotBlank() && (role == UserRole.OWNER || idInput.isNotBlank()),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_submit_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock ${role.shortLabel} Portal", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun PackingSlipDialog(
    order: CustomerOrderEntity,
    partnerName: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val items = remember(order.itemsJson) { order.itemsJson.parseOrderLineItems() }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("WHITE-LABEL PACKING SLIP", style = MaterialTheme.typography.labelSmall.copy(color = BykeaGreen))
                        Text("Mughal Electronic Mart", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = CardBorderGray)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Order: ${order.orderCode}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = BrandMono))
                    Text(order.paymentMethod, style = MaterialTheme.typography.labelMedium.copy(color = DeepEmerald))
                }
                Spacer(Modifier.height(6.dp))
                Text("To: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                Text("${order.fullAddress}, ${order.city}", style = MaterialTheme.typography.bodySmall.copy(color = MutedGray))
                if (!partnerName.isNullOrBlank()) {
                    Text("Dispatch Hub: $partnerName", style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald))
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftLightGray,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${item.partNumber} (${item.packageType}) × ${item.quantity}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = BrandMono),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatPkr(item.lineTotalPkr),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = BrandMono)
                                )
                            }
                        }
                        if (items.isEmpty()) {
                            Text("Parcha / Photo Order", style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = CardBorderGray)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Payable", style = MaterialTheme.typography.titleSmall)
                            Text(
                                formatPkr(order.totalPkr),
                                style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald, fontFamily = BrandMono)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Policy: No warranty after soldering on ICs/MOSFETs. 24-hr unboxing video mandatory for claims.",
                    style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                )
                Spacer(Modifier.height(12.dp))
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Bill on WhatsApp", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ParchaAttachmentPreview(
    photoUri: String?,
    rawText: String?,
    modifier: Modifier = Modifier
) {
    if (photoUri.isNullOrBlank() && rawText.isNullOrBlank()) return
    var showZoom by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!photoUri.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftLightGray,
                border = BorderStroke(1.dp, SoftMintBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showZoom = true }
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Parcha photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DarkCharcoal.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tap to Zoom", style = MaterialTheme.typography.labelSmall.copy(color = CrispWhite))
                        }
                    }
                }
            }
        }
        if (!rawText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftMintSurface,
                border = BorderStroke(1.dp, SoftMintBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Parcha Notes / List Text",
                        style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        rawText,
                        style = MaterialTheme.typography.bodySmall.copy(color = DarkCharcoal, fontFamily = BrandMono)
                    )
                }
            }
        }
    }

    if (showZoom && !photoUri.isNullOrBlank()) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offsetX by remember { mutableFloatStateOf(0f) }
        var offsetY by remember { mutableFloatStateOf(0f) }
        Dialog(
            onDismissRequest = { showZoom = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Zoomed Parcha photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (scale > 1.05f) {
                        Surface(
                            onClick = { scale = 1f; offsetX = 0f; offsetY = 0f },
                            shape = RoundedCornerShape(50),
                            color = DarkCharcoal.copy(alpha = 0.8f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                "Reset",
                                style = MaterialTheme.typography.labelMedium.copy(color = CrispWhite),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showZoom = false },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DarkCharcoal.copy(alpha = 0.8f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close zoom", tint = CrispWhite)
                    }
                }
                if (!rawText.isNullOrBlank()) {
                    Surface(
                        color = DarkCharcoal.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            rawText,
                            style = MaterialTheme.typography.bodySmall.copy(color = CrispWhite, fontFamily = BrandMono),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

