package com.example.media

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PhotoResolutionTier(
    val label: String,
    val width: Int,
    val height: Int,
    val megaPixels: Int,
    val usesMaximumResolutionMode: Boolean = false,
    val isNative25Mp: Boolean = false,
    val cameraId: String = "",
    val isHardwareNative: Boolean = true,
    val isInAppSuperRes: Boolean = false,
    val detailHint: String = ""
)

data class CameraResolutionCandidate(
    val width: Int,
    val height: Int,
    val usesMaximumResolutionMode: Boolean = false,
    val cameraId: String = ""
)

/**
 * Pure optical math utilities for Pro Camera Studio:
 * - Converts real Camera2 physical focal length + active sensor width into true 35mm equivalent focal length.
 * - Derives realistic optical lens presets strictly within the hardware's [minZoom, maxZoom].
 * - Adaptively selects hardware-supported JPEG resolution tiers (12MP / 25MP / 50MP / 1亿 / 2亿像素)
 *   from standard, high-resolution, and API 31+ MAXIMUM_RESOLUTION Camera2 stream maps across all physical lenses.
 * - Maps logarithmic zoom wheel fractions so 0.6x..1x feels just as precise as 1x..2x or 2x..5x.
 * - Selects exact locked hardware FPS ranges for rock-solid stable video frame rates.
 */
object CameraOpticsMath {

    /**
     * Computes 35mm full-frame equivalent focal length for 1.0x zoom using Camera2
     * `LENS_INFO_AVAILABLE_FOCAL_LENGTHS` and `SENSOR_INFO_PHYSICAL_SIZE`.
     * Full-frame 35mm sensor width = 36.0mm.
     */
    fun computeBaseEquivalentFocalLengthMm(
        focalLengthMm: Float?,
        sensorWidthMm: Float?,
        fallbackMm: Float = 24f
    ): Float {
        if (focalLengthMm == null || sensorWidthMm == null ||
            focalLengthMm <= 0.5f || sensorWidthMm <= 1.0f
        ) {
            return fallbackMm
        }
        val eq = focalLengthMm * (36f / sensorWidthMm)
        return eq.coerceIn(18f, 35f)
    }

    fun computeEquivalentMm(zoomRatio: Float, baseEqFocalMm: Float): Int {
        return (baseEqFocalMm * zoomRatio.coerceAtLeast(0.3f)).roundToInt().coerceIn(10, 600)
    }

