package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.MoodHue
import com.example.data.NoteColor

/**
 * Palette values crafted from Teduh's serene OKLCH-derived single-hue design system.
 * Supports all 5 moods: Embun (185), Hutan (150), Laut (235), Lavender (290), Senja (25).
 */
data class TeduhPalette(
    val bg: Color,
    val side: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val ink2: Color,
    val line: Color,
    val accent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val danger: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val orb1: Color,
    val orb2: Color
) {
    val hairline: Color get() = line.copy(alpha = 0.65f)
    val surfaceGlass: Color get() = surface.copy(alpha = 0.90f)
    val accentGlow: Color get() = accent.copy(alpha = 0.14f)
}

fun paletteFor(hue: Int, dark: Boolean): TeduhPalette = when (MoodHue.fromHue(hue)) {
    MoodHue.EMBUN -> if (!dark) TeduhPalette(
        bg = Color(0xFFEDF3F3),
        side = Color(0xFFE1ECEC),
        surface = Color(0xFFF8FBFB),
        surface2 = Color(0xFFEFF5F5),
        ink = Color(0xFF0E1A1B),
        ink2 = Color(0xFF314648),
        line = Color(0xFFD2DFDF),
        accent = Color(0xFF175C62),
        accentInk = Color(0xFFF7FCFC),
        accentSoft = Color(0xFFD5E9EA),
        danger = Color(0xFFA62C1E),
        heroStart = Color(0xFF205A61),
        heroEnd = Color(0xFF143C4A),
        orb1 = Color(0xFF88CED3),
        orb2 = Color(0xFF9AC6E6)
    ) else TeduhPalette(
        bg = Color(0xFF131919),
        side = Color(0xFF0E1314),
        surface = Color(0xFF1B2324),
        surface2 = Color(0xFF161D1E),
        ink = Color(0xFFF2F7F7),
        ink2 = Color(0xFFBCD0D0),
        line = Color(0xFF2B393A),
        accent = Color(0xFF7DD4DA),
        accentInk = Color(0xFF0C1D1F),
        accentSoft = Color(0xFF213C3F),
        danger = Color(0xFFF29182),
        heroStart = Color(0xFF1D4F55),
        heroEnd = Color(0xFF10303B),
        orb1 = Color(0xFF2E6B70),
        orb2 = Color(0xFF335975)
    )

    MoodHue.HUTAN -> if (!dark) TeduhPalette(
        bg = Color(0xFFECF3EF),
        side = Color(0xFFDFECE4),
        surface = Color(0xFFF7FBF8),
        surface2 = Color(0xFFEEF5F0),
        ink = Color(0xFF0E1C14),
        ink2 = Color(0xFF304638),
        line = Color(0xFFD0DFD5),
        accent = Color(0xFF1F613E),
        accentInk = Color(0xFFF7FCF9),
        accentSoft = Color(0xFFD6EADF),
        danger = Color(0xFFA62C1E),
        heroStart = Color(0xFF255C3E),
        heroEnd = Color(0xFF163D36),
        orb1 = Color(0xFF92CFB0),
        orb2 = Color(0xFF98CDD0)
    ) else TeduhPalette(
        bg = Color(0xFF121915),
        side = Color(0xFF0E1410),
        surface = Color(0xFF1A231E),
        surface2 = Color(0xFF161E19),
        ink = Color(0xFFF1F7F3),
        ink2 = Color(0xFFB8CEBF),
        line = Color(0xFF2A3B31),
        accent = Color(0xFF83D7A9),
        accentInk = Color(0xFF0C1F15),
        accentSoft = Color(0xFF203D2D),
        danger = Color(0xFFF29182),
        heroStart = Color(0xFF215238),
        heroEnd = Color(0xFF11312B),
        orb1 = Color(0xFF2E6E4C),
        orb2 = Color(0xFF2E6666)
    )

    MoodHue.LAUT -> if (!dark) TeduhPalette(
        bg = Color(0xFFEEF1F7),
        side = Color(0xFFE1E7F2),
        surface = Color(0xFFF8FAFC),
        surface2 = Color(0xFFEFF3F9),
        ink = Color(0xFF101926),
        ink2 = Color(0xFF344257),
        line = Color(0xFFD3DCEB),
        accent = Color(0xFF244E8A),
        accentInk = Color(0xFFF7FAFE),
        accentSoft = Color(0xFFD9E4F5),
        danger = Color(0xFFA62C1E),
        heroStart = Color(0xFF264878),
        heroEnd = Color(0xFF1D2F59),
        orb1 = Color(0xFF9CBBE6),
        orb2 = Color(0xFFB9B2E6)
    ) else TeduhPalette(
        bg = Color(0xFF13161E),
        side = Color(0xFF0F1219),
        surface = Color(0xFF1B202B),
        surface2 = Color(0xFF161B24),
        ink = Color(0xFFF1F4FA),
        ink2 = Color(0xFFBCC7DD),
        line = Color(0xFF2C3445),
        accent = Color(0xFF95BFF8),
        accentInk = Color(0xFF0E1A2B),
        accentSoft = Color(0xFF23334D),
        danger = Color(0xFFF29182),
        heroStart = Color(0xFF22406A),
        heroEnd = Color(0xFF172647),
        orb1 = Color(0xFF355687),
        orb2 = Color(0xFF494378)
    )

    MoodHue.LAVENDER -> if (!dark) TeduhPalette(
        bg = Color(0xFFF2EFF6),
        side = Color(0xFFE8E2F0),
        surface = Color(0xFFFAF8FC),
        surface2 = Color(0xFFF3F0F8),
        ink = Color(0xFF181122),
        ink2 = Color(0xFF413750),
        line = Color(0xFFDBD2E8),
        accent = Color(0xFF573B7D),
        accentInk = Color(0xFFFBF9FD),
        accentSoft = Color(0xFFE4DAF2),
        danger = Color(0xFFA62C1E),
        heroStart = Color(0xFF543C75),
        heroEnd = Color(0xFF3A2756),
        orb1 = Color(0xFFC5B1E0),
        orb2 = Color(0xFFE0B4D3)
    ) else TeduhPalette(
        bg = Color(0xFF16131B),
        side = Color(0xFF110E16),
        surface = Color(0xFF201C27),
        surface2 = Color(0xFF1B1721),
        ink = Color(0xFFF5F0FA),
        ink2 = Color(0xFFC8BCD9),
        line = Color(0xFF342C41),
        accent = Color(0xFFCEABF6),
        accentInk = Color(0xFF1D112E),
        accentSoft = Color(0xFF342647),
        danger = Color(0xFFF29182),
        heroStart = Color(0xFF4B3569),
        heroEnd = Color(0xFF2F1F47),
        orb1 = Color(0xFF594078),
        orb2 = Color(0xFF704260)
    )

    MoodHue.SENJA -> if (!dark) TeduhPalette(
        bg = Color(0xFFF6F0EB),
        side = Color(0xFFEDE3DB),
        surface = Color(0xFFFCF9F6),
        surface2 = Color(0xFFF5EFEA),
        ink = Color(0xFF1F1610),
        ink2 = Color(0xFF4D3C31),
        line = Color(0xFFE2D4C9),
        accent = Color(0xFF8B431F),
        accentInk = Color(0xFFFFFAF6),
        accentSoft = Color(0xFFF0DCD0),
        danger = Color(0xFFA62C1E),
        heroStart = Color(0xFF7C4124),
        heroEnd = Color(0xFF53281D),
        orb1 = Color(0xFFE8BA9E),
        orb2 = Color(0xFFE6C89B)
    ) else TeduhPalette(
        bg = Color(0xFF191411),
        side = Color(0xFF140F0D),
        surface = Color(0xFF241D18),
        surface2 = Color(0xFF1E1814),
        ink = Color(0xFFF9F2EC),
        ink2 = Color(0xFFD4C0B1),
        line = Color(0xFF3A2E26),
        accent = Color(0xFFF0B08B),
        accentInk = Color(0xFF261309),
        accentSoft = Color(0xFF40291D),
        danger = Color(0xFFF29182),
        heroStart = Color(0xFF6F3A20),
        heroEnd = Color(0xFF442118),
        orb1 = Color(0xFF784B32),
        orb2 = Color(0xFF735A36)
    )
}

