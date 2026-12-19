package com.doradsoft.ulpan.impact

import org.jacoco.core.data.ExecutionDataReader
import org.jacoco.core.data.ExecutionDataWriter
import org.junit.runner.Description
import org.junit.runner.notification.Failure
import org.junit.runner.notification.RunListener
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.reflect.InvocationTargetException
import java.util.Base64

internal val Description.id get() = "$className#$methodName"

/** JaCoCo probes are process-wide. Both runners must execute tests serially. */
open class CoverageListener(
    private val output: File,
    private val productClasses: Set<String>? = null,
) : RunListener() {
    // AGP supplies the offline agent on Android, and -javaagent supplies it on the JVM.
    private val agent by lazy { Class.forName("org.jacoco.agent.rt.RT").getMethod("getAgent").invoke(null) }
    private val snapshot by lazy {
        Class.forName("org.jacoco.agent.rt.IAgent").getMethod("getExecutionData", Boolean::class.javaPrimitiveType)
    }
    private var active: String? = null
    private var startedAt = 0L
    private var outcome = "passed"

    private fun drain() = snapshot.invoke(agent, true) as ByteArray

    override fun testStarted(description: Description) {
        check(active == null) { "Overlapping tests cannot share coverage probes" }
        try {
            drain()
        } catch (error: InvocationTargetException) {
            // On Android the offline agent first starts when a covered class runs.
            if (error.cause !is IllegalStateException) throw error
        }
        active = description.id
        startedAt = System.nanoTime()
        outcome = "passed"
    }

    override fun testFailure(failure: Failure) { outcome = "failed" }
    override fun testAssumptionFailure(failure: Failure) { outcome = "skipped" }
    override fun testIgnored(description: Description) { output.appendText("${description.id}\tskipped\n") }

    override fun testFinished(description: Description) {
        check(active == description.id) { "Unexpected test completion: ${description.id}" }
        val milliseconds = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(1L)
        val hits = sortedSetOf<String>()
        val reader = ExecutionDataReader(drain().inputStream())
        val probes = ByteArrayOutputStream()
        val writer = ExecutionDataWriter(probes)
        reader.setSessionInfoVisitor { }
        reader.setExecutionDataVisitor { entry ->
            val name = entry.name
            if (entry.hasHits() && name.startsWith("com/doradsoft/ulpan/") &&
                (productClasses == null || name in productClasses)
            ) {
                hits += name
                writer.visitClassExecution(entry)
            }
        }
        reader.read()
        writer.flush()
        val encoded = Base64.getEncoder().encodeToString(probes.toByteArray())
        output.appendText((listOf(description.id, outcome, encoded) + hits)
            .joinToString("\t", postfix = "\tms=$milliseconds\n"))
        active = null
    }
}
