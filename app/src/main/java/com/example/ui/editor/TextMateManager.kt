package com.example.ui.editor

import android.content.Context
import com.example.data.EditorThemePreset
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.tm4e.core.registry.IThemeSource

object TextMateManager {

    @Volatile
    private var initialized = false

    private val THEME_FILES = listOf(
        Triple("studio_light", "textmate/themes/studio_light.json", false),
        Triple("studio_dark", "textmate/themes/studio_dark.json", true),
        Triple("monokai", "textmate/themes/monokai.json", true),
        Triple("dracula", "textmate/themes/dracula.json", true),
        Triple("solarized_light", "textmate/themes/solarized_light.json", false)
    )

    private val HTML_KEYWORDS = arrayOf(
        "html", "head", "body", "div", "span", "main", "section", "header", "footer", "nav",
        "article", "aside", "figure", "figcaption", "details", "summary", "dialog",
        "h1", "h2", "h3", "h4", "p", "a", "img", "button", "input", "textarea", "select",
        "option", "form", "label", "fieldset", "legend", "ul", "ol", "li", "table",
        "thead", "tbody", "tfoot", "tr", "td", "th", "script", "style", "link", "meta",
        "title", "canvas", "svg", "path", "video", "audio", "source", "iframe", "template",
        "class", "id", "href", "src", "alt", "type", "value", "name", "placeholder", "rel",
        "charset", "viewport", "defer", "async", "required", "disabled", "checked",
        "aria-label", "aria-hidden", "role", "tabindex", "data-id", "onclick", "oninput"
    )

    private val CSS_KEYWORDS = arrayOf(
        "display", "flex", "inline-flex", "grid", "inline-grid", "block", "inline-block",
        "align-items", "align-content", "justify-content", "justify-items", "place-items",
        "gap", "row-gap", "column-gap", "padding", "margin", "width", "height", "max-width",
        "min-width", "max-height", "min-height", "aspect-ratio", "background",
        "background-color", "background-image", "linear-gradient", "radial-gradient",
        "color", "font-family", "font-size", "font-weight", "line-height", "letter-spacing",
        "text-align", "text-decoration", "text-overflow", "border", "border-radius",
        "box-shadow", "backdrop-filter", "filter", "position", "relative", "absolute",
        "fixed", "sticky", "inset", "top", "left", "right", "bottom", "z-index",
        "overflow", "overflow-x", "overflow-y", "cursor", "pointer-events", "user-select",
        "transition", "transform", "animation", "keyframes", "opacity", "visibility",
        "flex-direction", "flex-wrap", "flex-grow", "grid-template-columns",
        "grid-template-rows", "box-sizing", "border-box", "clamp", "minmax", "var",
        "@media", "@keyframes", ":hover", ":focus", ":active", "::before", "::after"
    )

    private val JS_KEYWORDS = arrayOf(
        "const", "let", "var", "function", "return", "async", "await", "if", "else", "for",
        "while", "do", "switch", "case", "default", "break", "continue", "try", "catch",
        "finally", "throw", "new", "this", "super", "class", "extends", "import", "export",
        "document", "window", "navigator", "location", "history", "console", "log", "warn",
        "error", "table", "querySelector", "querySelectorAll", "getElementById",
        "createElement", "append", "appendChild", "remove", "addEventListener",
        "removeEventListener", "preventDefault", "stopPropagation", "innerHTML",
        "textContent", "value", "classList", "dataset", "style", "setAttribute",
        "getAttribute", "localStorage", "sessionStorage", "getItem", "setItem",
        "JSON", "parse", "stringify", "fetch", "Response", "Promise", "all", "race",
        "setTimeout", "clearTimeout", "setInterval", "clearInterval",
        "requestAnimationFrame", "cancelAnimationFrame", "Array", "from", "map", "filter",
        "reduce", "forEach", "find", "some", "every", "Object", "keys", "values", "entries",
        "Math", "random", "floor", "ceil", "round", "min", "max", "Date", "now", "DOMContentLoaded"
    )

    suspend fun prewarmAsync(context: Context) {
        if (initialized) return
        withContext(Dispatchers.IO) {
            ensureInitialized(context)
        }
    }

    @Synchronized
    fun ensureInitialized(context: Context) {
        if (initialized) return
        runCatching {
            val fileProvider = FileProviderRegistry.getInstance()
            fileProvider.addFileProvider(AssetsFileResolver(context.applicationContext.assets))

            val themeRegistry = ThemeRegistry.getInstance()
            for ((name, assetPath, isDark) in THEME_FILES) {
                val stream = fileProvider.tryGetInputStream(assetPath) ?: continue
                val source = IThemeSource.fromInputStream(stream, assetPath, null)
                val model = ThemeModel(source, name).apply {
                    this.isDark = isDark
                }
                themeRegistry.loadTheme(model)
            }
            themeRegistry.setTheme("studio_light")

            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
            initialized = true
        }
    }

    fun resolveThemeName(preset: EditorThemePreset, isAppDark: Boolean): String {
        return when (preset) {
            EditorThemePreset.AUTO -> if (isAppDark) "studio_dark" else "studio_light"
            EditorThemePreset.MONOKAI -> "monokai"
            EditorThemePreset.DRACULA -> "dracula"
            EditorThemePreset.SOLARIZED_LIGHT -> "solarized_light"
        }
    }

    fun createColorScheme(context: Context, preset: EditorThemePreset, isAppDark: Boolean): TextMateColorScheme? {
        ensureInitialized(context)
        return runCatching {
            val themeName = resolveThemeName(preset, isAppDark)
            val themeRegistry = ThemeRegistry.getInstance()
            themeRegistry.setTheme(themeName)
            TextMateColorScheme.create(themeRegistry)
        }.getOrNull()
    }

    fun scopeForExtension(ext: String): String? {
        return when (ext.lowercase()) {
            "html", "htm", "svg", "xml" -> "text.html.basic"
            "css" -> "source.css"
            "js", "mjs", "jsx", "ts", "tsx" -> "source.js"
            "json" -> "source.json"
            "md" -> "text.html.markdown"
            else -> null
        }
    }

    fun createLanguageForExtension(context: Context, ext: String): Language {
        ensureInitialized(context)
        val scope = scopeForExtension(ext) ?: return EmptyLanguage()
        return runCatching {
            val lang = TextMateLanguage.create(scope, true)
            val keywords = when (ext.lowercase()) {
                "html", "htm" -> HTML_KEYWORDS
                "css" -> CSS_KEYWORDS
                "js", "mjs", "jsx", "ts", "tsx" -> JS_KEYWORDS
                else -> null
            }
            if (keywords != null) {
                runCatching { lang.setCompleterKeywords(keywords) }
            }
            lang
        }.getOrElse { EmptyLanguage() }
    }
}
