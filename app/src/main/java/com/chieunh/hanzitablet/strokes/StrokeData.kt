package com.chieunh.hanzitablet.strokes

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Stroke-order data for one Hanzi, from Make Me a Hanzi / hanzi-writer-data.
 *
 * Coordinates live in a 1024x1024 box with the y axis pointing up and the
 * baseline at y = 900 (the SVG transform is `translate(0, 900) scale(1, -1)`).
 */
data class CharStrokes(
    val char: String,
    /** SVG outline path of each stroke, in writing order. */
    val strokePaths: List<String>,
    /** Median (centre line) of each stroke, in writing direction. */
    val medians: List<List<StrokePoint>>
) {
    val strokeCount: Int get() = strokePaths.size
}

data class StrokePoint(val x: Float, val y: Float)

object StrokeDataParser {

    /** Returns null for malformed or empty data instead of throwing. */
    fun parse(char: String, json: String): CharStrokes? = runCatching {
        val obj = JSONObject(json)
        val s = obj.getJSONArray("s")
        val m = obj.getJSONArray("m")
        val paths = (0 until s.length()).map { s.getString(it) }
        val medians = (0 until m.length()).map { i ->
            val pts = m.getJSONArray(i)
            (0 until pts.length()).map { j ->
                val p = pts.getJSONArray(j)
                StrokePoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat())
            }
        }
        if (paths.isEmpty() || paths.any { it.isBlank() } || medians.size != paths.size) {
            null
        } else {
            CharStrokes(char, paths, medians)
        }
    }.getOrNull()

    fun assetPathFor(char: String): String = "strokes/%04x.json".format(char.codePointAt(0))
}

/** Loads bundled stroke data from `assets/strokes/` (fully offline) with an in-memory cache. */
class StrokeDataRepository private constructor(private val context: Context) {

    private val cache = ConcurrentHashMap<String, Result<CharStrokes?>>()

    suspend fun load(char: String): CharStrokes? = withContext(Dispatchers.IO) {
        if (char.isEmpty()) return@withContext null
        cache.getOrPut(char) {
            runCatching {
                val json = context.assets.open(StrokeDataParser.assetPathFor(char))
                    .bufferedReader().use { it.readText() }
                StrokeDataParser.parse(char, json)
            }
        }.getOrNull()
    }

    companion object {
        @Volatile
        private var instance: StrokeDataRepository? = null

        fun get(context: Context): StrokeDataRepository =
            instance ?: synchronized(this) {
                instance ?: StrokeDataRepository(context.applicationContext).also { instance = it }
            }
    }
}
