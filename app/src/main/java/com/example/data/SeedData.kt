package com.example.data

object SeedData {
    private fun part(
        partNumber: String,
        title: String,
        category: String,
        packageType: String,
        specs: String,
        equivalentPart: String,
        qualityTag: String,
        pricePkr: Int,
        stockQty: Int = 80,
        keywords: String = "",
        soldCount: Int = 0,
        inStock: Boolean = true,
        approvalStatus: String = ApprovalStatus.APPROVED.name,
        submittedBy: String = "Main Mart"
    ): ComponentEntity = ComponentEntity(
        partNumber = partNumber,
        normalizedKey = SecurityHelper.normalizePartKey(partNumber),
        title = title,
        category = category,
        packageType = packageType,
        specs = specs,
        equivalentPart = equivalentPart,
        qualityTag = qualityTag,
        pricePkr = pricePkr,
        inStock = inStock,
        stockQty = stockQty,
        keywords = keywords,
        approvalStatus = approvalStatus,
        submittedBy = submittedBy,
        soldCount = soldCount
    )

    fun initialComponents(): List<ComponentEntity> = listOf(
        // 1. SMPS & PWM ICs
        part("SG3525A", "PWM Controller IC", "SMPS & PWM ICs", "DIP-16", "100Hz-400kHz Dual Push-Pull", "KA3525 / UC3525", "Brand New Original", 110, 200, "sg3525 inverter ups pwm 16 pin", 412),
        part("UC3843B", "Current Mode PWM IC", "SMPS & PWM ICs", "DIP-8", "8.4V Start / 500kHz SMPS", "KA3843 / OB2269", "Brand New Original", 65, 350, "uc3843 charger smps 8 pin pwm", 385),
        part("UC3842B", "SMPS Controller IC", "SMPS & PWM ICs", "DIP-8", "16V Start / Offline Supply", "KA3842 / 3842", "Brand New Original", 60, 260, "uc3842 smps power supply 8 pin", 210),
        part("TL494CN", "Switchmode PWM IC", "SMPS & PWM ICs", "DIP-16", "41V 200mA Push-Pull/Single", "KA7500B / DBL494", "Brand New Original", 95, 180, "tl494 atx ups inverter 16 pin", 270),
        part("KA7500B", "SMPS PWM Controller", "SMPS & PWM ICs", "DIP-16", "41V ATX & Charger PWM", "TL494 / DBL494", "A-Grade", 85, 140, "ka7500 7500b charger smps", 160),
        part("OB2263MP", "6-Pin SMPS PWM IC", "SMPS & PWM ICs", "SOT-23-6", "Low EMI Current Mode SMD", "SG6848 / LD7535", "Brand New Original", 55, 420, "6 pin smps pwm led adapter 2263", 330),
        part("OB2269CP", "Offline SMPS IC", "SMPS & PWM ICs", "DIP-8", "High Power Adapter 65W-120W", "OB2268 / SG6841", "Brand New Original", 90, 150, "ob2269 charger laptop adapter 8 pin", 190),
        part("TNY268PN", "TinySwitch Offline IC", "SMPS & PWM ICs", "DIP-8", "20W Standby Power Switch", "TNY267 / TNY278", "Brand New Original", 160, 110, "tny268 standby power supply ac dc", 125),
        part("LNK304PN", "LinkSwitch-TN IC", "SMPS & PWM ICs", "DIP-8", "Non-Isolated Buck/Flyback", "LNK306 / LNK302", "Brand New Original", 140, 130, "lnk304 ac fridge washing machine card", 145),
        part("EG8010", "Pure Sine Wave Driver", "SMPS & PWM ICs", "SOP-16", "SPWM Digital 50Hz/60Hz", "EGS002 Module", "Brand New Original", 320, 75, "eg8010 pure sine wave solar ups inverter", 265),

        // 2. MOSFETs & IGBTs
        part("IRFZ44N", "N-Channel Power MOSFET", "MOSFETs & IGBTs", "TO-220", "55V 49A 17.5mΩ Fast Switch", "IRF3205 / STP55NF06", "Brand New Original", 85, 500, "z44 irf z44 irfz44 mosfet inverter solar", 620),
        part("IRF3205", "Heavy Duty Power MOSFET", "MOSFETs & IGBTs", "TO-220", "55V 110A 8mΩ Ultra Low Rds", "IRF1404 / HY1906", "Brand New Original", 130, 320, "3205 irf3205 ups 12v solar inverter", 540),
        part("IRF1404", "High Current MOSFET", "MOSFETs & IGBTs", "TO-220", "40V 202A 4mΩ Inverter Grade", "HY3208 / IRF3205", "Original Pulled", 165, 190, "1404 ups inverter mosfet original", 240),
        part("IRF840", "High Voltage MOSFET", "MOSFETs & IGBTs", "TO-220", "500V 8A 0.85Ω SMPS", "SSS7N60 / 8N50", "Brand New Original", 110, 210, "840 500v smps charger mosfet", 180),
        part("HY4008", "Pure Sine Solar MOSFET", "MOSFETs & IGBTs", "TO-220", "80V 200A 2.9mΩ Inverter", "IRFB4110 / HY3810", "Original Pulled", 210, 120, "hy4008 solar inverter 24v 48v", 310),
        part("2SC5200", "Audio Power NPN Transistor", "MOSFETs & IGBTs", "TO-3P", "230V 15A 150W Toshiba", "TTC5200 / NJW0281", "Original Pulled", 240, 140, "c5200 5200 amplifier audio npn", 295),
        part("2SA1943", "Audio Power PNP Transistor", "MOSFETs & IGBTs", "TO-3P", "230V 15A 150W Toshiba", "TTA1943 / NJW0302", "Original Pulled", 240, 140, "a1943 1943 amplifier audio pnp", 280),
        part("RJP30H1", "PDP / Solar IGBT", "MOSFETs & IGBTs", "TO-220", "300V 35A Fast Switching", "RJP30H2 / GT30F124", "Original Pulled", 180, 95, "rjp30h1 igbt welder solar plasma", 150),
        part("FGA25N120", "Induction / Solar IGBT", "MOSFETs & IGBTs", "TO-3P", "1200V 25A ANTDR Inverter", "K40T120 / H25R1203", "Original Pulled", 290, 80, "25n120 fga25n120 induction cooker welder", 230),
        part("K40T120", "High Power IGBT 40A", "MOSFETs & IGBTs", "TO-247", "1200V 40A Soft Switch", "IKW40N120 / FGA40N120", "Original Pulled", 360, 65, "40t120 k40t120 welding solar vfd", 175),

        // 3. MPPT & Solar Parts
        part("EGS002", "Pure Sine Driver Board", "MPPT & Solar Parts", "Module", "EG8010 + IR2110SPWM Module", "EG8010 + IR2113", "Brand New Original", 1150, 45, "egs002 solar inverter driver board lcd", 220),
        part("IR2110", "High/Low Side Gate Driver", "MPPT & Solar Parts", "DIP-14", "500V 2A Half-Bridge Driver", "IR2113 / TLP250", "Brand New Original", 220, 160, "ir2110 mosfet gate driver solar ups", 305),
        part("ACS712-30A", "Current Sensor IC", "MPPT & Solar Parts", "SOP-8", "30A Hall Effect Linear", "ACS712-20A", "Brand New Original", 340, 70, "acs712 solar mppt current sensor", 98),
        part("TLP250", "Optocoupler Gate Driver", "MPPT & Solar Parts", "DIP-8", "1.5A Isolated IGBT Driver", "TLP350 / HCPL3120", "Brand New Original", 175, 130, "tlp250 vfd solar inverter opto", 188),

        // 4. UPS & Inverter Parts
        part("LM324N", "Quad Op-Amp IC", "UPS & Inverter Parts", "DIP-14", "3V-32V Low Power Feedback", "LM358 (Dual) / TL084", "Brand New Original", 45, 400, "lm324 ups charging cutout comparator", 340),
        part("LM358P", "Dual Op-Amp IC", "UPS & Inverter Parts", "DIP-8", "3V-32V Charger Auto Cut", "RC4558 / TL072", "Brand New Original", 35, 450, "lm358 dual opamp charger solar", 360),
        part("PC817C", "Optocoupler Isolator", "UPS & Inverter Parts", "DIP-4", "5kV Feedback Opto SMPS", "EL817 / LTV817", "Brand New Original", 20, 900, "817 pc817 feedback smps charger", 580),
        part("TL431A", "Precision Shunt Regulator", "UPS & Inverter Parts", "TO-92", "2.5V-36V Adjustable Ref", "KA431 / AZ431", "Brand New Original", 25, 600, "431 tl431 reference smps voltage", 420),

        // 5. Battery Charger Parts
        part("12N65", "Charger Primary MOSFET", "Battery Charger Parts", "TO-220", "650V 12A 20A/30A Charger", "13N65 / 15N65 / 20N60", "A-Grade", 165, 180, "12n65 charger china ghotki solar 650v", 315),
        part("20N60", "Heavy Charger MOSFET", "Battery Charger Parts", "TO-247", "600V 20A High Power SMPS", "24N60 / 18N65", "Original Pulled", 270, 90, "20n60 heavy battery charger 600v", 205),
        part("SG6848T", "6-Pin Charger PWM", "Battery Charger Parts", "SOT-23-6", "Green Mode PWM Controller", "OB2263 / LD7535", "Brand New Original", 60, 220, "sg6848 6 pin smps charger adapter", 140),
        part("NE555P", "Precision Timer IC", "Battery Charger Parts", "DIP-8", "Pulse & Delay Auto-Cut", "LM555 / TLC555", "Brand New Original", 35, 380, "555 ne555 timer relay delay", 275),

        // 6. Resistors (1/4W-5W)
        part("10K 1/4W", "10k Ohm 1/4W Resistor", "Resistors (1/4W-5W)", "Axial 1/4W", "10kΩ 5% Carbon Film (Pack 10)", "10k 1% Metal Film", "Brand New Original", 25, 1000, "10k quarter 1/4 watt resistor pullup", 690),
        part("1K 1/4W", "1k Ohm 1/4W Resistor", "Resistors (1/4W-5W)", "Axial 1/4W", "1kΩ 5% Carbon Film (Pack 10)", "1k 1/2W", "Brand New Original", 25, 950, "1k quarter 1/4w resistor led gate", 640),
        part("470R 1/4W", "470 Ohm 1/4W Resistor", "Resistors (1/4W-5W)", "Axial 1/4W", "470Ω 5% Carbon Film (Pack 10)", "330R / 560R", "Brand New Original", 25, 800, "470r quarter ohm led resistor", 410),
        part("100R 1W", "100 Ohm 1W Resistor", "Resistors (1/4W-5W)", "Axial 1W", "100Ω 1W Metal Oxide (Pack 5)", "100R 2W", "Brand New Original", 35, 500, "100r 1 watt snubber resistor", 220),
        part("22R 2W", "22 Ohm 2W Resistor", "Resistors (1/4W-5W)", "Axial 2W", "22Ω 2W Gate/Snubber (Pack 5)", "10R 2W", "Brand New Original", 45, 420, "22r 2 watt gate mosfet charger", 290),
        part("0.22R 5W", "0.22 Ohm 5W Shunt", "Resistors (1/4W-5W)", "Ceramic 5W", "0.22Ω Cement Current Sense", "0.25R 5W / 0.33R 5W", "Brand New Original", 40, 350, "0.22r 5w cement ceramic current sense smps", 370),
        part("0.47R 5W", "0.47 Ohm 5W Shunt", "Resistors (1/4W-5W)", "Ceramic 5W", "0.47Ω Cement Current Sense", "0.33R 5W / 0.5R 5W", "Brand New Original", 40, 310, "0.47r 5w cement ceramic resistor", 240),

        // 7. Capacitors
        part("470uF 450V", "High Voltage Bulk Cap", "Capacitors", "Snap-In", "470µF 450V 105°C Low ESR", "330uF 450V / 560uF 450V", "Brand New Original", 380, 120, "470 450 470uf 450v electrolytic snap in charger solar", 435),
        part("100uF 50V", "Electrolytic Capacitor", "Capacitors", "Radial", "100µF 50V 105°C (Pack 5)", "100uF 63V", "Brand New Original", 45, 650, "100 50 100uf 50v capacitor vcc smps", 510),
        part("47uF 400V", "SMPS Filter Capacitor", "Capacitors", "Radial", "47µF 400V 105°C Primary", "47uF 450V / 68uF 400V", "Brand New Original", 95, 290, "47 400 47uf 400v power supply cap", 280),
        part("1000uF 35V", "Output Filter Cap", "Capacitors", "Radial", "1000µF 35V Low ESR", "1000uF 50V", "Brand New Original", 40, 500, "1000 35 1000uf 35v charger output cap", 355),
        part("2200uF 25V", "High Ripple Output Cap", "Capacitors", "Radial", "2200µF 25V 105°C UPS", "2200uF 35V", "Brand New Original", 55, 420, "2200 25 2200uf 25v power cap", 260),
        part("104 50V", "Ceramic Disc Cap 0.1uF", "Capacitors", "Radial", "100nF 50V Bypass (Pack 20)", "104M Monolithic", "Brand New Original", 30, 1200, "104 0.1uf ceramic bypass decoupling", 390),
        part("225J 400V", "Box Film Capacitor", "Capacitors", "Box Film", "2.2µF 400V MKP X2/Fan/Solar", "225K 450V", "Brand New Original", 75, 260, "225 box cap 2.2uf 400v fan ups", 215),

        // 8. Diodes & Bridges
        part("1N4007", "General Rectifier Diode", "Diodes & Bridges", "DO-41", "1000V 1A Silicon (Pack 10)", "1N4004 / RL207", "Brand New Original", 30, 1500, "4007 1n4007 diode rectifier", 710),
        part("UF4007", "Ultra-Fast Diode", "Diodes & Bridges", "DO-41", "1000V 1A 75ns SMPS Snubber", "FR107 / HER108", "Brand New Original", 45, 700, "uf4007 fast diode snubber charger", 460),
        part("FR207", "Fast Recovery Diode", "Diodes & Bridges", "DO-41", "1000V 2A 500ns (Pack 5)", "HER208 / UF5408", "Brand New Original", 40, 620, "fr207 2a fast diode smps", 285),
        part("MBR20100CT", "Schottky Dual Diode", "Diodes & Bridges", "TO-220", "100V 20A Common Cathode", "MBR20200 / STPS20100", "Brand New Original", 115, 240, "mbr20100 schottky charger 12v output", 395),
        part("MBR20200CT", "200V Schottky Diode", "Diodes & Bridges", "TO-220", "200V 20A 24V/48V Solar", "STPS20200 / SBL20200", "Brand New Original", 140, 175, "mbr20200 schottky 24v charger", 290),
        part("KBPC5010", "50A Bridge Rectifier", "Diodes & Bridges", "KBPC-4", "1000V 50A Metal Case", "KBPC3510 / GBPC5010", "A-Grade", 230, 110, "5010 kbpc5010 bridge rectifier heavy", 310),
        part("GBU808", "8A Inline Bridge", "Diodes & Bridges", "Bridge-4", "800V 8A Charger/LED Supply", "GBU810 / KBU808", "Brand New Original", 85, 230, "gbu808 bridge rectifier 8a smps", 250),

        // 9. Transistors
        part("BC547", "NPN Small Signal", "Transistors", "TO-92", "45V 100mA Driver (Pack 10)", "2N2222 / C1815", "Brand New Original", 40, 800, "bc547 npn transistor relay driver", 420),
        part("BC557", "PNP Small Signal", "Transistors", "TO-92", "45V 100mA Switch (Pack 10)", "A1015 / 2N2907", "Brand New Original", 40, 750, "bc557 pnp transistor switch", 310),
        part("TIP41C", "Medium Power NPN", "Transistors", "TO-220", "100V 6A 65W Regulator", "BD243C / MJE13007", "Brand New Original", 75, 220, "tip41 npn power transistor", 190),
        part("TIP42C", "Medium Power PNP", "Transistors", "TO-220", "100V 6A 65W Complement", "BD244C", "Brand New Original", 75, 210, "tip42 pnp power transistor", 175),

        // 10. Choppers & Inductors
        part("EE55-CHOPPER", "EE55 Heavy Chopper Core", "Choppers & Inductors", "EE55", "High-Freq Ferrite 2kW UPS", "EC55 / ETD59", "Brand New Original", 1450, 35, "ee55 chopper transformer solar inverter", 165),
        part("100uH-TOROID", "100uH Output Inductor", "Choppers & Inductors", "Toroid", "20A Powder Iron Toroid Coil", "47uH / 150uH Toroid", "Brand New Original", 280, 95, "100uh coil toroid inductor buck solar", 205),

        // 11. Relays & Thyristors
        part("SLA-12VDC-30A", "30A Solar/UPS Relay", "Relays & Thyristors", "Relay", "12V Coil 250VAC 30A 4-Pin", "T90 12V 30A", "Brand New Original", 260, 140, "30a relay 12v ups stabilizer solar", 380),
        part("SRD-12VDC-10A", "10A Sugar Cube Relay", "Relays & Thyristors", "Relay", "12V Coil 10A 5-Pin SPDT", "JQC-3F 12V", "Brand New Original", 85, 320, "10a relay 12v sugar cube auto cut", 315),
        part("BT136-600E", "4A Triac", "Relays & Thyristors", "TO-220", "600V 4A Fan Dimmer/AC", "BT137 / BT138", "Brand New Original", 65, 280, "bt136 triac dimmer fan ac card", 240),
        part("BTA16-600B", "16A Isolated Triac", "Relays & Thyristors", "TO-220", "600V 16A Heater/Stabilizer", "BTA24 / BTA41", "Brand New Original", 130, 160, "bta16 triac stabilizer motor ac", 220),

        // 12. Tools & Soldering
        part("SOLDER-IRON-60W", "60W Ceramic Soldering Iron", "Tools & Soldering", "Tool", "220V Adjustable Temp 200-450°C", "907 Station Iron", "Brand New Original", 680, 55, "60w soldering iron kaawiya tool repair", 230),
        part("SOLDER-WIRE-100G", "60/40 Rosin Solder Wire", "Tools & Soldering", "Tool", "0.8mm 100g Roll Shiny Joint", "Kaina 100g", "Brand New Original", 520, 90, "solder wire qalaee 60/40 flux", 310),
        part("FLUX-PASTE-50G", "Rosin Flux Paste", "Tools & Soldering", "Tool", "No-Clean SMD/DIP Solder Flux", "Amtech NC-559", "A-Grade", 220, 140, "flux paste soldering smd paste", 265),

        // Pending Partner Submission (for Owner Approval Demo)
        part(
            "HY1906P", "Solar Inverter MOSFET", "MOSFETs & IGBTs", "TO-220",
            "60V 190A 3.5mΩ Low Rds", "IRF3205 / HY3208", "Original Pulled", 195, 60,
            "hy1906 solar inverter mosfet", 0, inStock = true,
            approvalStatus = ApprovalStatus.PENDING.name,
            submittedBy = "Bismillah Electronics (Multan)"
        )
    )

