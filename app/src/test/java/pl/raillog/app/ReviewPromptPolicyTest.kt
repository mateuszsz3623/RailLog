package pl.raillog.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.core.play.ReviewPromptPolicy
import pl.raillog.app.core.play.REVIEW_COOLDOWN_MS
import pl.raillog.app.core.play.REVIEW_MIN_AGE_MS

class ReviewPromptPolicyTest {
    private val first = 1_000_000L

    @Test fun asksAtEveryInclusiveBoundary() {
        assertTrue(ReviewPromptPolicy.shouldAsk(20, first, 0, first + REVIEW_MIN_AGE_MS))
        assertTrue(ReviewPromptPolicy.shouldAsk(20, first, first + 1, first + 1 + REVIEW_COOLDOWN_MS))
    }

    @Test fun rejectsValuesBelowBoundariesAndFutureDates() {
        assertFalse(ReviewPromptPolicy.shouldAsk(19, first, 0, first + REVIEW_MIN_AGE_MS))
        assertFalse(ReviewPromptPolicy.shouldAsk(20, first, 0, first + REVIEW_MIN_AGE_MS - 1))
        assertFalse(ReviewPromptPolicy.shouldAsk(20, first, first + 1, first + REVIEW_COOLDOWN_MS))
        assertFalse(ReviewPromptPolicy.shouldAsk(20, first, 0, first - 1))
    }
}
