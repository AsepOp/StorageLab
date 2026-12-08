package com.example.storagelab

import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask9Binding
import java.util.Scanner

class Task9Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask9Binding

    private val basicDb = "import_demo"
    private val relatedDb = "import_related"

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    // Read and execute SQL statements
    private fun importSql(
        db: SQLiteDatabase,
        resId: Int
    ): Int {

        var count = 0
        val query = StringBuilder()

        Scanner(resources.openRawResource(resId)).use { scan ->

            while (scan.hasNextLine()) {

                val line = scan.nextLine().trim()

                // Ignore blank lines and comments
                if (line.isBlank() || line.startsWith("--")) {
                    continue
                }

                query.append(line).append("\n")

                if (line.endsWith(";")) {
                    db.execSQL(query.toString())
                    count++
                    query.clear()
                }
            }
        }

        if (query.isNotBlank()) {
            throw SQLException("Incomplete SQL statement")
        }

        return count
    }

    // Import using a transaction
    private fun runImport(
        dbName: String,
        resId: Int
    ) {
        b.tvOutput.text = ""

        openOrCreateDatabase(
            dbName, MODE_PRIVATE, null
        ).use { db ->

            db.beginTransaction()

            try {
                val n = importSql(db, resId)

                db.setTransactionSuccessful()
                show("$n statements executed")

            } catch (e: SQLException) {
                show("Import cancelled: ${e.message}")

            } finally {
                db.endTransaction()
            }
        }
    }

    // List records from original courses table
    private fun listCourses() {
        b.tvOutput.text = ""

        try {
            openOrCreateDatabase(
                basicDb, MODE_PRIVATE, null
            ).use { db ->

                db.rawQuery(
                    "SELECT code, title, credit FROM courses",
                    null
                ).use { c ->

                    show("--- ${c.count} courses ---")

                    while (c.moveToNext()) {
                        show(
                            "${c.getString(0)} | " +
                                    "${c.getString(1)} | " +
                                    c.getInt(2)
                        )
                    }
                }
            }
        } catch (e: SQLException) {
            show("Import the SQL file first")
        }
    }

    // List lecturers and related courses
    private fun listRelated() {
        b.tvOutput.text = ""

        try {
            openOrCreateDatabase(
                relatedDb, MODE_PRIVATE, null
            ).use { db ->

                db.rawQuery(
                    "SELECT * FROM lecturers",
                    null
                ).use { c ->

                    show("--- ${c.count} lecturers ---")

                    while (c.moveToNext()) {
                        show(
                            "${c.getInt(0)} | ${c.getString(1)}"
                        )
                    }
                }

                db.rawQuery(
                    """
                    SELECT courses.code,
                           courses.title,
                           courses.credit,
                           lecturers.name
                    FROM courses
                    JOIN lecturers
                    ON courses.lecturer_id = lecturers.id
                    """.trimIndent(),
                    null
                ).use { c ->

                    show("\n--- ${c.count} courses ---")

                    while (c.moveToNext()) {
                        show(
                            "${c.getString(0)} | " +
                                    "${c.getString(1)} | " +
                                    "${c.getInt(2)} credits | " +
                                    c.getString(3)
                        )
                    }
                }
            }
        } catch (e: SQLException) {
            show("Import the related tables first")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask9Binding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnImport.setOnClickListener {
            runImport(basicDb, R.raw.school_seed)
        }

        b.btnList.setOnClickListener {
            listCourses()
        }

        b.btnReset.setOnClickListener {
            deleteDatabase(basicDb)
            runImport(basicDb, R.raw.school_seed)
        }

        b.btnImportRelated.setOnClickListener {
            runImport(relatedDb, R.raw.school_related)
        }

        b.btnListRelated.setOnClickListener {
            listRelated()
        }

        b.btnResetRelated.setOnClickListener {
            deleteDatabase(relatedDb)
            runImport(relatedDb, R.raw.school_related)
            listRelated()
        }
    }
}