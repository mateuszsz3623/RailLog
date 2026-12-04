package pl.raillog.app.presentation.settings

import android.content.Context
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.app.TimePickerDialog
import androidx.core.content.ContextCompat
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import pl.raillog.app.BuildConfig
import pl.raillog.app.R
import pl.raillog.app.core.designsystem.AppThemeMode
import pl.raillog.app.core.designsystem.component.RailLogAppIcon
import pl.raillog.app.core.designsystem.component.FormSectionHeader
import pl.raillog.app.core.designsystem.component.StatusBadge
import pl.raillog.app.core.designsystem.component.TechnicalCard
import pl.raillog.app.core.util.GOOGLE_PLAY_MARKET_URL
import pl.raillog.app.core.util.GOOGLE_PLAY_WEB_URL
import pl.raillog.app.core.drive.DriveSession
import pl.raillog.app.core.drive.DriveFile
import pl.raillog.app.core.calendar.CalendarSync
import pl.raillog.app.core.report.MonthlyReportExportButton
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.repository.DutyRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    themeMode: AppThemeMode,
    onThemeModeChanged: (AppThemeMode) -> Unit,
    focusPlanSection: Boolean = false,
    onPlanSectionFocused: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    reportRepository: DutyRepository? = null,
    reportPreferences: AppPreferences? = null,
    distanceEnabled: Boolean = false
) {
    val context = LocalContext.current
    val isProcessing by viewModel.isProcessing.collectAsState()
    val driveConnected by viewModel.driveConnected.collectAsState()
    val driveInterval by viewModel.driveInterval.collectAsState()
    val driveWifiOnly by viewModel.driveWifiOnly.collectAsState()
    val driveLastBackup by viewModel.driveLastBackup.collectAsState()
    val driveFiles by viewModel.driveFiles.collectAsState()
    val calendarChoices by viewModel.calendars.collectAsState()
    val selectedCalendarId by viewModel.calendarId.collectAsState()
    val selectedCalendar = calendarChoices.firstOrNull { it.id == selectedCalendarId }
    val calendarRemoving by viewModel.calendarRemoving.collectAsState()
    val calendarDutyList by viewModel.calendarDutiesList.collectAsState()
    val calendarSelected by viewModel.calendarSelected.collectAsState()
    val calendarFrom by viewModel.calendarFrom.collectAsState()
    val calendarTo by viewModel.calendarTo.collectAsState()
    val calendarRangeError by viewModel.calendarRangeError.collectAsState()
    val calendarAdding by viewModel.calendarAdding.collectAsState()
    val calendarBusy = calendarAdding || calendarRemoving
    var showCalendarDutyPicker by remember { mutableStateOf(false) }
    var showCalendarFromPicker by remember { mutableStateOf(false) }
    var showCalendarToPicker by remember { mutableStateOf(false) }
    var showCalendarPicker by remember { mutableStateOf(false) }
    var showCalendarClearConfirmation by remember { mutableStateOf(false) }
    var pendingCalendarAction by remember { mutableStateOf<String?>(null) }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result.values.all { it }
        if (granted) {
            viewModel.loadCalendars()
            if (pendingCalendarAction == "picker") showCalendarPicker = true
            else if (pendingCalendarAction == "add") viewModel.addSelectedCalendarDuties()
        } else Toast.makeText(context, "Zezwól na dostęp do kalendarza w ustawieniach telefonu", Toast.LENGTH_LONG).show()
        pendingCalendarAction = null
    }
    fun requestCalendarPermission(action: String) {
        if (CalendarSync.hasPermissions(context)) {
            viewModel.loadCalendars()
            if (action == "picker") showCalendarPicker = true
            else if (action == "add") viewModel.addSelectedCalendarDuties()
        } else {
            pendingCalendarAction = action
            calendarPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
        }
    }

    val autoBackupInfo by viewModel.autoBackupInfo.collectAsState()
    val planInfo by viewModel.planInfo.collectAsState()
    val planLinkInput by viewModel.planLinkInput.collectAsState()
    val planLinkState by viewModel.planLinkState.collectAsState()
    val planLinkLoading by viewModel.planLinkLoading.collectAsState()
    val distanceEnabled by viewModel.distanceEnabled.collectAsState()
    val amountsEnabled by viewModel.kilometerAmountsEnabled.collectAsState()
    val rateGrosz by viewModel.kilometerRateGrosz.collectAsState()
    var rateText by remember { mutableStateOf("${rateGrosz / 100},${(rateGrosz % 100).toString().padStart(2, '0')}") }
    var rateError by remember { mutableStateOf(false) }
    val afterDutyReminder by viewModel.afterDutyReminder.collectAsState()
    val dailyReminder by viewModel.dailyReminder.collectAsState()
    val dailyTime by viewModel.dailyTime.collectAsState()
    var pendingReminderOption by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val option = pendingReminderOption
        pendingReminderOption = null
        if (granted && option == "after") viewModel.setAfterDutyReminder(true)
        else if (granted && option == "daily") viewModel.setDailyReminder(true)
        else Toast.makeText(context, "Zezwól na powiadomienia w ustawieniach telefonu, aby otrzymywać przypomnienia", Toast.LENGTH_LONG).show()
    }
    val driveSession = remember(context) { DriveSession(context) }
    val driveAuthorizationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            runCatching { driveSession.resultFromIntent(result.data!!) }
                .onSuccess { if (driveSession.token(it) != null) viewModel.setDriveConnected(true) }
                .onFailure { Toast.makeText(context, "Nie udało się połączyć z Dyskiem Google", Toast.LENGTH_LONG).show() }
        }
    }
    var showDriveRestoreList by remember { mutableStateOf(false) }
    var showDriveBackupConfirm by remember { mutableStateOf(false) }
    val driveFilesLoading by viewModel.driveFilesLoading.collectAsState()
    fun requestReminderPermission(option: String, enabled: Boolean) {
        if (!enabled) {
            if (option == "after") viewModel.setAfterDutyReminder(false) else viewModel.setDailyReminder(false)
        } else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingReminderOption = option
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (option == "after") viewModel.setAfterDutyReminder(true) else viewModel.setDailyReminder(true)
    }
    val backfillPreview by viewModel.backfillPreview.collectAsState()

    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showUndoDialog by remember { mutableStateOf(false) }
    var showClearPlanDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settingsListState = rememberLazyListState()

    LaunchedEffect(focusPlanSection) {
        if (focusPlanSection) {
            settingsListState.animateScrollToItem(2)
            onPlanSectionFocused()
        }
    }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    // File Picker for restoring backup
    val restoreFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val content = inputStream?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    pendingRestoreJson = content
                    showRestoreConfirmDialog = true
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd odczytu pliku: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Import planu służb z pliku .ics (limit 2 MB, odczyt poza głównym wątkiem)
    val planFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { readAtMost(it, MAX_PLAN_BYTES + 1) }
                        when {
                            bytes == null -> Result.failure(java.io.IOException("Nie można otworzyć pliku"))
                            bytes.size > MAX_PLAN_BYTES -> Result.failure(java.io.IOException("Plik jest większy niż 2 MB"))
                            else -> Result.success(String(bytes, Charsets.UTF_8))
                        }
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
                val text = result.getOrNull()
                when {
                    text == null -> Toast.makeText(
                        context, "Błąd odczytu pliku: ${result.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_LONG
                    ).show()
                    !text.contains("BEGIN:VCALENDAR", ignoreCase = true) -> Toast.makeText(
                        context, "To nie jest plik kalendarza (.ics)", Toast.LENGTH_LONG
                    ).show()
                    else -> viewModel.importPlan(text)
                }
            }
        }
    }

    // Zapis kopii JSON do pliku wskazanego przez użytkownika
    var pendingFileContent by remember { mutableStateOf<String?>(null) }
    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingFileContent
        pendingFileContent = null
        if (uri != null && content != null) {
            scope.launch {
                val error = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                            ?: throw java.io.IOException("Nie można otworzyć pliku")
                        null
                    } catch (e: Exception) {
                        e.localizedMessage ?: "nieznany błąd"
                    }
                }
                Toast.makeText(
                    context,
                    if (error == null) "Zapisano kopię do pliku ✓" else "Błąd zapisu pliku: $error",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.SaveToFile -> {
                    pendingFileContent = event.content
                    saveFileLauncher.launch(event.filename)
                }
                is SettingsEvent.ShareContent -> {
                    shareContent(context, event.content, event.mimeType, event.filename)
                }
                is SettingsEvent.ShareBackupToDrive -> {
                    try {
                        val uri = withContext(Dispatchers.IO) {
                            val backupDirectory = File(context.cacheDir, "backup").apply { mkdirs() }
                            val file = File(backupDirectory, event.filename)
                            val atomicFile = android.util.AtomicFile(file)
                            val output = atomicFile.startWrite()
                            try {
                                output.write(event.content.toByteArray(Charsets.UTF_8))
                                atomicFile.finishWrite(output)
                            } catch (e: Exception) {
                                atomicFile.failWrite(output)
                                throw e
                            }
                            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        }
                        val intent = createBackupShareIntent(uri)
                        try {
                            context.startActivity(intent)
                        } catch (_: android.content.ActivityNotFoundException) {
                            intent.setPackage(null)
                            context.startActivity(Intent.createChooser(intent, "Wyślij kopię"))
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Toast.makeText(context, "Nie udało się przygotować kopii: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
                is SettingsEvent.RestoreBackupContent -> {
                    pendingRestoreJson = event.json
                    showRestoreConfirmDialog = true
                }
                is SettingsEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                is SettingsEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ustawienia i Dane",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = settingsListState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings-list")
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: THEME SELECTION
            item {
                Spacer(modifier = Modifier.height(4.dp))
                FormSectionHeader(title = "WYGLĄD")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalSectionIcon(Icons.Default.Palette)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "MOTYW APLIKACJI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        ThemeOptionRow(
                            title = "Ciemny (Grafitowy)",
                            subtitle = "Głębokie grafity, wysoki kontrast, idealny w kabinie",
                            selected = themeMode == AppThemeMode.DARK,
                            onClick = { onThemeModeChanged(AppThemeMode.DARK) }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        ThemeOptionRow(
                            title = "Jasny (Technical Precision)",
                            subtitle = "Czysta stalowa biel, wysoka czytelność w pełnym słońcu",
                            selected = themeMode == AppThemeMode.LIGHT,
                            onClick = { onThemeModeChanged(AppThemeMode.LIGHT) }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        ThemeOptionRow(
                            title = "Zgodny z systemem Android",
                            subtitle = "Dopasowuje się automatycznie do trybu telefonu",
                            selected = themeMode == AppThemeMode.SYSTEM,
                            onClick = { onThemeModeChanged(AppThemeMode.SYSTEM) }
                        )
                    }
                }
            }

            // Section: LICZENIE KILOMETRÓW
            item {
                FormSectionHeader(title = "SŁUŻBY")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = distanceEnabled,
                                role = Role.Switch,
                                onValueChange = viewModel::setDistanceEnabled
                            )
                        ) {
                            TonalSectionIcon(Icons.Default.Route)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Licz kilometry", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("Wpisuj km przy odcinkach — trasy zapamiętują się same", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = distanceEnabled, onCheckedChange = null)
                        }
                        if (distanceEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth().toggleable(value = amountsEnabled, role = Role.Switch, onValueChange = viewModel::setKilometerAmountsEnabled),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Pokazuj kwoty za kilometry", style = MaterialTheme.typography.titleSmall)
                                    Text("Kwoty będą widoczne na ekranach służb, kalendarza i statystyk.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = amountsEnabled, onCheckedChange = null)
                            }
                            if (amountsEnabled) {
                                OutlinedTextField(
                                    value = rateText,
                                    onValueChange = { value -> rateText = value; rateError = value.isNotBlank() && parseKilometerRateGrosz(value) == null },
                                    label = { Text("Stawka za 1 km") },
                                    suffix = { Text("zł/km") },
                                    supportingText = { Text(if (rateError) "Wpisz dodatnią kwotę z maksymalnie 2 miejscami po przecinku." else "Podpowiedź: 0,45 zł/km. Aktualna stawka przelicza także historię.") },
                                    isError = rateError,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = {
                                    val parsed = parseKilometerRateGrosz(rateText)
                                    rateError = parsed == null
                                    if (parsed != null) { viewModel.setKilometerRateGrosz(parsed); rateText = "${parsed / 100},${(parsed % 100).toString().padStart(2, '0')}" }
                                }, enabled = parseKilometerRateGrosz(rateText) != null, modifier = Modifier.fillMaxWidth()) { Text("Zapisz stawkę") }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(onClick = viewModel::previewDistanceBackfill, enabled = !isProcessing, modifier = Modifier.fillMaxWidth()) {
                                Text("Uzupełnij km w starych służbach")
                            }
                        }
                    }
                }
            }

            // Section: PLAN SŁUŻB (opcjonalnie)
            item {
                FormSectionHeader(title = "PLAN SŁUŻB")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalSectionIcon(Icons.Default.CalendarMonth)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Plan z pliku .ics", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Jeśli pracodawca udostępnia plan w pliku .ics, wczytaj go. Bez pliku aplikacja działa normalnie.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { planFilePickerLauncher.launch(arrayOf("*/*")) },
                            enabled = !isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("IMPORTUJ PLAN (.ics)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Wczytaj plan z prywatnego linku iCalendar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = planLinkInput,
                            onValueChange = viewModel::onPlanLinkInputChanged,
                            enabled = !planLinkLoading,
                            singleLine = true,
                            label = { Text("Adres HTTPS lub webcal://") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (planLinkState.url.isNotBlank()) {
                            Text(
                                "Z linku · odświeżono ${formatPlanRefreshTime(planLinkState.lastRefreshAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = viewModel::importPlanFromLink,
                            enabled = !planLinkLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (planLinkLoading) "POBIERANIE PLANU…" else "WCZYTAJ Z LINKU")
                        }
                        if (planLinkState.url.isNotBlank()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = viewModel::refreshPlanLinkNow, enabled = !planLinkLoading) { Text("Odśwież teraz") }
                                TextButton(onClick = viewModel::disconnectPlanLink) { Text("Odłącz link") }
                            }
                        }
                        planInfo?.let { info ->
                            val fmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Wczytany plan: ${info.from.format(fmt)} – ${info.to.format(fmt)} · ${info.count} służb",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = { showClearPlanDialog = true }) {
                                Text("WYCZYŚĆ PLAN", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                FormSectionHeader(title = "KALENDARZ")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Dodawanie zapisuje wybrane służby jednorazowo w kalendarzu Androida. Późniejsza synchronizacja z Google zależy od dostawcy kalendarza.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { requestCalendarPermission("picker") }, enabled = !calendarBusy, modifier = Modifier.fillMaxWidth()) {
                            Text(calendarChoices.firstOrNull { it.id == selectedCalendarId }?.let { "${it.displayName} · ${it.accountName}" }
                                ?: "WYBIERZ KALENDARZ")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showCalendarFromPicker = true }, enabled = !calendarBusy, modifier = Modifier.weight(1f)) {
                                Text("Od: ${calendarFrom.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}")
                            }
                            OutlinedButton(onClick = { showCalendarToPicker = true }, enabled = !calendarBusy, modifier = Modifier.weight(1f)) {
                                Text("Do: ${calendarTo.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}")
                            }
                        }
                        calendarRangeError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        when {
                            selectedCalendarId < 0 -> Text("Najpierw wybierz kalendarz z prawem zapisu.", style = MaterialTheme.typography.bodySmall)
                            calendarChoices.none { it.id == selectedCalendarId } -> Text("Brak dostępu do wybranego kalendarza. Sprawdź zgodę Androida lub wybierz inny.", style = MaterialTheme.typography.bodySmall)
                            calendarDutyList.isEmpty() -> Text("Brak zapisanych służb w tym zakresie.", style = MaterialTheme.typography.bodySmall)
                            else -> Text("Wyniki: ${calendarDutyList.size}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { viewModel.selectAllCalendarDuties() }, enabled = calendarDutyList.isNotEmpty() && !calendarBusy, modifier = Modifier.fillMaxWidth()) {
                            Text("ZAZNACZ WSZYSTKIE WYNIKI")
                        }
                        Text("Zaznaczono: ${calendarSelected.size}")
                        OutlinedButton(onClick = { showCalendarDutyPicker = true }, enabled = calendarDutyList.isNotEmpty() && !calendarBusy, modifier = Modifier.fillMaxWidth()) {
                            Text("WYBIERZ SŁUŻBY")
                        }
                        Button(
                            onClick = { if (selectedCalendarId >= 0 && calendarSelected.isNotEmpty()) requestCalendarPermission("add") },
                            enabled = selectedCalendarId >= 0 && calendarSelected.isNotEmpty() && !calendarBusy && calendarRangeError == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (calendarAdding) "DODAWANIE…" else "DODAJ ZAZNACZONE DO KALENDARZA")
                        }
                        OutlinedButton(onClick = { showCalendarClearConfirmation = true }, enabled = !calendarBusy, modifier = Modifier.fillMaxWidth()) {
                            Text(if (calendarRemoving) "USUWANIE WYDARZEŃ…" else "USUŃ WYDARZENIA RAILLOG Z KALENDARZA")
                        }
                    }
                }
            }

            // Sekcja przypomnień tuż za planem
            item {
                FormSectionHeader(title = "PRZYPOMNIENIA")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        ReminderSwitchRow("Przypominaj po służbie z planu", afterDutyReminder) { requestReminderPermission("after", it) }
                        Spacer(modifier = Modifier.height(8.dp))
                        ReminderSwitchRow("Codzienne przypomnienie", dailyReminder) { requestReminderPermission("daily", it) }
                        if (dailyReminder) {
                            TextButton(onClick = {
                                val parts = dailyTime.split(":")
                                TimePickerDialog(context, { _, hour, minute -> viewModel.setDailyTime("%02d:%02d".format(hour, minute)) },
                                    parts.getOrNull(0)?.toIntOrNull() ?: 21, parts.getOrNull(1)?.toIntOrNull() ?: 0, true).show()
                            }) { Text("Godzina: $dailyTime") }
                        }
                    }
                }
            }

            // Section 2: BACKUP & RESTORE
            item {
                FormSectionHeader(title = "DANE I KOPIE")
                FormSectionHeader(title = "KOPIA ZAPASOWA I PRZYWRACANIE")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kopia na Dysku Google", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(if (driveConnected) "Połączono · ostatnia kopia: ${if (driveLastBackup > 0) formatBackupTime(driveLastBackup) else "brak"}" else "Nie połączono", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val result = runCatching { withContext(Dispatchers.IO) { driveSession.authorization() } }.getOrNull()
                                    if (result == null) Toast.makeText(context, "Nie udało się rozpocząć połączenia", Toast.LENGTH_LONG).show()
                                    else {
                                        val pendingIntent = driveSession.resolution(result)
                                        if (pendingIntent != null) driveAuthorizationLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                                        else if (driveSession.token(result) != null) viewModel.setDriveConnected(true)
                                    }
                                }
                            }, modifier = Modifier.weight(1f)) { Text(if (driveConnected) "Połącz ponownie" else "Połącz z Dyskiem Google") }
                            if (driveConnected) TextButton(onClick = viewModel::disconnectDrive) { Text("Odłącz") }
                        }
                        Text("Częstotliwość kopii", style = MaterialTheme.typography.labelLarge)
                        Column {
                            listOf(0 to "Wyłączona", 1 to "Codziennie", 7 to "Co tydzień").forEach { (days, label) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = driveInterval == days, enabled = driveConnected, onClick = { viewModel.setDriveInterval(days) })
                                    Text(label, color = if (driveConnected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tylko przez Wi-Fi", modifier = Modifier.weight(1f))
                            Switch(checked = driveWifiOnly, enabled = driveConnected, onCheckedChange = viewModel::setDriveWifiOnly)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showDriveBackupConfirm = true }, enabled = driveConnected, modifier = Modifier.weight(1f)) { Text("Zrób kopię teraz") }
                            OutlinedButton(onClick = { viewModel.loadDriveBackups(); showDriveRestoreList = true }, enabled = driveConnected, modifier = Modifier.weight(1f)) { Text("Przywróć z Dysku") }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalSectionIcon(Icons.Default.Backup)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Kopia zapasowa (Pełny backup)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Zapisz wszystkie swoje służby w jednym pliku, aby przenieść je na inny telefon.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = viewModel::exportJson,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Icon(imageVector = Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("UTWÓRZ KOPIĘ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { restoreFilePickerLauncher.launch(arrayOf("application/json", "text/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PRZYWRÓĆ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "Plik możesz wybrać też z Dysku Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = viewModel::shareBackupToDrive,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                        ) {
                            Icon(imageVector = Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wyślij kopię na Dysk Google", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = viewModel::saveJsonToFile,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Icon(imageVector = Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ZAPISZ DO PLIKU", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        autoBackupInfo?.let { info ->
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { showUndoDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("PRZYWRÓĆ DANE SPRZED OSTATNIEJ ZMIANY", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Kopia z ${formatBackupTime(info.timestamp)} · ${info.dutiesCount} służb",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: EXPORT
            item {
                FormSectionHeader(title = "EKSPORT DANYCH")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalSectionIcon(Icons.Default.TableChart)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Eksport do CSV (Excel)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Polskie kodowanie UTF-8 z BOM, separator średnik (;). Bezproblemowe otwarcie w programie Excel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = viewModel::exportCsv,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                        ) {
                            Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GENERUJ PLIK CSV", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }

                        if (reportRepository != null && reportPreferences != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            MonthlyReportExportButton(
                                repository = reportRepository,
                                preferences = reportPreferences,
                                month = java.time.YearMonth.now(),
                                distanceEnabled = distanceEnabled,
                                amountsEnabled = amountsEnabled,
                                rateGrosz = rateGrosz,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Eksport do JSON",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Czysty format strukturalny dla integracji i zaawansowanych kopii.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = viewModel::exportJson,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Icon(imageVector = Icons.Default.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("POBIERZ JSON", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Section 4: PRIVACY & ABOUT
            item {
                FormSectionHeader(title = "PRYWATNOŚĆ")
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(54.dp)
                            ) {
                                RailLogAppIcon(modifier = Modifier.fillMaxSize())
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "RAILLOG",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Dziennik służb maszynisty",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TonalSectionIcon(Icons.Default.Security, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Prywatność",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "RailLog nie wymaga konta ani nie wyświetla reklam. Wpisy są domyślnie na urządzeniu. Kopia systemowa zależy od ustawień Androida. Kopię JSON możesz udostępnić ręcznie. Kopię na Dysku Google i odświeżanie planu z podanego linku możesz włączyć w Ustawieniach. W wersji z Google Play RailLog automatycznie sprawdza aktualizacje.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Wersja:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            StatusBadge(text = "RailLog ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Krótki skrót do ekranu informacji o aplikacji
            item {
                FormSectionHeader(title = "O APLIKACJI")
                TechnicalCard(modifier = Modifier.fillMaxWidth(), onClick = onNavigateToAbout) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val darkBackground = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        Image(painterResource(if (darkBackground) R.drawable.ic_nivemi_logo_on_dark else R.drawable.ic_nivemi_logo_on_light), "Logo NIVEMI", Modifier.width(92.dp).height(22.dp))
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Otwórz O aplikacji")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCalendarDutyPicker) {
        AlertDialog(
            onDismissRequest = { showCalendarDutyPicker = false },
            title = { Text("Wybierz zapisane służby") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(calendarDutyList, key = { it.id }) { duty ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = duty.id in calendarSelected,
                                enabled = !calendarBusy,
                                onCheckedChange = { viewModel.toggleCalendarDuty(duty.id, it) }
                            )
                            Column {
                                Text(duty.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), style = MaterialTheme.typography.bodySmall)
                                Text("${duty.displayRouteWithPassengers} · ${duty.startTime ?: "—"}–${duty.endTime ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCalendarDutyPicker = false }) {
                    Text("GOTOWE · ${calendarSelected.size}")
                }
            }
        )
    }

    if (showCalendarFromPicker || showCalendarToPicker) {
        val editingFrom = showCalendarFromPicker
        val initialDate = if (editingFrom) calendarFrom else calendarTo
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = {
                showCalendarFromPicker = false
                showCalendarToPicker = false
            },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        if (editingFrom) viewModel.setCalendarRange(selected, calendarTo)
                        else viewModel.setCalendarRange(calendarFrom, selected)
                    }
                    showCalendarFromPicker = false
                    showCalendarToPicker = false
                }) {
                    Text("WYBIERZ")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCalendarFromPicker = false
                    showCalendarToPicker = false
                }) {
                    Text("ANULUJ")
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showCalendarPicker) {
        AlertDialog(
            onDismissRequest = { showCalendarPicker = false },
            title = { Text("Wybierz kalendarz") },
            text = {
                if (calendarChoices.isEmpty()) Text("Nie znaleziono kalendarzy z prawem zapisu.")
                else Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    calendarChoices.forEach { calendar ->
                        TextButton(onClick = {
                            viewModel.selectCalendar(calendar.id)
                            showCalendarPicker = false
                        }) {
                            Text("${calendar.displayName} · ${calendar.accountName}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCalendarPicker = false }) { Text("Zamknij") } }
        )
    }

    if (showCalendarClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showCalendarClearConfirmation = false },
            title = { Text("Usunąć wydarzenia RailLog?") },
            text = { Text("Usuniemy oznaczone wydarzenia RailLog z kalendarza ${selectedCalendar?.displayName ?: ""}.") },
            confirmButton = {
                TextButton(
                    enabled = selectedCalendar != null && !calendarBusy,
                    onClick = {
                        showCalendarClearConfirmation = false
                        viewModel.removeCalendarEvents()
                    }
                ) {
                    Text("Usuń wydarzenia")
                }
            },
            dismissButton = { TextButton(onClick = { showCalendarClearConfirmation = false }) { Text("Anuluj") } }
        )
    }

    if (showDriveRestoreList) {
        AlertDialog(
            onDismissRequest = { showDriveRestoreList = false },
            title = { Text("Kopie na Dysku Google") },
            text = {
                if (driveFilesLoading) CircularProgressIndicator()
                else if (driveFiles.isEmpty()) Text("Nie znaleziono kopii RailLog na Dysku Google.")
                else Column {
                    driveFiles.forEach { file ->
                        TextButton(onClick = { showDriveRestoreList = false; viewModel.restoreDriveBackup(file) }) {
                            Text("${file.name} · ${file.size?.let { "$it B" } ?: "rozmiar nieznany"}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDriveRestoreList = false }) { Text("Zamknij") } }
        )
    }

    if (showDriveBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showDriveBackupConfirm = false },
            title = { Text("Utworzyć kopię na Dysku?") },
            text = { Text("Zapiszemy aktualne służby w prywatnym folderze danych RailLog na Dysku Google.") },
            confirmButton = { TextButton(onClick = { showDriveBackupConfirm = false; viewModel.runDriveBackupNow() }) { Text("Utwórz kopię") } },
            dismissButton = { TextButton(onClick = { showDriveBackupConfirm = false }) { Text("Anuluj") } }
        )
    }


    backfillPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDistanceBackfillPreview,
            title = { Text("Uzupełnić zapisane km?", fontWeight = FontWeight.Bold) },
            text = { Text("Uzupełnię km w ${preview.updatedLegCount} odcinkach (${preview.updatedDutyCount} służb) na podstawie zapamiętanych tras. Wpisanych km nie zmienię.") },
            confirmButton = {
                Button(onClick = viewModel::confirmDistanceBackfill, enabled = !isProcessing) { Text("Uzupełnij") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDistanceBackfillPreview) { Text("Anuluj") }
            }
        )
    }

    if (showClearPlanDialog) {
        AlertDialog(
            onDismissRequest = { showClearPlanDialog = false },
            title = { Text(text = "Wyczyścić plan służb?", fontWeight = FontWeight.Bold) },
            text = { Text("Usuniemy tylko wczytany plan. Zapisane służby zostają bez zmian.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPlanDialog = false
                        viewModel.clearPlan()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("WYCZYŚĆ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPlanDialog = false }) {
                    Text("ANULUJ")
                }
            }
        )
    }

    if (showUndoDialog) {
        AlertDialog(
            onDismissRequest = { showUndoDialog = false },
            icon = {
                Icon(imageVector = Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = {
                Text(text = "Przywrócić dane sprzed zmiany?", fontWeight = FontWeight.Bold)
            },
            text = {
                val info = autoBackupInfo
                val backupLabel = info?.let { "${formatBackupTime(it.timestamp)} (${it.dutiesCount} służb)" } ?: "wybranej daty"
                Text("Obecne dane zostaną zastąpione kopią z $backupLabel. Obecny stan też zapiszemy jako kopię awaryjną.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUndoDialog = false
                        viewModel.undoLastRestore()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("PRZYWRÓĆ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUndoDialog = false }) {
                    Text("ANULUJ")
                }
            }
        )
    }

    // Confirmation Dialog before Restoring Database
    if (showRestoreConfirmDialog && pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = {
                showRestoreConfirmDialog = false
                pendingRestoreJson = null
            },
            icon = {
                Icon(imageVector = Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = {
                Text(text = "Przywrócić kopię zapasową?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Wybierz sposób importu danych:\n\n• ZASTĄP CAŁOŚĆ: usunie obecną bazę i wgra wpisy z pliku.\n• SCAL: dopisze wpisy z pliku do Twojej obecnej bazy.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(pendingRestoreJson!!, overwrite = true)
                        showRestoreConfirmDialog = false
                        pendingRestoreJson = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("ZASTĄP CAŁOŚĆ")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.restoreBackup(pendingRestoreJson!!, overwrite = false)
                            showRestoreConfirmDialog = false
                            pendingRestoreJson = null
                        }
                    ) {
                        Text("SCAL WPISY")
                    }
                    TextButton(
                        onClick = {
                            showRestoreConfirmDialog = false
                            pendingRestoreJson = null
                        }
                    ) {
                        Text("ANULUJ")
                    }
                }
            }
        )
    }
}

internal fun parseKilometerRateGrosz(value: String): Long? {
    val normalized = value.trim().replace(',', '.')
    if (!normalized.matches(Regex("\\d+(?:\\.\\d{1,2})?"))) return null
    val amount = normalized.toBigDecimalOrNull() ?: return null
    val grosze = try { amount.movePointRight(2).longValueExact() } catch (_: ArithmeticException) { return null }
    return grosze.takeIf { it > 0 }
}

private const val MAX_PLAN_BYTES = 2 * 1024 * 1024

/** Czyta strumień, ale nie więcej niż [limit] bajtów (żeby nie ładować ogromnych plików do pamięci). */
private fun readAtMost(input: java.io.InputStream, limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (out.size() < limit) {
        val read = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private fun formatBackupTime(millis: Long): String =
    java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TonalSectionIcon(
    imageVector: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.12f),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

private fun shareContent(context: Context, content: String, mimeType: String, filename: String) {
    try {
        val cacheDir = context.cacheDir
        val file = File(cacheDir, filename)
        file.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Eksport RailLog - Dziennik Maszynisty")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Udostępnij lub zapisz plik"))
    } catch (e: Exception) {
        Toast.makeText(context, "Nie udało się udostępnić pliku: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}

internal fun createBackupShareIntent(uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "application/json"
    putExtra(Intent.EXTRA_STREAM, uri)
    clipData = android.content.ClipData.newRawUri("RailLog backup", uri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    setPackage("com.google.android.apps.docs")
}

private fun formatPlanRefreshTime(timestamp: Long): String =
    java.time.Instant.ofEpochMilli(timestamp).atZone(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm", java.util.Locale("pl")))


@Composable
private fun ReminderSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = null)
    }
}
