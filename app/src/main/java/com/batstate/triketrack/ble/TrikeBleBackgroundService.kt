package com.batstate.triketrack.ble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.batstate.triketrack.R
import com.batstate.triketrack.data.NearbyBeaconRider
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TrikeBleBackgroundService : Service() {

    companion object {
        private const val ACTION_SCAN = "com.batstate.triketrack.ble.SCAN"
        private const val ACTION_ADVERTISE = "com.batstate.triketrack.ble.ADVERTISE"
        private const val EXTRA_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val CHANNEL_ID = "triketrack_ble_service"
        private const val NOTIFICATION_ID = 3201
        private const val TOKEN_TTL_MINUTES = 30
        private const val TOKEN_REFRESH_MS = 25 * 60 * 1000L

        fun startPassengerScanner(context: Context, notificationsEnabled: Boolean) {
            startService(
                context,
                Intent(context, TrikeBleBackgroundService::class.java)
                    .setAction(ACTION_SCAN)
                    .putExtra(EXTRA_NOTIFICATIONS_ENABLED, notificationsEnabled)
            )
        }

        fun stopPassengerScanner(context: Context) {
            context.stopService(Intent(context, TrikeBleBackgroundService::class.java))
        }

        fun startRiderBeacon(context: Context) {
            startService(
                context,
                Intent(context, TrikeBleBackgroundService::class.java)
                    .setAction(ACTION_ADVERTISE)
            )
        }

        fun stopRiderBeacon(context: Context) {
            context.stopService(Intent(context, TrikeBleBackgroundService::class.java))
        }

        private fun startService(context: Context, intent: Intent) {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeAction: String? = null
    @Volatile
    private var notificationsEnabled = false
    private var advertiserJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action != ACTION_SCAN && action != ACTION_ADVERTISE) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (action == activeAction) {
            if (action == ACTION_SCAN) {
                notificationsEnabled = intent.getBooleanExtra(EXTRA_NOTIFICATIONS_ENABLED, false)
            }
            return START_REDELIVER_INTENT
        }

        stopActiveMode()
        activeAction = action
        notificationsEnabled = intent.getBooleanExtra(EXTRA_NOTIFICATIONS_ENABLED, false)
        startForegroundForBle()

        when (action) {
            ACTION_SCAN -> startScanning()
            ACTION_ADVERTISE -> startAdvertising()
        }
        return START_REDELIVER_INTENT
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopActiveMode()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startScanning() {
        if (!TrikeBleScanner.start(
                context = this,
                onBeaconDetected = { tokenHex, _ ->
                    serviceScope.launch {
                        try {
                            val info = SettingsRepo.lookupRiderByBeacon(tokenHex)
                            if (info != null && shouldNotifyNearbyRider(info, notificationsEnabled)) {
                                if (!TrikeBleScanner.notifyNearbyTricycle(this@TrikeBleBackgroundService, info.plate, info.bodyNo)) {
                                    updateForegroundText("Enable notifications to receive nearby alerts.")
                                }
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            updateForegroundText("Could not verify nearby tricycle.")
                        }
                    }
                },
                onError = ::updateForegroundText
            )
        ) {
            updateForegroundText("Turn on Bluetooth and grant scan permission.")
        } else {
            updateForegroundText("Scanning for verified, available tricycles.")
        }
    }

    private fun startAdvertising() {
        advertiserJob = serviceScope.launch {
            while (isActive) {
                try {
                    val riderId = supabase.auth.currentUserOrNull()?.id
                    if (riderId == null) {
                        updateForegroundText("Sign in to broadcast your rider beacon.")
                        stopSelf()
                        return@launch
                    }
                    val rider = RideRepo.getRiderInfo(riderId)
                    if (!rider.verified || !rider.onDuty) {
                        updateForegroundText("Go on duty to broadcast your rider beacon.")
                        stopSelf()
                        return@launch
                    }
                    if (!TrikeBlePermissions.hasPermissions(
                            this@TrikeBleBackgroundService,
                            TrikeBlePermissions.requiredAdvertisePermissions()
                        )
                    ) {
                        updateForegroundText("Grant Bluetooth permissions to broadcast your rider beacon.")
                        return@launch
                    }
                    val lease = SettingsRepo.rotateRiderBeacon(TOKEN_TTL_MINUTES)
                    if (!TrikeBleBeacon.start(this@TrikeBleBackgroundService, lease.beaconToken, ::updateForegroundText)) {
                        delay(60_000L)
                        continue
                    }
                    updateForegroundText("Broadcasting your nearby rider beacon.")
                    delay(TOKEN_REFRESH_MS)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    updateForegroundText("Could not refresh rider beacon.")
                    delay(60_000L)
                }
            }
        }

    }

    private fun stopActiveMode() {
        advertiserJob?.cancel()
        advertiserJob = null
        TrikeBleScanner.stop()
        TrikeBleBeacon.stop()
        activeAction = null
    }

    private fun startForegroundForBle() {
        val notification = buildNotification("Bluetooth feature is active.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateForegroundText(text: String) {
        ensureNotificationChannel()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): Notification {
        ensureNotificationChannel()
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("TrikeTrack Bluetooth")
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Bluetooth background activity",
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }
}

internal fun shouldNotifyNearbyRider(
    rider: NearbyBeaconRider?,
    notificationsEnabled: Boolean
): Boolean = rider?.available == true && notificationsEnabled
