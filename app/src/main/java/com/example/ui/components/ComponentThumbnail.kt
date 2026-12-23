package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ComponentEntity
import com.example.data.formatPkr
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val StudioCenter = Color(0xFFF9FBFD)
private val StudioEdge = Color(0xFFE4E9EF)
private val ShadowSoft = Color(0x280F172A)
private val PinLight = Color(0xFFF1F5F9)
private val PinMid = Color(0xFF94A3B8)
private val PinDark = Color(0xFF475569)
private val EpoxyTop = Color(0xFF334155)
private val EpoxyMid = Color(0xFF1E293B)
private val EpoxyDeep = Color(0xFF0F172A)
private val LaserInk = Color(0xFFD8E0E8)

private enum class StudioKind {
    PHOTO_REAL,
    IC_DIP,
    IC_SMD,
    IC_OPTO,
    MOSFET_TO220,
    IGBT_TO247,
    TRANSISTOR_TO92,
    TRANSISTOR_TO126,
    RES_AXIAL,
    RES_CEMENT,
    RES_SMD,
    CAP_ELECTROLYTIC,
    CAP_SMD_ECAP,
    CAP_BOX_FILM,
    CAP_CERAMIC_DISC,
    DIODE_AXIAL,
    DIODE_ZENER,
    BRIDGE_KBPC,
    BRIDGE_INLINE,
    CHOPPER_EE,
    INDUCTOR_TOROID,
    RELAY_CUBE,
    DISC_NTC_MOV,
    CRYSTAL_HC49,
    FUSE_GLASS
}

private data class ComponentVisualSpec(
    val kind: StudioKind,
    val pinsPerSide: Int = 0,
    val laserLine1: String = "",
    val laserLine2: String = "",
    val photoResId: Int? = null
)

private val FerriteRegex = Regex("\\b(EE\\d+|ETD\\d+|EC\\d+|CHOPPER|BOBBIN|XFMR)\\b")
private val PowerWattRegex = Regex("\\b(5W|7W|10W|15W|20W|WW|SHUNT)\\b")
private val MetalFilmRegex = Regex("\\b(MF|MO|1%|1W|2W|3W)\\b")