    /**
     * Derives clean optical stop buttons strictly within the phone's actual [minZoom, maxZoom].
     */
    fun deriveOpticalPresets(minZoom: Float, maxZoom: Float): List<Float> {
        val safeMin = minZoom.coerceAtLeast(0.3f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        val stops = mutableListOf<Float>()

        if (safeMin < 0.92f) {
            val uw = ((safeMin * 10f).roundToInt() / 10f).coerceAtLeast(safeMin)
            stops.add(uw)
        }
        if (1.0f in safeMin..safeMax) {
            stops.add(1.0f)
        } else {
            stops.add(safeMin)
        }
        if (safeMax >= 1.95f) stops.add(2.0f.coerceAtMost(safeMax))
        if (safeMax >= 2.95f) stops.add(3.0f.coerceAtMost(safeMax))
        if (safeMax >= 4.95f) stops.add(5.0f.coerceAtMost(safeMax))
        if (stops.size < 5 && safeMax >= 9.5f) stops.add(10.0f.coerceAtMost(safeMax))

        return stops.distinctBy { (it * 10f).roundToInt() }.sorted()
    }

    fun formatMpLabel(mp: Int): String = when {
        mp in 23..26 -> "25MP"
        mp in 47..53 -> "50MP"
        mp in 60..67 -> "64MP"
        mp in 96..115 -> "1亿"
        mp in 185..215 -> "2亿"
        else -> "${mp}MP"
    }

    /**
     * Adaptively derives clean photo megapixel tiers (standard ~12MP, native 25MP, 50MP/64MP,
     * 108MP/1亿, 200MP/2亿) from Camera2 standard, high-resolution, and API 31+ max-resolution JPEG maps.
     */
    fun selectPhotoResolutionTiers(
        standardJpegSizes: List<Pair<Int, Int>>,
        maxResJpegSizes: List<Pair<Int, Int>> = emptyList(),
        preferAspect43: Boolean = true
    ): List<PhotoResolutionTier> {
        val candidates = standardJpegSizes.map { (w, h) ->
            CameraResolutionCandidate(w, h, usesMaximumResolutionMode = false)
        } + maxResJpegSizes.map { (w, h) ->
            CameraResolutionCandidate(w, h, usesMaximumResolutionMode = true)
        }
        return selectAdaptivePhotoTiers(
            candidates = candidates,
            sensorNativeMaxMp = 0,
            preferAspect43 = preferAspect43,
            includeOemBridgeTiers = false
        )
    }

    /**
     * Multi-camera + OEM-HAL-aware resolution tier builder:
     * 1. Collects all hardware-native JPEG / Ultra-HDR JPEG_R resolutions across logical & physical cameras
     *    (preserving the exact `cameraId` and `MAXIMUM_RESOLUTION` flag for Qualcomm/Xiaomi/Samsung HALs).
     * 2. When [includeOemBridgeTiers] is true and the OEM ROM restricts third-party Camera2 JPEG streams
     *    below the detected physical sensor capacity (e.g., Xiaomi 15 Ultra HyperOS locking 3rd-party Camera2
     *    to 12MP despite 50MP LYT-900 / 200MP HP9 sensors), appends transparent OEM-bridge high-pixel tiers
     *    so the user can switch tiers cleanly with instant visual feedback + 1-tap native camera handoff.
     */
    fun selectAdaptivePhotoTiers(
        candidates: List<CameraResolutionCandidate>,
        sensorNativeMaxMp: Int = 0,
        preferAspect43: Boolean = true,
        includeOemBridgeTiers: Boolean = true
    ): List<PhotoResolutionTier> {
        val targetAspect = if (preferAspect43) (4.0 / 3.0) else (16.0 / 9.0)

        data class RawCandidate(
            val w: Int,
            val h: Int,
            val mp: Double,
            val isMaxRes: Boolean,
            val cameraId: String
        )

        val merged = candidates.mapNotNull { c ->
            if (c.width < 1200 || c.height < 900) return@mapNotNull null
            val longSide = max(c.width, c.height).toDouble()
            val shortSide = min(c.width, c.height).toDouble()
            val ratio = longSide / shortSide
            if (abs(ratio - targetAspect) > 0.16) return@mapNotNull null
            val mp = (c.width.toLong() * c.height.toLong()) / 1_000_000.0
            RawCandidate(c.width, c.height, mp, c.usesMaximumResolutionMode, c.cameraId)
        }
            .groupBy { "${it.w}x${it.h}" }
            .values
            .map { group ->
                // Prefer standard stream over max-res when exact size matches, and primary logical camera first
                group.firstOrNull { !it.isMaxRes && it.cameraId.isBlank() }
                    ?: group.firstOrNull { !it.isMaxRes }
                    ?: group.first()
            }
            .sortedBy { it.mp }

        if (merged.isEmpty()) {
            return listOf(
                PhotoResolutionTier(
                    label = "原画",
                    width = 4000,
                    height = if (preferAspect43) 3000 else 2250,
                    megaPixels = if (preferAspect43) 12 else 9,
                    detailHint = "默认全幅均衡画质"
                )
            )
        }

        val tiers = mutableListOf<PhotoResolutionTier>()

        // 1. Standard ~12MP bucket (7.5..17.5MP, closest to 12.2MP)
        val std = merged.filter { it.mp in 7.5..17.5 }
            .minByOrNull { abs(it.mp - 12.2) }
            ?: merged.first()
        val stdMp = std.mp.roundToInt().coerceAtLeast(1)
        tiers += PhotoResolutionTier(
            label = formatMpLabel(stdMp),
            width = std.w,
            height = std.h,
            megaPixels = stdMp,
            usesMaximumResolutionMode = std.isMaxRes,
            isNative25Mp = stdMp in 23..26,
            cameraId = std.cameraId,
            isHardwareNative = true,
            detailHint = "四合一像素融合 · 暗光/HDR/对焦最均衡"
        )

        // 2. Native 25MP bucket (20..30.5MP — e.g. 5760x4320, 5792x4344, 5632x4224)
        val native25 = merged.filter { it.mp in 20.0..30.5 }
            .minByOrNull { abs(it.mp - 25.0) }
        if (native25 != null && tiers.none { it.width == native25.w && it.height == native25.h }) {
            val mp25 = native25.mp.roundToInt()
            tiers += PhotoResolutionTier(
                label = formatMpLabel(mp25),
                width = native25.w,
                height = native25.h,
                megaPixels = mp25,
                usesMaximumResolutionMode = native25.isMaxRes,
                isNative25Mp = true,
                cameraId = native25.cameraId,
                isHardwareNative = true,
                detailHint = "原生高解析直出 · 细节与动态范围兼得"
            )
        }

        // 3. 48MP / 50MP / 64MP high-res bucket (36..78MP)
        val high50 = merged.filter { it.mp in 36.0..78.0 }
            .maxByOrNull { it.mp }
        if (high50 != null && tiers.none { it.width == high50.w && it.height == high50.h }) {
            val mp50 = high50.mp.roundToInt()
            tiers += PhotoResolutionTier(
                label = formatMpLabel(mp50),
                width = high50.w,
                height = high50.h,
                megaPixels = mp50,
                usesMaximumResolutionMode = high50.isMaxRes,
                isNative25Mp = false,
                cameraId = high50.cameraId,
                isHardwareNative = true,
                detailHint = if (high50.isMaxRes) "传感器最大像素模式直出 · 自动关闭 ZSL" else "原生大底高像素直出"
            )
        }

        // 4a. 100MP / 108MP bucket (78..145MP -> "1亿")
        val ultra100 = merged.filter { it.mp in 78.0..145.0 }
            .maxByOrNull { it.mp }
        if (ultra100 != null && tiers.none { it.width == ultra100.w && it.height == ultra100.h }) {
            val mp100 = ultra100.mp.roundToInt()
            tiers += PhotoResolutionTier(
                label = formatMpLabel(mp100),
                width = ultra100.w,
                height = ultra100.h,
                megaPixels = mp100,
                usesMaximumResolutionMode = ultra100.isMaxRes,
                isNative25Mp = false,
                cameraId = ultra100.cameraId,
                isHardwareNative = true,
                detailHint = "一亿像素超清直出 · 适合风光与精细裁切"
            )
        }

        // 4b. 200MP ultra-high-res bucket (>145MP -> "2亿")
        val ultra200 = merged.filter { it.mp > 145.0 }
            .maxByOrNull { it.mp }
        if (ultra200 != null && tiers.none { it.width == ultra200.w && it.height == ultra200.h }) {
            val mp200 = ultra200.mp.roundToInt()
            tiers += PhotoResolutionTier(
                label = formatMpLabel(mp200),
                width = ultra200.w,
                height = ultra200.h,
                megaPixels = mp200,
                usesMaximumResolutionMode = ultra200.isMaxRes,
                isNative25Mp = false,
                cameraId = ultra200.cameraId,
                isHardwareNative = true,
                detailHint = "两亿像素极限解析直出 · 传感器全像素输出"
            )
        }

        // 5. Ensure absolute highest available hardware resolution is always reachable if skipped by bucket gaps
        val top = merged.last()
        val topMp = top.mp.roundToInt()
        if (tiers.none { it.width == top.w && it.height == top.h } && topMp >= (tiers.last().megaPixels + 6)) {
            tiers += PhotoResolutionTier(
                label = formatMpLabel(topMp),
                width = top.w,
                height = top.h,
                megaPixels = topMp,
                usesMaximumResolutionMode = top.isMaxRes,
                isNative25Mp = topMp in 23..26,
                cameraId = top.cameraId,
                isHardwareNative = true,
                detailHint = "当前镜头最高原生直出"
            )
        }

        // 6. OEM HAL Lock Bridge (e.g., Xiaomi 15 Ultra / HyperOS restricts 3rd-party Camera2 JPEG to 12MP
        //    even though hardware sensors are 50MP LYT-900 / 200MP HP9):
        //    - Provide a true in-app 25MP (5760x4320 / 6656x3744) high-detail super-resolution output tier
        //      so the user can shoot 25MP directly inside the app with zero interruption!
        //    - Also provide 50MP & 2亿 native-camera bridge tiers with transparent explanation & 1-tap shutter handoff.
        if (includeOemBridgeTiers) {
            val maxHardwareMp = tiers.maxOfOrNull { it.megaPixels } ?: 12
            val effectiveCeiling = max(sensorNativeMaxMp, 50)
            if (tiers.none { it.megaPixels in 23..26 } && maxHardwareMp < 23) {
                tiers += PhotoResolutionTier(
                    label = "25MP",
                    width = if (preferAspect43) 5760 else 6656,
                    height = if (preferAspect43) 4320 else 3744,
                    megaPixels = 25,
                    usesMaximumResolutionMode = false,
                    isNative25Mp = true,
                    isHardwareNative = false,
                    isInAppSuperRes = true,
                    detailHint = "机内 25MP 超解析直出（5760×4320）· 受系统第三方接口 ${maxHardwareMp}MP 限制，已启用高精度细节重建"
                )
            }
            if (maxHardwareMp < 36 && effectiveCeiling >= 48) {
                tiers += PhotoResolutionTier(
                    label = "50MP",
                    width = 8192,
                    height = if (preferAspect43) 6144 else 4608,
                    megaPixels = 50,
                    usesMaximumResolutionMode = true,
                    isHardwareNative = false,
                    isInAppSuperRes = false,
                    detailHint = "系统限制第三方 Camera2 最高直出 ${maxHardwareMp}MP，按快门或点「原相机拍」可调用原生 50MP 并自动回传"
                )
            }
            if (maxHardwareMp < 150 && sensorNativeMaxMp >= 150) {
                tiers += PhotoResolutionTier(
                    label = "2亿",
                    width = 16384,
                    height = if (preferAspect43) 12288 else 9216,
                    megaPixels = 200,
                    usesMaximumResolutionMode = true,
                    isHardwareNative = false,
                    isInAppSuperRes = false,
                    detailHint = "系统限制第三方 Camera2 直出 2 亿像素，按快门或点「原相机拍」可调用原生 2 亿超清并自动回传"
                )
            }
        }

        return tiers
    }

    /**
     * Logarithmic zoom <-> wheel fraction mapping so 0.5x..1x has the exact same tactile
     * finger precision as 1x..2x or 2x..4x.
     */
    fun zoomToWheelFraction(zoom: Float, minZoom: Float, maxZoom: Float): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin + 0.01f)
        val clamped = zoom.coerceIn(safeMin, safeMax)
        val denom = ln((safeMax / safeMin).toDouble()).coerceAtLeast(1e-5)
        return (ln((clamped / safeMin).toDouble()) / denom).toFloat().coerceIn(0f, 1f)
    }

    fun wheelFractionToZoom(fraction: Float, minZoom: Float, maxZoom: Float): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin + 0.01f)
        val t = fraction.coerceIn(0f, 1f).toDouble()
        val ratio = safeMin.toDouble() * exp(t * ln((safeMax / safeMin).toDouble()))
        return ratio.toFloat().coerceIn(safeMin, safeMax)
    }

    /**
     * Extracts supported standard video recording frame rates (24 / 30 / 60 fps)
     * from Camera2 `CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES`.
     */
    fun extractSupportedVideoFps(ranges: List<Pair<Int, Int>>): List<Int> {
        if (ranges.isEmpty()) return listOf(30)
        val candidates = listOf(24, 30, 60)
        val supported = candidates.filter { target ->
            ranges.any { (lower, upper) ->
                (lower == target && upper == target) || (lower <= target && upper >= target && upper <= target + 1)
            }
        }
        return if (supported.isEmpty()) listOf(30) else supported
    }

    /**
     * Picks the tightest constant-FPS hardware AE range (strongly preferring exact `[fps, fps]`)
     * from `CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES` to eliminate video frame-rate drops & jitter.
     */
    fun pickLockedFpsRange(targetFps: Int, ranges: List<Pair<Int, Int>>): Pair<Int, Int> {
        if (ranges.isEmpty()) return targetFps to targetFps
        // 1. Exact locked constant FPS range [fps, fps]
        ranges.firstOrNull { (lo, hi) -> lo == targetFps && hi == targetFps }?.let { return it }
        // 2. Tightest upper-matching range whose upper == targetFps (highest lower bound first)
        ranges.filter { (_, hi) -> hi == targetFps }
            .maxByOrNull { (lo, _) -> lo }
            ?.let { return it }
        // 3. Fallback closest fixed range
        return ranges.minByOrNull { (lo, hi) -> abs(hi - targetFps) * 2 + abs(hi - lo) }
            ?: (targetFps to targetFps)
    }

    fun formatZoomLabel(zoom: Float): String {
        val nearestInt = zoom.roundToInt()
        return if (abs(zoom - nearestInt) < 0.06f && nearestInt >= 1) {
            "${nearestInt}x"
        } else {
            String.format(Locale.US, "%.1fx", zoom)
        }
    }
}
