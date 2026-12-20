package org.tapalong

import org.junit.Assert.*
import org.junit.Test

class GuidanceTest {
    private val box = Box(4, 8, 100, 50)
    private val font = Control("font size", box)
    private val slider = Control("", box, slider = true)

    @Test fun recognizesQuestions() {
        assertTrue(English.wantsLargerText("How do I make the letters bigger?"))
        assertFalse(English.wantsLargerText("don't increase font size"))
        assertFalse(English.wantsLargerText("make text smaller"))
    }

    @Test fun navigatesFromAnySupportedScreen() {
        assertEquals(Hint(Step.DISPLAY, box), English.next(listOf(Control("display", box))))
        assertEquals(Step.SIZE, English.next(listOf(Control("display size and text", box))).step)
        assertEquals(Step.FONT, English.next(listOf(font)).step)
        assertEquals(Step.ADJUST, English.next(listOf(font, slider)).step)
        assertEquals(Step.MAX, English.next(listOf(font, slider.copy(max = true))).step)
    }

    @Test fun refusesAmbiguity() {
        assertEquals(Step.LOST, English.next(emptyList()).step)
        assertEquals(Step.LOST, English.next(listOf(font, font)).step)
        assertEquals(Step.LOST, English.next(listOf(font, slider, slider)).step)
        assertEquals(Step.LOST, English.next(listOf(font, slider.copy(name = "brightness"))).step)
    }

    @Test fun choosesSpecificallyNamedSlider() {
        val target = slider.copy(name = "font size", box = box.copy(y = 125))
        assertEquals(target.box, English.next(listOf(target)).target)
        assertEquals(Step.LOST, English.next(listOf(font, slider, Control("display size", box))).step)
        assertEquals(target.box, English.next(listOf(font, slider, target)).target)
    }
}
