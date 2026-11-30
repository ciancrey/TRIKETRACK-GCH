package com.batstate.triketrack.ble

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.batstate.triketrack.R
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object TrikeBleConstants {
    // 128-bit Service UUID (18 bytes) + 4-byte token in manufacturer data (8 bytes) + flags (3 bytes) = 29 bytes <= 31-byte BLE limit
    val SERVICE_UUID: UUID = UUID.fromString("8c7e4b20-9a1f-4d3e-b8c2-1f4e5a6b7c8d")
    const val MANUFACTURER_ID: Int = 0xFFFE
    const val NEARBY_RSSI_THRESHOLD: Int = -80
    const val ALERT_COOLDOWN_MS: Long = 120_000L
    const val NOTIFICATION_CHANNEL_ID: String = "trike_nearby_ble"
}

object TrikeBlePermissions {
    fun requiredAdvertisePermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            emptyArray()
        }

    fun requiredScanPermissions(): Array<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list += Manifest.permission.BLUETOOTH_SCAN
            list += Manifest.permission.BLUETOOTH_CONNECT
        } else {
            list += Manifest.permission.ACCESS_FINE_LOCATION
        }
        return list.toTypedArray()
    }

    fun requiredNearbyAlertPermissions(): Array<String> {
        val list = requiredScanPermissions().toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.POST_NOTIFICATIONS
        }
        return list.toTypedArray()
    }

    fun hasPermissions(context: Context, permissions: Array<String>): Boolean =
        permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
}

/**
 * Rider-side BLE Beacon Advertiser.
 * Broadcasts only the rotating 4-byte ephemeral token from rotate_rider_beacon() — never the rider's UUID.
 */
object TrikeBleBeacon {
    private var advertiser: BluetoothLeAdvertiser? = null
    private var activeCallback: AdvertiseCallback? = null

    @SuppressLint("MissingPermission")
    fun start(
        context: Context,
        beaconTokenHex: String,
        onError: (String) -> Unit = {}
    ): Boolean {
        if (!TrikeBlePermissions.hasPermissions(context, TrikeBlePermissions.requiredAdvertisePermissions())) {
            onError("Bluetooth advertise permission is required.")
            return false
        }

        val tokenBytes = hexToFourBytes(beaconTokenHex)
        if (tokenBytes == null) {
            onError("Invalid beacon token.")
            return false
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            onError("Turn on Bluetooth to broadcast your nearby beacon.")
            return false
        }

        val leAdvertiser = adapter.bluetoothLeAdvertiser
        if (leAdvertiser == null) {
            onError("This device does not support BLE advertising.")
            return false
        }

        stop()

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(false)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(TrikeBleConstants.SERVICE_UUID))
            .addManufacturerData(TrikeBleConstants.MANUFACTURER_ID, tokenBytes)
            .build()

        val callback = object : AdvertiseCallback() {
            override fun onStartFailure(errorCode: Int) {
                onError("BLE beacon failed to start (code $errorCode).")
            }
        }

        advertiser = leAdvertiser
        activeCallback = callback
        leAdvertiser.startAdvertising(settings, data, callback)
        return true
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        val cb = activeCallback
        val adv = advertiser
        activeCallback = null
        advertiser = null
        if (cb != null && adv != null) {
            runCatching { adv.stopAdvertising(cb) }
        }
    }

    private fun hexToFourBytes(hex: String): ByteArray? {
        val clean = hex.trim()
        if (clean.length != 8) return null
        return runCatching {
            ByteArray(4) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

/**
 * Passenger-side BLE Nearby Tricycle Scanner.
 * Scans only for TrikeTrack's Service UUID, applies RSSI + cooldown filtering, and fires a local alert.
 */
object TrikeBleScanner {
    private var scanner: BluetoothLeScanner? = null
    private var activeCallback: ScanCallback? = null
    private val lastSeenMs = ConcurrentHashMap<String, Long>()

    @SuppressLint("MissingPermission")
    fun start(
        context: Context,
        onBeaconDetected: (tokenHex: String, rssi: Int) -> Unit,
        onError: (String) -> Unit = {}
    ): Boolean {
        val scanPerms = TrikeBlePermissions.requiredScanPermissions()
        if (!TrikeBlePermissions.hasPermissions(context, scanPerms)) {
            onError("Bluetooth scan permission is required.")
            return false
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            onError("Turn on Bluetooth to receive nearby tricycle alerts.")
            return false
        }

        val leScanner = adapter.bluetoothLeScanner
        if (leScanner == null) {
            onError("BLE scanning is unavailable on this device.")
            return false
        }

        stop()

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(TrikeBleConstants.SERVICE_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (result.rssi < TrikeBleConstants.NEARBY_RSSI_THRESHOLD) return
                val bytes = result.scanRecord
                    ?.getManufacturerSpecificData(TrikeBleConstants.MANUFACTURER_ID)
                    ?: return
                if (bytes.size != 4) return

                val tokenHex = bytes.joinToString("") { "%02X".format(it) }
                val now = System.currentTimeMillis()
                val prev = lastSeenMs[tokenHex] ?: 0L
                if (now - prev < TrikeBleConstants.ALERT_COOLDOWN_MS) return

                lastSeenMs[tokenHex] = now
                onBeaconDetected(tokenHex, result.rssi)
            }

            override fun onScanFailed(errorCode: Int) {
                onError("BLE scan failed (code $errorCode).")
            }
        }

        scanner = leScanner
        activeCallback = callback
        leScanner.startScan(listOf(filter), settings, callback)
        return true
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        val cb = activeCallback
        val sc = scanner
        activeCallback = null
        scanner = null
        if (cb != null && sc != null) {
            runCatching { sc.stopScan(cb) }
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyNearbyTricycle(context: Context, plate: String?, bodyNo: String?): Boolean {
        ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return false

        val label = buildString {
            append("An available tricycle is passing nearby")
            if (!plate.isNullOrBlank()) append(" (Plate $plate")
            if (!bodyNo.isNullOrBlank()) append(" · $bodyNo")
            if (!plate.isNullOrBlank()) append(")")
            append(".")
        }

        val notification = NotificationCompat.Builder(context, TrikeBleConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Tricycle nearby")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return try {
            notificationManager.notify((plate ?: "trike").hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            TrikeBleConstants.NOTIFICATION_CHANNEL_ID,
            "Nearby Tricycle Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when an available TrikeTrack tricycle is detected via Bluetooth"
        }
        mgr.createNotificationChannel(channel)
    }
}