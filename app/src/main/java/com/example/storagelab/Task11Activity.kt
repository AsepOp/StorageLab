package com.example.storagelab

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doAfterTextChanged
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask11Binding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class Task11Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask11Binding

    private val dao by lazy {
        AppDb.get(this).notes()
    }

    private val searchTerm = MutableStateFlow("")

    private var pendingImage: Uri? = null
    private var exportText = ""

    private fun show(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    // Photo Picker
    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null) {
            pendingImage = uri
            b.tvAttachment.text = "New image selected"
        }
    }

    // SAF export
    private val exportNote = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->

        if (uri != null) {
            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {

                        val output = contentResolver
                            .openOutputStream(uri)
                            ?: throw IOException("Cannot open file")

                        output.use {
                            it.write(exportText.toByteArray())
                        }
                    }

                    show("Note exported successfully")

                } catch (e: IOException) {
                    show("Export failed: ${e.message}")
                }
            }
        }
    }

    // Copy selected image into private storage
    private fun copyToPrivate(uri: Uri): String {

        val dir = File(filesDir, "attachments")
        dir.mkdirs()

        val extension = when (
            contentResolver.getType(uri)
        ) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/jpeg" -> "jpg"
            else -> "img"
        }

        val file = File(
            dir,
            "img_${UUID.randomUUID()}.$extension"
        )

        try {
            val input = contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open image")

            input.use { source ->
                file.outputStream().use { output ->
                    source.copyTo(output)
                }
            }

            return file.absolutePath

        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

    private fun clearEditor() {
        b.etId.text.clear()
        b.etTitle.text.clear()
        b.etBody.text.clear()
        pendingImage = null
        b.tvAttachment.text = "No attachment"
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(
            "pending_image",
            pendingImage?.toString()
        )
        outState.putString("export_text", exportText)
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask11Binding.inflate(layoutInflater)
        setContentView(b.root)

        pendingImage = savedInstanceState
            ?.getString("pending_image")
            ?.let { Uri.parse(it) }

        exportText = savedInstanceState
            ?.getString("export_text") ?: ""

        if (pendingImage != null) {
            b.tvAttachment.text = "New image selected"
        }

        // Restore settings from DataStore
        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                campusDataStore.data.collect { prefs ->

                    val name =
                        prefs[CampusKeys.DISPLAY_NAME]
                            ?: "Student"

                    val dark =
                        prefs[CampusKeys.DARK_MODE]
                            ?: false

                    b.etDisplayName.setText(name)
                    b.swDark.isChecked = dark

                    b.tvWelcome.text = "Welcome, $name"

                    val mode = if (dark) {
                        AppCompatDelegate.MODE_NIGHT_YES
                    } else {
                        AppCompatDelegate.MODE_NIGHT_NO
                    }

                    if (
                        AppCompatDelegate.getDefaultNightMode()
                        != mode
                    ) {
                        AppCompatDelegate.setDefaultNightMode(mode)
                    }
                }
            }
        }

        // Save settings
        b.btnSaveSettings.setOnClickListener {

            val name = b.etDisplayName.text
                .toString().trim().ifBlank { "Student" }

            val dark = b.swDark.isChecked

            lifecycleScope.launch {

                campusDataStore.edit { prefs ->
                    prefs[CampusKeys.DISPLAY_NAME] = name
                    prefs[CampusKeys.DARK_MODE] = dark
                }

                show("Settings saved")
            }
        }

        // Select image
        b.btnPickImage.setOnClickListener {

            pickImage.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts
                        .PickVisualMedia.ImageOnly
                )
            )
        }

        // Add note
        b.btnAdd.setOnClickListener {

            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            val image = pendingImage

            if (title.isBlank() || body.isBlank()) {
                show("Enter a title and note body")
                return@setOnClickListener
            }

            lifecycleScope.launch {

                b.btnAdd.isEnabled = false

                try {
                    withContext(Dispatchers.IO) {

                        val path = image?.let {
                            copyToPrivate(it)
                        }

                        try {
                            dao.insert(
                                Note(
                                    title = title,
                                    body = body,
                                    attachmentPath = path
                                )
                            )
                        } catch (e: Exception) {
                            path?.let { File(it).delete() }
                            throw e
                        }
                    }

                    clearEditor()
                    show("Note added")

                } catch (e: Exception) {
                    if (
                        e is kotlinx.coroutines.CancellationException
                    ) throw e

                    show("Add failed: ${e.message}")

                } finally {
                    b.btnAdd.isEnabled = true
                }
            }
        }

        // Load selected note into editor
        b.btnLoad.setOnClickListener {

            val id = b.etId.text.toString().toIntOrNull()

            if (id == null) {
                show("Enter note ID")
                return@setOnClickListener
            }

            lifecycleScope.launch {

                val note = dao.findById(id)

                if (note == null) {
                    show("Note not found")
                } else {

                    pendingImage = null

                    b.etTitle.setText(note.title)
                    b.etBody.setText(note.body)

                    b.tvAttachment.text =
                        if (note.attachmentPath != null) {
                            "Saved image attachment"
                        } else {
                            "No attachment"
                        }
                }
            }
        }

        // Edit note
        b.btnEdit.setOnClickListener {

            val id = b.etId.text.toString().toIntOrNull()
            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            val image = pendingImage

            if (
                id == null || title.isBlank() ||
                body.isBlank()
            ) {
                show("Enter valid note details")
                return@setOnClickListener
            }

            lifecycleScope.launch {

                b.btnEdit.isEnabled = false

                try {
                    val updated = withContext(Dispatchers.IO) {

                        val old = dao.findById(id)
                            ?: return@withContext false

                        val newPath = image?.let {
                            copyToPrivate(it)
                        }

                        val path =
                            newPath ?: old.attachmentPath

                        val result = try {

                            dao.update(
                                old.copy(
                                    title = title,
                                    body = body,
                                    attachmentPath = path
                                )
                            )

                        } catch (e: Exception) {

                            newPath?.let { File(it).delete() }
                            throw e
                        }

                        if (result > 0 && newPath != null) {
                            old.attachmentPath?.let {
                                File(it).delete()
                            }
                        } else if (result == 0) {
                            newPath?.let { File(it).delete() }
                        }

                        result > 0
                    }

                    if (updated) {
                        clearEditor()
                        show("Note updated")
                    } else {
                        show("Note not found")
                    }

                } catch (e: Exception) {
                    if (
                        e is kotlinx.coroutines.CancellationException
                    ) throw e

                    show("Update failed: ${e.message}")

                } finally {
                    b.btnEdit.isEnabled = true
                }
            }
        }

        // Delete note with confirmation
        b.btnDelete.setOnClickListener {

            val id = b.etId.text.toString().toIntOrNull()

            if (id == null) {
                show("Enter note ID")
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("Delete note with ID $id?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->

                    lifecycleScope.launch {

                        val deleted =
                            withContext(Dispatchers.IO) {

                                val note = dao.findById(id)
                                    ?: return@withContext false

                                val result = dao.delete(note)

                                if (result > 0) {
                                    note.attachmentPath?.let {
                                        File(it).delete()
                                    }
                                }

                                result > 0
                            }

                        if (deleted) {
                            clearEditor()
                            show("Note deleted")
                        } else {
                            show("Note not found")
                        }
                    }
                }
                .show()
        }

        // Export selected note through SAF
        b.btnExport.setOnClickListener {

            val id = b.etId.text.toString().toIntOrNull()

            if (id == null) {
                show("Enter note ID")
                return@setOnClickListener
            }

            lifecycleScope.launch {

                val note = dao.findById(id)

                if (note == null) {
                    show("Note not found")
                } else {

                    exportText =
                        "${note.title}\n\n${note.body}"

                    exportNote.launch("note_${note.id}.txt")
                }
            }
        }

        // Live search
        b.etSearch.doAfterTextChanged {
            searchTerm.value = it.toString()
        }

        // Observe saved notes
        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                searchTerm.flatMapLatest { term ->

                    if (term.isBlank()) {
                        dao.all()
                    } else {
                        dao.search(term)
                    }

                }.collect { notes ->

                    val result = notes.joinToString("\n\n") {
                        "ID: ${it.id}\n" +
                                "Title: ${it.title}\n" +
                                "Body: ${it.body}\n" +
                                "Attachment: ${
                                    if (it.attachmentPath != null)
                                        "Yes"
                                    else "No"
                                }"
                    }

                    b.tvOutput.text =
                        "Total notes: ${notes.size}\n\n" +
                                result
                }
            }
        }
    }
}