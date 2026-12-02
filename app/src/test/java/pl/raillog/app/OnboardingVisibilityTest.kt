package pl.raillog.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.core.util.shouldShowOnboarding

class OnboardingVisibilityTest {
    @Test
    fun showsOnlyForFirstRunWithoutSavedDuties() {
        assertTrue(shouldShowOnboarding(onboardingDone = false, hasDuties = false))
        assertFalse(shouldShowOnboarding(onboardingDone = true, hasDuties = false))
        assertFalse(shouldShowOnboarding(onboardingDone = false, hasDuties = true))
        assertFalse(shouldShowOnboarding(onboardingDone = true, hasDuties = true))
    }
}
