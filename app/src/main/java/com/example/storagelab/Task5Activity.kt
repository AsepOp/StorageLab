package com.example.storagelab

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask5Binding
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException

class Task5Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask5Binding
    private var updatingUI = true

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    private fun settingsFlow() = dataStore.data.catch { e ->
        if (e is IOException) {
            emit(emptyPreferences())
        } else {
            throw e
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask5Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Save name and age
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0

            lifecycleScope.launch {
                dataStore.edit { prefs ->
                    prefs[Keys.NAME] = name
                    prefs[Keys.AGE] = age
                }
                show("Saved: $name, $age")
            }
        }

        // Read stored settings
        b.btnRead.setOnClickListener {
            lifecycleScope.launch {
                val prefs = settingsFlow().first()

                show("Name: ${prefs[Keys.NAME] ?: ""}")
                show("Age: ${prefs[Keys.AGE] ?: 0}")
                show("Dark mode: ${prefs[Keys.DARK] ?: false}")
                show("Font size: ${prefs[Keys.FONT_SIZE] ?: 1}")
            }
        }

        // Save dark mode
        b.swDark.setOnCheckedChangeListener { _, checked ->
            if (!updatingUI) {
                lifecycleScope.launch {
                    dataStore.edit { prefs ->
                        prefs[Keys.DARK] = checked
                    }
                }
            }
        }

        // Save font size
        b.rgFontSize.setOnCheckedChangeListener { _, checkedId ->
            if (!updatingUI) {
                val size = when (checkedId) {
                    R.id.rbSmall -> 0
                    R.id.rbLarge -> 2
                    else -> 1
                }

                lifecycleScope.launch {
                    dataStore.edit { prefs ->
                        prefs[Keys.FONT_SIZE] = size
                    }
                }
            }
        }

        // Observe all settings automatically
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsFlow().collect { prefs ->

                    val name = prefs[Keys.NAME] ?: ""
                    val age = prefs[Keys.AGE] ?: 0
                    val dark = prefs[Keys.DARK] ?: false
                    val size = prefs[Keys.FONT_SIZE] ?: 1

                    updatingUI = true

                    b.etName.setText(name)
                    b.etAge.setText(age.toString())
                    b.swDark.isChecked = dark

                    b.rgFontSize.check(
                        when (size) {
                            0 -> R.id.rbSmall
                            2 -> R.id.rbLarge
                            else -> R.id.rbMedium
                        }
                    )

                    b.tvLive.text =
                        "Current name: ${name.ifEmpty { "(none yet)" }}"

                    val fontSize = when (size) {
                        0 -> 14f
                        2 -> 24f
                        else -> 18f
                    }

                    b.tvLive.textSize = fontSize
                    b.tvOutput.textSize = fontSize

                    updatingUI = false

                    val mode = if (dark) {
                        AppCompatDelegate.MODE_NIGHT_YES
                    } else {
                        AppCompatDelegate.MODE_NIGHT_NO
                    }

                    if (AppCompatDelegate.getDefaultNightMode() != mode) {
                        AppCompatDelegate.setDefaultNightMode(mode)
                    }

                    Log.d("LAB", "collect: $name")
                }
            }
        }
    }
}