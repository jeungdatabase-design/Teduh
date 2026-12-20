package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AmbientSound
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteType
import com.example.data.ai.AiAction
import com.example.data.ai.AiPanelState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.Newsreader
import com.example.ui.theme.noteAccentBar
import com.example.ui.theme.noteEditorTintBg
import com.example.util.FormatKind
import com.example.util.MarkdownUtils

@Composable
fun EditorPane(
    note: Note?,
    title: String,
    body: TextFieldValue,
    isLockedClosed: Boolean,
    isPreviewMode: Boolean,
    isFocusMode: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    folderList: List<String>,
    allTags: List<String>,
    activeSound: AmbientSound,
    showBackButton: Boolean,
    showDictationButton: Boolean,
    isDictating: Boolean = false,
    isDictationProcessing: Boolean = false,
    dictationPartial: String = "",
    dictationRmsLevel: Float = 0f,
    onBack: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onBodyChanged: (TextFieldValue) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: (FormatKind) -> Unit,
    onPickImage: () -> Unit,
    onInsertHtmlSkeleton: () -> Unit,
    onInsertHtmlIndent: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDictate: () -> Unit,
    onStopDictation: () -> Unit = {},
    onCancelDictation: () -> Unit = {},
    aiState: AiPanelState,
    onOpenAi: () -> Unit,
    onApplyAi: () -> Unit,
    onCopyAi: () -> Unit,
    onDismissAi: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenColor: () -> Unit,
    onTogglePreview: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFocus: () -> Unit,
    onOpenMore: () -> Unit,
    onSave: () -> Unit,
    onSelectFolder: (String) -> Unit,
    onRequestNewFolderForNote: (String) -> Unit,
    onAddTags: (String) -> Boolean,
    onRemoveTag: (String) -> Unit,
    onToggleTask: (Int, Boolean) -> Unit,
    canBiometricUnlock: Boolean,
    pinHint: String,
    onUnlock: () -> Unit,
    onBiometricUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    val focusManager = LocalFocusManager.current

    if (note == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.surface)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.orb1.copy(alpha = if (teduh.isDark) 0.14f else 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.42f),
                            radius = size.minDimension * 0.55f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.minDimension * 0.55f
                    )
                }
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(48.dp))
                        .border(1.dp, palette.hairline, RoundedCornerShape(48.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_teduh_empty_list_1797754066709),
                        contentDescription = "Ruang menulis tenang",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "Ruang tenang untuk ide terbaikmu",
                    fontFamily = Newsreader,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = palette.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pilih catatan di sebelah kiri atau mulai menulis lembar baru.\nPelan-pelan saja.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink2),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }
        }
        return
    }

    val readOnly = note.isTrashed
    val isHtml = note.type == NoteType.HTML
    val editorBg = noteEditorTintBg(note.color, teduh.isDark, palette.surface)
    val accentTint = noteAccentBar(note.color, teduh.isDark, palette.accent)
    val wordCount = remember(body.text) { MarkdownUtils.wordCount(body.text) }
    val readMin = remember(wordCount) { MarkdownUtils.readingMinutes(wordCount) }
    val scrollState = rememberScrollState()
    val showFloatingFormatDock = !isFocusMode && !isLockedClosed && !isPreviewMode && !readOnly

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(editorBg)
            .drawBehind {
                // Soft top ambient paper wash reflecting note tint/mood
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentTint.copy(alpha = if (teduh.isDark) 0.10f else 0.06f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    )
                )
            }
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Sleek Elevated Glass Top Action Bar (hidden in Focus Mode)
            if (!isFocusMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_to_list),
                                tint = palette.ink
                            )
                        }
                    }

                    // Compact scrollable utility actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        if (!isLockedClosed && !readOnly) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenAi)
                                    .testTag("editor_ai_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (aiState !is AiPanelState.Hidden) palette.accent else palette.accentSoft,
                                    border = if (aiState !is AiPanelState.Hidden) null else BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f)),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = stringResource(R.string.cd_ai_assistant),
                                            tint = if (aiState !is AiPanelState.Hidden) palette.accentInk else palette.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "AI",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (aiState !is AiPanelState.Hidden) palette.accentInk else palette.accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                        }

                        IconButton(onClick = onOpenSound, modifier = Modifier.testTag("editor_sound_button")) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (activeSound != AmbientSound.OFF) palette.accentSoft else Color.Transparent)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = stringResource(R.string.cd_sound),
                                    tint = if (activeSound != AmbientSound.OFF) palette.accent else palette.ink2,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenColor,
                            enabled = !readOnly,
                            modifier = Modifier.testTag("editor_color_button")
                        ) {
                            val swatch = if (note.color == NoteColor.NONE) {
                                palette.surface2
                            } else {
                                noteAccentBar(note.color, teduh.isDark, palette.accent)
                            }
                            Box(
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = 2.dp,
                                        color = palette.ink2.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                            )
                        }

                        if (!isLockedClosed) {
                            IconButton(onClick = onCopy, modifier = Modifier.testTag("editor_copy_button")) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    tint = palette.ink2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onShare, modifier = Modifier.testTag("editor_share_button")) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = stringResource(R.string.cd_share),
                                    tint = palette.ink2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Primary trailing editor actions (preview/edit toggle moved to bottom FAB when editable)
                    if (readOnly && !isLockedClosed) {
                        IconButton(
                            onClick = onTogglePreview,
                            modifier = Modifier.testTag("editor_preview_toggle")
                        ) {
                            Icon(
                                imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                                contentDescription = stringResource(if (isPreviewMode) R.string.cd_edit else R.string.cd_preview),
                                tint = if (isPreviewMode) palette.accent else palette.ink2,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePin,
                        enabled = !readOnly,
                        modifier = Modifier.testTag("editor_pin_button")
                    ) {
                        Icon(
                            imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.cd_pin),
                            tint = if (note.pinned) palette.accent else palette.ink2,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFocus,
                        modifier = Modifier.testTag("editor_focus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = stringResource(R.string.cd_focus),
                            tint = palette.ink2,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenMore,
                        modifier = Modifier.testTag("editor_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = stringResource(R.string.cd_more),
                            tint = palette.ink2
                        )
                    }
                }
                HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
            }

            // Paper Writing Surface
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = if (isFocusMode) 56.dp else 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    // Editorial Title Field
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Judul catatan…",
                                fontFamily = if (isHtml) JetBrainsMono else Newsreader,
                                fontWeight = FontWeight.Normal,
                                fontStyle = FontStyle.Italic,
                                fontSize = if (isHtml) 24.sp else 30.sp,
                                lineHeight = 36.sp,
                                color = palette.ink2.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = onTitleChanged,
                            readOnly = readOnly || (isPreviewMode && !isLockedClosed),
                            singleLine = false,
                            maxLines = 4,
                            textStyle = TextStyle(
                                fontFamily = if (isHtml) JetBrainsMono else Newsreader,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isHtml) 24.sp else 30.sp,
                                lineHeight = 36.sp,
                                color = palette.ink,
                                letterSpacing = (-0.4).sp
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input")
                        )
                    }

                    // Props Row: Folder, Tags & Quick Meta (hidden in Focus Mode)
                    if (!isFocusMode) {
                        Spacer(modifier = Modifier.height(14.dp))
                        PropertiesBar(
                            note = note,
                            readOnly = readOnly,
                            folderList = folderList,
                            allTags = allTags,
                            onSelectFolder = onSelectFolder,
                            onRequestNewFolder = { onRequestNewFolderForNote(note.id) },
                            onAddTags = onAddTags,
                            onRemoveTag = onRemoveTag
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val relTime = remember(note.updated) { MarkdownUtils.relativeTime(note.updated) }
                        Text(
                            text = "$wordCount kata · ±$readMin mnt baca · $relTime",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = palette.ink2,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(18.dp))
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Inline Gemini AI Result Card
                    if (aiState !is AiPanelState.Hidden && !isLockedClosed) {
                        AiResultCard(
                            state = aiState,
                            onApply = onApplyAi,
                            onCopy = onCopyAi,
                            onDismiss = onDismissAi
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Main Content Body Area
                    when {
                        isLockedClosed -> {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = palette.surface2.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 28.dp, vertical = 36.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(132.dp)
                                            .clip(RoundedCornerShape(36.dp))
                                            .border(1.dp, palette.hairline, RoundedCornerShape(36.dp))
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_teduh_locked_vault_1797754067911),
                                            contentDescription = "Brankas catatan terkunci",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Catatan ini terlindungi",
                                        fontFamily = Newsreader,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 24.sp,
                                        color = palette.ink
                                    )
                                    Text(
                                        text = "Isinya terenkripsi AES-256-GCM di perangkatmu dan hanya terbuka dengan verifikasi.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink2),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.widthIn(max = 280.dp)
                                    )
                                    if (pinHint.isNotBlank()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.accentSoft,
                                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.2f))
                                        ) {
                                            Text(
                                                text = "Petunjuk: $pinHint",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = palette.accent,
                                                    fontStyle = FontStyle.Italic
                                                ),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = onUnlock,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.accentInk
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 260.dp)
                                            .height(52.dp)
                                            .testTag("editor_unlock_button")
                                    ) {
                                        Text("Buka dengan PIN", style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (canBiometricUnlock) {
                                        OutlinedButton(
                                            onClick = onBiometricUnlock,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 260.dp)
                                                .height(52.dp)
                                                .testTag("editor_biometric_unlock_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Fingerprint,
                                                contentDescription = stringResource(R.string.cd_biometric_unlock),
                                                tint = palette.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Buka dengan Sidik Jari", color = palette.ink, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        isPreviewMode && isHtml -> {
                            HtmlPreviewWebView(htmlContent = body.text)
                            Spacer(modifier = Modifier.height(110.dp))
                        }

                        isPreviewMode -> {
                            MarkdownPreview(
                                source = body.text,
                                readOnly = readOnly,
                                onToggleTask = onToggleTask
                            )
                        }

                        else -> {
                            val density = LocalDensity.current
                            val editorFont = if (isHtml) JetBrainsMono else teduh.noteFontFamily
                            val editorFontSize = if (isHtml) 14.sp else teduh.noteFontSizeSp.sp
                            val editorLineHeight = if (isHtml) 22.sp else (teduh.noteFontSizeSp * 1.85f).sp
                            var bodyTextLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
                            val ruledLineColor = palette.hairline.copy(alpha = if (teduh.isDark) 0.34f else 0.56f)
                            val lineHeightPx = with(density) { editorLineHeight.toPx() }
                            val baselineOffsetPx = with(density) { (editorFontSize.toPx() * 0.28f) }
                            val strokeWidthPx = with(density) { 1.dp.toPx() }

                            val bodyBoxModifier = if (isHtml) {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 380.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.surface2)
                                    .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 420.dp)
                                    .drawBehind {
                                        val layout = bodyTextLayout
                                        var y: Float
                                        if (layout != null && layout.lineCount > 0) {
                                            var lastY = 0f
                                            for (i in 0 until layout.lineCount) {
                                                val lineY = layout.getLineBaseline(i) + baselineOffsetPx
                                                drawLine(
                                                    color = ruledLineColor,
                                                    start = Offset(0f, lineY),
                                                    end = Offset(size.width, lineY),
                                                    strokeWidth = strokeWidthPx
                                                )
                                                lastY = lineY
                                            }
                                            y = lastY + lineHeightPx
                                        } else {
                                            y = lineHeightPx * 0.72f + baselineOffsetPx
                                        }
                                        while (y < size.height) {
                                            drawLine(
                                                color = ruledLineColor,
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = strokeWidthPx
                                            )
                                            y += lineHeightPx
                                        }
                                    }
                            }

                            Box(modifier = bodyBoxModifier) {
                                if (body.text.isEmpty()) {
                                    Text(
                                        text = if (isHtml) "Tulis kode HTML5 di sini…" else "Tuangkan pikiranmu dengan tenang di sini…",
                                        fontFamily = editorFont,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = editorFontSize,
                                        lineHeight = editorLineHeight,
                                        color = palette.ink2.copy(alpha = 0.65f)
                                    )
                                }
                                BasicTextField(
                                    value = body,
                                    onValueChange = onBodyChanged,
                                    onTextLayout = { bodyTextLayout = it },
                                    readOnly = readOnly,
                                    textStyle = TextStyle(
                                        fontFamily = editorFont,
                                        fontSize = editorFontSize,
                                        lineHeight = editorLineHeight,
                                        color = palette.ink
                                    ),
                                    cursorBrush = SolidColor(palette.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = if (isHtml) 380.dp else 420.dp)
                                        .testTag("editor_body_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(140.dp))
                        }
                    }
                }
            }
        }

        // Signature Floating Glass Bottom Formatting Dock (one-hand thumb comfort in edit mode)
        // Live Voice Dictation Banner
        val pulseScale by animateFloatAsState(
            targetValue = if (isDictating && !isDictationProcessing) 1f + (dictationRmsLevel * 0.65f) else 1f,
            animationSpec = tween(durationMillis = 110),
            label = "dictationPulseScale"
        )
        AnimatedVisibility(
            visible = isDictating && !isLockedClosed && !readOnly && !isPreviewMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 82.dp)
                .testTag("editor_dictation_banner")
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface,
                border = BorderStroke(
                    1.dp,
                    if (isDictationProcessing) palette.accent.copy(alpha = 0.45f)
                    else palette.danger.copy(alpha = 0.45f)
                ),
                shadowElevation = 10.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    IconButton(
                        onClick = onCancelDictation,
                        modifier = Modifier.testTag("editor_dictation_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Batalkan dikte",
                            tint = palette.ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(18.dp)
                    ) {
                        if (isDictationProcessing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(palette.danger.copy(alpha = 0.28f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.danger)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            dictationPartial.isNotBlank() -> dictationPartial
                            isDictationProcessing -> "Memproses suara…"
                            else -> "Mendengarkan… bicara sekarang"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.ink,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 190.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(enabled = !isDictationProcessing, onClick = onStopDictation)
                            .testTag("editor_dictation_stop_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDictationProcessing) palette.surface2 else palette.danger.copy(alpha = 0.14f),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (isDictationProcessing) "…" else "Selesai",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isDictationProcessing) palette.ink2 else palette.danger,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showFloatingFormatDock,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 86.dp, bottom = 14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = if (teduh.isDark) 0.94f else 0.97f),
                border = BorderStroke(1.dp, palette.hairline),
                shadowElevation = 10.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    if (showDictationButton) {
                        IconButton(
                            onClick = onDictate,
                            modifier = Modifier.testTag("editor_mic_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .scale(if (isDictating && !isDictationProcessing) 1f + (dictationRmsLevel * 0.12f) else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isDictating && isDictationProcessing -> palette.accentSoft
                                            isDictating -> palette.danger.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                            ) {
                                if (isDictating && isDictationProcessing) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = stringResource(R.string.cd_dictation),
                                        tint = if (isDictating) palette.danger else palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .width(1.dp)
                                .height(20.dp)
                                .background(palette.hairline)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ToolbarIconBtn(Icons.AutoMirrored.Outlined.Undo, R.string.cd_undo, enabled = canUndo, onClick = onUndo)
                        ToolbarIconBtn(Icons.AutoMirrored.Outlined.Redo, R.string.cd_redo, enabled = canRedo, onClick = onRedo)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(20.dp)
                                .background(palette.hairline)
                        )
                        if (isHtml) {
                        ToolbarIconBtn(Icons.Outlined.DashboardCustomize, R.string.cd_html_skeleton, onClick = onInsertHtmlSkeleton)
                        ToolbarIconBtn(Icons.Outlined.Code, R.string.cd_html_indent, onClick = onInsertHtmlIndent)
                    } else {
                        ToolbarIconBtn(Icons.Outlined.FormatBold, R.string.cd_bold) { onFormat(FormatKind.BOLD) }
                        ToolbarIconBtn(Icons.Outlined.FormatItalic, R.string.cd_italic) { onFormat(FormatKind.ITALIC) }
                        ToolbarIconBtn(Icons.Outlined.Title, R.string.cd_heading) { onFormat(FormatKind.HEADING) }
                        ToolbarIconBtn(Icons.AutoMirrored.Outlined.FormatListBulleted, R.string.cd_list) { onFormat(FormatKind.LIST) }
                        ToolbarIconBtn(Icons.Outlined.CheckBox, R.string.cd_checklist) { onFormat(FormatKind.TASK) }
                        ToolbarIconBtn(Icons.Outlined.FormatQuote, R.string.cd_quote) { onFormat(FormatKind.QUOTE) }
                        ToolbarIconBtn(Icons.Outlined.Code, R.string.cd_code) { onFormat(FormatKind.CODE) }
                        ToolbarIconBtn(Icons.Outlined.Link, R.string.cd_link) { onFormat(FormatKind.LINK) }
                        ToolbarIconBtn(Icons.Outlined.Image, R.string.cd_add_image, onClick = onPickImage)
                        }
                    }
                }
            }
        }

        // Floating Edit / Save Circle FAB
        AnimatedVisibility(
            visible = !isFocusMode && !isLockedClosed && !readOnly,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 14.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    if (isPreviewMode) {
                        onTogglePreview()
                    } else {
                        focusManager.clearFocus()
                        onSave()
                    }
                },
                shape = CircleShape,
                containerColor = palette.accent,
                contentColor = palette.accentInk,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag(if (isPreviewMode) "editor_edit_fab" else "editor_save_fab")
            ) {
                Icon(
                    imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Check,
                    contentDescription = stringResource(if (isPreviewMode) R.string.cd_edit else R.string.cd_save),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Focus Mode Exit Pill Button
        AnimatedVisibility(
            visible = isFocusMode,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, end = 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, palette.hairline),
                shadowElevation = 6.dp
            ) {
                IconButton(
                    onClick = onToggleFocus,
                    modifier = Modifier.testTag("editor_exit_focus_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_exit_focus),
                        tint = palette.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: ImageVector,
    contentDescRes: Int,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(contentDescRes),
            tint = if (enabled) palette.ink2 else palette.ink2.copy(alpha = 0.28f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PropertiesBar(
    note: Note,
    readOnly: Boolean,
    folderList: List<String>,
    allTags: List<String>,
    onSelectFolder: (String) -> Unit,
    onRequestNewFolder: () -> Unit,
    onAddTags: (String) -> Boolean,
    onRemoveTag: (String) -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    var folderMenuOpen by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        // Folder Dropdown Pill
        Box(contentAlignment = Alignment.Center) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(enabled = !readOnly) { folderMenuOpen = true }
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surface2.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.height(30.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 11.dp, end = 7.dp)
                    ) {
                        Text(
                            text = note.folder.ifBlank { "Tanpa folder" },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 128.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.ink2,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            DropdownMenu(
                expanded = folderMenuOpen,
                onDismissRequest = { folderMenuOpen = false },
                containerColor = palette.surface
            ) {
                DropdownMenuItem(
                    text = { Text("Tanpa folder", color = palette.ink) },
                    onClick = {
                        folderMenuOpen = false
                        onSelectFolder("")
                    }
                )
                folderList.forEach { f ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = f,
                                color = if (f == note.folder) palette.accent else palette.ink,
                                fontWeight = if (f == note.folder) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            folderMenuOpen = false
                            onSelectFolder(f)
                        }
                    )
                }
                HorizontalDivider(color = palette.hairline)
                DropdownMenuItem(
                    text = { Text("+ Folder baru…", color = palette.accent, fontWeight = FontWeight.SemiBold) },
                    onClick = {
                        folderMenuOpen = false
                        onRequestNewFolder()
                    }
                )
            }
        }

        // Existing Tag Chips (compact 30.dp visual pill, 48.dp outer touch target in edit mode)
        note.tags.forEach { tag ->
            if (!readOnly) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onRemoveTag(tag) }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.accent.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.18f)),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 10.dp, end = 7.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.accent,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp)
                            )
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_remove_tag),
                                tint = palette.accent.copy(alpha = 0.78f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.16f)),
                    modifier = Modifier.height(30.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.accent,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                    }
                }
            }
        }

        // Add Tag Input (matching 30.dp visual pill height)
        if (!readOnly) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.height(30.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .widthIn(min = 68.dp, max = 140.dp)
                        .padding(horizontal = 11.dp)
                ) {
                    if (tagInput.isEmpty()) {
                        Text(
                            text = "+ tag",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.ink2.copy(alpha = 0.90f),
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = tagInput,
                        onValueChange = { next ->
                            if (next.any { it == ' ' || it == ',' || it == ';' }) {
                                if (onAddTags(next)) tagInput = "" else tagInput = next.trim()
                            } else {
                                tagInput = next.take(30)
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(
                            color = palette.ink,
                            fontSize = 12.sp
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (tagInput.isNotBlank()) {
                                    onAddTags(tagInput)
                                    tagInput = ""
                                }
                            }
                        ),
                        modifier = Modifier.testTag("editor_add_tag_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun AiResultCard(
    state: AiPanelState,
    onApply: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.accentSoft.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("editor_ai_result_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            when (state) {
                AiPanelState.Hidden -> Unit
                is AiPanelState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                        Text(
                            text = "Gemini sedang ${state.action.label.lowercase()}…",
                            style = MaterialTheme.typography.titleSmall.copy(color = palette.ink)
                        )
                    }
                }
                is AiPanelState.Streaming -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                        Text(
                            text = "Gemini sedang menulis…",
                            style = MaterialTheme.typography.titleSmall.copy(color = palette.accent)
                        )
                    }
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.ink,
                            lineHeight = 22.sp
                        )
                    )
                }
                is AiPanelState.Success -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Hasil Gemini · ${state.action.label}",
                            style = MaterialTheme.typography.titleSmall.copy(color = palette.accent)
                        )
                    }
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.ink,
                            lineHeight = 22.sp
                        )
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val applyLabel = when (state.action) {
                            AiAction.PROOFREAD -> "Ganti isi"
                            AiAction.SUGGEST_TITLE_TAGS -> "Terapkan"
                            AiAction.SUMMARIZE, AiAction.EXTRACT_TASKS -> "Tambahkan"
                        }
                        Button(
                            onClick = onApply,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.accentInk
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_apply_button")
                        ) {
                            Text(applyLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onCopy,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.38f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Salin", color = palette.ink, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Tutup", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                is AiPanelState.Error -> {
                    Text(
                        text = "AI belum bisa memproses",
                        style = MaterialTheme.typography.titleSmall.copy(color = palette.danger)
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
                    )
                    TextButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Tutup", color = palette.ink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
