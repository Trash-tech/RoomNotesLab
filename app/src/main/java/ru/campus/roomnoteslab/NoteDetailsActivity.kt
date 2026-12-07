package ru.campus.roomnoteslab

import android.app.AlertDialog
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.campus.roomnoteslab.data.CommentEntity
import ru.campus.roomnoteslab.data.NoteTagCrossRef
import ru.campus.roomnoteslab.data.NoteWithDetails
import ru.campus.roomnoteslab.data.NotesDatabase
import ru.campus.roomnoteslab.data.TagEntity
import ru.campus.roomnoteslab.databinding.ActivityNoteDetailsBinding
import ru.campus.roomnoteslab.databinding.ItemCommentBinding
import ru.campus.roomnoteslab.databinding.ItemTagBinding
import java.util.Locale

class NoteDetailsActivity : AppCompatActivity() {
    companion object { const val EXTRA_NOTE_ID = "note_id" }
    private lateinit var ui: ActivityNoteDetailsBinding
    private val dao by lazy { NotesDatabase.get(this).notesDao() }
    private var current: NoteWithDetails? = null
    private var noteId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityNoteDetailsBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitSystemBars()
        noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1)
        if (noteId <= 0) { finish(); return }
        ui.btnBack.setOnClickListener { finish() }
        ui.btnEditNote.setOnClickListener { editNote() }
        ui.btnDeleteNote.setOnClickListener { deleteNote() }
        ui.btnPinNote.setOnClickListener { togglePin() }
        ui.btnAddComment.setOnClickListener { createComment() }
        ui.btnNewTag.setOnClickListener { createTag() }
        ui.btnChooseTags.setOnClickListener { chooseTags() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeNote(noteId).collect { details ->
                    if (details == null) finish() else { current = details; render(details) }
                }
            }
        }
    }

    private fun render(details: NoteWithDetails) {
        ui.tvTitle.text = details.note.title
        ui.tvBody.text = details.note.body.ifEmpty { "Заметка пока без содержимого" }
        ui.tvMeta.text = "Создано ${dateLabel(details.note.createdAt)} · Изменено ${dateLabel(details.note.updatedAt)}"
        ui.btnPinNote.text = if (details.note.pinned) "★ Закреплено" else "☆ Закрепить"
        ui.containerTags.removeAllViews()
        if (details.tags.isEmpty()) ui.containerTags.addView(placeholder("Теги не назначены"))
        details.tags.sortedBy { it.name }.forEach { tag ->
            val row = ItemTagBinding.inflate(layoutInflater, ui.containerTags, false)
            row.tvTag.text = "#${tag.name}"
            row.btnUnlink.setOnClickListener { lifecycleScope.launch { dao.unlink(noteId, tag.id) } }
            ui.containerTags.addView(row.root)
        }
        ui.containerComments.removeAllViews()
        if (details.comments.isEmpty()) ui.containerComments.addView(placeholder("Комментарии ещё не добавлены"))
        details.comments.sortedByDescending { it.createdAt }.forEach { comment ->
            val row = ItemCommentBinding.inflate(layoutInflater, ui.containerComments, false)
            row.tvText.text = comment.text
            row.tvDate.text = dateLabel(comment.createdAt)
            row.btnDelete.setOnClickListener {
                AlertDialog.Builder(this).setMessage("Удалить комментарий?")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить") { _, _ -> lifecycleScope.launch { dao.deleteComment(comment) } }.show()
            }
            ui.containerComments.addView(row.root)
        }
        ui.tvCommentsCount.text = "${details.comments.size} комментариев"
    }

    private fun placeholder(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(getColor(R.color.muted))
        setPadding(12, 14, 12, 14)
    }

    private fun togglePin() {
        val note = current?.note ?: return
        lifecycleScope.launch { dao.updateNote(note.copy(pinned = !note.pinned, updatedAt = System.currentTimeMillis())) }
    }

    private fun editNote() {
        val note = current?.note ?: return
        noteDialog(note) { title, body ->
            lifecycleScope.launch { dao.updateNote(note.copy(title = title, body = body, updatedAt = System.currentTimeMillis())) }
        }
    }
    private fun deleteNote() {
        val note = current?.note ?: return
        AlertDialog.Builder(this).setTitle("Удалить заметку?")
            .setMessage("Комментарии и связи с тегами удалятся автоматически. Сами теги останутся.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить") { _, _ -> lifecycleScope.launch { dao.deleteNote(note); finish() } }
            .show()
    }
    private fun createComment() {
        textDialog("Новый комментарий", "Комментарий к заметке") { value ->
            lifecycleScope.launch { dao.insertComment(CommentEntity(noteId = noteId, text = value)) }
        }
    }
    private fun createTag() {
        textDialog("Новый тег", "Например: учёба") { value ->
            val name = value.lowercase(Locale.ROOT)
            lifecycleScope.launch {
                val inserted = dao.insertTag(TagEntity(name = name))
                val tagId = if (inserted > 0) inserted else dao.findTag(name)?.id
                if (tagId != null) dao.insertLink(NoteTagCrossRef(noteId, tagId))
                else Toast.makeText(this@NoteDetailsActivity, "Не удалось создать тег", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun chooseTags() {
        lifecycleScope.launch {
            val tags = dao.allTags()
            if (tags.isEmpty()) {
                Toast.makeText(this@NoteDetailsActivity, "Сначала создайте тег", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val currentIds = current?.tags?.map { it.id }?.toSet().orEmpty()
            val checked = BooleanArray(tags.size) { tags[it].id in currentIds }
            AlertDialog.Builder(this@NoteDetailsActivity)
                .setTitle("Назначить теги")
                .setMultiChoiceItems(tags.map { "#${it.name}" }.toTypedArray(), checked) { _, i, isChecked -> checked[i] = isChecked }
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить") { _, _ ->
                    lifecycleScope.launch { dao.setTags(noteId, tags.indices.filter { checked[it] }.map { tags[it].id }) }
                }.show()
        }
    }
}
