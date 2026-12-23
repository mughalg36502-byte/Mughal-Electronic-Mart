package com.example.data

import java.util.Locale

/**
 * Sub-50ms in-memory inverted search index for 10,500+ electronic components.
 * Pre-computes normalized keys, lowercase haystacks, and token -> IntArray posting lists
 * once on a background dispatcher so every keystroke completes in ~2-15ms.
 */
class FastCatalogIndex(val items: List<ComponentEntity>) {

    private class IndexedDoc(
        val component: ComponentEntity,
        val normPart: String,
        val normEq: String,
        val haystackLower: String,
        val normHaystack: String,
        val soldBoost: Int,
        val stockBoost: Int
    )

    private val docs: Array<IndexedDoc>
    private val keyToDocIndex: HashMap<String, Int>
    private val categoryPosting: HashMap<String, IntArray>
    private val tokenPosting: HashMap<String, IntArray>
    private val prefixPosting: HashMap<String, IntArray> // 2-3 char prefixes for instant fuzzy lookup
    private val featuredDocIndices: IntArray

    private fun visualBucketOf(c: ComponentEntity): String {
        val pn = c.partNumber.uppercase(Locale.US)
        val pkg = c.packageType.uppercase(Locale.US)
        val cat = c.category.uppercase(Locale.US)
        return when {
            pn.startsWith("DMM") -> "tool_dmm"
            pn.startsWith("IRON") || pn.startsWith("HOT-AIR") || pn.startsWith("SOLDER-IRON") -> "tool_iron"
            pn.startsWith("SOLDER-WIRE") || pn.startsWith("FLUX") || pn.startsWith("DESOLDER") -> "tool_solder"
            pn.startsWith("HEATSINK") || pn.startsWith("MICA") || pn.startsWith("THERMAL") -> "heatsink"
            pn.startsWith("FUSE") -> "fuse"
            pn.startsWith("XTAL") || pkg == "HC-49S" -> "xtal"
            pn.startsWith("NTC") || pn.startsWith("MOV") -> "ntc_mov"
            pn.startsWith("RELAY") || pn.startsWith("SLA-") || pn.startsWith("SRD-") || pkg == "RELAY" -> "relay"
            pn.startsWith("EGS002") || pn.startsWith("ESP32") || pn.startsWith("ESP8266") || pn.startsWith("STM32") -> "module"
            pn.contains("TOROID") || pkg == "TOROID" -> "toroid"
            pn.startsWith("EE") || pn.startsWith("ETD") || pn.contains("CHOPPER") -> "chopper"
            cat.contains("RESISTOR") && (pkg.startsWith("SMD") || pn.contains("SMD-")) -> "res_smd"
            cat.contains("RESISTOR") && (pkg.contains("CERAMIC") || pn.contains("5W") || pn.contains("10W") || pn.contains("SHUNT")) -> "res_cement"
            cat.contains("RESISTOR") && (pn.contains("MF") || pn.contains("MO") || pn.contains("1%")) -> "res_metal"
            cat.contains("RESISTOR") -> "res_carbon"
            cat.contains("CAPACITOR") && (pkg == "SMD-ECAP" || pn.contains("SMD-E")) -> "cap_smd"
            cat.contains("CAPACITOR") && (pkg.contains("BOX") || pn.contains("CBB") || pn.contains("X2") || pn.contains("MYLAR")) -> "cap_box"
            cat.contains("CAPACITOR") && (pkg.contains("DISC") || pkg.startsWith("MLCC") || pn.contains("BLUE-HV")) -> "cap_disc"
            cat.contains("CAPACITOR") -> "cap_elec"
            pn.startsWith("KBPC") || pn.startsWith("GBPC") -> "bridge_kbpc"
            pn.startsWith("GBU") || pn.startsWith("GBJ") || pn.startsWith("KBU") || pn.startsWith("DB107") -> "bridge_gbu"
            pn.startsWith("ZENER") -> "diode_zener"
            cat.contains("DIODE") -> "diode_axial"
            pn.startsWith("PC817") || pn.startsWith("EL817") || pn.startsWith("TLP") || pn.startsWith("MOC30") -> "opto"
            pkg.startsWith("SOP") || pkg.startsWith("SOT-23") || pn.contains("SMD-SOP") -> "ic_smd"
            pkg == "TO-247" || pkg == "TO-3P" || pn.startsWith("2SC5200") || pn.startsWith("FGA") || pn.startsWith("K40T") -> "igbt"
            pkg == "TO-92" || pn.startsWith("BC54") || pn.startsWith("TL431") -> "to92"
            pn.startsWith("TIP") || pn.startsWith("MJE") || pn.startsWith("BTA") || pn.startsWith("780") || pn.startsWith("BT13") -> "tip"
            cat.contains("MOSFET") || pkg == "TO-220" -> "mosfet"
            pn.startsWith("UC384") || pn.startsWith("NE555") || pn.startsWith("LM358") || pkg == "DIP-8" -> "ic_dip8"
            else -> "ic_dip16"
        }
    }

