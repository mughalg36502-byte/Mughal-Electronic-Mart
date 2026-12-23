package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

data class ParsedListResult(
    val matched: List<OrderLineItem>,
    val unmatchedLines: List<String>
)

object ListParser {
    /**
     * Parses raw WhatsApp text like:
     *   "IRFZ44N 10, SG3525 5, 100uF 50V 20"
     *   or "10x IRFZ44N\n5 pcs SG3525A"
     */
    fun parseRawText(
        raw: String,
        catalog: List<ComponentEntity>,
        catalogIndex: FastCatalogIndex? = null
    ): ParsedListResult {
        val approved = if (catalogIndex == null) {
            catalog.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }
        } else {
            emptyList()
        }
        val segments = raw.split(Regex("[,;\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val matchedMap = linkedMapOf<Long, OrderLineItem>()
        val unmatched = mutableListOf<String>()

        val qtyTrailingRegex = Regex("^(.*?)\\s*[xX*\\-:=]?\\s*(\\d+)\\s*(?:pcs|pc|nos|qty)?$", RegexOption.IGNORE_CASE)
        val qtyLeadingRegex = Regex("^(\\d+)\\s*(?:pcs|pc|x|X|\\*)\\s+(.+)$", RegexOption.IGNORE_CASE)

        for (seg in segments) {
            var partQuery = seg
            var qty = 1

            val leadMatch = qtyLeadingRegex.find(seg)
            if (leadMatch != null) {
                qty = leadMatch.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                partQuery = leadMatch.groupValues[2].trim()
            } else {
                val trailMatch = qtyTrailingRegex.find(seg)
                if (trailMatch != null && trailMatch.groupValues[1].trim().isNotEmpty()) {
                    val maybeQty = trailMatch.groupValues[2].toIntOrNull()
                    if (maybeQty != null && maybeQty in 1..1000) {
                        partQuery = trailMatch.groupValues[1].trim()
                        qty = maybeQty
                    }
                }
            }

            val topMatch = if (catalogIndex != null) {
                catalogIndex.search(partQuery, limit = 1).firstOrNull()
            } else {
                SmartSearchEngine.search(partQuery, approved, limit = 1).firstOrNull()
            }
            if (topMatch != null && topMatch.score >= 220) {
                val c = topMatch.component
                val existing = matchedMap[c.id]
                matchedMap[c.id] = OrderLineItem(
                    componentId = c.id,
                    partNumber = c.partNumber,
                    packageType = c.packageType,
                    qualityTag = c.qualityTag,
                    unitPricePkr = c.pricePkr,
                    quantity = (existing?.quantity ?: 0) + qty
                )
            } else {
                unmatched.add(seg)
            }
        }

        return ParsedListResult(
            matched = matchedMap.values.toList(),
            unmatchedLines = unmatched
        )
    }
}

object BackupManager {
    fun exportFullBackupJson(
        components: List<ComponentEntity>,
        partners: List<PartnerEntity>,
        staff: List<StaffEntity>,
        orders: List<CustomerOrderEntity>,
        restocks: List<RestockOrderEntity>,
        missingRequests: List<MissingPartRequestEntity>,
        rules: BusinessRulesEntity
    ): String {
        return JSONObject().apply {
            put("app", "Mughal Electronic Mart")
            put("schemaVersion", 1)
            put("exportedAtMillis", System.currentTimeMillis())

            put("businessRules", JSONObject().apply {
                put("minOrderPkr", rules.minOrderPkr)
                put("maxRetailQty", rules.maxRetailQty)
                put("sameCityDeliveryPkr", rules.sameCityDeliveryPkr)
                put("interCityDeliveryPkr", rules.interCityDeliveryPkr)
                put("partnerWholesaleDiscountPercent", rules.partnerWholesaleDiscountPercent)
                put("globalCommissionPercent", rules.globalCommissionPercent)
                put("mughalCoinsPer100Pkr", rules.mughalCoinsPer100Pkr)
                put("totalCustomerMughalCoins", rules.totalCustomerMughalCoins)
            })

            put("components", JSONArray().apply {
                components.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("partNumber", c.partNumber)
                        put("normalizedKey", c.normalizedKey)
                        put("title", c.title)
                        put("category", c.category)
                        put("packageType", c.packageType)
                        put("specs", c.specs)
                        put("equivalentPart", c.equivalentPart)
                        put("qualityTag", c.qualityTag)
                        put("pricePkr", c.pricePkr)
                        put("inStock", c.inStock)
                        put("stockQty", c.stockQty)
                        put("keywords", c.keywords)
                        put("approvalStatus", c.approvalStatus)
                        put("submittedBy", c.submittedBy)
                        put("soldCount", c.soldCount)
                    })
                }
            })

