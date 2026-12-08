package com.example.storagelab

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask6Binding

class Task6Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask6Binding
    private lateinit var db: SQLiteDatabase

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    private fun openDatabase() {
        if (!::db.isInitialized || !db.isOpen) {
            db = openOrCreateDatabase("school", MODE_PRIVATE, null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask6Binding.inflate(layoutInflater)
        setContentView(b.root)

        openDatabase()

        // Create students table
        b.btnCreate.setOnClickListener {
            openDatabase()

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS students (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "name TEXT, email TEXT)"
            )

            show("Table students is ready")
        }

        // Insert students using a transaction
        b.btnInsert.setOnClickListener {
            try {
                openDatabase()

                db.beginTransaction()

                try {
                    db.execSQL(
                        "INSERT INTO students (name, email) " +
                                "VALUES ('Bart', 'bart@fox.com')"
                    )

                    db.execSQL(
                        "INSERT INTO students (name, email) " +
                                "VALUES ('Milhouse', 'milhouse@fox.com')"
                    )

                    db.execSQL(
                        "INSERT INTO students (name, email) " +
                                "VALUES ('Lisa', 'lisa@fox.com')"
                    )

                    db.execSQL(
                        "INSERT INTO students (name, email) " +
                                "VALUES ('Ralph', 'ralph@fox.com')"
                    )

                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }

                show("4 rows inserted")

            } catch (e: SQLiteException) {
                show("Insert failed: ${e.message}")
            }
        }

        // Count students
        b.btnCount.setOnClickListener {
            try {
                openDatabase()

                db.rawQuery(
                    "SELECT COUNT(*) FROM students", null
                ).use { c ->
                    if (c.moveToFirst()) {
                        show("Row count: ${c.getInt(0)}")
                    }
                }

            } catch (e: SQLiteException) {
                show("Create the students table first")
            }
        }

        // Demonstrate invalid SQL
        b.btnBad.setOnClickListener {
            try {
                openDatabase()
                db.execSQL("CREAT TABLE x (id INTEGER)")
            } catch (e: SQLiteException) {
                show("SQL error: ${e.message}")
            }
        }

        // Delete database safely
        b.btnDrop.setOnClickListener {
            if (db.isOpen) {
                db.close()
            }

            val deleted = deleteDatabase("school")
            show("Database deleted: $deleted")
        }

        // Create and insert courses
        b.btnCourses.setOnClickListener {
            openDatabase()

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS courses (" +
                        "code TEXT PRIMARY KEY, " +
                        "title TEXT, credit INTEGER)"
            )

            db.execSQL(
                "INSERT OR IGNORE INTO courses VALUES " +
                        "('CS101', 'Programming', 3)"
            )

            db.execSQL(
                "INSERT OR IGNORE INTO courses VALUES " +
                        "('CS102', 'Database Systems', 3)"
            )

            db.execSQL(
                "INSERT OR IGNORE INTO courses VALUES " +
                        "('CS103', 'Computer Ethics', 2)"
            )

            show("Courses table is ready with 3 courses")
        }

        // Count courses worth 3 credits
        b.btnCountCourses.setOnClickListener {
            try {
                openDatabase()

                db.rawQuery(
                    "SELECT COUNT(*) FROM courses WHERE credit = ?",
                    arrayOf("3")
                ).use { c ->
                    if (c.moveToFirst()) {
                        show("3-credit courses: ${c.getInt(0)}")
                    }
                }

            } catch (e: SQLiteException) {
                show("Create the courses table first")
            }
        }
    }

    override fun onDestroy() {
        if (::db.isInitialized && db.isOpen) {
            db.close()
        }

        super.onDestroy()
    }
}