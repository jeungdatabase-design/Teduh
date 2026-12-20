package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AmbientSound
import com.example.data.AppThemeMode
import com.example.data.MoodHue
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteFont
import com.example.data.NoteTemplate
import com.example.data.NoteType
import com.example.data.SupabaseUser
import com.example.data.UserPrefs
import com.example.data.ai.AiAction
import com.example.ui.ActiveDialog
import com.example.ui.ActiveSheet
import com.example.ui.TeduhUiState
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.Newsreader
import com.example.ui.theme.moodSwatchColor
import com.example.ui.theme.noteAccentBar
import com.example.util.Templates
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeduhSheets(
    state: TeduhUiState,
    onDismiss: () -> Unit,
    onSavePrefs: (UserPrefs) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onExportAll: () -> Unit,
    onImportAll: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenLogin: () -> Unit,
    onSelectSound: (AmbientSound) -> Unit,
    onVolumeChange: (Float, Boolean) -> Unit,
    onPickTemplate: (NoteTemplate) -> Unit,
    onPickColor: (NoteColor) -> Unit,
    onExportCurrent: () -> Unit,
    onToggleNoteType: () -> Unit,
    onDuplicateNote: () -> Unit,
    onRequestLock: (String) -> Unit,
    onRequestUnlock: (String) -> Unit,
    onRelock: () -> Unit,
    onRemoveLock: () -> Unit,
    onTrashNote: () -> Unit,
    onRestoreNote: () -> Unit,
    onRequestDeleteForever: (Note) -> Unit,
    onRequestReminder: (Note) -> Unit,
    onRunAiAction: (AiAction) -> Unit
) {
    val active = state.activeSheet ?: return
    val palette = LocalTeduhColors.current.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.ink,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.ink2.copy(alpha = 0.25f))
            )
        }
    ) {
        when (active) {
            ActiveSheet.Settings -> SettingsSheetContent(
                initialPrefs = state.prefs,
                user = state.user,
                isBiometricAvailable = state.isBiometricAvailable,
                isBiometricEnabled = state.isBiometricEnabled,
                needsBiometricEnroll = state.needsBiometricEnroll,
                biometricStatusText = state.biometricStatusText,
                onToggleBiometric = onToggleBiometric,
                onOpenBiometricSettings = onOpenBiometricSettings,
                onDismiss = onDismiss,
                onSave = onSavePrefs,
                onExportAll = onExportAll,
                onImportAll = onImportAll,
                onSyncNow = onSyncNow,
                onOpenLogin = onOpenLogin
            )

            ActiveSheet.Sound -> SoundSheetContent(
                activeSound = state.activeSound,
                volume = state.prefs.soundVolume,
                onSelectSound = onSelectSound,
                onVolumeChange = onVolumeChange
            )

            ActiveSheet.Templates -> TemplatesSheetContent(
                onPickTemplate = onPickTemplate
            )

            ActiveSheet.ColorPicker -> state.selectedNote?.let { note ->
                ColorPickerSheetContent(
                    currentColor = note.color,
                    onPickColor = onPickColor
                )
            }

            ActiveSheet.NoteMore -> state.selectedNote?.let { note ->
                NoteMoreSheetContent(
                    note = note,
                    isUnlocked = note.id in state.unlockedIds,
                    hasReminder = note.id in state.reminders,
                    onExportCurrent = onExportCurrent,
                    onToggleNoteType = onToggleNoteType,
                    onDuplicate = onDuplicateNote,
                    onRequestReminder = { onRequestReminder(note) },
                    onRequestLock = { onRequestLock(note.id) },
                    onRequestUnlock = { onRequestUnlock(note.id) },
                    onRelock = onRelock,
                    onRemoveLock = onRemoveLock,
                    onTrash = onTrashNote,
                    onRestore = onRestoreNote,
                    onDeleteForever = { onRequestDeleteForever(note) }
                )
            }

            ActiveSheet.AiAssistant -> AiAssistantSheetContent(
                onRunAction = onRunAiAction
            )
        }
    }
}

