package com.example.storagelab

import android.content.ContentValues
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask7Binding

class Task7Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask7Binding

    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    private fun listStudents(message: String = "") {
        b.tvOutput.text = ""

        if (message.isNotEmpty()) {
            show(message)
        }

        db.rawQuery(
            "SELECT id, name, email FROM students ORDER BY id",
            null
        ).use { c ->
            show("--- ${c.count} rows ---")

            while (c.moveToNext()) {
                show(
                    "${c.getInt(0)} | " +
                            "${c.getString(1)} | " +
                            c.getString(2)
                )
            }
        }
    }

    private fun emailExists(
        email: String,
        excludeId: String = ""
    ): Boolean {
        return db.rawQuery(
            "SELECT id FROM students WHERE email = ? AND id != ?",
            arrayOf(email, excludeId)
        ).use {
            it.moveToFirst()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask7Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Insert student
        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()

            when {
                name.isBlank() -> {
                    show("Name must not be blank")
                }

                !email.contains("@") -> {
                    show("Invalid email address")
                }

                emailExists(email) -> {
                    show("Email already exists")
                }

                else -> {
                    val cv = ContentValues().apply {
                        put("name", name)
                        put("email", email)
                    }

                    val rowId = db.insert("students", null, cv)

                    listStudents(
                        if (rowId == -1L) "Insert failed"
                        else "New row, id = $rowId"
                    )
                }
            }
        }

        // Update student email
        b.btnUpdate.setOnClickListener {
            val id = b.etId.text.toString().trim()
            val email = b.etEmail.text.toString().trim()

            when {
                id.toIntOrNull() == null -> {
                    show("Enter a valid student ID")
                }

                !email.contains("@") -> {
                    show("Invalid email address")
                }

                emailExists(email, id) -> {
                    show("Email already exists")
                }

                else -> {
                    val cv = ContentValues().apply {
                        put("email", email)
                    }

                    val n = db.update(
                        "students",
                        cv,
                        "id = ?",
                        arrayOf(id)
                    )

                    listStudents("$n rows updated")
                }
            }
        }

        // Delete student with confirmation
        b.btnDelete.setOnClickListener {
            val id = b.etId.text.toString().trim()

            if (id.toIntOrNull() == null) {
                show("Enter a valid student ID")
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Confirm Delete")
                    .setMessage("Delete student with ID $id?")
                    .setPositiveButton("Delete") { _, _ ->
                        val n = db.delete(
                            "students",
                            "id = ?",
                            arrayOf(id)
                        )

                        listStudents("$n rows deleted")
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        // List students
        b.btnList.setOnClickListener {
            listStudents()
        }

        // Unsafe search - educational demonstration only
        b.btnSearchUnsafe.setOnClickListener {
            val q = b.etName.text.toString()

            try {
                db.rawQuery(
                    "SELECT id, name FROM students WHERE name = '$q'",
                    null
                ).use { c ->
                    show("[unsafe] ${c.count} results")
                }
            } catch (e: SQLiteException) {
                show("SQL error: ${e.message}")
            }
        }

        // Safe search
        b.btnSearchSafe.setOnClickListener {
            val q = b.etName.text.toString()

            db.rawQuery(
                "SELECT id, name FROM students WHERE name = ?",
                arrayOf(q)
            ).use { c ->
                show("[safe] ${c.count} results")
            }
        }

        listStudents()
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}