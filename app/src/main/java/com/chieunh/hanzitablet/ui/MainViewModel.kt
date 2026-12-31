package com.chieunh.hanzitablet.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chieunh.hanzitablet.data.ClozeModeOptions
import com.chieunh.hanzitablet.data.ClozeQuestion
import com.chieunh.hanzitablet.data.HskRepository
import com.chieunh.hanzitablet.data.HskWord
import com.chieunh.hanzitablet.data.InkStroke
import com.chieunh.hanzitablet.data.StudyOrder
import com.chieunh.hanzitablet.data.VocabModeOptions
import com.chieunh.hanzitablet.recognition.ChineseInkRecognizer
import com.chieunh.hanzitablet.recognition.ModelDownloadState
import com.chieunh.hanzitablet.tablet.DetectedTabletInfo
import com.chieunh.hanzitablet.tablet.StylusTelemetry
import com.chieunh.hanzitablet.tablet.TabletBrand
import com.chieunh.hanzitablet.tablet.TabletDeviceManager
import com.chieunh.hanzitablet.tablet.TabletSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AnswerStatus {
    IDLE,
    CORRECT,
    WRONG
}

enum class AppTab(val label: String) {
    VOCAB_WRITE("Viết từ"),
    CLOZE_WRITE("Điền câu"),
    DICTIONARY("HSK 1-6"),
    TABLET("Bảng vẽ")
}

data class VocabPracticeState(
    val options: VocabModeOptions = VocabModeOptions(),
    val pool: List<HskWord> = emptyList(),
    val currentIndex: Int = 0,
    val strokes: List<InkStroke> = emptyList(),
    val candidates: List<String> = emptyList(),
    val selectedCandidate: String = "",
    val status: AnswerStatus = AnswerStatus.IDLE,
    val showGhostHint: Boolean = false,
    val revealAnswer: Boolean = false,
    val isRecognizing: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val streak: Int = 0,
    val isLoading: Boolean = true
) {
    val currentWord: HskWord?
        get() = pool.getOrNull(currentIndex)
}

