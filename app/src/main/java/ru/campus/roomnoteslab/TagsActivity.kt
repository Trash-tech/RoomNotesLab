package ru.campus.roomnoteslab

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.campus.roomnoteslab.data.NotesDatabase
import ru.campus.roomnoteslab.data.TagEntity
import ru.campus.roomnoteslab.databinding.ActivityTagsBinding
import java.util.Locale

class TagsActivity : AppCompatActivity() {
    private lateinit var ui: ActivityTagsBinding
    private val dao by lazy { NotesDatabase.get(this).notesDao() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityTagsBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitSystemBars()
        ui.backButton.setOnClickListener { finish() }
        ui.newTag.setOnClickListener { addTag() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAllTags().collect { tags -> render(tags) }
            }
        }
    }
    private fun render(tags: List<TagEntity>) {
        ui.list.removeAllViews()
        ui.empty.visibility = if (tags.isEmpty()) View.VISIBLE else View.GONE
        ui.tagCount.text = "${tags.size} тегов в базе"
        tags.forEach { tag ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundResource(R.drawable.bg_card)
            }
            val text = TextView(this).apply {
                this.text = "#${tag.name}"
                setTextColor(getColor(R.color.ink))
                textSize = 17f
            }
            row.addView(text, LinearLayout.LayoutParams(0, dp(45), 1f))
            val remove = TextView(this).apply {
                this.text = "Удалить"
                setTextColor(getColor(R.color.danger))
                textSize = 13f
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener { deleteTag(tag) }
            }
            row.addView(remove)
            ui.list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
    }
    private fun deleteTag(tag: TagEntity) {
        lifecycleScope.launch {
            val count = dao.countNotesForTag(tag.id)
            AlertDialog.Builder(this@TagsActivity).setTitle("Удалить #${tag.name}?")
                .setMessage("Этот тег назначен $count заметкам. Связи будут удалены, заметки сохранятся.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить") { _, _ -> lifecycleScope.launch { dao.deleteTag(tag) } }.show()
        }
    }
    private fun addTag() {
        textDialog("Новый тег", "Название тега") { value ->
            lifecycleScope.launch {
                val id = dao.insertTag(TagEntity(name = value.lowercase(Locale.ROOT)))
                if (id == -1L) Toast.makeText(this@TagsActivity, "Такой тег уже есть", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