            put("partners", JSONArray().apply {
                partners.forEach { p ->
                    put(JSONObject().apply {
                        put("partnerId", p.partnerId)
                        put("shopName", p.shopName)
                        put("ownerName", p.ownerName)
                        put("city", p.city)
                        put("phone", p.phone)
                        put("passwordHash", p.passwordHash)
                        put("rating", p.rating.toDouble())
                        put("strikes", p.strikes)
                        put("isActive", p.isActive)
                        put("canAcceptOrders", p.canAcceptOrders)
                        put("canBookRestock", p.canBookRestock)
                        put("canAddItems", p.canAddItems)
                        put("totalCommissionOwedPkr", p.totalCommissionOwedPkr)
                        put("totalOrdersAccepted", p.totalOrdersAccepted)
                        put("totalSalesPkr", p.totalSalesPkr)
                    })
                }
            })

            put("staff", JSONArray().apply {
                staff.forEach { s ->
                    put(JSONObject().apply {
                        put("staffId", s.staffId)
                        put("name", s.name)
                        put("passwordHash", s.passwordHash)
                        put("isActive", s.isActive)
                        put("canManageOrders", s.canManageOrders)
                        put("canManageRestocks", s.canManageRestocks)
                        put("canAddItems", s.canAddItems)
                        put("canEditRates", s.canEditRates)
                    })
                }
            })

            put("orders", JSONArray().apply {
                orders.forEach { o ->
                    put(JSONObject().apply {
                        put("orderCode", o.orderCode)
                        put("customerName", o.customerName)
                        put("customerPhone", o.customerPhone)
                        put("city", o.city)
                        put("area", o.area)
                        put("fullAddress", o.fullAddress)
                        put("paymentMethod", o.paymentMethod)
                        put("itemsJson", o.itemsJson)
                        put("itemCount", o.itemCount)
                        put("subtotalPkr", o.subtotalPkr)
                        put("deliveryFeePkr", o.deliveryFeePkr)
                        put("totalPkr", o.totalPkr)
                        put("commissionPercentSnapshot", o.commissionPercentSnapshot)
                        put("commissionAmountPkr", o.commissionAmountPkr)
                        put("mughalCoinsEarned", o.mughalCoinsEarned)
                        put("status", o.status)
                        put("acceptedByPartnerId", o.acceptedByPartnerId ?: JSONObject.NULL)
                        put("acceptedByPartnerName", o.acceptedByPartnerName ?: JSONObject.NULL)
                        put("acceptedAtMillis", o.acceptedAtMillis)
                        put("slaDeadlineMillis", o.slaDeadlineMillis)
                        put("isParchaOrder", o.isParchaOrder)
                        put("parchaPhotoUri", o.parchaPhotoUri ?: JSONObject.NULL)
                        put("parchaRawText", o.parchaRawText ?: JSONObject.NULL)
                        put("policyAccepted", o.policyAccepted)
                        put("createdAtMillis", o.createdAtMillis)
                        put("martDispatchedBy", o.martDispatchedBy ?: JSONObject.NULL)
                    })
                }
            })

            put("restocks", JSONArray().apply {
                restocks.forEach { r ->
                    put(JSONObject().apply {
                        put("restockCode", r.restockCode)
                        put("partnerId", r.partnerId)
                        put("partnerShopName", r.partnerShopName)
                        put("partnerCity", r.partnerCity)
                        put("partnerPhone", r.partnerPhone)
                        put("itemsJson", r.itemsJson)
                        put("subtotalPkr", r.subtotalPkr)
                        put("discountPercent", r.discountPercent)
                        put("discountAmountPkr", r.discountAmountPkr)
                        put("totalPkr", r.totalPkr)
                        put("status", r.status)
                        put("courierName", r.courierName)
                        put("bilteeTracking", r.bilteeTracking)
                        put("createdAtMillis", r.createdAtMillis)
                        put("updatedAtMillis", r.updatedAtMillis)
                    })
                }
            })

