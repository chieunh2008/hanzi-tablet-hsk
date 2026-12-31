package com.chieunh.hanzitablet.data

data class HskWord(
    val level: Int,
    val simplified: String,
    val pinyin: String,
    val meaning: String,
    val hanViet: String = ""
)

data class ClozeQuestion(
    val level: Int,
    val sentenceBlank: String,
    val fullSentence: String,
    val answer: String,
    val pinyin: String,
    val meaning: String,
    val viTranslation: String = "",
    val enTranslation: String = ""
)

data class InkPoint(
    val x: Float,
    val y: Float,
    val timestamp: Long,
    val pressure: Float = 0.5f
)

data class InkStroke(
    val points: List<InkPoint>
)

enum class StudyOrder(val label: String) {
    RANDOM("Ngẫu nhiên"),
    SEQUENTIAL("Theo thứ tự"),
    MISTAKES_ONLY("Ôn lại từ sai")
}

data class VocabModeOptions(
    val selectedLevels: Set<Int> = setOf(1),
    val showPinyin: Boolean = true,
    val showMeaning: Boolean = true,
    val showHanViet: Boolean = true,
    val showGrid: Boolean = true,
    val autoNextOnCorrect: Boolean = false,
    val autoSpeakOnCorrect: Boolean = true,
    val order: StudyOrder = StudyOrder.RANDOM
)

data class ClozeModeOptions(
    val selectedLevels: Set<Int> = setOf(1),
    val showSentenceTranslation: Boolean = true,
    val showTargetMeaning: Boolean = true,
    val showTargetPinyin: Boolean = false,
    val showGrid: Boolean = true,
    val autoNextOnCorrect: Boolean = false,
    val autoSpeakOnCorrect: Boolean = true
)
