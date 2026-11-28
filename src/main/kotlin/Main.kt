package org.example

import java.io.File
import kotlin.collections.mapIndexed

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
fun main() {
//    val lines = File("input/kentucky/kentucky-counties.txt").readLines().map{it.split(" ")[0]}
//    File("input/kentucky/kentucky-counties.txt").bufferedWriter().use { w ->
//        lines.forEach { it: String -> w.write("${if (it.length > 3) it.substring(0, 4).uppercase() else it.substring(0, 3).uppercase()},$it\n") }
//    }
    normalizeKentucky2008()


    for (year in listOf(2008, 2012, 2016, 2020, 2024)) {
        normalizeVirginiaCsv(year)
    }

    val marylandCountiesList = listOf("Allegany", "Anne Arundel", "Baltimore", "Calvert", "Caroline", "Carroll", "Cecil", "Charles", "Dorchester", "Frederick", "Garrett", "Harford", "Howard", "Kent", "Montgomery", "Prince George’s", "Queen Anne’s", "Saint Mary’s", "Somerset", "Talbot", "Washington", "Wicomico", "Worcester")
    val MARYLANDCOUNTYMAP = marylandCountiesList.mapIndexed{index: Int, it: String -> index+1 to it}.toMap()

}

fun normalizeKentucky2008() {
    // McCain & Palin                1,048,462
    // Obama & Biden                   751,985
    // Nader & Gonzalez                 15,378
    // Baldwin & Thornsberry             4,694
    // Barr & Root                       5,989
    val lines = File("input/kentucky/kentucky-2008.txt").readLines()

    val KENTUCKYCOUNTYMAP = File("input/kentucky/kentucky-counties.txt").readLines().map{
        it: String -> it.split(",") }.associate{ it[0] to it[1] }

    val headerRegex = Regex("\\*(\\w+)")
    var counties: List<String> = emptyList()
    var rowCount = 0

    File("output/kentucky/2008-kentucky.csv").bufferedWriter().use { w ->
        for (raw in lines) {
            val line = raw.trimEnd()
            if (line.isBlank()) continue

            val tokens = line.trim().split(Regex("\\s+"))

            // Header: starts with '*', has codes, and doesn't fit the data shape
            if (line.trimStart().startsWith("*") && tokens.size != counties.size + 1) {
                counties = headerRegex.findAll(line).map { m ->
                    val key = m.groupValues[1]
                    KENTUCKYCOUNTYMAP[key] ?: error("Unknown county code: $key")
                }.toList()
                require(counties.size == 6) { "Expected 6 counties in header: $line" }
                continue
            }

            require(counties.isNotEmpty()) { "Data row before header: $line" }
            require(tokens.size >= counties.size + 1) {
                "Row has ${tokens.size} tokens, expected at least ${counties.size + 1}: $line"
            }

            val nameTokens = tokens.dropLast(counties.size)
            val votes = tokens.takeLast(counties.size).map { it.replace(",", "") }
            val candidate = nameTokens.joinToString(" ").substringBefore("&").trim()

            counties.forEachIndexed { i, county ->
                w.write("Kentucky,2008,$county,$candidate,${votes[i]}\n")
                rowCount++
            }
        }
    }
    println("Wrote $rowCount rows to output/kentucky/2008-kentucky.csv")
}

fun normalizeKentuckyCsv2024() {

}

fun normalizeKentuckyCsv(year: Int) {

}


fun normalizeMarylandCsv2008() {

}

fun normalizeMarylandCsv2024() {

}

fun normalizeMarylandCsv(year: Int) {

}

fun normalizeVirginiaCsv(year: Int) {
    val lines = File("input/virginia/$year-virginia.csv").readLines()

    var candidates = lines[0].split(",")
    if (year == 2008) {
        candidates = candidates.slice(2..(candidates.size - 4))
            .map { it: String -> it.split(" ")[it.split(" ").indexOf("and") - 1] }
    }
    else if (year == 2024) {
        candidates = candidates.slice(2..(candidates.size - 3))
            .map { it: String -> it.split(" ").last() }
    }
    else {
        candidates = candidates.slice(2..(candidates.size - 4))
            .map { it: String -> it.split(" ").last() }
    }

//    val regex = "\s+-\s+([^()]+?)\s*\([^)]*\)\s*$".toRegex()

    val mainLines = lines.slice(3..<lines.size)
    val mainContent = mainLines.filter{it: String -> it.startsWith('L')}.map{it: String -> it.split(",").slice(1..candidates.size+2)}

    val newLines = mutableListOf<String>()

    mainContent.forEach {
        val str = "Virginia,$year,${it[0]}"
        for (i in 1..mainContent[0].size-2) {
            newLines.add("$str,${candidates[i-1]},${it[i]}")
        }
        newLines.add("$str,Write-Ins,${it[mainContent[0].size-1]}")
    }

    val finalStr = buildString { newLines.forEach{ append("${it}\n") } }
    File("output/virginia/$year-virginia.csv").writeText(finalStr)

    println("Wrote ${newLines.size} rows to output/virginia/$year-virginia.csv")
}