package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AmbientSound
import com.example.data.NoteFilter
import com.example.data.SupabaseUser
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.Newsreader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SidebarContent(
    filter: NoteFilter,
    totalCount: Int,
    pinnedCount: Int,
    lockedCount: Int,
    trashCount: Int,
    folders: List<String>,
    folderCounts: Map<String, Int>,
    tags: List<String>,
    activeSound: AmbientSound,
    user: SupabaseUser?,
    onSelectFilter: (NoteFilter) -> Unit,
    onNewNote: () -> Unit,
    onAddFolder: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSoundClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeduhColors.current.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.side)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentGlow.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.04f),
                        radius = size.width * 1.15f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        // Compact Stats Summary Card (tnum tabular numerals)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                SidebarStatCell(
                    value = totalCount,
                    label = "Catatan",
                    onClick = { onSelectFilter(NoteFilter.All) },
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    color = palette.hairline,
                    modifier = Modifier.height(26.dp)
                )
                SidebarStatCell(
                    value = pinnedCount,
                    label = "Semat",
                    onClick = { onSelectFilter(NoteFilter.Pinned) },
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    color = palette.hairline,
                    modifier = Modifier.height(26.dp)
                )
                SidebarStatCell(
                    value = lockedCount,
                    label = "Kunci",
                    onClick = { onSelectFilter(NoteFilter.Locked) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Primary Pill CTA: Catatan baru
        Button(
            onClick = onNewNote,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.accentInk
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sidebar_new_note_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Catatan baru",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.1.sp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable Nav Items
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NavItemRow(
                icon = Icons.Outlined.Description,
                label = "Semua catatan",
                count = totalCount,
                selected = filter is NoteFilter.All,
                onClick = { onSelectFilter(NoteFilter.All) },
                modifier = Modifier.testTag("nav_all")
            )
            NavItemRow(
                icon = Icons.Outlined.PushPin,
                label = "Disematkan",
                count = pinnedCount,
                selected = filter is NoteFilter.Pinned,
                onClick = { onSelectFilter(NoteFilter.Pinned) },
                modifier = Modifier.testTag("nav_pinned")
            )
            NavItemRow(
                icon = Icons.Outlined.Lock,
                label = "Terkunci",
                count = lockedCount,
                selected = filter is NoteFilter.Locked,
                onClick = { onSelectFilter(NoteFilter.Locked) },
                modifier = Modifier.testTag("nav_locked")
            )

            NavSectionHeader("FOLDER")
            folders.forEach { folderName ->
                FolderNavItemRow(
                    label = folderName,
                    count = folderCounts[folderName] ?: 0,
                    selected = filter is NoteFilter.Folder && filter.name == folderName,
                    onClick = { onSelectFilter(NoteFilter.Folder(folderName)) },
                    onRename = { onRenameFolder(folderName) },
                    onDelete = { onDeleteFolder(folderName) }
                )
            }
            NavItemRow(
                icon = Icons.Outlined.Add,
                label = "Folder baru",
                count = null,
                selected = false,
                onClick = onAddFolder,
                modifier = Modifier.testTag("nav_add_folder")
            )

            if (tags.isNotEmpty()) {
                NavSectionHeader("TAG")
                FlowRow(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy((-12).dp)
                ) {
                    tags.forEach { tag ->
                        val active = filter is NoteFilter.Tag && filter.name == tag
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onSelectFilter(NoteFilter.Tag(tag)) }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (active) palette.accent else palette.surface.copy(alpha = 0.85f),
                                border = if (active) null else BorderStroke(1.dp, palette.hairline),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (active) palette.accentInk else palette.ink,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NavSectionHeader("LAINNYA")
            NavItemRow(
                icon = Icons.Outlined.DeleteOutline,
                label = "Sampah",
                count = trashCount,
                selected = filter is NoteFilter.Trash,
                onClick = { onSelectFilter(NoteFilter.Trash) },
                modifier = Modifier.testTag("nav_trash")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.hairline)
        Spacer(modifier = Modifier.height(10.dp))

        // Refined Footer Controls: Sound & Settings pill pair + Account Card
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val soundActive = activeSound != AmbientSound.OFF
            Surface(
                shape = CircleShape,
                color = if (soundActive) palette.accentSoft else palette.surface.copy(alpha = 0.78f),
                border = BorderStroke(
                    1.dp,
                    if (soundActive) palette.accent.copy(alpha = 0.45f) else palette.hairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSoundClick)
                    .testTag("nav_sound")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = if (soundActive) palette.accent else palette.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (soundActive) activeSound.label else "Suara",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (soundActive) palette.ink else palette.ink2,
                            fontSize = 13.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (soundActive) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettingsClick)
                    .testTag("nav_settings")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = palette.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tampilan",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = palette.ink2,
                            fontSize = 13.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Account Card with circular avatar initial
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface.copy(alpha = 0.8f),
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onAccountClick)
                .testTag("nav_account")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (user != null) {
                    val initial = user.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = palette.accentInk,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = palette.ink,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email.ifBlank { "Tersinkronisasi" },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.ink2,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Keluar akun",
                        tint = palette.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Masuk Google",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = palette.ink,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "Ketuk untuk sinkronisasi",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.ink2,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarStatCell(
    value: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeduhColors.current.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = Newsreader,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                lineHeight = 20.sp,
                color = palette.ink,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = palette.ink2,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp
            )
        )
    }
}

@Composable
private fun NavSectionHeader(text: String) {
    val palette = LocalTeduhColors.current.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = palette.ink2,
                letterSpacing = 1.15.sp
            )
        )
        HorizontalDivider(
            color = palette.hairline,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NavItemRow(
    icon: ImageVector,
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeduhColors.current.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.accent else palette.ink2,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = if (selected) palette.ink else palette.ink2,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .widthIn(min = 24.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) palette.accent.copy(alpha = 0.20f)
                        else palette.ink2.copy(alpha = 0.08f)
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (selected) palette.ink else palette.ink2,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
private fun FolderNavItemRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 0.dp)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Outlined.Folder,
            contentDescription = null,
            tint = if (selected) palette.accent else palette.ink2,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = if (selected) palette.ink else palette.ink2,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .widthIn(min = 24.dp)
                .clip(CircleShape)
                .background(
                    if (selected) palette.accent.copy(alpha = 0.20f)
                    else palette.ink2.copy(alpha = 0.08f)
                )
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) palette.ink else palette.ink2,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.testTag("folder_options_$label")
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_folder_options),
                    tint = palette.ink2,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = palette.surface
            ) {
                DropdownMenuItem(
                    text = { Text("Ubah nama", color = palette.ink) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Hapus folder", color = palette.danger) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}
