package org.tapalong

import org.junit.Assert.*
import org.junit.Test

class BrightnessTest {
    private val row = Control("brightness", Box(28, 1235, 1024, 281))
    private val heading = Control("brightness", Box(79, 1269, 232, 66))
    private val bar = Control("other", Box(169, 1368, 832, 90), slider = true)
    private val adaptive = Control("adaptive brightness", Box(79, 1556, 461, 66))

    @Test fun galaxyDisplayUsesTheActualSliderWithOrWithoutViewIds() {
        for (slider in listOf(bar, bar.copy(name = "brightness"))) {
            val controls = listOf(row, heading, slider, adaptive)
            assertEquals(Hint(Step.BRIGHTNESS, bar.box), Routes.next(Destination.BRIGHTNESS, controls))
            assertEquals(bar.box, Routes.options(controls)["Brightness"])
        }
    }

    @Test fun rejectsOtherSlidersAndConflictingTargets() {
        assertNull(Brightness.slider(listOf(row, heading, bar.copy(box = adaptive.box))))
        assertNull(Brightness.slider(listOf(row, bar, bar.copy(box = heading.box))))
        assertNull(Brightness.slider(listOf(row, bar.copy(name = "font size"))))
        assertNull(Brightness.slider(listOf(adaptive, bar)))
        assertFalse(Brightness.matchesId("com.android.settings:id/auto_brightness"))
        assertTrue(Brightness.matchesId("com.android.settings:id/brightness_seekbar"))
    }
}
