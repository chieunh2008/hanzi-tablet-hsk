package com.chieunh.hanzitablet.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class HskRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("hanzi_tablet_progress", Context.MODE_PRIVATE)
    private val vocabCache = mutableMapOf<Int, List<HskWord>>()
    private val clozeCache = mutableMapOf<Int, List<ClozeQuestion>>()

    suspend fun getVocabForLevels(levels: Set<Int>): List<HskWord> = withContext(Dispatchers.IO) {
        val targetLevels = if (levels.isEmpty()) setOf(1) else levels
        targetLevels.sorted().flatMap { loadVocabLevel(it) }
    }

    suspend fun getClozeForLevels(levels: Set<Int>): List<ClozeQuestion> = withContext(Dispatchers.IO) {
        val targetLevels = if (levels.isEmpty()) setOf(1) else levels
        targetLevels.sorted().flatMap { loadClozeLevel(it) }
    }

    suspend fun getLevelCounts(): Map<Int, Pair<Int, Int>> = withContext(Dispatchers.IO) {
        (1..6).associateWith { lvl ->
            Pair(loadVocabLevel(lvl).size, loadClozeLevel(lvl).size)
        }
    }

    private fun loadVocabLevel(level: Int): List<HskWord> {
        vocabCache[level]?.let { return it }
        val jsonText = context.assets.open("hsk/hsk_$level.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        val result = ArrayList<HskWord>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                HskWord(
                    level = level,
                    simplified = obj.getString("w"),
                    pinyin = obj.optString("p", ""),
                    meaning = obj.optString("m", ""),
                    hanViet = obj.optString("hv", "")
                )
            )
        }
        vocabCache[level] = result
        return result
    }

    private fun loadClozeLevel(level: Int): List<ClozeQuestion> {
        clozeCache[level]?.let { return it }
        val jsonText = context.assets.open("hsk/cloze_$level.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        val result = ArrayList<ClozeQuestion>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                ClozeQuestion(
                    level = level,
                    sentenceBlank = obj.getString("s"),
                    fullSentence = obj.optString("f", ""),
                    answer = obj.getString("a"),
                    pinyin = obj.optString("p", ""),
                    meaning = obj.optString("m", ""),
                    viTranslation = obj.optString("vi", ""),
                    enTranslation = obj.optString("en", "")
                )
            )
        }
        clozeCache[level] = result
        return result
    }

    fun getMasteredWords(): Set<String> {
        return prefs.getStringSet("mastered_words", emptySet())?.toSet() ?: emptySet()
    }

    fun getMistakeWords(): Set<String> {
        return prefs.getStringSet("mistake_words", emptySet())?.toSet() ?: emptySet()
    }

    fun recordCorrect(word: String) {
        val mastered = getMasteredWords().toMutableSet()
        val mistakes = getMistakeWords().toMutableSet()
        mastered.add(word)
        mistakes.remove(word)
        prefs.edit()
            .putStringSet("mastered_words", mastered)
            .putStringSet("mistake_words", mistakes)
            .apply()
    }

    fun recordWrong(word: String) {
        val mistakes = getMistakeWords().toMutableSet()
        mistakes.add(word)
        prefs.edit()
            .putStringSet("mistake_words", mistakes)
            .apply()
    }
}
