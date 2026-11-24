/*
 * Copyright (C) 2024 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.processing.data

import android.content.Context
import android.content.Intent
import android.graphics.Point
import android.media.Image
import android.media.projection.MediaProjectionManager
import android.util.Log

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.OCRModelsRepository
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModel
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState
import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.display.recorder.DisplayRecorder
import com.buzbuz.smartautoclicker.core.detection.ImageDetector
import com.buzbuz.smartautoclicker.core.detection.NativeDetector
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.extensions.getAllOCRAlphabets
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.processing.data.processor.ScenarioProcessor
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScalingManager
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScreenConditionScalingInfo
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingListener

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.system.measureNanoTime
import kotlin.time.Duration.Companion.milliseconds

/**
 * Detects [Event] conditions on a display and execute its actions.
 *
 * In order to detect, you must start recording the screen to get images to detect on, this can be done by calling
 * [startScreenRecord]. Or, you can start the detection of a list of [Event] by using [startDetection].
 * The states of the recording and the detection are available in [state].
 * Once you no longer needs to capture or detect, call [stopDetection] or [stopScreenRecord] to release all processing resources.
 */
@Singleton
class DetectorEngine @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val displayConfigManager: DisplayConfigManager,
    private val bitmapRepository: BitmapRepository,
    private val scalingManager: ScalingManager,
    private val displayRecorder: DisplayRecorder,
    private val actionExecutor: AndroidActionExecutor,
    private val settingsRepository: SettingsRepository,
    private val appComponentsProvider: AppComponentsProvider,
    private val debuggingListener: SmartProcessingListener,
    private val ocrModelsRepository: OCRModelsRepository,
    private val thirdPartyRepository: ThirdPartyRepository,
) {

    /** Process the events conditions to detect them on the screen. */
    private var scenarioProcessor: ScenarioProcessor? = null
    /** Detect the condition images on the screen image. */
    private var imageDetector: ImageDetector? = null

    /** Coroutine scope for the image processing. */
    private var processingScope: CoroutineScope? = null
    /** Coroutine job for the image currently processed. */
    private var processingJob: Job? = null
    /** Coroutine job for the cleaning of the detection once stopped. */
    private var processingShutdownJob: Job? = null
    /** Coroutine job for the debounced orientation change handler. */
    private var orientationChangeJob: Job? = null

    /**
     * When true, [processScreenImages] will exit its loop after the current frame finishes rather
     * than being canceled mid-execution. Used by orientation-change handling so in-progress action
     * sequences are not interrupted.
     */
    @Volatile private var orientationChangeRequested: Boolean = false

    private val screenOrientationListener: (Context) -> Unit = { onScreenOrientationChanged() }

    /** Backing property for [state].*/
    private val _state = MutableStateFlow(DetectorState.CREATED)
    /** Current state of the detector. */
    internal val state: StateFlow<DetectorState> = _state

    /** Scenario currently processed. Null if not detecting. */
    private var minProcessingDurationNs: Long = DEFAULT_MIN_PROCESSING_DURATION_NS

    /**
     * Start the screen detection.
     *
     * This requires the media projection permission code and its data intent, they both can be retrieved using the
     * results of the activity intent provided by [MediaProjectionManager.createScreenCaptureIntent] (this Intent shows
     * the dialog warning about screen recording privacy). Any attempt to call this method without the correct screen
     * capture intent result will lead to a crash.
     *
     * Once started, you can use [startDetection]. Once you are done, call [stopScreenRecord].
     *
     * @param resultCode the result code provided by the screen capture intent activity result callback
     * [android.app.Activity.onActivityResult]
     * @param data the data intent provided by the screen capture intent activity result callback
     * [android.app.Activity.onActivityResult]
     * @param onRecordingStopped called when the screen recording is no longer running and a new request for media
     * projection should be done.
     */
    internal fun startScreenRecord(
        resultCode: Int,
        data: Intent,
        onRecordingStopped: (() -> Unit)?,
    ) {
        if (_state.value != DetectorState.CREATED) {
            Log.w(TAG, "startScreenRecord: Screen record is already started")
            return
        }

        val displaySize = displayConfigManager.displayConfig.sizePx
        if (displaySize.x <= 0 || displaySize.y <= 0) {
            Log.w(TAG, "startScreenRecord: Invalid display size $displaySize")
            return
        }

        _state.value = DetectorState.TRANSITIONING

        Log.i(TAG, "startScreenRecord")

        processingScope = CoroutineScope(ioDispatcher.limitedParallelism(1))

        displayConfigManager.addOrientationListener(screenOrientationListener)

        processingScope?.launch {
            displayRecorder.apply {
                startProjection(resultCode, data) {
                    Log.w(TAG, "projection lost")
                    this@DetectorEngine.stopScreenRecord()
                    onRecordingStopped?.invoke()
                }
                startScreenRecord(displaySize)
            }

            _state.emit(
                if (!displayRecorder.validateScreenCapture()) DetectorState.ERROR_SCREEN_IMAGE_CAPTURE_FAILED
                else DetectorState.RECORDING
            )
        }
    }

    /**
     * Start the screen detection.
     *
     * After calling this method, all [Image] displayed on the screen will be checked for the provided clicks conditions
     * fulfillment. For each image, the first event in the list that is detected will be notified through the provided
     * callback.
     * [state] should be RECORDING to capture. Detection can be stopped with [stopDetection] or [stopScreenRecord].
     */
    internal fun startDetection(
        context: Context,
        scenario: Scenario,
        eventGroups: List<EventGroup>,
        counters: List<Counter>,
        liveDebugging: Boolean,
        generateReport: Boolean,
        imageDetectorFactory: () -> ImageDetector? = NativeDetector::newInstance,
    ) {
        if (_state.value != DetectorState.RECORDING) {
            Log.w(TAG, "startDetection: Screen record is not started.")
            return
        }

        val detector = imageDetectorFactory()
        if (detector == null) {
            Log.e(TAG, "startDetection: native library not found.")
            _state.value = DetectorState.ERROR_NATIVE_DETECTOR_LIB_NOT_FOUND
            return
        }

        _state.value = DetectorState.TRANSITIONING

        Log.i(TAG, "startDetection")

        processingScope?.launchProcessingJob {
            // Setup native detector
            imageDetector = detector
            detector.init()

            // Flat event list
            val allEvents = eventGroups.flatMap { it.events }

            // Setup text detection models if needed
            val requiredAlphabets = allEvents.getAllOCRAlphabets()
            if (requiredAlphabets.isNotEmpty()) {
                if (!detector.loadOcrModels(requiredAlphabets)) {
                    _state.value = DetectorState.ERROR_OCR_MODEL_NOT_FOUND
                    return@launchProcessingJob
                }
            }

            // Clear image cache and compute scaling info for detection
            bitmapRepository.clearCache()

            // Set the display projection to the scaled size
            val scaledScreenSize = scalingManager.startScaling(
                quality = scenario.detectionQuality.toDouble(),
                events = allEvents,
            )
            displayRecorder.resizeDisplay(displaySize = scaledScreenSize)
            bitmapRepository.resizeCacheForDetection(
                requiredBytes = computeDetectionBitmapsBytes(scaledScreenSize, allEvents),
            )

            // Compute minimal processing duration
            val frameLimit = scenario.computeRate
            minProcessingDurationNs =
                if (frameLimit <= 0.0) DEFAULT_MIN_PROCESSING_DURATION_NS
                else (ONE_SECOND_IN_NANO / frameLimit).toLong()

            Log.i(TAG, "Process scenario at ${if (frameLimit == 0.0) "unlimited" else frameLimit} FPS " +
                    "(${minProcessingDurationNs}ns per loop)")

            // Setup listeners if needed
            if (liveDebugging || generateReport) {
                debuggingListener.onSessionStarted(
                    scenario = scenario,
                    counters = counters,
                    generateLiveEvents = liveDebugging,
                    generateReport = generateReport,
                )
            }

            // Instantiate the processor and initialize its detection state.
            scenarioProcessor = ScenarioProcessor(
                processingTag = appComponentsProvider.originalAppId,
                imageDetector = detector,
                scalingManager = scalingManager,
                randomize = scenario.randomize,
                eventGroups = eventGroups,
                counters = counters,
                bitmapSupplier = bitmapRepository::getImageConditionBitmap,
                androidExecutor = actionExecutor,
                thirdPartyRepository = thirdPartyRepository,
                unblockWorkaroundEnabled = settingsRepository.isInputBlockWorkaroundEnabled(),
                onStopRequested = { stopDetection() },
                progressListener  = if (liveDebugging || generateReport) debuggingListener else null,
            )
            scenarioProcessor?.onScenarioStart(context)

            processScreenImages()
        }
    }

    /**
     * Called when the orientation of the screen changes.
     * As we now have different screen metrics, we need to stop and start the virtual display with the correct one.
     */
    private fun onScreenOrientationChanged() {
        if (_state.value != DetectorState.DETECTING && _state.value != DetectorState.RECORDING) return

        Log.d(TAG, "onOrientationChanged")

        orientationChangeJob?.cancel()
        orientationChangeJob = processingScope?.launch {
            delay(ORIENTATION_CHANGE_DEBOUNCE_MS.milliseconds)

            if (_state.value == DetectorState.DETECTING) {
                // Signal the loop to exit after the current frame so in-progress actions finish cleanly.
                orientationChangeRequested = true
                processingJob?.join()
                orientationChangeRequested = false
                debuggingListener.onEventsProcessingCancelled()
            }

            scenarioProcessor?.onScreenRotation()

            displayRecorder.resizeDisplay(
                displaySize = scalingManager.refreshScaling(),
            )

            if (_state.value == DetectorState.DETECTING) {
                processingScope?.launchProcessingJob {
                    processScreenImages()
                }
            }
        }
    }

    /**
     * Stop the screen detection started with [startDetection].
     *
     * After a call to this method, the events provided in the start method will no longer be checked on the current
     * image. Note that this will not stop the screen recording, you should still call [stopScreenRecord] to completely
     * release the [DetectorEngine] resources.
     */
    internal fun stopDetection() {
        if (_state.value != DetectorState.DETECTING) {
            Log.w(TAG, "stopDetection: detection is not started.")
            return
        }
        _state.value = DetectorState.TRANSITIONING

        processingShutdownJob = processingScope?.launch {
            Log.i(TAG, "stopDetection")

            processingJob?.cancelAndJoin()
            processingJob = null
            imageDetector?.close()
            imageDetector = null
            scenarioProcessor?.onScenarioEnd()
            scenarioProcessor = null
            debuggingListener.onSessionEnded()

            scalingManager.stopScaling()
            displayRecorder.resizeDisplay(displayConfigManager.displayConfig.sizePx)

            // Bitmaps are cached at their scaled detection size, they are useless for the UI.
            bitmapRepository.clearCache()
            bitmapRepository.resetCacheSize()

            _state.emit(DetectorState.RECORDING)
            processingShutdownJob = null
            minProcessingDurationNs  = DEFAULT_MIN_PROCESSING_DURATION_NS
        }
    }

    /**
     * Stop the screen recording and the detection, if any.
     *
     * First, calls [stopDetection] if the detection was active. Then, stop the screen recording and release any related
     * resources.
     */
    internal fun stopScreenRecord() {
        if (_state.value == DetectorState.DETECTING) {
            stopDetection()
            stopRecording()
        } else if (_state.value == DetectorState.RECORDING) {
            stopRecording()
        }
    }

    private fun stopRecording() {
        Log.i(TAG, "stopScreenRecord")
        _state.value = DetectorState.TRANSITIONING

        processingScope?.launch {
            processingShutdownJob?.join()

            displayConfigManager.removeOrientationListener(screenOrientationListener)
            displayRecorder.stopProjection()
            _state.emit(DetectorState.CREATED)

            processingScope?.cancel()
            processingScope = null
        }
    }

    /** Process the latest images provided by the [DisplayRecorder]. */
    private suspend fun processScreenImages() {
        _state.emit(DetectorState.DETECTING)

        var processingDurationNs: Long
        while (processingJob?.isActive == true && !orientationChangeRequested) {
            displayRecorder.acquireLatestBitmap()?.let { screenFrame ->
                processingDurationNs = measureNanoTime {
                    scenarioProcessor?.process(screenFrame)
                }

                // Avoid looping infinitely to quickly for nothing.
                if (processingDurationNs < minProcessingDurationNs) {
                    delay(duration = max(
                        a = 1,
                        b = (minProcessingDurationNs - processingDurationNs) / ONE_MILLISECOND_IN_NANO,
                    ).milliseconds)
                }

            } ?: delay(NO_IMAGE_DELAY_MS.milliseconds)
        }
    }

    /**
     * Creates a new job executing the provided job automatically once the job is effectively created.
     * This allows to check the job state correctly within the [block], even quickly after its start, as the [launch]
     * method with the [CoroutineStart.DEFAULT] starts the coroutine execution before returning the resulting [Job].
     *
     * The job will be affected to the [processingJob] variable.
     *
     * @param block the coroutine code which will be invoked in the context of the provided scope.
     */
    private fun CoroutineScope.launchProcessingJob(block: suspend CoroutineScope.() -> Unit) {
        processingJob = launch(
            start = CoroutineStart.LAZY,
            block = block,
        )
        processingJob?.start()
    }

    private suspend fun ImageDetector.loadOcrModels(required: Set<OCRAlphabet>): Boolean {
        val ocrDetectModelPath = ocrModelsRepository.getDetectionModel()?.getOCRModelPath()
        val ocrRecoModels = ocrModelsRepository.getTextConditionsRecognitionModels(required)
        if (ocrDetectModelPath.isNullOrEmpty() || ocrRecoModels.size != required.size) {
            Log.e(TAG, "Can't start detection, OCR models config is invalid. " +
                    "Detection:$ocrDetectModelPath; Recognition:$ocrRecoModels")
            return false
        }

        return loadTextDetectionModels(ocrDetectModelPath, ocrRecoModels)
    }

    /**
     * Size of the bitmaps accessed on each detection loop: all image conditions at their scaled size, and the screen
     * capture. The capture is counted twice, as a screen rotation creates a new one with swapped dimensions.
     */
    private fun computeDetectionBitmapsBytes(scaledScreenSize: Point, screenEvents: List<Event>): Long {
        val conditionsBytes = screenEvents
            .asSequence()
            .flatMap { event -> event.conditions }
            .filterIsInstance<ScreenCondition.Image>()
            .mapNotNull { condition ->
                val imageArea = (scalingManager.getScreenConditionScalingInfo(condition)
                        as? ScreenConditionScalingInfo.Image)?.imageArea ?: return@mapNotNull null
                Triple(condition.path, imageArea.width(), imageArea.height())
            }
            .distinct()
            .sumOf { (_, width, height) -> width.toArgbBytes(height) }

        return conditionsBytes + 2 * scaledScreenSize.x.toArgbBytes(scaledScreenSize.y)
    }
}

