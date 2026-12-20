package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AmbientSound
import com.example.data.NoteColor
import com.example.data.NoteFilter
import com.example.data.NoteType
import com.example.data.SortMode
import com.example.ui.NoteListGroup
import com.example.ui.NoteListItem
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.Newsreader
import com.example.ui.theme.noteAccentBar
import com.example.ui.theme.noteTintBg

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NoteListPane(
    filter: NoteFilter,
    groupedNotes: List<NoteListGroup>,
    visibleCount: Int,
    selectedNoteId: String?,
    selectedIds: Set<String>,
    isSyncing: Boolean,
    searchQuery: String,
    sortBy: SortMode,
    showMenuButton: Boolean,
    showFab: Boolean,
    showBottomBar: Boolean = false,
    folders: List<String> = emptyList(),
    activeSound: AmbientSound = AmbientSound.OFF,
    onSelectFilter: (NoteFilter) -> Unit = {},
    onOpenSound: () -> Unit = {},
    onOpenMenu: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSortChanged: (SortMode) -> Unit,
    onSelectNote: (String) -> Unit,
    onToggleSelectId: (String) -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearSelection: () -> Unit,
    onPinSelected: () -> Unit,
    onMoveSelected: () -> Unit,
    onTrashSelected: () -> Unit,
    onRestoreSelected: () -> Unit,
    onDeleteSelectedForever: () -> Unit,
    onSwipePinOrRestore: (String) -> Unit,
    onSwipeTrashOrDelete: (NoteListItem) -> Unit,
    onNewNote: () -> Unit,
    onOpenTemplates: () -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    val focusManager = LocalFocusManager.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val inSelectionMode = selectedIds.isNotEmpty()
    val inTrash = filter is NoteFilter.Trash
    val listTitle = when (filter) {
        NoteFilter.All -> "Semua catatan"
        NoteFilter.Pinned -> "Disematkan"
        NoteFilter.Locked -> "Terkunci"
        NoteFilter.Trash -> "Sampah"
        is NoteFilter.Folder -> filter.name
        is NoteFilter.Tag -> "#${filter.name}"
    }

    val orbAlpha = if (teduh.isDark) 0.16f else 0.28f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .drawBehind {
                // Soft ambient radial tint at top-right for atmospheric depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orb1.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.04f),
                        radius = size.width * 0.75f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.04f),
                    radius = size.width * 0.75f
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Contextual Multi-Select Bar OR Editorial Greeting Header
            if (inSelectionMode) {
                Surface(
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = onClearSelection,
                            modifier = Modifier.testTag("selection_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close_selection),
                                tint = palette.ink
                            )
                        }
                        Text(
                            text = "${selectedIds.size} dipilih",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = palette.ink,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onSelectAllVisible) {
                            Icon(
                                imageVector = Icons.Outlined.SelectAll,
                                contentDescription = stringResource(R.string.cd_select_all),
                                tint = palette.ink2
                            )
                        }
                        if (inTrash) {
                            IconButton(onClick = onRestoreSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = "Pulihkan",
                                    tint = palette.accent
                                )
                            }
                            IconButton(onClick = onDeleteSelectedForever) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus permanen",
                                    tint = palette.danger
                                )
                            }
                        } else {
                            IconButton(onClick = onPinSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = stringResource(R.string.cd_pin_selected),
                                    tint = palette.ink2
                                )
                            }
                            IconButton(onClick = onMoveSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.DriveFileMove,
                                    contentDescription = stringResource(R.string.cd_move_folder),
                                    tint = palette.ink2
                                )
                            }
                            IconButton(onClick = onTrashSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_trash_selected),
                                    tint = palette.danger
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (showMenuButton) 4.dp else 18.dp,
                            end = 8.dp,
                            top = 10.dp,
                            bottom = 8.dp
                        )
                ) {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("list_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu),
                                tint = palette.ink
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listTitle,
                            fontFamily = Newsreader,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 27.sp,
                            lineHeight = 31.sp,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenSound,
                        modifier = Modifier.testTag("list_sound_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (activeSound != AmbientSound.OFF) palette.accentSoft
                                    else Color.Transparent
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = stringResource(R.string.cd_sound),
                                tint = if (activeSound != AmbientSound.OFF) palette.accent else palette.ink2,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenTemplates,
                        modifier = Modifier.testTag("list_templates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DashboardCustomize,
                            contentDescription = stringResource(R.string.cd_templates),
                            tint = palette.ink2,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Sleek Focus-Aware Capsule Search Bar
            val searchActive = searchFocused || searchQuery.isNotEmpty()
            val searchBg by animateColorAsState(
                targetValue = if (searchActive) {
                    palette.surface
                } else {
                    palette.surface2.copy(alpha = if (teduh.isDark) 0.72f else 0.82f)
                },
                animationSpec = tween(180),
                label = "searchBg"
            )
            val searchBorder by animateColorAsState(
                targetValue = if (searchActive) palette.accent.copy(alpha = 0.58f) else palette.hairline,
                animationSpec = tween(180),
                label = "searchBorder"
            )
            Surface(
                shape = CircleShape,
                color = searchBg,
                border = BorderStroke(if (searchActive) 1.3.dp else 1.dp, searchBorder),
                shadowElevation = if (searchActive) 5.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
                    .height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = if (searchActive) palette.accent else palette.ink2,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari judul, isi, atau #tag…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.ink2.copy(alpha = 0.82f),
                                    fontSize = 14.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = palette.ink,
                                fontSize = 14.5.sp
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { searchFocused = it.isFocused }
                                .testTag("list_search_input")
                        )
                    }
                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$visibleCount hasil",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = palette.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.1.sp,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            IconButton(
                                onClick = {
                                    onSearchChanged("")
                                    focusManager.clearFocus()
                                }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(palette.ink2.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = palette.ink,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // One-tap Quick Filter Strip (sleek 32.dp visual pills inside 48.dp touch wrappers)
            if (!inSelectionMode && !inTrash) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    QuickFilterChip(
                        label = "Semua",
                        selected = filter is NoteFilter.All,
                        onClick = { onSelectFilter(NoteFilter.All) }
                    )
                    QuickFilterChip(
                        label = "Disematkan",
                        selected = filter is NoteFilter.Pinned,
                        onClick = { onSelectFilter(NoteFilter.Pinned) }
                    )
                    QuickFilterChip(
                        label = "Terkunci",
                        selected = filter is NoteFilter.Locked,
                        onClick = { onSelectFilter(NoteFilter.Locked) }
                    )
                    folders.take(6).forEach { folder ->
                        QuickFilterChip(
                            label = folder,
                            selected = filter is NoteFilter.Folder && filter.name == folder,
                            onClick = { onSelectFilter(NoteFilter.Folder(folder)) }
                        )
                    }
                }
            }

            // Count & Sort Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, bottom = 2.dp)
            ) {
                Text(
                    text = "$visibleCount catatan",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = palette.ink2,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (inTrash && visibleCount > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        onClick = onEmptyTrash,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("empty_trash_button")
                    ) {
                        Text(
                            text = "Kosongkan",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.danger)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Box {
                    TextButton(
                        onClick = { sortMenuOpen = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sort_dropdown_button")
                    ) {
                        Text(
                            text = sortBy.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.ink2,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = palette.surface
                    ) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = mode.label,
                                        color = if (mode == sortBy) palette.accent else palette.ink,
                                        fontWeight = if (mode == sortBy) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortMenuOpen = false
                                    onSortChanged(mode)
                                }
                            )
                        }
                    }
                }
            }

            // Pull-to-refresh wrapping grouped list or illustrated empty state
            PullToRefreshBox(
                isRefreshing = isSyncing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (visibleCount == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(44.dp))
                                    .border(1.dp, palette.hairline, RoundedCornerShape(44.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_teduh_empty_list_1797754066709),
                                    contentDescription = "Belum ada catatan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "Belum ditemukan"
                                    inTrash -> "Sampah bersih & tenang"
                                    else -> "Halaman masih kosong"
                                },
                                fontFamily = Newsreader,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                color = palette.ink
                            )
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "Coba kata kunci atau filter lain."
                                    inTrash -> "Catatan yang dihapus akan tampil di sini selama 30 hari."
                                    else -> "Mulai catat ide, jurnal harian, atau halaman HTML5 pertamamu."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink2),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 260.dp)
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSearchChanged("")
                                        focusManager.clearFocus()
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, palette.hairline),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        text = "Hapus pencarian",
                                        style = MaterialTheme.typography.labelLarge.copy(color = palette.accent)
                                    )
                                }
                            } else if (!inTrash) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onNewNote,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.accentInk
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tulis catatan pertama", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 4.dp,
                            bottom = if (showBottomBar) 114.dp else 116.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        groupedNotes.forEach { group ->
                            if (group.header != null) {
                                stickyHeader(
                                    key = "hdr_${group.header}",
                                    contentType = "header"
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.bg.copy(alpha = 0.94f))
                                            .padding(horizontal = 6.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = group.header.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = palette.ink2
                                            )
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(palette.hairline.copy(alpha = 0.55f))
                                        )
                                    }
                                }
                            }
                            items(
                                items = group.items,
                                key = { it.note.id },
                                contentType = { "note" }
                            ) { item ->
                                val isChecked = item.note.id in selectedIds
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        when (value) {
                                            SwipeToDismissBoxValue.StartToEnd -> {
                                                onSwipePinOrRestore(item.note.id)
                                                false
                                            }
                                            SwipeToDismissBoxValue.EndToStart -> {
                                                onSwipeTrashOrDelete(item)
                                                false
                                            }
                                            SwipeToDismissBoxValue.Settled -> false
                                        }
                                    }
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    gesturesEnabled = !inSelectionMode,
                                    modifier = Modifier.animateItem(),
                                    backgroundContent = {
                                        val dir = dismissState.dismissDirection
                                        val bgColor = when (dir) {
                                            SwipeToDismissBoxValue.StartToEnd -> palette.accentSoft
                                            SwipeToDismissBoxValue.EndToStart -> palette.danger.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                        val align = if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                            Alignment.CenterStart
                                        } else {
                                            Alignment.CenterEnd
                                        }
                                        Box(
                                            contentAlignment = align,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(bgColor)
                                                .padding(horizontal = 22.dp)
                                        ) {
                                            if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (inTrash) Icons.Outlined.Restore else Icons.Outlined.PushPin,
                                                        contentDescription = if (inTrash) "Pulihkan" else "Sematkan",
                                                        tint = palette.accent
                                                    )
                                                    Text(
                                                        text = if (inTrash) "Pulihkan" else if (item.note.pinned) "Lepas" else "Sematkan",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = palette.accent,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                }
                                            } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = if (inTrash) "Hapus" else "Sampah",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = palette.danger,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = if (inTrash) "Hapus permanen" else "Pindah ke Sampah",
                                                        tint = palette.danger
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    NoteCard(
                                        item = item,
                                        selected = item.note.id == selectedNoteId && !inSelectionMode,
                                        checked = isChecked,
                                        searchQuery = searchQuery,
                                        onClick = {
                                            if (inSelectionMode) onToggleSelectId(item.note.id)
                                            else onSelectNote(item.note.id)
                                        },
                                        onLongClick = { onToggleSelectId(item.note.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showBottomBar) {
            AnimatedVisibility(
                visible = !inSelectionMode,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Subtle upward fade scrim so scrolling cards glide smoothly under the dock
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(92.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        palette.bg.copy(alpha = if (teduh.isDark) 0.55f else 0.72f)
                                    )
                                )
                            )
                    )

                    // Full-width docked editorial glass bar
                    Surface(
                        color = palette.surface.copy(alpha = if (teduh.isDark) 0.96f else 0.985f),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .testTag("list_bottom_nav_bar")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = palette.hairline.copy(alpha = if (teduh.isDark) 0.75f else 0.92f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .height(66.dp)
                                    .padding(horizontal = 8.dp)
                            ) {
                                BottomDockItem(
                                    label = "Catatan",
                                    selected = filter is NoteFilter.All || filter is NoteFilter.Folder || filter is NoteFilter.Tag,
                                    icon = Icons.Outlined.Description,
                                    selectedIcon = Icons.Rounded.Description,
                                    onClick = { onSelectFilter(NoteFilter.All) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bottom_nav_all")
                                )
                                BottomDockItem(
                                    label = "Semat",
                                    selected = filter is NoteFilter.Pinned,
                                    icon = Icons.Outlined.PushPin,
                                    selectedIcon = Icons.Rounded.PushPin,
                                    onClick = { onSelectFilter(NoteFilter.Pinned) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bottom_nav_pinned")
                                )
                                // Spacer reserving the exact center bay for the sculpted raised + hero button
                                Spacer(modifier = Modifier.weight(1f))
                                BottomDockItem(
                                    label = "Kunci",
                                    selected = filter is NoteFilter.Locked,
                                    icon = Icons.Outlined.Lock,
                                    selectedIcon = Icons.Rounded.Lock,
                                    onClick = { onSelectFilter(NoteFilter.Locked) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bottom_nav_locked")
                                )
                                BottomDockItem(
                                    label = "Menu",
                                    selected = filter is NoteFilter.Trash,
                                    icon = Icons.Outlined.Menu,
                                    selectedIcon = Icons.Outlined.Menu,
                                    onClick = onOpenMenu,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bottom_nav_menu")
                                )
                            }
                        }
                    }

                    // Sculpted raised center + hero button with soft accent halo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                palette.accent.copy(alpha = if (teduh.isDark) 0.34f else 0.24f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                }
                        )
                        Surface(
                            onClick = onNewNote,
                            enabled = showFab,
                            shape = CircleShape,
                            color = palette.accent,
                            contentColor = palette.accentInk,
                            border = BorderStroke(3.5.dp, palette.surface),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("list_fab_new_note")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                palette.accent,
                                                palette.accent.copy(alpha = 0.86f)
                                            ),
                                            start = Offset(0f, 0f),
                                            end = Offset(140f, 140f)
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.cd_new_note),
                                    tint = palette.accentInk,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (showFab && !inSelectionMode) {
            ExtendedFloatingActionButton(
                onClick = onNewNote,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_new_note),
                        modifier = Modifier.size(22.dp)
                    )
                },
                text = {
                    Text(
                        text = "Tulis",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                shape = CircleShape,
                containerColor = palette.accent,
                contentColor = palette.accentInk,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 20.dp)
                    .testTag("list_fab_new_note")
            )
        }
    }
}