fun noteTintBg(color: NoteColor, dark: Boolean, defaultSurface: Color): Color = when (color) {
    NoteColor.NONE -> defaultSurface
    NoteColor.SAGE -> if (dark) Color(0xFF1E2D24) else Color(0xFFE5F1E9)
    NoteColor.SKY -> if (dark) Color(0xFF1C2938) else Color(0xFFE3EEF9)
    NoteColor.SAND -> if (dark) Color(0xFF2E271C) else Color(0xFFF6EFE0)
    NoteColor.ROSE -> if (dark) Color(0xFF322026) else Color(0xFFF8E7EC)
    NoteColor.LILAC -> if (dark) Color(0xFF282034) else Color(0xFFEEE8F7)
}

fun noteEditorTintBg(color: NoteColor, dark: Boolean, defaultSurface: Color): Color = when (color) {
    NoteColor.NONE -> defaultSurface
    NoteColor.SAGE -> if (dark) Color(0xFF1B2921) else Color(0xFFEDF6F0)
    NoteColor.SKY -> if (dark) Color(0xFF1A2533) else Color(0xFFECF3FB)
    NoteColor.SAND -> if (dark) Color(0xFF292319) else Color(0xFFFAF4E8)
    NoteColor.ROSE -> if (dark) Color(0xFF2D1D22) else Color(0xFFFBF0F3)
    NoteColor.LILAC -> if (dark) Color(0xFF241D2F) else Color(0xFFF3EFFA)
}

fun noteAccentBar(color: NoteColor, dark: Boolean, defaultBar: Color): Color = when (color) {
    NoteColor.NONE -> defaultBar
    NoteColor.SAGE -> if (dark) Color(0xFF69BA8B) else Color(0xFF4CA06F)
    NoteColor.SKY -> if (dark) Color(0xFF6BA6E8) else Color(0xFF4989D4)
    NoteColor.SAND -> if (dark) Color(0xFFD6AE63) else Color(0xFFC2923E)
    NoteColor.ROSE -> if (dark) Color(0xFFDF859D) else Color(0xFFC9627E)
    NoteColor.LILAC -> if (dark) Color(0xFFB38EE3) else Color(0xFF9167C9)
}

fun moodSwatchColor(mood: MoodHue): Color = when (mood) {
    MoodHue.EMBUN -> Color(0xFF2E8B94)
    MoodHue.HUTAN -> Color(0xFF398C60)
    MoodHue.LAUT -> Color(0xFF4573B8)
    MoodHue.LAVENDER -> Color(0xFF7F5EB0)
    MoodHue.SENJA -> Color(0xFFBE693D)
}
