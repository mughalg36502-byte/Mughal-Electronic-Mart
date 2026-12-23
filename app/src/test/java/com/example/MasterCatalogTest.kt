package com.example

import com.example.data.FastCatalogIndex
import com.example.data.MasterCatalogGenerator
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterCatalogTest {

    @Test
    fun verifyMasterCatalogCountsAndSearchSpeed() {
        val tGen0 = System.nanoTime()
        val catalog = MasterCatalogGenerator.generateAll()
        val genMs = (System.nanoTime() - tGen0) / 1_000_000L

        val byCat = catalog.groupingBy { it.category }.eachCount()
        println("=== MASTER CATALOG GENERATED: ${catalog.size} items in ${genMs}ms ===")
        byCat.entries.sortedByDescending { it.value }.forEach { (cat, count) ->
            println("  $cat -> $count")
        }

        assertTrue("Expected >= 10,500 total items, got ${catalog.size}", catalog.size >= 10_500)
        assertTrue("Expected >= 4,200 resistors, got ${byCat["Resistors (1/4W-5W)"]}", (byCat["Resistors (1/4W-5W)"] ?: 0) >= 4_200)
        assertTrue("Expected >= 2,400 capacitors, got ${byCat["Capacitors"]}", (byCat["Capacitors"] ?: 0) >= 2_400)
        assertTrue("Expected >= 1,100 diodes/bridges, got ${byCat["Diodes & Bridges"]}", (byCat["Diodes & Bridges"] ?: 0) >= 1_100)
        assertTrue("Expected >= 950 MOSFETs/IGBTs, got ${byCat["MOSFETs & IGBTs"]}", (byCat["MOSFETs & IGBTs"] ?: 0) >= 950)

        val tIdx0 = System.nanoTime()
        val index = FastCatalogIndex(catalog)
        val idxMs = (System.nanoTime() - tIdx0) / 1_000_000L
        println("=== IN-MEMORY INDEX BUILT in ${idxMs}ms ===")

        val queries = listOf("irf z44", "10k quarter", "470 450", "6 pin smps", "0.22r 5w", "kbpc5010", "eg8010", "zener 12v")
        // Warmup
        index.search("irfz44n")
        for (q in queries) {
            val t0 = System.nanoTime()
            val hits = index.search(q, limit = 80)
            val ms = (System.nanoTime() - t0) / 1_000_000.0
            println("  Search '$q' -> ${hits.size} hits in ${String.format("%.2f", ms)}ms (top: ${hits.firstOrNull()?.component?.partNumber})")
            assertTrue("Expected hits for '$q'", hits.isNotEmpty())
            assertTrue("Search '$q' took ${ms}ms (> 50ms)", ms < 50.0)
        }
    }
}
