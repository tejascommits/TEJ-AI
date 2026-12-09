package com.example.tejai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tejai.ui.theme.TejColors

/** A very small markdown subset: headings, bullets, **bold**, `inline code` and ``` fenced code. */
sealed interface MdBlock {
    data class Body(val content: AnnotatedString) : MdBlock
    data class Code(val code: String) : MdBlock
}

fun parseMarkdown(text: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val textLines = mutableListOf<String>()
    val codeLines = mutableListOf<String>()
    var inCode = false

    fun flushText() {
        val joined = textLines.joinToString("\n").trim('\n')
        if (joined.isNotBlank()) blocks += MdBlock.Body(buildBody(textLines))
        textLines.clear()
    }

    for (line in text.lines()) {
        if (line.trimStart().startsWith("```")) {
            if (inCode) {
                blocks += MdBlock.Code(codeLines.joinToString("\n"))
                codeLines.clear()
                inCode = false
            } else {
                flushText()
                inCode = true
            }
        } else if (inCode) {
            codeLines += line
        } else {
            textLines += line
        }
    }
    if (inCode) blocks += MdBlock.Code(codeLines.joinToString("\n")) else flushText()
    return blocks
}

private fun buildBody(lines: List<String>): AnnotatedString = buildAnnotatedString {
    val trimmedLines = lines.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
    trimmedLines.forEachIndexed { index, line ->
        if (index > 0) append("\n")
        val trimmed = line.trimStart()
        val indent = line.length - trimmed.length
        when {
            trimmed.startsWith("### ") -> heading(trimmed.removePrefix("### "), 16.sp)
            trimmed.startsWith("## ") -> heading(trimmed.removePrefix("## "), 17.sp)
            trimmed.startsWith("# ") -> heading(trimmed.removePrefix("# "), 18.sp)
            trimmed.startsWith("* ") || trimmed.startsWith("- ") -> {
                append(if (indent >= 2) "      ◦  " else "  •  ")
                appendInline(trimmed.drop(2))
            }
            else -> appendInline(line)
        }
    }
}

private fun AnnotatedString.Builder.heading(text: String, size: androidx.compose.ui.unit.TextUnit) {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = size)) {
        appendInline(text)
    }
}

private fun AnnotatedString.Builder.appendInline(text: String) {
    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2) {
                val inner = text.substring(i + 2, end)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { appendInline(inner) }
                i = end + 2
                continue
            } else if (end == -1 && i + 2 < text.length) {
                // not closed yet (text is still being revealed): bold until the end of the line
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { appendInline(text.substring(i + 2)) }
                break
            }
        } else if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            val codeStyle = SpanStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = TejColors.CodeText,
                background = TejColors.InlineCodeBg
            )
            if (end > i + 1) {
                withStyle(codeStyle) { append(text.substring(i + 1, end)) }
                i = end + 1
                continue
            } else if (end == -1 && i + 1 < text.length) {
                withStyle(codeStyle) { append(text.substring(i + 1)) }
                break
            }
        }
        append(text[i])
        i++
    }
}

@Composable
fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val blocks = remember(text) { parseMarkdown(text) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Body -> Text(
                    text = block.content,
                    color = TejColors.TextPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                is MdBlock.Code -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TejColors.CodeBg)
                        .padding(12.dp)
                ) {
                    // Long lines wrap inside the box so code never runs past its edge.
                    Text(
                        text = block.code,
                        color = TejColors.CodeText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}
