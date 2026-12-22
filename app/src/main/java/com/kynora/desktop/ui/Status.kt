package com.kynora.desktop.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Battery(val percent: Int, val charging: Boolean)
enum class Net(val label: String) { WIFI("Wi-Fi conectado"), MOBILE("Dados móveis"), OTHER("Conectado"), NONE("Sem conexão") }

private val ptBR = Locale("pt", "BR")

@Composable
fun rememberNow(): LocalDateTime {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000)
        }
    }
    return now
}

fun timeText(t: LocalDateTime, h24: Boolean): String = t.format(DateTimeFormatter.ofPattern(if (h24) "HH:mm" else "h:mm a", ptBR))
fun shortDateText(t: LocalDateTime): String = t.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBR))
fun longDateText(t: LocalDateTime): String = t.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ptBR))
fun monthTitle(t: java.time.YearMonth): String =
    t.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ptBR)).replaceFirstChar { it.uppercase() }

private fun battery(i: Intent?): Battery {
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return Battery(if (level < 0 || scale <= 0) -1 else level * 100 / scale, charging)
}

@Composable
fun rememberBattery(): Battery {
    val context = LocalContext.current.applicationContext
    var state by remember { mutableStateOf(Battery(-1, false)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { state = battery(i) }
        }
        val sticky = ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        state = battery(sticky)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

@Composable
fun rememberNetwork(): Net {
    val context = LocalContext.current.applicationContext
    var state by remember { mutableStateOf(Net.NONE) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, c: NetworkCapabilities) {
                state = when {
                    c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Net.WIFI
                    c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Net.MOBILE
                    else -> Net.OTHER
                }
            }
            override fun onLost(network: Network) { state = Net.NONE }
        }
        cm.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { cm.unregisterNetworkCallback(callback) }
    }
    return state
}