@Composable
private fun SettingsSheetContent(
    initialPrefs: UserPrefs,
    user: SupabaseUser?,
    isBiometricAvailable: Boolean,
    isBiometricEnabled: Boolean,
    needsBiometricEnroll: Boolean,
    biometricStatusText: String,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (UserPrefs) -> Unit,
    onExportAll: () -> Unit,
    onImportAll: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenLogin: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    var draft by remember(initialPrefs) { mutableStateOf(initialPrefs) }
    val dirty = draft != initialPrefs

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Text(
            text = "Tampilan & cadangan",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Newsreader,
                fontSize = 24.sp,
                color = palette.ink
            ),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        SheetLabel("TEMA")
        SegmentedRow(
            options = AppThemeMode.entries.map { it to it.label },
            selected = draft.theme,
            onSelect = { draft = draft.copy(theme = it) }
        )

        SheetLabel("SUASANA")
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp)
        ) {
            MoodHue.entries.forEach { mood ->
                val selected = draft.hue == mood.hue
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { draft = draft.copy(hue = mood.hue) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(moodSwatchColor(mood))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) palette.accent else palette.hairline,
                                shape = CircleShape
                            )
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = mood.label,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (selected) palette.ink else palette.ink2,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }

        SheetLabel("HURUF CATATAN")
        SegmentedRow(
            options = NoteFont.entries.map { it to it.label },
            selected = draft.font,
            onSelect = { draft = draft.copy(font = it) }
        )

        SheetLabel("UKURAN HURUF")
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { draft = draft.copy(fontSize = (draft.fontSize - 1).coerceAtLeast(14)) }
                ) {
                    Text("A−", fontWeight = FontWeight.SemiBold, color = palette.ink)
                }
                Text(
                    text = draft.fontSize.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = Newsreader,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { draft = draft.copy(fontSize = (draft.fontSize + 1).coerceAtMost(24)) }
                ) {
                    Text("A+", fontWeight = FontWeight.SemiBold, color = palette.ink)
                }
            }
        }

        SheetLabel("KEAMANAN & SIDIK JARI")
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isBiometricAvailable) {
                            onToggleBiometric(!isBiometricEnabled)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.accentSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buka dengan sidik jari",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = palette.ink,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = biometricStatusText,
                            style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isBiometricAvailable && isBiometricEnabled,
                        enabled = isBiometricAvailable,
                        onCheckedChange = onToggleBiometric,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.accentInk,
                            checkedTrackColor = palette.accent
                        ),
                        modifier = Modifier.testTag("settings_biometric_switch")
                    )
                }
                if (needsBiometricEnroll) {
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(
                        Icons.Outlined.Fingerprint,
                        "Daftarkan sidik jari di Setelan HP",
                        onClick = onOpenBiometricSettings
                    )
                }
            }
        }
        Text(
            text = "Kunci catatan lewat tombol ⋮ di dalam catatan → Kunci dengan PIN.",
            style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2),
            modifier = Modifier.padding(start = 4.dp, top = 6.dp)
        )

        SheetLabel("SINKRONISASI SUPABASE")
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (user != null) {
                    SheetActionRow(Icons.Outlined.CloudSync, "Sinkronkan sekarang (${user.displayName})", onClick = onSyncNow)
                } else {
                    SheetActionRow(Icons.Outlined.CloudSync, "Hubungkan akun Google", onClick = onOpenLogin)
                }
            }
        }

        SheetLabel("CADANGAN")
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SheetActionRow(Icons.Outlined.Download, "Ekspor semua (.json)", onClick = onExportAll)
                HorizontalDivider(color = palette.hairline)
                SheetActionRow(Icons.Outlined.Upload, "Impor dari cadangan", onClick = onImportAll)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Batal", color = palette.ink)
            }
            Button(
                onClick = { onSave(draft) },
                enabled = dirty,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.accentInk
                ),
                modifier = Modifier.weight(1.5f).height(48.dp).testTag("settings_save_button")
            ) {
                Text("Simpan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun <T> SegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = palette.surface2,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) palette.accent else Color.Transparent)
                        .clickable { onSelect(value) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (isSelected) palette.accentInk else palette.ink2,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundSheetContent(
    activeSound: AmbientSound,
    volume: Float,
    onSelectSound: (AmbientSound) -> Unit,
    onVolumeChange: (Float, Boolean) -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    var sliderVal by remember(volume) { mutableFloatStateOf(volume) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Suara tenang",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Newsreader,
                fontSize = 24.sp,
                color = palette.ink
            )
        )
        Text(
            text = "Latar audio lembut untuk menemani fokus menulismu.",
            style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2),
            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                AmbientSound.entries.forEachIndexed { idx, sound ->
                    if (idx > 0) HorizontalDivider(color = palette.hairline)
                    val selected = activeSound == sound
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .background(if (selected) palette.accentSoft else Color.Transparent)
                            .clickable { onSelectSound(sound) }
                            .padding(horizontal = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) palette.accent else palette.surface)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = if (selected) palette.accentInk else palette.ink2,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = sound.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (selected) palette.ink else palette.ink2,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                        }
                    }
                }
            }
        }
        SheetLabel("VOLUME")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Slider(
                value = sliderVal,
                onValueChange = {
                    sliderVal = it
                    onVolumeChange(it, false)
                },
                onValueChangeFinished = {
                    onVolumeChange(sliderVal, true)
                },
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.line
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(sliderVal * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = palette.ink2,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.width(46.dp)
            )
        }
    }
}

