package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddComponentSheet(
    existingCatalog: List<ComponentEntity>,
    requiresApproval: Boolean,
    submittedByLabel: String,
    onSubmit: (
        partNumber: String,
        title: String,
        category: String,
        packageType: String,
        specs: String,
        equivalentPart: String,
        qualityTag: String,
        pricePkr: Int,
        stockQty: Int,
        keywords: String,
        photoUri: String?,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var partNumber by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MartConstants.CATEGORIES.first()) }
    var selectedPackage by remember { mutableStateOf("TO-220") }
    var selectedQuality by remember { mutableStateOf(MartConstants.QUALITY_TAGS.first()) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    // Optional advanced fields hidden by default so beginners add in 10 seconds
    var showMoreDetails by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var specs by remember { mutableStateOf("") }
    var equivalent by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("50") }
    var keywords by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri
    }

    val normalizedInput = remember(partNumber) { SecurityHelper.normalizePartKey(partNumber) }
    val duplicateItem = remember(normalizedInput, existingCatalog) {
        if (normalizedInput.length < 2) null
        else existingCatalog.firstOrNull {
            it.normalizedKey == normalizedInput || SecurityHelper.normalizePartKey(it.partNumber) == normalizedInput
        }
    }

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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quick Add Item", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (requiresApproval) "Submitted as Pending for Owner approval"
                        else "Publishes directly to live online catalog",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (requiresApproval) StatusWarning else DeepEmerald
                        )
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Step 1: Optional Photo Picker (Zero-permission Android Photo Picker)
            Surface(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                color = SoftMintSurface,
                border = BorderStroke(1.dp, SoftMintBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp)
                    .testTag("quick_add_photo_picker")
            ) {
                if (photoUri != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected part photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Photo Ready!", style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald))
                            Text("Tap to change component picture", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                        }
                        IconButton(onClick = { photoUri = null }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", tint = StatusDanger)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = BykeaGreen, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Add Component Photo (Optional)", style = MaterialTheme.typography.titleSmall.copy(color = DeepEmerald))
                            Text("Gallery / Camera pic — super easy & no permission needed", style = MaterialTheme.typography.labelSmall.copy(color = MutedGray))
                        }
                    }
                }
            }

            // Step 2: Core 3 fields only
            OutlinedTextField(
                value = partNumber,
                onValueChange = { partNumber = it.take(60); feedbackMsg = null },
                label = { Text("1. Part Number * (e.g. IRFZ44N)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("quick_add_part_input")
            )

            if (duplicateItem != null) {
                Surface(
                    color = StatusDangerBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(18.dp))
                        Text(
                            "Already exists: ${duplicateItem.partNumber} (${duplicateItem.approvalStatus})",
                            style = MaterialTheme.typography.labelSmall.copy(color = StatusDanger)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter(Char::isDigit).take(7); feedbackMsg = null },
                label = { Text("2. Price in PKR * (e.g. 120)") },
                prefix = { Text("Rs. ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("quick_add_price_input")
            )

            Text("3. Pick Category *", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MartConstants.CATEGORIES.forEach { cat ->
                    val sel = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(50),
                        color = if (sel) BykeaGreen else SoftLightGray,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            cat.substringBefore(" ("),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sel) CrispWhite else DarkCharcoal
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Text("Package & Quality (1-Tap)", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("TO-220", "TO-247", "DIP-8", "DIP-16", "SOP-8", "Radial", "Axial 1/4W", "Module", "Tool").forEach { pkg ->
                    val sel = selectedPackage == pkg
                    Surface(
                        onClick = { selectedPackage = pkg },
                        shape = RoundedCornerShape(50),
                        color = if (sel) SoftMintSurface else SoftLightGray,
                        border = BorderStroke(1.dp, if (sel) BykeaGreen else CardBorderGray),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            pkg,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sel) DeepEmerald else DarkCharcoal,
                                fontFamily = BrandMono
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MartConstants.QUALITY_TAGS.forEach { q ->
                    val sel = selectedQuality == q
                    Surface(
                        onClick = { selectedQuality = q },
                        shape = RoundedCornerShape(50),
                        color = if (sel) BykeaGreen else SoftLightGray,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            q,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sel) CrispWhite else DarkCharcoal
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Expandable optional details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftLightGray)
                    .clickable { showMoreDetails = !showMoreDetails }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "More Details (Optional: Specs, Alt, Qty)",
                    style = MaterialTheme.typography.labelMedium.copy(color = DeepEmerald)
                )
                Icon(
                    if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = DeepEmerald
                )
            }

            AnimatedVisibility(visible = showMoreDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = specs,
                        onValueChange = { specs = it.take(200) },
                        label = { Text("Specs (e.g. 55V 49A Inverter Grade)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = equivalent,
                            onValueChange = { equivalent = it.take(120) },
                            label = { Text("Equivalent") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it.filter(Char::isDigit).take(6) },
                            label = { Text("Stock Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    OutlinedTextField(
                        value = keywords,
                        onValueChange = { keywords = it.take(250) },
                        label = { Text("Search Words (e.g. z44 inverter)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            feedbackMsg?.let { msg ->
                Surface(
                    color = if (feedbackError) StatusDangerBg else SoftMintSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (feedbackError) StatusDanger else DeepEmerald,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: 0
                    val qty = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 50
                    onSubmit(
                        partNumber,
                        title.ifBlank { partNumber.uppercase() },
                        selectedCategory,
                        selectedPackage,
                        specs.ifBlank { "$selectedPackage $selectedCategory" },
                        equivalent.ifBlank { "-" },
                        selectedQuality,
                        price,
                        qty,
                        keywords,
                        photoUri?.toString()
                    ) { ok, msg ->
                        feedbackError = !ok
                        feedbackMsg = msg
                        if (ok) onDismiss()
                    }
                },
                enabled = partNumber.isNotBlank() && (priceText.toIntOrNull() ?: 0) > 0 && duplicateItem == null,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_add_submit_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (requiresApproval) "Submit Item ($submittedByLabel)" else "Add & Publish Now",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
