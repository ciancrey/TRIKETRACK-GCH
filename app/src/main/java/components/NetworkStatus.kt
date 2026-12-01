package com.batstate.triketrack.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealLight
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class NetType { None, Wifi, Cellular, Other }

/**
 * Live connection info for the bubble.
 * [level] is the signal strength from 0 (very weak) to 4 (excellent).
 */
data class NetStatus(
    val type: NetType = NetType.None,
    val level: Int = 0,
    val label: String = "Off",
    val generation: String? = null,   // "5G", "4G", "3G", "2G" (mobile data, when allowed)
    val downMbps: Int = 0,             // Android's speed estimate
    val upMbps: Int = 0,
    val rssiDbm: Int? = null,          // Wi-Fi / signal strength in dBm when known
    val validated: Boolean = false     // true when the internet actually works
) {
    val qualityText: String
        get() = when {
            type == NetType.None -> "No connection"
            !validated -> "Connected, no internet"
            level >= 4 -> "Excellent"
            level == 3 -> "Good"
            level == 2 -> "Fair"
            else -> "Weak"
        }
}

/** Color of the ring and dot for a status. */
fun NetStatus.color(): Color = when {
    type == NetType.None || !validated -> Danger
    level >= 3 -> TealLight
    level == 2 -> Gold
    else -> Danger
}

private fun hasPhoneStatePermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun mobileGeneration(context: Context): String? {
    if (!hasPhoneStatePermission(context)) return null
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return null
    val type = runCatching { tm.dataNetworkType }.getOrNull() ?: return null
    return when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE, TelephonyManager.NETWORK_TYPE_IWLAN -> "4G"
        TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A, TelephonyManager.NETWORK_TYPE_EVDO_B,
        TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_CDMA, TelephonyManager.NETWORK_TYPE_1xRTT -> "2G"
        else -> null
    }
}

private fun cellularLevel(context: Context): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return null
    return runCatching { tm.signalStrength?.level }.getOrNull()
}

private fun readStatus(context: Context, cm: ConnectivityManager): NetStatus {
    val network = cm.activeNetwork ?: return NetStatus()
    val caps = cm.getNetworkCapabilities(network) ?: return NetStatus()
    val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    val down = caps.linkDownstreamBandwidthKbps / 1000
    val up = caps.linkUpstreamBandwidthKbps / 1000
    val strength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        caps.signalStrength.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED }
    } else null

    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
            @Suppress("DEPRECATION")
            val level = strength?.let { WifiManager.calculateSignalLevel(it, 5) }
                ?: speedLevel(down)
            NetStatus(NetType.Wifi, level.coerceIn(0, 4), "WiFi", null, down, up, strength, validated)
        }
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
            val gen = mobileGeneration(context)
            val level = cellularLevel(context) ?: speedLevel(down)
            NetStatus(NetType.Cellular, level.coerceIn(0, 4), gen ?: "Data", gen, down, up, strength, validated)
        }
        else -> NetStatus(NetType.Other, speedLevel(down), "Net", null, down, up, strength, validated)
    }
}

/** Fallback strength from Android's speed estimate when no signal reading is available. */
private fun speedLevel(downMbps: Int): Int = when {
    downMbps >= 20 -> 4
    downMbps >= 8 -> 3
    downMbps >= 2 -> 2
    downMbps > 0 -> 1
    else -> 0
}

/**
 * Watches Wi-Fi / mobile data and signal strength. Updates when the network changes and
 * re-reads the signal every 5 seconds.
 */
@Composable
fun rememberNetStatus(permissionVersion: Int = 0): State<NetStatus> {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val state = remember { mutableStateOf(readStatus(context, cm)) }

    DisposableEffect(cm) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { state.value = readStatus(context, cm) }
            override fun onLost(network: Network) { state.value = readStatus(context, cm) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                state.value = readStatus(context, cm)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }

    LaunchedEffect(permissionVersion) {
        while (true) {
            state.value = readStatus(context, cm)
            delay(5_000)
        }
    }
    return state
}

/** Measures round-trip time to the TrikeTrack server in milliseconds, or null if unreachable. */
private suspend fun measureLatencyMs(url: String): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val start = System.nanoTime()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 5_000
            readTimeout = 5_000
            useCaches = false
        }
        try {
            conn.responseCode
        } finally {
            conn.disconnect()
        }
        (System.nanoTime() - start) / 1_000_000
    }.getOrNull()
}

/** Popup with connection details: type, signal, speed estimate and live latency. */
@Composable
fun ConnectionDetailsDialog(status: NetStatus, onDismiss: () -> Unit, onPermissionGranted: () -> Unit) {
    val context = LocalContext.current
    val latency by produceState<Long?>(initialValue = -1L, status.type) {
        value = -1L
        value = if (status.type == NetType.None) null
        else measureLatencyMs("https://ysvdxpzpvesbkmsdthgp.supabase.co/auth/v1/health")
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onPermissionGranted() }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Tk.card, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .background(status.color(), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text("Connection", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
            }

            SignalBars(level = if (status.type == NetType.None) 0 else status.level, color = status.color())

            DetailRow(
                "Type",
                when (status.type) {
                    NetType.Wifi -> "Wi-Fi"
                    NetType.Cellular -> "Mobile data" + (status.generation?.let { " ($it)" } ?: "")
                    NetType.Other -> "Other network"
                    NetType.None -> "Offline"
                }
            )
            DetailRow(
                "Signal",
                status.qualityText + if (status.type != NetType.None) " · ${status.level}/4" else ""
            )
            status.rssiDbm?.let { DetailRow("Signal strength", "$it dBm") }
            if (status.type != NetType.None && status.downMbps > 0) {
                DetailRow("Speed (estimate)", "↓ ${status.downMbps} Mbps · ↑ ${status.upMbps} Mbps")
            }
            DetailRow(
                "Response time",
                when (val ms = latency) {
                    -1L -> "Checking…"
                    null -> "Can't reach server"
                    else -> "$ms ms · " + when {
                        ms < 150 -> "fast"
                        ms < 400 -> "okay"
                        else -> "slow"
                    }
                }
            )

            Text(
                text = when {
                    status.type == NetType.None -> "You're offline. Ride requests and live tracking won't update until you reconnect."
                    !status.validated -> "Connected but the internet isn't working. Try switching between Wi-Fi and mobile data."
                    status.level <= 1 || (latency ?: 0) > 800 -> "Weak connection. The map and rider location may update slowly."
                    else -> "Good enough for booking and live tracking."
                },
                color = Tk.sub,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            if (status.type == NetType.Cellular && status.generation == null && !hasPhoneStatePermission(context)) {
                Text(
                    "Show 4G / 5G type",
                    color = Teal,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Ink900, RoundedCornerShape(24.dp))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Text("Close", color = White, fontFamily = PaytoneOne, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.soft, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Tk.muted, fontFamily = Nunito, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 13.sp)
    }
}

@Composable
private fun SignalBars(level: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(28.dp)
    ) {
        (1..4).forEach { bar ->
            Box(
                Modifier
                    .width(10.dp)
                    .height((7 * bar).dp)
                    .background(if (bar <= level) color else Tk.soft, RoundedCornerShape(3.dp))
            )
        }
    }
}

/** Remembers a counter bumped when the phone-state permission is granted, to refresh the label. */
@Composable
fun rememberPermissionVersion() = remember { mutableIntStateOf(0) }
