package io.github.aadhithianm.taskbuddy.feature.pet

import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry

data class PetDependencies(
    val roster: List<PetRosterEntry> = emptyList(),
    val moodEngine: PetMoodEngine = PetMoodEngine(),
    val messageEngine: PetMessageEngine = PetMessageEngine(messagesByKey = emptyMap()),
)

internal fun resolvePetEntry(
    roster: List<PetRosterEntry>,
    selectedPetId: String,
): PetRosterEntry? = roster.firstOrNull { it.id == selectedPetId } ?: roster.firstOrNull()

internal fun resolvePetDisplayName(
    storedName: String,
    selected: PetRosterEntry?,
): String {
    val trimmed = storedName.trim()
    val isLegacyDefault = trimmed == UserPreferences.DEFAULT_PET_NAME &&
        selected != null &&
        selected.id != UserPreferences.DEFAULT_PET_ID
    return if (trimmed.isNotEmpty() && !isLegacyDefault) {
        trimmed
    } else {
        selected?.defaultName ?: UserPreferences.DEFAULT_PET_NAME
    }
}