    fun initialPartners(): List<PartnerEntity> = listOf(
        PartnerEntity(
            partnerId = "PTR-KHI-01",
            shopName = "Al-Noor Electronics Hub",
            ownerName = "Kamran Siddiqui",
            city = "Karachi",
            phone = "0300-2345678",
            passwordHash = "",
            rating = 4.9f,
            strikes = 0,
            isActive = true,
            canAcceptOrders = true,
            canBookRestock = true,
            canAddItems = true,
            totalOrdersAccepted = 28,
            totalSalesPkr = 84200
        ),
        PartnerEntity(
            partnerId = "PTR-LHR-01",
            shopName = "Hall Road Power Tech",
            ownerName = "Bilal Ahmed",
            city = "Lahore",
            phone = "0321-4567890",
            passwordHash = "",
            rating = 4.8f,
            strikes = 0,
            isActive = true,
            canAcceptOrders = true,
            canBookRestock = true,
            canAddItems = true,
            totalOrdersAccepted = 41,
            totalSalesPkr = 132500
        ),
        PartnerEntity(
            partnerId = "PTR-MUX-01",
            shopName = "Bismillah Electronics",
            ownerName = "Tariq Mahmood",
            city = "Multan",
            phone = "0333-6789012",
            passwordHash = "",
            rating = 4.7f,
            strikes = 1,
            isActive = true,
            canAcceptOrders = true,
            canBookRestock = true,
            canAddItems = true,
            totalOrdersAccepted = 19,
            totalSalesPkr = 46900
        ),
        PartnerEntity(
            partnerId = "PTR-FSD-01",
            shopName = "Chenab Inverter Parts",
            ownerName = "Usman Raza",
            city = "Faisalabad",
            phone = "0345-8901234",
            passwordHash = "",
            rating = 4.6f,
            strikes = 0,
            isActive = true,
            canAcceptOrders = true,
            canBookRestock = true,
            canAddItems = false,
            totalOrdersAccepted = 15,
            totalSalesPkr = 39800
        )
    )

