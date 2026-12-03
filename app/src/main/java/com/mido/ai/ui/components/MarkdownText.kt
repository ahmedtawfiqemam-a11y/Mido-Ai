package com.mido.ai.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.util.AttachmentHelper
import kotlinx.coroutines.delay

private sealed class MdBlock {
    data class HeadingBlock(val level: Int, val text: String) : MdBlock()
    data class ParagraphBlock(val text: String) : MdBlock()
    data class ListItemBlock(val indentLevel: Int, val marker: String, val text: String) : MdBlock()
    data class QuoteBlock(val lines: List<String>) : MdBlock()
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MdBlock()
    data class CodeBlock(val language: String, val code: String) : MdBlock()
    data object DividerBlock : MdBlock()
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MidoColors.TextPrimary,
    onRunCode: ((language: String, code: String, title: String) -> Unit)? = null
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val strings = LocalAppStrings.current

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.HeadingBlock -> {
                        HeadingSection(level = block.level, text = block.text, textColor = textColor)
                    }

                    is MdBlock.ParagraphBlock -> {
                        val accent = MidoColors.PurpleAccent
                        val isDark = MidoColors.IsDarkTheme
                        val annotated = remember(block.text, textColor, accent, isDark) {
                            renderInlineText(block.text, textColor, accent, isDark)
                        }
                        Text(
                            text = annotated,
                            style = LocalTextStyle.current.copy(
                                color = textColor,
                                fontSize = 14.sp,
                                lineHeight = 21.5.sp,
                                textDirection = TextDirection.Content
                            )
                        )
                    }

