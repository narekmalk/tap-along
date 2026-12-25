package org.tapalong

import org.junit.Assert.*
import org.junit.Test

class MenuTest {
    private val box = Box(10, 10, 240, 64)
    private fun item(name: String) = Control(name, box, navigation = true)
    private val display = item("display")
    private val sounds = item("sounds and vibration")
    private val lost = Hint(Step.LOST)

    @Test fun onlyCanonicalVisibleMenuTitlesAreOffered() {
        val options = Routes.options(listOf(display, item("alice@example.org"), item("reset"),
            item("general management").copy(navigation = false), sounds.copy(slider = true)))
        assertEquals(mapOf("Display" to box), options)
        assertFalse(MenuPrompt.build("Read text", options.keys.toList()).contains("alice@"))
    }

    @Test fun duplicateOrMissingTargetsAreRejected() {
        assertTrue(Routes.options(listOf(display, display)).isEmpty())
        assertNull(Routes.validated("Tap Display", Routes.options(listOf(sounds))))
    }

    @Test fun onlyOneExactInstructionIsAccepted() {
        val options = Routes.options(listOf(display, sounds))
        val expected = Hint(Step.NAVIGATE, box, "Display")
        assertEquals(expected, Routes.validated("Tap Display.", options))
        assertEquals(expected, Routes.validated("display", options))
        for (invalid in listOf("", "NONE", "Unknown", "Tap Display and then reset", "Display\nDisplay", "Tap 1")) {
            assertNull(Routes.validated(invalid, options))
        }
    }

    @Test fun validatedChoiceUsesLatestCoordinates() {
        val moved = box.copy(y = 410)
        assertEquals(moved, Routes.validated("Display", Routes.options(listOf(display.copy(box = moved))))?.target)
    }

    @Test fun wrongMenuDoesNotOverrideKnownRoute() {
        val controls = listOf(sounds, display)
        val options = Routes.options(controls)
        val fallback = Routes.next(Destination.VOLUME, controls)
        assertEquals(fallback, Routes.choose(Destination.VOLUME, "Display", options, fallback))
        assertEquals(lost, Routes.choose(Destination.WIFI, "Display", options, lost))
        assertEquals(fallback, Routes.choose(Destination.VOLUME, "", options, fallback))
    }

    @Test fun newGoalsCanNavigateWithoutAPredefinedTask() {
        val options = Routes.options(listOf(display, item("general management")))
        assertEquals(Hint(Step.NAVIGATE, box, "General management"),
            Routes.choose(null, "General management", options, lost, "Change my keyboard language"))
        assertEquals(lost, Routes.choose(null, "Display", options, lost, "Change my keyboard language"))
        assertEquals(lost, Routes.choose(null, "General management", options, lost, "Order a taxi"))
    }

    @Test fun togglesAreOnlyLocated() {
        val options = Routes.options(listOf(item("bluetooth").copy(navigation = false)))
        assertEquals(Hint(Step.FOUND, box, "Bluetooth"), Routes.choose(null, "Tap Bluetooth", options, lost,
            "Pair earbuds"))
    }
}
