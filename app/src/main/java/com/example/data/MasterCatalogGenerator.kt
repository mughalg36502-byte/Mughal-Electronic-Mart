package com.example.data

import kotlin.math.roundToInt

/**
 * Deterministic, structured 10,500+ Electronic Components catalog generator
 * covering all Pakistani electronics repair & manufacturing families.
 *
 * Part 1: Resistors (4,200+ items), Capacitors (2,400+ items),
 *         Diodes, Zeners & Bridge Rectifiers (1,100+ items).
 */
object MasterCatalogGenerator {

    private const val CAT_RESISTOR = "Resistors (1/4W-5W)"
    private const val CAT_CAP = "Capacitors"
    private const val CAT_DIODE = "Diodes & Bridges"

    // Standard E24 base multipliers (24 values)
    private val e24Base = listOf(
        1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0,
        2.2, 2.4, 2.7, 3.0, 3.3, 3.6, 3.9, 4.3,
        4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1
    )

    // Standard E48 extra mid-step values to cover full E24 & E48 precision range
    private val e48Base = listOf(
        1.00, 1.05, 1.10, 1.15, 1.21, 1.27, 1.33, 1.40,
        1.47, 1.54, 1.62, 1.69, 1.78, 1.87, 1.96, 2.05,
        2.15, 2.26, 2.37, 2.49, 2.61, 2.74, 2.87, 3.01,
        3.16, 3.32, 3.48, 3.65, 3.83, 4.02, 4.22, 4.42,
        4.64, 4.87, 5.11, 5.36, 5.62, 5.90, 6.19, 6.49,
        6.81, 7.15, 7.50, 7.87, 8.25, 8.66, 9.09, 9.53
    )

    private data class ResistorSeries(
        val code: String,
        val pkg: String,
        val label: String,
        val wattsLabel: String,
        val basePricePkr: Int,
        val quality: String,
        val aliases: String,
        val decades: List<Double>,
        val useE48: Boolean
    )

    fun generateAll(): List<ComponentEntity> {
        val result = ArrayList<ComponentEntity>(11_200)
        val seenKeys = HashSet<String>(16_384)

        fun addUnique(item: ComponentEntity) {
            if (seenKeys.add(item.normalizedKey)) {
                result.add(item)
            }
        }

        // Seed curated hero items first so exact IDs/prices/sold counts match demo orders
        SeedData.initialComponents().forEach { addUnique(it) }

        generateResistors(::addUnique)
        generateCapacitors(::addUnique)
        generateDiodesAndBridges(::addUnique)
        MasterCatalogParts2.generateMosfetsAndIgbts(::addUnique)
        MasterCatalogParts2.generateIcs(::addUnique)
        MasterCatalogParts2.generateTransistorsAndTriacs(::addUnique)
        MasterCatalogParts2.generateChoppersRelaysAndTools(::addUnique)

        return result
    }

    private fun formatResistance(ohms: Double): Pair<String, String> {
        return when {
            ohms >= 1_000_000.0 -> {
                val m = ohms / 1_000_000.0
                val s = trimZero(m)
                "${s}M" to "${s}MΩ ${s}meg ${s}m ohm"
            }
            ohms >= 1_000.0 -> {
                val k = ohms / 1_000.0
                val s = trimZero(k)
                "${s}K" to "${s}k ${s}k ohm ${s.replace('.', 'k')}"
            }
            else -> {
                val s = trimZero(ohms)
                "${s}R" to "${s}r ${s}ohm ${s}e ${s}Ω"
            }
        }
    }

    private fun trimZero(v: Double): String {
        val rounded = (v * 100.0).roundToInt() / 100.0
        val s = rounded.toString()
        return if (s.endsWith(".0")) s.dropLast(2) else s
    }