            put("missingPartRequests", JSONArray().apply {
                missingRequests.forEach { m ->
                    put(JSONObject().apply {
                        put("queryText", m.queryText)
                        put("requestedByRole", m.requestedByRole)
                        put("requestedByName", m.requestedByName)
                        put("city", m.city)
                        put("createdAtMillis", m.createdAtMillis)
                        put("resolved", m.resolved)
                    })
                }
            })
        }.toString(2)
    }

    fun exportMasterCatalogJsonToStream(
        components: List<ComponentEntity>,
        out: java.io.OutputStream
    ): Long {
        fun esc(s: String): String = buildString(s.length + 4) {
            for (ch in s) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
        val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(out, Charsets.UTF_8), 64 * 1024)
        val countsByCat = components.groupingBy { it.category }.eachCount()
        writer.write("{\n")
        writer.write("  \"app\": \"Mughal Electronic Mart\",\n")
        writer.write("  \"catalogType\": \"MASTER_10500_PLUS\",\n")
        writer.write("  \"schemaVersion\": 2,\n")
        writer.write("  \"totalItems\": ${components.size},\n")
        writer.write("  \"generatedAtMillis\": ${System.currentTimeMillis()},\n")
        writer.write("  \"categoryCounts\": {")
        countsByCat.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) writer.write(",")
            writer.write("\n    \"${esc(k)}\": $v")
        }
        writer.write("\n  },\n")
        writer.write("  \"components\": [\n")
        components.forEachIndexed { idx, c ->
            if (idx > 0) writer.write(",\n")
            writer.write("    {\"id\":${c.id},\"partNumber\":\"${esc(c.partNumber)}\",\"title\":\"${esc(c.title)}\",\"category\":\"${esc(c.category)}\",\"packageType\":\"${esc(c.packageType)}\",\"specs\":\"${esc(c.specs)}\",\"equivalentPart\":\"${esc(c.equivalentPart)}\",\"qualityTag\":\"${esc(c.qualityTag)}\",\"pricePkr\":${c.pricePkr},\"inStock\":${c.inStock},\"stockQty\":${c.stockQty},\"keywords\":\"${esc(c.keywords)}\",\"approvalStatus\":\"${esc(c.approvalStatus)}\"}")
        }
        writer.write("\n  ]\n}\n")
        writer.flush()
        return components.size.toLong()
    }

    fun exportCatalogCsvToStream(
        components: List<ComponentEntity>,
        out: java.io.OutputStream
    ): Long {
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(out, Charsets.UTF_8), 64 * 1024)
        writer.write("partNumber,title,category,packageType,specs,equivalentPart,qualityTag,pricePkr,stockQty,inStock\n")
        components.forEach { c ->
            writer.write(
                listOf(
                    esc(c.partNumber), esc(c.title), esc(c.category), esc(c.packageType),
                    esc(c.specs), esc(c.equivalentPart), esc(c.qualityTag),
                    c.pricePkr.toString(), c.stockQty.toString(), c.inStock.toString()
                ).joinToString(",")
            )
            writer.write("\n")
        }
        writer.flush()
        return components.size.toLong()
    }

    fun exportFullBackupJsonToStream(
        components: List<ComponentEntity>,
        partners: List<PartnerEntity>,
        staff: List<StaffEntity>,
        orders: List<CustomerOrderEntity>,
        restocks: List<RestockOrderEntity>,
        missingRequests: List<MissingPartRequestEntity>,
        rules: BusinessRulesEntity,
        out: java.io.OutputStream
    ) {
        val json = exportFullBackupJson(
            components = components,
            partners = partners,
            staff = staff,
            orders = orders,
            restocks = restocks,
            missingRequests = missingRequests,
            rules = rules
        )
        val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(out, Charsets.UTF_8), 64 * 1024)
        writer.write(json)
        writer.flush()
    }

    fun parseCatalogImportFromStream(input: java.io.InputStream): List<ComponentEntity> {
        val raw = java.io.BufferedReader(java.io.InputStreamReader(input, Charsets.UTF_8), 64 * 1024).use {
            it.readText()
        }
        return parseCatalogImport(raw)
    }

    fun exportCatalogCsv(components: List<ComponentEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("partNumber,title,category,packageType,specs,equivalentPart,qualityTag,pricePkr,stockQty,inStock")
        components.forEach { c ->
            fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
            sb.appendLine(
                listOf(
                    esc(c.partNumber), esc(c.title), esc(c.category), esc(c.packageType),
                    esc(c.specs), esc(c.equivalentPart), esc(c.qualityTag),
                    c.pricePkr.toString(), c.stockQty.toString(), c.inStock.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun parseCatalogImport(raw: String): List<ComponentEntity> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed).optJSONArray("components") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val part = o.optString("partNumber").trim()
                    if (part.isNotEmpty()) {
                        add(
                            ComponentEntity(
                                partNumber = part,
                                normalizedKey = SecurityHelper.normalizePartKey(part),
                                title = o.optString("title", part),
                                category = o.optString("category", MartConstants.CATEGORIES.first()),
                                packageType = o.optString("packageType", "DIP-8"),
                                specs = o.optString("specs", "Standard"),
                                equivalentPart = o.optString("equivalentPart", "-"),
                                qualityTag = o.optString("qualityTag", "Brand New Original"),
                                pricePkr = o.optInt("pricePkr", 100).coerceAtLeast(1),
                                inStock = o.optBoolean("inStock", true),
                                stockQty = o.optInt("stockQty", 50),
                                keywords = o.optString("keywords", ""),
                                approvalStatus = ApprovalStatus.APPROVED.name,
                                submittedBy = "Bulk Import"
                            )
                        )
                    }
                }
            }
        } else {
            // Simple CSV import (partNumber,title,category,packageType,specs,equivalentPart,qualityTag,pricePkr)
            trimmed.lines()
                .dropWhile { it.lowercase().contains("partnumber") }
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val cols = line.split(",").map { it.trim().trim('"') }
                    if (cols.isEmpty() || cols[0].isBlank()) return@mapNotNull null
                    val part = cols[0]
                    ComponentEntity(
                        partNumber = part,
                        normalizedKey = SecurityHelper.normalizePartKey(part),
                        title = cols.getOrElse(1) { part }.ifBlank { part },
                        category = cols.getOrElse(2) { MartConstants.CATEGORIES.first() }.ifBlank { MartConstants.CATEGORIES.first() },
                        packageType = cols.getOrElse(3) { "TO-220" }.ifBlank { "TO-220" },
                        specs = cols.getOrElse(4) { "Standard" },
                        equivalentPart = cols.getOrElse(5) { "-" },
                        qualityTag = cols.getOrElse(6) { "Brand New Original" },
                        pricePkr = cols.getOrElse(7) { "100" }.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                        stockQty = cols.getOrElse(8) { "50" }.toIntOrNull() ?: 50,
                        inStock = cols.getOrElse(9) { "true" }.toBooleanStrictOrNull() ?: true,
                        approvalStatus = ApprovalStatus.APPROVED.name,
                        submittedBy = "CSV Import"
                    )
                }
        }
    }
}

