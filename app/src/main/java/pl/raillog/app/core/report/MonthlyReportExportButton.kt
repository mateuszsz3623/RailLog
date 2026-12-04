package pl.raillog.app.core.report

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.repository.DutyRepository
import java.io.File
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

@Composable
fun MonthlyReportExportButton(
    repository: DutyRepository,
    preferences: AppPreferences,
    month: YearMonth,
    distanceEnabled: Boolean,
    amountsEnabled: Boolean = false,
    rateGrosz: Long = 45L,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(preferences.monthlyReportPersonName) }
    var creating by remember { mutableStateOf(false) }
    var pendingPdfPath by rememberSaveable { mutableStateOf<String?>(null) }
    val fileName = "RailLog_Raport_${month.format(DateTimeFormatter.ofPattern("yyyy_MM"))}.pdf"

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        val source = pendingPdfPath?.let(::File)
        pendingPdfPath = null
        if (source != null) {
            scope.launch {
                val error = withContext(Dispatchers.IO) {
                    try {
                        if (uri != null) {
                            context.contentResolver.openOutputStream(uri, "wt")?.use { output -> source.inputStream().use { it.copyTo(output) } }
                                ?: throw java.io.IOException("Nie można otworzyć pliku")
                        }
                        null
                    } catch (e: Exception) { e.localizedMessage ?: "nieznany błąd" }
                    finally { source.delete() }
                }
                if (uri != null) Toast.makeText(context, if (error == null) "Zapisano raport PDF" else "Nie udało się zapisać PDF: $error", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun createPdf(save: Boolean) {
        if (creating) return
        creating = true
        val reportName = name.trim()
        preferences.monthlyReportPersonName = reportName
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val duties = repository.getAllDuties().first()
                    val report = MonthlyReportBuilder.build(
                        month, duties, distanceEnabled, amountsEnabled, rateGrosz,
                        normMinutes = preferences.workingTimeNormMinutes(month)
                    )
                    val bytes = MonthlyReportPdf.create(context, report, reportName.ifEmpty { null })
                    val directory = File(context.cacheDir, "monthly-reports").apply { mkdirs() }
                    File.createTempFile("RailLog_Raport_${month.format(DateTimeFormatter.ofPattern("yyyy_MM"))}_", ".pdf", directory)
                        .apply { writeBytes(bytes) }
                }
                showDialog = false
                if (save) {
                    pendingPdfPath = file.absolutePath
                    saveLauncher.launch(fileName)
                } else {
                    val uri = withContext(Dispatchers.IO) {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Raport RailLog · ${MonthlyReportBuilder.titleMonth(month)}")
                        clipData = android.content.ClipData.newRawUri("Raport RailLog", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try { context.startActivity(Intent.createChooser(send, "Udostępnij raport PDF")) }
                    catch (_: android.content.ActivityNotFoundException) {
                        Toast.makeText(context, "Brak aplikacji do udostępnienia PDF", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Nie udało się przygotować PDF: ${e.localizedMessage ?: "błąd"}", Toast.LENGTH_LONG).show()
            } finally { creating = false }
        }
    }

    Button(onClick = { name = preferences.monthlyReportPersonName; showDialog = true }, modifier = modifier) {
        Text("RAPORT PDF")
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { if (!creating) showDialog = false },
            title = { Text("Raport miesięczny PDF") },
            text = {
                Column {
                    Text("${MonthlyReportBuilder.titleMonth(month)} · służby i podsumowanie")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(120) },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        singleLine = true,
                        label = { Text("Imię i nazwisko (opcjonalnie)") }
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !creating, onClick = { createPdf(save = true) }) { Text(if (creating) "Przygotowuję…" else "Zapisz") }
            },
            dismissButton = {
                Column {
                    TextButton(enabled = !creating, onClick = { createPdf(save = false) }) { Text("Udostępnij") }
                    TextButton(enabled = !creating, onClick = { showDialog = false }) { Text("Anuluj") }
                }
            }
        )
    }

}
