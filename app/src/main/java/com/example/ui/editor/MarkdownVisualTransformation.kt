package com.example.ui.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color

class MarkdownVisualTransformation(
    private val primaryColor: Color,
    private val secondaryColor: Color,
    private val isDark: Boolean
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val annotatedString = highlightMarkdown(text.text, primaryColor, secondaryColor, isDark)
        return TransformedText(annotatedString, OffsetMapping.Identity)
    }

    private fun highlightMarkdown(
        text: String,
        primary: Color,
        secondary: Color,
        isDark: Boolean
    ): AnnotatedString {
        val builder = AnnotatedString.Builder(text)
        val lines = text.split("\n")
        var currentOffset = 0

        val accentColor = primary
        val syntaxColor = if (isDark) Color(0x99A0AAB0) else Color(0x99505F69)
        val headerColor = if (isDark) Color(0xFF81D4FA) else Color(0xFF0288D1)
        val quoteColor = if (isDark) Color(0xFFA5D6A7) else Color(0xFF2E7D32)
        val codeColor = if (isDark) Color(0xFFFFCC80) else Color(0xFFE65100)
        val tagColor = if (isDark) Color(0xFFF48FB1) else Color(0xFFC2185B)

        for (line in lines) {
            val lineLength = line.length
            val lineEnd = currentOffset + lineLength

            // Headers
            if (line.startsWith("#")) {
                val headerLevel = line.takeWhile { it == '#' }.length
                if (headerLevel in 1..6 && lineLength > headerLevel && line[headerLevel] == ' ') {
                    // Highlight the '#' characters
                    builder.addStyle(
                        SpanStyle(color = syntaxColor, fontWeight = FontWeight.Normal),
                        currentOffset,
                        currentOffset + headerLevel
                    )
                    // Highlight header text
                    builder.addStyle(
                        SpanStyle(
                            color = headerColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = when (headerLevel) {
                                1 -> androidx.compose.ui.unit.TextUnit.Unspecified * 1.3f
                                2 -> androidx.compose.ui.unit.TextUnit.Unspecified * 1.2f
                                else -> androidx.compose.ui.unit.TextUnit.Unspecified * 1.1f
                            }
                        ),
                        currentOffset + headerLevel,
                        lineEnd
                    )
                }
            }

            // Blockquotes
            if (line.startsWith(">")) {
                builder.addStyle(
                    SpanStyle(color = syntaxColor, fontWeight = FontWeight.Bold),
                    currentOffset,
                    currentOffset + 1
                )
                builder.addStyle(
                    SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic),
                    currentOffset + 1,
                    lineEnd
                )
            }

            // Bullet Lists
            if (line.startsWith("- ") || line.startsWith("* ")) {
                builder.addStyle(
                    SpanStyle(color = accentColor, fontWeight = FontWeight.Bold),
                    currentOffset,
                    currentOffset + 2
                )
            } else {
                // Numbered Lists
                val listMatch = "^\\d+\\.\\s".toRegex().find(line)
                if (listMatch != null) {
                    builder.addStyle(
                        SpanStyle(color = accentColor, fontWeight = FontWeight.Bold),
                        currentOffset,
                        currentOffset + listMatch.value.length
                    )
                }
            }

            currentOffset += lineLength + 1 // +1 for the newline character
        }

        // Inline formatting across lines (Bold, Italic, Code, Strikethrough, Tags)
        // Bold: **text** or __text__
        val boldRegex = "(\\*\\*|__)(.*?)\\1".toRegex()
        boldRegex.findAll(text).forEach { matchResult ->
            val range = matchResult.groups[0]!!.range
            val syntaxRange1 = matchResult.groups[1]!!.range
            val contentRange = matchResult.groups[2]!!.range
            
            // Format syntax characters
            builder.addStyle(SpanStyle(color = syntaxColor), syntaxRange1.first, syntaxRange1.last + 1)
            builder.addStyle(SpanStyle(color = syntaxColor), range.last - 1, range.last + 1)
            // Format bold content
            builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), contentRange.first, contentRange.last + 1)
        }

        // Italic: *text* or _text_
        val italicRegex = "(?<!\\*)(\\*|_)(?!\\*)(.*?)\\1".toRegex()
        italicRegex.findAll(text).forEach { matchResult ->
            val range = matchResult.groups[0]!!.range
            val syntaxRange1 = matchResult.groups[1]!!.range
            
            // Format syntax characters
            builder.addStyle(SpanStyle(color = syntaxColor), syntaxRange1.first, syntaxRange1.last + 1)
            builder.addStyle(SpanStyle(color = syntaxColor), range.last, range.last + 1)
            // Format italic content
            builder.addStyle(SpanStyle(fontStyle = FontStyle.Italic), range.first + 1, range.last)
        }

        // Inline Code: `code`
        val codeRegex = "(`)(.*?)\\1".toRegex()
        codeRegex.findAll(text).forEach { matchResult ->
            val range = matchResult.groups[0]!!.range
            val syntaxRange1 = matchResult.groups[1]!!.range
            val contentRange = matchResult.groups[2]!!.range

            // Format syntax characters
            builder.addStyle(SpanStyle(color = syntaxColor), syntaxRange1.first, syntaxRange1.last + 1)
            builder.addStyle(SpanStyle(color = syntaxColor), range.last, range.last + 1)
            // Format code content
            builder.addStyle(
                SpanStyle(color = codeColor, fontFamily = FontFamily.Monospace),
                contentRange.first,
                contentRange.last + 1
            )
        }

        // Strikethrough: ~~strikethrough~~
        val strikeRegex = "(~~)(.*?)\\1".toRegex()
        strikeRegex.findAll(text).forEach { matchResult ->
            val range = matchResult.groups[0]!!.range
            val contentRange = matchResult.groups[2]!!.range

            // Format syntax characters
            builder.addStyle(SpanStyle(color = syntaxColor), range.first, range.first + 2)
            builder.addStyle(SpanStyle(color = syntaxColor), range.last - 1, range.last + 1)
            // Format content
            builder.addStyle(
                SpanStyle(textDecoration = TextDecoration.LineThrough),
                contentRange.first,
                contentRange.last + 1
            )
        }

        // Tag references inside markdown: #Tag
        val hashTagRegex = "(?<!\\w)#([\\w\\u4e00-\\u9fa5]+)".toRegex()
        hashTagRegex.findAll(text).forEach { matchResult ->
            val range = matchResult.groups[0]!!.range
            // Exclude markdown headings by checking if this hash is followed by a space
            val isHeading = range.first == 0 || (range.first > 0 && text[range.first - 1] == '\n') && range.last < text.length - 1 && text[range.last + 1] == ' '
            if (!isHeading) {
                builder.addStyle(
                    SpanStyle(color = tagColor, fontWeight = FontWeight.Bold),
                    range.first,
                    range.last + 1
                )
            }
        }

        return builder.toAnnotatedString()
    }
}
