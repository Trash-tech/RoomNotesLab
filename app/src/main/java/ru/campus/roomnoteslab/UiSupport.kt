package ru.campus.roomnoteslab

import android.app.AlertDialog
import android.content.DialogInterface
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import ru.campus.roomnoteslab.data.NoteEntity
import ru.campus.roomnoteslab.databinding.DialogNoteBinding
import ru.campus.roomnoteslab.databinding.DialogTextBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun dateLabel(time: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(time))

fun AppCompatActivity.setScreenInsets(root: View, horizontalPadding: Int = 16) {
    val padding = (horizontalPadding * resources.displayMetrics.density).toInt()
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(padding + bars.left, bars.top,
            padding + bars.right, bars.bottom)
        insets
    }
}

fun AppCompatActivity.noteDialog(initial: NoteEntity?, onSave: (String, String) -> Unit) {
    val ui = DialogNoteBinding.inflate(layoutInflater)
    ui.etTitle.setText(initial?.title.orEmpty())
    ui.etBody.setText(initial?.body.orEmpty())
    val dialog = AlertDialog.Builder(this)
        .setTitle(if (initial == null) "Новая заметка" else "Изменить заметку")
        .setView(ui.root)
        .setNegativeButton("Отмена", null)
        .setPositiveButton("Сохранить", null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val title = ui.etTitle.text.toString().trim()
            if (title.isBlank()) {
                ui.etTitle.error = "Введите название"
            } else {
                onSave(title, ui.etBody.text.toString().trim())
                dialog.dismiss()
            }
        }
    }
    dialog.show()
}

fun AppCompatActivity.textDialog(
    title: String,
    hint: String,
    onSave: (String) -> Unit
) {
    val ui = DialogTextBinding.inflate(layoutInflater)
    ui.etValue.hint = hint
    val dialog = AlertDialog.Builder(this)
        .setTitle(title)
        .setView(ui.root)
        .setNegativeButton("Отмена", null)
        .setPositiveButton("Добавить", null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val value = ui.etValue.text.toString().trim()
            if (value.isBlank()) {
                ui.etValue.error = "Введите текст"
            } else {
                onSave(value)
                dialog.dismiss()
            }
        }
    }
    dialog.show()
}
