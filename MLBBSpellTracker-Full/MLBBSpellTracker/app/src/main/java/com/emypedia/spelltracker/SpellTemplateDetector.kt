package com.emypedia.spelltracker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.abs

/**
 * Basic on-device template matcher for user-supplied gameplay crops.
 * Templates must be cropped from the same visual event the user wants to detect.
 * This is deliberately conservative; it is not a trained MLBB vision model.
 */
class SpellTemplateDetector(private val context: Context) {
    private data class Template(val name: String, val bitmap: Bitmap)
    private val templates = mutableListOf<Template>()
    private val lastDetection = mutableMapOf<String, Long>()
    private val threshold = 0.91

    init {
        SpellCatalog.all.forEach { spell ->
            val file = spell.name.lowercase().replace(" ", "_") + ".png"
            try {
                context.assets.open("spell_templates/$file").use { input ->
                    val original = BitmapFactory.decodeStream(input) ?: return@forEach
                    val normalized = Bitmap.createScaledBitmap(original, 24, 24, true)
                    if (normalized !== original) original.recycle()
                    templates += Template(spell.name, normalized)
                }
            } catch (_: Exception) { /* Template not supplied yet. */ }
        }
    }

    @Synchronized fun detect(frame: Bitmap): String? {
        if (templates.isEmpty()) return null
        var bestName: String? = null
        var bestScore = 0.0
        for (template in templates) {
            val score = findBest(frame, template.bitmap)
            if (score > bestScore) { bestScore = score; bestName = template.name }
        }
        val now = System.currentTimeMillis()
        val name = bestName ?: return null
        if (bestScore < threshold || now - (lastDetection[name] ?: 0L) < 12_000L) return null
        lastDetection[name] = now
        return name
    }

    private fun findBest(frame: Bitmap, template: Bitmap): Double {
        val tw = template.width; val th = template.height
        if (frame.width < tw || frame.height < th) return 0.0
        val templatePixels = IntArray(tw * th)
        template.getPixels(templatePixels, 0, tw, 0, 0, tw, th)
        val framePixels = IntArray(frame.width * frame.height)
        frame.getPixels(framePixels, 0, frame.width, 0, 0, frame.width, frame.height)
        var best = 0.0
        // Coarse scan keeps CPU use bounded on mobile devices.
        for (y in 0..(frame.height - th) step 4) {
            for (x in 0..(frame.width - tw) step 4) {
                var error = 0L
                var samples = 0
                for (ty in 0 until th step 3) {
                    for (tx in 0 until tw step 3) {
                        val a = templatePixels[ty * tw + tx]
                        val b = framePixels[(y + ty) * frame.width + x + tx]
                        error += abs(android.graphics.Color.red(a) - android.graphics.Color.red(b))
                        error += abs(android.graphics.Color.green(a) - android.graphics.Color.green(b))
                        error += abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b))
                        samples += 3
                    }
                }
                val score = 1.0 - error.toDouble() / (samples * 255.0)
                if (score > best) best = score
                if (best >= 0.999) return best
            }
        }
        return best
    }
}
