package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteType
import com.example.data.local.PrefsStore
import com.example.data.local.TeduhDatabase
import com.example.data.remote.SupabaseAuthClient
import com.example.data.remote.SupabaseRestClient
import com.example.data.repository.NoteRepository
import com.example.reminder.NoteReminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TeduhRepoAndSyncTest {
    private lateinit var db: TeduhDatabase
    private lateinit var prefsStore: PrefsStore
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TeduhDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsStore = PrefsStore(context)
        val http = OkHttpClient()
        repository = NoteRepository(
            dao = db.teduhDao(),
            prefsStore = prefsStore,
            authClient = SupabaseAuthClient(http),
            restClient = SupabaseRestClient(http)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun folderRenameAndDelete_updateAllNotesCorrectly() = runTest {
        val n1 = Note(id = "n1", title = "A", body = "Isi A", folder = "Kerja")
        val n2 = Note(id = "n2", title = "B", body = "Isi B", folder = "Kerja")
        val n3 = Note(id = "n3", title = "C", body = "Isi C", folder = "Pribadi")
        repository.saveNoteLocal(n1)
        repository.saveNoteLocal(n2)
        repository.saveNoteLocal(n3)

        val renamed = repository.renameFolder("Kerja", "Proyek")
        assertTrue(renamed)
        val afterRename = repository.notesFlow.first()
        assertEquals("Proyek", afterRename.first { it.id == "n1" }.folder)
        assertEquals("Proyek", afterRename.first { it.id == "n2" }.folder)
        assertEquals("Pribadi", afterRename.first { it.id == "n3" }.folder)

        repository.deleteFolder("Proyek")
        val afterDelete = repository.notesFlow.first()
        assertEquals("", afterDelete.first { it.id == "n1" }.folder)
        assertEquals("", afterDelete.first { it.id == "n2" }.folder)
        assertEquals("Pribadi", afterDelete.first { it.id == "n3" }.folder)
    }

    @Test
    fun batchOperations_pinMoveAndTrash() = runTest {
        repository.saveNoteLocal(Note(id = "b1", title = "Satu", body = "1"))
        repository.saveNoteLocal(Note(id = "b2", title = "Dua", body = "2"))

        repository.setPinnedBatch(listOf("b1", "b2"), true)
        repository.moveFolderBatch(listOf("b1"), "Arsip")
        repository.setTrashedBatch(listOf("b2"), 123456L)

        val notes = repository.notesFlow.first().associateBy { it.id }
        assertTrue(notes["b1"]!!.pinned)
        assertEquals("Arsip", notes["b1"]!!.folder)
        assertEquals(0L, notes["b1"]!!.trashed)
        assertTrue(notes["b2"]!!.isTrashed)
    }

    @Test
    fun exportAndImportBackupJson_roundTripsNotes() = runTest {
        val original = Note(
            id = "11111111-1111-1111-1111-111111111111",
            title = "Catatan Ekspor",
            body = "Halo dunia dari Teduh",
            folder = "Jurnal",
            tags = listOf("harian", "refleksi"),
            color = NoteColor.SAGE,
            type = NoteType.MD,
            pinned = true
        )
        repository.saveNoteLocal(original)
        val json = repository.exportBackupJson()
        repository.deleteNoteForever(original.id)
        assertTrue(repository.notesFlow.first().isEmpty())

        val imported = repository.importBackupJson(json)
        assertTrue(imported.isSuccess)
        assertEquals(1, imported.getOrNull())

        val restored = repository.notesFlow.first().single()
        assertEquals("Catatan Ekspor", restored.title)
        assertEquals("Halo dunia dari Teduh", restored.body)
        assertEquals("Jurnal", restored.folder)
        assertEquals(listOf("harian", "refleksi"), restored.tags)
        assertEquals(NoteColor.SAGE, restored.color)
        assertTrue(restored.pinned)
    }

    @Test
    fun isoDateFormattingAndParsing_handlesSupabaseMicroseconds() {
        val epoch = 1_760_000_000_123L
        val iso = SupabaseRestClient.formatIso(epoch)
        assertEquals(epoch, SupabaseRestClient.parseIso(iso))

        val microIso = "2026-05-10T12:30:45.123456+00:00"
        val parsed = SupabaseRestClient.parseIso(microIso)
        assertTrue(parsed > 0L)
        assertEquals(0L, SupabaseRestClient.parseIso("bukan-tanggal"))
    }

    @Test
    fun signOut_wipesAllPerAccountNotesFoldersRemindersAndOwnerState() = runTest {
        prefsStore.lastUserId = "user-a"
        prefsStore.isSeeded = true
        prefsStore.saveReminder(
            NoteReminder(noteId = "u1", title = "Rahasia A", triggerAtMs = 999_999L)
        )
        repository.saveNoteLocal(Note(id = "u1", title = "Rahasia A", body = "Isi A", folder = "Pribadi A"))
        assertEquals(1, repository.notesFlow.first().size)
        assertTrue(repository.foldersFlow.first().contains("Pribadi A"))

        repository.signOut()

        assertTrue(repository.notesFlow.first().isEmpty())
        assertTrue(repository.foldersFlow.first().isEmpty())
        assertTrue(prefsStore.loadReminders().isEmpty())
        assertFalse(prefsStore.isSeeded)
        assertNull(prefsStore.lastUserId)
    }
}
