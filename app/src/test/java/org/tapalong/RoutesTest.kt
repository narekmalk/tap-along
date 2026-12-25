package org.tapalong

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class RoutesTest {
    @Test fun matchesVisibleTitlesEvenWhenSpokenDescriptionDiffers() {
        assertEquals("display", Routes.title("Display", "Adjust color and screen brightness"))
        assertEquals("connections", Routes.title(null, "Connections\nWi-Fi, Bluetooth"))
        assertEquals("wi-fi", Routes.title("Wi-Fi", ""))
        assertNull(Routes.title(null, "Display\nConnections"))
        assertNull(Routes.title("Private account", null))
    }

    @Test fun commonRequestsNeedNoModelGuess() = runBlocking {
        val examples = mapOf(
            "how can i pair my ear buds" to Destination.BLUETOOTH,
            "I'm running out of space" to Destination.STORAGE,
            "adjust the sound" to Destination.VOLUME,
            "change the picture behind my icons" to Destination.WALLPAPER
        )
        examples.forEach { (words, goal) ->
            assertEquals(goal, EnglishResolver.resolve(words) { error("unnecessary inference") })
        }
        assertNull(EnglishResolver.resolve("how do I stop my phone turning off") { null })
    }

    @Test fun staticHeadingDoesNotHideAnAvailableNavigationRow() {
        val hint = Routes.next(Destination.WIFI, listOf(row("internet").copy(navigation = false), row("connections")))
        assertEquals("Connections", hint.label)
    }
    @Test fun directMatchesAndAmbiguitySkipInference() = runBlocking {
        assertEquals(Destination.BRIGHTNESS, EnglishResolver.resolve("it's too dim") { error("unexpected") })
        assertNull(EnglishResolver.resolve("wi fi and bluetooth") { error("unexpected") })
        assertEquals(Destination.STORAGE, EnglishResolver.resolve("how much room do I have") { Destination.STORAGE })
    }
    private val box = Box(4, 20, 72, 32)
    private fun row(name: String) = Control(name, box, navigation = true)

    @Test fun modelCannotInventAnInstruction() {
        assertNull(Destination.parse("Tap delete"))
        assertNull(Destination.parse("WIFI or BLUETOOTH"))
        assertNull(Destination.parse("NONE"))
        assertEquals(Destination.WIFI, Destination.parse(" WIFI\n"))
    }

    @Test fun adaptsToDifferentPhoneMenus() {
        val goal = Destination.BLUETOOTH
        assertEquals("Connections", Routes.next(goal, listOf(row("connections"))).label)
        assertEquals("Connected devices", Routes.next(goal, listOf(row("connected devices"))).label)
        assertEquals("Connection preferences", Routes.next(goal, listOf(row("connection preferences"))).label)
        assertEquals(Step.FOUND, Routes.next(goal, listOf(row("bluetooth"))).step)
    }

    @Test fun neverDirectsTapsOnDuplicateOrStaticNavigationLabels() {
        val row = row("display")
        assertEquals(Step.LOST, Routes.next(Destination.BRIGHTNESS, listOf(row, row)).step)
        assertEquals(Step.LOST, Routes.next(Destination.TIMEOUT, listOf(row.copy(navigation = false))).step)
        assertEquals(Step.LOST, Routes.next(Destination.DARK, emptyList()).step)
    }

    @Test fun highlightsActualDestinationBeforeParent() {
        val controls = listOf(row("display"), row("screen timeout"))
        assertEquals(Hint(Step.FOUND, box, "Screen timeout"), Routes.next(Destination.TIMEOUT, controls))
    }

    @Test fun allDestinationsAreReachable() {
        Destination.entries.filterNot { it == Destination.TEXT }.forEach {
            val name = it.title.lowercase()
            assertTrue(Routes.known(name))
            assertEquals(Step.FOUND, Routes.next(it, listOf(row(name))).step)
        }
        assertEquals(Step.NAVIGATE, Routes.next(Destination.TEXT, listOf(row("font size and style"))).step)
    }
}
