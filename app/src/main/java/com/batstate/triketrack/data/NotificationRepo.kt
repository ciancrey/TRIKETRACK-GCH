package com.batstate.triketrack.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.batstate.triketrack.R
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.OffsetDateTime

enum class NotificationKind { RideUpdate, Completed, Cancelled, NewRequest, Info }

@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeMillis: Long,
    val kind: NotificationKind = NotificationKind.Info
)

/**
 * In-app notification feed.
 *
 * Items are built from the user's ride history in Supabase (rider accepted, arrived, trip
 * completed, cancelled, no rider found, no-show) plus a few local items saved on the phone
 * (for riders: new pickup requests). Read/unread state is kept on the phone.
 */
object NotificationRepo {
    private const val PREFS = "triketrack_notifications"
    private const val KEY_LAST_SEEN = "last_seen_"
    private const val KEY_LOCAL = "local_items_"
    private const val KEY_POSTED = "posted_ids_"
    private const val CHANNEL_ID = "triketrack_updates"
    private const val MAX_ITEMS = 60
    private const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000 // 30 days

    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    private fun parseTime(value: String?): Long? =
        value?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

    /** Loads the newest notifications for the signed-in user, newest first. */
    suspend fun load(context: Context, role: String): List<AppNotification> {
        val uid = currentUserId() ?: return emptyList()
        val rides = runCatching {
            if (role == "rider") RideRepo.getRiderHistory(uid) else RideRepo.getPassengerHistory(uid)
        }.getOrDefault(emptyList())

        val fromRides = rides.flatMap { if (role == "rider") riderEvents(it) else passengerEvents(it) }
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        return (fromRides + localItems(context, uid))
            .filter { it.timeMillis >= cutoff }
            .distinctBy { it.id }
            .sortedByDescending { it.timeMillis }
            .take(MAX_ITEMS)
    }

    private fun passengerEvents(r: RideRow): List<AppNotification> = buildList {
        parseTime(r.acceptedAt)?.let {
            add(AppNotification("${r.id}-accepted", "Rider found", "A rider accepted your request and is heading to your pickup point.", it, NotificationKind.RideUpdate))
        }
        parseTime(r.arrivedAt)?.let {
            add(AppNotification("${r.id}-arrived", "Your rider has arrived", "Meet your rider at the pickup point.", it, NotificationKind.RideUpdate))
        }
        val endTime = parseTime(r.completedAt) ?: parseTime(r.pickedUpAt) ?: parseTime(r.arrivedAt)
            ?: parseTime(r.acceptedAt) ?: parseTime(r.requestedAt)
        when (r.status) {
            "completed" -> parseTime(r.completedAt)?.let {
                add(AppNotification("${r.id}-completed", "Trip completed", "Thanks for riding! Fare paid: ₱${r.total ?: 0} cash.", it, NotificationKind.Completed))
            }
            "cancelled" -> endTime?.let {
                add(AppNotification("${r.id}-cancelled", "Ride cancelled", "Your ride was cancelled.", it, NotificationKind.Cancelled))
            }
            "no_rider" -> (parseTime(r.expiresAt) ?: endTime)?.let {
                add(AppNotification("${r.id}-norider", "No rider available", "No rider accepted your request. Please try again in a few minutes.", it, NotificationKind.Cancelled))
            }
            "no_show" -> endTime?.let {
                add(AppNotification("${r.id}-noshow", "Marked as no-show", "Your rider couldn't find you at the pickup point.", it, NotificationKind.Cancelled))
            }
        }
    }

    private fun riderEvents(r: RideRow): List<AppNotification> = buildList {
        val endTime = parseTime(r.completedAt) ?: parseTime(r.pickedUpAt) ?: parseTime(r.arrivedAt)
            ?: parseTime(r.acceptedAt) ?: parseTime(r.requestedAt)
        when (r.status) {
            "completed" -> parseTime(r.completedAt)?.let {
                val net = (r.total ?: 0) - (r.platformFee ?: 0)
                add(AppNotification("${r.id}-completed", "Trip completed", "You earned ₱$net from this trip.", it, NotificationKind.Completed))
            }
            "cancelled" -> endTime?.let {
                add(AppNotification("${r.id}-cancelled", "Trip cancelled", "This trip was cancelled.", it, NotificationKind.Cancelled))
            }
            "no_show" -> endTime?.let {
                add(AppNotification("${r.id}-noshow", "No-show recorded", "The passenger didn't show up at the pickup point.", it, NotificationKind.Cancelled))
            }
        }
    }

    // ───── Local items (saved on this phone) ─────

    private fun localItems(context: Context, uid: String): List<AppNotification> {
        val raw = prefs(context).getString(KEY_LOCAL + uid, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<AppNotification>>(raw) }.getOrDefault(emptyList())
    }

    fun addLocal(context: Context, item: AppNotification) {
        val uid = currentUserId() ?: return
        val updated = (listOf(item) + localItems(context, uid))
            .distinctBy { it.id }
            .sortedByDescending { it.timeMillis }
            .take(MAX_ITEMS)
        prefs(context).edit().putString(KEY_LOCAL + uid, json.encodeToString(updated)).apply()
    }

    // ───── Read / unread ─────

    /** Time the user last opened the notification list. The first time, starts from now. */
    fun lastSeen(context: Context): Long {
        val uid = currentUserId() ?: return Long.MAX_VALUE
        val p = prefs(context)
        val key = KEY_LAST_SEEN + uid
        if (!p.contains(key)) p.edit().putLong(key, System.currentTimeMillis()).apply()
        return p.getLong(key, System.currentTimeMillis())
    }

    fun markAllSeen(context: Context) {
        val uid = currentUserId() ?: return
        prefs(context).edit().putLong(KEY_LAST_SEEN + uid, System.currentTimeMillis()).apply()
    }

    // ───── Phone (system) notifications ─────

    /**
     * Shows an Android notification for each unread item that hasn't been shown yet.
     * Notifications are always on in TrikeTrack; Android may still block them if the user
     * denies the permission in system settings.
     */
    fun postNew(context: Context, items: List<AppNotification>) {
        val uid = currentUserId() ?: return
        val seen = lastSeen(context)
        val p = prefs(context)
        val posted = p.getStringSet(KEY_POSTED + uid, emptySet()).orEmpty().toMutableSet()
        val fresh = items.filter { it.timeMillis > seen && it.id !in posted }
        if (fresh.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        fresh.forEach { item ->
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(item.title)
                .setContentText(item.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(item.id.hashCode(), n)
            } catch (_: SecurityException) {
            }
            posted += item.id
        }
        p.edit().putStringSet(KEY_POSTED + uid, posted.toList().takeLast(300).toSet()).apply()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Ride updates", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Updates about your TrikeTrack rides"
            }
        )
    }
}
