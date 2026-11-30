package com.batstate.triketrack

import com.batstate.triketrack.ble.shouldNotifyNearbyRider
import com.batstate.triketrack.data.NearbyBeaconRider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrikeBleAlertPolicyTest {
    @Test
    fun onlyAvailableRidersWithNotificationsEnabledCanAlert() {
        assertFalse(shouldNotifyNearbyRider(null, notificationsEnabled = true))
        assertFalse(
            shouldNotifyNearbyRider(
                NearbyBeaconRider(plate = "ABC-123", available = false),
                notificationsEnabled = true
            )
        )
        assertFalse(
            shouldNotifyNearbyRider(
                NearbyBeaconRider(plate = "ABC-123", available = true),
                notificationsEnabled = false
            )
        )
        assertTrue(
            shouldNotifyNearbyRider(
                NearbyBeaconRider(plate = "ABC-123", available = true),
                notificationsEnabled = true
            )
        )
    }
}
