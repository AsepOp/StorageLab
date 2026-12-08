package com.example.storagelab

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore

val Context.campusDataStore by preferencesDataStore(
    name = "campus_settings"
)

object CampusKeys {
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
}