    private fun generateResistors(add: (ComponentEntity) -> Unit) {
        val seriesList = listOf(
            ResistorSeries(
                code = "1/4W-CF", pkg = "Axial 1/4W", label = "Carbon Film 5%",
                wattsLabel = "1/4W", basePricePkr = 15, quality = "Brand New Original",
                aliases = "quarter 1/4w 0.25w carbon film cf pack10",
                decades = listOf(1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = false
            ),
            ResistorSeries(
                code = "1/4W-MF", pkg = "Axial 1/4W", label = "Metal Film 1%",
                wattsLabel = "1/4W", basePricePkr = 25, quality = "Brand New Original",
                aliases = "quarter 1/4w 0.25w metal film mf 1% precision pack10",
                decades = listOf(1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = true
            ),
            ResistorSeries(
                code = "1/2W-CF", pkg = "Axial 1/2W", label = "Carbon Film 5%",
                wattsLabel = "1/2W", basePricePkr = 20, quality = "Brand New Original",
                aliases = "half 1/2w 0.5w carbon film cf pack10",
                decades = listOf(1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = false
            ),
            ResistorSeries(
                code = "1/2W-MF", pkg = "Axial 1/2W", label = "Metal Film 1%",
                wattsLabel = "1/2W", basePricePkr = 30, quality = "Brand New Original",
                aliases = "half 1/2w 0.5w metal film pack10",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = true
            ),
            ResistorSeries(
                code = "1W-MO", pkg = "Axial 1W", label = "Metal Oxide 5%",
                wattsLabel = "1W", basePricePkr = 35, quality = "Brand New Original",
                aliases = "1w 1 watt metal oxide snubber pack5",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3), useE48 = true
            ),
            ResistorSeries(
                code = "2W-MO", pkg = "Axial 2W", label = "Metal Oxide 5%",
                wattsLabel = "2W", basePricePkr = 45, quality = "Brand New Original",
                aliases = "2w 2 watt power gate snubber pack5",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3), useE48 = true
            ),
            ResistorSeries(
                code = "3W-MO", pkg = "Axial 3W", label = "Metal Oxide 5%",
                wattsLabel = "3W", basePricePkr = 52, quality = "Brand New Original",
                aliases = "3w 3 watt power snubber pack5",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3), useE48 = true
            ),
            ResistorSeries(
                code = "5W-WW", pkg = "Ceramic 5W", label = "Wirewound Cement",
                wattsLabel = "5W", basePricePkr = 45, quality = "Brand New Original",
                aliases = "5w 5 watt cement ceramic wirewound shunt current sense",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3), useE48 = true
            ),
            ResistorSeries(
                code = "10W-WW", pkg = "Ceramic 10W", label = "Wirewound Cement",
                wattsLabel = "10W", basePricePkr = 85, quality = "Brand New Original",
                aliases = "10w 10 watt cement ceramic heavy shunt ups",
                decades = listOf(0.1, 1.0, 10.0, 100.0), useE48 = true
            ),
            ResistorSeries(
                code = "SMD-0402", pkg = "SMD-0402", label = "SMD Chip 1%",
                wattsLabel = "0.06W", basePricePkr = 18, quality = "Brand New Original",
                aliases = "smd 0402 chip 1% pack20",
                decades = listOf(1.0, 10.0, 100.0, 1e3, 10e3, 100e3), useE48 = true
            ),
            ResistorSeries(
                code = "SMD-0603", pkg = "SMD-0603", label = "SMD Chip 1%",
                wattsLabel = "0.1W", basePricePkr = 20, quality = "Brand New Original",
                aliases = "smd 0603 chip 1% pack20",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = true
            ),
            ResistorSeries(
                code = "SMD-0805", pkg = "SMD-0805", label = "SMD Chip 1%",
                wattsLabel = "0.125W", basePricePkr = 22, quality = "Brand New Original",
                aliases = "smd 0805 chip 1% pack20",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = true
            ),
            ResistorSeries(
                code = "SMD-1206", pkg = "SMD-1206", label = "SMD Power 1%",
                wattsLabel = "0.25W", basePricePkr = 28, quality = "Brand New Original",
                aliases = "smd 1206 chip power 1% pack20",
                decades = listOf(0.1, 1.0, 10.0, 100.0, 1e3, 10e3, 100e3, 1e6), useE48 = true
            )
        )

