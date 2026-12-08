package com.example.storagelab

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.example.storagelab.databinding.ActivityTask4Binding

class Task4Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask4Binding

    private val prefs by lazy {
        getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }

    private val rememberPrefs by lazy {
        getSharedPreferences("remember_prefs", Context.MODE_PRIVATE)
    }

    private fun show(msg: String) {
        b.tvOutput.append("$msg\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask4Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Save using apply() through KTX
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0

            prefs.edit {
                putString("name", name)
                putInt("age", age)
                putBoolean("dark", true)
            }

            show("Saved (apply): $name, $age")
        }

        // Save using commit()
        b.btnCommit.setOnClickListener {
            val ok = prefs.edit()
                .putString("name", b.etName.text.toString())
                .commit()

            show("commit succeeded = $ok")
        }

        // Load saved values
        b.btnLoad.setOnClickListener {
            val name = prefs.getString("name", "")
            val age = prefs.getInt("age", 0)

            show("Loaded: name=$name, age=$age")

            prefs.all.forEach { (k, v) ->
                show("$k = $v (${v?.javaClass?.simpleName})")
            }
        }

        // Clear all preferences
        b.btnClear.setOnClickListener {
            prefs.edit().clear().apply()
            show("Preferences cleared")
        }

        // Remove only age
        b.btnRemoveAge.setOnClickListener {
            prefs.edit().remove("age").apply()
            show("Age removed")
        }

        // Restore remembered username
        val remembered = rememberPrefs.getBoolean("remember", false)

        b.cbRemember.isChecked = remembered

        if (remembered) {
            b.etUsername.setText(
                rememberPrefs.getString("username", "")
            )
        }

        // Save or remove remembered username
        b.btnRemember.setOnClickListener {
            val username = b.etUsername.text.toString()
            val checked = b.cbRemember.isChecked

            rememberPrefs.edit {
                putBoolean("remember", checked)

                if (checked) {
                    putString("username", username)
                } else {
                    remove("username")
                }
            }

            if (checked) {
                show("Username remembered: $username")
            } else {
                show("Remembered username removed")
            }
        }

        // Count screen openings
        val count = rememberPrefs.getInt("open_count", 0) + 1

        rememberPrefs.edit {
            putInt("open_count", count)
        }

        b.tvCounter.text = "Screen opened: $count times"
    }
}