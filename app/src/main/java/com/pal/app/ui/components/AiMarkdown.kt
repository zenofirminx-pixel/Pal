package com.pal.app.ui.components

import com.pal.app.R
import com.pal.app.tr
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.Markwon
import io.noties.markwon.syntax.Prism4jSyntaxHighlight
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.markwon.ext.latex.JLatexMathPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import io.noties.markwon.linkify.LinkifyPlugin

private val CodeBackground = Color(0xFF111827)
private val CodeBorder = Color(0xFF273449)
private val CodeBlue = Color(0xFF60A5FA)
private val CodeGreen = Color(0xFF86EFAC)


private fun normalizeMathDelimiters(source: String): String {
    var text = source
    val protected = mutableListOf<String>()

    // Proteger le code Markdown et les maths deja valides.
    fun save(value: String): String {
        val i = protected.size
        protected.add(value)
        return "PALSAFEPLACEHOLDER$i"
    }

    text = Regex("(?s)```.*?```|`[^`]*`").replace(text) { save(it.value) }

    // Proteger les formules display $$...$$.
    text = Regex("""(?s)\$\$.*?\$\$""").replace(text) { save(it.value) }

    // \[...\] -> $$...$$
    text = Regex("""(?s)\\\[(.*?)\\\]""").replace(text) {
        "\u0024\u0024" + it.groupValues[1] + "\u0024\u0024"
    }

    // \(...\) -> $...$
    text = Regex("""(?s)\\\((.*?)\\\)""").replace(text) {
        "\u0024" + it.groupValues[1] + "\u0024"
    }

    // Proteger les maths inline existantes pour ne pas les modifier.
    text = Regex("""(?<!\$)\$(?!\$)([^$\n]+?)\$(?!\$)""").replace(text) {
        save(it.value)
    }

    // Restaurer code et formules initialement protegees.
    protected.forEachIndexed { i, value ->
        text = text.replace("PALSAFEPLACEHOLDER$i", value)
    }

    return text
}
private data class MarkdownPart(
    val code: Boolean,
    val content: String,
    val language: String = ""
)

private fun splitMarkdown(source: String): List<MarkdownPart> {
    val result = mutableListOf<MarkdownPart>()
    val regex = Regex("(?s)```([\\w+#.-]*)[^\\n]*\\n(.*?)(?:```|\\z)")
    var position = 0

    regex.findAll(source).forEach { match ->
        if (match.range.first > position) {
            result.add(
                MarkdownPart(false, source.substring(position, match.range.first))
            )
        }

        result.add(
            MarkdownPart(
                code = true,
                content = match.groupValues[2].trimEnd(),
                language = match.groupValues[1].ifBlank { "code" }
            )
        )

        position = match.range.last + 1
    }

    if (position < source.length) {
        result.add(MarkdownPart(false, source.substring(position)))
    }

    if (result.isEmpty()) result.add(MarkdownPart(false, source))
    return result
}

private fun prismLanguage(language: String): String =
    when (val name = language.lowercase()) {
        "kt", "kts" -> "kotlin"
        "js", "jsx", "ts", "tsx", "typescript" -> "javascript"
        "py" -> "python"
        "html", "xml", "svg" -> "markup"
        "c++" -> "cpp"
        "c#", "cs" -> "csharp"
        "yml" -> "yaml"
        "md" -> "markdown"
        "gradle" -> "groovy"
        else -> name
    }

@Composable
fun AiMarkdownContent(
    content: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val markwon = remember(context) {
        Markwon.builder(context)
            .usePlugin(
                SyntaxHighlightPlugin.create(
                    PalPrismProvider.create(),
                    Prism4jThemeDarkula.create()
                )
            )
            .usePlugin(TablePlugin.create { })
            .usePlugin(LinkifyPlugin.create())
            .usePlugin(MarkwonInlineParserPlugin.create())
            .usePlugin(
                JLatexMathPlugin.create(
                    48f,
                    JLatexMathPlugin.BuilderConfigure { builder ->
                        builder.inlinesEnabled(true)
                    }
                )
            )
            .build()
    }

    val parts = remember(content) { splitMarkdown(content) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        parts.forEach { part ->
            if (part.code) {
                AiCodeBlock(
                    code = part.content,
                    language = part.language
                )
            } else if (part.content.isNotBlank()) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        TextView(ctx).apply {
                            textSize = 15f
                            setTextColor(android.graphics.Color.WHITE)
                            setLinkTextColor(android.graphics.Color.rgb(8, 123, 255))
                            setLineSpacing(3f, 1.08f)
                            setPadding(0, 0, 0, 0)
                        }
                    },
                    update = { textView ->
                        markwon.setMarkdown(textView, normalizeMathDelimiters(part.content))
                    }
                )
            }
        }
    }
}

@Composable
private fun AiCodeBlock(
    code: String,
    language: String
) {
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    val highlighter = remember {
        Prism4jSyntaxHighlight.create(
            PalPrismProvider.create(),
            Prism4jThemeDarkula.create()
        )
    }
    val highlighted = remember(code, language) {
        highlighter.highlight(prismLanguage(language), code)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(CodeBackground)
            .border(1.dp, CodeBorder, RoundedCornerShape(15.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF172235))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                language.uppercase(),
                color = CodeBlue,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = {
                    val clipboard = context.getSystemService(
                        Context.CLIPBOARD_SERVICE
                    ) as ClipboardManager

                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Pal AI code", code)
                    )

                    copied = true
                    Toast.makeText(
                        context,
                        tr(R.string.code_copied),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    if (copied) tr(R.string.copied) else tr(R.string.copy),
                    color = if (copied) CodeGreen else Color.White,
                    fontSize = 13.sp
                )
            }
        }

        HorizontalDivider(color = CodeBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(15.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    TextView(ctx).apply {
                        typeface = Typeface.MONOSPACE
                        textSize = 13.5f
                        setTextColor(android.graphics.Color.rgb(229, 231, 235))
                        setLineSpacing(5f, 1.08f)
                    }
                },
                update = { textView ->
                    textView.text = highlighted
                }
            )
        }
    }
}
