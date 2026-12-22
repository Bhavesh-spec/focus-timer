package com.bhavesh.focustimer

import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

const val SESSION = 25 * 60

fun formatTime(seconds: Int) = "%02d:%02d".format(seconds / 60, seconds % 60)

data class TimerState(val left: Int = SESSION, val running: Boolean = false, val completed: Int = 0)

class TimerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("focus", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(TimerState(completed = prefs.getInt("completed", 0)))
    val state = _state.asStateFlow()
    private var job: Job? = null

    fun toggle() {
        if (_state.value.running) {
            job?.cancel()
            _state.update { it.copy(running = false) }
            return
        }
        val end = SystemClock.elapsedRealtime() + _state.value.left * 1000L
        _state.update { it.copy(running = true) }
        job = viewModelScope.launch {
            while (_state.value.left > 0) {
                delay(200)
                val left = ((end - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
                _state.update { it.copy(left = left) }
            }
            val done = _state.value.completed + 1
            prefs.edit().putInt("completed", done).apply()
            _state.value = TimerState(completed = done)
        }
    }

    fun reset() {
        job?.cancel()
        _state.update { TimerState(completed = it.completed) }
    }
}

class MainActivity : ComponentActivity() {
    private val vm: TimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { TimerScreen(vm) } } }
    }
}

@Composable
fun TimerScreen(vm: TimerViewModel) {
    val s by vm.state.collectAsState()
    Column(
        Modifier.safeDrawingPadding().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally
    ) {
        Text("Focus Timer", style = MaterialTheme.typography.headlineMedium)
        Text(formatTime(s.left), style = MaterialTheme.typography.displayLarge)
        LinearProgressIndicator(progress = { 1f - s.left / SESSION.toFloat() }, Modifier.fillMaxWidth())
        Button(onClick = vm::toggle) { Text(if (s.running) "Pause" else "Start") }
        TextButton(onClick = vm::reset) { Text("Reset") }
        Text("Sessions completed: ${s.completed}")
    }
}
