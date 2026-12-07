package ru.campus.roomnoteslab.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Transaction
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeAllDetailed(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun observeNote(noteId: Long): Flow<NoteWithDetails?>

    @Insert suspend fun insertNote(note: NoteEntity): Long
    @Update suspend fun updateNote(note: NoteEntity)
    @Delete suspend fun deleteNote(note: NoteEntity)

    @Insert suspend fun insertComment(comment: CommentEntity): Long
    @Delete suspend fun deleteComment(comment: CommentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findTag(name: String): TagEntity?

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    suspend fun allTags(): List<TagEntity>

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT COUNT(*) FROM note_tags WHERE tagId = :tagId")
    suspend fun countNotesForTag(tagId: Long): Int

    @Delete suspend fun deleteTag(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLink(link: NoteTagCrossRef)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId AND tagId = :tagId")
    suspend fun unlink(noteId: Long, tagId: Long)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun clearLinks(noteId: Long)

    @Transaction
    suspend fun setTags(noteId: Long, tagIds: List<Long>) {
        clearLinks(noteId)
        tagIds.forEach { insertLink(NoteTagCrossRef(noteId, it)) }
    }
}