data class ClozePracticeState(
    val options: ClozeModeOptions = ClozeModeOptions(),
    val pool: List<ClozeQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val strokes: List<InkStroke> = emptyList(),
    val candidates: List<String> = emptyList(),
    val selectedCandidate: String = "",
    val status: AnswerStatus = AnswerStatus.IDLE,
    val showGhostHint: Boolean = false,
    val revealAnswer: Boolean = false,
    val isRecognizing: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val streak: Int = 0,
    val isLoading: Boolean = true
) {
    val currentQuestion: ClozeQuestion?
        get() = pool.getOrNull(currentIndex)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HskRepository(application)
    private val recognizer = ChineseInkRecognizer()
    val tabletManager = TabletDeviceManager(application)
    private val tts = ChineseTtsHelper(application)

    val modelState: StateFlow<ModelDownloadState> = recognizer.modelState
    val detectedTablet: StateFlow<DetectedTabletInfo> = tabletManager.detectedInfo
    val tabletSettings: StateFlow<TabletSettings> = tabletManager.settings

    private val _selectedTab = MutableStateFlow(AppTab.VOCAB_WRITE)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _vocabState = MutableStateFlow(VocabPracticeState())
    val vocabState: StateFlow<VocabPracticeState> = _vocabState.asStateFlow()

    private val _clozeState = MutableStateFlow(ClozePracticeState())
    val clozeState: StateFlow<ClozePracticeState> = _clozeState.asStateFlow()

    private val _levelCounts = MutableStateFlow<Map<Int, Pair<Int, Int>>>(emptyMap())
    val levelCounts: StateFlow<Map<Int, Pair<Int, Int>>> = _levelCounts.asStateFlow()

    private val _masteredWords = MutableStateFlow(repository.getMasteredWords())
    val masteredWords: StateFlow<Set<String>> = _masteredWords.asStateFlow()

    private val _mistakeWords = MutableStateFlow(repository.getMistakeWords())
    val mistakeWords: StateFlow<Set<String>> = _mistakeWords.asStateFlow()

    private val _telemetry = MutableStateFlow(StylusTelemetry())
    val telemetry: StateFlow<StylusTelemetry> = _telemetry.asStateFlow()

    private var vocabRecognizeJob: Job? = null
    private var clozeRecognizeJob: Job? = null
    private var autoNextJob: Job? = null

    private var lastVocabCanvasW = 0f
    private var lastVocabCanvasH = 0f
    private var lastClozeCanvasW = 0f
    private var lastClozeCanvasH = 0f

    init {
        tabletManager.startMonitoring()
        recognizer.ensureModelReady()
        viewModelScope.launch {
            _levelCounts.value = repository.getLevelCounts()
        }
        reloadVocabPool()
        reloadClozePool()
    }

    fun retryModelDownload() {
        recognizer.ensureModelReady()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun speakChinese(text: String) {
        tts.speak(text)
    }

    fun updateTelemetry(t: StylusTelemetry) {
        _telemetry.value = t
    }

    fun effectiveTabletBrand(): TabletBrand = tabletManager.effectiveBrand()

    // ===================== MODE 1: VOCAB WRITING =====================

    fun updateVocabOptions(transform: (VocabModeOptions) -> VocabModeOptions) {
        val old = _vocabState.value.options
        val updated = transform(old)
        _vocabState.update { it.copy(options = updated) }
        if (old.selectedLevels != updated.selectedLevels || old.order != updated.order) {
            reloadVocabPool()
        }
    }

    fun toggleVocabLevel(level: Int) {
        updateVocabOptions { opts ->
            val next = opts.selectedLevels.toMutableSet()
            if (level in next && next.size > 1) {
                next.remove(level)
            } else {
                next.add(level)
            }
            opts.copy(selectedLevels = next)
        }
    }

    fun reloadVocabPool() {
        viewModelScope.launch {
            _vocabState.update { it.copy(isLoading = true) }
            val opts = _vocabState.value.options
            var list = repository.getVocabForLevels(opts.selectedLevels)
            if (opts.order == StudyOrder.MISTAKES_ONLY) {
                val mistakes = repository.getMistakeWords()
                val filtered = list.filter { it.simplified in mistakes }
                if (filtered.isNotEmpty()) list = filtered
            }
            if (opts.order == StudyOrder.RANDOM) {
                list = list.shuffled()
            }
            _vocabState.update {
                it.copy(
                    pool = list,
                    currentIndex = 0,
                    strokes = emptyList(),
                    candidates = emptyList(),
                    selectedCandidate = "",
                    status = AnswerStatus.IDLE,
                    showGhostHint = false,
                    revealAnswer = false,
                    isLoading = false
                )
            }
        }
    }

    fun practiceSpecificWord(word: HskWord) {
        _vocabState.update { st ->
            val newPool = listOf(word) + st.pool.filterNot { it.simplified == word.simplified }
            st.copy(
                pool = newPool,
                currentIndex = 0,
                strokes = emptyList(),
                candidates = emptyList(),
                selectedCandidate = "",
                status = AnswerStatus.IDLE,
                showGhostHint = false,
                revealAnswer = false
            )
        }
        _selectedTab.value = AppTab.VOCAB_WRITE
    }

    fun onVocabStrokesChanged(strokes: List<InkStroke>, w: Float, h: Float) {
        lastVocabCanvasW = w
        lastVocabCanvasH = h
        _vocabState.update {
            it.copy(
                strokes = strokes,
                status = if (strokes.isEmpty()) AnswerStatus.IDLE else it.status,
                candidates = if (strokes.isEmpty()) emptyList() else it.candidates,
                selectedCandidate = if (strokes.isEmpty()) "" else it.selectedCandidate
            )
        }
        vocabRecognizeJob?.cancel()
        if (strokes.isNotEmpty()) {
            vocabRecognizeJob = viewModelScope.launch {
                delay(520)
                recognizeVocabStrokes(autoEvaluate = false)
            }
        }
    }

    fun clearVocabCanvas() {
        vocabRecognizeJob?.cancel()
        autoNextJob?.cancel()
        _vocabState.update {
            it.copy(
                strokes = emptyList(),
                candidates = emptyList(),
                selectedCandidate = "",
                status = AnswerStatus.IDLE
            )
        }
    }

    fun undoVocabStroke() {
        val current = _vocabState.value.strokes
        if (current.isNotEmpty()) {
            onVocabStrokesChanged(current.dropLast(1), lastVocabCanvasW, lastVocabCanvasH)
        }
    }

    fun toggleVocabGhostHint() {
        _vocabState.update { it.copy(showGhostHint = !it.showGhostHint) }
    }

    fun revealVocabAnswer() {
        _vocabState.update { it.copy(revealAnswer = true, showGhostHint = true) }
    }

    fun checkVocabAnswer() {
        viewModelScope.launch {
            if (_vocabState.value.strokes.isEmpty()) return@launch
            recognizeVocabStrokes(autoEvaluate = true)
        }
    }

    fun pickVocabCandidate(candidate: String) {
        evaluateVocabCandidate(candidate)
    }

    private suspend fun recognizeVocabStrokes(autoEvaluate: Boolean) {
        val st = _vocabState.value
        if (st.strokes.isEmpty()) return
        _vocabState.update { it.copy(isRecognizing = true) }
        val result = recognizer.recognize(st.strokes, lastVocabCanvasW, lastVocabCanvasH)
        _vocabState.update { it.copy(isRecognizing = false) }

        result.onSuccess { cands ->
            val target = st.currentWord?.simplified.orEmpty()
            // If exact target appears in top 3 candidates, bubble it to the front for user friendliness
            val topExact = cands.take(3).firstOrNull { normalizeChinese(it) == normalizeChinese(target) }
            val best = topExact ?: cands.firstOrNull().orEmpty()
            _vocabState.update { it.copy(candidates = cands, selectedCandidate = best) }
            if (autoEvaluate || topExact != null) {
                evaluateVocabCandidate(best)
            }
        }
    }

    private fun evaluateVocabCandidate(candidate: String) {
        val st = _vocabState.value
        val word = st.currentWord ?: return
        if (candidate.isBlank()) return
        val isCorrect = normalizeChinese(candidate) == normalizeChinese(word.simplified)
        if (isCorrect) {
            if (st.status != AnswerStatus.CORRECT) {
                repository.recordCorrect(word.simplified)
                _masteredWords.value = repository.getMasteredWords()
                _mistakeWords.value = repository.getMistakeWords()
                if (st.options.autoSpeakOnCorrect) {
                    tts.speak(word.simplified)
                }
                _vocabState.update {
                    it.copy(
                        selectedCandidate = candidate,
                        status = AnswerStatus.CORRECT,
                        revealAnswer = true,
                        correctCount = it.correctCount + 1,
                        streak = it.streak + 1
                    )
                }
                if (st.options.autoNextOnCorrect) {
                    autoNextJob?.cancel()
                    autoNextJob = viewModelScope.launch {
                        delay(1150)
                        nextVocabWord()
                    }
                }
            }
        } else {
            repository.recordWrong(word.simplified)
            _mistakeWords.value = repository.getMistakeWords()
            _vocabState.update {
                it.copy(
                    selectedCandidate = candidate,
                    status = AnswerStatus.WRONG,
                    wrongCount = it.wrongCount + 1,
                    streak = 0
                )
            }
        }
    }

    fun nextVocabWord() {
        vocabRecognizeJob?.cancel()
        autoNextJob?.cancel()
        _vocabState.update { st ->
            if (st.pool.isEmpty()) return@update st
            val nextIdx = (st.currentIndex + 1) % st.pool.size
            st.copy(
                currentIndex = nextIdx,
                strokes = emptyList(),
                candidates = emptyList(),
                selectedCandidate = "",
                status = AnswerStatus.IDLE,
                showGhostHint = false,
                revealAnswer = false
            )
        }
    }

    // ===================== MODE 2: CLOZE SENTENCE FILL-IN-THE-BLANK =====================

    fun updateClozeOptions(transform: (ClozeModeOptions) -> ClozeModeOptions) {
        val old = _clozeState.value.options
        val updated = transform(old)
        _clozeState.update { it.copy(options = updated) }
        if (old.selectedLevels != updated.selectedLevels) {
            reloadClozePool()
        }
    }

    fun toggleClozeLevel(level: Int) {
        updateClozeOptions { opts ->
            val next = opts.selectedLevels.toMutableSet()
            if (level in next && next.size > 1) {
                next.remove(level)
            } else {
                next.add(level)
            }
            opts.copy(selectedLevels = next)
        }
    }

    fun reloadClozePool() {
        viewModelScope.launch {
            _clozeState.update { it.copy(isLoading = true) }
            val opts = _clozeState.value.options
            val list = repository.getClozeForLevels(opts.selectedLevels).shuffled()
            _clozeState.update {
                it.copy(
                    pool = list,
                    currentIndex = 0,
                    strokes = emptyList(),
                    candidates = emptyList(),
                    selectedCandidate = "",
                    status = AnswerStatus.IDLE,
                    showGhostHint = false,
                    revealAnswer = false,
                    isLoading = false
                )
            }
        }
    }

    fun onClozeStrokesChanged(strokes: List<InkStroke>, w: Float, h: Float) {
        lastClozeCanvasW = w
        lastClozeCanvasH = h
        _clozeState.update {
            it.copy(
                strokes = strokes,
                status = if (strokes.isEmpty()) AnswerStatus.IDLE else it.status,
                candidates = if (strokes.isEmpty()) emptyList() else it.candidates,
                selectedCandidate = if (strokes.isEmpty()) "" else it.selectedCandidate
            )
        }
        clozeRecognizeJob?.cancel()
        if (strokes.isNotEmpty()) {
            clozeRecognizeJob = viewModelScope.launch {
                delay(520)
                recognizeClozeStrokes(autoEvaluate = false)
            }
        }
    }

    fun clearClozeCanvas() {
        clozeRecognizeJob?.cancel()
        autoNextJob?.cancel()
        _clozeState.update {
            it.copy(
                strokes = emptyList(),
                candidates = emptyList(),
                selectedCandidate = "",
                status = AnswerStatus.IDLE
            )
        }
    }

    fun undoClozeStroke() {
        val current = _clozeState.value.strokes
        if (current.isNotEmpty()) {
            onClozeStrokesChanged(current.dropLast(1), lastClozeCanvasW, lastClozeCanvasH)
        }
    }

    fun toggleClozeGhostHint() {
        _clozeState.update { it.copy(showGhostHint = !it.showGhostHint) }
    }

    fun revealClozeAnswer() {
        _clozeState.update { it.copy(revealAnswer = true, showGhostHint = true) }
    }

    fun checkClozeAnswer() {
        viewModelScope.launch {
            if (_clozeState.value.strokes.isEmpty()) return@launch
            recognizeClozeStrokes(autoEvaluate = true)
        }
    }

    fun pickClozeCandidate(candidate: String) {
        evaluateClozeCandidate(candidate)
    }

    private suspend fun recognizeClozeStrokes(autoEvaluate: Boolean) {
        val st = _clozeState.value
        val q = st.currentQuestion ?: return
        if (st.strokes.isEmpty()) return
        val preCtx = q.sentenceBlank.substringBefore("____").takeLast(6)
        _clozeState.update { it.copy(isRecognizing = true) }
        val result = recognizer.recognize(st.strokes, lastClozeCanvasW, lastClozeCanvasH, preContext = preCtx)
        _clozeState.update { it.copy(isRecognizing = false) }

        result.onSuccess { cands ->
            val topExact = cands.take(3).firstOrNull { normalizeChinese(it) == normalizeChinese(q.answer) }
            val best = topExact ?: cands.firstOrNull().orEmpty()
            _clozeState.update { it.copy(candidates = cands, selectedCandidate = best) }
            if (autoEvaluate || topExact != null) {
                evaluateClozeCandidate(best)
            }
        }
    }

    private fun evaluateClozeCandidate(candidate: String) {
        val st = _clozeState.value
        val q = st.currentQuestion ?: return
        if (candidate.isBlank()) return
        val isCorrect = normalizeChinese(candidate) == normalizeChinese(q.answer)
        if (isCorrect) {
            if (st.status != AnswerStatus.CORRECT) {
                repository.recordCorrect(q.answer)
                _masteredWords.value = repository.getMasteredWords()
                _mistakeWords.value = repository.getMistakeWords()
                if (st.options.autoSpeakOnCorrect) {
                    tts.speak(q.fullSentence.ifBlank { q.answer })
                }
                _clozeState.update {
                    it.copy(
                        selectedCandidate = candidate,
                        status = AnswerStatus.CORRECT,
                        revealAnswer = true,
                        correctCount = it.correctCount + 1,
                        streak = it.streak + 1
                    )
                }
                if (st.options.autoNextOnCorrect) {
                    autoNextJob?.cancel()
                    autoNextJob = viewModelScope.launch {
                        delay(1300)
                        nextClozeQuestion()
                    }
                }
            }
        } else {
            repository.recordWrong(q.answer)
            _mistakeWords.value = repository.getMistakeWords()
            _clozeState.update {
                it.copy(
                    selectedCandidate = candidate,
                    status = AnswerStatus.WRONG,
                    wrongCount = it.wrongCount + 1,
                    streak = 0
                )
            }
        }
    }

    fun nextClozeQuestion() {
        clozeRecognizeJob?.cancel()
        autoNextJob?.cancel()
        _clozeState.update { st ->
            if (st.pool.isEmpty()) return@update st
            val nextIdx = (st.currentIndex + 1) % st.pool.size
            st.copy(
                currentIndex = nextIdx,
                strokes = emptyList(),
                candidates = emptyList(),
                selectedCandidate = "",
                status = AnswerStatus.IDLE,
                showGhostHint = false,
                revealAnswer = false
            )
        }
    }

    suspend fun loadAllWordsForLevel(level: Int): List<HskWord> {
        return repository.getVocabForLevels(setOf(level))
    }

    private fun normalizeChinese(s: String): String {
        return s.replace(Regex("[\\s，。！？、,.!?]"), "").trim()
    }

    override fun onCleared() {
        super.onCleared()
        tabletManager.stopMonitoring()
        recognizer.close()
        tts.shutdown()
    }
}