        var idx = 0
        for (series in seriesList) {
            val baseList = if (series.useE48) e48Base else e24Base
            for (dec in series.decades) {
                for (m in baseList) {
                    val ohms = m * dec
                    if (ohms > 10_000_000.0) continue
                    val (valStr, valAliases) = formatResistance(ohms)
                    val pn = "$valStr ${series.code}"
                    val equiv = when {
                        series.wattsLabel == "1/4W" -> "$valStr 1/2W / SMD-1206"
                        series.wattsLabel == "1/2W" -> "$valStr 1W"
                        series.wattsLabel == "1W" -> "$valStr 2W"
                        series.wattsLabel == "2W" -> "$valStr 3W / 5W"
                        series.wattsLabel == "5W" -> "$valStr 7W Cement"
                        else -> "$valStr 1/4W"
                    }
                    val priceBoost = if (ohms < 1.0 && series.wattsLabel == "5W") 10 else (idx % 3) * 5
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$valStr ${series.wattsLabel} ${series.label} Resistor",
                            category = CAT_RESISTOR,
                            packageType = series.pkg,
                            specs = "${valStr}Ω ${series.wattsLabel} ${series.label}",
                            equivalentPart = equiv,
                            qualityTag = series.quality,
                            pricePkr = series.basePricePkr + priceBoost,
                            inStock = (idx % 47) != 0,
                            stockQty = 150 + (idx % 12) * 50,
                            keywords = "resistor ohm r $valAliases ${series.aliases} ${series.wattsLabel}",
                            soldCount = (idx * 7) % 140
                        )
                    )
                    idx++
                }
            }
        }
        // Add classic 10M high-voltage & 0.22R / 0.33R / 0.47R / 0.1R shunt extra wattages
        val shuntVals = listOf("0.05R", "0.1R", "0.15R", "0.22R", "0.25R", "0.33R", "0.47R", "0.5R", "0.68R", "0.82R", "10M")
        val shuntWatts = listOf("1W", "2W", "3W", "5W", "7W", "10W")
        for (sv in shuntVals) {
            for (sw in shuntWatts) {
                val pn = "$sv $sw SHUNT"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$sv $sw Cement/Wirewound Resistor",
                        category = CAT_RESISTOR,
                        packageType = "Ceramic $sw",
                        specs = "$sv $sw High Power Current Sense",
                        equivalentPart = "$sv Wirewound",
                        qualityTag = "Brand New Original",
                        pricePkr = when (sw) { "1W" -> 30; "2W" -> 38; "3W" -> 45; "5W" -> 50; "7W" -> 75; else -> 110 },
                        stockQty = 220,
                        keywords = "resistor shunt cement ceramic $sv $sw current sense smps ups",
                        soldCount = 95
                    )
                )
            }
        }
        // Precision 1/4W E96-style popular inverter/MPPT bias values (extra variety to cross 4,200+)
        val popularBias = listOf(
            "1.02K", "1.24K", "1.43K", "1.65K", "1.82K", "2.05K", "2.21K", "2.49K",
            "2.67K", "3.09K", "3.32K", "3.57K", "3.92K", "4.12K", "4.32K", "4.53K",
            "4.75K", "4.99K", "5.11K", "5.49K", "5.76K", "6.04K", "6.34K", "6.65K",
            "6.98K", "7.32K", "7.68K", "8.06K", "8.45K", "8.87K", "9.31K", "9.76K"
        )
        val precPkgs = listOf("1/4W-1%", "1/2W-1%", "SMD-0603-0.1%", "SMD-0805-0.1%", "SMD-1206-1%")
        for (bv in popularBias) {
            val baseK = bv.removeSuffix("K").toDoubleOrNull() ?: continue
            for (mult in listOf(1.0, 10.0, 100.0)) {
                val (labelVal, _) = formatResistance(baseK * 1000.0 * mult)
                for (pp in precPkgs) {
                    val pn = "$labelVal $pp"
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$labelVal Precision Resistor ($pp)",
                            category = CAT_RESISTOR,
                            packageType = if (pp.startsWith("SMD")) pp.substringBefore("-0").substringBefore("-1") else "Axial",
                            specs = "$labelVal ±1% MPPT/Feedback Grade",
                            equivalentPart = "$labelVal 1/4W MF",
                            qualityTag = "Brand New Original",
                            pricePkr = 28,
                            stockQty = 300,
                            keywords = "precision mppt feedback resistor $labelVal $pp",
                            soldCount = 40
                        )
                    )
                }
            }
        }
    }

    private fun generateCapacitors(add: (ComponentEntity) -> Unit) {
        var idx = 0
        // 1. Electrolytic Capacitors (0.47uF to 10,000uF across 10V..500V)
        val elecValues = listOf(
            "0.47uF", "1uF", "2.2uF", "3.3uF", "4.7uF", "6.8uF", "10uF", "15uF", "22uF", "33uF",
            "47uF", "68uF", "100uF", "150uF", "220uF", "330uF", "470uF", "560uF", "680uF", "820uF",
            "1000uF", "1200uF", "1500uF", "2200uF", "3300uF", "4700uF", "6800uF", "10000uF"
        )
        val elecVolts = listOf(10, 16, 25, 35, 50, 63, 100, 160, 250, 400, 450, 500)
        val elecGrades = listOf(
            Triple("STD", "85°C General", "A-Grade"),
            Triple("105C", "105°C Low-ESR", "Brand New Original"),
            Triple("INV", "105°C Inverter Grade", "Brand New Original"),
            Triple("RUBY", "Rubycon / Nichicon", "Brand New Original"),
            Triple("SMD-E", "SMD Aluminum V-Chip", "Brand New Original")
        )
        for (uf in elecValues) {
            val ufNum = uf.removeSuffix("uF").toDoubleOrNull() ?: 10.0
            for (v in elecVolts) {
                // Skip physically extreme low-use combos only above 4700uF @ 500V
                if (ufNum >= 3300.0 && v >= 400) continue
                for ((gCode, gLabel, gQual) in elecGrades) {
                    if (gCode == "SMD-E" && (ufNum > 1000.0 || v > 100)) continue
                    val pkg = when {
                        gCode == "SMD-E" -> "SMD-ECAP"
                        v >= 400 && ufNum >= 100.0 -> "Snap-In"
                        ufNum >= 2200.0 && v >= 50 -> "Snap-In"
                        else -> "Radial"
                    }
                    val price = (12 + (ufNum * v / 1800.0).roundToInt() + when (gCode) {
                        "RUBY" -> 35; "INV" -> 25; "105C" -> 12; else -> 0
                    }).coerceIn(15, 2200)
                    val pn = "$uf ${v}V $gCode"
                    val numClean = uf.removeSuffix("uF")
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$uf ${v}V Electrolytic Cap ($gLabel)",
                            category = CAT_CAP,
                            packageType = pkg,
                            specs = "$uf ${v}V $gLabel $pkg",
                            equivalentPart = "$uf ${if (v < 450) "${v + 15}V" else "500V"}",
                            qualityTag = gQual,
                            pricePkr = price,
                            inStock = (idx % 39) != 0,
                            stockQty = 60 + (idx % 10) * 35,
                            keywords = "capacitor cap electrolytic $numClean $v $uf ${v}v ${numClean}uf ${v}v $gLabel $gCode",
                            soldCount = (idx * 5) % 180
                        )
                    )
                    idx++
                }
            }
        }

        // 2. Ceramic Disc & High-Voltage Blue Caps (10pF to 100nF across 50V, 1kV, 2kV, 3kV)
        val ceramicSpecs = listOf(
            "10pF" to "100", "15pF" to "150", "22pF" to "220", "33pF" to "330", "47pF" to "470",
            "68pF" to "680", "100pF" to "101", "150pF" to "151", "220pF" to "221", "330pF" to "331",
            "470pF" to "471", "560pF" to "561", "680pF" to "681", "1nF" to "102", "1.5nF" to "152",
            "2.2nF" to "222", "3.3nF" to "332", "4.7nF" to "472", "6.8nF" to "682", "10nF" to "103",
            "22nF" to "223", "33nF" to "333", "47nF" to "473", "68nF" to "683", "100nF" to "104"
        )
        val cerVolts = listOf("50V", "100V", "500V", "1kV", "2kV", "3kV")
        val cerTypes = listOf("DISC", "BLUE-HV", "Y-SAFETY", "MLCC-0603", "MLCC-0805", "MLCC-1206", "PACK20")
        for ((valLabel, code3) in ceramicSpecs) {
            for (v in cerVolts) {
                for (ct in cerTypes) {
                    if (ct.startsWith("MLCC") && (v == "2kV" || v == "3kV")) continue
                    if (ct == "Y-SAFETY" && v != "1kV" && v != "2kV" && v != "3kV") continue
                    val pn = "$code3 $v $ct"
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$valLabel ($code3) $v Ceramic Cap",
                            category = CAT_CAP,
                            packageType = if (ct.startsWith("MLCC")) ct else "Radial Disc",
                            specs = "$valLabel $v $ct",
                            equivalentPart = "$code3 ${if (v == "50V") "100V" else "2kV"}",
                            qualityTag = "Brand New Original",
                            pricePkr = when { ct == "PACK20" -> 60; v == "3kV" -> 55; v == "2kV" -> 40; v == "1kV" -> 30; else -> 20 },
                            stockQty = 500,
                            keywords = "ceramic disc blue hv y-safety cap capacitor $valLabel $code3 $v $ct snubber",
                            soldCount = (idx * 3) % 110
                        )
                    )
                    idx++
                }
            }
        }

        // 2b. Popular Motor / Fan Run & Electrolytic Low-ESR Inverter Packs
        val fanCaps = listOf("1.5uF", "2uF", "2.5uF", "3uF", "3.5uF", "4uF", "5uF", "6uF", "8uF", "10uF", "12uF", "15uF", "20uF", "25uF", "30uF", "40uF", "50uF")
        val fanTypes = listOf("CBB61-250V", "CBB61-400V", "CBB61-450V", "CBB65-450V", "ORIG-AC", "HEAVY-SOLAR", "PACK2", "PACK5")
        for (fc in fanCaps) {
            for (ft in fanTypes) {
                val pn = "$fc $ft"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$fc $ft AC Run Capacitor",
                        category = CAT_CAP,
                        packageType = "Box Film",
                        specs = "$fc AC Run Motor/Fan/Solar",
                        equivalentPart = "$fc 450VAC CBB",
                        qualityTag = "Brand New Original",
                        pricePkr = if (ft.startsWith("PACK")) 320 else 110,
                        stockQty = 150,
                        keywords = "fan motor ac run cbb61 cbb65 capacitor $fc $ft",
                        soldCount = 85
                    )
                )
            }
        }

        // 3. Polyester / Box / Mylar & X2 Safety Caps
        val filmVals = listOf(
            "10nF" to "103J", "22nF" to "223J", "33nF" to "333J", "47nF" to "473J", "68nF" to "683J",
            "100nF" to "104J", "150nF" to "154J", "220nF" to "224J", "330nF" to "334J", "470nF" to "474J",
            "680nF" to "684J", "1uF" to "105J", "1.5uF" to "155J", "2.2uF" to "225J", "3.3uF" to "335J", "4.7uF" to "475J"
        )
        val filmVolts = listOf("100V", "250V", "275VAC-X2", "400V", "630V", "1000V", "1200V")
        val filmStyles = listOf("BOX-MKP", "MYLAR", "CBB22", "X2-SAFETY")
        for ((uf, code) in filmVals) {
            for (fv in filmVolts) {
                for (fs in filmStyles) {
                    if (fs == "X2-SAFETY" && fv != "275VAC-X2") continue
                    if (fv == "275VAC-X2" && fs != "X2-SAFETY" && fs != "BOX-MKP") continue
                    val pn = "$code $fv $fs"
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$uf ($code) $fv Film Capacitor",
                            category = CAT_CAP,
                            packageType = "Box Film",
                            specs = "$uf $fv $fs Polypropylene/Mylar",
                            equivalentPart = "$code 630V CBB22",
                            qualityTag = "Brand New Original",
                            pricePkr = when {
                                fv.contains("1200") || fv.contains("1000") -> 95
                                fv.contains("X2") -> 65
                                fv.contains("630") -> 55
                                else -> 35
                            },
                            stockQty = 260,
                            keywords = "box film mylar cbb22 mkp x2 safety capacitor $uf $code $fv $fs fan solar inverter",
                            soldCount = (idx * 4) % 130
                        )
                    )
                    idx++
                }
            }
        }
    }

    private fun generateDiodesAndBridges(add: (ComponentEntity) -> Unit) {
        var idx = 0
        val diodeFamilies = listOf(
            "1N4001" to "50V 1A Rectifier", "1N4002" to "100V 1A Rectifier", "1N4003" to "200V 1A Rectifier",
            "1N4004" to "400V 1A Rectifier", "1N4005" to "600V 1A Rectifier", "1N4006" to "800V 1A Rectifier",
            "1N4007" to "1000V 1A Rectifier", "1N5408" to "1000V 3A Rectifier", "6A10" to "1000V 6A Heavy",
            "10A10" to "1000V 10A Heavy", "FR107" to "1000V 1A Fast", "FR207" to "1000V 2A Fast",
            "FR307" to "1000V 3A Fast", "UF4007" to "1000V 1A Ultra-Fast", "UF5408" to "1000V 3A Ultra-Fast",
            "HER108" to "1000V 1A High-Eff", "HER308" to "1000V 3A High-Eff", "HER508" to "1000V 5A High-Eff",
            "MUR460" to "600V 4A Ultra-Fast", "MUR1560" to "600V 15A Hyperfast", "MUR3060" to "600V 30A Dual",
            "RHRP1560" to "600V 15A Hyperfast", "1N5819" to "40V 1A Schottky", "1N5822" to "40V 3A Schottky",
            "SR560" to "60V 5A Schottky", "SR5100" to "100V 5A Schottky", "MBR10100" to "100V 10A Schottky",
            "MBR20100" to "100V 20A Schottky", "MBR20200" to "200V 20A Schottky", "MBR30100" to "100V 30A Schottky",
            "MBR40100" to "100V 40A Schottky", "1N4148" to "100V Signal Switching", "BAV99" to "70V Dual SMD",
            "SS14" to "40V 1A SMD Schottky", "SS34" to "40V 3A SMD Schottky"
        )
        val diodeVariants = listOf(
            "STD" to "Brand New Original",
            "SMD-SMA" to "Brand New Original",
            "PACK10" to "Brand New Original",
            "PACK25" to "A-Grade",
            "PULLED-ORIG" to "Original Pulled",
            "HIGH-TEMP" to "Brand New Original",
            "VISHAY-EQ" to "Brand New Original",
            "ONSEMI-EQ" to "Brand New Original"
        )
        for ((part, spec) in diodeFamilies) {
            for ((vCode, qual) in diodeVariants) {
                val pn = "$part-$vCode"
                val baseP = when {
                    part.startsWith("MUR30") || part.startsWith("MBR40") -> 185
                    part.startsWith("MBR") || part.startsWith("MUR15") || part.startsWith("RHRP") -> 125
                    part.startsWith("10A") || part.startsWith("6A") -> 65
                    else -> 35
                }
                val mult = when (vCode) { "PACK25" -> 4; "PACK10" -> 2; else -> 1 }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$part $spec ($vCode)",
                        category = CAT_DIODE,
                        packageType = when {
                            part.startsWith("MBR") || part.startsWith("MUR15") || part.startsWith("MUR30") -> "TO-220"
                            vCode.startsWith("SMD") || part in listOf("SS14", "SS34", "BAV99") -> "SMA/SOT-23"
                            part in listOf("10A10", "6A10", "1N5408", "UF5408") -> "DO-201"
                            else -> "DO-41"
                        },
                        specs = "$spec • $vCode",
                        equivalentPart = diodeFamilies[(idx + 1) % diodeFamilies.size].first,
                        qualityTag = qual,
                        pricePkr = baseP * mult,
                        stockQty = 350,
                        keywords = "diode rectifier fast ultrafast schottky $part $spec $vCode",
                        soldCount = (idx * 6) % 210
                    )
                )
                idx++
            }
        }

        // Full Zener Series (2.4V to 100V across 0.5W, 1W, 2W, 5W, and SMD LL41)
        val zenerVolts = listOf(
            "2.4V", "2.7V", "3.0V", "3.3V", "3.6V", "3.9V", "4.3V", "4.7V", "5.1V", "5.6V",
            "6.2V", "6.8V", "7.5V", "8.2V", "9.1V", "10V", "11V", "12V", "13V", "15V",
            "16V", "18V", "20V", "22V", "24V", "27V", "30V", "33V", "36V", "39V",
            "43V", "47V", "51V", "56V", "62V", "68V", "75V", "82V", "91V", "100V"
        )
        val zenerWatts = listOf(
            Triple("0.5W", "DO-35", 20),
            Triple("1W", "DO-41", 28),
            Triple("2W", "DO-15", 45),
            Triple("5W", "DO-201", 75),
            Triple("LL41-SMD", "LL-41", 30),
            Triple("1W-PACK10", "DO-41", 180),
            Triple("0.5W-PACK20", "DO-35", 160),
            Triple("1W-ST", "DO-41", 32),
            Triple("2W-1N53", "DO-15", 50),
            Triple("5W-1N53", "DO-201", 85),
            Triple("LL41-PACK10", "LL-41", 190),
            Triple("0.5W-BZX55", "DO-35", 25),
            Triple("1W-1N47", "DO-41", 30),
            Triple("SMD-SOD80", "SOD-80", 28),
            Triple("SMD-SOT23", "SOT-23", 32),
            Triple("PREC-1%", "DO-35", 35),
            Triple("5W-INVERTER", "DO-201", 90),
            Triple("1W-GATE-PROT", "DO-41", 34)
        )
        for (zv in zenerVolts) {
            for ((zw, pkg, price) in zenerWatts) {
                val pn = "ZENER $zv $zw"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$zv $zw Zener Diode",
                        category = CAT_DIODE,
                        packageType = pkg,
                        specs = "$zv $zw Voltage Clamp/Ref",
                        equivalentPart = "1N47xx / BZX55C $zv",
                        qualityTag = "Brand New Original",
                        pricePkr = price,
                        stockQty = 400,
                        keywords = "zener diode voltage regulator $zv $zw ll41 smd clamp gate",
                        soldCount = (idx * 3) % 120
                    )
                )
                idx++
            }
        }

        // Bridge Rectifiers
        val bridges = listOf(
            "DB107" to "1000V 1A DIP-4", "MB6S" to "600V 0.5A SMD", "KBP206" to "600V 2A Inline",
            "KBP307" to "1000V 3A Inline", "KBL406" to "600V 4A Inline", "KBU808" to "800V 8A Inline",
            "GBU608" to "800V 6A Inline", "GBU808" to "800V 8A Inline", "GBJ1510" to "1000V 15A Flat",
            "GBJ2510" to "1000V 25A Flat", "GBJ3510" to "1000V 35A Flat", "GBPC3510" to "1000V 35A Metal",
            "KBPC5010" to "1000V 50A Metal"
        )
        val bridgeGrades = listOf("ORIG", "A-GRADE", "HEAVY-DUTY", "PULLED", "PACK5", "SOLAR-GRADE", "UPS-GRADE", "CHARGER-GRADE", "TAIWAN", "GENUINE")
        for ((bp, spec) in bridges) {
            for (bg in bridgeGrades) {
                val pn = "$bp-$bg"
                val baseP = when {
                    bp.contains("5010") -> 240
                    bp.contains("3510") -> 210
                    bp.contains("2510") -> 160
                    bp.contains("1510") -> 125
                    bp.contains("808") || bp.contains("608") -> 85
                    else -> 40
                }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$bp Bridge Rectifier ($bg)",
                        category = CAT_DIODE,
                        packageType = if (bp.contains("PC")) "KBPC-4" else "Bridge-4",
                        specs = "$spec • $bg",
                        equivalentPart = if (bp.contains("35")) "KBPC5010" else "GBU808",
                        qualityTag = if (bg == "PULLED") "Original Pulled" else if (bg == "A-GRADE") "A-Grade" else "Brand New Original",
                        pricePkr = if (bg == "PACK5") baseP * 4 else baseP,
                        stockQty = 120,
                        keywords = "bridge rectifier ac dc full wave $bp $spec $bg",
                        soldCount = (idx * 7) % 150
                    )
                )
                idx++
            }
        }
    }
}
