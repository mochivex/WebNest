package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.AnimationSpeed
import com.example.data.BuiltInThemeBundles
import com.example.data.ContrastLevel
import com.example.data.DefaultHomeSectionOrder
import com.example.data.ExternalLinkPolicy
import com.example.data.HomeSectionId
import com.example.data.PerformanceMode
import com.example.data.ProjectPermissionMode
import com.example.data.TransitionStyle
import com.example.data.WebProjectEntity
import com.example.data.externalLinkPolicyMode
import com.example.data.parseCustomSymbols
import com.example.data.parseHiddenHomeSections
import com.example.data.parseHomeSectionOrder
import com.example.data.permCameraMode
import com.example.engine.EmmetExpander
import com.example.engine.LocalProjectWebViewClient
import com.example.engine.PlaygroundHtmlHelper
import com.example.engine.ZipProjectManager
import com.example.ui.theme.LightClayPalette
import com.example.ui.theme.WebNestMotionConfig
import com.example.ui.theme.applyTintAndContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun sanitizeSlug_normalizesAndAvoidsReservedPrefix() {
        assertEquals("my-app", ZipProjectManager.sanitizeSlug("  My App!! "))
        assertEquals("webnest", ZipProjectManager.sanitizeSlug("__webnest"))
    }

    @Test
    fun resolveUniqueSlugs_handlesDuplicatesDeterministically() {
        val p1 = WebProjectEntity(
            id = "id-1",
            name = "My App",
            description = "",
            category = "Utilities",
            createdAt = 100L
        )
        val p2 = WebProjectEntity(
            id = "id-2",
            name = "My App",
            description = "",
            category = "Utilities",
            createdAt = 200L
        )
        val p3 = WebProjectEntity(
            id = "id-3",
            name = "Other",
            description = "",
            category = "Utilities",
            serverSlug = "my-app",
            createdAt = 300L
        )

        val slugs = ZipProjectManager.resolveUniqueSlugs(listOf(p3, p1, p2))
        assertEquals("my-app", slugs["id-1"])
        assertEquals("my-app-2", slugs["id-2"])
        assertEquals("my-app-3", slugs["id-3"])
    }

    @Test
    fun isolatedProjectOrigins_areUniqueAndExtractRelativePaths() {
        val originA = LocalProjectWebViewClient.buildProjectOrigin("Project_A_123")
        val originB = LocalProjectWebViewClient.buildProjectOrigin("Project_B_456")

        assertNotEquals(originA, originB)
        assertEquals("https://proj-project-a-123.webnest.local", originA)

        val url = LocalProjectWebViewClient.buildProjectUrl("Project_A_123", "/src/app.js")
        assertEquals("https://proj-project-a-123.webnest.local/src/app.js", url)

        assertEquals(
            "src/app.js",
            LocalProjectWebViewClient.extractRelativePath("Project_A_123", "$url?v=2#top")
        )
        assertNull(
            LocalProjectWebViewClient.extractRelativePath("Project_B_456", url)
        )
    }

    @Test
    fun projectPermissionDefaults_parseSafely() {
        val proj = WebProjectEntity(
            id = "p1",
            name = "Test",
            description = "",
            category = "Utilities",
            permCamera = "invalid",
            externalLinkPolicy = "OPEN_BROWSER"
        )
        assertEquals(ProjectPermissionMode.OFF, proj.permCameraMode)
        assertEquals(ExternalLinkPolicy.OPEN_BROWSER, proj.externalLinkPolicyMode)
    }

    @Test
    fun playgroundHtmlHelper_combinesHtmlCssJsAndPreservesUtf8() {
        val result = PlaygroundHtmlHelper.combine(
            html = "<h1>হ্যালো ওয়েবনেস্ট</h1>",
            css = "h1 { color: #5b6af0; }",
            js = "console.log('ready');",
            includeErrorBridge = true
        )
        assertTrue(result.fullHtml.contains("charset=\"UTF-8\""))
        assertTrue(result.fullHtml.contains("হ্যালো ওয়েবনেস্ট"))
        assertTrue(result.fullHtml.contains("h1 { color: #5b6af0; }"))
        assertTrue(result.fullHtml.contains("console.log('ready');"))
        assertTrue(result.jsStartLine > 0)
    }

    @Test
    fun playgroundHtmlHelper_autoLinksCssAndJsRelativePaths() {
        val html = "<html><head></head><body><h1>App</h1></body></html>"
        val withCss = PlaygroundHtmlHelper.autoLinkAssetIntoHtml(html, "styles/main.css", "pages/home.html")
        assertTrue(withCss.contains("""href="../styles/main.css""""))
        val withJs = PlaygroundHtmlHelper.autoLinkAssetIntoHtml(withCss, "js/app.js", "pages/home.html")
        assertTrue(withJs.contains("""src="../js/app.js""""))
    }

    @Test
    fun emmetExpander_expandsNestedSelectors() {
        val expanded = EmmetExpander.tryExpand("div.card>h2", "  ")
        assertNotNull(expanded)
        assertTrue(expanded!!.second.contains("""<div class="card">"""))
        assertTrue(expanded.second.contains("<h2>"))
    }

    @Test
    fun motionConfig_respectsPerformanceTiersAndSystemAnimatorScale() {
        val balanced = WebNestMotionConfig(
            performanceMode = PerformanceMode.BALANCED,
            animationSpeed = AnimationSpeed.NORMAL,
            systemAnimatorScale = 1f
        )
        assertEquals(120, balanced.fastMs)
        assertEquals(220, balanced.normalMs)
        assertEquals(320, balanced.slowMs)
        assertFalse(balanced.shadowsDisabled)
        assertTrue(balanced.flatDenseRows)
        assertTrue(balanced.animationsEnabled)

        val offTier = WebNestMotionConfig(
            performanceMode = PerformanceMode.OFF,
            animationSpeed = AnimationSpeed.EXPRESSIVE,
            systemAnimatorScale = 1f
        )
        assertFalse(offTier.shadowsDisabled)
        assertFalse(offTier.flatDenseRows)
        assertTrue(offTier.normalMs > 220)

        val maxTier = WebNestMotionConfig(
            performanceMode = PerformanceMode.MAX,
            animationSpeed = AnimationSpeed.NORMAL,
            systemAnimatorScale = 1f
        )
        assertTrue(maxTier.shadowsDisabled)
        assertTrue(maxTier.flatDenseRows)
        assertTrue(maxTier.normalMs < 220)

        val systemDisabled = WebNestMotionConfig(
            performanceMode = PerformanceMode.OFF,
            animationSpeed = AnimationSpeed.EXPRESSIVE,
            systemAnimatorScale = 0f
        )
        assertFalse(systemDisabled.animationsEnabled)
        assertEquals(0, systemDisabled.fastMs)
        assertEquals(0, systemDisabled.normalMs)
        assertEquals(0, systemDisabled.slowMs)

        val noneTransition = WebNestMotionConfig(
            performanceMode = PerformanceMode.OFF,
            animationSpeed = AnimationSpeed.NORMAL,
            transitionStyle = TransitionStyle.NONE,
            bounceStrength = 1.4f,
            hapticStrength = 1.3f
        )
        assertFalse(noneTransition.animationsEnabled)
        assertEquals(0, noneTransition.normalMs)
    }

    @Test
    fun builtInThemeBundles_areRichAndUnique() {
        assertTrue(BuiltInThemeBundles.size >= 8)
        val ids = BuiltInThemeBundles.map { it.id }.toSet()
        assertEquals(BuiltInThemeBundles.size, ids.size)
        BuiltInThemeBundles.forEach { bundle ->
            assertTrue(bundle.previewColorHex.startsWith("#"))
            assertTrue(bundle.previewColorHex.length == 7 || bundle.previewColorHex.length == 9)
        }
    }

    @Test
    fun homeLayoutAndCustomSymbols_parseWithSafeFallbacks() {
        val customOrder = parseHomeSectionOrder("FAVORITES, RECENT, INVALID_ID")
        assertEquals(HomeSectionId.FAVORITES, customOrder[0])
        assertEquals(HomeSectionId.RECENT, customOrder[1])
        assertEquals(DefaultHomeSectionOrder.size, customOrder.size)

        val hidden = parseHiddenHomeSections("STATS, RECENTLY_IMPORTED, UNKNOWN")
        assertEquals(setOf(HomeSectionId.STATS, HomeSectionId.RECENTLY_IMPORTED), hidden)

        val symbols = parseCustomSymbols("{ } => ;")
        assertEquals(listOf("{", "}", "=>", ";"), symbols)
        assertTrue(parseCustomSymbols("   ").isNotEmpty())
    }

    @Test
    fun clayPalette_applyTintAndContrast_modifiesSurfacesAndContrast() {
        val primary = Color(0xFF5F6DF2)
        val tinted = LightClayPalette.applyTintAndContrast(
            primary = primary,
            tintedSurfaces = true,
            contrastLevel = ContrastLevel.NORMAL
        )
        assertNotEquals(LightClayPalette.background, tinted.background)
        assertNotEquals(LightClayPalette.surface, tinted.surface)

        val highContrast = LightClayPalette.applyTintAndContrast(
            primary = primary,
            tintedSurfaces = false,
            contrastLevel = ContrastLevel.HIGH
        )
        assertNotEquals(LightClayPalette.textPrimary, highContrast.textPrimary)
        assertNotEquals(LightClayPalette.textSecondary, highContrast.textSecondary)
        assertNotEquals(LightClayPalette.divider, highContrast.divider)
    }
}
