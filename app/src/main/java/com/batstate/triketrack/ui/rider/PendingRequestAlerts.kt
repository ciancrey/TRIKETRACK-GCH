package com.batstate.triketrack.ui.rider

internal class PendingRequestTracker {
    private val knownIds = mutableSetOf<String>()
    private var initialized = false

    fun update(currentIds: Collection<String>): Set<String> {
        if (!initialized) {
            knownIds.addAll(currentIds)
            initialized = true
            return emptySet()
        }

        return currentIds.filterTo(linkedSetOf()) { knownIds.add(it) }
    }

    fun reset() {
        knownIds.clear()
        initialized = false
    }
}

internal fun shouldShowPendingRequestAlert(
    newRequestCount: Int,
    notificationsEnabled: Boolean,
    screenVisible: Boolean
): Boolean = newRequestCount > 0 && notificationsEnabled && screenVisible
