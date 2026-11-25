package org.example

import java.io.File

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
fun main() {
    for (year in listOf(2008, 2012, 2016, 2020, 2024)) {
        normalizeVirginiaCsv(year)
    }
}

fun normalizeKentucky2008() {

}

fun normalizeVirginiaCsv(year: Int) {
    val lines = File("input/virginia/$year-virginia.csv").readText().split("\n")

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


    println(candidates)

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
}