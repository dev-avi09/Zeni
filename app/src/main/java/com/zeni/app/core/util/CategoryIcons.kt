package com.zeni.app.core.util

/** Maps the icon keys stored on categories to simple glyphs used by the UI. */
object CategoryIcons {
    private val glyphs = mapOf(
        "wallet" to "💰",
        "piggy" to "🐷",
        "laptop" to "💻",
        "briefcase" to "💼",
        "chart" to "📈",
        "gift" to "🎁",
        "plus" to "➕",
        "restaurant" to "🍽️",
        "cart" to "🛒",
        "bus" to "🚌",
        "home" to "🏠",
        "bolt" to "⚡",
        "health" to "🩺",
        "bag" to "🛍️",
        "play" to "🎬",
        "book" to "📚",
        "repeat" to "🔁",
        "plane" to "✈️",
        "minus" to "➖",
        "tag" to "🏷️",
    )

    fun glyph(key: String): String = glyphs[key] ?: "🔹"
}
