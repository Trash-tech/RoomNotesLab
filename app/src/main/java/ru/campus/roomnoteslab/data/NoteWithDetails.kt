package ru.campus.roomnoteslab.data

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class NoteWithDetails(
    @Embedded val note: NoteEntity,
    // 1:N: одна заметка -> несколько комментариев.
    @Relation(parentColumn = "id", entityColumn = "noteId")
    val comments: List<CommentEntity>,
    // M:N: заметка <-> теги через отдельную junction-таблицу note_tags.
    @Relation(
        parentColumn = "id", entityColumn = "id",
        associateBy = Junction(
            value = NoteTagCrossRef::class,
            parentColumn = "noteId", entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)
