package com.example.engine

import java.util.Locale

data class CombinedPlaygroundResult(
    val fullHtml: String,
    val cssStartLine: Int,
    val cssEndLine: Int,
    val jsStartLine: Int,
    val jsEndLine: Int
)

object PlaygroundHtmlHelper {

    fun combine(
        html: String,
        css: String,
        js: String,
        includeErrorBridge: Boolean = true
    ): CombinedPlaygroundResult {
        val trimmedHtml = html.ifBlank {
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Playground</title>
            </head>
            <body>
            </body>
            </html>
            """.trimIndent()
        }

        val hasHtmlTag = Regex("""<html[\s>]""", RegexOption.IGNORE_CASE).containsMatchIn(trimmedHtml)
        var doc = if (hasHtmlTag) {
            trimmedHtml
        } else {
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Playground</title>
            </head>
            <body>
            $trimmedHtml
            </body>
            </html>
            """.trimIndent()
        }

        // Replace references to default external playground CSS/JS files when inline CSS/JS are provided
        if (css.isNotBlank()) {
            doc = doc.replace(
                Regex("""<link[^>]*href\s*=\s*["'](?:\.?/?(?:css/)?)style\.css["'][^>]*>""", RegexOption.IGNORE_CASE),
                ""
            )
        }
        if (js.isNotBlank()) {
            doc = doc.replace(
                Regex("""<script[^>]*src\s*=\s*["'](?:\.?/?(?:js/)?)app\.js["'][^>]*>\s*</script>""", RegexOption.IGNORE_CASE),
                ""
            )
        }

        // Ensure UTF-8 charset for Unicode / Bangla rendering
        if (!Regex("""<meta[^>]*charset""", RegexOption.IGNORE_CASE).containsMatchIn(doc)) {
            val headMatch = Regex("""<head[^>]*>""", RegexOption.IGNORE_CASE).find(doc)
            if (headMatch != null) {
                doc = doc.substring(0, headMatch.range.last + 1) +
                    "\n  <meta charset=\"UTF-8\">" +
                    doc.substring(headMatch.range.last + 1)
            }
        }

        // Ensure responsive viewport
        if (!Regex("""<meta[^>]*viewport""", RegexOption.IGNORE_CASE).containsMatchIn(doc)) {
            val headMatch = Regex("""<head[^>]*>""", RegexOption.IGNORE_CASE).find(doc)
            if (headMatch != null) {
                doc = doc.substring(0, headMatch.range.last + 1) +
                    "\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">" +
                    doc.substring(headMatch.range.last + 1)
            }
        }

        var cssStartLine = -1
        var cssEndLine = -1
        if (css.isNotBlank()) {
            val styleBlock = "<style id=\"webnest-playground-css\">\n$css\n</style>"
            val headClose = Regex("""</head>""", RegexOption.IGNORE_CASE).find(doc)
            val beforePart = if (headClose != null) doc.substring(0, headClose.range.first) else ""
            doc = if (headClose != null) {
                cssStartLine = beforePart.count { it == '\n' } + 2
                cssEndLine = cssStartLine + css.count { it == '\n' }
                doc.substring(0, headClose.range.first) + styleBlock + "\n" + doc.substring(headClose.range.first)
            } else {
                cssStartLine = doc.count { it == '\n' } + 2
                cssEndLine = cssStartLine + css.count { it == '\n' }
                "$styleBlock\n$doc"
            }
        }

        val errorBridgeScript = if (includeErrorBridge) {
            """
            <script id="webnest-playground-bridge">
            (function(){
              if (window.__webnestPlaygroundHooked) return;
              window.__webnestPlaygroundHooked = true;
              window.addEventListener('error', function(e) {
                try {
                  if (window.${LocalProjectWebViewClient.BRIDGE_NAME}) {
                    window.${LocalProjectWebViewClient.BRIDGE_NAME}.reportError('ERROR', String(e.message || e.error || 'Runtime error'), 'playground.js', Number(e.lineno || 0), 'JS');
                  }
                } catch(_) {}
              });
              window.addEventListener('unhandledrejection', function(e) {
                try {
                  if (window.${LocalProjectWebViewClient.BRIDGE_NAME}) {
                    window.${LocalProjectWebViewClient.BRIDGE_NAME}.reportError('ERROR', 'Unhandled Promise rejection: ' + String(e.reason), 'playground.js', 0, 'PROMISE');
                  }
                } catch(_) {}
              });
            })();
            </script>
            """.trimIndent()
        } else ""

        var jsStartLine = -1
        var jsEndLine = -1
        val bodyClose = Regex("""</body>""", RegexOption.IGNORE_CASE).find(doc)
        val combinedScripts = buildString {
            if (errorBridgeScript.isNotBlank()) {
                append(errorBridgeScript)
                append('\n')
            }
        }
        if (combinedScripts.isNotBlank()) {
            doc = if (bodyClose != null) {
                doc.substring(0, bodyClose.range.first) + combinedScripts + doc.substring(bodyClose.range.first)
            } else {
                "$doc\n$combinedScripts"
            }
        }

        if (js.isNotBlank()) {
            val scriptTag = "<script id=\"webnest-playground-js\">\n$js\n</script>"
            val bodyClose2 = Regex("""</body>""", RegexOption.IGNORE_CASE).find(doc)
            doc = if (bodyClose2 != null) {
                val prefix = doc.substring(0, bodyClose2.range.first)
                jsStartLine = prefix.count { it == '\n' } + 2
                jsEndLine = jsStartLine + js.count { it == '\n' }
                prefix + scriptTag + "\n" + doc.substring(bodyClose2.range.first)
            } else {
                jsStartLine = doc.count { it == '\n' } + 2
                jsEndLine = jsStartLine + js.count { it == '\n' }
                "$doc\n$scriptTag"
            }
        }

        return CombinedPlaygroundResult(
            fullHtml = doc,
            cssStartLine = cssStartLine,
            cssEndLine = cssEndLine,
            jsStartLine = jsStartLine,
            jsEndLine = jsEndLine
        )
    }

