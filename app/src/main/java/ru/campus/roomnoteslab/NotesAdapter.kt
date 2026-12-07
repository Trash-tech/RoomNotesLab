package ru.campus.roomnoteslab

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.campus.roomnoteslab.data.NoteWithDetails
import ru.campus.roomnoteslab.databinding.ItemNoteBinding

class NotesAdapter(
    private val open: (NoteWithDetails) -> Unit,
    private val togglePin: (NoteWithDetails) -> Unit
) : ListAdapter<NoteWithDetails, NotesAdapter.Holder>(Diff) {
    class Holder(val ui: ItemNoteBinding) : RecyclerView.ViewHolder(ui.root)
    override fun onCreateViewHolder(parent: ViewGroup, type: Int) = Holder(
        ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val record = getItem(position)
        val note = record.note
        holder.ui.tvTitle.text = note.title
        holder.ui.tvContent.text = note.body.ifEmpty { "Пустая заметка" }
        holder.ui.tvDate.text = "Изменено ${dateLabel(note.updatedAt)}"
        holder.ui.tvTags.text = if (record.tags.isEmpty()) "Без тегов" else record.tags.sortedBy { it.name }.joinToString("  ") { "#${it.name}" }
        holder.ui.tvComments.text = "${record.comments.size} комментариев"
        holder.ui.btnPin.text = if (note.pinned) "★" else "☆"
        holder.ui.btnPin.contentDescription = if (note.pinned) "Открепить" else "Закрепить"
        holder.ui.btnPin.setOnClickListener { togglePin(record) }
        holder.ui.root.setOnClickListener { open(record) }
    }
    private object Diff : DiffUtil.ItemCallback<NoteWithDetails>() {
        override fun areItemsTheSame(a: NoteWithDetails, b: NoteWithDetails) = a.note.id == b.note.id
        override fun areContentsTheSame(a: NoteWithDetails, b: NoteWithDetails) = a == b
    }
}
