package ru.campus.roomnoteslab

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.campus.roomnoteslab.data.*

// Запуск: Android Studio -> правый клик на RoomRelationsTest -> Run.
@RunWith(AndroidJUnit4::class)
class RoomRelationsTest {
    @Test
    fun noteCommentsAndSharedTagsHaveCorrectRelations() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java).build()
        try {
            val dao = database.notesDao()
            val first = dao.insertNote(NoteEntity(title = "Первая", body = "A"))
            val second = dao.insertNote(NoteEntity(title = "Вторая", body = "B"))
            dao.insertComment(CommentEntity(noteId = first, text = "Комментарий 1"))
            dao.insertComment(CommentEntity(noteId = first, text = "Комментарий 2"))
            val sharedTag = dao.insertTag(TagEntity(name = "учёба"))
            val uniqueTag = dao.insertTag(TagEntity(name = "важное"))
            dao.insertLink(NoteTagCrossRef(first, sharedTag))
            dao.insertLink(NoteTagCrossRef(first, uniqueTag))
            dao.insertLink(NoteTagCrossRef(second, sharedTag))

            val a = dao.observeNote(first).first()!!
            val b = dao.observeNote(second).first()!!
            assertEquals(2, a.comments.size)        // 1:N
            assertEquals(0, b.comments.size)
            assertEquals(2, a.tags.size)            // N:M
            assertEquals(1, b.tags.size)
            assertEquals(sharedTag, b.tags.single().id)
            assertTrue(a.tags.any { it.id == sharedTag })

            dao.deleteNote(a.note)
            assertEquals(null, dao.observeNote(first).first())
            assertEquals(1, dao.observeNote(second).first()!!.tags.size)
        } finally {
            database.close()
        }
    }
}
