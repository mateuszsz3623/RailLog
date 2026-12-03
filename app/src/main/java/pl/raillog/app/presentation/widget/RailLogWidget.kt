package pl.raillog.app.presentation.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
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
import java.time.Instant
import java.time.ZoneId

private val cabinColors = ColorProviders(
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
        provideContent {
            val duties by dutiesFlow.collectAsState(initial = seedDuties)
            val planned by plannedFlow.collectAsState(initial = seedPlanned)
            val state = WidgetStateBuilder.build(duties, planned, Instant.now(), ZoneId.systemDefault())
            GlanceTheme(colors = cabinColors) {
            val compact = LocalSize.current.width < 220.dp
            val startIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("raillog://new")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            Column(
                modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.background).padding(if (compact) 6.dp else 12.dp),
                verticalAlignment = Alignment.Vertical.Top
            ) {
                if (compact) {
                    Text("RAILLOG · ${state.compactDateLabel}", style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp))
                    Spacer(GlanceModifier.height(5.dp))
                    Text(state.compactNextDutyLabel, style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp))
                    state.compactNextDutyTime?.let { Text(it, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 9.sp)) }
                    Spacer(GlanceModifier.height(5.dp))
                    Text("${state.workedMinutes / 60}h${(state.workedMinutes % 60).toString().padStart(2, '0')} / ${state.normHours}h", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontFamily = FontFamily.Monospace, fontSize = 9.sp))
                    Spacer(GlanceModifier.height(5.dp))
                    Text("+ Służba", modifier = GlanceModifier.clickable(actionStartActivity(startIntent)).background(GlanceTheme.colors.primary).padding(horizontal = 8.dp, vertical = 5.dp), style = TextStyle(color = GlanceTheme.colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp))
                } else {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Text("RAILLOG", style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.defaultWeight())
                        Text(state.dateLabel, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Text(state.nextDutyLabel, style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold))
                    state.nextDutyTime?.let { Text(it, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant)) }
                    Spacer(GlanceModifier.defaultWeight())
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                        val minutes = state.workedMinutes % 60
                        val worked = if (minutes == 0) "${state.workedMinutes / 60} h" else "${state.workedMinutes / 60} h ${minutes.toString().padStart(2, '0')} min"
                        Text("$worked / norma ${state.normHours} h", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontFamily = FontFamily.Monospace))
                        Spacer(GlanceModifier.defaultWeight())
                        Text("+ Służba", modifier = GlanceModifier.clickable(actionStartActivity(startIntent)).background(GlanceTheme.colors.primary).padding(horizontal = 10.dp, vertical = 8.dp), style = TextStyle(color = GlanceTheme.colors.onPrimary, fontWeight = FontWeight.Bold))
                    }
                }
            }
            }
        }
    }
}

class RailLogWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RailLogWidget()
}
