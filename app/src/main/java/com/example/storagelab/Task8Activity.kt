package com.example.storagelab

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask8Binding

class Task8Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask8Binding

    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    // Insert sample students if the database is empty
    private fun seedIfEmpty() {
        val empty = db.rawQuery(
            "SELECT COUNT(*) FROM students", null
        ).use {
            it.moveToFirst() && it.getInt(0) == 0
        }

        if (!empty) return

        val students = listOf(
            "Bart" to "bart@fox.com",
            "Milhouse" to "milhouse@fox.com",
            "Lisa" to "lisa@fox.com",
            "Ralph" to "ralph@fox.com"
        )

        students.forEach { (name, email) ->
            val cv = ContentValues().apply {
                put("name", name)
                put("email", email)
            }

            db.insert("students", null, cv)
        }
    }

    // Display students in ListView
    private fun searchStudents(term: String) {
        b.tvOutput.text = ""

        val students = helper.search(term)

        val items = students.map {
            "${it.name} (${it.email})"
        }

        b.lvStudents.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            items
        )

        if (students.isEmpty()) {
            show("No results")
        }

        show("Total results: ${students.size}")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask8Binding.inflate(layoutInflater)
        setContentView(b.root)

        seedIfEmpty()

        // Standard Cursor loop
        b.btnLoop.setOnClickListener {
            b.tvOutput.text = ""

            db.rawQuery(
                "SELECT id, email FROM students ORDER BY id",
                null
            ).use { c ->

                val iId = c.getColumnIndexOrThrow("id")
                val iEmail = c.getColumnIndexOrThrow("email")

                if (c.moveToFirst()) {
                    do {
                        show(
                            "${c.getInt(iId)}: " +
                                    c.getString(iEmail)
                        )
                    } while (c.moveToNext())
                } else {
                    show("No rows")
                }
            }
        }

        // Trace Cursor positions
        b.btnTrace.setOnClickListener {
            b.tvOutput.text = ""

            db.rawQuery(
                "SELECT id, email FROM students ORDER BY id",
                null
            ).use { c ->

                show("count=${c.count}")
                show("pos=${c.position}")
                show("beforeFirst=${c.isBeforeFirst}")

                show(
                    "moveToFirst=${c.moveToFirst()} " +
                            "pos=${c.position}"
                )

                show(
                    "moveToLast=${c.moveToLast()} " +
                            "pos=${c.position}"
                )

                val moved = c.moveToPosition(2)

                show("moveToPosition(2)=$moved")

                if (moved) {
                    show("email=${c.getString(1)}")
                }

                show(
                    "moveToPosition(99)=${c.moveToPosition(99)} " +
                            "pos=${c.position}"
                )

                show("column 0 name = ${c.getColumnName(0)}")
            }
        }

        // Demonstrate Cursor errors safely
        b.btnCrash.setOnClickListener {
            b.tvOutput.text = ""

            db.rawQuery(
                "SELECT id, email FROM students",
                null
            ).use { c ->

                try {
                    show(c.getString(1))
                } catch (e: Exception) {
                    show(
                        "${e.javaClass.simpleName}: ${e.message}"
                    )
                }

                try {
                    c.getColumnIndexOrThrow("nama")
                } catch (e: Exception) {
                    show(
                        "${e.javaClass.simpleName}: ${e.message}"
                    )
                }
            }
        }

        // Display records in reverse order
        b.btnReverse.setOnClickListener {
            b.tvOutput.text = ""

            db.rawQuery(
                "SELECT id, email FROM students ORDER BY id",
                null
            ).use { c ->

                if (c.moveToLast()) {
                    do {
                        show("${c.getInt(0)}: ${c.getString(1)}")
                    } while (c.moveToPrevious())
                } else {
                    show("No rows")
                }
            }
        }

        // Filter using query()
        b.btnFilter.setOnClickListener {
            b.tvOutput.text = ""

            db.query(
                "students",
                arrayOf("id", "email"),
                "name LIKE ?",
                arrayOf("L%"),
                null,
                null,
                "id DESC"
            ).use { c ->

                show("Total results: ${c.count}")

                while (c.moveToNext()) {
                    show("${c.getInt(0)}: ${c.getString(1)}")
                }
            }
        }

        // Search students using DbHelper
        b.btnSearch.setOnClickListener {
            searchStudents(b.etSearch.text.toString())
        }

        searchStudents("")
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}