package pl.raillog.app.core.share

import android.content.Context
import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File

@Composable
fun ShareCardActionButton(
    content: ShareCardContent?,
    contentDescription: String = "Udostępnij kartę",
    enabled: Boolean = true,
    label: String? = null
) {
    val context = LocalContext.current
    var pendingContent by remember { mutableStateOf<ShareCardContent?>(null) }
    var showFormatDialog by remember { mutableStateOf(false) }
    var captureRequest by remember { mutableStateOf<ShareCardCaptureRequest?>(null) }
    var lastCaptureRequest by remember { mutableStateOf<ShareCardCaptureRequest?>(null) }
    var lastSharedFile by remember { mutableStateOf<File?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var nextToken by remember { mutableLongStateOf(0L) }

    fun shareFile(file: File) {
        try {
            context.startActivity(shareCardChooserIntent(context, file))
            lastSharedFile = null
            errorMessage = null
        } catch (_: ActivityNotFoundException) {
            lastSharedFile = file
            errorMessage = "Nie udało się otworzyć udostępniania. Spróbuj ponownie."
        } catch (_: Exception) {
            lastSharedFile = file
            errorMessage = "Nie udało się udostępnić karty. Sprawdź dostępne aplikacje i spróbuj ponownie."
        }
    }

    fun render(contentSnapshot: ShareCardContent, format: ShareCardFormat) {
        nextToken++
        val request = ShareCardCaptureRequest(contentSnapshot, format, nextToken)
        lastCaptureRequest = request
        lastSharedFile = null
        errorMessage = null
        captureRequest = request
    }

    val openFormatChooser = {
        val snapshot = content
        if (snapshot != null) {
            pendingContent = snapshot
            showFormatDialog = true
        } else {
            errorMessage = "Podsumowanie jest jeszcze wczytywane. Spróbuj ponownie."
        }
    }
    if (label == null) {
        IconButton(onClick = openFormatChooser, enabled = enabled) {
            Icon(Icons.Default.Share, contentDescription = contentDescription)
        }
    } else {
        TextButton(onClick = openFormatChooser, enabled = enabled) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(label, maxLines = 1)
        }
    }

    if (showFormatDialog) {
        AlertDialog(
            onDismissRequest = { showFormatDialog = false },
            title = { Text("Udostępnij kartę") },
            text = { Text("Wybierz format obrazu.") },
            dismissButton = {
                TextButton(onClick = { showFormatDialog = false }) {
                    Text("Anuluj")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        showFormatDialog = false
                        pendingContent?.let { render(it, ShareCardFormat.STORY) }
                    }) {
                        Text(ShareCardFormat.STORY.label)
                    }
                    TextButton(onClick = {
                        showFormatDialog = false
                        pendingContent?.let { render(it, ShareCardFormat.SQUARE) }
                    }) {
                        Text(ShareCardFormat.SQUARE.label)
                    }
                }
            }
        )
    }

    val activeRequest = captureRequest
    if (activeRequest != null) {
        Dialog(
            onDismissRequest = { captureRequest = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.38f)),
                contentAlignment = Alignment.Center
            ) {
                ShareCardRenderer(
                    content = activeRequest.content,
                    format = activeRequest.format,
                    onExported = { result ->
                        if (captureRequest?.token == activeRequest.token) {
                            captureRequest = null
                            result.fold(
                                onSuccess = { file -> shareFile(file) },
                                onFailure = {
                                    lastSharedFile = null
                                    lastCaptureRequest = activeRequest
                                    errorMessage = "Nie udało się utworzyć obrazu. Spróbuj ponownie."
                                }
                            )
                        }
                    }
                )
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Tworzę kartę PNG…")
                    }
                }
            }
        }
    }

    val currentError = errorMessage
    if (currentError != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("Nie udało się udostępnić") },
            text = { Text(currentError) },
            dismissButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text("Zamknij")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val file = lastSharedFile
                    if (file != null) {
                        shareFile(file)
                    } else {
                        lastCaptureRequest?.let { render(it.content, it.format) }
                    }
                }) {
                    Text("Ponów próbę")
                }
            }
        )
    }
}

private data class ShareCardCaptureRequest(
    val content: ShareCardContent,
    val format: ShareCardFormat,
    val token: Long
)
