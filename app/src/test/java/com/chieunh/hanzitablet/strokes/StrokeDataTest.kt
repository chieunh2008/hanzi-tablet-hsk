package com.chieunh.hanzitablet.strokes

import androidx.compose.ui.graphics.vector.PathParser
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StrokeDataTest {

    private val assetsDir = File("src/main/assets")

    private fun loadBundled(char: String): CharStrokes? {
        val file = File(assetsDir, StrokeDataParser.assetPathFor(char))
        if (!file.exists()) return null
        return StrokeDataParser.parse(char, file.readText())
    }

    private fun assertStrokeCount(char: String, expected: Int) {
        val data = loadBundled(char)
        assertNotNull("stroke data missing for $char", data)
        data!!
        assertEquals("stroke count of $char", expected, data.strokeCount)
        assertEquals("medians of $char", expected, data.medians.size)
        data.strokePaths.forEachIndexed { i, svg ->
            val nodes = PathParser().parsePathString(svg).toNodes()
            assertTrue("stroke $i of $char parses to path nodes", nodes.size >= 3)
        }
        data.medians.forEach { assertTrue("median of $char has points", it.size >= 2) }
    }

    @Test fun ren_has_2_strokes() = assertStrokeCount("人", 2)
    @Test fun da_has_3_strokes() = assertStrokeCount("大", 3)
    @Test fun zhong_has_4_strokes() = assertStrokeCount("中", 4)
    @Test fun guo_has_8_strokes() = assertStrokeCount("国", 8)

    /** 警 (警察, HSK 3) — complex character. */
    @Test fun jing_has_19_strokes() = assertStrokeCount("警", 19)

    /** 藏 (HSK 6) — complex character. */
    @Test fun cang_has_17_strokes() = assertStrokeCount("藏", 17)

    @Test
    fun first_stroke_of_ren_starts_top_and_goes_down_left() {
        val median = loadBundled("人")!!.medians[0]
        // Data space has y pointing up: 丿 starts high and ends low-left.
        assertTrue(median.first().y > median.last().y)
        assertTrue(median.first().x > median.last().x)
    }

    @Test
    fun every_hsk_character_has_bundled_stroke_data() {
        val chars = mutableSetOf<Char>()
        File(assetsDir, "hsk").listFiles { f -> f.name.endsWith(".json") }!!.forEach { f ->
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                (o.optString("w") + o.optString("a")).filter { it in '\u3400'..'\u9fff' }.forEach(chars::add)
            }
        }
        val missing = chars.filter { loadBundled(it.toString()) == null }
        assertTrue("HSK chars found: ${chars.size}", chars.size > 1500)
        assertTrue("missing stroke data: ${missing.joinToString("")}", missing.isEmpty())
    }

    @Test
    fun missing_character_has_no_asset_so_hint_falls_back() {
        assertNull(loadBundled("A"))
        assertNull(loadBundled("𠀀"))
    }

    @Test
    fun malformed_data_returns_null_instead_of_throwing() {
        assertNull(StrokeDataParser.parse("x", "not json"))
        assertNull(StrokeDataParser.parse("x", """{"s":[],"m":[]}"""))
        assertNull(StrokeDataParser.parse("x", """{"s":["M 0 0 L 1 1 Z"],"m":[]}"""))
        assertNull(StrokeDataParser.parse("x", """{"s":[""],"m":[[[0,0],[1,1]]]}"""))
    }

    @Test
    fun progress_across_word_zhongguo() {
        val offsets = StrokeProgress.startOffsets(listOf(4, 8))
        assertEquals(listOf(0, 4), offsets)
        // Learner drew 5 strokes: all of 中 + first stroke of 国 are done; 国 stroke #2 is next.
        assertEquals(StrokeState.DONE, StrokeProgress.stateOf(offsets[0] + 3, 5))
        assertEquals(StrokeState.DONE, StrokeProgress.stateOf(offsets[1] + 0, 5))
        assertEquals(StrokeState.CURRENT, StrokeProgress.stateOf(offsets[1] + 1, 5))
        assertEquals(StrokeState.PENDING, StrokeProgress.stateOf(offsets[1] + 2, 5))
    }

    @Test
    fun progress_offsets_skip_characters_without_data() {
        assertEquals(listOf(0, 2, 2), StrokeProgress.startOffsets(listOf(2, 0, 3)))
    }

    @Test
    fun tianzige_boxes_are_square_centered_and_capped() {
        val boxes = TianzigeLayout.boxes(1000f, 400f, 2, 10f)
        assertEquals(2, boxes.size)
        assertEquals(380f, boxes[0].size, 0.01f)
        assertEquals(boxes[0].right, boxes[1].left, 0.01f)
        assertEquals(1000f - boxes[1].right, boxes[0].left, 0.01f)
        assertEquals(4, TianzigeLayout.boxes(1000f, 400f, 9, 10f).size)
        assertTrue(TianzigeLayout.boxes(0f, 400f, 1, 10f).isEmpty())
    }
}