private fun resolveSpec(c: ComponentEntity): ComponentVisualSpec {
    val pn = c.partNumber.uppercase(Locale.US)
    val pkg = c.packageType.uppercase(Locale.US)
    val cat = c.category.uppercase(Locale.US)
    val title = c.title.uppercase(Locale.US)
    val shortPart = c.partNumber.substringBefore(" ").trim().take(12)

    // 1. Clean text-free real photos ONLY for generic hardware / exact matching board
    when {
        pn.startsWith("DMM") || title.contains("MULTIMETER") ->
            return ComponentVisualSpec(StudioKind.PHOTO_REAL, photoResId = R.drawable.img_sku_tool_multimeter)
        pn.startsWith("IRON") || pn.startsWith("HOT-AIR") || pn.startsWith("SOLDER-IRON") ||
            pn.startsWith("TWEEZER") || title.contains("SOLDERING IRON") || title.contains("HOT AIR") ->
            return ComponentVisualSpec(StudioKind.PHOTO_REAL, photoResId = R.drawable.img_sku_soldering_iron_1798009235906)
        pn.startsWith("SOLDER-WIRE") || pn.startsWith("FLUX") || pn.startsWith("DESOLDER") ||
            title.contains("SOLDER WIRE") || title.contains("FLUX") ->
            return ComponentVisualSpec(StudioKind.PHOTO_REAL, photoResId = R.drawable.img_sku_tool_solder)
        pn.startsWith("HEATSINK") || pn.startsWith("MICA") || pn.startsWith("SILICONE") ||
            pn.startsWith("THERMAL") || pn.startsWith("INSULATOR") || pn.startsWith("PCB-HOLDER") ->
            return ComponentVisualSpec(StudioKind.PHOTO_REAL, photoResId = R.drawable.img_sku_heatsink_alu_1798009235694)
        pn.startsWith("EGS002") || pn.startsWith("ESP32") || pn.startsWith("ESP8266") || pn.startsWith("STM32") ->
            return ComponentVisualSpec(StudioKind.PHOTO_REAL, photoResId = R.drawable.img_sku_module_egs002)
    }

    // 2. Exact laser-marked, exact-pin-count studio renderings for EVERY electronic part
    return when {
        pn.startsWith("FUSE") || title.contains("FUSE") ->
            ComponentVisualSpec(StudioKind.FUSE_GLASS, laserLine1 = shortPart.replace("FUSE-", "").take(8))

        pn.startsWith("XTAL") || pkg == "HC-49S" || title.contains("CRYSTAL") ->
            ComponentVisualSpec(StudioKind.CRYSTAL_HC49, laserLine1 = shortPart.removePrefix("XTAL-").take(9))

        pn.startsWith("NTC") || pn.startsWith("MOV") || title.contains("THERMISTOR") || title.contains("VARISTOR") ->
            ComponentVisualSpec(StudioKind.DISC_NTC_MOV, laserLine1 = shortPart.take(10))

        pn.startsWith("RELAY") || pn.startsWith("SLA-") || pn.startsWith("SRD-") || pkg == "RELAY" || title.contains("RELAY") -> {
            val coil = Regex("\\d+V").find(pn)?.value ?: "12V"
            val amps = Regex("\\d+A").find(pn)?.value ?: "10A"
            ComponentVisualSpec(StudioKind.RELAY_CUBE, laserLine1 = "$coil $amps", laserLine2 = "250VAC")
        }

        pn.contains("TOROID") || pkg == "TOROID" || title.contains("INDUCTOR") -> {
            val uh = Regex("\\d+UH").find(pn)?.value?.replace("UH", "µH") ?: "100µH"
            val a = Regex("\\d+A").find(pn)?.value ?: "10A"
            ComponentVisualSpec(StudioKind.INDUCTOR_TOROID, laserLine1 = uh, laserLine2 = a)
        }

        FerriteRegex.containsMatchIn(pn) || FerriteRegex.containsMatchIn(pkg) ->
            ComponentVisualSpec(StudioKind.CHOPPER_EE, laserLine1 = shortPart.substringBefore("-").take(8), laserLine2 = "SMPS")

        // Resistors (exact EIA color bands OR exact SMD code OR exact 5W cement text!)
        cat.contains("RESISTOR") && (pkg.startsWith("SMD") || pn.contains("SMD-")) ->
            ComponentVisualSpec(StudioKind.RES_SMD, laserLine1 = resistorSmdCode(c.partNumber))
        cat.contains("RESISTOR") && (pkg.contains("CERAMIC") || PowerWattRegex.containsMatchIn(pn) || title.contains("CEMENT")) -> {
            val watt = Regex("\\d+W").find(pn)?.value ?: "5W"
            ComponentVisualSpec(StudioKind.RES_CEMENT, laserLine1 = "$watt ${shortPart.replace("R", "Ω")}", laserLine2 = "±5% J")
        }
        cat.contains("RESISTOR") ->
            ComponentVisualSpec(StudioKind.RES_AXIAL, laserLine1 = shortPart.take(8))

        // Capacitors (exact µF / V / safety markings!)
        cat.contains("CAPACITOR") && (pkg == "SMD-ECAP" || pn.contains("SMD-E")) -> {
            val parts = c.partNumber.split(" ")
            ComponentVisualSpec(StudioKind.CAP_SMD_ECAP, laserLine1 = parts.getOrNull(0) ?: shortPart, laserLine2 = parts.getOrNull(1) ?: "")
        }
        cat.contains("CAPACITOR") && (pkg.contains("BOX") || pn.contains("CBB") || pn.contains("MYLAR") || pn.contains("X2") || pn.contains("MKP")) -> {
            val parts = c.partNumber.split(" ")
            ComponentVisualSpec(
                StudioKind.CAP_BOX_FILM,
                laserLine1 = parts.getOrNull(0) ?: shortPart,
                laserLine2 = parts.getOrNull(1) ?: if (pn.contains("X2")) "275VAC" else "400V"
            )
        }
        cat.contains("CAPACITOR") && (pkg.contains("DISC") || pkg.startsWith("MLCC") || pn.contains("BLUE-HV") || pn.contains("Y-SAFETY") || pn.contains("CERAMIC")) -> {
            val parts = c.partNumber.split(" ")
            ComponentVisualSpec(StudioKind.CAP_CERAMIC_DISC, laserLine1 = parts.getOrNull(0) ?: shortPart, laserLine2 = parts.getOrNull(1) ?: "1kV")
        }
        cat.contains("CAPACITOR") -> {
            val parts = c.partNumber.split(" ")
            ComponentVisualSpec(StudioKind.CAP_ELECTROLYTIC, laserLine1 = (parts.getOrNull(0) ?: shortPart).replace("uF", "µF"), laserLine2 = parts.getOrNull(1) ?: "")
        }

        // Bridges & Diodes
        pn.startsWith("KBPC") || pn.startsWith("GBPC") || pkg == "KBPC-4" ->
            ComponentVisualSpec(StudioKind.BRIDGE_KBPC, laserLine1 = shortPart.substringBefore("-").take(10))
        pn.startsWith("GBU") || pn.startsWith("GBJ") || pn.startsWith("KBU") || pn.startsWith("KBP") ||
            pn.startsWith("KBL") || pn.startsWith("DB107") || pn.startsWith("MB6S") || pkg == "BRIDGE-4" ->
            ComponentVisualSpec(StudioKind.BRIDGE_INLINE, laserLine1 = shortPart.substringBefore("-").take(9), laserLine2 = "AC + - AC")
        pn.startsWith("ZENER") -> {
            val volt = Regex("[0-9.]+V").find(pn)?.value ?: "12V"
            val watt = Regex("[0-9.]+W").find(pn)?.value ?: "1W"
            ComponentVisualSpec(StudioKind.DIODE_ZENER, laserLine1 = volt, laserLine2 = watt)
        }
        cat.contains("DIODE") && pkg == "TO-220" ->
            ComponentVisualSpec(StudioKind.MOSFET_TO220, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = "SCHOTTKY")
        cat.contains("DIODE") ->
            ComponentVisualSpec(StudioKind.DIODE_AXIAL, laserLine1 = shortPart.substringBefore("-").take(9))

        // Optocouplers (exact 4/6/8 pins + exact part label!)
        pn.startsWith("PC817") || pn.startsWith("EL817") || pn.startsWith("LTV817") ||
            pn.startsWith("MOC30") || pn.startsWith("TLP") || pn.startsWith("6N137") -> {
            val pins = when {
                pn.startsWith("PC817") || pn.startsWith("EL817") || pn.startsWith("LTV817") -> 2
                pn.startsWith("MOC30") -> 3
                else -> 4
            }
            ComponentVisualSpec(StudioKind.IC_OPTO, pinsPerSide = pins, laserLine1 = shortPart.substringBefore("-").take(8))
        }

        // Exact-pin-count SMD ICs (SOT-23-6 = 3 pins/side, SOP-8 = 4, SOP-16 = 8!)
        pkg.contains("SOT-23-6") || pn.startsWith("OB2263") || pn.startsWith("SG6848") || pn.startsWith("LD7535") ->
            ComponentVisualSpec(StudioKind.IC_SMD, pinsPerSide = 3, laserLine1 = shortPart.substringBefore("-").take(8), laserLine2 = "6-PIN")
        pkg.startsWith("SOP-16") || (pn.startsWith("EG8010") && pkg.contains("SOP")) ->
            ComponentVisualSpec(StudioKind.IC_SMD, pinsPerSide = 8, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = "SOP-16")
        pkg.startsWith("SOP") || pkg.startsWith("SOIC") || pkg.startsWith("SOT-23") || pn.contains("SMD-SOP") || pn.startsWith("AMS1117") ->
            ComponentVisualSpec(StudioKind.IC_SMD, pinsPerSide = 4, laserLine1 = shortPart.substringBefore("-").take(9), laserLine2 = "SMD")

        // Power TO-247 / TO-3P IGBTs & Heavy Audio Transistors
        pkg == "TO-247" || pkg == "TO-3P" || pn.startsWith("2SC5200") || pn.startsWith("2SA1943") ||
            pn.startsWith("FGA") || pn.startsWith("IKW") || pn.startsWith("K40T") ||
            pn.startsWith("H20R") || pn.startsWith("IRFP") || pn.startsWith("20N60") ||
            pn.startsWith("40N60") || pn.startsWith("60N60") || pn.startsWith("G4PC") ->
            ComponentVisualSpec(StudioKind.IGBT_TO247, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = if (title.contains("IGBT")) "IGBT" else "POWER")

        // Small TO-92 Transistors & TL431
        pkg == "TO-92" || pn.startsWith("BC54") || pn.startsWith("BC55") || pn.startsWith("2N2222") ||
            pn.startsWith("2N390") || pn.startsWith("C945") || pn.startsWith("A1015") ||
            pn.startsWith("S8050") || pn.startsWith("S8550") || pn.startsWith("TL431") ||
            pn.startsWith("MCR100") || pn.startsWith("2N7000") || pn.startsWith("BS170") ->
            ComponentVisualSpec(StudioKind.TRANSISTOR_TO92, laserLine1 = shortPart.substringBefore("-").take(8))

        // TO-126 medium power
        pkg == "TO-126" || pn.startsWith("BD13") || pn.startsWith("BD14") || pn.startsWith("D882") || pn.startsWith("B772") ->
            ComponentVisualSpec(StudioKind.TRANSISTOR_TO126, laserLine1 = shortPart.substringBefore("-").take(8))

        // TO-220 MOSFETs, Regulators, Triacs & Medium Transistors
        cat.contains("MOSFET") || pkg == "TO-220" || pn.startsWith("IRF") || pn.startsWith("TIP") ||
            pn.startsWith("MJE") || pn.startsWith("BT13") || pn.startsWith("BTA") || pn.startsWith("BT151") ||
            pn.startsWith("780") || pn.startsWith("781") || pn.startsWith("782") ||
            pn.startsWith("790") || pn.startsWith("791") || pn.startsWith("LM317") ||
            pn.startsWith("LM338") || pn.startsWith("12N65") ->
            ComponentVisualSpec(StudioKind.MOSFET_TO220, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = when {
                pn.startsWith("78") || pn.startsWith("79") || pn.startsWith("LM3") -> "REG"
                pn.startsWith("BT") -> "TRIAC"
                pn.startsWith("TIP") || pn.startsWith("MJE") -> "BJT"
                else -> "G D S"
            })

        // Exact-pin-count DIP ICs (DIP-8 = 4/side, DIP-14 = 7/side, DIP-16 = 8/side!)
        pkg.contains("DIP-16") || pn.startsWith("SG3525") || pn.startsWith("KA3525") ||
            pn.startsWith("TL494") || pn.startsWith("KA7500") || pn.startsWith("EG8010") ||
            pn.startsWith("PIC16F877") ->
            ComponentVisualSpec(StudioKind.IC_DIP, pinsPerSide = 8, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = "DIP-16")
        pkg.contains("DIP-14") || pn.startsWith("IR2110") || pn.startsWith("IR2113") ||
            pn.startsWith("LM324") || pn.startsWith("LM339") || pn.startsWith("TL074") ->
            ComponentVisualSpec(StudioKind.IC_DIP, pinsPerSide = 7, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = "DIP-14")
        else ->
            ComponentVisualSpec(StudioKind.IC_DIP, pinsPerSide = 4, laserLine1 = shortPart.substringBefore("-").take(10), laserLine2 = "DIP-8")
    }
}

