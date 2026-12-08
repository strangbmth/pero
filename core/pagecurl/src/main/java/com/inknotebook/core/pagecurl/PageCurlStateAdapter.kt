package com.inknotebook.core.pagecurl

/**
 * Pure state-mapping helpers bridging real persisted notebook pages with PageCurl's page count.
 * Always exposes one trailing virtual blank page so forward curl past the last page animates
 * smoothly before persisting the new page in Room.
 */
object PageCurlStateAdapter {

    fun virtualPageCount(realPageCount: Int): Int =
        (realPageCount + 1).coerceAtLeast(2)

    fun shouldAppendNewPage(curlPageIndex: Int, realPageCount: Int): Boolean =
        realPageCount > 0 && curlPageIndex >= realPageCount
}
