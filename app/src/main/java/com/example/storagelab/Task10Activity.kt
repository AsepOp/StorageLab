package com.example.storagelab

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask10Binding
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class Task10Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask10Binding

    private val dao by lazy {
        AppDb.get(this).students()
    }

    private val courseDao by lazy {
        AppDb.get(this).courses()
    }

    private val searchTerm = MutableStateFlow("")
    private val creditFilter = MutableStateFlow(0)

    private fun show(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask10Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Insert student
        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            val phone = b.etPhone.text.toString().trim()

            if (name.isBlank() || !email.contains("@")) {
                show("Enter a valid name and email")
                return@setOnClickListener
            }

            lifecycleScope.launch {
                dao.insert(
                    Student(
                        name = name,
                        email = email,
                        phone = phone.ifBlank { null }
                    )
                )

                show("Student inserted")
            }
        }

        // Update student
        b.btnUpdate.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull()

            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            val phone = b.etPhone.text.toString().trim()

            if (id == null || name.isBlank() ||
                !email.contains("@")
            ) {
                show("Enter valid student details")
                return@setOnClickListener
            }

            lifecycleScope.launch {
                if (dao.findById(id) == null) {
                    show("Student not found")
                } else {
                    dao.update(
                        Student(
                            id,
                            name,
                            email,
                            phone.ifBlank { null }
                        )
                    )
                    show("Student updated")
                }
            }
        }

        // Delete student
        b.btnDelete.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull()

            if (id == null) {
                show("Enter student ID")
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val student = dao.findById(id)

                if (student == null) {
                    show("Student not found")
                } else {
                    dao.delete(student)
                    show("Student deleted")
                }
            }
        }

        // Count students safely
        b.btnCountMain.setOnClickListener {
            lifecycleScope.launch {
                show("Total students: ${dao.countNow()}")
            }
        }

        // Live student search
        b.etSearch.doAfterTextChanged {
            searchTerm.value = it.toString()
        }

        // Add or replace course
        b.btnAddCourse.setOnClickListener {
            val code = b.etCode.text.toString()
                .trim().uppercase()

            val title = b.etTitle.text.toString().trim()
            val credit = b.etCredit.text.toString().toIntOrNull()
            val lecturer = b.etLecturer.text.toString().trim()

            if (code.isBlank() || title.isBlank() ||
                credit == null || credit <= 0
            ) {
                show("Enter valid course details")
                return@setOnClickListener
            }

            lifecycleScope.launch {
                courseDao.add(
                    Course(
                        code,
                        title,
                        credit,
                        lecturer.ifBlank { null }
                    )
                )

                show("Course saved")
            }
        }

        // Delete course
        b.btnDeleteCourse.setOnClickListener {
            val code = b.etCode.text.toString()
                .trim().uppercase()

            if (code.isBlank()) {
                show("Enter course code")
                return@setOnClickListener
            }

            lifecycleScope.launch {
                courseDao.delete(code)
                show("Delete operation completed")
            }
        }

        // Live course credit filter
        b.etFilterCredit.doAfterTextChanged {
            creditFilter.value =
                it.toString().toIntOrNull() ?: 0
        }

        // Automatically update both lists
        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    searchTerm.flatMapLatest { term ->
                        if (term.isBlank()) {
                            dao.all()
                        } else {
                            dao.search(term)
                        }
                    }.collect { students ->

                        b.tvOutput.text =
                            "Total students: ${students.size}\n\n" +
                                    students.joinToString("\n") {
                                        "${it.id} | ${it.name} | " +
                                                "${it.email} | ${it.phone ?: "-"}"
                                    }
                    }
                }

                launch {
                    creditFilter.flatMapLatest { credit ->
                        courseDao.filterByCredit(credit)
                    }.collect { courses ->

                        b.tvCourses.text =
                            "Total courses: ${courses.size}\n\n" +
                                    courses.joinToString("\n") {
                                        "${it.code} | ${it.title} | " +
                                                "${it.credit} credits | " +
                                                (it.lecturer ?: "-")
                                    }
                    }
                }
            }
        }
    }
}