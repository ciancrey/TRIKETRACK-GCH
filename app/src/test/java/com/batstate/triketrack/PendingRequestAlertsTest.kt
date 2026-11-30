package com.batstate.triketrack

import com.batstate.triketrack.ui.rider.PendingRequestTracker
import com.batstate.triketrack.ui.rider.shouldShowPendingRequestAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingRequestAlertsTest {
    @Test
    fun initialSnapshotDoesNotAlertButNewIdsDoOnlyOnce() {
        val tracker = PendingRequestTracker()

        assertTrue(tracker.update(listOf("existing")).isEmpty())
        assertEquals(setOf("new"), tracker.update(listOf("existing", "new")))
        assertTrue(tracker.update(listOf("existing", "new")).isEmpty())
    }

    @Test
    fun resetTreatsNextSnapshotAsBaseline() {
        val tracker = PendingRequestTracker()
        tracker.update(listOf("before-duty"))

        tracker.reset()

        assertTrue(tracker.update(listOf("while-off-duty")).isEmpty())
        assertEquals(setOf("after-duty"), tracker.update(listOf("while-off-duty", "after-duty")))
    }

    @Test
    fun alertRequiresNewRequestNotificationsAndVisibleScreen() {
        assertTrue(shouldShowPendingRequestAlert(1, notificationsEnabled = true, screenVisible = true))
        assertFalse(shouldShowPendingRequestAlert(0, notificationsEnabled = true, screenVisible = true))
        assertFalse(shouldShowPendingRequestAlert(1, notificationsEnabled = false, screenVisible = true))
        assertFalse(shouldShowPendingRequestAlert(1, notificationsEnabled = true, screenVisible = false))
    }
}
