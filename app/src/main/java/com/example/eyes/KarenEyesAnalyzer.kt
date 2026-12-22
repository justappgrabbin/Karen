package com.example.eyes

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.SarcasmLevel
import kotlin.math.abs

data class VisualInspectionReport(
    val width: Int,
    val height: Int,
    val avgLuminancePct: Int,
    val brightnessTag: String,
    val dominantChannel: String,
    val contrastScore: Int,
    val summaryText: String,
)

object KarenEyesAnalyzer {

    /**
     * Pure on-device optical telemetry analyzer (requires zero LLM or network).
     */
    fun inspectDeterministically(
        bitmap: Bitmap,
        sarcasmLevel: SarcasmLevel,
    ): VisualInspectionReport {
        val w = bitmap.width
        val h = bitmap.height
        val stepX = (w / 32).coerceAtLeast(1)
        val stepY = (h / 32).coerceAtLeast(1)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var lumSum = 0.0
        var prevLum = -1.0
        var edgeDeltaSum = 0.0
        var sampleCount = 0

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val lum = 0.299 * r + 0.587 * g + 0.114 * b

                rSum += r
                gSum += g
                bSum += b
                lumSum += lum
                if (prevLum >= 0) {
                    edgeDeltaSum += abs(lum - prevLum)
                }
                prevLum = lum
                sampleCount++
                x += stepX
            }
            y += stepY
        }

        val count = sampleCount.coerceAtLeast(1)
        val avgLumPct = ((lumSum / count) / 255.0 * 100.0).toInt().coerceIn(0, 100)
        val avgR = rSum / count
        val avgG = gSum / count
        val avgB = bSum / count
        val contrastScore = ((edgeDeltaSum / count) / 255.0 * 100.0).toInt().coerceIn(0, 100)

        val brightnessTag = when {
            avgLumPct < 18 -> "Pitch Dark"
            avgLumPct < 42 -> "Dim"
            avgLumPct < 75 -> "Balanced"
            else -> "High Exposure"
        }

        val maxDiff = maxOf(abs(avgR - avgG), abs(avgG - avgB), abs(avgR - avgB))
        val dominant = when {
            maxDiff < 14 -> "Neutral / Monochrome"
            avgR >= avgG && avgR >= avgB -> "Warm Red / Amber"
            avgG >= avgR && avgG >= avgB -> "Emerald / Green"
            else -> "Oceanic Blue / Cyan"
        }

        val snark = when (sarcasmLevel) {
            SarcasmLevel.MILD -> "Optical scan finished."
            SarcasmLevel.CLASSIC -> "My optical sensors analyzed your masterpiece—and I'm underwhelmed."
            SarcasmLevel.RUTHLESS -> "I processed ${w}x${h} pixels of pure mediocrity."
        }

        val summary = "$snark Frame: ${w}x${h}, Brightness: $avgLumPct% ($brightnessTag), Dominant tone: $dominant, Detail contrast: $contrastScore%."
        return VisualInspectionReport(
            width = w,
            height = h,
            avgLuminancePct = avgLumPct,
            brightnessTag = brightnessTag,
            dominantChannel = dominant,
            contrastScore = contrastScore,
            summaryText = summary,
        )
    }
}
