package pl.raillog.app.presentation.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onSkip: () -> Unit,
    onImportPlan: () -> Unit,
    onCreateDuty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val pages = listOf(
        OnboardingPage(Icons.Default.Train, "Twój dziennik służb", "Zapisuj trasy, pociągi i pojazdy. Każda służba zajmuje około 20 sekund."),
        OnboardingPage(Icons.Default.Lock, "Twoje dane, Twoja decyzja", "Dziennik zapisuje się na telefonie. Kopia systemowa zależy od ustawień Androida. W wersji z Google Play RailLog automatycznie sprawdza aktualizacje."),
        OnboardingPage(Icons.Default.CalendarMonth, "Zacznij", "Wczytaj swój plan służb albo od razu zapisz pierwszą służbę.")
    )

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            OutlinedButton(onClick = onSkip) { Text("Pomiń") }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("onboarding-pager")
        ) { page ->
            val item = pages[page]
            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingIllustration(item.icon, page, Modifier.fillMaxWidth().height(220.dp))
                Spacer(Modifier.height(36.dp))
                Text(item.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(12.dp))
                Text(item.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (page == 2) {
                    Spacer(Modifier.height(28.dp))
                    Button(onClick = onImportPlan, modifier = Modifier.fillMaxWidth()) { Text("Wczytaj plan .ics") }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onCreateDuty, modifier = Modifier.fillMaxWidth()) { Text("Zapisz pierwszą służbę") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { page ->
                Box(
                    Modifier.size(if (pagerState.currentPage == page) 10.dp else 8.dp)
                        .background(if (pagerState.currentPage == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (pagerState.currentPage < 2) {
            Button(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }, modifier = Modifier.fillMaxWidth()) {
                Text("Dalej")
            }
        }
    }
}

private data class OnboardingPage(val icon: ImageVector, val title: String, val description: String)

@Composable
private fun OnboardingIllustration(icon: ImageVector, page: Int, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outlineVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val midY = size.height * .69f
            val path = Path().apply {
                moveTo(size.width * .14f, midY)
                cubicTo(size.width * .36f, midY - 30.dp.toPx(), size.width * .62f, midY + 28.dp.toPx(), size.width * .86f, midY)
            }
            drawPath(path, outline, style = Stroke(width = 5.dp.toPx()))
            val ties = 11
            repeat(ties) { index ->
                val x = size.width * (.16f + .068f * index)
                drawLine(outline, Offset(x, midY - 11.dp.toPx()), Offset(x, midY + 11.dp.toPx()), strokeWidth = 3.dp.toPx())
            }
            drawCircle(primary.copy(alpha = .12f), radius = 72.dp.toPx(), center = Offset(size.width / 2, size.height * .42f))
            if (page == 1) drawCircle(secondary.copy(alpha = .22f), radius = 46.dp.toPx(), center = Offset(size.width * .73f, size.height * .27f))
        }
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(72.dp))
    }
}
