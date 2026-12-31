package com.chieunh.hanzitablet.recognition

import com.chieunh.hanzitablet.data.InkStroke
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import com.google.mlkit.vision.digitalink.RecognitionContext
import com.google.mlkit.vision.digitalink.WritingArea
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class ModelDownloadState {
    data object Checking : ModelDownloadState()
    data object Downloading : ModelDownloadState()
    data object Ready : ModelDownloadState()
    data class Error(val message: String) : ModelDownloadState()
}

class ChineseInkRecognizer {

    private val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag("zh-Hani-CN")
        ?: throw IllegalStateException("zh-Hani-CN model identifier unavailable")

    private val model = DigitalInkRecognitionModel.builder(modelIdentifier).build()
    private val remoteModelManager = RemoteModelManager.getInstance()
    private var recognizer: DigitalInkRecognizer? = null

    private val _modelState = MutableStateFlow<ModelDownloadState>(ModelDownloadState.Checking)
    val modelState: StateFlow<ModelDownloadState> = _modelState.asStateFlow()

    fun ensureModelReady() {
        _modelState.value = ModelDownloadState.Checking
        remoteModelManager.isModelDownloaded(model)
            .addOnSuccessListener { isDownloaded ->
                if (isDownloaded) {
                    initRecognizer()
                    _modelState.value = ModelDownloadState.Ready
                } else {
                    downloadModel()
                }
            }
            .addOnFailureListener { e ->
                _modelState.value = ModelDownloadState.Error(
                    e.localizedMessage ?: "Không kiểm tra được mô hình nhận diện chữ Hán"
                )
            }
    }

    private fun downloadModel() {
        _modelState.value = ModelDownloadState.Downloading
        val conditions = DownloadConditions.Builder().build()
        remoteModelManager.download(model, conditions)
            .addOnSuccessListener {
                initRecognizer()
                _modelState.value = ModelDownloadState.Ready
            }
            .addOnFailureListener { e ->
                _modelState.value = ModelDownloadState.Error(
                    "Cần kết nối mạng lần đầu để tải mô hình chữ Hán (~20MB): ${e.localizedMessage ?: ""}"
                )
            }
    }

    private fun initRecognizer() {
        if (recognizer == null) {
            recognizer = DigitalInkRecognition.getClient(
                DigitalInkRecognizerOptions.builder(model).build()
            )
        }
    }

    suspend fun recognize(
        strokes: List<InkStroke>,
        canvasWidth: Float = 0f,
        canvasHeight: Float = 0f,
        preContext: String = ""
    ): Result<List<String>> {
        if (strokes.isEmpty()) return Result.success(emptyList())
        val client = recognizer ?: run {
            if (_modelState.value == ModelDownloadState.Ready) {
                initRecognizer()
                recognizer
            } else {
                null
            }
        } ?: return Result.failure(IllegalStateException("Mô hình nhận diện chữ Hán chưa sẵn sàng"))

        val inkBuilder = Ink.builder()
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val strokeBuilder = Ink.Stroke.builder()
            for (pt in stroke.points) {
                strokeBuilder.addPoint(Ink.Point.create(pt.x, pt.y, pt.timestamp))
            }
            inkBuilder.addStroke(strokeBuilder.build())
        }
        val ink = inkBuilder.build()

        val contextBuilder = RecognitionContext.builder().setPreContext(preContext)
        if (canvasWidth > 0f && canvasHeight > 0f) {
            contextBuilder.setWritingArea(WritingArea(canvasWidth, canvasHeight))
        }
        val recognitionContext = contextBuilder.build()

        return suspendCancellableCoroutine { cont ->
            client.recognize(ink, recognitionContext)
                .addOnSuccessListener { result ->
                    val candidates = result.candidates
                        .map { it.text.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .take(8)
                    if (cont.isActive) cont.resume(Result.success(candidates))
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }
    }

    fun close() {
        recognizer?.close()
        recognizer = null
    }
}
