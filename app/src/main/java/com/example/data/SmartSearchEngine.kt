package com.example.data

import java.util.Locale

data class SearchResult(
    val component: ComponentEntity,
    val score: Int,
    val matchReason: String? = null
)

/**
 * Offline-capable zero-latency fuzzy & value intelligence search engine.
 * Handles:
 *  - "irf z44", "z44n", "IRF-Z44N" -> IRFZ44N
 *  - "10k quarter" -> 10k Ohm 1/4W Resistor
 *  - "470 450" -> 470uF 450V Capacitor
 *  - "6 pin smps" -> 6-pin PWM ICs (OB2263, SG6848)
 */
object SmartSearchEngine {
    internal val synonymsPublic: Map<String, List<String>> = mapOf(
        "quarter" to listOf("1/4w", "1/4", "quarter"),
        "half" to listOf("1/2w", "1/2"),
        "ohm" to listOf("r", "ohm", "ω"),
        "cap" to listOf("capacitor", "uf", "µf"),
        "caps" to listOf("capacitor", "uf"),
        "mos" to listOf("mosfet", "irf", "hy"),
        "ic" to listOf("ic", "pwm", "controller"),
        "6pin" to listOf("sot236", "6pin", "ob2263", "sg6848"),
        "16pin" to listOf("dip16", "sop16"),
        "8pin" to listOf("dip8", "sop8"),
        "z44" to listOf("irfz44n", "z44"),
        "z44n" to listOf("irfz44n"),
        "kawiya" to listOf("soldering", "iron"),
        "kaawiya" to listOf("soldering", "iron"),
        "qalaee" to listOf("solder", "wire"),
        "bridge" to listOf("kbpc", "gbu", "bridge"),
        "chopper" to listOf("ee55", "chopper", "transformer")
    )

    fun search(
        query: String,
        items: List<ComponentEntity>,
        categoryFilter: String? = null,
        limit: Int = 60
    ): List<SearchResult> {
        val base = if (categoryFilter.isNullOrBlank()) {
            items
        } else {
            items.filter { it.category == categoryFilter }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return base.take(limit).map { SearchResult(it, 0) }
        }

        val normQuery = SecurityHelper.normalizePartKey(trimmed)
        val rawTokens = trimmed.lowercase(Locale.US)
            .split(Regex("[\\s,\\-_/]+"))
            .filter { it.isNotBlank() }

        val expandedTokenGroups = rawTokens.map { tok ->
            val cleanTok = SecurityHelper.normalizePartKey(tok)
            val list = mutableListOf(tok, cleanTok)
            synonymsPublic[tok]?.let { list.addAll(it) }
            synonymsPublic[cleanTok]?.let { list.addAll(it) }
            // Strip unit suffixes like "uf", "v", "w", "r", "n" for smart numeric value match
            val numericCore = cleanTok.replace(Regex("(uf|pf|nf|v|w|a|r|ohm)$"), "")
            if (numericCore.isNotEmpty() && numericCore.all { it.isDigit() || it == '.' }) {
                list.add(numericCore)
            }
            list.distinct().filter { it.isNotEmpty() }
        }

        return base.mapNotNull { item ->
            val normPart = item.normalizedKey
            val normEq = SecurityHelper.normalizePartKey(item.equivalentPart)
            val haystack = buildString {
                append(item.partNumber).append(' ')
                append(item.title).append(' ')
                append(item.category).append(' ')
                append(item.packageType).append(' ')
                append(item.specs).append(' ')
                append(item.equivalentPart).append(' ')
                append(item.keywords).append(' ')
                append(item.qualityTag)
            }.lowercase(Locale.US)
            val normHaystack = SecurityHelper.normalizePartKey(haystack)

            var score = 0
            var reason: String? = null

            when {
                normPart == normQuery -> {
                    score += 1000
                    reason = "Exact Part Match"
                }
                normPart.startsWith(normQuery) && normQuery.length >= 2 -> {
                    score += 750
                }
                normPart.contains(normQuery) && normQuery.length >= 2 -> {
                    score += 550
                }
                normEq.contains(normQuery) && normQuery.length >= 3 -> {
                    score += 420
                    reason = "Equivalent to ${item.partNumber}"
                }
                normHaystack.contains(normQuery) && normQuery.length >= 3 -> {
                    score += 300
                }
            }

            // Special phrase intelligence (e.g., "6 pin smps")
            val compactPhrase = trimmed.lowercase(Locale.US)
            if (compactPhrase.contains("6 pin") && item.packageType.contains("6")) {
                score += 380
                reason = "6-Pin Package Match"
            }

            // Multi-token match (all groups should match or partial high score)
            var matchedGroups = 0
            for (group in expandedTokenGroups) {
                val matched = group.any { cand ->
                    haystack.contains(cand) || normHaystack.contains(SecurityHelper.normalizePartKey(cand))
                }
                if (matched) matchedGroups++
            }

            if (expandedTokenGroups.isNotEmpty() && matchedGroups == expandedTokenGroups.size) {
                score += 250 + matchedGroups * 40
            } else if (matchedGroups > 0 && expandedTokenGroups.size > 1 && score >= 300) {
                score += matchedGroups * 20
            } else if (matchedGroups == expandedTokenGroups.size - 1 && expandedTokenGroups.size >= 2 && matchedGroups > 0) {
                score += 90
            }

            if (score <= 0) return@mapNotNull null

            // Boost popular and in-stock items slightly
            if (item.inStock) score += 15
            score += (item.soldCount / 50).coerceAtMost(25)

            SearchResult(item, score, reason)
        }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun findDuplicate(partNumber: String, items: List<ComponentEntity>): ComponentEntity? {
        val key = SecurityHelper.normalizePartKey(partNumber)
        if (key.isEmpty()) return null
        return items.firstOrNull { it.normalizedKey == key }
    }
}