@Composable
private fun TemplatesSheetContent(onPickTemplate: (NoteTemplate) -> Unit) {
    val palette = LocalTeduhColors.current.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Mulai dari templat",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Newsreader,
                fontSize = 24.sp,
                color = palette.ink
            )
        )
        Text(
            text = "Format siap pakai untuk jurnal, rencana, atau halaman HTML5.",
            style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2),
            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Templates.all.forEachIndexed { idx, tpl ->
                    if (idx > 0) HorizontalDivider(color = palette.hairline)
                    SheetActionRow(
                        icon = if (tpl.type == NoteType.HTML) Icons.Outlined.Code else Icons.Outlined.DashboardCustomize,
                        label = tpl.name,
                        onClick = { onPickTemplate(tpl) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiAssistantSheetContent(onRunAction: (AiAction) -> Unit) {
    val palette = LocalTeduhColors.current.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentSoft)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = "Asisten AI Gemini",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Newsreader,
                        fontSize = 23.sp,
                        color = palette.ink
                    )
                )
                Text(
                    text = "Pilih tindakan cerdas untuk catatan ini.",
                    style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                AiAction.entries.forEachIndexed { idx, action ->
                    if (idx > 0) HorizontalDivider(color = palette.hairline)
                    val icon = when (action) {
                        AiAction.SUMMARIZE -> Icons.Outlined.AutoAwesome
                        AiAction.PROOFREAD -> Icons.Outlined.Edit
                        AiAction.EXTRACT_TASKS -> Icons.Outlined.CheckBox
                        AiAction.SUGGEST_TITLE_TAGS -> Icons.Outlined.Tag
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRunAction(action) }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.accentSoft)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = palette.ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = action.description,
                                style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPickerSheetContent(
    currentColor: NoteColor,
    onPickColor: (NoteColor) -> Unit
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "Warna catatan",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Newsreader,
                fontSize = 24.sp,
                color = palette.ink
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            NoteColor.entries.forEach { color ->
                val selected = color == currentColor
                val swatch = if (color == NoteColor.NONE) palette.surface2 else noteAccentBar(color, teduh.isDark, palette.accent)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable { onPickColor(color) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) palette.accent else palette.line,
                                shape = CircleShape
                            )
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = color.label,
                                tint = if (color == NoteColor.NONE) palette.ink else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = color.label.substringBefore(' '),
                        style = MaterialTheme.typography.bodySmall.copy(color = palette.ink2)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteMoreSheetContent(
    note: Note,
    isUnlocked: Boolean,
    hasReminder: Boolean,
    onExportCurrent: () -> Unit,
    onToggleNoteType: () -> Unit,
    onDuplicate: () -> Unit,
    onRequestReminder: () -> Unit,
    onRequestLock: () -> Unit,
    onRequestUnlock: () -> Unit,
    onRelock: () -> Unit,
    onRemoveLock: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val palette = LocalTeduhColors.current.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Opsi catatan",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Newsreader,
                fontSize = 23.sp,
                color = palette.ink
            )
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface2,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (note.isTrashed) {
                    SheetActionRow(Icons.Outlined.Restore, "Pulihkan", onClick = onRestore)
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(Icons.Outlined.DeleteOutline, "Hapus permanen", onClick = onDeleteForever, tint = palette.danger)
                } else {
                    SheetActionRow(
                        Icons.Outlined.Alarm,
                        if (hasReminder) "Ubah pengingat" else "Atur pengingat",
                        onClick = onRequestReminder
                    )
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(
                        Icons.Outlined.Download,
                        if (note.type == NoteType.HTML) "Simpan sebagai berkas (.html)" else "Ekspor (.md)",
                        onClick = onExportCurrent
                    )
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(
                        Icons.Outlined.Code,
                        if (note.type == NoteType.HTML) "Ubah ke catatan Markdown" else "Ubah ke halaman HTML5",
                        onClick = onToggleNoteType
                    )
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(Icons.Outlined.Description, "Duplikat", onClick = onDuplicate)
                    HorizontalDivider(color = palette.hairline)
                    if (note.isLocked) {
                        if (isUnlocked) {
                            SheetActionRow(Icons.Outlined.Lock, "Tutup kunci sekarang", onClick = onRelock)
                            HorizontalDivider(color = palette.hairline)
                            SheetActionRow(Icons.Outlined.LockOpen, "Lepas kunci", onClick = onRemoveLock)
                        } else {
                            SheetActionRow(Icons.Outlined.LockOpen, "Buka dengan PIN", onClick = onRequestUnlock)
                        }
                    } else {
                        SheetActionRow(Icons.Outlined.Lock, "Kunci dengan PIN", onClick = onRequestLock)
                    }
                    HorizontalDivider(color = palette.hairline)
                    SheetActionRow(Icons.Outlined.DeleteOutline, "Pindahkan ke Sampah", onClick = onTrash, tint = palette.danger)
                }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    val palette = LocalTeduhColors.current.palette
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            color = palette.ink2,
            letterSpacing = 1.1.sp
        ),
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val palette = LocalTeduhColors.current.palette
    val iconTint = tint ?: palette.accent
    val badgeBg = if (tint != null) tint.copy(alpha = 0.12f) else palette.accentSoft
    val textTint = tint ?: palette.ink
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(badgeBg)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = textTint,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
fun TeduhDialogs(
    dialog: ActiveDialog?,
    folders: List<String>,
    selectedCount: Int,
    canBiometricUnlock: (String) -> Boolean,
    isBiometricReady: Boolean,
    getPinHint: (String) -> String,
    onDismiss: () -> Unit,
    onCreateFolder: (name: String, assignNoteId: String?) -> Unit,
    onRenameFolder: (oldName: String, newName: String) -> Unit,
    onDeleteFolder: (name: String) -> Unit,
    onMoveSelectedToFolder: (folder: String) -> Unit,
    onSetReminder: (noteId: String, triggerAtMs: Long) -> Unit,
    onClearReminder: (noteId: String) -> Unit,
    onLockNote: (noteId: String, pin: String, hint: String) -> Unit,
    onUnlockNote: (noteId: String, pin: String, onError: (String) -> Unit) -> Unit,
    onBiometricUnlock: (noteId: String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onDeleteSelectedForever: () -> Unit,
    onEmptyTrash: () -> Unit,
    onLogout: () -> Unit
) {
    val active = dialog ?: return
    val palette = LocalTeduhColors.current.palette

    when (active) {
        ActiveDialog.NewFolder, is ActiveDialog.AddFolderForNote -> {
            var name by remember { mutableStateOf("") }
            var error by remember { mutableStateOf("") }
            val assignId = (active as? ActiveDialog.AddFolderForNote)?.noteId
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Folder baru", color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; error = "" },
                            placeholder = { Text("Nama folder") },
                            singleLine = true,
                            isError = error.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error.isNotEmpty()) Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = name.trim()
                            when {
                                trimmed.isEmpty() -> error = "Isi nama folder."
                                trimmed.length > 40 -> error = "Maksimal 40 huruf."
                                else -> onCreateFolder(trimmed, assignId)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Buat", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.RenameFolder -> {
            var name by remember(active.oldName) { mutableStateOf(active.oldName) }
            var error by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Ubah nama folder", color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; error = "" },
                            placeholder = { Text("Nama folder baru") },
                            singleLine = true,
                            isError = error.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error.isNotEmpty()) Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = name.trim()
                            when {
                                trimmed.isEmpty() -> error = "Isi nama folder."
                                trimmed.length > 40 -> error = "Maksimal 40 huruf."
                                else -> onRenameFolder(active.oldName, trimmed)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Simpan", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.ConfirmDeleteFolder -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Hapus folder “${active.name}”?", color = palette.ink) },
                text = {
                    Text(
                        "Catatan di dalamnya tidak dihapus — hanya dilepas dari folder ini.",
                        color = palette.ink2
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onDeleteFolder(active.name) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Hapus", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        ActiveDialog.MoveSelectedToFolder -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Pindahkan $selectedCount catatan", color = palette.ink) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SheetActionRow(Icons.Outlined.Folder, "Tanpa folder", onClick = {
                            onMoveSelectedToFolder("")
                        })
                        folders.forEach { folder ->
                            HorizontalDivider(color = palette.hairline)
                            SheetActionRow(Icons.Outlined.Folder, folder, onClick = {
                                onMoveSelectedToFolder(folder)
                            })
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.ReminderPicker -> {
            val fmt = remember {
                SimpleDateFormat("EEE, d MMM · HH.mm", Locale.forLanguageTag("id-ID"))
            }
            val now = System.currentTimeMillis()
            val tomorrowMorning = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val tomorrowEvening = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 20)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val presets = listOf(
                "30 menit lagi" to (now + 30 * 60_000L),
                "1 jam lagi" to (now + 60 * 60_000L),
                "Besok pagi · 08.00" to tomorrowMorning,
                "Besok malam · 20.00" to tomorrowEvening
            )
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Pengingat catatan", color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (active.currentTriggerMs != null) {
                            Text(
                                text = "Saat ini: ${fmt.format(Date(active.currentTriggerMs))}",
                                style = MaterialTheme.typography.bodySmall.copy(color = palette.accent),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        presets.forEachIndexed { idx, (label, ts) ->
                            if (idx > 0) HorizontalDivider(color = palette.hairline)
                            SheetActionRow(Icons.Outlined.Alarm, label, onClick = {
                                onSetReminder(active.noteId, ts)
                            })
                        }
                        if (active.currentTriggerMs != null) {
                            HorizontalDivider(color = palette.hairline)
                            SheetActionRow(
                                Icons.Outlined.DeleteOutline,
                                "Hapus pengingat",
                                onClick = { onClearReminder(active.noteId) },
                                tint = palette.danger
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.LockNote -> {
            var pin1 by remember { mutableStateOf("") }
            var pin2 by remember { mutableStateOf("") }
            var hint by remember { mutableStateOf("") }
            var error by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Kunci catatan", color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Isi catatan dienkripsi dengan AES-256-GCM. PIN tidak tersimpan dan tidak bisa dipulihkan.",
                            color = palette.ink2,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = pin1,
                            onValueChange = { pin1 = it; error = "" },
                            placeholder = { Text("PIN (min. 4 angka)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pin2,
                            onValueChange = { pin2 = it; error = "" },
                            placeholder = { Text("Ulangi PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = hint,
                            onValueChange = { hint = it.take(80) },
                            placeholder = { Text("Petunjuk PIN (opsional, tidak rahasia)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isBiometricReady) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Sidik jari otomatis aktif untuk membuka catatan ini.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = palette.ink)
                                )
                            }
                        }
                        if (error.isNotEmpty()) Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            when {
                                pin1.trim().length < 4 -> error = "PIN minimal 4 karakter."
                                pin1.trim() != pin2.trim() -> error = "PIN tidak sama."
                                else -> onLockNote(active.noteId, pin1.trim(), hint.trim())
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Kunci", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.UnlockNote -> {
            var pin by remember { mutableStateOf("") }
            var error by remember { mutableStateOf("") }
            val hintText = remember(active.noteId) { getPinHint(active.noteId) }
            val hasBio = remember(active.noteId) { canBiometricUnlock(active.noteId) }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Masukkan PIN", color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hintText.isNotBlank()) {
                            Text(
                                text = "Petunjuk: $hintText",
                                color = palette.accent,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it; error = "" },
                            placeholder = { Text("PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = error.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error.isNotEmpty()) Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                        if (hasBio) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onBiometricUnlock(active.noteId)
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gunakan Sidik Jari", color = palette.ink, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (pin.trim().isEmpty()) {
                                error = "Isi PIN."
                            } else {
                                onUnlockNote(active.noteId, pin.trim()) { msg -> error = msg }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Buka", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is ActiveDialog.ConfirmDeleteForever -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Hapus permanen?", color = palette.ink) },
                text = {
                    Text(
                        "“${active.title.ifBlank { "Tanpa judul" }}” tidak bisa dikembalikan.",
                        color = palette.ink2
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onDeleteForever(active.noteId) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Hapus", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        ActiveDialog.ConfirmDeleteSelectedForever -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Hapus $selectedCount catatan permanen?", color = palette.ink) },
                text = { Text("Catatan yang dipilih tidak bisa dikembalikan.", color = palette.ink2) },
                confirmButton = {
                    Button(
                        onClick = onDeleteSelectedForever,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Hapus", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        ActiveDialog.ConfirmEmptyTrash -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Kosongkan Sampah?", color = palette.ink) },
                text = { Text("Semua catatan di Sampah dihapus permanen.", color = palette.ink2) },
                confirmButton = {
                    Button(
                        onClick = onEmptyTrash,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Kosongkan", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        ActiveDialog.ConfirmLogout -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.surface,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Keluar dari Teduh?", color = palette.ink) },
                text = { Text("Catatanmu tetap aman di akun Supabase kamu.", color = palette.ink2) },
                confirmButton = {
                    Button(
                        onClick = onLogout,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Keluar", style = MaterialTheme.typography.labelLarge) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("Batal", color = palette.ink2, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    }
}
