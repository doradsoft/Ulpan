package com.doradsoft.ulpan.impact

import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.JUnitCore
import org.junit.runner.Request
import org.junit.runner.manipulation.Filter
import java.io.File

object ImpactRunner {
    @JvmStatic
    fun main(args: Array<String>) {
        val dir = File(args[0])
        val output = dir.resolve("jvm.tsv")
        output.writeText("")
        val product = dir.resolve("classes.tsv").readLines().mapTo(hashSetOf()) { it.substringBefore('\t') }
        val selected = args[1].takeUnless { it == "--all" }?.split(',')?.toSet()
        val loader = javaClass.classLoader
        val classes = args.drop(2).flatMap { path ->
            val root = File(path)
            root.walkTopDown().filter { it.extension == "class" }.map {
                val name = it.relativeTo(root).invariantSeparatorsPath.removeSuffix(".class").replace('/', '.')
                Class.forName(name, false, loader)
            }.filter { type -> type.methods.any { it.isAnnotationPresent(Test::class.java) } }
        }.distinct().sortedBy { it.name }
        var request = Request.classes(*classes.toTypedArray())
        if (selected != null) {
            request = request.filterWith(object : Filter() {
                override fun describe() = "Selected methods"
                override fun shouldRun(test: Description): Boolean =
                    if (test.isTest) test.id in selected else test.children.any { shouldRun(it) }
            })
        }
        val junit = JUnitCore()
        junit.addListener(CoverageListener(output, product))
        val result = junit.run(request)
        result.failures.forEach { System.err.println(it.trace) }
        println("Ran ${result.runCount} JVM tests, ${result.failureCount} failed, ${result.ignoreCount} ignored.")
        check(result.wasSuccessful() && result.runCount > 0) { "JVM test run failed or empty" }
        val observed = output.readLines().map { it.substringBefore('\t') }
        check(observed.size == result.runCount + result.ignoreCount && observed.toSet().size == observed.size)
        check(selected == null || selected == observed.toSet()) { "JVM tests did not match the selection" }
    }
}
