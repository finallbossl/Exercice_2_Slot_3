package com.example.slot4

import android.content.ClipData
import android.graphics.Typeface
import android.os.Bundle
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private lateinit var topBar: MaterialToolbar
    private lateinit var edtNote: TextInputEditText
    private lateinit var btnAdd: MaterialButton
    private lateinit var notesContainer: LinearLayout
    private lateinit var trashBin: View
    private lateinit var dragOverlay: View

    private var lastRemovedView: View? = null
    private var lastRemovedIndex: Int = -1
    private var lastRemovedParent: ViewGroup? = null
    private var isOverTrash = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_Slot4)
        setContentView(R.layout.activity_main)

        bindViews()
        setupToolbar()
        setupTextWatcher()
        setupAddButton()
        setupDragTargets()
    }

    private fun bindViews() {
        topBar = findViewById(R.id.topBar)
        edtNote = findViewById(R.id.edtNote)
        btnAdd = findViewById(R.id.btnAdd)
        notesContainer = findViewById(R.id.notesContainer)
        trashBin = findViewById(R.id.trashBin)
        dragOverlay = findViewById(R.id.dragOverlay)
    }

    private fun setupToolbar() {

        topBar.setOnClickListener {

        }
    }

    private fun setupTextWatcher() {
        edtNote.addTextChangedListener(
            SimpleTextWatcher(onChanged = { text ->
                btnAdd.isEnabled = !text.isNullOrBlank()
            })
        )
    }

    private fun setupAddButton() {
        btnAdd.setOnClickListener {
            val text = edtNote.text?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                addNoteView(text)
                edtNote.setText("")
            }
        }
    }

    private fun addNoteView(content: String) {
        val tv = TextView(this).apply {
            text = content
            setTextAppearance(R.style.NoteTextStyle)
            setPadding(20, 16, 20, 16)
            background = ContextCompat.getDrawable(context, R.drawable.selector_note_bg)
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = resources.getDimensionPixelSize(R.dimen.note_margin_vertical)
            }

            // CHỈ MỘT listener: chọn + bắt đầu kéo
            setOnLongClickListener { v ->
                v.isSelected = true
                val clip = ClipData.newPlainText("note", (v as TextView).text)
                val shadow = View.DragShadowBuilder(v)
                if (android.os.Build.VERSION.SDK_INT >= 24) {
                    v.startDragAndDrop(clip, shadow, v, 0)
                } else {
                    @Suppress("DEPRECATION")
                    v.startDrag(clip, shadow, v, 0)
                }
                true
            }
        }
        notesContainer.addView(tv)
    }


    private fun setupDragTargets() {
        val root = findViewById<View>(R.id.contentRoot)

        // Root: hiện/tắt overlay, NHẬN được ENDED => phải trả true ở STARTED
        root.setOnDragListener { _, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> {
                    dragOverlay.visibility = View.VISIBLE
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    dragOverlay.visibility = View.GONE
                    if (!isOverTrash) (event.localState as? View)?.isSelected = false
                    isOverTrash = false
                    true
                }
                else -> false
            }
        }

        // Thùng rác: PHẢI trả true ở STARTED thì mới nhận ENTERED/EXITED/DROP
        trashBin.setOnDragListener { v, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> {
                    // (có thể kiểm tra mime type ClipData nếu cần)
                    true
                }
                DragEvent.ACTION_DRAG_ENTERED -> {
                    isOverTrash = true
                    v.scaleX = 1.15f; v.scaleY = 1.15f
                    true
                }
                DragEvent.ACTION_DRAG_EXITED -> {
                    isOverTrash = false
                    v.scaleX = 1f; v.scaleY = 1f
                    true
                }
                DragEvent.ACTION_DROP -> {
                    v.scaleX = 1f; v.scaleY = 1f
                    val draggedView = event.localState as? View ?: return@setOnDragListener false
                    val parent = draggedView.parent as? ViewGroup ?: return@setOnDragListener false
                    lastRemovedIndex = parent.indexOfChild(draggedView)
                    lastRemovedParent = parent
                    parent.removeView(draggedView)
                    lastRemovedView = draggedView
                    showUndoSnackbar()
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    // đã xử lý overlay ở root
                    true
                }
                else -> false
            }
        }
    }


    private fun showUndoSnackbar() {
        val rootCoordinator = findViewById<View>(R.id.rootCoordinator)
        Snackbar.make(rootCoordinator, "Ghi chú đã xóa", Snackbar.LENGTH_LONG)
            .setAction("Hoàn tác") {
                // hoàn tác: thêm lại vào vị trí cũ
                if (lastRemovedView != null && lastRemovedParent != null && lastRemovedIndex >= 0) {
                    val parent = lastRemovedParent!!
                    val view = lastRemovedView!!
                    val count = parent.childCount
                    val index = lastRemovedIndex.coerceAtMost(count)
                    parent.addView(view, index)
                    view.isSelected = false
                }
                // reset state
                lastRemovedView = null
                lastRemovedParent = null
                lastRemovedIndex = -1
            }.show()
    }
}