                    is MdBlock.ListItemBlock -> {
                        val startIndent = (block.indentLevel * 12).dp
                        val accent = MidoColors.PurpleAccent
                        val isDark = MidoColors.IsDarkTheme
                        val annotated = remember(block.text, textColor, accent, isDark) {
                            renderInlineText(block.text, textColor, accent, isDark)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startIndent, top = 1.dp, bottom = 1.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = block.marker,
                                color = MidoColors.PurpleAccent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 1.dp, end = 7.dp)
                            )
                            Text(
                                text = annotated,
                                style = LocalTextStyle.current.copy(
                                    color = textColor,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    textDirection = TextDirection.Content
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.QuoteBlock -> {
                        val accent = MidoColors.PurpleAccent
                        val isDark = MidoColors.IsDarkTheme
                        val combined = remember(block.lines) { block.lines.joinToString("\n") }
                        val annotated = remember(combined, accent, isDark) {
                            renderInlineText(combined, MidoColors.TextSecondary, accent, isDark)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    tintColor = MidoColors.SurfaceCard,
                                    baseAlpha = 0.85f
                                )
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(MidoColors.PurpleAccent)
                            )
                            Text(
                                text = annotated,
                                style = LocalTextStyle.current.copy(
                                    color = MidoColors.TextSecondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    fontStyle = FontStyle.Italic,
                                    textDirection = TextDirection.Content
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    is MdBlock.TableBlock -> {
                        MarkdownTableCard(headers = block.headers, rows = block.rows, textColor = textColor)
                    }

                    is MdBlock.DividerBlock -> {
                        HorizontalDivider(
                            color = MidoColors.DividerSubtle,
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    is MdBlock.CodeBlock -> {
                        val meta = remember(block.language, block.code) {
                            parseArtifactMeta(block.language, block.code)
                        }
                        if (meta.renderAsArtifactCard && onRunCode != null) {
                            ArtifactFileCard(
                                meta = meta,
                                code = block.code,
                                onOpenViewer = { onRunCode(meta.language, block.code, meta.title) }
                            )
                        } else {
                            CodeCard(
                                language = meta.language,
                                code = block.code,
                                title = meta.title,
                                genericCodeLabel = strings.codeGenericLabel,
                                copyLabel = strings.copy,
                                copiedLabel = strings.copied,
                                runLabel = strings.runProject,
                                onRunCode = onRunCode
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeadingSection(level: Int, text: String, textColor: Color) {
    val (fontSize, topPad) = when (level) {
        1 -> 16.5.sp to 4.dp
        2 -> 15.5.sp to 3.dp
        3 -> 14.5.sp to 2.dp
        else -> 14.sp to 1.dp
    }
    val accent = MidoColors.PurpleAccent
    val isDark = MidoColors.IsDarkTheme
    val annotated = remember(text, textColor, accent, isDark) {
        renderInlineText(text, textColor, accent, isDark)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPad)
    ) {
        Text(
            text = annotated,
            style = LocalTextStyle.current.copy(
                color = textColor,
                fontSize = fontSize,
                lineHeight = fontSize * 1.35f,
                fontWeight = FontWeight.Bold,
                textDirection = TextDirection.Content
            )
        )
        if (level <= 2) {
            Spacer(modifier = Modifier.height(3.dp))
            HorizontalDivider(color = Color(0xFF282832), thickness = 0.8.dp)
        }
    }
}

@Composable
private fun MarkdownTableCard(
    headers: List<String>,
    rows: List<List<String>>,
    textColor: Color
) {
    val colCount = headers.size.coerceAtLeast(1)
    val colWidths = remember(headers, rows) {
        List(colCount) { colIdx ->
            val headerLen = headers.getOrElse(colIdx) { "" }.length
            val maxRowLen = rows.maxOfOrNull { it.getOrElse(colIdx) { "" }.length } ?: 0
            val charEstimate = maxOf(headerLen, maxRowLen).coerceIn(8, 30)
            (charEstimate * 8 + 26).coerceIn(104, 248).dp
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(16.dp),
                tintColor = MidoColors.SurfaceCard,
                baseAlpha = 0.88f
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            // Table Header Row
            Row(
                modifier = Modifier
                    .background(MidoColors.PurpleAccent.copy(alpha = 0.14f))
                    .height(IntrinsicSize.Min)
            ) {
                headers.forEachIndexed { cIdx, cellText ->
                    TableCell(
                        text = cellText,
                        width = colWidths[cIdx],
                        textColor = MidoColors.TextPrimary,
                        isHeader = true,
                        showTrailingDivider = cIdx < colCount - 1
                    )
                }
            }

            HorizontalDivider(color = MidoColors.DividerSubtle, thickness = 1.dp)

            // Data Rows
            rows.forEachIndexed { rIdx, rowCells ->
                val rowTint = if (rIdx % 2 == 1) {
                    (if (MidoColors.IsDarkTheme) Color(0xFF1A1A22) else Color(0xFFF1F1F7)).copy(alpha = 0.72f)
                } else {
                    Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .background(rowTint)
                        .height(IntrinsicSize.Min)
                ) {
                    for (cIdx in 0 until colCount) {
                        val cellText = rowCells.getOrElse(cIdx) { "" }
                        TableCell(
                            text = cellText,
                            width = colWidths[cIdx],
                            textColor = textColor,
                            isHeader = false,
                            showTrailingDivider = cIdx < colCount - 1
                        )
                    }
                }
                if (rIdx < rows.lastIndex) {
                    HorizontalDivider(color = MidoColors.DividerSubtle.copy(alpha = 0.7f), thickness = 0.75.dp)
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    width: Dp,
    textColor: Color,
    isHeader: Boolean,
    showTrailingDivider: Boolean
) {
    val accent = MidoColors.PurpleAccent
    val isDark = MidoColors.IsDarkTheme
    val annotated = remember(text, textColor, accent, isDark) {
        renderInlineText(text, textColor, accent, isDark)
    }
    Row(
        modifier = Modifier
            .width(width)
            .fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = annotated,
            style = LocalTextStyle.current.copy(
                color = textColor,
                fontSize = if (isHeader) 12.5.sp else 12.sp,
                lineHeight = 17.5.sp,
                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                textDirection = TextDirection.Content
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 7.dp)
        )
        if (showTrailingDivider) {
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .fillMaxHeight()
                    .background(MidoColors.DividerSubtle)
            )
        }
    }
}

private data class ArtifactMeta(
    val language: String,
    val title: String,
    val extBadge: String,
    val isDocument: Boolean,
    val isMiscData: Boolean,
    val lineCount: Int,
    val renderAsArtifactCard: Boolean
)

private fun parseArtifactMeta(rawFenceHeader: String, code: String): ArtifactMeta {
    val trimmedHeader = rawFenceHeader.trim()
    val explicitFile = Regex("""(?:title=|file=)?["']?([A-Za-z0-9._-]+\.[A-Za-z0-9]{1,6})["']?""")
        .find(trimmedHeader)?.groupValues?.getOrNull(1)
    val baseLang = trimmedHeader.substringBefore(':').substringBefore(' ').trim().lowercase()
    val inferredExt = explicitFile?.substringAfterLast('.', "")?.lowercase().orEmpty()
    val effectiveLang = when {
        baseLang.isNotBlank() -> baseLang
        inferredExt.isNotBlank() -> inferredExt
        else -> "txt"
    }
    val lines = code.lines()
    val lineCount = lines.size
    val firstCommentName = lines.take(2).firstNotNullOfOrNull { line ->
        Regex("""^\s*(?:#|//|<!--)\s*([A-Za-z0-9._-]+\.[A-Za-z0-9]{1,6})""").find(line)?.groupValues?.getOrNull(1)
    }
    val chosenFile = explicitFile ?: firstCommentName
    val displayTitle = if (chosenFile != null) {
        chosenFile.substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .replaceFirstChar { it.uppercaseChar() }
    } else {
        when (effectiveLang) {
            "python", "py" -> "Python Script"
            "html", "htm" -> "Web App"
            "svg" -> "Vector Graphic"
            "javascript", "js" -> "JavaScript"
            "typescript", "ts" -> "TypeScript"
            "css" -> "Stylesheet"
            "kotlin", "kt" -> "Kotlin Code"
            "java" -> "Java Class"
            "json" -> "JSON Data"
            "txt", "text" -> "Document"
            "markdown", "md" -> "Markdown Note"
            "csv" -> "CSV Table"
            else -> effectiveLang.uppercase().ifBlank { "File" }
        }
    }
    val extBadge = when (effectiveLang) {
        "python" -> "PY"
        "kotlin" -> "KT"
        "javascript" -> "JS"
        "typescript" -> "TS"
        "markdown" -> "MD"
        else -> effectiveLang.uppercase().ifBlank { "TXT" }
    }
    val isDoc = effectiveLang in setOf("txt", "text", "md", "markdown", "csv", "log")
    val isMisc = effectiveLang in setOf("json", "yaml", "yml", "xml", "toml", "ini", "env")
    val isWeb = isRunnableWebLanguage(effectiveLang)
    val asCard = chosenFile != null || isWeb || lineCount >= 6

    return ArtifactMeta(
        language = effectiveLang,
        title = displayTitle,
        extBadge = extBadge,
        isDocument = isDoc,
        isMiscData = isMisc,
        lineCount = lineCount,
        renderAsArtifactCard = asCard
    )
}

@Composable
private fun ArtifactFileCard(
    meta: ArtifactMeta,
    code: String,
    onOpenViewer: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = MidoColors.IsDarkTheme

    val (badgeBg, iconTint) = when {
        meta.isDocument -> (if (isDark) Color(0xFF0A2A4F) else Color(0xFFE7F1FD)) to Color(0xFF38BDF8)
        meta.isMiscData -> (if (isDark) Color(0xFF23232B) else Color(0xFFEAEAF2)) to MidoColors.TextSecondary
        else -> (if (isDark) Color(0xFF3C2008) else Color(0xFFFEF1E4)) to Color(0xFFF59E0B)
    }

    val categoryLabel = when {
        meta.isDocument -> strings.artifactDocType
        meta.isMiscData -> strings.artifactFileType
        else -> strings.artifactCodeType
    }

    val exportFileName = remember(meta.title, meta.language) {
        suggestArtifactFileName(meta.title, meta.language)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MidoColors.SurfaceCard)
            .border(1.dp, MidoColors.BorderSubtle, RoundedCornerShape(16.dp))
            .liquidGlassClickable(RoundedCornerShape(16.dp), onClick = onOpenViewer)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    meta.isDocument -> Icons.Outlined.Description
                    meta.isMiscData -> Icons.Rounded.InsertDriveFile
                    else -> Icons.Rounded.Code
                },
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = meta.title,
                color = MidoColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$categoryLabel · ${meta.extBadge} · ${strings.artifactLinesCount(meta.lineCount)}",
                color = MidoColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .liquidGlassClickable(RoundedCornerShape(10.dp)) {
                    val intent = AttachmentHelper.createArtifactShareIntent(context, exportFileName, code)
                    if (intent != null) {
                        context.startActivity(Intent.createChooser(intent, strings.artifactSaveAction))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            MidoShareUpIcon(
                tint = MidoColors.TextSecondary,
                iconSize = 19.dp
            )
        }
    }
}

@Composable
private fun CodeCard(
    language: String,
    code: String,
    title: String = "",
    genericCodeLabel: String,
    copyLabel: String,
    copiedLabel: String,
    runLabel: String,
    onRunCode: ((language: String, code: String, title: String) -> Unit)?
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val runnable = onRunCode != null && isRunnableWebLanguage(language)
    val highlighted = remember(code, language) { highlightCodeSyntax(code) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tintColor = MidoColors.CodeBlockBg,
                    baseAlpha = 0.92f
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF181820).copy(alpha = 0.9f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = language.ifBlank { genericCodeLabel },
                    color = MidoColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (runnable && onRunCode != null) {
                        Row(
                            modifier = Modifier
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(9.dp),
                                    tintColor = MidoColors.PurpleAccent.copy(alpha = 0.25f),
                                    selected = true
                                )
                                .liquidGlassClickable(RoundedCornerShape(9.dp)) {
                                    onRunCode(language, code, title)
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = runLabel,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = runLabel,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .liquidGlassClickable(RoundedCornerShape(9.dp)) {
                                clipboard.setText(AnnotatedString(code))
                                copied = true
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = copyLabel,
                            tint = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = if (copied) copiedLabel else copyLabel,
                            color = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            Text(
                text = highlighted,
                color = Color(0xFFE5E7EB),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            )
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val lines = input.lines()
    val blocks = mutableListOf<MdBlock>()
    val paraBuf = StringBuilder()
    val codeBuf = StringBuilder()
    val quoteBuf = mutableListOf<String>()
    var inCode = false
    var codeLang = ""

    fun flushPara() {
        if (paraBuf.isNotBlank()) {
            blocks.add(MdBlock.ParagraphBlock(paraBuf.toString().trimEnd()))
            paraBuf.clear()
        }
    }

    fun flushQuote() {
        if (quoteBuf.isNotEmpty()) {
            blocks.add(MdBlock.QuoteBlock(quoteBuf.toList()))
            quoteBuf.clear()
        }
    }

    var idx = 0
    while (idx < lines.size) {
        val rawLine = lines[idx]
        val trimmed = rawLine.trimStart()

        if (trimmed.startsWith("```")) {
            flushPara()
            flushQuote()
            if (!inCode) {
                codeLang = trimmed.removePrefix("```").trim()
                inCode = true
            } else {
                blocks.add(MdBlock.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
                codeBuf.clear()
                codeLang = ""
                inCode = false
            }
            idx++
            continue
        }

        if (inCode) {
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(rawLine)
            idx++
            continue
        }

        // Blank line flushes paragraphs and quotes
        if (trimmed.isBlank()) {
            flushPara()
            flushQuote()
            idx++
            continue
        }

        // Markdown Table Detection: current line has '|' and next line is separator '| --- | --- |'
        if (idx + 1 < lines.size && looksLikeTableRow(trimmed) && looksLikeTableSeparator(lines[idx + 1])) {
            flushPara()
            flushQuote()
            val headers = splitTableCells(trimmed)
            val dataRows = mutableListOf<List<String>>()
            idx += 2
            while (idx < lines.size) {
                val candidate = lines[idx].trim()
                if (candidate.isBlank() || !looksLikeTableRow(candidate)) break
                dataRows.add(splitTableCells(candidate))
                idx++
            }
            if (headers.isNotEmpty()) {
                blocks.add(MdBlock.TableBlock(headers = headers, rows = dataRows))
            }
            continue
        }

        // Horizontal divider
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushPara()
            flushQuote()
            blocks.add(MdBlock.DividerBlock)
            idx++
            continue
        }

        // Headings H1..H4
        val headingLevel = when {
            trimmed.startsWith("#### ") -> 4
            trimmed.startsWith("### ") -> 3
            trimmed.startsWith("## ") -> 2
            trimmed.startsWith("# ") -> 1
            else -> 0
        }
        if (headingLevel > 0) {
            flushPara()
            flushQuote()
            blocks.add(MdBlock.HeadingBlock(headingLevel, trimmed.drop(headingLevel + 1).trim()))
            idx++
            continue
        }

        // Blockquotes
        if (trimmed.startsWith(">")) {
            flushPara()
            quoteBuf.add(trimmed.removePrefix(">").trimStart())
            idx++
            continue
        }
        flushQuote()

        // Bullet or Ordered List
        val leadingSpaces = rawLine.length - trimmed.length
        val indentLevel = (leadingSpaces / 2).coerceIn(0, 3)
        val orderedMatch = ORDERED_LIST_REGEX.find(trimmed)
        when {
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> {
                flushPara()
                blocks.add(
                    MdBlock.ListItemBlock(
                        indentLevel = indentLevel,
                        marker = if (indentLevel > 0) "◦" else "•",
                        text = trimmed.drop(2).trimStart()
                    )
                )
                idx++
                continue
            }

            orderedMatch != null -> {
                flushPara()
                val numMarker = "${orderedMatch.groupValues[1]}."
                val body = orderedMatch.groupValues[2].trimStart()
                blocks.add(
                    MdBlock.ListItemBlock(
                        indentLevel = indentLevel,
                        marker = numMarker,
                        text = body
                    )
                )
                idx++
                continue
            }
        }

        // Regular prose line
        if (paraBuf.isNotEmpty()) paraBuf.append('\n')
        paraBuf.append(rawLine)
        idx++
    }

    if (inCode && codeBuf.isNotEmpty()) {
        blocks.add(MdBlock.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
    }
    flushPara()
    flushQuote()

    if (blocks.isEmpty() && input.isNotEmpty()) {
        blocks.add(MdBlock.ParagraphBlock(input))
    }
    return blocks
}

private fun looksLikeTableRow(line: String): Boolean {
    val t = line.trim()
    return t.contains('|') && t.count { it == '|' } >= 2
}

private fun looksLikeTableSeparator(line: String): Boolean {
    val t = line.trim()
    if (!t.contains('|') || !t.contains('-')) return false
    val stripped = t.replace("|", "").replace("-", "").replace(":", "").replace(" ", "")
    return stripped.isEmpty()
}

private fun splitTableCells(line: String): List<String> {
    var t = line.trim()
    if (t.startsWith("|")) t = t.drop(1)
    if (t.endsWith("|")) t = t.dropLast(1)
    return t.split('|').map { it.trim() }
}

private fun renderInlineText(
    text: String,
    baseColor: Color,
    accentColor: Color = MidoColors.PurpleAccent,
    isDarkTheme: Boolean = MidoColors.IsDarkTheme
): AnnotatedString {
    return buildAnnotatedString {
        appendInlineFormatting(text, baseColor, accentColor, isDarkTheme)
    }
}

private fun AnnotatedString.Builder.appendInlineFormatting(
    line: String,
    baseColor: Color,
    accentColor: Color,
    isDarkTheme: Boolean
) {
    var i = 0
    while (i < line.length) {
        when {
            // [Title](https://...) Markdown clickable links
            line[i] == '[' -> {
                val closeBracket = line.indexOf(']', i + 1)
                if (closeBracket != -1 && closeBracket + 1 < line.length && line[closeBracket + 1] == '(') {
                    val closeParen = line.indexOf(')', closeBracket + 2)
                    if (closeParen != -1) {
                        val label = line.substring(i + 1, closeBracket)
                        val url = line.substring(closeBracket + 2, closeParen).trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            withLink(
                                LinkAnnotation.Url(
                                    url = url,
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = accentColor,
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                )
                            ) {
                                append(label)
                            }
                            i = closeParen + 1
                            continue
                        }
                    }
                }
                append('[')
                i++
            }

            line.startsWith("***", i) -> {
                val end = line.indexOf("***", i + 3)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = baseColor))
                    appendInlineFormatting(line.substring(i + 3, end), baseColor, accentColor, isDarkTheme)
                    pop()
                    i = end + 3
                } else {
                    append("***")
                    i += 3
                }
            }

            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
                    appendInlineFormatting(line.substring(i + 2, end), baseColor, accentColor, isDarkTheme)
                    pop()
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }

            line.startsWith("~~", i) -> {
                val end = line.indexOf("~~", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = MidoColors.TextSecondary))
                    appendInlineFormatting(line.substring(i + 2, end), MidoColors.TextSecondary, accentColor, isDarkTheme)
                    pop()
                    i = end + 2
                } else {
                    append("~~")
                    i += 2
                }
            }

            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = if (isDarkTheme) Color(0xFF282834) else Color(0xFFE9E9F2),
                            color = if (isDarkTheme) Color(0xFFE9D5FF) else Color(0xFF3F2B7A),
                            fontSize = 13.sp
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
                if (end != -1 && end > i + 1 && !line.startsWith("**", end)) {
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

fun highlightCodeSyntax(code: String): AnnotatedString {
    val keywordColor = Color(0xFFC084FC)
    val stringColor = Color(0xFF6EE7B7)
    val commentColor = Color(0xFF71717A)
    val numberColor = Color(0xFFFCD34D)
    val typeColor = Color(0xFF7DD3FC)

    return buildAnnotatedString {
        append(code)

        // Numbers
        NUMBER_REGEX.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
        }
        // Types (Capitalized identifiers)
        TYPE_REGEX.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = typeColor), m.range.first, m.range.last + 1)
        }
        // Keywords
        KEYWORD_REGEX.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
        }
        // Strings ("..." and '...')
        STRING_REGEX.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
        }
        // Comments (//..., #..., /*...*/)
        COMMENT_REGEX.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
        }
    }
}

private val ORDERED_LIST_REGEX = Regex("""^(\d{1,3})\.\s+(.+)$""")
private val NUMBER_REGEX = Regex("""\b\d+(\.\d+)?\b""")
private val TYPE_REGEX = Regex("""\b[A-Z][A-Za-z0-9_]*\b""")
private val KEYWORD_REGEX = Regex(
    """\b(fun|val|var|def|class|struct|object|interface|return|if|else|elif|for|while|when|switch|case|import|from|export|const|let|async|await|try|catch|finally|public|private|internal|true|false|null|None|self|this|override|data|sealed|suspend|function|package|doctype|html|head|body|script|style|div)\b"""
)
private val STRING_REGEX = Regex("""("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')""")
private val COMMENT_REGEX = Regex("""(//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*)""")
