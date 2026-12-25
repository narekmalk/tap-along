package org.tapalong

import android.content.Context

object Smart {
    const val available = false
    fun release() = Unit
    fun modelName(context: Context) = ""
    suspend fun guide(context: Context, goal: String, labels: List<String>): String = ""
    suspend fun resolve(context: Context, question: String): Destination? = null
}
