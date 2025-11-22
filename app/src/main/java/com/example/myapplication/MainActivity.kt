package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyApplicationTheme {
                SmartTapScreen()
            }
        }
    }
}

@Composable
fun SmartTapScreen() {

    // ESP32 IP (읽기 전용)
    val esp32Ip = "192.168.1.100"

    var tap1State by remember { mutableStateOf(false) }
    var tap2State by remember { mutableStateOf(false) }

    var tap1Power by remember { mutableStateOf(0.0) }
    var tap2Power by remember { mutableStateOf(0.0) }

    // ========================
    // 실시간 전력 업데이트
    // ========================
    LaunchedEffect(true) {
        while (true) {
            updatePower(
                esp32Ip,
                { tap1Power = it },
                { tap2Power = it }
            )
            delay(1000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {

        // ==============================
        // 상단 대시보드 스타일 변경
        // ==============================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4C6EF5),
                            Color(0xFF3B5BDB)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Smart MultiTap",
                    color = Color.White,
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "ESP32 IP : $esp32Ip",
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==============================
        // 전력 표시 큰 박스
        // ==============================
        PowerSummary(tap1Power, tap2Power)

        Spacer(modifier = Modifier.height(20.dp))

        // ==============================
        // 채널 카드 UI
        // ==============================
        ChannelCard(
            title = "채널 1",
            power = tap1Power,
            switchState = tap1State,
            color = Color(0xFFF06595),
            onToggle = {
                tap1State = it
                controlRelay(esp32Ip, 1, it)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ChannelCard(
            title = "채널 2",
            power = tap2Power,
            switchState = tap2State,
            color = Color(0xFF40C057),
            onToggle = {
                tap2State = it
                controlRelay(esp32Ip, 2, it)
            }
        )
    }
}

// ========================================
// 전력 대시보드 UI
// ========================================
@Composable
fun PowerSummary(p1: Double, p2: Double) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(Color(0xFFEEF2FF))
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text("총 전력", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${String.format("%.1f", p1 + p2)} W",
                fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF364FC7)
            )
        }
    }
}

// ========================================
// 채널 카드 UI
// ========================================
@Composable
fun ChannelCard(
    title: String,
    power: Double,
    switchState: Boolean,
    color: Color,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(Color.White)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = MaterialTheme.typography.titleLarge.fontSize)
                Switch(checked = switchState, onCheckedChange = onToggle)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                "전력 : ${String.format("%.1f", power)} W",
                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

// ========================================
// ESP32 제어 관련 함수
// ========================================
fun controlRelay(ip: String, tap: Int, turnOn: Boolean) {
    val url =
        if (turnOn) "http://$ip/relay${tap}/on"
        else "http://$ip/relay${tap}/off"

    GlobalScope.launch(Dispatchers.IO) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 2000
            conn.readTimeout = 2000

            conn.inputStream.close()
            conn.disconnect()

        } catch (_: Exception) { }
    }
}

fun updatePower(ip: String, update1: (Double) -> Unit, update2: (Double) -> Unit) {
    GlobalScope.launch(Dispatchers.IO) {
        try {
            val url = "http://$ip/status"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"

            val result = conn.inputStream.bufferedReader().readText()
            conn.disconnect()

            val json = JSONObject(result)

            update1(json.getDouble("tap1_power"))
            update2(json.getDouble("tap2_power"))

        } catch (_: Exception) { }
    }
}
