package pl.raillog.app.presentation.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.GlanceTheme
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import pl.raillog.app.core.designsystem.CarbonDarkBackground
import pl.raillog.app.core.designsystem.CarbonDarkSurface
import pl.raillog.app.core.designsystem.CarbonDarkTextPrimary
import pl.raillog.app.core.designsystem.CarbonDarkTextSecondary
import pl.raillog.app.core.designsystem.PantographAmber
import pl.raillog.app.core.designsystem.PantographAmberDark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import pl.raillog.app.MainActivity
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneId

internal val cabinColors = ColorProviders(
    light = lightColorScheme(primary = PantographAmberDark, onPrimary = CarbonDarkBackground, background = CarbonDarkSurface, onBackground = CarbonDarkTextPrimary, surface = CarbonDarkBackground, onSurface = CarbonDarkTextPrimary, onSurfaceVariant = CarbonDarkTextSecondary),
    dark = darkColorScheme(primary = PantographAmber, onPrimary = CarbonDarkBackground, background = CarbonDarkBackground, onBackground = CarbonDarkTextPrimary, surface = CarbonDarkSurface, onSurface = CarbonDarkTextPrimary, onSurfaceVariant = CarbonDarkTextSecondary)
)

class RailLogWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 110.dp), DpSize(250.dp, 120.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? RailLogApplication
        val dutiesFlow = app?.dutyRepository?.getAllDuties() ?: flowOf(emptyList())
        val plannedFlow = app?.planRepository?.getPlannedDuties() ?: flowOf(emptyList())
        val seedDuties = runCatching { dutiesFlow.first() }.getOrDefault(emptyList())
        val seedPlanned = runCatching { plannedFlow.first() }.getOrDefault(emptyList())
        val preferences = AppPreferences(context)
        val seedNormOverrides = preferences.workingTimeNormOverridesFlow.value
        provideContent {
            val duties by dutiesFlow.collectAsState(initial = seedDuties)
            val planned by plannedFlow.collectAsState(initial = seedPlanned)
            val normOverrides by preferences.workingTimeNormOverridesFlow.collectAsState(initial = seedNormOverrides)
            val distanceEnabled by preferences.distanceEnabledFlow.collectAsState(initial = preferences.distanceEnabled)
            val amountsEnabled by preferences.kilometerAmountsEnabledFlow.collectAsState(initial = preferences.kilometerAmountsEnabled)
            val rateGrosz by preferences.kilometerRateGroszFlow.collectAsState(initial = preferences.kilometerRateGrosz)
            val now = Instant.now()
            val zone = ZoneId.systemDefault()
            val month = YearMonth.from(now.atZone(zone).toLocalDate())
            val state = WidgetStateBuilder.build(
                duties, planned, now, zone, normOverrides[month], distanceEnabled, amountsEnabled, rateGrosz
            )
            GlanceTheme(colors = cabinColors) {
            val compact = LocalSize.current.width < 220.dp
            val startIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("raillog://new")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
                WidgetContent(state, compact, startIntent)
            }
            }
        }
    }

@Composable
internal fun WidgetContent(state: RailLogWidgetState, compact: Boolean, startIntent: Intent) {
    val todayMetrics = listOfNotNull(state.todayKilometersLabel, state.todayAmountLabel)
        .joinToString(" · ").takeIf { it.isNotEmpty() }
    Column(
        modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.background).padding(if (compact) 6.dp else 12.dp),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        if (compact) {
            Text("RAILLOG · ${state.compactDateLabel}", style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold, fontSize = 10.sp))
            Spacer(GlanceModifier.height(2.dp))
            Text(state.compactNextDutyLabel, style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold, fontSize = 10.sp))
            state.compactNextDutyTime?.let { Text(it, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 8.sp)) }
            todayMetrics?.let { Text("Dziś $it", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 8.sp)) }
            Spacer(GlanceModifier.height(2.dp))
            Text("${formatMinutes(state.workedMinutes)} / ${formatNorm(state.normMinutes)}", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontFamily = FontFamily.Monospace, fontSize = 8.sp))
            Spacer(GlanceModifier.height(2.dp))
            Text("+ Służba", modifier = GlanceModifier.clickable(actionStartActivity(startIntent)).background(GlanceTheme.colors.primary).padding(horizontal = 7.dp, vertical = 3.dp), style = TextStyle(color = GlanceTheme.colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 10.sp))
        } else {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text("RAILLOG", style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.defaultWeight())
                Text(state.dateLabel, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
            }
            Spacer(GlanceModifier.height(4.dp))
            Text(state.nextDutyLabel, style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold))
            state.nextDutyTime?.let { Text(it, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant)) }
            todayMetrics?.let { Text("Dziś: $it", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)) }
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text("${formatMinutes(state.workedMinutes)} / norma ${formatNorm(state.normMinutes)}", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontFamily = FontFamily.Monospace))
                Spacer(GlanceModifier.defaultWeight())
                Text("+ Służba", modifier = GlanceModifier.clickable(actionStartActivity(startIntent)).background(GlanceTheme.colors.primary).padding(horizontal = 10.dp, vertical = 8.dp), style = TextStyle(color = GlanceTheme.colors.onPrimary, fontWeight = FontWeight.Bold))
            }
        }
    }
}

private fun formatMinutes(minutes: Int): String = "${minutes / 60}h${(minutes % 60).toString().padStart(2, '0')}"
private fun formatNorm(minutes: Int): String = if (minutes % 60 == 0) "${minutes / 60}h" else "${minutes / 60}h${(minutes % 60).toString().padStart(2, '0')}"

class RailLogWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RailLogWidget()
}
