package com.irblaster.app.ui

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.irblaster.app.data.Remote
import com.irblaster.app.data.RemoteStore
import com.irblaster.app.ir.FlipperIrFormat
import com.irblaster.app.ir.IrEncoder
import com.irblaster.app.ir.IrSignal
import com.irblaster.app.ir.IrTransmitter

private sealed interface Screen {
    data object Remotes : Screen
    data class Detail(val remoteName: String) : Screen
}

private val mainHandler = Handler(Looper.getMainLooper())

private fun onMain(block: () -> Unit) {
    mainHandler.post(block)
}

/** Sends one code on a background thread. Errors are reported on the UI thread. */
private fun sendInBackground(transmitter: IrTransmitter, signal: IrSignal, onError: (String) -> Unit) {
    Thread {
        try {
            transmitter.send(IrEncoder.toWave(signal))
        } catch (e: Exception) {
            onMain { onError(e.message ?: "Send failed") }
        }
    }.start()
}

@Composable
fun IrBlasterApp(store: RemoteStore, transmitter: IrTransmitter) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf<Screen>(Screen.Remotes) }
    var revision by remember { mutableIntStateOf(0) }
    val remotes = remember(revision) { store.list() }
    val onError: (String) -> Unit = { message ->
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Surface(Modifier.fillMaxSize()) {
        when (val current = screen) {
            Screen.Remotes -> RemotesScreen(
                remotes = remotes,
                emitterAvailable = transmitter.isAvailable,
                onOpen = { name -> screen = Screen.Detail(name) },
                onCreate = { name -> screen = Screen.Detail(store.create(name)) },
                onImport = { name, text ->
                    val saved = store.importText(name, text)
                    if (saved == null) {
                        onError("That file has no valid IR buttons")
                    } else {
                        revision++
                        screen = Screen.Detail(saved)
                    }
                },
                onError = onError,
            )

            is Screen.Detail -> {
                val remote = remember(current, revision) {
                    store.load(current.remoteName) ?: Remote(current.remoteName, emptyList())
                }
                RemoteDetailScreen(
                    remote = remote,
                    transmitter = transmitter,
                    onBack = {
                        revision++
                        screen = Screen.Remotes
                    },
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${remote.name}.ir")
                            putExtra(Intent.EXTRA_TEXT, FlipperIrFormat.write(remote.signals))
                        }
                        context.startActivity(Intent.createChooser(intent, "Share remote"))
                    },
                    onDelete = {
                        store.delete(current.remoteName)
                        revision++
                        screen = Screen.Remotes
                    },
                    onError = onError,
                )
            }
        }
    }
}

@Composable
private fun RemotesScreen(
    remotes: List<Remote>,
    emitterAvailable: Boolean,
    onOpen: (String) -> Unit,
    onCreate: (String) -> Unit,
    onImport: (String, String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text == null) {
                onError("Could not read that file")
            } else {
                val name = uri.lastPathSegment
                    ?.substringAfterLast('/')
                    ?.substringBeforeLast('.')
                    ?: "Imported remote"
                onImport(name, text)
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Remotes", style = MaterialTheme.typography.headlineMedium)

        if (!emitterAvailable) {
            Text(
                "This phone has no IR emitter, so nothing can be sent.",
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showCreate = true }) { Text("New") }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("Import .ir") }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(remotes) { remote ->
                Card(onClick = { onOpen(remote.name) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(remote.name, style = MaterialTheme.typography.titleMedium)
                        Text("${remote.signals.size} buttons", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showCreate) {
        NameDialog(
            title = "New remote",
            confirmLabel = "Create",
            onDismiss = { showCreate = false },
            onConfirm = { name ->
                showCreate = false
                onCreate(name)
            },
        )
    }
}

@Composable
private fun RemoteDetailScreen(
    remote: Remote,
    transmitter: IrTransmitter,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onError: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text(remote.name, style = MaterialTheme.typography.headlineSmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShare) { Text("Share") }
            OutlinedButton(onClick = onDelete) { Text("Delete") }
        }

        if (remote.signals.isEmpty()) {
            Text("No buttons yet. Import a .ir file to add some.", style = MaterialTheme.typography.bodyMedium)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(remote.signals) { signal ->
                Button(
                    onClick = { sendInBackground(transmitter, signal, onError) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(signal.name)
                }
            }
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    confirmLabel: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Name") },
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
