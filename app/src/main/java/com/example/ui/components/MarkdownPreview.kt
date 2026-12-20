package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AttachmentStore
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalTeduhColors
import com.example.util.MarkdownUtils
import com.example.util.MdBlock

@Composable
fun MarkdownPreview(
    source: String,
    readOnly: Boolean,
    onToggleTask: (lineIndex: Int, checked: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    val fontFamily = teduh.noteFontFamily
    val baseSize = teduh.noteFontSizeSp
    val blocks = remember(source) { MarkdownUtils.parseBlocks(source) }
    val uriHandler = LocalUriHandler.current
    val inlineCache = remember(blocks, palette.accent, palette.surface2, uriHandler) {
        blocks.map { block ->
            val raw = when (block) {
                is MdBlock.Heading -> block.text
                is MdBlock.Paragraph -> block.text
                is MdBlock.Quote -> block.text
                is MdBlock.BulletItem -> block.text
                is MdBlock.NumberedItem -> block.text
                is MdBlock.TaskItem -> block.text
                is MdBlock.CodeBlock, MdBlock.Rule, is MdBlock.Image, MdBlock.BlankLine -> null
            }
            raw?.let {
                buildInlineMarkdown(it, palette.accent, palette.surface2) { url ->
                    runCatching { uriHandler.openUri(url) }
                }
            }
        }
    }

    val density = LocalDensity.current
    val ruledLineColor = palette.hairline.copy(alpha = if (teduh.isDark) 0.34f else 0.56f)
    val baseLineHeightSp = baseSize * 1.85f
    val baseLineHeightPx = with(density) { baseLineHeightSp.sp.toPx() }
    val baseOffsetPx = with(density) { (baseSize.sp.toPx() * 0.28f) }
    val strokeWidthPx = with(density) { 1.dp.toPx() }
    val blankLineHeightDp = with(density) { baseLineHeightPx.toDp() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (blocks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp)
                    .drawBehind {
                        var y = baseLineHeightPx * 0.72f + baseOffsetPx
                        while (y < size.height) {
                            drawLine(
                                color = ruledLineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = strokeWidthPx
                            )
                            y += baseLineHeightPx
                        }
                    }
            ) {
                Text(
                    text = "Catatan kosong.",
                    fontFamily = fontFamily,
                    fontSize = baseSize.sp,
                    lineHeight = (baseSize * 1.85f).sp,
                    fontStyle = FontStyle.Italic,
                    color = palette.ink2.copy(alpha = 0.82f)
                )
            }
            return@Column
        }
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MdBlock.Heading -> {
                    val mult = when (block.level) {
                        1 -> 1.62f
                        2 -> 1.35f
                        else -> 1.15f
                    }
                    val hSize = baseSize * mult
                    RuledPreviewText(
                        text = inlineCache[idx]!!,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSizeSp = hSize,
                        lineHeightSp = hSize * 1.28f,
                        color = palette.ink,
                        ruleColor = ruledLineColor,
                        strokeWidthPx = strokeWidthPx,
                        baselineOffsetPx = with(density) { (hSize.sp.toPx() * 0.24f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp)
                    )
                }

                is MdBlock.Paragraph -> {
                    RuledPreviewText(
                        text = inlineCache[idx]!!,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSizeSp = baseSize.toFloat(),
                        lineHeightSp = baseSize * 1.85f,
                        color = palette.ink,
                        ruleColor = ruledLineColor,
                        strokeWidthPx = strokeWidthPx,
                        baselineOffsetPx = baseOffsetPx,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is MdBlock.Quote -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .drawBehind {
                                drawLine(
                                    color = palette.accent,
                                    start = Offset(0f, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = 3.dp.toPx()
                                )
                            }
                            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        RuledPreviewText(
                            text = inlineCache[idx]!!,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSizeSp = baseSize.toFloat(),
                            lineHeightSp = baseSize * 1.75f,
                            color = palette.ink2,
                            ruleColor = ruledLineColor,
                            strokeWidthPx = strokeWidthPx,
                            baselineOffsetPx = baseOffsetPx,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is MdBlock.CodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = block.code,
                            fontFamily = JetBrainsMono,
                            fontSize = (baseSize * 0.85f).sp,
                            lineHeight = (baseSize * 1.35f).sp,
                            color = palette.ink
                        )
                    }
                }

                MdBlock.Rule -> {
                    HorizontalDivider(
                        color = palette.line,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp)
                    ) {
                        Text(
                            text = "•",
                            fontFamily = fontFamily,
                            fontSize = baseSize.sp,
                            lineHeight = (baseSize * 1.80f).sp,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        RuledPreviewText(
                            text = inlineCache[idx]!!,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSizeSp = baseSize.toFloat(),
                            lineHeightSp = baseSize * 1.80f,
                            color = palette.ink,
                            ruleColor = ruledLineColor,
                            strokeWidthPx = strokeWidthPx,
                            baselineOffsetPx = baseOffsetPx,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.NumberedItem -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp)
                    ) {
                        Text(
                            text = "${block.number}.",
                            fontFamily = fontFamily,
                            fontSize = baseSize.sp,
                            lineHeight = (baseSize * 1.80f).sp,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        RuledPreviewText(
                            text = inlineCache[idx]!!,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSizeSp = baseSize.toFloat(),
                            lineHeightSp = baseSize * 1.80f,
                            color = palette.ink,
                            ruleColor = ruledLineColor,
                            strokeWidthPx = strokeWidthPx,
                            baselineOffsetPx = baseOffsetPx,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.TaskItem -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !readOnly) {
                                onToggleTask(block.lineIndex, !block.checked)
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = block.checked,
                            onCheckedChange = if (readOnly) null else { isChecked ->
                                onToggleTask(block.lineIndex, isChecked)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = palette.accent,
                                uncheckedColor = palette.ink2,
                                checkmarkColor = palette.accentInk
                            )
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        RuledPreviewText(
                            text = inlineCache[idx]!!,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSizeSp = baseSize.toFloat(),
                            lineHeightSp = baseSize * 1.72f,
                            textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (block.checked) palette.ink2 else palette.ink,
                            ruleColor = ruledLineColor,
                            strokeWidthPx = strokeWidthPx,
                            baselineOffsetPx = baseOffsetPx,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Image -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    AttachmentImageBlock(alt = block.alt, uri = block.uri)
                    Spacer(modifier = Modifier.height(4.dp))
                }

                MdBlock.BlankLine -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(blankLineHeightDp)
                            .drawBehind {
                                val y = size.height * 0.72f + baseOffsetPx * 0.35f
                                drawLine(
                                    color = ruledLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeWidthPx
                                )
                            }
                    )
                }
            }
        }
        // Trailing blank ruled notebook lines so short notes still feel like a full paper sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .drawBehind {
                    var y = baseLineHeightPx * 0.72f
                    while (y < size.height) {
                        drawLine(
                            color = ruledLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeWidthPx
                        )
                        y += baseLineHeightPx
                    }
                }
        )
    }
}