    fun computeRelativePath(fromHtmlPath: String, targetAssetPath: String): String {
        val fromSegments = fromHtmlPath.replace('\\', '/').trimStart('/').split('/').dropLast(1).filter { it.isNotBlank() }
        val toSegments = targetAssetPath.replace('\\', '/').trimStart('/').split('/').filter { it.isNotBlank() }
        var common = 0
        while (common < fromSegments.size && common < toSegments.size && fromSegments[common] == toSegments[common]) {
            common++
        }
        val up = List(fromSegments.size - common) { ".." }
        val down = toSegments.drop(common)
        return (up + down).joinToString("/")
    }

    fun autoLinkAssetIntoHtml(
        htmlContent: String,
        assetRelativePath: String,
        targetHtmlRelativePath: String
    ): String {
        val ext = assetRelativePath.substringAfterLast('.', "").lowercase(Locale.US)
        val href = computeRelativePath(targetHtmlRelativePath, assetRelativePath)
        if (href.isBlank() || htmlContent.contains(href)) return htmlContent

        return when (ext) {
            "css" -> {
                val linkTag = """  <link rel="stylesheet" href="$href">"""
                val headClose = Regex("""</head>""", RegexOption.IGNORE_CASE).find(htmlContent)
                if (headClose != null) {
                    htmlContent.substring(0, headClose.range.first) + linkTag + "\n" + htmlContent.substring(headClose.range.first)
                } else {
                    "$linkTag\n$htmlContent"
                }
            }
            "js", "mjs" -> {
                val scriptTag = """  <script src="$href"></script>"""
                val bodyClose = Regex("""</body>""", RegexOption.IGNORE_CASE).find(htmlContent)
                if (bodyClose != null) {
                    htmlContent.substring(0, bodyClose.range.first) + scriptTag + "\n" + htmlContent.substring(bodyClose.range.first)
                } else {
                    "$htmlContent\n$scriptTag"
                }
            }
            else -> htmlContent
        }
    }
}
