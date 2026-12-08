package com.inknotebook.core.pagecurl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageCurlStateAdapterTest {

    @Test
    fun `virtual page count always includes one trailing blank page`() {
        assertEquals(2, PageCurlStateAdapter.virtualPageCount(0))
        assertEquals(2, PageCurlStateAdapter.virtualPageCount(1))
        assertEquals(6, PageCurlStateAdapter.virtualPageCount(5))
    }

    @Test
    fun `shouldAppendNewPage triggers only when curling onto trailing virtual page`() {
        assertFalse(PageCurlStateAdapter.shouldAppendNewPage(curlPageIndex = 0, realPageCount = 3))
        assertFalse(PageCurlStateAdapter.shouldAppendNewPage(curlPageIndex = 2, realPageCount = 3))
        assertTrue(PageCurlStateAdapter.shouldAppendNewPage(curlPageIndex = 3, realPageCount = 3))
    }
}
