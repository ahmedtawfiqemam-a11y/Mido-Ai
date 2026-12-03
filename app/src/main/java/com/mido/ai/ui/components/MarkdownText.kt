package com.mido.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.ui.theme.MidoColors
import kotlinx.coroutines.delay

private sealed class MdBlock {
    data class TextBlock(val text: String) : MdBlock()
    data class CodeBlock(val language: String, val code: String) : MdBlock()
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MidoColors.TextPrimary
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.TextBlock -> {
                        val annotated = remember(block.text, textColor) {
                            renderInlineAndLines(block.text, textColor)
                        }
                        Text(
                            text = annotated,
                            color = textColor,
                            fontSize = 15.5.sp,
                            lineHeight = 24.sp
                        )
                    }

                    is MdBlock.CodeBlock -> {
                        CodeCard(language = block.language, code = block.code)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeCard(language: String, code: String) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MidoColors.CodeBlockBg,
            border = BorderStroke(1.dp, MidoColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF19191D))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = language.ifBlank { "code" },
                        color = MidoColors.TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(code))
                                copied = true
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ الكود",
                            tint = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (copied) "تم النسخ" else "نسخ",
                            color = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = code,
                    color = Color(0xFFE5E7EB),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val lines = input.lines()
    val blocks = mutableListOf<MdBlock>()
    val textBuf = StringBuilder()
    val codeBuf = StringBuilder()
    var inCode = false
    var codeLang = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                if (textBuf.isNotBlank()) {
                    blocks.add(MdBlock.TextBlock(textBuf.toString().trimEnd()))
                    textBuf.clear()
                }
                codeLang = trimmed.removePrefix("```").trim()
                inCode = true
            } else {
                blocks.add(MdBlock.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
                codeBuf.clear()
                codeLang = ""
                inCode = false
            }
        } else {
            if (inCode) {
                if (codeBuf.isNotEmpty()) codeBuf.append('\n')
                codeBuf.append(line)
            } else {
                if (textBuf.isNotEmpty()) textBuf.append('\n')
                textBuf.append(line)
            }
        }
    }

    if (inCode && codeBuf.isNotEmpty()) {
        blocks.add(MdBlock.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
    }
    if (textBuf.isNotBlank()) {
        blocks.add(MdBlock.TextBlock(textBuf.toString().trimEnd()))
    }
    if (blocks.isEmpty() && input.isNotEmpty()) {
        blocks.add(MdBlock.TextBlock(input))
    }
    return blocks
}

private fun renderInlineAndLines(text: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("### ") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 16.5.sp, color = baseColor))
                    appendInlineFormatting(trimmed.removePrefix("### "), baseColor)
                    pop()
                }

                trimmed.startsWith("## ") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = baseColor))
                    appendInlineFormatting(trimmed.removePrefix("## "), baseColor)
                    pop()
                }

                trimmed.startsWith("# ") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 19.5.sp, color = baseColor))
                    appendInlineFormatting(trimmed.removePrefix("# "), baseColor)
                    pop()
                }

                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    append("• ")
                    appendInlineFormatting(trimmed.drop(2), baseColor)
                }

                trimmed.startsWith("> ") -> {
                    pushStyle(SpanStyle(color = MidoColors.TextSecondary, fontStyle = FontStyle.Italic))
                    append("┃ ")
                    appendInlineFormatting(trimmed.removePrefix("> "), MidoColors.TextSecondary)
                    pop()
                }

                else -> appendInlineFormatting(rawLine, baseColor)
            }
            if (idx < lines.lastIndex) append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendInlineFormatting(line: String, baseColor: Color) {
    var i = 0
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
                    append(line.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }

            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color(0xFF28282E),
                            color = Color(0xFFE9D5FF),
                            fontSize = 13.5.sp
                        )
                    )
                    append(" ${line.substring(i + 1, end)} ")
                    pop()
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }

            line[i] == '*' -> {
                val end = line.indexOf('*', i + 1)
                if (end != -1 && end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
                    append(line.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }

            else -> {
                append(line[i])
                i++
            }
        }
    }
}