/** Unique single-subject photo for the 12 Category cards (zero part-number confusion). */
fun studioPhotoForCategoryName(categoryName: String): Int {
    val cat = categoryName.uppercase(Locale.US)
    return when {
        cat.contains("SMPS") -> R.drawable.img_sku_ic_dip8_1798011273783
        cat.contains("MOSFET") -> R.drawable.img_sku_mosfet_to220
        cat.contains("MPPT") -> R.drawable.img_sku_inductor_toroid
        cat.contains("UPS") -> R.drawable.img_sku_module_egs002
        cat.contains("BATTERY") -> R.drawable.img_sku_bridge_kbpc
        cat.contains("RESISTOR") -> R.drawable.img_sku_res_metal_blue
        cat.contains("CAPACITOR") -> R.drawable.img_sku_cap_electrolytic
        cat.contains("DIODE") -> R.drawable.img_sku_diode_zener
        cat.contains("TRANSISTOR") -> R.drawable.img_sku_igbt_to247
        cat.contains("CHOPPER") -> R.drawable.img_sku_chopper_ee
        cat.contains("RELAY") -> R.drawable.img_sku_relay_blue
        cat.contains("TOOL") -> R.drawable.img_sku_tool_multimeter
        else -> R.drawable.img_sku_ic_dip16
    }
}

/** Deterministic EIA 4-band resistor colors computed from real resistance value. */
private fun resistorBandsFor(partNumber: String): List<Color> {
    val eia = arrayOf(
        Color(0xFF1A1A1A), // 0 Black
        Color(0xFF7C3F00), // 1 Brown
        Color(0xFFDC2626), // 2 Red
        Color(0xFFEA580C), // 3 Orange
        Color(0xFFEAB308), // 4 Yellow
        Color(0xFF16A34A), // 5 Green
        Color(0xFF2563EB), // 6 Blue
        Color(0xFF7C3AED), // 7 Violet
        Color(0xFF6B7280), // 8 Gray
        Color(0xFFF3F4F6)  // 9 White
    )
    val gold = Color(0xFFD97706)
    val silver = Color(0xFF94A3B8)
    val token = partNumber.substringBefore(" ").uppercase(Locale.US)
    val num = Regex("[0-9.]+").find(token)?.value?.toDoubleOrNull() ?: 10.0
    val ohms = when {
        token.contains("M") -> num * 1_000_000.0
        token.contains("K") -> num * 1_000.0
        else -> num
    }.coerceAtLeast(0.05)

    var scaled = ohms
    var exp = 0
    while (scaled >= 100.0 && exp < 9) { scaled /= 10.0; exp++ }
    while (scaled < 10.0 && exp > -2) { scaled *= 10.0; exp-- }
    val digits = scaled.roundToInt().coerceIn(10, 99)
    val multColor = when (exp) {
        -2 -> silver
        -1 -> gold
        else -> eia[exp.coerceIn(0, 9)]
    }
    return listOf(eia[digits / 10], eia[digits % 10], multColor, gold)
}