@Composable
private fun RuledPreviewText(
    text: AnnotatedString,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    fontSizeSp: Float,
    lineHeightSp: Float,
    color: Color,
    ruleColor: Color,
    strokeWidthPx: Float,
    baselineOffsetPx: Float,
    textDecoration: TextDecoration = TextDecoration.None,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text, fontSizeSp, lineHeightSp, fontFamily) {
        mutableStateOf<TextLayoutResult?>(null)
    }
    Text(
        text = text,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSizeSp.sp,
        lineHeight = lineHeightSp.sp,
        textDecoration = textDecoration,
        color = color,
        onTextLayout = { layoutResult = it },
        modifier = modifier.drawBehind {
            val layout = layoutResult ?: return@drawBehind
            for (i in 0 until layout.lineCount) {
                val y = layout.getLineBaseline(i) + baselineOffsetPx
                drawLine(
                    color = ruleColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = strokeWidthPx
                )
            }
        }
    )
}

@Composable
private fun AttachmentImageBlock(alt: String, uri: String) {
    val context = LocalContext.current
    val palette = LocalTeduhColors.current.palette
    val loaded by produceState<Pair<Boolean, Bitmap?>>(initialValue = false to null, key1 = uri) {
        val bmp = AttachmentStore.loadBitmap(context, uri)
        value = true to bmp
    }
    val bmp = loaded.second
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = alt.ifBlank { "Lampiran gambar" },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, palette.line, RoundedCornerShape(14.dp))
        )
    } else if (loaded.first) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface2)
                .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.BrokenImage,
                contentDescription = null,
                tint = palette.ink2,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = alt.ifBlank { "Gambar tidak tersedia di perangkat ini" },
                style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
            )
        }
    }
}

private val inlineTokenRegex = Regex(
    "`([^`]+)`|\\*\\*([^*]+)\\*\\*|(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)|~~([^~]+)~~|\\[([^\\]]+)]\\(((?:https?://)[^\\s)]+)\\)",
    RegexOption.IGNORE_CASE
)

private fun buildInlineMarkdown(
    src: String,
    accentColor: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color,
    onOpenHttpsLink: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    var lastIndex = 0
    for (m in inlineTokenRegex.findAll(src)) {
        if (m.range.first > lastIndex) {
            append(src.substring(lastIndex, m.range.first))
        }
        when {
            m.groups[1] != null -> {
                pushStyle(SpanStyle(fontFamily = JetBrainsMono, background = codeBg))
                append(" ${m.groupValues[1]} ")
                pop()
            }
            m.groups[2] != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(m.groupValues[2])
                pop()
            }
            m.groups[3] != null -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(m.groupValues[3])
                pop()
            }
            m.groups[4] != null -> {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                append(m.groupValues[4])
                pop()
            }
            m.groups[5] != null && m.groups[6] != null -> {
                val rawUrl = m.groupValues[6]
                val safeUrl = when {
                    rawUrl.startsWith("https://", ignoreCase = true) -> rawUrl
                    rawUrl.startsWith("http://", ignoreCase = true) -> "https://" + rawUrl.substring(7)
                    else -> null
                }
                if (safeUrl != null) {
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = "url",
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = accentColor,
                                    textDecoration = TextDecoration.Underline
                                )
                            ),
                            linkInteractionListener = { onOpenHttpsLink(safeUrl) }
                        )
                    )
                    append(m.groupValues[5])
                    pop()
                } else {
                    append(m.groupValues[5])
                }
            }
        }
        lastIndex = m.range.last + 1
    }
    if (lastIndex < src.length) {
        append(src.substring(lastIndex))
    }
}