    init {
        val n = items.size
        val tempDocs = arrayOfNulls<IndexedDoc>(n)
        val tempKeyMap = HashMap<String, Int>(n * 2)
        val catLists = HashMap<String, ArrayList<Int>>(16)
        val tokLists = HashMap<String, ArrayList<Int>>(4096)
        val pfxLists = HashMap<String, ArrayList<Int>>(2048)

        val splitRegex = Regex("[\\s,\\-_/.,()]+")

        for (i in 0 until n) {
            val c = items[i]
            val normPart = c.normalizedKey
            val normEq = SecurityHelper.normalizePartKey(c.equivalentPart)
            val haystackLower = buildString(160) {
                append(c.partNumber).append(' ')
                append(c.title).append(' ')
                append(c.category).append(' ')
                append(c.packageType).append(' ')
                append(c.specs).append(' ')
                append(c.equivalentPart).append(' ')
                append(c.keywords).append(' ')
                append(c.qualityTag)
            }.lowercase(Locale.US)
            val normHaystack = SecurityHelper.normalizePartKey(haystackLower)

            tempDocs[i] = IndexedDoc(
                component = c,
                normPart = normPart,
                normEq = normEq,
                haystackLower = haystackLower,
                normHaystack = normHaystack,
                soldBoost = (c.soldCount / 50).coerceAtMost(25),
                stockBoost = if (c.inStock) 15 else 0
            )
            tempKeyMap[normPart] = i
            catLists.getOrPut(c.category) { ArrayList() }.add(i)

            // Tokenize into inverted index
            val seenDocTokens = HashSet<String>(16)
            val tokens = haystackLower.split(splitRegex)
            for (rawTok in tokens) {
                if (rawTok.isEmpty()) continue
                if (seenDocTokens.add(rawTok)) {
                    tokLists.getOrPut(rawTok) { ArrayList() }.add(i)
                    if (rawTok.length >= 2) {
                        val p2 = rawTok.substring(0, 2)
                        if (seenDocTokens.add("p2:$p2")) {
                            pfxLists.getOrPut(p2) { ArrayList() }.add(i)
                        }
                    }
                    if (rawTok.length >= 3) {
                        val p3 = rawTok.substring(0, 3)
                        if (seenDocTokens.add("p3:$p3")) {
                            pfxLists.getOrPut(p3) { ArrayList() }.add(i)
                        }
                    }
                }
            }
            if (normPart.length >= 3 && seenDocTokens.add("np:${normPart.substring(0, 3)}")) {
                pfxLists.getOrPut(normPart.substring(0, 3)) { ArrayList() }.add(i)
            }
        }

        @Suppress("UNCHECKED_CAST")
        docs = tempDocs as Array<IndexedDoc>
        keyToDocIndex = tempKeyMap
        categoryPosting = HashMap(catLists.size * 2)
        catLists.forEach { (k, v) -> categoryPosting[k] = v.toIntArray() }
        tokenPosting = HashMap(tokLists.size * 2)
        tokLists.forEach { (k, v) -> tokenPosting[k] = v.toIntArray() }
        prefixPosting = HashMap(pfxLists.size * 2)
        pfxLists.forEach { (k, v) -> prefixPosting[k] = v.toIntArray() }

        // Build diverse round-robin showcase across all 26 visual component families
        val buckets = LinkedHashMap<String, ArrayList<Int>>(32)
        for (i in 0 until n) {
            val c = docs[i].component
            if (c.inStock) {
                buckets.getOrPut(visualBucketOf(c)) { ArrayList() }.add(i)
            }
        }
        val bucketLists = buckets.values.toList()
        val maxLen = bucketLists.maxOfOrNull { it.size } ?: 0
        val mixed = ArrayList<Int>(240.coerceAtMost(n))
        var round = 0
        while (round < maxLen && mixed.size < 240) {
            for (bl in bucketLists) {
                if (round < bl.size) {
                    mixed.add(bl[round])
                    if (mixed.size >= 240) break
                }
            }
            round++
        }
        featuredDocIndices = if (mixed.isNotEmpty()) mixed.toIntArray() else IntArray(n.coerceAtMost(80)) { it }
    }

