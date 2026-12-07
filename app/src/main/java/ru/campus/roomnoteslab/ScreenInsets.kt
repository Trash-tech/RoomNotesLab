package ru.campus.roomnoteslab

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

fun View.fitSystemBars() {
    val initialLeft = paddingLeft
    val initialTop = paddingTop
    val initialRight = paddingRight
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bar = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(initialLeft + bar.left, initialTop + bar.top,
            initialRight + bar.right, initialBottom + bar.bottom)
        insets
    }
    ViewCompat.requestApplyInsets(this)
}
