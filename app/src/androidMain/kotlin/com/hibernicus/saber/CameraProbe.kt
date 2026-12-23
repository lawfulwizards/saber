package com.hibernicus.saber

import android.hardware.camera2.CameraCharacteristics
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Size
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ConcurrentCamera
import androidx.camera.core.ConcurrentCamera.SingleCameraConfig
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class CameraIntrinsics(
    val lensFacing: Int,
    val focalLengthPx: Float,
    val principalPointX: Float,
    val principalPointY: Float,
    val sensorOrientation: Int,
    val activeArrayWidth: Int,
    val activeArrayHeight: Int
)

data class CameraCalibration(
    val deviceModel: String,
    val concurrentSupported: Boolean,
    val cameras: List<CameraIntrinsics>,
    val interCameraOffsetNs: Long?,
    val deliveredFps: Map<Int, Float>,
    val deliveredSize: Map<Int, String>,
    val measuredAtEpochMs: Long
)

@OptIn(ExperimentalCamera2Interop::class)
class CameraProbe {

    suspend fun run(owner: LifecycleOwner, durationMs: Long = 2000): CameraCalibration =
        suspendCancellableCoroutine { cont ->
            val ctx = appContext
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                val provider = runCatching { future.get() }.getOrNull()
                if (provider == null) {
                    cont.resume(finish("provider unavailable", false, emptyList(), null, emptyMap(), emptyMap()))
                    return@addListener
                }
                probe(provider, owner, durationMs) { cont.resume(it) }
            }, ContextCompat.getMainExecutor(ctx))
        }

    private fun finish(
        reason: String, concurrent: Boolean, intrinsics: List<CameraIntrinsics>,
        offset: Long?, fps: Map<Int, Float>, sizes: Map<Int, String>
    ): CameraCalibration {
        println("probe: $reason")
        return CameraCalibration("${Build.MANUFACTURER} ${Build.MODEL}", concurrent, intrinsics, offset, fps, sizes, System.currentTimeMillis())
    }

    private fun probe(
        provider: ProcessCameraProvider, owner: LifecycleOwner,
        durationMs: Long, done: (CameraCalibration) -> Unit
    ) {
        val pair = provider.availableConcurrentCameraInfos.firstOrNull { infos ->
            infos.any { it.lensFacing == CameraSelector.LENS_FACING_FRONT } &&
                infos.any { it.lensFacing == CameraSelector.LENS_FACING_BACK }
        }

        val intrinsics = mutableListOf<CameraIntrinsics>()
        val counts = mutableMapOf<Int, Int>()
        val sizes = mutableMapOf<Int, String>()
        val latencies = mutableMapOf<Int, MutableList<Long>>()

        fun record(info: CameraInfo, facing: Int) {
            val c2 = Camera2CameraInfo.from(info)
            val k = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INTRINSIC_CALIBRATION)
            val arr = c2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            intrinsics += CameraIntrinsics(
                facing, k?.getOrNull(0) ?: 0f, k?.getOrNull(2) ?: 0f, k?.getOrNull(3) ?: 0f,
                c2.getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0,
                arr?.width() ?: 0, arr?.height() ?: 0
            )
        }

        if (pair == null) {
            provider.availableCameraInfos.firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_BACK }
                ?.let { record(it, CameraSelector.LENS_FACING_BACK) }
            done(finish("no front/back pair", false, intrinsics, null, emptyMap(), emptyMap()))
            return
        }

        record(pair.first { it.lensFacing == CameraSelector.LENS_FACING_FRONT }, CameraSelector.LENS_FACING_FRONT)
        record(pair.first { it.lensFacing == CameraSelector.LENS_FACING_BACK }, CameraSelector.LENS_FACING_BACK)

        val executor = Executors.newSingleThreadExecutor()

        fun analysisFor(facing: Int) = ImageAnalysis.Builder()
            .setResolutionSelector(ResolutionSelector.Builder()
                .setResolutionStrategy(ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                .build())
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply {
                setAnalyzer(executor) { proxy ->
                    val arrival = SystemClock.elapsedRealtimeNanos()
                    synchronized(latencies) {
                        latencies.getOrPut(facing) { mutableListOf() }.add(arrival - proxy.imageInfo.timestamp)
                        counts[facing] = (counts[facing] ?: 0) + 1
                        sizes[facing] = "${proxy.width}x${proxy.height}"
                    }
                    proxy.close()
                }
            }

        val configs = listOf(
            ConcurrentCamera.SingleCameraConfig(
                CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_FRONT).build(),
                UseCaseGroup.Builder().addUseCase(analysisFor(CameraSelector.LENS_FACING_FRONT)).build(), owner
            ),
            ConcurrentCamera.SingleCameraConfig(
                CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_BACK).build(),
                UseCaseGroup.Builder().addUseCase(analysisFor(CameraSelector.LENS_FACING_BACK)).build(), owner
            )
        )

        val bound = runCatching { provider.bindToLifecycle(configs) }.isSuccess

        Handler(Looper.getMainLooper()).postDelayed({
            val median = { f: Int -> latencies[f]?.sorted()?.let { it[it.size / 2] } }
            val offset = median(CameraSelector.LENS_FACING_FRONT)?.let { f ->
                median(CameraSelector.LENS_FACING_BACK)?.let { b -> abs(f - b) }
            }
            provider.unbindAll()
            executor.shutdown()
            done(finish(if (bound) "ok" else "bind failed", bound && counts.size == 2, intrinsics, offset,
                counts.mapValues { it.value * 1000f / durationMs }, sizes))
        }, durationMs)
    }
}
