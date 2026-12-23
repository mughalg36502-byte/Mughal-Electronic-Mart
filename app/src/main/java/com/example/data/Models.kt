package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

enum class UserRole(val label: String, val shortLabel: String) {
    CUSTOMER("Customer Store", "Customer"),
    PARTNER("Partner Captain", "Partner"),
    STAFF("Staff Panel", "Staff"),
    OWNER("Owner Control", "Owner")
}

enum class OrderStatus(val label: String) {
    PENDING("Pending / Unclaimed"),
    ACCEPTED("Partner Accepted"),
    MART_DISPATCHED("Main Mart Dispatched"),
    DELIVERED("Delivered")
}

enum class RestockStatus(val label: String) {
    PENDING("Pending Approval"),
    INVOICED("Invoiced"),
    DISPATCHED("Dispatched (Biltee)"),
    COMPLETED("Completed")
}

enum class DispatchStatus(val label: String, val stepIndex: Int) {
    BROADCAST_OPEN("Broadcasted", 0),
    CLAIMED_BY_PARTNER("Accepted", 1),
    CLAIMED_BY_MART("Accepted by Main Mart", 1),
    PACKED("Packed", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4);

    companion object {
        fun fromRaw(raw: String?): DispatchStatus {
            return entries.firstOrNull { it.name == raw } ?: BROADCAST_OPEN
        }
    }
}

fun formatElapsedMinutes(createdAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diffMs = (nowMillis - createdAtMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        else -> "${mins / 60L}h ${mins % 60L}m ago"
    }
}

enum class ApprovalStatus {
    APPROVED, PENDING, REJECTED
}

enum class PaymentMethod(val label: String) {
    COD("Cash on Delivery"),
    JAZZCASH("JazzCash"),
    EASYPAISA("EasyPaisa"),
    BANK_TRANSFER("Bank Transfer")
}

data class OrderLineItem(
    val componentId: Long,
    val partNumber: String,
    val packageType: String,
    val qualityTag: String,
    val unitPricePkr: Int,
    val quantity: Int
) {
    val lineTotalPkr: Int get() = unitPricePkr * quantity
}

fun List<OrderLineItem>.toJsonString(): String {
    val arr = JSONArray()
    forEach { item ->
        arr.put(
            JSONObject().apply {
                put("componentId", item.componentId)
                put("partNumber", item.partNumber)
                put("packageType", item.packageType)
                put("qualityTag", item.qualityTag)
                put("unitPricePkr", item.unitPricePkr)
                put("quantity", item.quantity)
            }
        )
    }
    return arr.toString()
}

fun String.parseOrderLineItems(): List<OrderLineItem> {
    if (isBlank()) return emptyList()
    return try {
        val arr = JSONArray(this)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    OrderLineItem(
                        componentId = obj.optLong("componentId", 0L),
                        partNumber = obj.optString("partNumber", ""),
                        packageType = obj.optString("packageType", ""),
                        qualityTag = obj.optString("qualityTag", "Brand New Original"),
                        unitPricePkr = obj.optInt("unitPricePkr", 0),
                        quantity = obj.optInt("quantity", 1)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

object MartConstants {
    val PAKISTAN_CITIES = listOf(
        "Karachi",
        "Lahore",
        "Islamabad",
        "Rawalpindi",
        "Faisalabad",
        "Multan",
        "Peshawar",
        "Quetta",
        "Gujranwala",
        "Sialkot",
        "Hyderabad",
        "Sukkur",
        "Bahawalpur"
    )

    const val MAIN_MART_CITY = "Lahore"

    val CATEGORIES = listOf(
        "SMPS & PWM ICs",
        "MOSFETs & IGBTs",
        "MPPT & Solar Parts",
        "UPS & Inverter Parts",
        "Battery Charger Parts",
        "Resistors (1/4W-5W)",
        "Capacitors",
        "Diodes & Bridges",
        "Transistors",
        "Choppers & Inductors",
        "Relays & Thyristors",
        "Tools & Soldering"
    )

    val QUALITY_TAGS = listOf(
        "Brand New Original",
        "Original Pulled",
        "A-Grade"
    )

    val PACKAGE_TYPES = listOf(
        "TO-220", "TO-247", "TO-3P", "TO-92", "TO-126",
        "DIP-8", "DIP-14", "DIP-16", "SOT-23-6", "SOP-8", "SOP-16",
        "Axial 1/4W", "Axial 1W", "Ceramic 5W", "Radial", "Snap-In",
        "Box Film", "DO-41", "DO-201", "KBPC-4", "EE55", "Module", "Tool"
    )
}

fun formatPkr(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return "Rs. ${formatter.format(amount)}"
}

fun formatPkrDouble(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    formatter.maximumFractionDigits = 0
    return "Rs. ${formatter.format(amount)}"
}

fun formatSlaCountdown(deadlineMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (deadlineMillis <= 0L) return "No SLA"
    val diff = deadlineMillis - nowMillis
    if (diff <= 0L) return "SLA OVERDUE"
    val totalMinutes = diff / 60_000L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    val secs = (diff / 1_000L) % 60L
    return String.format(Locale.US, "%02dh %02dm %02ds", hours, mins, secs)
}
