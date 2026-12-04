package pl.raillog.app.core.play

const val REVIEW_MIN_DUTIES = 20
const val REVIEW_MIN_AGE_MS = 14L * 24 * 60 * 60 * 1000
const val REVIEW_COOLDOWN_MS = 120L * 24 * 60 * 60 * 1000

object ReviewPromptPolicy {
    fun isTimeEligible(firstLaunchAt: Long, lastAskedAt: Long, now: Long): Boolean =
        firstLaunchAt > 0L && now >= firstLaunchAt && now - firstLaunchAt >= REVIEW_MIN_AGE_MS &&
            (lastAskedAt <= 0L || (now >= lastAskedAt && now - lastAskedAt >= REVIEW_COOLDOWN_MS))

    fun shouldAsk(dutyCount: Int, firstLaunchAt: Long, lastAskedAt: Long, now: Long): Boolean =
        dutyCount >= REVIEW_MIN_DUTIES && isTimeEligible(firstLaunchAt, lastAskedAt, now)
}