object WhatsAppHelper {
    fun openWhatsApp(context: Context, phone: String, message: String) {
        val number = SecurityHelper.normalizeWhatsAppPkNumber(phone)
        val uri = Uri.parse("https://wa.me/$number?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share via WhatsApp"))
        }
    }

    fun buildCustomerBillMessage(order: CustomerOrderEntity): String {
        val items = order.itemsJson.parseOrderLineItems()
        return buildString {
            appendLine("*Mughal Electronic Mart — Order Confirmation*")
            appendLine("Order ID: *${order.orderCode}*")
            appendLine("Customer: ${order.customerName}")
            appendLine("City: ${order.city} (${order.area})")
            appendLine("Payment: ${order.paymentMethod}")
            appendLine("-----------------------------")
            items.forEach {
                appendLine("• ${it.partNumber} (${it.packageType}) x${it.quantity} = ${formatPkr(it.lineTotalPkr)}")
            }
            if (order.isParchaOrder && items.isEmpty()) {
                appendLine("• Parcha / Photo Order (Pending Billing)")
            }
            appendLine("-----------------------------")
            appendLine("Subtotal: ${formatPkr(order.subtotalPkr)}")
            appendLine("Delivery: ${formatPkr(order.deliveryFeePkr)}")
            appendLine("*Total Payable: ${formatPkr(order.totalPkr)}*")
            appendLine("Mughal Coins Earned: +${order.mughalCoinsEarned}")
            appendLine("Warranty: No warranty after soldering on ICs/MOSFETs. 24-hr unboxing video required.")
        }
    }

    fun buildRestockDispatchMessage(order: RestockOrderEntity): String {
        val items = order.itemsJson.parseOrderLineItems()
        return buildString {
            appendLine("*Mughal Electronic Mart — Wholesale Restock Update*")
            appendLine("Restock ID: *${order.restockCode}*")
            appendLine("Shop: ${order.partnerShopName} (${order.partnerCity})")
            appendLine("Status: *${order.status}*")
            if (order.courierName.isNotBlank() || order.bilteeTracking.isNotBlank()) {
                appendLine("Courier/Biltee: ${order.courierName} | Tracking: ${order.bilteeTracking}")
            }
            appendLine("-----------------------------")
            items.forEach { appendLine("• ${it.partNumber} x${it.quantity} = ${formatPkr(it.lineTotalPkr)}") }
            appendLine("Wholesale Discount (${order.discountPercent}%): -${formatPkrDouble(order.discountAmountPkr)}")
            appendLine("*Net Wholesale Total: ${formatPkr(order.totalPkr)}*")
        }
    }
}