    fun findDuplicate(partNumber: String): ComponentEntity? {
        val key = SecurityHelper.normalizePartKey(partNumber)
        if (key.isEmpty()) return null
        val idx = keyToDocIndex[key] ?: return null
        return docs[idx].component
    }

    fun search(
        query: String,
        categoryFilter: String? = null,
        limit: Int = 80
    ): List<SearchResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            val pool = if (categoryFilter.isNullOrBlank()) {
                featuredDocIndices
            } else {
                categoryPosting[categoryFilter] ?: return emptyList()
            }
            val out = ArrayList<SearchResult>(limit.coerceAtMost(pool.size))
            val cap = limit.coerceAtMost(pool.size)
            for (k in 0 until cap) {
                out.add(SearchResult(docs[pool[k]].component, 0))
            }
            return out
        }

        val normQuery = SecurityHelper.normalizePartKey(trimmed)
        val rawTokens = trimmed.lowercase(Locale.US)
            .split(splitQueryRegex)
            .filter { it.isNotBlank() }

        // Precompute (rawOrAlias, normalized) pairs ONCE outside the loop
        val expandedGroups: Array<Array<Pair<String, String>>> = Array(rawTokens.size) { gi ->
            val tok = rawTokens[gi]
            val cleanTok = SecurityHelper.normalizePartKey(tok)
            val set = LinkedHashSet<String>(6)
            set.add(tok)
            if (cleanTok.isNotEmpty()) set.add(cleanTok)
            SmartSearchEngine.synonymsPublic[tok]?.let { set.addAll(it) }
            SmartSearchEngine.synonymsPublic[cleanTok]?.let { set.addAll(it) }
            val numericCore = unitSuffixRegex.replace(cleanTok, "")
            if (numericCore.isNotEmpty() && numericCore.all { it.isDigit() || it == '.' }) {
                set.add(numericCore)
            }
            set.map { it to SecurityHelper.normalizePartKey(it) }.toTypedArray()
        }

        val totalDocs = docs.size
        val seen = BooleanArray(totalDocs)
        val candidates = IntArray(totalDocs)
        var candCount = 0

        fun addCand(id: Int) {
            if (!seen[id]) {
                seen[id] = true
                candidates[candCount++] = id
            }
        }

        keyToDocIndex[normQuery]?.let { addCand(it) }

        if (categoryFilter != null) {
            val catDocs = categoryPosting[categoryFilter] ?: return emptyList()
            for (docId in catDocs) addCand(docId)
        } else {
            var hitAnyPosting = false
            // Prefer exact token postings from the most selective group first
            var bestExactPosting: IntArray? = null
            for (group in expandedGroups) {
                for ((cand, _) in group) {
                    val posting = tokenPosting[cand]
                    if (posting != null) {
                        hitAnyPosting = true
                        if (bestExactPosting == null || posting.size < bestExactPosting.size) {
                            bestExactPosting = posting
                        }
                    }
                }
            }
            if (bestExactPosting != null && bestExactPosting.size <= 3500) {
                for (id in bestExactPosting) addCand(id)
            } else {
                for (group in expandedGroups) {
                    for ((cand, _) in group) {
                        tokenPosting[cand]?.let {
                            hitAnyPosting = true
                            for (id in it) addCand(id)
                        }
                        if (cand.length >= 3) {
                            prefixPosting[cand.substring(0, 3)]?.let {
                                hitAnyPosting = true
                                for (id in it) addCand(id)
                            }
                        } else if (cand.length == 2) {
                            prefixPosting[cand]?.let {
                                hitAnyPosting = true
                                for (id in it) addCand(id)
                            }
                        }
                    }
                }
            }
            if (normQuery.length >= 3) {
                prefixPosting[normQuery.substring(0, 3)]?.let {
                    hitAnyPosting = true
                    for (id in it) addCand(id)
                }
            }
            if (!hitAnyPosting || candCount == 0) {
                for (i in 0 until totalDocs) addCand(i)
            }
        }

        val compactPhrase = trimmed.lowercase(Locale.US)
        val wantsSixPin = compactPhrase.contains("6 pin")
        val matches = ArrayList<SearchResult>(128)
        val groupCount = expandedGroups.size

        for (ci in 0 until candCount) {
            val d = docs[candidates[ci]]
            if (categoryFilter != null && d.component.category != categoryFilter) continue

            var score = 0
            var reason: String? = null

            when {
                d.normPart == normQuery -> {
                    score += 1000
                    reason = "Exact Part Match"
                }
                normQuery.length >= 2 && d.normPart.startsWith(normQuery) -> score += 750
                normQuery.length >= 2 && d.normPart.contains(normQuery) -> score += 550
                normQuery.length >= 3 && d.normEq.contains(normQuery) -> {
                    score += 420
                    reason = "Equivalent to ${d.component.partNumber}"
                }
                normQuery.length >= 3 && d.normHaystack.contains(normQuery) -> score += 300
            }

            if (wantsSixPin && d.component.packageType.contains("6")) {
                score += 380
                reason = "6-Pin Package Match"
            }

            var matchedGroups = 0
            for (g in 0 until groupCount) {
                val group = expandedGroups[g]
                var groupHit = false
                for (k in group.indices) {
                    val (rawCand, normCand) = group[k]
                    if (d.haystackLower.contains(rawCand) || (normCand.isNotEmpty() && d.normHaystack.contains(normCand))) {
                        groupHit = true
                        break
                    }
                }
                if (groupHit) matchedGroups++
            }

            if (groupCount > 0 && matchedGroups == groupCount) {
                score += 250 + matchedGroups * 40
            } else if (matchedGroups > 0 && groupCount > 1 && score >= 300) {
                score += matchedGroups * 20
            } else if (groupCount >= 2 && matchedGroups == groupCount - 1 && matchedGroups > 0) {
                score += 90
            }

            if (score > 0) {
                score += d.stockBoost + d.soldBoost
                matches.add(SearchResult(d.component, score, reason))
            }
        }

        if (matches.size > 1) {
            matches.sortByDescending { it.score }
        }
        return if (matches.size > limit) matches.subList(0, limit) else matches
    }

    companion object {
        private val splitQueryRegex = Regex("[\\s,\\-_/]+")
        private val unitSuffixRegex = Regex("(uf|pf|nf|v|w|a|r|ohm)$")
    }
}
