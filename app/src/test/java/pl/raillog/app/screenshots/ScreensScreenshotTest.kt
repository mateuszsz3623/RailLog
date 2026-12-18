package pl.raillog.app.screenshots

import android.app.Application
import android.content.Intent
import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasText
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import pl.raillog.app.core.database.RailLogDatabase
import pl.raillog.app.core.database.entity.PlannedDutyEntity
import pl.raillog.app.core.designsystem.AppThemeMode
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.util.AutoBackupStore
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.data.repository.DutyRepositoryImpl
import pl.raillog.app.data.repository.PlanRepositoryImpl
import pl.raillog.app.domain.model.toDomain
import pl.raillog.app.domain.model.toEntity
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.distance.KilometerAmounts
import pl.raillog.app.domain.insights.YearInReviewCalculator
import pl.raillog.app.presentation.yearreview.YearReviewContent
import pl.raillog.app.presentation.yearreview.YearReviewUiState
import pl.raillog.app.presentation.yearreview.yearReviewBannerYear
import pl.raillog.app.presentation.calendar.CalendarScreen
import pl.raillog.app.presentation.calendar.CalendarViewModel
import pl.raillog.app.presentation.dashboard.DashboardScreen
import pl.raillog.app.presentation.dashboard.DashboardViewModel
import pl.raillog.app.presentation.navigation.RailLogNavHost
import pl.raillog.app.presentation.detail.DutyDetailScreen
import pl.raillog.app.presentation.detail.DutyDetailViewModel
import pl.raillog.app.presentation.dutyform.DutyFormScreen
import pl.raillog.app.presentation.dutyform.DutyFormViewModel
import pl.raillog.app.presentation.history.HistoryScreen
import pl.raillog.app.presentation.history.HistoryViewModel
import pl.raillog.app.presentation.history.HistoryTab
import pl.raillog.app.presentation.history.KnowledgeType
import pl.raillog.app.presentation.settings.SettingsScreen
import pl.raillog.app.presentation.settings.SettingsViewModel
import pl.raillog.app.presentation.onboarding.OnboardingScreen
import pl.raillog.app.presentation.about.AboutScreen
import pl.raillog.app.presentation.statistics.StatisticsScreen
import pl.raillog.app.presentation.statistics.StatisticsViewModel
import java.io.File
import java.time.ZoneId
import java.time.YearMonth
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: RailLogDatabase
    private lateinit var dutyRepository: DutyRepositoryImpl
    private lateinit var planRepository: PlanRepositoryImpl
    private lateinit var dashboardViewModel: DashboardViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var detailViewModel: DutyDetailViewModel
    private lateinit var formViewModel: DutyFormViewModel
    private lateinit var statisticsViewModel: StatisticsViewModel
    private lateinit var calendarViewModel: CalendarViewModel
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var appPreferences: pl.raillog.app.core.util.AppPreferences
    private var screenshotDutyId: Long = 0L
    private var navigatedDutyId by mutableStateOf<Long?>(null)
    private lateinit var latestDutyRoute: String
    private lateinit var yearReviewDuties: List<Duty>
    private var yearReviewState by mutableStateOf(YearReviewUiState())
    private var openedReviewYear by mutableStateOf<Int?>(null)

    private var request by mutableStateOf(CaptureRequest(ScreenshotScreen.START, dark = false))

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RailLogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val demoDuties = DemoData.duties()
        yearReviewDuties = yearReviewDemoDuties()
        yearReviewState = yearReviewStateFor(2025)
        val savedDuties = runBlocking {
            database.dutyDao().insertAll(demoDuties)
            database.dutyDao().getAllDutiesSnapshot()
        }
        val latestDuty = savedDuties.last()
        latestDutyRoute = latestDuty.toDomain().displayRoute

        dutyRepository = DutyRepositoryImpl(
            database.dutyDao(),
            AutoBackupStore(File(context.cacheDir, "roborazzi-demo-backups"))
        )
        planRepository = PlanRepositoryImpl(database.plannedDutyDao())
        screenshotDutyId = savedDuties.last().id

        val owner = composeRule.activity
        appPreferences = pl.raillog.app.core.util.AppPreferences(owner).also {
            it.distanceEnabled = false
            it.kilometerAmountsEnabled = false
            it.hiddenYearReview = yearReviewBannerYear(LocalDate.now())
        }
        dashboardViewModel = ViewModelProvider(owner, DashboardViewModel.Factory(dutyRepository, planRepository))
            .get(DashboardViewModel::class.java)
        historyViewModel = ViewModelProvider(owner, HistoryViewModel.Factory(dutyRepository))
            .get(HistoryViewModel::class.java)
        detailViewModel = ViewModelProvider(owner, DutyDetailViewModel.Factory(dutyRepository, screenshotDutyId))
            .get(DutyDetailViewModel::class.java)
        formViewModel = ViewModelProvider(
            owner,
            DutyFormViewModel.factory(dutyRepository, planRepository, preferences = appPreferences)
        ).get(DutyFormViewModel::class.java)
        statisticsViewModel = ViewModelProvider(owner, StatisticsViewModel.Factory(dutyRepository, planRepository))
            .get(StatisticsViewModel::class.java)
        calendarViewModel = ViewModelProvider(owner, CalendarViewModel.Factory(dutyRepository, planRepository))
            .get(CalendarViewModel::class.java)
        settingsViewModel = ViewModelProvider(owner, SettingsViewModel.Factory(dutyRepository, planRepository, appPreferences))
            .get(SettingsViewModel::class.java)

        composeRule.setContent {
            val capture = request
            val hiddenYearReview by appPreferences.hiddenYearReviewFlow.collectAsState()
            RailLogTheme(darkTheme = capture.dark) {
                val density = LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalDensity provides Density(density.density, capture.fontScale ?: density.fontScale)
                ) {
                if (capture.navHost) {
                    RailLogNavHost(
                        dutyRepository,
                        planRepository,
                        AppThemeMode.LIGHT,
                        appPreferences = appPreferences,
                        deepLinkIntent = capture.deepLinkIntent,
                        onDeepLinkHandled = { request = request.copy(deepLinkIntent = null) }
                    ) {}
                } else Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (capture.screen) {
                        ScreenshotScreen.START -> DashboardScreen(
                            viewModel = dashboardViewModel,
                            onNavigateToNewDuty = {},
                            onNavigateToDutyDetail = {},
                            onSaveFromPlan = {},
                            onNavigateToSettings = {},
                            distanceEnabled = capture.distanceEnabled,
                            amountsEnabled = capture.amountsEnabled,
                            rateGrosz = capture.rateGrosz,
                            hiddenYearReview = hiddenYearReview,
                            onNavigateToYearReview = if (capture.showYearReviewBanner) {
                                { year -> openedReviewYear = year }
                            } else {
                                null
                            },
                            onDismissYearReviewBanner = { appPreferences.hiddenYearReview = it },
                            today = capture.today
                        )
                        ScreenshotScreen.HISTORY -> HistoryScreen(
                            viewModel = historyViewModel,
                            onNavigateToDutyDetail = { navigatedDutyId = it },
                            onNavigateToCalendar = {},
                            distanceEnabled = capture.distanceEnabled,
                            amountsEnabled = capture.amountsEnabled,
                            rateGrosz = capture.rateGrosz
                        )
                        ScreenshotScreen.DETAIL -> DutyDetailScreen(
                            viewModel = detailViewModel,
                            onNavigateBack = {},
                            onNavigateToEdit = {},
                            distanceEnabled = capture.distanceEnabled,
                            amountsEnabled = capture.amountsEnabled,
                            rateGrosz = capture.rateGrosz
                        )
                        ScreenshotScreen.FORM -> DutyFormScreen(
                            viewModel = formViewModel,
                            onNavigateBack = {},
                            onSaveSuccess = {}
                        )
                        ScreenshotScreen.STATISTICS -> StatisticsScreen(
                            viewModel = statisticsViewModel,
                            distanceEnabled = capture.distanceEnabled,
                            amountsEnabled = capture.amountsEnabled,
                            rateGrosz = capture.rateGrosz,
                            reportPreferences = appPreferences
                        )
                        ScreenshotScreen.YEAR_REVIEW -> key(
                            capture.reviewPage,
                            capture.distanceEnabled,
                            capture.dark
                        ) {
                            YearReviewContent(
                                state = yearReviewState,
                                distanceEnabled = capture.distanceEnabled,
                                onSelectYear = { year -> yearReviewState = yearReviewStateFor(year) },
                                onNavigateBack = {},
                                initialPage = capture.reviewPage
                            )
                        }
                        ScreenshotScreen.CALENDAR -> CalendarScreen(
                            viewModel = calendarViewModel,
                            onNavigateBack = {},
                            onNavigateToDutyDetail = {},
                            onSaveFromPlan = {},
                            distanceEnabled = capture.distanceEnabled,
                            amountsEnabled = capture.amountsEnabled,
                            rateGrosz = capture.rateGrosz
                        )
                        ScreenshotScreen.SETTINGS -> SettingsScreen(
                            viewModel = settingsViewModel,
                            themeMode = if (capture.dark) AppThemeMode.DARK else AppThemeMode.LIGHT,
                            onThemeModeChanged = {},
                            onNavigateToAbout = { request = CaptureRequest(ScreenshotScreen.ABOUT, capture.dark) }
                        )
                        ScreenshotScreen.ONBOARDING -> OnboardingScreen(onSkip = {}, onImportPlan = {}, onCreateDuty = {})
                        ScreenshotScreen.ABOUT -> key(capture.dark, capture.empty) {
                            AboutScreen(onNavigateBack = {})
                        }
                    }
                }
                }
            }
        }
    }

    @After
    fun tearDown() {
        // Najpierw zamknij ekran, żeby Compose przestał czytać z bazy, dopiero potem zamknij bazę.
        composeRule.activityRule.scenario.close()
        database.close()
    }

    @Test
    fun recordsEveryScreenInLightAndDarkThemes() {
        for (screen in ScreenshotScreen.entries) {
            for (dark in listOf(false, true)) {
                composeRule.runOnUiThread { request = CaptureRequest(screen, dark) }
                composeRule.waitForIdle()
                val expectedData = readyText(screen)
                try {
                    composeRule.waitUntil(10_000) {
                        composeRule.onAllNodesWithText(expectedData, substring = true)
                            .fetchSemanticsNodes().isNotEmpty()
                    }
                } catch (error: Throwable) {
                    throw AssertionError("${screen.fileName}_${if (dark) "dark" else "light"} did not render '$expectedData'", error)
                }
                composeRule.waitForIdle()
                screenshotFile(screen, dark).apply {
                    parentFile?.mkdirs()
                    composeRule.onRoot().captureRoboImage(absolutePath)
                }
            }
        }
    }

    @Test
    fun recordsKilometerAmountVariantsAcrossRequestedScreens() {
        composeRule.runOnUiThread {
            appPreferences.distanceEnabled = true
            appPreferences.kilometerAmountsEnabled = true
            appPreferences.kilometerRateGrosz = 45L
        }
        for (screen in listOf(ScreenshotScreen.START, ScreenshotScreen.HISTORY, ScreenshotScreen.DETAIL, ScreenshotScreen.STATISTICS, ScreenshotScreen.CALENDAR, ScreenshotScreen.SETTINGS)) {
            composeRule.runOnUiThread { request = CaptureRequest(screen, dark = false, distanceEnabled = true, amountsEnabled = true) }
            composeRule.waitForIdle()
            if (screen == ScreenshotScreen.SETTINGS) {
                composeRule.onNodeWithText("Stawka za 1 km").performScrollTo().assertIsDisplayed()
            } else {
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithText("zł", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            }
            screenshotFile(screen, dark = false, variant = "amounts").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
        composeRule.runOnUiThread {
            appPreferences.kilometerAmountsEnabled = false
            appPreferences.distanceEnabled = false
        }
    }

    @Test
    fun emptyMonthReflectsSavedNormAndHidesEditorForYearPeriod() {
        val editedMonth = YearMonth.of(2040, 5)
        val otherMonth = YearMonth.of(2041, 5)
        appPreferences.restoreDefaultWorkingTimeNorm(editedMonth)
        appPreferences.restoreDefaultWorkingTimeNorm(otherMonth)
        composeRule.runOnUiThread {
            statisticsViewModel.selectMonth(editedMonth)
            request = CaptureRequest(ScreenshotScreen.STATISTICS, dark = false)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Brak danych w tym okresie").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("edit-working-norm").assertIsDisplayed()
        composeRule.runOnUiThread {
            appPreferences.setCustomWorkingTimeNormMinutes(editedMonth, 9_150)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("152 h 30 min", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(9_150, appPreferences.workingTimeNormMinutes(editedMonth))
        assertEquals(WorkingTimeNorm.normHours(otherMonth) * 60, appPreferences.workingTimeNormMinutes(otherMonth))
        composeRule.onNodeWithText("Źródło: Własna").assertIsDisplayed()
        screenshotFile(ScreenshotScreen.STATISTICS, dark = false, variant = "norm_custom").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }

        composeRule.runOnUiThread { appPreferences.restoreDefaultWorkingTimeNorm(editedMonth) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Źródło: Automatyczna").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnUiThread { statisticsViewModel.selectCurrentYear() }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Edytuj normę").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun detailRecalculatesAtChangedRateAndHidesFareWhenDistanceIsDisabled() {
        composeRule.runOnUiThread {
            appPreferences.distanceEnabled = true
            appPreferences.kilometerAmountsEnabled = true
            appPreferences.kilometerRateGrosz = 45L
            request = CaptureRequest(ScreenshotScreen.DETAIL, dark = false, distanceEnabled = true, amountsEnabled = true, rateGrosz = 45L)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(latestDutyRoute, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        val duty = runBlocking { database.dutyDao().getAllDutiesSnapshot().last().toDomain() }
        repeat(4) {
            composeRule.onRoot().performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }
        val at45 = "Kwota: ${KilometerAmounts.format(KilometerAmounts.forDuty(duty, 45L).grosze)}"
        composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText(at45).fetchSemanticsNodes().isNotEmpty() }

        composeRule.runOnUiThread {
            appPreferences.kilometerRateGrosz = 90L
            request = request.copy(rateGrosz = 90L)
        }
        val at90 = "Kwota: ${KilometerAmounts.format(KilometerAmounts.forDuty(duty, 90L).grosze)}"
        composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText(at90).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(composeRule.onAllNodesWithText(at45).fetchSemanticsNodes().isEmpty())

        composeRule.runOnUiThread { request = request.copy(distanceEnabled = false) }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Kwota:", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.runOnUiThread {
            appPreferences.kilometerAmountsEnabled = false
            appPreferences.distanceEnabled = false
        }
    }

    @Test
    fun recordsEveryYearReviewCardWithKmInBothThemes() {
        val expectedTitles = listOf(
            "Twój rok 2025 na torach",
            "W służbie",
            "Dodatkowy czas i noce",
            "Pojazdy i trasy",
            "Twoje rekordy",
            "Dystans roku",
            "Dziękuję za ten rok"
        )

        for (dark in listOf(false, true)) {
            expectedTitles.indices.forEach { page ->
                composeRule.runOnUiThread {
                    yearReviewState = yearReviewStateFor(2025)
                    request = CaptureRequest(
                        screen = ScreenshotScreen.YEAR_REVIEW,
                        dark = dark,
                        distanceEnabled = true,
                        reviewPage = page
                    )
                }
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithText(expectedTitles[page], substring = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithContentDescription("Karta ${page + 1} z 7").assertIsDisplayed()
                composeRule.waitForIdle()
                screenshotFile(
                    ScreenshotScreen.YEAR_REVIEW,
                    dark,
                    variant = "card_${page + 1}"
                ).apply {
                    parentFile?.mkdirs()
                    composeRule.onRoot().captureRoboImage(absolutePath)
                }
            }
        }
        composeRule.runOnUiThread {
            yearReviewState = yearReviewStateFor(2025)
            request = CaptureRequest(
                screen = ScreenshotScreen.YEAR_REVIEW,
                dark = false,
                distanceEnabled = true,
                reviewPage = 3,
                fontScale = 1.3f
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Najczęstsza trasa").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Odwiedzone stacje").fetchSemanticsNodes().isNotEmpty())
        composeRule.waitForIdle()
        screenshotFile(ScreenshotScreen.YEAR_REVIEW, dark = false, variant = "font130").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun yearReviewSupportsYearSelectionTapAndSwipeAndKmCardCondition() {
        composeRule.runOnUiThread {
            yearReviewState = yearReviewStateFor(2025)
            request = CaptureRequest(
                screen = ScreenshotScreen.YEAR_REVIEW,
                dark = false,
                distanceEnabled = true
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój rok 2025 na torach").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("2024").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój rok 2024 na torach").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("2025").performClick()
        composeRule.onNodeWithTag("year-review-pager").performTouchInput {
            click(Offset(width * 0.75f, height * 0.5f))
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("W służbie").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("year-review-pager").performTouchInput {
            click(Offset(width * 0.25f, height * 0.5f))
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój rok 2025 na torach").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Następna karta").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("W służbie").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("year-review-pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Dodatkowy czas i noce").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.runOnUiThread {
            request = CaptureRequest(
                screen = ScreenshotScreen.YEAR_REVIEW,
                dark = false,
                distanceEnabled = false,
                reviewPage = 5
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Dziękuję za ten rok").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Dystans roku").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun yearReviewShowsAnEmptyStateWithoutDuties() {
        composeRule.runOnUiThread {
            yearReviewState = YearReviewUiState(isLoading = false)
            request = CaptureRequest(ScreenshotScreen.YEAR_REVIEW, dark = false)
        }

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Nie masz jeszcze zarejestrowanych służb")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun yearReviewFitsLongAnnualHoursAtLargeFontScale() {
        val state = yearReviewStateFor(2025)
        composeRule.runOnUiThread {
            yearReviewState = state.copy(
                review = state.review?.copy(workedMinutes = 2300 * 60 + 45)
            )
            request = CaptureRequest(
                screen = ScreenshotScreen.YEAR_REVIEW,
                dark = false,
                distanceEnabled = true,
                reviewPage = 1,
                fontScale = 1.3f
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("h 45 min", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        screenshotFile(ScreenshotScreen.YEAR_REVIEW, dark = false, variant = "hours_2300_font130").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun yearReviewBannerDismissalPersistsAndSeasonRuleUsesFixedDates() = runBlocking {
        database.dutyDao().insertDuty(
            Duty(date = LocalDate.of(2025, 12, 12), dutyDurationMinutes = 60).toEntity()
        )
        appPreferences.hiddenYearReview = null
        composeRule.runOnUiThread {
            request = CaptureRequest(
                screen = ScreenshotScreen.START,
                dark = false,
                showYearReviewBanner = true,
                today = LocalDate.of(2025, 12, 20)
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("Ukryj podsumowanie roku 2025")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Twój rok 2025 na torach").performClick()
        assertEquals(2025, openedReviewYear)
        composeRule.onNodeWithContentDescription("Ukryj podsumowanie roku 2025").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("Ukryj podsumowanie roku 2025")
                .fetchSemanticsNodes().isEmpty()
        }

        assertEquals(2025, appPreferences.hiddenYearReview)
        assertEquals(2025, AppPreferences(composeRule.activity).hiddenYearReview)
        assertEquals(2025, yearReviewBannerYear(LocalDate.of(2025, 12, 20)))
        assertEquals(2025, yearReviewBannerYear(LocalDate.of(2026, 1, 5)))
        assertNull(yearReviewBannerYear(LocalDate.of(2026, 2, 1)))

        appPreferences.hiddenYearReview = null
        composeRule.runOnUiThread {
            request = CaptureRequest(
                screen = ScreenshotScreen.START,
                dark = false,
                showYearReviewBanner = false,
                today = LocalDate.of(2025, 12, 20)
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("Ukryj podsumowanie roku 2025")
                .fetchSemanticsNodes().isEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Twój rok 2025 na torach").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun statisticsOpensLatestYearReviewAndBackReturnsToStatistics() {
        val latestYear = runBlocking {
            dutyRepository.getAllDuties().first().maxOf { it.date.year }
        }
        composeRule.runOnUiThread {
            request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("DZIŚ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Statystyki").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("open-year-review").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("open-year-review").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój rok $latestYear na torach").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Wróć").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("open-year-review").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun recordsOnboardingPagesInBothThemes() {
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.ONBOARDING, dark) }
            if (dark) {
                composeRule.onNodeWithTag("onboarding-pager").performTouchInput { swipeRight(); swipeRight() }
            }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Twój dziennik służb").fetchSemanticsNodes().isNotEmpty()
            }
            for (page in 0..2) {
                val expected = when (page) {
                    0 -> "Twój dziennik służb"
                    1 -> "Twoje dane, Twoja decyzja"
                    else -> "Zacznij"
                }
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithText(expected).fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.waitForIdle()
                val theme = if (dark) "dark" else "light"
                val file = File(
                    File(System.getProperty("user.dir")).let { if (it.name == "app") it else File(it, "app") },
                    "build/outputs/roborazzi/onboarding_${page + 1}_$theme.png"
                )
                file.parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(file.absolutePath)
                if (page < 2) composeRule.onNodeWithTag("onboarding-pager").performTouchInput { swipeLeft() }
            }
        }
    }

    @Test
    fun recordsKilometerScreensInBothThemesAndChecksDisabledStart() {
        for (dark in listOf(false, true)) {
            for (screen in listOf(ScreenshotScreen.START, ScreenshotScreen.DETAIL, ScreenshotScreen.STATISTICS, ScreenshotScreen.HISTORY, ScreenshotScreen.CALENDAR)) {
                composeRule.runOnUiThread { request = CaptureRequest(screen, dark, distanceEnabled = true) }
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithText(readyText(screen), substring = true).fetchSemanticsNodes().isNotEmpty()
                }
                if (screen == ScreenshotScreen.STATISTICS) {
                    assertTrue(composeRule.onAllNodesWithText("KILOMETRY W OKRESIE").fetchSemanticsNodes().isNotEmpty())
                    assertTrue(composeRule.onAllNodesWithText("OGÓŁEM").fetchSemanticsNodes().isNotEmpty())
                    screenshotFile(screen, dark, variant = "kilometry_summary").apply {
                        parentFile?.mkdirs()
                        composeRule.onRoot().captureRoboImage(absolutePath)
                    }
                    val list = composeRule.onNodeWithTag("statistics-list")
                    list.performScrollToIndex(3)
                    composeRule.onNodeWithText("Kilometry").performClick()
                    composeRule.waitUntil(10_000) {
                        composeRule.onAllNodesWithText("KILOMETRY · 12 MIESIĘCY").fetchSemanticsNodes().isNotEmpty()
                    }
                    val currentMonthKm = runBlocking { DistanceTotals.forMonth(dutyRepository.getAllDuties().first(), YearMonth.now()).kilometers }
                    val expectedChartValue = "Gru: ${KmFormat.format(currentMonthKm)}"
                    assertTrue(composeRule.onAllNodesWithContentDescription(expectedChartValue, substring = true).fetchSemanticsNodes().isNotEmpty())
                    assertTrue(composeRule.onAllNodesWithContentDescription("Kilometry w miesiącu", substring = true).fetchSemanticsNodes().isNotEmpty())
                }
                composeRule.waitForIdle()
                screenshotFile(screen, dark, variant = if (screen == ScreenshotScreen.STATISTICS) "kilometry_chart" else "kilometry").apply {
                    parentFile?.mkdirs()
                    composeRule.onRoot().captureRoboImage(absolutePath)
                }
            }
        }
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark = false, distanceEnabled = false) }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("KILOMETRY").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun recordsEmptyStartInLightAndDarkThemes() = runBlocking {
        database.dutyDao().deleteAllDuties()
        composeRule.waitForIdle()
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark, empty = true) }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Wczytaj plan .ics", substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.START, dark, empty = true).apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
    }

    @Test
    fun recordsStartAndFormAtLargeFontScale() {
        for (screen in listOf(ScreenshotScreen.START, ScreenshotScreen.FORM)) {
            composeRule.runOnUiThread {
                request = CaptureRequest(screen, dark = false, fontScale = 1.3f)
            }
            val expected = if (screen == ScreenshotScreen.START) "DZIŚ" else "ZAPISZ SŁUŻBĘ"
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText(expected, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            screenshotFile(screen, dark = false, variant = "font130").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
            if (screen == ScreenshotScreen.FORM) {
                formViewModel.onStartTimeChanged("06:15")
                formViewModel.onEndTimeChanged("14:30")
                composeRule.onNodeWithTag("duty-form-list").performScrollToIndex(3)
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithContentDescription("Wybierz godzinę rozpoczęcia", useUnmergedTree = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
                assertTrue(composeRule.onAllNodesWithText("Zakończenie", substring = true).fetchSemanticsNodes().isNotEmpty())
                assertTrue(composeRule.onAllNodesWithContentDescription("Wybierz godzinę rozpoczęcia", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
                assertTrue(composeRule.onAllNodesWithContentDescription("Wybierz godzinę zakończenia", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
                assertTrue(composeRule.onAllNodesWithText("06:15").fetchSemanticsNodes().isNotEmpty())
                assertTrue(composeRule.onAllNodesWithText("14:30").fetchSemanticsNodes().isNotEmpty())
                composeRule.onNodeWithText("ZAPISZ SŁUŻBĘ").assertIsDisplayed()
                composeRule.waitForIdle()
                screenshotFile(screen, dark = false, variant = "font130_hours").apply {
                    parentFile?.mkdirs()
                    composeRule.onRoot().captureRoboImage(absolutePath)
                }
                composeRule.onNodeWithContentDescription("Wybierz godzinę rozpoczęcia", useUnmergedTree = true).performClick()
                composeRule.waitUntil(10_000) {
                    composeRule.onAllNodesWithText("Godzina rozpoczęcia").fetchSemanticsNodes().isNotEmpty() &&
                        composeRule.onAllNodesWithText("ZAPISZ SŁUŻBĘ").fetchSemanticsNodes().isNotEmpty()
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h480dp-xxhdpi")
    fun recordsStartOnWideShortScreen() {
        composeRule.runOnUiThread {
            request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("DZIŚ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        screenshotFile(ScreenshotScreen.START, dark = false, variant = "w800dp_h480dp").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun recordsEmptyHistoryInLightAndDarkThemes() = runBlocking {
        database.dutyDao().deleteAllDuties()
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.HISTORY, dark, empty = true) }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Brak zarejestrowanych służb").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.HISTORY, dark, empty = true).apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
    }

    @Test
    fun recordsEmptyStatisticsInLightAndDarkThemes() = runBlocking {
        database.dutyDao().deleteAllDuties()
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.STATISTICS, dark, empty = true) }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Brak danych w tym okresie").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.STATISTICS, dark, empty = true).apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
    }

    @Test
    fun recordsScrolledStatisticsChartsInDarkTheme() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.STATISTICS, dark = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("GODZINY I NADGODZINY · 12 MIESIĘCY").fetchSemanticsNodes().isNotEmpty()
        }
        val list = composeRule.onNodeWithTag("statistics-list")
        list.performScrollToIndex(7)
        list.performScrollToIndex(3)
        composeRule.waitForIdle()
        val workingDirectory = File(System.getProperty("user.dir"))
        val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        File(appDirectory, "build/outputs/roborazzi/statistics_charts_dark.png").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun recordsScrolledWeekdayChartInDarkTheme() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.STATISTICS, dark = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("GODZINY I NADGODZINY · 12 MIESIĘCY").fetchSemanticsNodes().isNotEmpty()
        }
        val list = composeRule.onNodeWithTag("statistics-list")
        list.performScrollToIndex(7)
        list.performScrollToIndex(4)
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("SŁUŻBY WEDŁUG DNIA TYGODNIA").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        val workingDirectory = File(System.getProperty("user.dir"))
        val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        File(appDirectory, "build/outputs/roborazzi/statistics_weekdays_dark.png").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun historyUndoRestoresDeletedDuty() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.HISTORY, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(latestDutyRoute).fetchSemanticsNodes().isNotEmpty()
        }
        val deletedDuty = runBlocking { dutyRepository.getDutyByIdDirect(screenshotDutyId)!! }
        historyViewModel.deleteDuty(deletedDuty)
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Cofnij").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cofnij").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(latestDutyRoute, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(10_000) {
            runBlocking { dutyRepository.getDutyByIdDirect(screenshotDutyId) } != null
        }
        composeRule.waitForIdle()
    }

    @Test
    fun recordsHistoryCollectionSectionsAndExpandedVehicleInBothThemes() {
        runBlocking {
            database.dutyDao().insertDuty(
                Duty(
                    date = LocalDate.now().minusDays(1),
                    vehicleSeries = "EN57",
                    vehicleNumber = "",
                    legs = listOf(DutyLeg("Łódź Fabryczna", "Warszawa Wschodnia", "REG 10214", "EN57", ""))
                ).toEntity()
            )
        }
        historyViewModel.setTab(HistoryTab.KNOWLEDGE)
        historyViewModel.setKnowledgeType(KnowledgeType.STATIONS)
        historyViewModel.onKnowledgeQueryChanged("")
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread {
                request = CaptureRequest(ScreenshotScreen.HISTORY, dark, distanceEnabled = true)
            }
            composeRule.onNodeWithTag("history-knowledge-list")
                .performScrollToNode(hasText("Kolekcja pojazdów"))
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.HISTORY, dark, variant = "collection").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }

            composeRule.onNodeWithTag("history-knowledge-list")
                .performScrollToNode(hasText("EU07"))
            composeRule.onNodeWithText("EU07").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("EU07 055", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.HISTORY, dark, variant = "collection_eu07_expanded").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }

            composeRule.onNodeWithTag("history-knowledge-list").performScrollToNode(hasText("Stacje"))
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.HISTORY, dark, variant = "collection_stations").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
            composeRule.onNodeWithTag("history-knowledge-list").performScrollToNode(hasText("Kamienie milowe"))
            composeRule.waitForIdle()
            screenshotFile(ScreenshotScreen.HISTORY, dark, variant = "collection_milestones").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
    }

    @Test
    fun historyDistanceMilestonesToggleAndKnowledgeSearchStillOpensDuty() {
        historyViewModel.setTab(HistoryTab.KNOWLEDGE)
        historyViewModel.setKnowledgeType(KnowledgeType.STATIONS)
        composeRule.runOnUiThread {
            request = CaptureRequest(ScreenshotScreen.HISTORY, dark = false, distanceEnabled = false)
        }
        composeRule.onNodeWithTag("history-knowledge-list").performScrollToNode(hasText("Kamienie milowe"))
        assertTrue(composeRule.onAllNodesWithText("Dystans").fetchSemanticsNodes().isEmpty())
        composeRule.runOnUiThread {
            request = CaptureRequest(ScreenshotScreen.HISTORY, dark = false, distanceEnabled = true)
        }
        composeRule.onNodeWithTag("history-knowledge-list").performScrollToNode(hasText("Dystans"))
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Dystans").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnUiThread {
            request = CaptureRequest(ScreenshotScreen.HISTORY, dark = false, distanceEnabled = false)
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Dystans").fetchSemanticsNodes().isEmpty()
        }

        historyViewModel.setKnowledgeType(KnowledgeType.VEHICLES)
        historyViewModel.onKnowledgeQueryChanged("EU160")
        composeRule.onNodeWithTag("history-knowledge-list").performScrollToIndex(0)
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("EU160").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Ostatnio prowadziłeś EU160", substring = true) and hasClickAction()).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Szczegóły ›").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Szczegóły ›").onFirst().performScrollTo().performClick()
        composeRule.waitUntil(10_000) { navigatedDutyId != null }
        assertTrue(navigatedDutyId != null)
    }

    @Test
    fun startShowsActionForUpcomingPlannedDuty() = runBlocking {
        val date = java.time.LocalDate.now().plusDays(2)
        val start = date.atTime(8, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        database.plannedDutyDao().insertAll(listOf(
            PlannedDutyEntity(uid = "screenshot-plan", code = "135", kind = "SLUZBA", date = date,
                startAt = start, endAt = start + 8 * 60 * 60 * 1000, importedAt = System.currentTimeMillis())
        ))
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("ZAPISZ Z PLANU", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun calendarArrowsAndSwipeMoveTheSameMonth() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.CALENDAR, dark = false) }
        val current = YearMonth.now()
        val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl"))
        fun label(month: YearMonth) = month.format(monthFormatter).replaceFirstChar { it.uppercase() }

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(label(current), substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Następny miesiąc").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(label(current.plusMonths(1)), substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calendar-month-pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(label(current.plusMonths(2)), substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tappingEmptyCalendarDayOpensFormWithThatDate() = runBlocking {
        AppPreferences(ApplicationProvider.getApplicationContext()).onboardingDone = true
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.CALENDAR, dark = false, navHost = true) }
        composeRule.onNodeWithText("Służby", useUnmergedTree = true).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Dziennik & Karta Szlaku").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Widok Kalendarza").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Kalendarz Służb").fetchSemanticsNodes().isNotEmpty()
        }

        val month = YearMonth.now()
        val savedDates = database.dutyDao().getAllDutiesSnapshot().map { it.date }.toSet()
        val emptyDate = (1..month.lengthOfMonth()).map(month::atDay).first { it !in savedDates }
        composeRule.onNodeWithText(emptyDate.dayOfMonth.toString()).performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("DODAJ SŁUŻBĘ W TYM DNIU").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("DODAJ SŁUŻBĘ W TYM DNIU").performClick()
        val formattedDate = emptyDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl")))
            .replaceFirstChar { it.uppercase() }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(formattedDate).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun explicitNewDutyDeepLinkOpensFormAndBackReturnsToStart() = runBlocking {
        AppPreferences(ApplicationProvider.getApplicationContext()).onboardingDone = true
        fun open(uri: String) {
            composeRule.runOnUiThread {
                request = request.copy(deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
            }
        }
        composeRule.runOnUiThread {
            request = CaptureRequest(
                ScreenshotScreen.START,
                dark = false,
                navHost = true,
                deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("raillog://new"))
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Nowa Służba", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Start", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        val linkedDate = java.time.LocalDate.now().plusDays(11)
        open("raillog://new?date=$linkedDate&plannedId=17")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(
                linkedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl")))
                    .replaceFirstChar { it.uppercase() },
                substring = true
            )
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Start", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        val plannedDate = java.time.LocalDate.now().plusDays(4)
        val plannedStart = plannedDate.atTime(8, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        database.plannedDutyDao().insertAll(
            listOf(
                PlannedDutyEntity(
                    uid = "deep-link-plan",
                    code = "135",
                    kind = "SLUZBA",
                    date = plannedDate,
                    startAt = plannedStart,
                    endAt = plannedStart + 8 * 60 * 60 * 1000,
                    importedAt = System.currentTimeMillis()
                )
            )
        )
        val plannedId = database.plannedDutyDao().getAll().first().single { it.uid == "deep-link-plan" }.id
        open("raillog://new?plannedId=$plannedId")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(
                plannedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl")))
                    .replaceFirstChar { it.uppercase() },
                substring = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Start", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        open("raillog://calendar")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Kalendarz Służb", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Start", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        open("raillog://statistics")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Statystyki Pracy", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onboardingCreateActionLeavesDashboardUnderFormAndPersistsCompletion() = runBlocking {
        database.dutyDao().deleteAllDuties()
        val preferences = AppPreferences(ApplicationProvider.getApplicationContext()).apply { onboardingDone = false }
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój dziennik służb").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dalej").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twoje dane, Twoja decyzja").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dalej").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Zapisz pierwszą służbę").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Zapisz pierwszą służbę").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Nowa Służba", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(preferences.onboardingDone)
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Brak zarejestrowanych służb").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun existingDutiesSkipOnboardingAndPersistCompletion() {
        val preferences = AppPreferences(ApplicationProvider.getApplicationContext()).apply { onboardingDone = false }
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("SŁUŻBY W MIESIĄCU", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(preferences.onboardingDone)
        assertTrue(composeRule.onAllNodesWithText("Twój dziennik służb").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun onboardingImportActionOpensPlanSectionInSettings() = runBlocking {
        database.dutyDao().deleteAllDuties()
        val preferences = AppPreferences(ApplicationProvider.getApplicationContext()).apply { onboardingDone = false }
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twój dziennik służb").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dalej").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Twoje dane, Twoja decyzja").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dalej").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Wczytaj plan .ics").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Wczytaj plan .ics").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("IMPORTUJ PLAN (.ics)").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(preferences.onboardingDone)
    }

    @Test
    fun settingsShowsOpenSourceLicenseDetails() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.SETTINGS, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("WYGLĄD").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(8)
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("O APLIKACJI").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Logo NIVEMI").performTouchInput { click(center) }
        composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("O aplikacji").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("Licencje open source").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("SIL Open Font License 1.1", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("JetBrains Mono", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun recordsLauncherIconAndSettingsBackupPrivacySectionsInBothThemes() {
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark) }
            composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("DZIŚ").fetchSemanticsNodes().isNotEmpty() }
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.START, dark, variant = "app_icon").apply { parentFile?.mkdirs(); absolutePath })

            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.SETTINGS, dark) }
            composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("WYGLĄD").fetchSemanticsNodes().isNotEmpty() }
            composeRule.onNodeWithTag("settings-list").performScrollToIndex(6)
            composeRule.onNodeWithText("Kopia na Dysku Google").performScrollTo()
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.SETTINGS, dark, variant = "google_backup").apply { parentFile?.mkdirs(); absolutePath })
            composeRule.onNodeWithText("Kopia zapasowa (Pełny backup)").performScrollTo()
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.SETTINGS, dark, variant = "local_backup").apply { absolutePath })
            composeRule.onNodeWithTag("settings-list").performScrollToIndex(8)
            composeRule.onNodeWithText("PRYWATNOŚĆ").performScrollTo()
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.SETTINGS, dark, variant = "privacy").apply { absolutePath })
        }
    }

    @Test
    fun recordsAboutAndFeedbackSheetInBothThemes() {
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.ABOUT, dark) }
            composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("Zgłoś sugestię lub uwagę").fetchSemanticsNodes().isNotEmpty() }
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.ABOUT, dark).apply { parentFile?.mkdirs(); absolutePath })
            composeRule.onNodeWithText("© 2026 NIVEMI").performScrollTo()
            composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("© 2026 NIVEMI").fetchSemanticsNodes().isNotEmpty() }
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.ABOUT, dark, variant = "footer").apply { absolutePath })
            composeRule.onNodeWithText("Zgłoś sugestię lub uwagę").performScrollTo()
            composeRule.onNodeWithText("Zgłoś sugestię lub uwagę").performClick()
            composeRule.waitUntil(10_000) { composeRule.onAllNodesWithText("Napisz e-mail").fetchSemanticsNodes().isNotEmpty() }
            composeRule.onRoot().captureRoboImage(screenshotFile(ScreenshotScreen.ABOUT, dark, variant = "feedback_sheet").apply { absolutePath })
            composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.ABOUT, dark, empty = true) }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Napisz do nas").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    @Test
    fun privacyPolicyLinkOpensPublicUrl() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.ABOUT, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Polityka prywatności").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Polityka prywatności").performScrollTo()
        composeRule.onNodeWithText("Polityka prywatności").performClick()

        val launchedIntent = shadowOf(composeRule.activity).nextStartedActivity
            ?: error("Kliknięcie linku nie uruchomiło Intenta")
        assertEquals(Intent.ACTION_VIEW, launchedIntent.action)
        assertEquals("https://nivemi.pl/raillog/polityka-prywatnosci/", launchedIntent.dataString)
    }

    @Test
    fun emptyStartNavigatesToSettingsFromImportAction() = runBlocking {
        database.dutyDao().deleteAllDuties()
        AppPreferences(ApplicationProvider.getApplicationContext()).onboardingDone = true
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.START, dark = false, navHost = true) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Wczytaj plan .ics", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Wczytaj plan .ics").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("WYGLĄD", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun formShowsInlineValidationAndWorksWithoutDutyHistory() = runBlocking {
        database.dutyDao().deleteAllDuties()
        for (dark in listOf(false, true)) {
            composeRule.runOnUiThread {
                request = CaptureRequest(ScreenshotScreen.FORM, dark)
            }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Nowa Służba", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.runOnUiThread { formViewModel.saveDuty() }
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Podaj stację, numer pociągu lub pojazd", substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(composeRule.onAllNodesWithText("Jak ostatnio").fetchSemanticsNodes().isEmpty())
            composeRule.mainClock.advanceTimeBy(10_000)
            composeRule.onNodeWithText("Rozpoczęcie (np. 22:00)").performScrollTo()
            composeRule.waitForIdle()
            val workingDirectory = File(System.getProperty("user.dir"))
            val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
            val theme = if (dark) "dark" else "light"
            File(appDirectory, "build/outputs/roborazzi/form_error_$theme.png").apply {
                parentFile?.mkdirs()
                composeRule.onRoot().captureRoboImage(absolutePath)
            }
        }
    }

    @Test
    fun copyLastDutyCopiesOnlyLegsAndBecomesNoopWithoutHistory() = runBlocking {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.FORM, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Jak ostatnio").fetchSemanticsNodes().isNotEmpty()
        }
        val source = dutyRepository.getLatestDuty().first()!!
        val before = formViewModel.uiState.value
        val expectedLegs = source.legs.map { leg ->
            pl.raillog.app.presentation.dutyform.LegFormState(
                startStation = leg.startStation,
                endStation = leg.endStation,
                trainNumber = leg.trainNumber,
                vehicle = if (leg.vehicleSeries.isNullOrBlank() && leg.vehicleNumber.isNullOrBlank()) "" else leg.displayVehicle,
                distanceKm = leg.distanceKm?.toString()?.replace('.', ',') ?: ""
            )
        }
        composeRule.onNodeWithText("Jak ostatnio").performClick()
        composeRule.waitUntil(10_000) { formViewModel.uiState.value.legs == expectedLegs }
        val copied = formViewModel.uiState.value
        assertEquals(expectedLegs, copied.legs)
        assertEquals(before.date, copied.date)
        assertEquals(before.startTime, copied.startTime)
        assertEquals(before.endTime, copied.endTime)

        database.dutyDao().deleteAllDuties()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Jak ostatnio").fetchSemanticsNodes().isEmpty()
        }
        val unchanged = formViewModel.uiState.value
        composeRule.runOnUiThread { formViewModel.copyLastDutyLegs() }
        composeRule.waitForIdle()
        assertEquals(unchanged, formViewModel.uiState.value)
    }

    @Test
    @Config(qualifiers = "w411dp-h2200dp-xxhdpi")
    fun formShowsMemoryManualAndBlankKilometers() {
        appPreferences.distanceEnabled = true
        formViewModel.updateLeg(0, formViewModel.uiState.value.legs[0].copy(startStation = "Warszawa Wschodnia", endStation = "Poznań Główny"))
        composeRule.waitUntil(10_000) { formViewModel.uiState.value.legs[0].distanceFromMemory }
        formViewModel.updateLeg(0, formViewModel.uiState.value.legs[0].copy(startStation = "Szczecin", endStation = "Bydgoszcz"))
        assertTrue(formViewModel.uiState.value.legs[0].distanceKm.isBlank())
        formViewModel.updateLeg(0, formViewModel.uiState.value.legs[0].copy(startStation = "Warszawa Wschodnia", endStation = "Poznań Główny"))
        composeRule.waitUntil(10_000) { formViewModel.uiState.value.legs[0].distanceFromMemory }
        formViewModel.addLeg()
        formViewModel.updateLeg(1, formViewModel.uiState.value.legs[1].copy(startStation = "Gdańsk", endStation = "Poznań"))
        formViewModel.onDistanceChanged(1, "123,4")
        formViewModel.updateLeg(1, formViewModel.uiState.value.legs[1].copy(startStation = "Łódź", endStation = "Wrocław"))
        assertEquals("123,4", formViewModel.uiState.value.legs[1].distanceKm)
        formViewModel.addLeg()
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.FORM, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("z pamięci trasy").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("305,0", formViewModel.uiState.value.legs[0].distanceKm)
        assertEquals("123,4", formViewModel.uiState.value.legs[1].distanceKm)
        assertTrue(formViewModel.uiState.value.legs[2].distanceKm.isBlank())
        assertTrue(composeRule.onAllNodesWithText("Kilometry").fetchSemanticsNodes().isNotEmpty())
        screenshotFile(ScreenshotScreen.FORM, dark = false, variant = "kilometry").apply {
            parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(absolutePath)
        }
    }

    @Test
    fun failedEmptySubmitDoesNotTriggerDiscardDialogWhenReturning() {
        composeRule.runOnUiThread { request = CaptureRequest(ScreenshotScreen.FORM, dark = false) }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Nowa Służba", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnUiThread { formViewModel.saveDuty() }
        composeRule.waitUntil(10_000) { !formViewModel.isDirty.value }
        composeRule.onNodeWithContentDescription("Wróć").performClick()
        assertTrue(composeRule.onAllNodesWithText("Odrzucić zmiany?").fetchSemanticsNodes().isEmpty())
    }

    private fun readyText(screen: ScreenshotScreen): String = when (screen) {
        ScreenshotScreen.START -> "SŁUŻBY W MIESIĄCU"
        ScreenshotScreen.HISTORY, ScreenshotScreen.DETAIL, ScreenshotScreen.CALENDAR -> latestDutyRoute
        ScreenshotScreen.FORM -> "Nowa Służba"
        ScreenshotScreen.STATISTICS -> "ZESTAWIENIE OKRESU"
        ScreenshotScreen.SETTINGS -> "WYGLĄD"
        ScreenshotScreen.ONBOARDING -> "Twój dziennik służb"
        ScreenshotScreen.YEAR_REVIEW -> "Twój rok 2025 na torach"
        ScreenshotScreen.ABOUT -> "O aplikacji"
    }

    private fun screenshotFile(
        screen: ScreenshotScreen,
        dark: Boolean,
        empty: Boolean = false,
        variant: String? = null
    ): File {
        val workingDirectory = File(System.getProperty("user.dir"))
        val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        val theme = if (dark) "dark" else "light"
        val suffix = when {
            variant != null -> "_$variant"
            empty -> "_empty"
            else -> ""
        }
        return File(appDirectory, "build/outputs/roborazzi/${screen.fileName}${suffix}_$theme.png")
    }

    private data class CaptureRequest(
        val screen: ScreenshotScreen,
        val dark: Boolean,
        val empty: Boolean = false,
        val navHost: Boolean = false,
        val fontScale: Float? = null,
        val distanceEnabled: Boolean = false,
        val amountsEnabled: Boolean = false,
        val rateGrosz: Long = 45L,
        val deepLinkIntent: Intent? = null,
        val reviewPage: Int = 0,
        val today: LocalDate = LocalDate.of(2025, 3, 1),
        val showYearReviewBanner: Boolean = false
    )

    private enum class ScreenshotScreen(val fileName: String) {
        START("start"),
        HISTORY("history"),
        DETAIL("detail"),
        FORM("form"),
        STATISTICS("statistics"),
        CALENDAR("calendar"),
        SETTINGS("settings"),
        ONBOARDING("onboarding"),
        YEAR_REVIEW("year_review"),
        ABOUT("about")
    }

    private fun yearReviewStateFor(year: Int): YearReviewUiState {
        val availableYears = yearReviewDuties.map { it.date.year }.distinct().sortedDescending()
        return YearReviewUiState(
            isLoading = false,
            duties = yearReviewDuties,
            availableYears = availableYears,
            selectedYear = year,
            review = YearInReviewCalculator.calculate(yearReviewDuties, year)
        )
    }

    private fun yearReviewDemoDuties() = listOf(
        Duty(
            date = LocalDate.of(2025, 1, 1),
            vehicleSeries = "ED160",
            vehicleNumber = "012",
            startTime = "04:45",
            endTime = "12:35",
            dutyDurationMinutes = 470,
            overtimeMinutes = 35,
            legs = listOf(
                DutyLeg(
                    startStation = "Warszawa Wschodnia",
                    endStation = "Gdańsk Główny",
                    trainNumber = "IC 501",
                    vehicleSeries = "ED160",
                    vehicleNumber = "012",
                    distanceKm = 327.6
                )
            )
        ),
        Duty(
            date = LocalDate.of(2025, 1, 2),
            vehicleSeries = "ET22",
            vehicleNumber = "023",
            startTime = "22:00",
            endTime = "06:00",
            dutyDurationMinutes = 480,
            overtimeMinutes = 40,
            legs = listOf(
                DutyLeg(
                    startStation = "Gdańsk Główny",
                    endStation = "Poznań Główny",
                    trainNumber = "IC 702",
                    vehicleSeries = "ET22",
                    vehicleNumber = "023",
                    distanceKm = 250.0
                )
            )
        ),
        Duty(
            date = LocalDate.of(2025, 1, 2),
            vehicleSeries = "ED160",
            vehicleNumber = "014",
            startTime = "09:00",
            endTime = "11:00",
            dutyDurationMinutes = 120,
            legs = listOf(
                DutyLeg(
                    startStation = "Poznań Główny",
                    endStation = "Wrocław Główny",
                    trainNumber = "IC 703",
                    vehicleSeries = "ED160",
                    vehicleNumber = "014",
                    distanceKm = 178.4
                )
            )
        ),
        Duty(
            date = LocalDate.of(2024, 6, 15),
            vehicleSeries = "EP09",
            vehicleNumber = "044",
            startTime = "06:00",
            endTime = "13:00",
            dutyDurationMinutes = 420,
            legs = listOf(
                DutyLeg("Kraków Główny", "Warszawa Centralna", "IC 400", distanceKm = 293.0)
            )
        )
    )
}
