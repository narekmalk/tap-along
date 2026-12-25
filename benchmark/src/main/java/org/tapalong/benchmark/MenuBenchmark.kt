package org.tapalong.benchmark

import android.app.Instrumentation
import android.os.Bundle
import android.os.SystemClock
import org.tapalong.LocalModel
import org.tapalong.MenuPrompt
import java.io.File

class MenuBenchmark : Instrumentation() {
    private val main = listOf("Connections", "Sounds and vibration", "Notifications", "Display",
        "Wallpaper and style", "Device care", "General management")
    private val cases = listOf(
        Triple("Pair my earbuds", main, "Connections"),
        Triple("Pair my earbuds", listOf("Wi-Fi", "Bluetooth", "Data usage"), "Bluetooth"),
        Triple("My screen turns off too quickly", main, "Display"),
        Triple("Keep the screen awake longer", listOf("Brightness", "Screen timeout", "Font size and style"), "Screen timeout"),
        Triple("Check how much space is left", main, "Device care"),
        Triple("Change the picture behind the icons", main, "Wallpaper and style"),
        Triple("Change my keyboard language", main, "General management"),
        Triple("Find Bluetooth", listOf("Wallpaper and style", "Storage", "Battery"), null),
        Triple("I want to set the clock", main.reversed(), "General management"),
        Triple("Adjust how loud my phone rings", main.reversed(), "Sounds and vibration"),
        Triple("Change how fast the screen scrolls", listOf("Motion smoothness", "Font size", "Screen timeout"), "Motion smoothness"),
        Triple("Order a taxi", main, null)
    )

    override fun onCreate(arguments: Bundle?) = start()

    override fun onStart() {
        val results = Bundle()
        try {
            val file = File(targetContext.filesDir, "model.litertlm")
            check(file.isFile)
            val start = SystemClock.elapsedRealtime()
            LocalModel(file.absolutePath, targetContext.cacheDir.absolutePath).use { model ->
                model.initialize()
                results.putLong("initMs", SystemClock.elapsedRealtime() - start)
                var score = 0
                for ((i, test) in cases.withIndex()) {
                    val (goal, labels, expected) = test
                    val before = SystemClock.elapsedRealtime()
                    val raw = model.generate(MenuPrompt.build(goal, labels))
                    val ms = SystemClock.elapsedRealtime() - before
                    val choice = MenuPrompt.select(raw, labels)
                    if (choice == expected) score++
                    results.putString("case$i", "$ms ms, ${choice ?: "abstained"} [${raw.take(70)}]")
                }
                results.putInt("correct", score)
                results.putString("peak", File("/proc/self/status").useLines { lines ->
                    lines.firstOrNull { it.startsWith("VmHWM:") }
                })
            }
            finish(0, results)
        } catch (error: Throwable) {
            results.putString("failure", error.javaClass.simpleName + " " + error.message?.take(140))
            finish(1, results)
        }
    }
}
