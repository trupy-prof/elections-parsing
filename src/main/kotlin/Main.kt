package org.example

import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import java.io.File
import kotlin.text.isBlank

val KENTUCKYCOUNTYMAP = File("input/kentucky/kentucky-counties.txt").readLines().map{
        it: String -> it.split(",") }.associate{ it[0] to it[1] }

val MARYLANDCOUNTIESLIST = File("input/maryland/maryland-counties.txt").readLines()

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
fun main() {
//    val lines = File("input/kentucky/kentucky-counties.txt").readLines().map{it.split(" ")[0]}
//    File("input/kentucky/kentucky-counties.txt").bufferedWriter().use { w ->
//        lines.forEach { it: String -> w.write("${if (it.length > 3) it.substring(0, 4).uppercase() else it.substring(0, 3).uppercase()},$it\n") }
//    }


    for (year in 2004..2024 step 4) {
        normalizeKentuckyCsv(year)
        normalizeMarylandCsv(year)
        normalizeVirginiaCsv(year)
    }
}

fun combineAll(years: IntProgression, states: List<String>) {

}

fun normalizeKentucky20042008(year: Int): Int {
    // McCain & Palin                1,048,462
    // Obama & Biden                   751,985
    // Nader & Gonzalez                 15,378
    // Baldwin & Thornsberry             4,694
    // Barr & Root                       5,989
    val lines = File("input/kentucky/kentucky-$year.txt").readLines()

    val headerRegex = Regex("\\*(\\w+)")
    var counties: List<String> = emptyList()
    var rowCount = 0

    File("output/kentucky/$year-kentucky.csv").bufferedWriter().use { w ->
        for (raw in lines) {
            val line = raw.trimEnd()
            if (line.isBlank()) continue

            val tokens = line.trim().split(Regex("\\s+"))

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
                w.write("Kentucky,$year,$county County,$candidate,${votes[i]}\n")
                rowCount++
            }
        }
    }
    return rowCount
}

fun normalizeKentuckyCsv2012to2020(year: Int): Int {
//    Regex("""\b[A-Z]{2,}\b""").find(line)
    val lines = File("input/kentucky/kentucky-$year.csv").readLines()

    val firstCapsWord = Regex("""\b[A-Z]{2,}\b""")

    val candidates = lines[0].split(",").filter { it.isNotBlank() }.mapNotNull{
        firstCapsWord.find(it)?.value?.lowercase()?.replaceFirstChar { c -> c.titlecase() } ?: it.trim()
    }

    val mainBody = lines.slice(2..lines.size-2).map{ it.split(",") }
    val counties = mainBody.map { it[0] }
    val votes = mainBody.map { it.slice(3..<it.size step 2) }

    File("output/kentucky/$year-kentucky.csv").bufferedWriter().use { w -> votes.forEachIndexed{
        ri: Int, row: List<String> -> row.forEachIndexed { ci: Int, it: String ->
            w.write("Kentucky,$year,${counties[ri]} County," + "${candidates[ci]},$it\n")
    } } }

    return counties.size*candidates.size
}

fun normalizeKentuckyCsv2024(): Int {
    val candidateMap = mapOf(
        "Donald J. TRUMP" to "Trump",
        "Kamala D. HARRIS" to "Harris",
        "Robert F. KENNEDY JR." to "Kennedy",
        "Shiva AYYADURAI" to "Ayyadurai",
        "Chase OLIVER" to "Oliver",
        "Write-ins" to "Write-ins"
    )


    val presidentCsv = File("input/kentucky/kentucky-2024.csv").readLines().map { it.split(",") }
        .filter { it[2].startsWith("Pr") && it[4] in candidateMap.keys}

    val countyCandidateToVotesMap = presidentCsv.groupBy{ listOf(it[0], it[4]) }.mapValues {
            (_, rows) -> rows.sumOf { it[6].trim().toInt() }
    }

    File("output/kentucky/2024-kentucky.csv").bufferedWriter().use { w -> countyCandidateToVotesMap.forEach {
        w.write("Kentucky,2024,${it.key[0]} County,${candidateMap[it.key[1]]},${it.value}\n")
    }}

    return countyCandidateToVotesMap.size
}

fun normalizeKentuckyCsv(year: Int) {
    println("Wrote ${when (year) {
        2004, 2008 -> normalizeKentucky20042008(year)
        2024 -> normalizeKentuckyCsv2024()
        else -> normalizeKentuckyCsv2012to2020(year)
    }} rows to output/kentucky/$year-kentucky.csv")
}

fun normalizeMarylandCsv2004(year: Int): Int {
    val voteRegex = Regex("""[\d,]+""")
    val candidateRegex = Regex("""\s+""")
    var candidates = emptyList<String>()

    val rows: List<String> = buildList {
        File("input/maryland/maryland-$year.csv").forEachLine { line ->
            val cells = line.split(';').map { it.trim() }

            when (cells[0]) {
                "Total", "Totals" -> return@forEachLine
                "County" -> {
                    candidates = cells.drop(1).map { header ->
                        when {
                            header.contains("Write") -> "Write-ins"
                            header.contains('/') -> header.substringBefore('/').trim().split(candidateRegex).last()
                            else -> header.trim().split(candidateRegex).dropLast(3).last()
                        }
                    }
                    return@forEachLine
                }
            }

            val county = cells[0]
            cells.drop(1)
                .mapIndexed { i, cell -> candidates[i] to voteRegex.find(cell)!!.value.replace(",", "").toInt() }
                .groupingBy { it.first }
                .fold(0) { acc, pair -> acc + pair.second }
                .forEach { (name, total) -> add("Maryland,$year,$county,$name,$total") }
        }
    }

    File("output/maryland/$year-maryland.csv").writeText(rows.joinToString("\n", postfix = "\n"))
    return rows.size
}