    fun initialStaff(): List<StaffEntity> = listOf(
        StaffEntity(
            staffId = "STF-01",
            name = "Salman Mirza (Dispatch)",
            passwordHash = "",
            isActive = true,
            canManageOrders = true,
            canManageRestocks = true,
            canAddItems = false,
            canEditRates = false
        ),
        StaffEntity(
            staffId = "STF-02",
            name = "Adeel Khan (Catalog)",
            passwordHash = "",
            isActive = true,
            canManageOrders = false,
            canManageRestocks = false,
            canAddItems = true,
            canEditRates = true
        )
    )

    fun initialOrders(): List<CustomerOrderEntity> {
        val now = System.currentTimeMillis()
        val order1Items = listOf(
            OrderLineItem(1, "SG3525A", "DIP-16", "Brand New Original", 110, 10),
            OrderLineItem(11, "IRFZ44N", "TO-220", "Brand New Original", 85, 12),
            OrderLineItem(40, "470uF 450V", "Snap-In", "Brand New Original", 380, 2)
        )
        val order2Items = listOf(
            OrderLineItem(12, "IRF3205", "TO-220", "Brand New Original", 130, 10),
            OrderLineItem(10, "EG8010", "SOP-16", "Brand New Original", 320, 2),
            OrderLineItem(22, "IR2110", "DIP-14", "Brand New Original", 220, 4)
        )
        val order3Items = listOf(
            OrderLineItem(29, "12N65", "TO-220", "A-Grade", 165, 6),
            OrderLineItem(41, "100uF 50V", "Radial", "Brand New Original", 45, 5),
            OrderLineItem(48, "UF4007", "DO-41", "Brand New Original", 45, 5)
        )

        return listOf(
            CustomerOrderEntity(
                orderCode = "MEM-1041",
                customerName = "Faisal Qureshi",
                customerPhone = "0301-7788990",
                city = "Karachi",
                area = "Regal Chowk, Saddar",
                fullAddress = "Shop 14, Ground Floor, Abdullah Electronic Plaza, Saddar Karachi",
                paymentMethod = PaymentMethod.COD.label,
                itemsJson = order1Items.toJsonString(),
                itemCount = order1Items.sumOf { it.quantity },
                subtotalPkr = order1Items.sumOf { it.lineTotalPkr },
                deliveryFeePkr = 150,
                totalPkr = order1Items.sumOf { it.lineTotalPkr } + 150,
                mughalCoinsEarned = 145,
                status = OrderStatus.PENDING.name,
                createdAtMillis = now - 12 * 60_000L
            ),
            CustomerOrderEntity(
                orderCode = "MEM-1042",
                customerName = "Zeeshan Haider",
                customerPhone = "0322-5544332",
                city = "Lahore",
                area = "Hall Road, Mall Square",
                fullAddress = "Al-Madina Solar Lab, Office 3, 2nd Floor, Hall Road Lahore",
                paymentMethod = PaymentMethod.JAZZCASH.label,
                itemsJson = order2Items.toJsonString(),
                itemCount = order2Items.sumOf { it.quantity },
                subtotalPkr = order2Items.sumOf { it.lineTotalPkr },
                deliveryFeePkr = 150,
                totalPkr = order2Items.sumOf { it.lineTotalPkr } + 150,
                mughalCoinsEarned = 140,
                status = OrderStatus.PENDING.name,
                createdAtMillis = now - 6 * 60_000L
            ),
            CustomerOrderEntity(
                orderCode = "MEM-1043",
                customerName = "Imran Baloch",
                customerPhone = "0334-1122334",
                city = "Multan",
                area = "Hussain Agahi Market",
                fullAddress = "Baloch UPS Repairing Center, Near Ghanta Ghar, Multan",
                paymentMethod = PaymentMethod.EASYPAISA.label,
                itemsJson = order3Items.toJsonString(),
                itemCount = order3Items.sumOf { it.quantity },
                subtotalPkr = order3Items.sumOf { it.lineTotalPkr },
                deliveryFeePkr = 250,
                totalPkr = order3Items.sumOf { it.lineTotalPkr } + 250,
                mughalCoinsEarned = 72,
                status = OrderStatus.ACCEPTED.name,
                acceptedByPartnerId = "PTR-MUX-01",
                acceptedByPartnerName = "Bismillah Electronics",
                acceptedAtMillis = now - 25 * 60_000L,
                slaDeadlineMillis = now + 3 * 3600_000L + 35 * 60_000L,
                createdAtMillis = now - 40 * 60_000L
            )
        )
    }

    fun initialRestocks(): List<RestockOrderEntity> {
        val items = listOf(
            OrderLineItem(11, "IRFZ44N", "TO-220", "Brand New Original", 85, 100),
            OrderLineItem(1, "SG3525A", "DIP-16", "Brand New Original", 110, 50),
            OrderLineItem(40, "470uF 450V", "Snap-In", "Brand New Original", 380, 20)
        )
        val subtotal = items.sumOf { it.lineTotalPkr }
        val discountPct = 12.0
        val discountAmt = subtotal * (discountPct / 100.0)
        return listOf(
            RestockOrderEntity(
                restockCode = "RST-9001",
                partnerId = "PTR-KHI-01",
                partnerShopName = "Al-Noor Electronics Hub",
                partnerCity = "Karachi",
                partnerPhone = "0300-2345678",
                itemsJson = items.toJsonString(),
                subtotalPkr = subtotal,
                discountPercent = discountPct,
                discountAmountPkr = discountAmt,
                totalPkr = (subtotal - discountAmt).toInt(),
                status = RestockStatus.PENDING.name,
                createdAtMillis = System.currentTimeMillis() - 95 * 60_000L
            )
        )
    }
}
