package com.hadi.netdiff

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkProperties
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.InetAddress

private val Navy = Color(0xFF101827)
private val Panel = Color(0xFF1B2738)
private val Gold = Color(0xFFFFC857)
private val Muted = Color(0xFFB8C2D1)

data class NetworkReport(
    val ip: String,
    val isp: String,
    val org: String,
    val asn: String,
    val country: String,
    val connection: String,
    val dns: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NetDiffApp(this) }
    }
}

@Composable
fun NetDiffApp(context: Context) {
    var fiber by remember { mutableStateOf<NetworkReport?>(null) }
    var mobile by remember { mutableStateOf<NetworkReport?>(null) }
    var loading by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun runTest(label: String, save: (NetworkReport) -> Unit) {
        scope.launch {
            loading = label
            error = ""
            try {
                save(withContext(Dispatchers.IO) { inspectNetwork(context) })
            } catch (e: Exception) {
                error = "تست ناموفق بود: ${e.message ?: "خطای نامشخص"}"
            } finally {
                loading = ""
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Gold, background = Navy, surface = Panel,
        onPrimary = Navy, onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Navy).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("NETDIFF", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Text("مقایسه مسیر اینترنت و مشخصات شبکه", color = Muted)
            Text("هر تست را وقتی همان اتصال فعال است اجرا کن. بین دو تست، اتصال گوشی را عوض کن.", color = Muted, fontSize = 13.sp)
            Button(
                onClick = { runTest("fiber") { fiber = it } },
                enabled = loading.isEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy)
            ) { Text("بررسی مودم فیبر پیشگامان") }
            ReportCard("مودم فیبر", fiber)
            Button(
                onClick = { runTest("mobile") { mobile = it } },
                enabled = loading.isEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy)
            ) { Text("بررسی داده همراه رایتل") }
            ReportCard("داده همراه", mobile)
            if (loading.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = Gold, modifier = Modifier.size(22.dp))
                    Text("در حال بررسی شبکه…", color = Muted)
                }
            }
            if (error.isNotEmpty()) Text(error, color = Color(0xFFFF8A80))
            Button(
                onClick = { },
                enabled = fiber != null && mobile != null,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33445C))
            ) { Text("مقایسه دو اتصال") }
            if (fiber != null && mobile != null) CompareReports(fiber!!, mobile!!)
            Text(
                "نکته: نتیجه‌ها سرنخ فنی هستند؛ فیلیمو ممکن است علاوه بر IP از اطلاعات حساب، قرارداد اپراتور یا روش‌های دیگر تشخیص استفاده کند.",
                color = Muted, fontSize = 12.sp
            )
        }
    }
}

@Composable
fun ReportCard(title: String, report: NetworkReport?) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Gold, fontWeight = FontWeight.Bold)
            if (report == null) {
                Text("هنوز تستی ثبت نشده", color = Muted, fontSize = 13.sp)
            } else {
                InfoLine("IP عمومی", report.ip)
                InfoLine("ISP", report.isp)
                InfoLine("سازمان", report.org)
                InfoLine("ASN", report.asn)
                InfoLine("کشور IP", report.country)
                InfoLine("نوع اتصال", report.connection)
                InfoLine("DNS پاسخ‌گو", report.dns)
            }
        }
    }
}

@Composable
fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value.ifBlank { "نامشخص" }, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1.3f))
    }
}

@Composable
fun CompareReports(a: NetworkReport, b: NetworkReport) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("نتیجه مقایسه", color = Gold, fontWeight = FontWeight.Bold)
            val rows = listOf(
                "IP عمومی" to (a.ip to b.ip),
                "ISP" to (a.isp to b.isp),
                "سازمان" to (a.org to b.org),
                "ASN" to (a.asn to b.asn),
                "کشور" to (a.country to b.country),
                "نوع اتصال" to (a.connection to b.connection),
                "DNS" to (a.dns to b.dns)
            )
            rows.forEach { (name, pair) ->
                val same = pair.first == pair.second
                Text("$name: ${if (same) "یکسان" else "متفاوت"}", color = if (same) Muted else Gold, fontSize = 13.sp)
                Text("فیبر: ${pair.first}  |  همراه: ${pair.second}", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

private fun inspectNetwork(context: Context): NetworkReport {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork
    val caps = cm.getNetworkCapabilities(network)
    val kind = when {
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "داده همراه"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "اترنت"
        else -> "نامشخص"
    }
    val links: LinkProperties? = if (network != null) cm.getLinkProperties(network) else null
    val dns = links?.dnsServers?.joinToString { it.hostAddress ?: "" }?.ifBlank { "نامشخص" } ?: "نامشخص"
    val json = JSONObject(URL("https://ipwho.is/").readText())
    if (json.optBoolean("success", true).not()) throw IllegalStateException(json.optString("message", "IP lookup failed"))
    val connection = json.optJSONObject("connection") ?: JSONObject()
    val ip = json.optString("ip", "نامشخص")
    val isp = connection.optString("isp", "نامشخص")
    val org = connection.optString("org", "نامشخص")
    val asn = connection.optString("asn", "نامشخص")
    val country = json.optString("country", "نامشخص")
    return NetworkReport(ip, isp, org, asn, country, kind, dns)
}
