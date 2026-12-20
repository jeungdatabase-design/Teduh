package com.example.data

enum class NoteColor(val key: String, val label: String) {
    NONE("none", "Polos"),
    SAGE("sage", "Hijau muda"),
    SKY("sky", "Biru langit"),
    SAND("sand", "Pasir"),
    ROSE("rose", "Mawar"),
    LILAC("lilac", "Lavender");

    companion object {
        fun fromKey(key: String?): NoteColor = entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class NoteType(val key: String) {
    MD("md"),
    HTML("html");

    companion object {
        fun fromKey(key: String?): NoteType = if (key == "html") HTML else MD
    }
}

enum class AppThemeMode(val key: String, val label: String) {
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap"),
    SYSTEM("system", "Otomatis");

    companion object {
        fun fromKey(key: String?): AppThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class NoteFont(val key: String, val label: String) {
    SANS("sans", "Modern"),
    SERIF("serif", "Buku"),
    MONO("mono", "Mesin tik");

    companion object {
        fun fromKey(key: String?): NoteFont = entries.firstOrNull { it.key == key } ?: SANS
    }
}

enum class SortMode(val key: String, val label: String) {
    UPD("upd", "Terakhir diubah"),
    CRE("cre", "Terbaru dibuat"),
    TTL("ttl", "Judul A–Z");

    companion object {
        fun fromKey(key: String?): SortMode = entries.firstOrNull { it.key == key } ?: UPD
    }
}

enum class MoodHue(val hue: Int, val label: String) {
    EMBUN(185, "Embun"),
    HUTAN(150, "Hutan"),
    LAUT(235, "Laut"),
    LAVENDER(290, "Lavender"),
    SENJA(25, "Senja");

    companion object {
        fun fromHue(hue: Int): MoodHue = entries.firstOrNull { it.hue == hue } ?: EMBUN
    }
}

enum class AmbientSound(val index: Int, val label: String) {
    OFF(-1, "Mati"),
    RAIN(0, "Hujan"),
    WAVES(1, "Ombak"),
    WIND(2, "Angin");

    companion object {
        fun fromIndex(index: Int): AmbientSound = entries.firstOrNull { it.index == index } ?: OFF
    }
}

data class NoteLock(
    val s: String,
    val iv: String,
    val ct: String
)

data class Note(
    val id: String,
    val title: String = "",
    val body: String = "",
    val folder: String = "",
    val tags: List<String> = emptyList(),
    val color: NoteColor = NoteColor.NONE,
    val type: NoteType = NoteType.MD,
    val pinned: Boolean = false,
    val created: Long = System.currentTimeMillis(),
    val updated: Long = System.currentTimeMillis(),
    val trashed: Long = 0L,
    val lock: NoteLock? = null
) {
    val isLocked: Boolean get() = lock != null
    val isTrashed: Boolean get() = trashed > 0L
}

data class UserPrefs(
    val theme: AppThemeMode = AppThemeMode.SYSTEM,
    val hue: Int = MoodHue.EMBUN.hue,
    val font: NoteFont = NoteFont.SANS,
    val fontSize: Int = 17,
    val sortBy: SortMode = SortMode.UPD,
    val soundVolume: Float = 0.7f
)

sealed interface NoteFilter {
    data object All : NoteFilter
    data object Pinned : NoteFilter
    data object Locked : NoteFilter
    data object Trash : NoteFilter
    data class Folder(val name: String) : NoteFilter
    data class Tag(val name: String) : NoteFilter
}

enum class SyncStatus(val label: String, val isWarning: Boolean = false) {
    LOCAL("Offline"),
    SAVING("Menyimpan…"),
    SAVED("Tersimpan"),
    SYNCING("Menyinkronkan…"),
    ERROR("Gagal sinkron", isWarning = true)
}

data class SupabaseUser(
    val id: String,
    val email: String = "",
    val fullName: String = ""
) {
    val displayName: String
        get() = fullName.ifBlank { email.ifBlank { "Akun" } }
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val user: SupabaseUser
)

data class NoteTemplate(
    val id: String,
    val name: String,
    val titleProvider: () -> String,
    val body: String,
    val type: NoteType = NoteType.MD
)
