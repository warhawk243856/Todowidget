package com.example.todo

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class Task(val id: Long, val title: String)

private val Context.dataStore by preferencesDataStore("tasks")
private val KEY = stringPreferencesKey("pending")

object TaskStore {
    suspend fun load(c: Context): List<Task> = decode(c.dataStore.data.first()[KEY])

    suspend fun add(c: Context, title: String) =
        change(c) { it + Task(System.currentTimeMillis(), title) }

    // Completed tasks are deleted: only pending ones are ever shown.
    suspend fun complete(c: Context, id: Long) = change(c) { list -> list.filter { it.id != id } }

    suspend fun clear(c: Context) = change(c) { emptyList() }

    // edit {} is atomic, so rapid taps cannot overwrite each other.
    private suspend fun change(c: Context, f: (List<Task>) -> List<Task>) {
        c.dataStore.edit { p ->
            p[KEY] = JSONArray(f(decode(p[KEY])).map {
                JSONObject().put("id", it.id).put("title", it.title)
            }).toString()
        }
    }

    private fun decode(s: String?): List<Task> {
        val a = JSONArray(s ?: "[]")
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Task(o.getLong("id"), o.getString("title"))
        }
    }
}
