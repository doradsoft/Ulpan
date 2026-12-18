package com.doradsoft.ulpan.impact

import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

/** Passed to AndroidJUnitRunner via -e listener. The file is private to the debug app. */
class ImpactListener : CoverageListener(
    File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "impact.tsv"),
)