private fun Int.toArgbBytes(height: Int): Long =
    toLong() * height * ARGB_8888_BYTES_PER_PIXEL

private fun OCRModel.getOCRModelPath(): String? =
    (state as? OCRModelState.Installed)?.path

private suspend fun OCRModelsRepository.getTextConditionsRecognitionModels(required: Set<OCRAlphabet>): Map<String, String> =
    buildMap {
        required.forEach { alphabet ->
            val modelPath = getRecognitionModelPath(alphabet) ?: return@forEach
            put(alphabet.name, modelPath)
        }
    }


/** The different states of the [DetectorEngine]. */
internal enum class DetectorState {
    /** The engine is created and ready to be used. */
    CREATED,
    /**
     * The engine is transitioning between two states.
     * During this state, all call to the engine will be ignored.
     */
    TRANSITIONING,
    /** The screen is being recorded. */
    RECORDING,
    /** The screen is being recorded and the detection is running. */
    DETECTING,
    /** The native lib can't be loaded and the detection can't be used. */
    ERROR_NATIVE_DETECTOR_LIB_NOT_FOUND,
    /** The text detection models required for this scenario are not found. */
    ERROR_OCR_MODEL_NOT_FOUND,
    /** The device's GPU driver can't expose screen capture buffers for CPU access. */
    ERROR_SCREEN_IMAGE_CAPTURE_FAILED,
}

/**
 * Waiting delay after getting a null image.
 * This is to avoid spamming when there is no image.
 */
private const val NO_IMAGE_DELAY_MS = 20L
/** Debounce delay for orientation changes, to avoid restarting detection on every intermediate rotation event. */
private const val ORIENTATION_CHANGE_DEBOUNCE_MS = 100L

/** The value of 1 second in nanoseconds. */
private const val ONE_SECOND_IN_NANO = 1000000000L
/** The value of 1 milliseconds  in nanoseconds.*/
private const val ONE_MILLISECOND_IN_NANO = 1000000L
/** The default minimal processing duration in nanoseconds. */
private const val DEFAULT_MIN_PROCESSING_DURATION_NS = ONE_MILLISECOND_IN_NANO

private const val ARGB_8888_BYTES_PER_PIXEL = 4

/** Tag for logs. */
private const val TAG = "DetectorEngine"