/** Deterministic 3-digit SMD EIA marking (e.g. 10K -> "103", 470R -> "471", 1K -> "102"). */
private fun resistorSmdCode(partNumber: String): String {
    val token = partNumber.substringBefore(" ").uppercase(Locale.US)
    val num = Regex("[0-9.]+").find(token)?.value?.toDoubleOrNull() ?: return "103"
    val ohms = when {
        token.contains("M") -> num * 1_000_000.0
        token.contains("K") -> num * 1_000.0
        else -> num
    }.coerceAtLeast(0.1)
    if (ohms < 10.0) {
        val s = String.format(Locale.US, "%.1f", ohms).replace(".", "R")
        return s.removeSuffix("R0").take(4)
    }
    var scaled = ohms
    var exp = 0
    while (scaled >= 100.0 && exp < 8) { scaled /= 10.0; exp++ }
    val digits = scaled.roundToInt().coerceIn(10, 99)
    return "$digits$exp"
}

@Composable
private fun ComponentStudioCanvas(
    component: ComponentEntity,
    spec: ComponentVisualSpec,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val resBands = remember(component.partNumber, spec.kind) {
        if (spec.kind == StudioKind.RES_AXIAL) resistorBandsFor(component.partNumber) else emptyList()
    }
    val isMetalFilm = remember(component.partNumber, component.title) {
        val pn = component.partNumber.uppercase(Locale.US)
        MetalFilmRegex.containsMatchIn(pn) || component.title.contains("Metal", true)
    }
    val capVoltage = remember(component.partNumber) {
        Regex("\\d+").findAll(component.partNumber).lastOrNull()?.value?.toIntOrNull() ?: 50
    }
    val isX2Cap = remember(component.partNumber) {
        component.partNumber.contains("X2", true) || component.partNumber.contains("275VAC", true)
    }
    val isMylar = remember(component.partNumber) {
        component.partNumber.contains("MYLAR", true)
    }
    val isMov = remember(component.partNumber) {
        component.partNumber.startsWith("MOV", true)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Soft studio cyclorama lighting backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(StudioCenter, StudioEdge),
                center = Offset(cx, cy * 0.85f),
                radius = maxOf(w, h) * 0.78f
            )
        )

        // Subtle studio floor contact shadow
        drawOval(
            color = ShadowSoft,
            topLeft = Offset(w * 0.20f, h * 0.84f),
            size = Size(w * 0.60f, h * 0.09f)
        )

        fun drawEtched(
            text: String,
            centerX: Float,
            centerY: Float,
            fontSizeSp: Float,
            color: Color = LaserInk,
            bold: Boolean = true,
            maxW: Float = w * 0.70f
        ) {
            if (text.isBlank()) return
            val measured = textMeasurer.measure(
                text = text,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSizeSp.sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                    color = color
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (measured.size.width > maxW && fontSizeSp > 6f) {
                drawEtched(text, centerX, centerY, fontSizeSp * (maxW / measured.size.width) * 0.96f, color, bold, maxW)
                return
            }
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(centerX - measured.size.width / 2f, centerY - measured.size.height / 2f)
            )
        }

        when (spec.kind) {
            StudioKind.IC_DIP, StudioKind.IC_OPTO -> {
                val pins = spec.pinsPerSide.coerceIn(2, 8)
                val bodyW = w * (if (pins >= 7) 0.70f else 0.56f)
                val bodyH = h * (if (pins >= 7) 0.40f else 0.46f)
                val bx = cx - bodyW / 2f
                val by = cy - bodyH / 2f - h * 0.02f
                val pinStep = bodyW / (pins + 0.6f)
                val firstX = bx + pinStep * 0.8f
                // Draw pins on BOTH top and bottom sides
                for (i in 0 until pins) {
                    val px = firstX + i * pinStep
                    val pw = (pinStep * 0.34f).coerceAtMost(w * 0.055f)
                    // Upper leads
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PinLight, PinMid, PinDark)),
                        topLeft = Offset(px - pw / 2f, by - h * 0.11f),
                        size = Size(pw, h * 0.12f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    // Lower leads (longer for 3D depth)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PinLight, PinMid, PinDark)),
                        topLeft = Offset(px - pw / 2f, by + bodyH - h * 0.01f),
                        size = Size(pw, h * 0.16f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                // Epoxy body 3D bevel
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(bx, by),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawRoundRect(
                    color = Color(0xFF475569).copy(alpha = 0.5f),
                    topLeft = Offset(bx + 1f, by + 1f),
                    size = Size(bodyW - 2f, bodyH * 0.38f),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                )
                // Pin-1 notch & dot
                drawCircle(StudioEdge, radius = w * 0.035f, center = Offset(bx, cy - h * 0.02f))
                drawCircle(Color(0xFF94A3B8), radius = w * 0.02f, center = Offset(bx + bodyW * 0.12f, by + bodyH * 0.24f))
                drawEtched(spec.laserLine1, cx + w * 0.02f, cy - h * 0.055f, (w * 0.046f).coerceIn(7f, 14f), maxW = bodyW * 0.80f)
                if (spec.laserLine2.isNotBlank()) {
                    drawEtched(spec.laserLine2, cx + w * 0.02f, cy + h * 0.055f, (w * 0.032f).coerceIn(6f, 10f), Color(0xFF94A3B8), bold = false, maxW = bodyW * 0.72f)
                }
            }

            StudioKind.IC_SMD -> {
                val pins = spec.pinsPerSide.coerceIn(3, 8)
                val bodyW = w * (if (pins >= 7) 0.68f else 0.50f)
                val bodyH = h * (if (pins >= 7) 0.34f else 0.42f)
                val bx = cx - bodyW / 2f
                val by = cy - bodyH / 2f
                val pinStep = bodyW / (pins + 0.5f)
                val firstX = bx + pinStep * 0.75f
                for (i in 0 until pins) {
                    val px = firstX + i * pinStep
                    val pw = (pinStep * 0.38f).coerceAtMost(w * 0.06f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PinLight, PinMid)),
                        topLeft = Offset(px - pw / 2f, by - h * 0.13f),
                        size = Size(pw, h * 0.15f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PinMid, PinLight, PinDark)),
                        topLeft = Offset(px - pw / 2f, by + bodyH - h * 0.02f),
                        size = Size(pw, h * 0.15f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(bx, by),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawCircle(BykeaGreen, radius = w * 0.024f, center = Offset(bx + bodyW * 0.13f, by + bodyH * 0.25f))
                drawEtched(spec.laserLine1, cx, cy - h * 0.045f, (w * 0.044f).coerceIn(7f, 13f), maxW = bodyW * 0.80f)
                drawEtched(spec.laserLine2, cx, cy + h * 0.055f, (w * 0.030f).coerceIn(6f, 10f), Color(0xFF94A3B8), bold = false, maxW = bodyW * 0.72f)
            }

            StudioKind.MOSFET_TO220, StudioKind.IGBT_TO247 -> {
                val isWide = spec.kind == StudioKind.IGBT_TO247
                val bw = w * (if (isWide) 0.56f else 0.44f)
                val bx = cx - bw / 2f
                // Brushed silver mounting tab
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFF94A3B8))),
                    topLeft = Offset(bx + bw * 0.03f, h * 0.08f),
                    size = Size(bw * 0.94f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
                // Screw hole
                drawCircle(StudioCenter, radius = w * 0.068f, center = Offset(cx, h * 0.19f))
                drawCircle(PinDark.copy(alpha = 0.35f), radius = w * 0.068f, center = Offset(cx, h * 0.19f), style = Stroke(width = 2f))
                // 3 straight metallic legs
                listOf(-0.30f, 0f, 0.30f).forEach { frac ->
                    val lx = cx + bw * frac
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PinMid, PinLight, PinDark)),
                        topLeft = Offset(lx - w * 0.022f, h * 0.62f),
                        size = Size(w * 0.044f, h * 0.26f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                // Epoxy body
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(bx, h * 0.26f),
                    size = Size(bw, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.41f, (w * 0.044f).coerceIn(7f, 13f), maxW = bw * 0.86f)
                drawEtched(spec.laserLine2, cx, h * 0.53f, (w * 0.030f).coerceIn(6f, 10f), Color(0xFF94A3B8), bold = false, maxW = bw * 0.78f)
            }

            StudioKind.TRANSISTOR_TO92 -> {
                listOf(-0.14f, 0f, 0.14f).forEach { frac ->
                    val lx = cx + w * frac
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PinMid, PinLight, PinDark)),
                        topLeft = Offset(lx - w * 0.016f, h * 0.52f),
                        size = Size(w * 0.032f, h * 0.36f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(w * 0.26f, h * 0.16f),
                    size = Size(w * 0.48f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.38f, (w * 0.046f).coerceIn(7f, 13f), maxW = w * 0.42f)
            }

            StudioKind.TRANSISTOR_TO126 -> {
                listOf(-0.13f, 0f, 0.13f).forEach { frac ->
                    val lx = cx + w * frac
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PinMid, PinLight, PinDark)),
                        topLeft = Offset(lx - w * 0.018f, h * 0.56f),
                        size = Size(w * 0.036f, h * 0.31f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(w * 0.29f, h * 0.18f),
                    size = Size(w * 0.42f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
                drawCircle(StudioEdge, radius = w * 0.042f, center = Offset(cx, h * 0.27f))
                drawEtched(spec.laserLine1, cx, h * 0.43f, (w * 0.044f).coerceIn(7f, 12f), maxW = w * 0.36f)
            }

            StudioKind.RES_AXIAL -> {
                drawLine(PinMid, Offset(w * 0.05f, cy), Offset(w * 0.95f, cy), strokeWidth = h * 0.036f, cap = StrokeCap.Round)
                drawLine(PinLight, Offset(w * 0.05f, cy - 1.5f), Offset(w * 0.95f, cy - 1.5f), strokeWidth = h * 0.012f, cap = StrokeCap.Round)
                val bodyBrush = if (isMetalFilm) {
                    Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF1E3A8A)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFF3DDB3), Color(0xFFD9B277), Color(0xFFB58A4A)))
                }
                val bx = w * 0.20f; val by = cy - h * 0.13f; val bw = w * 0.60f; val bh = h * 0.26f
                drawRoundRect(bodyBrush, Offset(bx, by), Size(bw, bh), CornerRadius(bh * 0.46f, bh * 0.46f))
                listOf(0.29f, 0.41f, 0.53f, 0.67f).forEachIndexed { idx, frac ->
                    drawRect(resBands.getOrElse(idx) { Color.Black }, Offset(w * frac, by), Size(w * 0.052f, bh))
                }
                drawEtched(spec.laserLine1, cx, h * 0.75f, (w * 0.042f).coerceIn(7f, 12f), DarkCharcoal, maxW = w * 0.76f)
            }

            StudioKind.RES_CEMENT -> {
                drawLine(PinMid, Offset(w * 0.04f, cy), Offset(w * 0.96f, cy), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFFE2E8F0))),
                    topLeft = Offset(w * 0.14f, h * 0.28f),
                    size = Size(w * 0.72f, h * 0.44f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(w * 0.14f, h * 0.28f),
                    size = Size(w * 0.72f, h * 0.44f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.5f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.45f, (w * 0.048f).coerceIn(7f, 14f), Color(0xFF1E293B), maxW = w * 0.62f)
                drawEtched(spec.laserLine2, cx, h * 0.58f, (w * 0.032f).coerceIn(6f, 10f), MutedGray, bold = false, maxW = w * 0.50f)
            }

            StudioKind.RES_SMD -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(PinLight, PinMid, PinDark)),
                    topLeft = Offset(w * 0.14f, h * 0.30f),
                    size = Size(w * 0.72f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawRect(EpoxyDeep, Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.40f))
                drawEtched(spec.laserLine1, cx, cy, (w * 0.075f).coerceIn(10f, 22f), CrispWhite, maxW = w * 0.42f)
                drawEtched("SMD", cx, h * 0.79f, (w * 0.032f).coerceIn(6f, 10f), MutedGray, bold = false)
            }

            StudioKind.CAP_ELECTROLYTIC -> {
                listOf(-0.12f, 0.12f).forEach { frac ->
                    drawLine(PinMid, Offset(cx + w * frac, h * 0.70f), Offset(cx + w * frac, h * 0.89f), strokeWidth = w * 0.038f, cap = StrokeCap.Round)
                }
                val canColors = when {
                    capVoltage >= 400 -> listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF022C22))
                    capVoltage >= 100 -> listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF0F172A))
                    else -> listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF020617))
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(canColors),
                    topLeft = Offset(w * 0.22f, h * 0.15f),
                    size = Size(w * 0.56f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                // Polarity stripe
                drawRect(Color(0xFFE2E8F0).copy(alpha = 0.82f), Offset(w * 0.65f, h * 0.16f), Size(w * 0.08f, h * 0.56f))
                // Metallic top vent
                drawOval(
                    brush = Brush.horizontalGradient(listOf(PinDark, PinLight, PinMid)),
                    topLeft = Offset(w * 0.23f, h * 0.11f),
                    size = Size(w * 0.54f, h * 0.12f)
                )
                drawEtched(spec.laserLine1, cx - w * 0.04f, h * 0.40f, (w * 0.052f).coerceIn(7f, 15f), CrispWhite, maxW = w * 0.38f)
                drawEtched(spec.laserLine2, cx - w * 0.04f, h * 0.54f, (w * 0.046f).coerceIn(7f, 13f), Color(0xFFBBF7D0), maxW = w * 0.36f)
            }

            StudioKind.CAP_SMD_ECAP -> {
                drawRoundRect(EpoxyDeep, Offset(w * 0.18f, h * 0.42f), Size(w * 0.64f, h * 0.34f), CornerRadius(6f, 6f))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF64748B))),
                    topLeft = Offset(w * 0.24f, h * 0.16f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawArc(EpoxyDeep, 180f, 180f, true, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.12f))
                drawEtched(spec.laserLine1, cx, h * 0.40f, (w * 0.046f).coerceIn(7f, 13f), EpoxyDeep, maxW = w * 0.44f)
                drawEtched(spec.laserLine2, cx, h * 0.52f, (w * 0.040f).coerceIn(6f, 11f), PinDark, maxW = w * 0.40f)
            }

            StudioKind.CAP_BOX_FILM -> {
                listOf(-0.20f, 0.20f).forEach { frac ->
                    drawLine(PinMid, Offset(cx + w * frac, h * 0.66f), Offset(cx + w * frac, h * 0.89f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
                }
                val boxBrush = when {
                    isX2Cap -> Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEAB308)))
                    isMylar -> Brush.verticalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626)))
                    else -> Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB)))
                }
                val inkColor = if (isX2Cap) Color(0xFF1F2937) else CrispWhite
                drawRoundRect(boxBrush, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.52f), CornerRadius(w * 0.03f, w * 0.03f))
                drawEtched(spec.laserLine1, cx, h * 0.37f, (w * 0.056f).coerceIn(8f, 16f), inkColor, maxW = w * 0.54f)
                drawEtched(spec.laserLine2, cx, h * 0.52f, (w * 0.040f).coerceIn(6f, 11f), inkColor, bold = false, maxW = w * 0.52f)
            }

            StudioKind.CAP_CERAMIC_DISC -> {
                listOf(-0.14f, 0.14f).forEach { frac ->
                    drawLine(Color(0xFFB45309), Offset(cx + w * frac, h * 0.62f), Offset(cx + w * frac, h * 0.90f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1))),
                    radius = w * 0.27f,
                    center = Offset(cx, h * 0.42f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.37f, (w * 0.054f).coerceIn(8f, 15f), Color(0xFFE0F2FE), maxW = w * 0.40f)
                drawEtched(spec.laserLine2, cx, h * 0.49f, (w * 0.040f).coerceIn(6f, 11f), Color(0xFFBAE6FD), bold = false, maxW = w * 0.36f)
            }

            StudioKind.DIODE_AXIAL -> {
                drawLine(PinMid, Offset(w * 0.05f, cy), Offset(w * 0.95f, cy), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(w * 0.22f, h * 0.32f),
                    size = Size(w * 0.56f, h * 0.36f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                // Crisp silver cathode ring
                drawRect(Color(0xFFE2E8F0), Offset(w * 0.66f, h * 0.32f), Size(w * 0.07f, h * 0.36f))
                drawEtched(spec.laserLine1, cx - w * 0.03f, cy, (w * 0.046f).coerceIn(7f, 13f), maxW = w * 0.38f)
            }

            StudioKind.DIODE_ZENER -> {
                drawLine(PinMid, Offset(w * 0.05f, cy), Offset(w * 0.95f, cy), strokeWidth = h * 0.036f, cap = StrokeCap.Round)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C), Color(0xFF9A3412))),
                    topLeft = Offset(w * 0.24f, h * 0.36f),
                    size = Size(w * 0.52f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawRect(Color(0xFF0F172A), Offset(w * 0.63f, h * 0.36f), Size(w * 0.075f, h * 0.28f))
                drawEtched("${spec.laserLine1} ${spec.laserLine2}", cx, h * 0.76f, (w * 0.044f).coerceIn(7f, 12f), DarkCharcoal)
            }

            StudioKind.BRIDGE_KBPC -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF1F5F9), Color(0xFF64748B))),
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawRoundRect(EpoxyDeep, Offset(w * 0.23f, h * 0.23f), Size(w * 0.54f, h * 0.54f), CornerRadius(w * 0.03f, w * 0.03f))
                drawCircle(StudioEdge, radius = w * 0.09f, center = Offset(cx, cy))
                drawCircle(PinDark, radius = w * 0.09f, center = Offset(cx, cy), style = Stroke(width = 3f))
                listOf(Offset(0.30f, 0.30f), Offset(0.70f, 0.30f), Offset(0.30f, 0.70f), Offset(0.70f, 0.70f)).forEach { pt ->
                    drawRoundRect(PinLight, Offset(w * pt.x - w * 0.04f, h * pt.y - h * 0.04f), Size(w * 0.08f, h * 0.08f), CornerRadius(3f, 3f))
                }
                drawEtched(spec.laserLine1, cx, h * 0.72f, (w * 0.038f).coerceIn(6f, 11f), CrispWhite, maxW = w * 0.48f)
            }

            StudioKind.BRIDGE_INLINE -> {
                listOf(-0.24f, -0.08f, 0.08f, 0.24f).forEach { frac ->
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PinMid, PinLight, PinDark)),
                        topLeft = Offset(cx + w * frac - w * 0.018f, h * 0.58f),
                        size = Size(w * 0.036f, h * 0.30f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(EpoxyTop, EpoxyMid, EpoxyDeep)),
                    topLeft = Offset(w * 0.16f, h * 0.20f),
                    size = Size(w * 0.68f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawCircle(StudioEdge, radius = w * 0.055f, center = Offset(cx, h * 0.20f))
                drawEtched(spec.laserLine1, cx, h * 0.38f, (w * 0.052f).coerceIn(8f, 15f), maxW = w * 0.58f)
                drawEtched(spec.laserLine2, cx, h * 0.51f, (w * 0.034f).coerceIn(6f, 10f), Color(0xFF94A3B8), bold = false, maxW = w * 0.56f)
            }

            StudioKind.CHOPPER_EE -> {
                drawRoundRect(EpoxyMid, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.60f), CornerRadius(w * 0.04f, w * 0.04f))
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEAB308), Color(0xFFCA8A04))),
                    topLeft = Offset(w * 0.28f, h * 0.26f),
                    size = Size(w * 0.44f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
                listOf(0.28f, 0.42f, 0.58f, 0.72f).forEach { fx ->
                    drawLine(PinMid, Offset(w * fx, h * 0.78f), Offset(w * fx, h * 0.88f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
                }
                drawEtched(spec.laserLine1, cx, h * 0.43f, (w * 0.054f).coerceIn(8f, 15f), Color(0xFF1E293B), maxW = w * 0.38f)
                drawEtched(spec.laserLine2, cx, h * 0.56f, (w * 0.032f).coerceIn(6f, 10f), Color(0xFF713F12), bold = false)
            }

            StudioKind.INDUCTOR_TOROID -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF166534), Color(0xFF14532D))),
                    radius = w * 0.27f,
                    center = Offset(cx, h * 0.44f),
                    style = Stroke(width = w * 0.14f)
                )
                for (deg in 0 until 360 step 22) {
                    val rad = Math.toRadians(deg.toDouble())
                    drawLine(
                        color = if (deg % 44 == 0) Color(0xFFF59E0B) else Color(0xFFB45309),
                        start = Offset(cx + cos(rad).toFloat() * w * 0.18f, h * 0.44f + sin(rad).toFloat() * w * 0.18f),
                        end = Offset(cx + cos(rad).toFloat() * w * 0.35f, h * 0.44f + sin(rad).toFloat() * w * 0.35f),
                        strokeWidth = w * 0.038f,
                        cap = StrokeCap.Round
                    )
                }
                drawEtched("${spec.laserLine1} ${spec.laserLine2}", cx, h * 0.80f, (w * 0.044f).coerceIn(7f, 13f), DarkCharcoal, maxW = w * 0.78f)
            }

            StudioKind.RELAY_CUBE -> {
                listOf(0.28f, 0.50f, 0.72f).forEach { fx ->
                    drawLine(PinMid, Offset(w * fx, h * 0.72f), Offset(w * fx, h * 0.88f), strokeWidth = w * 0.042f, cap = StrokeCap.Round)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1))),
                    topLeft = Offset(w * 0.19f, h * 0.18f),
                    size = Size(w * 0.62f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.38f, (w * 0.056f).coerceIn(8f, 16f), CrispWhite, maxW = w * 0.54f)
                drawEtched(spec.laserLine2, cx, h * 0.54f, (w * 0.036f).coerceIn(6f, 11f), Color(0xFFE0F2FE), bold = false)
            }

            StudioKind.DISC_NTC_MOV -> {
                listOf(-0.14f, 0.14f).forEach { frac ->
                    drawLine(PinMid, Offset(cx + w * frac, h * 0.62f), Offset(cx + w * frac, h * 0.90f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
                }
                val discColors = if (isMov) {
                    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                } else {
                    listOf(Color(0xFF1F2937), Color(0xFF064E3B))
                }
                drawCircle(Brush.radialGradient(discColors), radius = w * 0.27f, center = Offset(cx, h * 0.42f))
                drawEtched(spec.laserLine1, cx, h * 0.42f, (w * 0.042f).coerceIn(6f, 12f), CrispWhite, maxW = w * 0.44f)
            }

            StudioKind.CRYSTAL_HC49 -> {
                listOf(-0.14f, 0.14f).forEach { frac ->
                    drawLine(PinMid, Offset(cx + w * frac, h * 0.64f), Offset(cx + w * frac, h * 0.90f), strokeWidth = w * 0.034f, cap = StrokeCap.Round)
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF94A3B8))),
                    topLeft = Offset(w * 0.24f, h * 0.20f),
                    size = Size(w * 0.52f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                )
                drawRoundRect(
                    color = PinDark.copy(alpha = 0.5f),
                    topLeft = Offset(w * 0.20f, h * 0.62f),
                    size = Size(w * 0.60f, h * 0.055f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawEtched(spec.laserLine1, cx, h * 0.43f, (w * 0.046f).coerceIn(7f, 13f), EpoxyDeep, maxW = w * 0.44f)
            }

            StudioKind.FUSE_GLASS -> {
                // Transparent glass body + nickel end caps + filament
                drawRoundRect(
                    color = Color(0xFFE0F2FE).copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.18f, h * 0.36f),
                    size = Size(w * 0.64f, h * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(w * 0.18f, h * 0.36f),
                    size = Size(w * 0.64f, h * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2f)
                )
                drawLine(PinDark, Offset(w * 0.26f, cy), Offset(w * 0.74f, cy), strokeWidth = 2.5f)
                listOf(0.10f, 0.72f).forEach { fx ->
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PinLight, PinMid, PinDark)),
                        topLeft = Offset(w * fx, h * 0.34f),
                        size = Size(w * 0.18f, h * 0.32f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                drawEtched(spec.laserLine1, cx, h * 0.75f, (w * 0.046f).coerceIn(7f, 13f), DarkCharcoal, maxW = w * 0.70f)
            }

            StudioKind.PHOTO_REAL -> Unit
        }
    }
}

