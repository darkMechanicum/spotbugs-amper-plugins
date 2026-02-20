/*
 * Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package org.jetbrains.amper.plugins.spotbugs

import edu.umd.cs.findbugs.FindBugs2
import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.CompilationArtifact
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.ModuleSources
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.bufferedWriter
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.pathString

@TaskAction
fun executeSpotbugs(
    @Input settings: SpotbugsSettings,
    @Input auxClasspath: Classpath,
    @Input auxJar: CompilationArtifact,
    @Input testAuxClasspath: Classpath?,
    @Input testAuxJar: CompilationArtifact?,
    @Input sources: ModuleSources,
    @Input spotbugsPluginsClasspath: Classpath,
    @Output resultReportPath: Path,
) {
    // Prepare output
    resultReportPath.createParentDirectories()
    resultReportPath.deleteIfExists()

    // Create temporary auxclasspath file
    val auxClasspathFile = createAuxClasspathFile(auxClasspath, testAuxClasspath, settings)

    try {
        // Build SpotBugs arguments
        val args = buildSpotBugsArgs(
            settings = settings,
            auxClasspathFile = auxClasspathFile,
            auxJar = auxJar.artifact,
            testAuxJar = testAuxJar?.artifact,
            sources = sources,
            spotbugsPluginsClasspath = spotbugsPluginsClasspath,
            resultReportPath = resultReportPath
        )

        if (settings.debug) println("SpotBugs arguments: ${args.joinToString(" ")}")

        // Execute SpotBugs in-process
        FindBugs2.main(args.toTypedArray())

        // Verify output was created
        if(!resultReportPath.exists()) System.err.println("SpotBugs did not generate output file: $resultReportPath")

        println("SpotBugs analysis completed successfully")
    } finally {
        // Clean up temporary files
        auxClasspathFile?.let { Files.deleteIfExists(it) }
    }
}

/**
 * Creates a temporary file containing the auxclasspath entries.
 * SpotBugs uses this to resolve dependencies when analyzing classes.
 */
private fun createAuxClasspathFile(
    auxClasspath: Classpath,
    testAuxClasspath: Classpath?,
    settings: SpotbugsSettings,
): Path? {
    val classpathElements = buildList {
        addAll(auxClasspath.resolvedFiles)
        if (settings.includeTests) addAll(testAuxClasspath?.resolvedFiles.orEmpty())
    }

    if (classpathElements.isEmpty()) return null

    return Files.createTempFile("spotbugs-auxcp", ".txt")
        .apply { deleteIfExists() }
        .apply {
            bufferedWriter().use { writer ->
                classpathElements.forEach { writer.write(it.pathString + System.lineSeparator()) }
            }
        }
}

/**
 * Builds the command-line arguments for SpotBugs.
 */
private fun buildSpotBugsArgs(
    settings: SpotbugsSettings,
    auxClasspathFile: Path?,
    auxJar: Path,
    testAuxJar: Path?,
    sources: ModuleSources,
    spotbugsPluginsClasspath: Classpath,
    resultReportPath: Path,
): List<String> = buildList {
    fun addTwo(one: String, two: String) = run { add(one); add(two) }
    
    // User preferences file
    settings.userPrefs?.let { prefs ->
        check(prefs.exists()) { "User preferences file not found: $prefs" }
        addTwo("-userPrefs", prefs.pathString)
    }

    // Output format: XML with messages
    add("-xml:withMessages=${resultReportPath.pathString}")

    // Auxclasspath file
    auxClasspathFile?.let { addTwo("-auxclasspathFromFile", it.pathString) }

    // Effort parameter
    add(settings.effort.argLine)

    // Threshold parameter
    add(settings.threshold.argLine)

    // Debug/progress
    if (settings.debug) add("-progress")

    // SpotBugs plugins
    spotbugsPluginsClasspath.resolvedFiles
        .takeIf { it.isNotEmpty() }
        ?.let { addTwo("-pluginList", it.joinToString(File.pathSeparator) { it.pathString }) }

    // Visitors' control
    settings.visitors?.let { addTwo("-visitors", it) }
    settings.omitVisitors?.let { addTwo("-omitVisitors", it) }
    settings.chooseVisitors?.let { addTwo("-chooseVisitors", it) }

    // Analysis options
    if (settings.relaxed) add("-relaxed")
    
    // Only analyze specific classes/packages
    settings.onlyAnalyze?.let { addTwo("-onlyAnalyze", it) }

    // Filter files
    settings.includeFilterFile?.let { filter ->
        check(filter.exists()) { "Include filter file not found: $filter" }
        addTwo("-include", filter.pathString)
    }

    settings.excludeFilterFile?.let { filter ->
        check(filter.exists()) { "Exclude filter file not found: $filter" }
        addTwo("-exclude", filter.pathString)
    }

    // Baseline file (exclude bugs)
    settings.excludeBugsFile?.let { baseline ->
        check(baseline.exists()) { "Baseline file not found: $baseline" }
        addTwo("-excludeBugs", baseline.pathString)
    }

    // Source directories (for better reporting)
    if (settings.addSourceDirs && sources.sourceDirectories.isNotEmpty()) {
        addTwo("-sourcepath", sources.sourceDirectories.joinToString(File.pathSeparator) { it.pathString })
    }

    // Max rank
    settings.maxRank?.let { addTwo("-maxRank", it.toString()) }

    // SpotBugs needs directories or JAR files to analyze
    // We get the module's own compiled classes from the beginning of the classpath
    // The first entry in compileClasspath is typically the module's output
    add(auxJar.absolutePathString())
    if (settings.includeTests) testAuxJar?.absolutePathString()?.let { add(it) }

    // No class OK
    if (settings.noClassOk) add("-noClassOk")
}