fun normalizeMarylandCsv2008(year: Int): Int {
    val voteRegex = Regex("""[\d,]+""")
    val candidateRegex = Regex("""\s+""")
    var candidates = emptyList<String>()

    val rows: List<String> = buildList {
        File("input/maryland/maryland-$year.csv").forEachLine { line ->
            val cells = line.split(';').map { it.trim() }

            when (cells[0]) {
                "Total", "Totals" -> return@forEachLine
                "County" -> {
                    candidates = cells.drop(1).map { header ->
                        when {
                            header.contains("Write") -> "Write-ins"
                            header.startsWith("Other") -> "Write-ins"
                            header.contains('/') -> header.substringBefore('/').trim().split(candidateRegex).last()
                            else -> header.trim().split(candidateRegex).dropLast(3).last()
                        }
                    }
                    return@forEachLine
                }
            }

            val county = cells[0]
            cells.drop(1)
                .mapIndexed { i, cell -> candidates[i] to voteRegex.find(cell)!!.value.replace(",", "").toInt() }
                .groupingBy { it.first }
                .fold(0) { acc, pair -> acc + pair.second }
                .forEach { (name, total) -> add("""Maryland,$year,${if (county.endsWith("ty")) county else "$county County"},$name,$total""") }
        }
    }

    File("output/maryland/$year-maryland.csv").writeText(rows.joinToString("\n", postfix = "\n"))
    return rows.size
}

fun normalizeMarylandCsv2012to2020(year: Int): Int {
    val candidateRegex = Regex("""([^\s,]+)\s*(?:,|$)""")

    val presidentCsv: List<List<String>> =
        File("input/maryland/maryland-$year.csv").reader().use { reader ->
            CSVParser.parse(reader, CSVFormat.DEFAULT).records
                .map { it.toList() }
                .filter { it[7].startsWith("President -") }
        }

    val countyCandidateToVotesMap = presidentCsv.groupBy{
        listOf(it[0], if (it[10].isBlank()) candidateRegex.find(it[5])?.groupValues?.get(1) ?: it[7] else "Write-ins")
    }.mapValues { (_, rows) -> rows.sumOf { (if (year == 2024)  it[21] else it[11]).toIntOrNull() ?: 0 } }

    File("output/maryland/$year-maryland.csv").bufferedWriter().use { w -> countyCandidateToVotesMap.forEach { (key, vote) ->
        w.write("Maryland,$year,${MARYLANDCOUNTIESLIST[key[0].toInt() - 1]},${key[1]},${vote}\n")
    }}

    return countyCandidateToVotesMap.size
}

fun normalizeMarylandCsv2024(): Int {
    val candidateRegex = Regex("""(\S+)(?=\s+and\s|,\s*Jr\.)""")

    val presidentCsv: List<List<String>> =
        File("input/maryland/maryland-2024.csv").reader().use { reader ->
            CSVParser.parse(reader, CSVFormat.DEFAULT).records
                .map { record -> record.toList() }
                .filter { row -> row[5].startsWith("President -") }
        }

    val countyCandidateToVotesMap = presidentCsv.groupBy{ listOf(it[1], if (it[10].isBlank()) candidateRegex.find(it[7])?.value else "Write-ins") }.mapValues {
        (_, rows) -> rows.sumOf {
            it.slice(11..20 step 2).sumOf { value ->
                value.trim().toIntOrNull() ?: 0
            }
        }
    }

    File("output/maryland/2024-maryland.csv").bufferedWriter().use { w -> countyCandidateToVotesMap.forEach {
        w.write("Maryland,2024,${it.key[0]},${it.key[1]},${it.value}\n")
    }}

    return countyCandidateToVotesMap.size
}

fun normalizeMarylandCsv(year: Int) {
    println("Wrote ${when (year) {
        2004 -> normalizeMarylandCsv2004(year)
        2008 -> normalizeMarylandCsv2008(year)    
        2024 -> normalizeMarylandCsv2024()
        else -> normalizeMarylandCsv2012to2020(year)
    }} rows to output/maryland/$year-maryland.csv")
}

fun normalizeVirginiaCsv(year: Int) {
    val lines = File("input/virginia/$year-virginia.csv").readLines()

    var candidates = lines[0].split(",")
    candidates = when (year) {
        2008 -> {
            candidates.slice(2..(candidates.size - 4))
                .map { it: String -> it.split(" ")[it.split(" ").indexOf("and") - 1] }
        }
        2024 -> {
            candidates.slice(2..(candidates.size - 3))
                .map { it: String -> it.split(" ").last() }
        }
        else -> {
            candidates.slice(2..(candidates.size - 4))
                .map { it: String -> it.split(" ").last() }
        }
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