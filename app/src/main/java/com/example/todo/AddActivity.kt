package com.example.todo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AddActivity : ComponentActivity() {
    private var saving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = dynamicDarkColorScheme(this)) {
                var text by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
                val focus = remember { FocusRequester() }
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("New task") },
                    text = {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it.take(200) },
                            modifier = Modifier.focusRequester(focus),
                            placeholder = { Text("What needs doing?") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { save(text) })
                        )
                        LaunchedEffect(Unit) { focus.requestFocus() }
                    },
                    confirmButton = {
                        TextButton(onClick = { save(text) }, enabled = text.isNotBlank()) { Text("Add") }
                    },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel") } }
                )
            }
        }
    }

    private fun save(text: String) {
        if (text.isBlank() || saving) return
        saving = true
        lifecycleScope.launch {
            TaskStore.add(applicationContext, text.trim())
            TodoWidget.taskAdded(applicationContext)
            finish()
        }
    }
}