/**
 * Clean square product visual used across List cards, Cart,
 * Partner Restock, Staff Queue, and Owner Catalog screens.
 */
@Composable
fun ComponentThumbnail(
    component: ComponentEntity,
    size: Dp = 72.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spec = remember(component.id, component.partNumber, component.packageType, component.category) {
        resolveSpec(component)
    }
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val cornerRadius = if (size >= 76.dp) 16.dp else 12.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = StudioCenter,
        border = BorderStroke(1.dp, CardBorderGray),
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .then(clickMod)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                component.photoUri.isNotBlank() -> AsyncImage(
                    model = component.photoUri,
                    contentDescription = component.partNumber,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                spec.kind == StudioKind.PHOTO_REAL && spec.photoResId != null -> Image(
                    painter = painterResource(id = spec.photoResId),
                    contentDescription = component.partNumber,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                else -> ComponentStudioCanvas(
                    component = component,
                    spec = spec,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Wide flagship product visual used inside the 2-column Storefront Grid cards.
 * Real uploaded photos always win; otherwise renders an exact laser-marked,
 * exact-pin-count studio diagram so zero cards ever show a wrong part number or pin count.
 */
@Composable
fun ComponentProductImage(
    component: ComponentEntity,
    modifier: Modifier = Modifier,
    showStockBadge: Boolean = true
) {
    val spec = remember(component.id, component.partNumber, component.packageType, component.category) {
        resolveSpec(component)
    }
    val hasUploadedPhoto = component.photoUri.isNotBlank()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.06f)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioCenter)
    ) {
        when {
            hasUploadedPhoto -> AsyncImage(
                model = component.photoUri,
                contentDescription = component.partNumber,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            spec.kind == StudioKind.PHOTO_REAL && spec.photoResId != null -> Image(
                painter = painterResource(id = spec.photoResId),
                contentDescription = component.partNumber,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> ComponentStudioCanvas(
                component = component,
                spec = spec,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Exact package badge top-left
        if (component.packageType.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CrispWhite.copy(alpha = 0.94f),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
            ) {
                Text(
                    text = component.packageType.take(9),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = BrandMono,
                        fontWeight = FontWeight.Bold,
                        color = DarkCharcoal
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Stock dot pill top-right
        if (showStockBadge) {
            val isAvail = component.inStock
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isAvail) CrispWhite.copy(alpha = 0.94f) else StatusDangerBg.copy(alpha = 0.96f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isAvail) BykeaGreen else StatusDanger)
                    )
                    Text(
                        text = if (isAvail) "Stock" else "Out",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAvail) DeepEmerald else StatusDanger
                        )
                    )
                }
            }
        }

        // Honest subtle corner label when displaying an exact package diagram vs uploaded real photo
        if (hasUploadedPhoto) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = DeepEmerald.copy(alpha = 0.86f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = "Real Photo",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, color = CrispWhite),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun ComponentDetailPictureDialog(
    component: ComponentEntity,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val spec = remember(component.id, component.partNumber, component.packageType, component.category) {
        resolveSpec(component)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            component.partNumber,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = BrandMono,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            component.category,
                            style = MaterialTheme.typography.labelSmall.copy(color = DeepEmerald),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioCenter,
                    border = BorderStroke(1.dp, CardBorderGray),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                ) {
                    when {
                        component.photoUri.isNotBlank() -> AsyncImage(
                            model = component.photoUri,
                            contentDescription = "${component.partNumber} photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        spec.kind == StudioKind.PHOTO_REAL && spec.photoResId != null -> Image(
                            painter = painterResource(id = spec.photoResId),
                            contentDescription = "${component.partNumber} photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> ComponentStudioCanvas(
                            component = component,
                            spec = spec,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (component.photoUri.isBlank() && spec.kind != StudioKind.PHOTO_REAL) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Exact package view for ${component.partNumber} • Owner can upload a live warehouse photo anytime in Catalog.",
                        style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    component.title,
                    style = MaterialTheme.typography.titleMedium.copy(color = DarkCharcoal)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    component.specs,
                    style = MaterialTheme.typography.bodySmall.copy(color = MutedGray)
                )
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(component.packageType, SoftLightGray, CharcoalSurface)
                    QualityBadge(component.qualityTag)
                    if (component.inStock) StatusBadge("In Stock", SoftMintSurface, DeepEmerald)
                    else StatusBadge("Out of Stock", StatusDangerBg, StatusDanger)
                }

                if (component.equivalentPart.isNotBlank() && component.equivalentPart != "-") {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusInfo.copy(alpha = 0.08f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = StatusInfo,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Equivalent: ${component.equivalentPart}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = StatusInfo,
                                    fontFamily = BrandMono
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Unit Price",
                            style = MaterialTheme.typography.labelSmall.copy(color = MutedGray)
                        )
                        Text(
                            formatPkr(component.pricePkr),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = DeepEmerald,
                                fontFamily = BrandMono,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Button(
                        onClick = { onAdd(); onDismiss() },
                        enabled = component.inStock,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BykeaGreen),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Cart")
                    }
                }
            }
        }
    }
}
