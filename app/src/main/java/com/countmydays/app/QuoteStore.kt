package com.countmydays.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

data class Quote(
    val id: Int,
    val text: String,
    val author: String,
    val category: String
) {
    val categoryLabel: String
        get() = category.replaceFirstChar { it.uppercase() }
}

/**
 * Loads the bundled offline quote library (app/src/main/assets/quotes.json) once and
 * picks one quote per 8-hour window.
 *
 * The current quote is locked for a full 8-hour window and persisted in SharedPreferences,
 * so opening the app (or widget/notification updates) repeatedly inside the window always
 * returns the SAME quote. Only once 8 hours have passed does it move to the next quote.
 *
 * Quotes are drawn from a persisted random order (a "deck") so no quote repeats until every
 * one of the 741 quotes has been shown. When the deck is exhausted a new random order is
 * generated - that reshuffle therefore happens at most once per full deck, never on app start.
 */
object QuoteStore {

    data class IndexedQuote(
        val quote: Quote,
        /** 1-based position in the current deck (1 to total). */
        val position: Int,
        val total: Int
    )

    @Volatile
    private var cache: List<Quote>? = null

    private const val ASSET_NAME = "quotes.json"
    private const val PREFS_FILE = "countmydays_quotes"

    /** Minimum time between quote changes: 8 hours. */
    private const val WINDOW_MS = 8L * 60 * 60 * 1000

    private const val KEY_LAST_CHANGE_TIME = "quote_last_change_time_v2"
    private const val KEY_SHUFFLED_ORDER = "quote_shuffled_order_v2"
    private const val KEY_DECK_POSITION = "quote_deck_position_v2"

    fun all(context: Context): List<Quote> {
        return cache ?: synchronized(this) {
            cache ?: load(context).also { cache = it }
        }
    }

    /**
     * Returns the quote for the current 8-hour window. Safe to call from UI, widget and
     * notification code: within a window every call returns the exact same quote without
     * modifying state. Only when the window has elapsed does it advance to the next quote.
     */
    @Synchronized
    fun quoteForToday(context: Context): IndexedQuote {
        val quotes = all(context)
        val prefs: SharedPreferences =
            context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

        val now = System.currentTimeMillis()
        val lastChange = prefs.getLong(KEY_LAST_CHANGE_TIME, 0L)
        val elapsed = now - lastChange
        val windowElapsed = lastChange == 0L || elapsed < 0L || elapsed >= WINDOW_MS

        var order = getShuffledOrder(prefs, quotes.size)
        var position = prefs.getInt(KEY_DECK_POSITION, -1)

        if (position !in order.indices) {
            // No valid current quote yet: start at the first quote of the deck.
            position = 0
            saveOrder(prefs, order)
            prefs.edit()
                .putInt(KEY_DECK_POSITION, position)
                .putLong(KEY_LAST_CHANGE_TIME, now)
                .apply()
        } else if (windowElapsed) {
            val nextPosition = position + 1
            if (nextPosition < order.size) {
                // Continue through the same deck: no quote repeats until all are shown.
                position = nextPosition
                prefs.edit()
                    .putInt(KEY_DECK_POSITION, position)
                    .putLong(KEY_LAST_CHANGE_TIME, now)
                    .apply()
            } else {
                // Deck exhausted: all quotes have been shown. Shuffle a new deck, making
                // sure the first quote differs from the one just shown.
                val previousIndex = order[position]
                val newOrder = shuffleAvoidingFirst(quotes.size, previousIndex)
                order = newOrder
                position = 0
                saveOrder(prefs, newOrder)
                prefs.edit()
                    .putInt(KEY_DECK_POSITION, position)
                    .putLong(KEY_LAST_CHANGE_TIME, now)
                    .apply()
            }
        }

        return IndexedQuote(quotes[order[position]], position + 1, quotes.size)
    }

    /** Forces a new random deck and picks its first quote immediately. */
    @Synchronized
    fun resetCycle(context: Context) {
        val quotes = all(context)
        val prefs: SharedPreferences =
            context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val newOrder = (0 until quotes.size).toList().shuffled()
        saveOrder(prefs, newOrder)
        prefs.edit()
            .putInt(KEY_DECK_POSITION, 0)
            .putLong(KEY_LAST_CHANGE_TIME, now)
            .apply()
    }

    private fun shuffleAvoidingFirst(total: Int, forbiddenFirst: Int): List<Int> {
        if (total <= 1) return (0 until total).toList()
        val order = (0 until total).toList().shuffled().toMutableList()
        if (order[0] == forbiddenFirst) {
            // Swap with the first element that is not the forbidden index.
            val swapWith = order.indexOfFirst { it != forbiddenFirst }
            if (swapWith > 0) {
                val tmp = order[0]
                order[0] = order[swapWith]
                order[swapWith] = tmp
            }
        }
        return order
    }

    private fun getShuffledOrder(prefs: SharedPreferences, total: Int): List<Int> {
        val raw = prefs.getString(KEY_SHUFFLED_ORDER, null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
            if (parsed.size == total && parsed.toSet().size == total &&
                parsed.all { it in 0 until total }
            ) {
                return parsed
            }
        }
        val newOrder = (0 until total).toList().shuffled()
        saveOrder(prefs, newOrder)
        return newOrder
    }

    private fun saveOrder(prefs: SharedPreferences, order: List<Int>) {
        prefs.edit().putString(KEY_SHUFFLED_ORDER, order.joinToString(",")).apply()
    }

    private fun load(context: Context): List<Quote> {
        val json = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val quotes = ArrayList<Quote>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            quotes.add(
                Quote(
                    id = obj.getInt("id"),
                    text = obj.getString("text"),
                    author = obj.getString("author"),
                    category = obj.getString("category")
                )
            )
        }
        require(quotes.isNotEmpty()) { "quotes.json must contain at least one quote" }
        return quotes
    }
}
