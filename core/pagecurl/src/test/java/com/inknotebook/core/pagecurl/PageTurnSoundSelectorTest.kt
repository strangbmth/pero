package com.inknotebook.core.pagecurl

import org.junit.Assert.assertEquals
import org.junit.Test

class PageTurnSoundSelectorTest {

    @Test
    fun `fast single-page swipe selects FAST_RUSTLE`() {
        assertEquals(
            PageTurnSoundType.FAST_RUSTLE,
            PageTurnSoundSelector.selectSoundType(swipeDurationMillis = 180L, pageDelta = 1)
        )
        assertEquals(
            PageTurnSoundType.FAST_RUSTLE,
            PageTurnSoundSelector.selectSoundType(swipeDurationMillis = 240L, pageDelta = -1)
        )
    }

    @Test
    fun `slow swipe or multi-page jump selects DEEP_TURN`() {
        assertEquals(
            PageTurnSoundType.DEEP_TURN,
            PageTurnSoundSelector.selectSoundType(swipeDurationMillis = 520L, pageDelta = 1)
        )
        assertEquals(
            PageTurnSoundType.DEEP_TURN,
            PageTurnSoundSelector.selectSoundType(swipeDurationMillis = 150L, pageDelta = 2)
        )
    }
}
