package io.github.aadhithianm.taskbuddy.engine

import java.io.InputStream
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.random.Random

class PetMessageEngine(
    private val messagesByKey: Map<PetMessageKey, List<String>>,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val random: Random = Random.Default,
) {
    private var lastBubbleShownAt: Instant? = null
    private val lastPickedByKey = HashMap<PetMessageKey, String>()

    fun nextMessage(
        event: PetEvent,
        mood: PetEmotion,
        personality: PetPersonality,
        quietPet: Boolean = false,
    ): String? {
        val now = clock.instant()
        val canShow = !quietPet && !isCoolingDown(now)
        val resolvedKey = if (canShow) findBestKey(event.key, mood, personality) else null
        val variants = resolvedKey?.let { messagesByKey[it] }.orEmpty()

        return if (resolvedKey != null && variants.isNotEmpty()) {
            val taskTitle = event.extractTaskTitle()
            val template = pickVariant(resolvedKey, variants, taskTitle)
            lastPickedByKey[resolvedKey] = template
            lastBubbleShownAt = now
            formatMessage(
                template = template,
                taskTitle = taskTitle,
                count = event.extractCount(),
            )
        } else {
            null
        }
    }

    private fun isCoolingDown(now: Instant): Boolean {
        val lastShown = lastBubbleShownAt
        return lastShown != null && Duration.between(lastShown, now) < BUBBLE_COOLDOWN
    }

    private fun pickVariant(
        key: PetMessageKey,
        variants: List<String>,
        taskTitle: String?,
    ): String {
        val candidatePool = if (taskTitle.isNullOrBlank()) {
            variants.filterNot { it.contains(TOKEN_TASK_TITLE) }.ifEmpty { variants }
        } else {
            variants
        }

        val lastPicked = lastPickedByKey[key]
        val nonRepeatingPool = if (candidatePool.size > 1 && lastPicked != null) {
            candidatePool.filterNot { it == lastPicked }.ifEmpty { candidatePool }
        } else {
            candidatePool
        }
        return nonRepeatingPool[random.nextInt(nonRepeatingPool.size)]
    }

    fun resetCooldown() {
        lastBubbleShownAt = null
    }

    private fun findBestKey(
        eventKey: String,
        mood: PetEmotion,
        personality: PetPersonality,
    ): PetMessageKey? {
        val exact = PetMessageKey(eventKey = eventKey, mood = mood, personality = personality)
        return when {
            !messagesByKey[exact].isNullOrEmpty() -> exact
            else -> messagesByKey.keys.firstOrNull {
                it.eventKey == eventKey && it.personality == personality && !messagesByKey[it].isNullOrEmpty()
            } ?: messagesByKey.keys.firstOrNull {
                it.mood == mood && it.personality == personality && !messagesByKey[it].isNullOrEmpty()
            }
        }
    }

    private fun formatMessage(
        template: String,
        taskTitle: String?,
        count: Int?,
    ): String {
        val countReplaced = if (count != null) {
            template.replace(TOKEN_COUNT, count.toString())
        } else {
            template.replace(TOKEN_COUNT, "1")
        }

        val withTitle = if (countReplaced.contains(TOKEN_TASK_TITLE)) {
            val cleanTitle = taskTitle?.trim().takeUnless { it.isNullOrEmpty() } ?: FALLBACK_TASK_TITLE
            val overhead = countReplaced.length - TOKEN_TASK_TITLE.length
            val maxTitleLen = (MAX_MESSAGE_LENGTH - overhead).coerceAtLeast(1)
            val fittedTitle = if (cleanTitle.length > maxTitleLen) {
                if (maxTitleLen <= 1) {
                    ELLIPSIS
                } else {
                    cleanTitle.take(maxTitleLen - 1).trimEnd() + ELLIPSIS
                }
            } else {
                cleanTitle
            }
            countReplaced.replace(TOKEN_TASK_TITLE, fittedTitle)
        } else {
            countReplaced
        }

        return if (withTitle.length > MAX_MESSAGE_LENGTH) {
            withTitle.take(MAX_MESSAGE_LENGTH - 1).trimEnd() + ELLIPSIS
        } else {
            withTitle
        }
    }

    private fun PetEvent.extractTaskTitle(): String? = when (this) {
        is PetEvent.TaskCompleted -> taskTitle
        is PetEvent.CheeringOn -> taskTitle
        else -> null
    }

    private fun PetEvent.extractCount(): Int? = when (this) {
        is PetEvent.PriorityPendingLate -> count
        is PetEvent.CheeringOn -> count
        else -> null
    }

    companion object {
        const val MAX_MESSAGE_LENGTH = 60
        const val BUBBLE_COOLDOWN_SECONDS = 90L
        val BUBBLE_COOLDOWN: Duration = Duration.ofSeconds(BUBBLE_COOLDOWN_SECONDS)

        private const val TOKEN_TASK_TITLE = "{taskTitle}"
        private const val TOKEN_COUNT = "{count}"
        private const val FALLBACK_TASK_TITLE = "that task"
        private const val ELLIPSIS = "…"

        fun fromJson(
            json: String,
            clock: Clock = Clock.systemDefaultZone(),
            random: Random = Random.Default,
        ): PetMessageEngine = PetMessageEngine(
            messagesByKey = PetAssetParser.parseMessages(json),
            clock = clock,
            random = random,
        )

        fun fromJson(
            inputStream: InputStream,
            clock: Clock = Clock.systemDefaultZone(),
            random: Random = Random.Default,
        ): PetMessageEngine = PetMessageEngine(
            messagesByKey = PetAssetParser.parseMessages(inputStream),
            clock = clock,
            random = random,
        )
    }
}