@Composable
private fun BottomDockItem(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeduhColors.current.palette
    val pillColor by animateColorAsState(
        targetValue = if (selected) palette.accentSoft else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "bottomDockPill"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.ink2,
        animationSpec = tween(durationMillis = 200),
        label = "bottomDockTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "bottomDockScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(46.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(pillColor)
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(20.dp)
                    .scale(iconScale)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
                lineHeight = 14.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    val bg by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.surface.copy(alpha = 0.85f),
        animationSpec = tween(180),
        label = "chipBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accentInk else palette.ink2,
        animationSpec = tween(180),
        label = "chipInk"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = CircleShape,
            color = bg,
            border = if (selected) null else BorderStroke(1.dp, palette.hairline),
            shadowElevation = if (selected) 2.dp else 0.dp,
            modifier = Modifier.height(32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 13.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    item: NoteListItem,
    selected: Boolean,
    checked: Boolean,
    searchQuery: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val note = item.note
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    val cardBg = when {
        checked -> palette.accentSoft
        else -> noteTintBg(note.color, teduh.isDark, palette.surface)
    }
    val barColor = if (selected || checked) {
        palette.accent
    } else {
        noteAccentBar(note.color, teduh.isDark, palette.accent.copy(alpha = 0.30f))
    }
    val border = when {
        checked || selected -> BorderStroke(1.5.dp, palette.accent)
        note.color == NoteColor.NONE -> BorderStroke(1.dp, palette.hairline)
        else -> BorderStroke(1.dp, barColor.copy(alpha = 0.22f))
    }
    val query = searchQuery.trim()
    val highlightColor = palette.accent.copy(alpha = 0.24f)
    val titleText = remember(item.displayTitle, query, highlightColor) {
        buildHighlightedText(item.displayTitle, query, highlightColor)
    }
    val snippetText = remember(item.snippet, query, highlightColor) {
        buildHighlightedText(item.snippet, query, highlightColor)
    }
    val hasMeta = note.folder.isNotBlank() || note.tags.isNotEmpty() || item.reminderAtMs != null || note.type == NoteType.HTML

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = border,
        shadowElevation = if (selected || checked) 5.dp else 1.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("note_card_${note.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 16.dp, top = 14.dp, bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (item.snippet.isNotEmpty() || hasMeta) 52.dp else 30.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(barColor)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Dipilih",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        if (note.pinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (note.isLocked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = palette.ink,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.timeText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.ink2,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                if (item.snippet.isNotEmpty()) {
                    Text(
                        text = snippetText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.ink2,
                            fontSize = 13.5.sp,
                            lineHeight = 19.5.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasMeta) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (note.type == NoteType.HTML) {
                            MiniMetaPill(label = "HTML5", accent = true)
                        }
                        if (note.folder.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.surface2.copy(alpha = 0.85f))
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = palette.ink2,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = note.folder,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = palette.ink2,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.1.sp,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (item.reminderAtMs != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = stringResource(R.string.cd_reminder),
                                    tint = palette.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pengingat",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.1.sp,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                        note.tags.take(2).forEach { tag ->
                            MiniMetaPill(label = "#$tag", accent = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetaPill(label: String, accent: Boolean) {
    val palette = LocalTeduhColors.current.palette
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (accent) palette.accentSoft else palette.accent.copy(alpha = 0.08f))
            .padding(horizontal = 7.dp, vertical = 2.5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (accent) palette.accent else palette.ink2,
                fontWeight = if (accent) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
                fontSize = 11.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildHighlightedText(
    source: String,
    query: String,
    highlightBg: Color
): AnnotatedString {
    if (query.isEmpty() || source.isEmpty()) return AnnotatedString(source)
    return buildAnnotatedString {
        append(source)
        var startIdx = 0
        while (startIdx < source.length) {
            val found = source.indexOf(query, startIndex = startIdx, ignoreCase = true)
            if (found < 0) break
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    fontWeight = FontWeight.SemiBold
                ),
                start = found,
                end = found + query.length
            )
            startIdx = found + query.length
        }
    }
}
