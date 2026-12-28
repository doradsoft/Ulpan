package com.doradsoft.ulpan.impact

import org.jacoco.core.analysis.Analyzer
import org.jacoco.core.analysis.CoverageBuilder
import org.jacoco.core.data.ExecutionDataReader
import org.jacoco.core.data.ExecutionDataStore
import java.io.File
import java.util.Base64

/** Merge passing test probes before counting lines, including product classes never loaded by a test. */
object ImpactLines {
    @JvmStatic
    fun main(args: Array<String>) {
        val dir = File(args.single())
        val classes = dir.resolve("classes.tsv").readLines().associate {
            it.substringBefore('\t') to it.substringAfter('\t')
        }
        val sources = classes.values.toSet()
        val data = ExecutionDataStore()
        dir.resolve("probes.tsv").forEachLine { line ->
            val (case, payload) = line.split('\t')
            val reader = ExecutionDataReader(Base64.getDecoder().decode(payload).inputStream())
            var hits = 0
            reader.setExecutionDataVisitor { entry ->
                if (entry.name in classes && entry.hasHits()) {
                    data.put(entry)
                    hits++
                }
            }
            reader.read()
            check(hits > 0) { "No application probes for $case" }
        }

        // The unit-test runtime contains the original class files, before Android's offline instrumentation.
        val coverage = CoverageBuilder()
        val analyzer = Analyzer(data, coverage)
        val loader = checkNotNull(javaClass.classLoader)
        for (name in classes.keys) {
            val input = checkNotNull(loader.getResourceAsStream("$name.class")) {
                "Missing uninstrumented class $name"
            }
            input.use { analyzer.analyzeClass(it, name) }
        }
        check(coverage.noMatchClasses.isEmpty()) {
            "Stale JaCoCo class IDs: " + coverage.noMatchClasses.joinToString { it.name }
        }
        dir.resolve("lines.tsv").bufferedWriter().use { output ->
            for (source in coverage.sourceFiles) {
                val path = "android/app/src/main/java/${source.packageName}/${source.name}"
                if (path !in sources) continue
                val lines = (source.firstLine..source.lastLine).filter {
                    it > 0 && source.getLine(it).instructionCounter.totalCount > 0
                }
                val hit = lines.filter { source.getLine(it).instructionCounter.coveredCount > 0 }
                if (lines.isNotEmpty()) output.appendLine("$path\t${lines.joinToString(",")}\t${hit.joinToString(",")}")
            }
        }
    }
}
