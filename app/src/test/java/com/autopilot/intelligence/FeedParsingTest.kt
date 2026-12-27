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
    fun parsesIso8601DateWithUtcOffset() {
        val actual = parsePublishedAt("2026-12-27T10:30:00+08:00")
        assertTrue("Expected ISO-8601 date to parse", actual > 0L)
    }

    @Test
    fun rejectsBlankOrMalformedDate() {
        assertEquals(0L, parsePublishedAt(""))
        assertEquals(0L, parsePublishedAt("not-a-date"))
    }

    @Test
    fun identifiesDomesticSmartDrivingAndAiTopics() {
        assertTrue(isRelevantChinaTech("小鹏 XOS 6.4.0 智驾 OTA 推送"))
        assertTrue(isRelevantChinaTech("DeepSeek 发布新一代大模型"))
        assertTrue(!isRelevantChinaTech("普通消费电子产品促销"))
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
    @Test
    fun rejectsGenericCarSalesNewsFromDrivingFeed() {
        assertTrue(!isRelevantDriving("某品牌推出新款 SUV 并公布售价"))
        assertTrue(!isRelevantDriving("车企公布年度销量和促销政策"))
    }

    @Test
    fun acceptsSupplierSoftwareAndOrganizationEvents() {
        assertTrue(isRelevantDriving("卓驭发布智驾软件新版本"))
        assertTrue(isRelevantDriving("Momenta 智驾团队组织调整"))
        assertEquals("组织变化", inferStoryKind("Momenta 智驾团队裁员", "行业动态"))
        assertEquals("版本更新", inferStoryKind("小鹏 XNGP OTA 新版本推送", "行业动态"))
    }

    @Test
    fun aiFeedIncludesMajorModelsAndEmbodiedAiWithoutDrivingContext() {
        assertTrue(isRelevantAi("OpenAI 发布 ChatGPT 新模型"))
        assertTrue(isRelevantAi("Google Gemini 推出模型更新"))
        assertTrue(isRelevantAi("具身智能机器人新进展"))
        assertTrue(!isRelevantAi("某品牌汽车公布新车售价"))
    }

}
