package com.autopilot.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedParsingTest {
    @Test
    fun parsesStandardRssDate() {
        val actual = parsePublishedAt("Sat, 27 Dec 2026 10:30:00 GMT")
        assertTrue("Expected a valid timestamp", actual > 0L)
    }

    @Test
    fun rejectsBlankOrMalformedDate() {
        assertEquals(0L, parsePublishedAt(""))
        assertEquals(0L, parsePublishedAt("not-a-date"))
    }

    @Test
    fun keepsStoriesWithUnknownPublicationDatesInsteadOfDroppingThem() {
        val cutoff = 1_000_000L
        assertTrue(isStoryWithinWindow(0L, cutoff))
        assertTrue(isStoryWithinWindow(900_000L, cutoff).not())
        assertTrue(isStoryWithinWindow(1_000_000L, cutoff))
    }

    @Test
    fun extractsHttpsThumbnailFromDescription() {
        val actual = extractThumbnail(
            """<p><img src="https://cdn.example.com/thumb.jpg"></p>""",
            "https://example.com/story"
        )
        assertEquals("https://cdn.example.com/thumb.jpg", actual)
    }

    @Test
    fun derivesYoutubeThumbnailWhenDescriptionHasNone() {
        val actual = extractThumbnail(
            "No image available",
            "https://www.youtube.com/watch?v=abcdefghijk"
        )
        assertEquals("https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg", actual)
    }

    @Test
    fun ignoresNonHttpsImageAndFallsBackToEmpty() {
        val actual = extractThumbnail(
            """<img src="javascript:alert(1)">""",
            "https://example.com/story"
        )
        assertTrue(actual.isEmpty())
    }
}
