package com.inknotebook.core.pagecurl

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import kotlin.math.abs

enum class PageTurnSoundType {
    FAST_RUSTLE,
    DEEP_TURN
}

data class PageTurnSoundIds(
    @RawRes val fastRustleResId: Int,
    @RawRes val deepTurnResId: Int
)

/**
 * Pure selector matching specification section 2.7:
 * - "Быстрый шелест" for normal quick swipes
 * - "Глубокий переворот" for slow swipes or multi-page jumps
 */
object PageTurnSoundSelector {
    const val DEEP_TURN_DURATION_THRESHOLD_MS = 450L

    fun selectSoundType(swipeDurationMillis: Long, pageDelta: Int): PageTurnSoundType {
        return if (abs(pageDelta) > 1 || swipeDurationMillis >= DEEP_TURN_DURATION_THRESHOLD_MS) {
            PageTurnSoundType.DEEP_TURN
        } else {
            PageTurnSoundType.FAST_RUSTLE
        }
    }
}

/**
 * SoundPool wrapper for page-turn audio feedback.
 * Safely skips zero-byte stub files until real audio samples are placed in res/raw/.
 */
class PageTurnSoundPlayer(
    context: Context,
    soundIds: PageTurnSoundIds
) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedSampleIds = HashSet<Int>()
    private val fastSampleId: Int
    private val deepSampleId: Int

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSampleIds += sampleId
            }
        }
        fastSampleId = loadIfNonEmpty(context, soundIds.fastRustleResId)
        deepSampleId = loadIfNonEmpty(context, soundIds.deepTurnResId)
    }

    fun play(type: PageTurnSoundType, soundEnabled: Boolean) {
        if (!soundEnabled) return
        val sampleId = when (type) {
            PageTurnSoundType.FAST_RUSTLE -> fastSampleId
            PageTurnSoundType.DEEP_TURN -> deepSampleId
        }
        if (sampleId != 0 && sampleId in loadedSampleIds) {
            soundPool.play(sampleId, 0.85f, 0.85f, 1, 0, 1.0f)
        }
    }

    fun release() {
        loadedSampleIds.clear()
        soundPool.release()
    }

    private fun loadIfNonEmpty(context: Context, @RawRes resId: Int): Int {
        if (resId == 0) return 0
        return runCatching {
            context.resources.openRawResourceFd(resId).use { afd ->
                if (afd.length <= 0L) 0 else soundPool.load(afd, 1)
            }
        }.getOrDefault(0)
    }
}
