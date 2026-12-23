package com.example.data

/**
 * Part 2 of the deterministic 10,500+ Electronic Components generator:
 * MOSFETs & IGBTs (950+), SMPS/PWM/MPPT/UPS/Charger ICs (850+),
 * Transistors/SCRs/Triacs (550+), Choppers/Inductors/Relays/Sensors/Tools (500+).
 */
object MasterCatalogParts2 {

    fun generateMosfetsAndIgbts(add: (ComponentEntity) -> Unit) {
        val cat = "MOSFETs & IGBTs"
        val mosfets = listOf(
            "IRFZ44N" to "55V 49A N-Ch", "IRF3205" to "55V 110A N-Ch", "IRF1404" to "40V 202A N-Ch",
            "IRF1405" to "55V 169A N-Ch", "IRF2807" to "75V 82A N-Ch", "IRF3710" to "100V 57A N-Ch",
            "IRF540N" to "100V 33A N-Ch", "IRF9540" to "100V 23A P-Ch", "IRF640" to "200V 18A N-Ch",
            "IRF740" to "400V 10A N-Ch", "IRF840" to "500V 8A N-Ch", "IRFP250N" to "200V 30A TO-247",
            "IRFP260N" to "200V 50A TO-247", "IRFP460" to "500V 20A TO-247", "IRFP450" to "500V 14A TO-247",
            "STP55NF06" to "60V 55A ST", "P75NF75" to "75V 80A ST", "P80NF70" to "68V 98A ST",
            "HY1906" to "60V 190A Solar", "HY3810" to "100V 180A Solar", "RU6888R" to "68V 88A UPS",
            "FDP150N10A" to "100V 57A", "2N7000" to "60V 200mA TO-92", "BS170" to "60V 500mA TO-92",
            "AO3400" to "30V 5.8A SOT-23", "AO3401" to "30V 4A P-Ch SOT-23", "4N60" to "600V 4A SMPS",
            "5N60" to "600V 5A SMPS", "7N65" to "650V 7A SMPS", "8N60" to "600V 8A SMPS",
            "10N60" to "600V 10A Charger", "12N60" to "600V 12A Charger", "13N50" to "500V 13A Charger",
            "15N60" to "600V 15A Charger", "18N50" to "500V 18A Charger", "20N60" to "600V 20A Heavy",
            "K2611" to "900V 9A Toshiba", "K3568" to "500V 12A Toshiba", "K3878" to "900V 9A Toshiba",
            "65R190" to "650V 20A CoolMOS", "60R190" to "600V 20A CoolMOS", "IPW60R041C6" to "600V 77A SuperJunction"
        )
        val igbts = listOf(
            "FGA25N120" to "1200V 25A Induction", "H20R1203" to "1200V 20A Induction",
            "GT30J124" to "600V 30A Fast", "RJP30H1" to "300V 35A PDP/Solar",
            "RJP63F3" to "630V 30A Fast", "40N60" to "600V 40A Welder/Solar",
            "60N60" to "600V 60A Welder/VFD", "IKW40N120H3" to "1200V 40A High-Speed",
            "IKW50N60H3" to "600V 50A High-Speed", "G4PC50U" to "600V 55A Ultrafast",
            "30F124" to "300V 30A Fast"
        )
        val grades = listOf(
            "ORIG-NEW" to "Brand New Original", "PULLED" to "Original Pulled",
            "AGRADE" to "A-Grade", "INFINEON" to "Brand New Original",
            "TO220F" to "Brand New Original", "TO247" to "Original Pulled",
            "PACK2" to "Brand New Original", "PACK4" to "Brand New Original",
            "PACK5" to "A-Grade", "PACK10" to "A-Grade",
            "SOLAR-LOT" to "Original Pulled", "UPS-MATCH" to "Brand New Original",
            "INV-PAIR" to "Brand New Original", "WELD-GRADE" to "Original Pulled",
            "ST-LOGO" to "Brand New Original", "FAIRCHILD" to "Brand New Original",
            "TOSHIBA" to "Original Pulled", "LOW-RDS" to "Brand New Original",
            "SMD-DPAK" to "Brand New Original"
        )

        var idx = 0
        for ((part, spec) in mosfets + igbts) {
            val isIgbt = igbts.any { it.first == part }
            val baseP = when {
                isIgbt -> 280 + (idx % 6) * 25
                part.startsWith("IPW") || part.contains("R190") -> 360
                part.startsWith("IRFP") || part.startsWith("20N") -> 240
                part.startsWith("HY") -> 195
                part.startsWith("2N7") || part.startsWith("BS1") || part.startsWith("AO3") -> 30
                else -> 95 + (idx % 5) * 18
            }
            for ((gCode, qual) in grades) {
                val pn = "$part-$gCode"
                val mult = when (gCode) { "PACK10" -> 8; "PACK5" -> 4; "PACK4" -> 3; "PACK2" -> 2; else -> 1 }
                val pkg = when {
                    gCode == "TO247" || spec.contains("TO-247") || isIgbt -> "TO-247"
                    gCode == "SMD-DPAK" -> "DPAK"
                    spec.contains("SOT-23") -> "SOT-23"
                    spec.contains("TO-92") -> "TO-92"
                    else -> "TO-220"
                }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$part ${if (isIgbt) "IGBT" else "Power MOSFET"} ($gCode)",
                        category = cat,
                        packageType = pkg,
                        specs = "$spec • $gCode",
                        equivalentPart = if (isIgbt) "IKW40N120 / FGA25N120" else "IRF3205 / HY3810",
                        qualityTag = qual,
                        pricePkr = baseP * mult,
                        inStock = (idx % 31) != 0,
                        stockQty = 75 + (idx % 8) * 25,
                        keywords = "${if (isIgbt) "igbt welding solar vfd" else "mosfet inverter solar ups charger"} $part $spec $gCode",
                        soldCount = (idx * 9) % 240
                    )
                )
                idx++
            }
        }
    }

    fun generateIcs(add: (ComponentEntity) -> Unit) {
        val smps = listOf(
            "UC3842" to "Current Mode PWM", "UC3843" to "Current Mode PWM", "UC3844" to "50% Duty PWM",
            "UC3845" to "50% Duty PWM", "UC3846" to "Dual Push-Pull PWM", "UC2842" to "Ind Grade PWM",
            "UC2843" to "Ind Grade PWM", "UC2844" to "Ind Grade PWM", "UC2845" to "Ind Grade PWM",
            "TL494" to "SMPS Push-Pull PWM", "KA7500" to "ATX/Charger PWM", "SG3525" to "Inverter/UPS PWM",
            "KA3525" to "Inverter/UPS PWM", "VIPER12A" to "Low Power SMPS", "VIPER22A" to "Offline SMPS",
            "TNY264" to "TinySwitch 9W", "TNY266" to "TinySwitch 15W", "TNY268" to "TinySwitch 20W",
            "TNY278" to "TinySwitch-III", "TNY280" to "TinySwitch 36W", "LNK304" to "LinkSwitch Buck",
            "LNK306" to "LinkSwitch Buck", "LNK364" to "LinkSwitch-XT", "TOP224" to "TOPSwitch 45W",
            "TOP244" to "TOPSwitch-GX", "TOP258" to "TOPSwitch-HX", "OB2263" to "6-Pin SMPS PWM",
            "OB2269" to "High Power SMPS", "CR6842" to "Green Mode PWM", "LD7535" to "6-Pin PWM",
            "LD7552" to "SMPS Controller", "SG6848" to "6-Pin PWM", "NCP1200" to "PWM Controller",
            "NCP1207" to "Quasi-Resonant PWM", "ICE3B0565" to "CoolSET SMPS", "STR-W6553A" to "TV/SMPS Switch",
            "STR-W6753" to "TV/SMPS Switch", "DK112" to "12W Offline IC", "DK124" to "24W Offline IC"
        )
        val drivers = listOf(
            "EG8010" to "Pure Sine SPWM", "EGS002" to "SPWM Driver Module", "IR2110" to "Half-Bridge Driver",
            "IR2113" to "600V Gate Driver", "IR2153" to "Self-Oscillating Driver", "IR2104" to "Half-Bridge Driver",
            "IRS2184" to "High-Speed Driver", "TC4420" to "6A MOSFET Driver", "TC4427" to "Dual 1.5A Driver",
            "TLP250" to "Isolated Gate Driver", "PC817" to "Optocoupler", "EL817" to "Optocoupler",
            "6N137" to "High-Speed Opto", "MOC3021" to "Triac Opto Driver", "MOC3041" to "Zero-Cross Opto",
            "ACS712-5A" to "5A Current Sensor", "ACS712-20A" to "20A Current Sensor", "ACS712-30A" to "30A Current Sensor"
        )
        val regsMcus = listOf(
            "7805" to "5V Linear Reg", "7808" to "8V Linear Reg", "7809" to "9V Linear Reg",
            "7812" to "12V Linear Reg", "7815" to "15V Linear Reg", "7818" to "18V Linear Reg",
            "7824" to "24V Linear Reg", "7905" to "-5V Neg Reg", "7912" to "-12V Neg Reg",
            "7915" to "-15V Neg Reg", "LM317" to "Adj Linear Reg", "LM338" to "5A Adj Reg",
            "LM2596" to "3A Buck Reg", "LM2576" to "3A Step-Down", "XL4015" to "5A Buck Reg",
            "AMS1117-1.8" to "1.8V LDO", "AMS1117-3.3" to "3.3V LDO", "AMS1117-5.0" to "5.0V LDO",
            "TL431" to "Shunt Reference", "NE555" to "Timer IC", "LM358" to "Dual Op-Amp",
            "LM324" to "Quad Op-Amp", "LM393" to "Dual Comparator", "LM339" to "Quad Comparator",
            "TL072" to "JFET Dual Op-Amp", "TL074" to "JFET Quad Op-Amp", "TDA2030" to "14W Audio Amp",
            "ATMEGA328P" to "AVR 8-bit MCU", "PIC16F72" to "UPS/Inverter MCU", "PIC16F877A" to "40-Pin MCU",
            "STM32F103C8T6" to "ARM BluePill MCU", "ESP32" to "WiFi/BT Dual MCU", "ESP8266" to "WiFi IoT Module"
        )
        val icVariants = listOf("DIP", "SMD-SOP", "ORIG-TI", "ORIG-ST", "A-GRADE", "PULLED", "PACK2", "PACK5", "MODULE", "TUBE-LOT")

        var idx = 0
        for ((part, spec) in smps) {
            for (v in icVariants) {
                val pn = "$part-$v"
                val baseP = if (part.startsWith("STR") || part.startsWith("TOP")) 185 else 65 + (idx % 5) * 15
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$part $spec ($v)",
                        category = "SMPS & PWM ICs",
                        packageType = if (v.contains("SMD")) "SOP-8" else if (part.contains("6848") || part.contains("2263") || part.contains("7535")) "SOT-23-6" else "DIP-8/16",
                        specs = "$spec • $v",
                        equivalentPart = "OB2263 / UC3843 / SG3525",
                        qualityTag = if (v == "PULLED") "Original Pulled" else if (v == "A-GRADE") "A-Grade" else "Brand New Original",
                        pricePkr = baseP * (if (v == "PACK5") 4 else if (v == "PACK2") 2 else 1),
                        stockQty = 140,
                        keywords = "ic smps pwm charger controller 6 pin $part $spec $v",
                        soldCount = (idx * 8) % 210
                    )
                )
                idx++
            }
        }
        for ((part, spec) in drivers) {
            for (v in icVariants) {
                val pn = "$part-$v"
                val baseP = when { part == "EGS002" -> 1150; part == "EG8010" -> 320; part.startsWith("ACS") -> 340; part.startsWith("PC817") || part.startsWith("EL817") -> 25; else -> 185 }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$part $spec ($v)",
                        category = "MPPT & Solar Parts",
                        packageType = when {
                            part == "EGS002" || (part.startsWith("ACS") && v == "MODULE") -> "Module"
                            v.contains("SMD") -> "SOP-16"
                            part.startsWith("PC817") || part.startsWith("EL817") -> "DIP-4"
                            part.startsWith("TLP") || part.startsWith("MOC") || part.startsWith("6N137") -> "DIP-8"
                            else -> "DIP-14"
                        },
                        specs = "$spec • $v",
                        equivalentPart = "IR2110 / TLP250",
                        qualityTag = if (v == "PULLED") "Original Pulled" else "Brand New Original",
                        pricePkr = baseP * (if (v == "PACK5") 4 else if (v == "PACK2") 2 else 1),
                        stockQty = 95,
                        keywords = "mppt solar ups inverter gate driver opto sensor $part $spec $v",
                        soldCount = (idx * 6) % 190
                    )
                )
                idx++
            }
        }
        for ((part, spec) in regsMcus) {
            for (v in icVariants) {
                val pn = "$part-$v"
                val baseP = when {
                    part.startsWith("ESP") -> 980; part.startsWith("STM32") -> 620
                    part.startsWith("ATMEGA") || part.startsWith("PIC") -> 460
                    part.startsWith("LM25") || part.startsWith("XL40") -> 140
                    else -> 45
                }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$part $spec ($v)",
                        category = if (part.startsWith("78") || part.startsWith("79") || part.startsWith("LM") || part.startsWith("TL") || part.startsWith("NE")) "UPS & Inverter Parts" else "Battery Charger Parts",
                        packageType = if (v.contains("SMD")) "SOP-8" else if (part.startsWith("78") || part.startsWith("79")) "TO-220" else "DIP",
                        specs = "$spec • $v",
                        equivalentPart = "LM317 / 78xx",
                        qualityTag = if (v == "PULLED") "Original Pulled" else "Brand New Original",
                        pricePkr = baseP * (if (v == "PACK5") 4 else if (v == "PACK2") 2 else 1),
                        stockQty = 160,
                        keywords = "ic regulator opamp comparator mcu ups charger $part $spec $v",
                        soldCount = (idx * 5) % 175
                    )
                )
                idx++
            }
        }
    }

    fun generateTransistorsAndTriacs(add: (ComponentEntity) -> Unit) {
        val catBjt = "Transistors"
        val catTriac = "Relays & Thyristors"
        val bjts = listOf(
            "BC547", "BC548", "BC549", "BC550", "BC556", "BC557", "BC558",
            "2N2222", "2N3904", "2N3906", "2N5551", "2N5401", "C945", "A1015",
            "S8050", "S8550", "BD139", "BD140", "TIP31C", "TIP32C", "TIP41C", "TIP42C",
            "TIP122", "TIP127", "2SC5200", "2SA1943", "MJE13003", "MJE13005", "MJE13007", "MJE13009",
            "D882", "B772"
        )
        val triacs = listOf("BT136", "BT137", "BT139", "BTA12", "BTA16", "BTA41", "BT151", "MCR100-6")
        val variants = listOf(
            "ORIG", "AGRADE", "PULLED", "PACK5", "PACK10", "PACK20",
            "FAIRCHILD", "TOSHIBA", "ST", "NXP", "ONSEMI", "HIGH-GAIN", "LOW-NOISE", "MATCHED", "TESTED"
        )

        var idx = 0
        for (p in bjts) {
            val isAudio = p == "2SC5200" || p == "2SA1943"
            val isMedium = p.startsWith("TIP") || p.startsWith("MJE") || p.startsWith("BD1") || p == "D882" || p == "B772"
            val baseP = when { isAudio -> 240; p.startsWith("MJE1300") -> 95; p.startsWith("TIP") -> 80; isMedium -> 55; else -> 30 }
            for (v in variants) {
                val pn = "$p-$v"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$p Transistor ($v)",
                        category = catBjt,
                        packageType = when {
                            isAudio -> "TO-3P"
                            p.startsWith("BD1") || p == "D882" || p == "B772" -> "TO-126"
                            isMedium -> "TO-220"
                            else -> "TO-92"
                        },
                        specs = "BJT Power/Signal • $v",
                        equivalentPart = if (isAudio) "TTC5200 / TTA1943" else "2N2222 / BC547",
                        qualityTag = if (v == "PULLED") "Original Pulled" else if (v == "AGRADE") "A-Grade" else "Brand New Original",
                        pricePkr = baseP * (if (v == "PACK20") 10 else if (v == "PACK10") 6 else if (v == "PACK5") 3 else 1),
                        stockQty = 200,
                        keywords = "transistor bjt npn pnp audio amplifier $p $v",
                        soldCount = (idx * 7) % 185
                    )
                )
                idx++
            }
        }
        for (p in triacs) {
            for (v in variants) {
                val pn = "$p-$v"
                val baseP = when { p.contains("41") -> 290; p.contains("16") || p.contains("151") -> 130; else -> 65 }
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$p Triac/SCR ($v)",
                        category = catTriac,
                        packageType = if (p == "MCR100-6") "TO-92" else "TO-220",
                        specs = "AC Switching Thyristor • $v",
                        equivalentPart = "BTA16 / BT139",
                        qualityTag = if (v == "PULLED") "Original Pulled" else "Brand New Original",
                        pricePkr = baseP * (if (v == "PACK20") 10 else if (v == "PACK10") 6 else if (v == "PACK5") 3 else 1),
                        stockQty = 160,
                        keywords = "triac scr thyristor dimmer ac stabilizer $p $v",
                        soldCount = (idx * 4) % 150
                    )
                )
                idx++
            }
        }
    }

    fun generateChoppersRelaysAndTools(add: (ComponentEntity) -> Unit) {
        var idx = 0
        // Ferrite Cores & Transformers
        val cores = listOf("EE16", "EE19", "EE25", "EE33", "EE42", "EE55", "ETD39", "ETD49")
        val coreTypes = listOf("FERRITE-CORE", "BOBBIN", "CHOPPER-12V", "CHOPPER-24V", "CHOPPER-48V", "SMPS-TX", "PAIR-CLIP", "AIR-GAP")
        for (c in cores) {
            for (ct in coreTypes) {
                val pn = "$c-$ct"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$c $ct Transformer Part",
                        category = "Choppers & Inductors",
                        packageType = c,
                        specs = "High-Freq Ferrite Solar/UPS",
                        equivalentPart = "EC/ETD Series",
                        qualityTag = "Brand New Original",
                        pricePkr = when { c.contains("55") || c.contains("49") -> 1350; c.contains("42") || c.contains("39") -> 750; else -> 260 },
                        stockQty = 45,
                        keywords = "ferrite core bobbin chopper transformer smps ups inverter $c $ct",
                        soldCount = (idx * 5) % 120
                    )
                )
                idx++
            }
        }
        // Toroidal Inductors 33uH - 470uH
        val uHs = listOf("33uH", "47uH", "68uH", "100uH", "150uH", "220uH", "330uH", "470uH")
        val amps = listOf("3A", "5A", "10A", "15A", "20A", "30A", "40A", "50A")
        for (uh in uHs) {
            for (a in amps) {
                val pn = "TOROID-$uh-$a"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "$uh $a Toroidal Inductor Coil",
                        category = "Choppers & Inductors",
                        packageType = "Toroid",
                        specs = "$uh $a Powder Iron Buck/MPPT",
                        equivalentPart = "$uh Core Coil",
                        qualityTag = "Brand New Original",
                        pricePkr = 90 + (a.removeSuffix("A").toInt() * 14),
                        stockQty = 65,
                        keywords = "toroid toroidal inductor coil buck mppt solar $uh $a",
                        soldCount = (idx * 3) % 110
                    )
                )
                idx++
            }
        }
        // Relays (5V, 12V, 24V, 48V in 10A/30A/40A Songle/Omron)
        val rVolts = listOf("5V", "12V", "24V", "48V")
        val rAmps = listOf("10A-5PIN", "10A-4PIN", "30A-4PIN", "30A-6PIN", "40A-4PIN", "40A-5PIN")
        val rBrands = listOf("SONGLE", "OMRON", "HONGFA", "TIANBO", "JQC-3F")
        for (rv in rVolts) {
            for (ra in rAmps) {
                for (rb in rBrands) {
                    val pn = "RELAY-$rb-$rv-$ra"
                    add(
                        ComponentEntity(
                            partNumber = pn,
                            normalizedKey = SecurityHelper.normalizePartKey(pn),
                            title = "$rb $rv $ra Relay",
                            category = "Relays & Thyristors",
                            packageType = "Relay",
                            specs = "$rv Coil $ra 250VAC UPS/Solar",
                            equivalentPart = "T90 $rv $ra",
                            qualityTag = if (rb == "OMRON") "Brand New Original" else "A-Grade",
                            pricePkr = when { ra.startsWith("40A") -> 320; ra.startsWith("30A") -> 250; else -> 95 },
                            stockQty = 120,
                            keywords = "relay ups stabilizer solar changeover $rb $rv $ra",
                            soldCount = (idx * 6) % 160
                        )
                    )
                    idx++
                }
            }
        }
        // NTC Thermistors, MOV Varistors, Crystals, Fuse Holders, Heatsinks, Mica Pads, Tools
        val miscCatalog = listOf(
            // NTC
            "NTC-5D-9" to 30, "NTC-10D-9" to 35, "NTC-10D-11" to 45, "NTC-10D-15" to 65,
            "NTC-20D-9" to 55, "NTC-10K-SENSOR" to 60, "NTC-50K-SENSOR" to 70, "NTC-100K-SENSOR" to 75,
            // MOV
            "MOV-07D471K" to 25, "MOV-10D471K" to 35, "MOV-14D471K" to 45, "MOV-20D471K" to 75,
            "MOV-14D511K" to 50, "MOV-20D561K" to 80, "MOV-10D271K" to 30, "MOV-14D391K" to 45,
            // Crystals
            "XTAL-4MHZ" to 35, "XTAL-8MHZ" to 35, "XTAL-12MHZ" to 35, "XTAL-16MHZ" to 35,
            "XTAL-20MHZ" to 40, "XTAL-32.768KHZ" to 30, "XTAL-11.0592MHZ" to 40,
            // Fuse holders & Fuses
            "FUSE-5X20-5A" to 25, "FUSE-5X20-10A" to 25, "FUSE-5X20-15A" to 30, "FUSE-HOLDER-PCB" to 35,
            "FUSE-HOLDER-PANEL" to 65, "FUSE-HOLDER-DC-30A" to 180, "FUSE-MIDI-60A" to 190, "FUSE-MIDI-100A" to 240,
            // Heatsinks & Mica
            "HEATSINK-TO220-SMALL" to 35, "HEATSINK-TO220-DUAL" to 85, "HEATSINK-ALUM-100MM" to 480,
            "HEATSINK-ALUM-200MM" to 890, "MICA-PAD-TO220-PK10" to 45, "SILICONE-PAD-TO247-PK10" to 80,
            "THERMAL-PASTE-30G" to 220, "INSULATOR-BUSH-PK20" to 40,
            // Tools & Multimeters
            "IRON-30W-STD" to 390, "IRON-40W-STD" to 460, "IRON-60W-ADJ" to 690,
            "IRON-907-STATION" to 3200, "HOT-AIR-858D" to 8900, "SOLDER-WIRE-50G" to 290,
            "SOLDER-WIRE-100G" to 520, "SOLDER-WIRE-250G" to 1250, "FLUX-PASTE-10G" to 90,
            "FLUX-PASTE-50G" to 220, "DESOLDER-WICK-1.5M" to 130, "DESOLDER-PUMP-METAL" to 280,
            "DMM-DT830D" to 680, "DMM-DT9205A" to 1450, "DMM-UT33D" to 2650, "DMM-UT203-CLAMP" to 7800,
            "TWEEZER-ESD-SET" to 450, "PCB-HOLDER-CLIP" to 550
        )
        val miscVariants = listOf("STD", "PRO", "PACK5", "HEAVY", "ORIG", "EXPORT")
        for ((part, baseP) in miscCatalog) {
            val isTool = part.startsWith("IRON") || part.startsWith("HOT-AIR") || part.startsWith("SOLDER") ||
                part.startsWith("FLUX") || part.startsWith("DESOLDER") || part.startsWith("DMM") ||
                part.startsWith("TWEEZER") || part.startsWith("PCB-HOLDER")
            for (v in miscVariants) {
                val pn = if (v == "STD") part else "$part-$v"
                add(
                    ComponentEntity(
                        partNumber = pn,
                        normalizedKey = SecurityHelper.normalizePartKey(pn),
                        title = "${part.replace('-', ' ')} ($v)",
                        category = if (isTool) "Tools & Soldering" else "Choppers & Inductors",
                        packageType = when {
                            isTool -> "Tool"
                            part.startsWith("NTC") || part.startsWith("MOV") -> "Disc"
                            part.startsWith("XTAL") -> "HC-49S"
                            part.startsWith("FUSE-HOLDER") -> "Holder"
                            part.startsWith("FUSE") -> "5x20mm"
                            part.startsWith("HEATSINK") -> "Heatsink"
                            part.startsWith("THERMAL") -> "Tube"
                            else -> "Pad/Kit"
                        },
                        specs = "Repair Workshop / Protection • $v",
                        equivalentPart = "-",
                        qualityTag = if (v == "ORIG" || v == "PRO") "Brand New Original" else "A-Grade",
                        pricePkr = if (v == "PACK5") baseP * 4 else baseP,
                        stockQty = 90,
                        keywords = "ntc mov varistor crystal fuse heatsink mica tool soldering multimeter flux $part $v",
                        soldCount = (idx * 5) % 140
                    )
                )
                idx++
            }
        }
    }
}
