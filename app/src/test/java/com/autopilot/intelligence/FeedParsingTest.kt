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
    fun videoFeedRequiresDrivingContextAndTestEvidence() {
        assertTrue(isRelevantDrivingVideo("华为 ADS 城区道路智驾实测"))
        assertTrue(isRelevantDrivingVideo("小鹏 XNGP 复杂路况挑战"))
        assertTrue(isRelevantDrivingVideo("NOA 城市道路第一视角实拍"))
        assertTrue(isRelevantDrivingVideo("城区领航 行车记录仪通勤实测"))
        assertTrue(!isRelevantDrivingVideo("特斯拉新车发布会完整回顾"))
        assertTrue(!isRelevantDrivingVideo("普通汽车试驾体验"))
    }

    @Test
    fun videoCoverageBucketsDifferentVendorsAndInterleavesResults() {
        val stories = listOf(
            Story("特斯拉 FSD 城区道路实测 1", "https://x/1", "B站", "", "智能驾驶", "实测视频", "", 5L),
            Story("特斯拉 FSD 城区道路实测 2", "https://x/2", "B站", "", "智能驾驶", "实测视频", "", 4L),
            Story("华为 ADS 城区道路实测", "https://x/3", "B站", "", "智能驾驶", "实测视频", "", 3L),
            Story("Momenta 城区智驾实测", "https://x/4", "YouTube", "", "智能驾驶", "实测视频", "", 2L)
        )
        val balanced = balanceVideoCoverage(stories)
        assertEquals("特斯拉 FSD 城区道路实测 1", balanced[0].title)
        assertTrue(balanced.take(3).any { it.title.contains("华为") })
        assertTrue(balanced.take(3).any { it.title.contains("Momenta") })
        assertEquals("Momenta", videoVendorBucket("Momenta 城区智驾实测"))
    }

    @Test
    fun videoVendorBucketingDoesNotMatchAcronymsInsideEnglishWords() {
        assertEquals("特斯拉", videoVendorBucket("Tesla FSD roads test"))
        assertTrue(videoVendorBucket("Shadow mode test") != "小米")
    }

    @Test
    fun aiFeedIncludesMajorModelsAndEmbodiedAiWithoutDrivingContext() {
        assertTrue(isRelevantAi("OpenAI 发布 ChatGPT 新模型"))
        assertTrue(isRelevantAi("Google Gemini 推出模型更新"))
        assertTrue(isRelevantAi("具身智能机器人新进展"))
        assertTrue(!isRelevantAi("某品牌汽车公布新车售价"))
    }

    @Test
    fun clustersOnlyMatchingOtaEventCoverage() {
        val stories = listOf(
            Story("比亚迪天神之眼城区领航 OTA 推送", "https://x/byd1", "媒体甲", "", "智能驾驶", "版本更新", "", 30L),
            Story("比亚迪城区 NOA 新版本更新", "https://x/byd2", "媒体乙", "", "智能驾驶", "版本更新", "", 20L),
            Story("比亚迪高速领航 OTA 升级", "https://x/byd3", "媒体丙", "", "智能驾驶", "版本更新", "", 10L),
            Story("华为 ADS 城区领航 OTA 推送", "https://x/hw1", "媒体丁", "", "智能驾驶", "版本更新", "", 5L)
        )
        val clustered = clusterRelatedEvents(stories)
        assertEquals(3, clustered.size)
        val bydUrban = clustered.first { it.title.contains("比亚迪") && it.title.contains("城区") }
        assertEquals(2, bydUrban.relatedCount)
        assertTrue(bydUrban.source.contains("媒体甲"))
        assertTrue(bydUrban.source.contains("媒体乙"))
    }

    @Test
    fun clustersDuplicateAiCoverageButKeepsDifferentModelVersions() {
        val stories = listOf(
            Story("OpenAI 发布 GPT-5.2 新模型", "https://x/ai1", "媒体甲", "", "AI", "模型发布", "", 30L),
            Story("GPT-5.2 正式发布，OpenAI 更新模型能力", "https://x/ai2", "媒体乙", "", "AI", "模型发布", "", 20L),
            Story("OpenAI 发布 GPT-5.3 新模型", "https://x/ai3", "媒体丙", "", "AI", "模型发布", "", 10L),
            Story("Google Gemini 3 模型更新", "https://x/ai4", "媒体丁", "", "AI", "模型发布", "", 5L)
        )
        val clustered = clusterAiStories(stories)
        assertEquals(3, clustered.size)
        val gpt52 = clustered.first { it.title.contains("5.2") || it.source.contains("媒体甲") }
        assertEquals(2, gpt52.relatedCount)
    }

    @Test
    fun aiEventMatcherDoesNotMergeDifferentModelFamilies() {
        assertTrue(!aiTitlesDescribeSameEvent("OpenAI 发布 GPT-5.2", "Google 发布 Gemini 3"))
    }

    @Test
    fun videoRelevancePrioritizesDrivingDemonstrationsAcrossBrands() {
        assertTrue(isRelevantVideo("华为 ADS 城区智驾道路实测"))
        assertTrue(isRelevantVideo("Momenta 城市 NOA 挑战赛"))
        assertTrue(isRelevantVideo("Waymo Robotaxi 道路测试"))
        assertTrue(!isRelevantVideo("某品牌新车上市售价公布"))
        assertTrue(!isRelevantVideo("普通 SUV 外观内饰静态体验"))
    }

    @Test
    fun excludesUnknownAndOutOfWindowDatesFromRecentResults() {
        assertTrue(!isStoryWithinWindow(0L, 100L))
        assertTrue(!isStoryWithinWindow(99L, 100L))
        assertTrue(isStoryWithinWindow(100L, 100L))
        assertTrue(isStoryWithinWindow(101L, 100L))
    }

    @Test
    fun cacheMergeKeepsUnfailedCategoriesAndPrefersFreshDuplicates() {
        val existing = listOf(
            Story("旧版智驾 OTA", "https://x/ota", "媒体甲", "", "智能驾驶", "版本更新", "", 120L),
            Story("旧 AI 模型", "https://x/ai", "媒体乙", "", "AI", "模型发布", "", 110L),
            Story("未知日期旧条目", "https://x/unknown", "媒体丙", "", "AI", "模型发布", "", 0L),
            Story("过期条目", "https://x/expired", "媒体丁", "", "AI", "模型发布", "", 50L)
        )
        val fresh = listOf(
            Story("新版智驾 OTA", "https://x/ota", "官方", "", "智能驾驶", "版本更新", "", 130L),
            Story("新视频", "https://x/video", "B站", "", "智能驾驶", "实测视频", "", 125L)
        )
        val merged = mergeStoryCache(existing, fresh, cutoff = 100L)
        assertEquals(3, merged.size)
        assertEquals("新版智驾 OTA", merged.first { it.link == "https://x/ota" }.title)
        assertTrue(merged.any { it.link == "https://x/ai" })
        assertTrue(merged.any { it.link == "https://x/video" })
        assertTrue(merged.none { it.link == "https://x/unknown" || it.link == "https://x/expired" })
    }

    @Test
    fun cacheMergeHonorsMaximumItemLimit() {
        val stories = (1..5).map { index ->
            Story("条目 $index", "https://x/$index", "媒体", "", "AI", "模型发布", "", index.toLong())
        }
        assertEquals(2, mergeStoryCache(emptyList(), stories, cutoff = 1L, maxItems = 2).size)
    }

    @Test
    fun comparesPrereleaseBuildNumbersNumerically() {
        assertTrue(compareVersions("2.0.0-dev.104", "2.0.0-dev.103") > 0)
        assertTrue(compareVersions("2.0.0-dev.9", "2.0.0-dev.10") < 0)
        assertEquals(0, compareVersions("2.0.0-dev.104", "2.0.0-dev.104"))
    }

    @Test
    fun stableReleaseRanksAboveItsPrerelease() {
        assertTrue(compareVersions("2.0.0", "2.0.0-dev.104") > 0)
        assertTrue(compareVersions("2.0.0-dev.104", "2.0.0") < 0)
        assertTrue(compareVersions("2.0.1-dev.1", "2.0.0") > 0)
    }

}
