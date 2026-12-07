package ru.campus.roomnoteslab.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// Четвёртая ТЕХНИЧЕСКАЯ таблица для правильной связи M:N между notes и tags.
@Entity(
    tableName = "note_tags",
    primaryKeys = ["noteId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = NoteEntity::class, parentColumns = ["id"],
            childColumns = ["noteId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"],
            childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["tagId"])]
)
data class NoteTagCrossRef(val noteId: Long, val tagId: Long)
