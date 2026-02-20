/*
 * Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package org.jetbrains.amper.plugins.spotbugs

import org.jetbrains.amper.plugins.Configurable
import java.nio.file.Path

/**
 * SpotBugs plugin configuration settings.
 */
@Configurable
interface SpotbugsSettings {
    /**
     * Threshold of minimum bug severity to report.
     * Controls which bugs are reported based on their confidence level.
     */
    val threshold: Threshold get() = Threshold.DEFAULT

    /**
     * Effort of the bug finders.
     * Higher effort means more thorough analysis but slower execution.
     */
    val effort: Effort get() = Effort.DEFAULT

    /**
     * Maximum bug ranking to record.
     * Bugs with a rank higher than this value will not be reported.
     * Rank ranges from 1 (most scary) to 20 (least scary).
     * If null, all bugs are reported regardless of rank.
     */
    val maxRank: Int?

    /**
     * Include filter file path.
     * Only bugs matching the filters in this file are reported.
     */
    val includeFilterFile: Path?

    /**
     * Exclude filter file path.
     * Bugs matching the filters in this file are not reported.
     */
    val excludeFilterFile: Path?

    /**
     * Baseline file path (exclude bugs file).
     * Bugs found in this baseline file won't be reported.
     * This is useful for suppressing known issues.
     */
    val excludeBugsFile: Path?

    /**
     * Restrict analysis to the given comma-separated list of classes and packages.
     * Example: "com.example.-,com.other.SpecificClass"
     * The "-" suffix indicates all classes in the package.
     */
    val onlyAnalyze: String?

    /**
     * Comma-delimited list of visitor/detector names to run.
     * If specified, only these detectors will be executed.
     */
    val visitors: String?

    /**
     * Comma-delimited list of visitor/detector names to omit.
     * These detectors will not be executed.
     */
    val omitVisitors: String?

    /**
     * Selectively enable/disable detectors.
     * Format: "+DetectorName,-OtherDetector" where + enables and - disables.
     */
    val chooseVisitors: String?

    /**
     * Enable SpotBugs debugging output.
     */
    val debug: Boolean get() = false

    /**
     * Relaxed reporting mode.
     * Suppresses heuristics used to avoid reporting false positives.
     */
    val relaxed: Boolean get() = false

    /**
     * Output empty warning file if no classes are found.
     * Prevents SpotBugs from failing when no class files are specified.
     */
    val noClassOk: Boolean get() = false

    /**
     * Run SpotBugs on test classes in addition to main classes.
     */
    val includeTests: Boolean get() = false

    /**
     * User preferences file path.
     * SpotBugs configuration file in XML format.
     */
    val userPrefs: Path?

    /**
     * Add source directories to SpotBugs.
     * Enables SpotBugs to access source code for better reporting.
     */
    val addSourceDirs: Boolean get() = false
}

/**
 * Bug severity threshold levels for SpotBugs.
 */
enum class Threshold(val argLine: String) {
    /** Report bugs with high confidence only */
    HIGH("-high"),

    /** Report bugs with medium or higher confidence (default) */
    DEFAULT("-medium"),

    /** Report all bugs, including low-confidence ones */
    LOW("-low"),

    /** Report experimental/unstable bug patterns */
    EXPERIMENTAL("-experimental"),
}

/**
 * Analysis effort levels for SpotBugs.
 */
enum class Effort(val argLine: String) {
    /** Minimal effort - faster but may miss some bugs */
    MIN("-effort:min"),

    /** Default effort - balanced speed and thoroughness */
    DEFAULT("-effort:default"),

    /** Maximum effort - most thorough but slower */
    MAX("-effort:max"),
}