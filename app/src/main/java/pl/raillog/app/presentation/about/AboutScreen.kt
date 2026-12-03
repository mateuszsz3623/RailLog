package pl.raillog.app.presentation.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.core.graphics.drawable.toBitmap
import pl.raillog.app.BuildConfig
import pl.raillog.app.R
import pl.raillog.app.core.designsystem.component.HeroCard
import pl.raillog.app.core.util.CONTACT_EMAIL
import pl.raillog.app.core.util.FeedbackMail
import pl.raillog.app.core.util.FeedbackType
import pl.raillog.app.core.util.GOOGLE_PLAY_MARKET_URL
import pl.raillog.app.core.util.GOOGLE_PLAY_WEB_URL
import pl.raillog.app.core.util.NIVEMI_URL
import pl.raillog.app.core.util.PRIVACY_POLICY_URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val launcherIcon = remember(context) {
        context.applicationInfo.loadIcon(context.packageManager)
            .toBitmap(width = 192, height = 192)
            .asImageBitmap()
    }
    val clipboard = LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showFeedback by remember { mutableStateOf(false) }
    var showFallback by remember { mutableStateOf(false) }
    var showChanges by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var feedbackType by remember { mutableStateOf(FeedbackType.SUGGESTION) }

    fun launchLink(url: String, fallback: String? = null) {
        if (!openUrl(context, url, fallback)) {
            scope.launch { snackbar.showSnackbar("Nie znaleziono aplikacji do otwarcia linku") }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("O aplikacji") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Wstecz")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(80.dp)
            ) {
                Image(
                    launcherIcon,
                    "Logo RailLog",
                    Modifier.padding(4.dp)
                )
            }
            Text("RailLog", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Wersja ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "RailLog to dziennik służby dla maszynistów. Służbę zapisujesz w kilkanaście sekund: " +
                    "trasę, pociągi, pojazdy, godziny i nadgodziny. Potem wszystko masz pod ręką: " +
                    "historię, kalendarz, statystyki i podsumowanie roku.\n\n" +
                "Twoje wpisy i ustawienia są domyślnie na urządzeniu. Kopia systemowa zależy od ustawień Androida. " +
                    "Kopię JSON możesz udostępnić ręcznie. Kopię na Dysku Google i odświeżanie planu z linku " +
                    "możesz włączyć w Ustawieniach. W wersji z Google Play RailLog automatycznie sprawdza aktualizacje. " +
                    "Aplikacja nie wymaga konta, nie wyświetla reklam i nie używa własnego serwera ani analityki.",
                style = MaterialTheme.typography.bodyMedium
            )
            HeroCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { showFeedback = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Email, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Zgłoś sugestię lub uwagę")
                    }
                    Text(
                        "Masz pomysł albo coś nie działa? Napisz, czytam każdą wiadomość.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AboutLink("Co nowego w 3.0", Icons.Default.Info) { showChanges = true }
            AboutLink("Polityka prywatności", Icons.Default.Security) { launchLink(PRIVACY_POLICY_URL) }
            AboutLink("Oceń w Google Play", Icons.Default.Star) {
                launchLink(GOOGLE_PLAY_MARKET_URL, GOOGLE_PLAY_WEB_URL)
            }
            AboutLink("Licencje open source", Icons.Default.Code) { showLicenses = true }
            Spacer(Modifier.height(8.dp))
            Image(
                painterResource(
                    if (isDark) R.drawable.ic_nivemi_logo_on_dark
                    else R.drawable.ic_nivemi_logo_on_light
                ),
                "Logo NIVEMI",
                Modifier.width(120.dp).height(22.dp)
            )
            Text("Autor: Mateusz Szerszeń")
            TextButton(onClick = { launchLink(NIVEMI_URL) }) { Text("nivemi.pl") }
            Text(
                "© 2026 NIVEMI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showFeedback) {
        ModalBottomSheet(onDismissRequest = { showFeedback = false }) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Napisz do nas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackType.entries.forEach { type ->
                        FilterChip(
                            selected = feedbackType == type,
                            onClick = { feedbackType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                Button(
                    onClick = {
                        val mail = FeedbackMail.build(
                            feedbackType,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                            Build.VERSION.RELEASE ?: "?",
                            Build.VERSION.SDK_INT,
                            "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                        )
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:${mail.to}")
                        ).putExtra(Intent.EXTRA_EMAIL, arrayOf(mail.to))
                            .putExtra(Intent.EXTRA_SUBJECT, mail.subject)
                            .putExtra(Intent.EXTRA_TEXT, mail.body)
                        try {
                            context.startActivity(intent)
                            showFeedback = false
                        } catch (_: ActivityNotFoundException) {
                            showFeedback = false
                            showFallback = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Napisz e-mail")
                }
            }
        }
    }

    if (showFallback) {
        AlertDialog(
            onDismissRequest = { showFallback = false },
            title = { Text("Brak aplikacji pocztowej") },
            text = { Text("Napisz do nas: $CONTACT_EMAIL") },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(CONTACT_EMAIL))
                        showFallback = false
                        scope.launch { snackbar.showSnackbar("Skopiowano adres e-mail") }
                    }
                ) { Text("Kopiuj adres") }
            },
            dismissButton = {
                TextButton(onClick = { showFallback = false }) { Text("Zamknij") }
            }
        )
    }

    if (showChanges) {
        AlertDialog(
            onDismissRequest = { showChanges = false },
            title = { Text("Co nowego w 3.0") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Nowa oprawa KABINA PRO i ikona z semaforem")
                    Text("• Kilometry odcinków z pamięcią tras")
                    Text("• Rok na torach, kolekcja i karty do udostępniania")
                    Text("• Widżet, przypomnienia i skróty z ikony")
                    Text("• Kopie na Dysku Google, raport PDF i integracja z kalendarzem")
                }
            },
            confirmButton = {
                TextButton(onClick = { showChanges = false }) { Text("Zamknij") }
            }
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Licencje open source", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("RailLog zawiera fonty opublikowane na licencji SIL Open Font License 1.1.")
                    Text(
                        "Inter\nPlik: app/src/main/res/font/inter_variable.ttf\n" +
                            "Copyright 2016 The Inter project authors\nhttps://github.com/rsms/inter\n" +
                            "Licencja: SIL Open Font License 1.1\nhttps://openfontlicense.org/\n" +
                            "Pełna treść: https://raw.githubusercontent.com/google/fonts/main/ofl/inter/OFL.txt"
                    )
                    Text(
                        "JetBrains Mono\nPlik: app/src/main/res/font/jetbrains_mono_variable.ttf\n" +
                            "Copyright 2020 JetBrains\nhttps://www.jetbrains.com/mono/\n" +
                            "Licencja: SIL Open Font License 1.1\nhttps://openfontlicense.org/\n" +
                            "Pełna treść: https://raw.githubusercontent.com/JetBrains/JetBrainsMono/master/OFL.txt"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) { Text("ZAMKNIJ") }
            }
        )
    }
}

@Composable
private fun AboutLink(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, null) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null) },
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        tonalElevation = 1.dp
    )
}

private fun openUrl(context: Context, url: String, fallback: String? = null): Boolean {
    fun tryOpen(target: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    return tryOpen(url) || (fallback != null && tryOpen(fallback))
}
