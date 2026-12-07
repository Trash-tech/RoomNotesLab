package ru.campus.roomnoteslab

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.campus.roomnoteslab.data.NoteEntity
import ru.campus.roomnoteslab.data.NoteWithDetails
import ru.campus.roomnoteslab.data.NotesDatabase
import ru.campus.roomnoteslab.data.TagEntity
import ru.campus.roomnoteslab.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var ui: ActivityMainBinding
    private val dao by lazy { NotesDatabase.get(this).notesDao() }
    private lateinit var adapter: NotesAdapter
    private var allNotes = emptyList<NoteWithDetails>()
    private var allTags = emptyList<TagEntity>()
    private var activeTagId = -1L
    private var sortByTitle = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitSystemBars()
        adapter = NotesAdapter(
            open = { item -> startActivity(Intent(this, NoteDetailsActivity::class.java)
                .putExtra(NoteDetailsActivity.EXTRA_NOTE_ID, item.note.id)) },
            togglePin = { item -> lifecycleScope.launch {
                dao.updateNote(item.note.copy(pinned = !item.note.pinned, updatedAt = System.currentTimeMillis()))
            } }
        )
        ui.recyclerNotes.layoutManager = LinearLayoutManager(this)
        ui.recyclerNotes.adapter = adapter
        ui.btnAddNote.setOnClickListener {
            noteDialog(null) { title, body -> lifecycleScope.launch {
                dao.insertNote(NoteEntity(title = title, body = body))
            } }
        }
        ui.btnManageTags.setOnClickListener { startActivity(Intent(this, TagsActivity::class.java)) }
        ui.searchNotes.addTextChangedListener { refresh() }
        ui.btnSort.setOnClickListener {
            sortByTitle = !sortByTitle
            ui.btnSort.text = if (sortByTitle) "А–Я ↑" else "Свежие ↓"
            refresh()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(dao.observeAllDetailed(), dao.observeAllTags()) { notes, tags -> notes to tags }
                    .collect { (notes, tags) ->
                        allNotes = notes
                        allTags = tags
                        if (activeTagId != -1L && tags.none { it.id == activeTagId }) activeTagId = -1L
                        showTagFilters()
                        refresh()
                    }
            }
        }
    }

    private fun showTagFilters() {
        ui.filterTags.removeAllViews()
        addChip("Все", -1L)
        allTags.forEach { tag -> addChip("#${tag.name}", tag.id) }
    }

    private fun addChip(text: String, id: Long) {
        val chip = TextView(this).apply {
            this.text = text
            setTextColor(if (activeTagId == id) android.graphics.Color.WHITE else getColor(R.color.primary_dark))
            textSize = 13f
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundResource(if (activeTagId == id) R.drawable.bg_primary else R.drawable.bg_soft)
            setOnClickListener { activeTagId = id; showTagFilters(); refresh() }
        }
        val params = android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8) }
        ui.filterTags.addView(chip, params)
    }

    private fun refresh() {
        val keyword = ui.searchNotes.text.toString().trim()
        val filtered = allNotes.filter { item ->
            (activeTagId == -1L || item.tags.any { it.id == activeTagId }) &&
            (keyword.isBlank() || item.note.title.contains(keyword, true) || item.note.body.contains(keyword, true)
                || item.tags.any { it.name.contains(keyword, true) })
        }
        val ordered = if (sortByTitle) filtered.sortedWith(compareByDescending<NoteWithDetails> { it.note.pinned }
            .thenBy { it.note.title.lowercase() }) else filtered.sortedWith(
            compareByDescending<NoteWithDetails> { it.note.pinned }
                .thenByDescending { it.note.updatedAt })
        adapter.submitList(ordered)
        ui.notesCount.text = "${allNotes.size} заметок · ${allNotes.sumOf { it.comments.size }} комментариев · ${allTags.size} тегов"
        ui.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        ui.tvEmpty.text = if (allNotes.isEmpty()) "Пока нет заметок. Создайте первую — и добавьте к ней комментарии и теги."
            else "По вашему фильтру заметок не найдено"
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
