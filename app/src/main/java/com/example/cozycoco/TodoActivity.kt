package com.example.cozycoco

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

/** To-Do List: add, edit, check off, and delete study tasks (activity_todo) */
class TodoActivity : BaseActivity() {

    private val db = Firebase.firestore
    private var listener: ListenerRegistration? = null

    private lateinit var etNewTask: EditText
    private lateinit var llTasks: LinearLayout
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_todo)

        etNewTask = findViewById(R.id.etNewTask)
        llTasks = findViewById(R.id.llTasks)
        tvEmpty = findViewById(R.id.tvEmpty)

        findViewById<Button>(R.id.btnAddTask).setOnClickListener { addTask() }
        setupBottomNav(R.id.nav_todo)
    }

    override fun onStart() {
        super.onStart()
        // Live list: updates by itself whenever a task changes
        listener = tasksRef().orderBy("createdAt").addSnapshotListener { snapshot, error ->
            if (error != null) {
                Toast.makeText(this, "Could not load tasks: ${error.message}", Toast.LENGTH_LONG).show()
                return@addSnapshotListener
            }
            showTasks(snapshot?.documents ?: emptyList())
        }
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    // users/{uid}/tasks
    private fun tasksRef(): CollectionReference =
        db.collection("users").document(Firebase.auth.currentUser!!.uid).collection("tasks")

    private fun addTask() {
        val title = etNewTask.text.toString().trim()
        if (title.isEmpty()) {
            etNewTask.error = "Enter a task"
            return
        }
        tasksRef().add(
            hashMapOf(
                "title" to title,
                "isDone" to false,
                "createdAt" to System.currentTimeMillis()
            )
        )
        etNewTask.text.clear()
    }

    private fun showTasks(docs: List<DocumentSnapshot>) {
        llTasks.removeAllViews()
        tvEmpty.visibility = if (docs.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE

        for (doc in docs) {
            val title = doc.getString("title") ?: ""
            val isDone = doc.getBoolean("isDone") ?: false

            val row = LayoutInflater.from(this).inflate(R.layout.item_task, llTasks, false)
            val cb = row.findViewById<CheckBox>(R.id.cbTask)

            cb.text = title
            cb.isChecked = isDone
            cb.paintFlags = if (isDone) {
                cb.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                cb.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            // Check off
            cb.setOnCheckedChangeListener { _, checked ->
                doc.reference.update("isDone", checked)
            }
            // Edit
            row.findViewById<ImageButton>(R.id.btnEditTask).setOnClickListener {
                showEditDialog(doc, title)
            }
            // Delete
            row.findViewById<ImageButton>(R.id.btnDeleteTask).setOnClickListener {
                doc.reference.delete()
            }

            applyFont(row)
            llTasks.addView(row)
        }
    }

    private fun showEditDialog(doc: DocumentSnapshot, currentTitle: String) {
        val input = EditText(this).apply {
            setText(currentTitle)
            setSelection(text.length)
        }
        val box = FrameLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Edit task")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val newTitle = input.text.toString().trim()
                if (newTitle.isNotEmpty()) doc.reference.update("title", newTitle)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
