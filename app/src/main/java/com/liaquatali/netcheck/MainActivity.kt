package com.liaquatali.netcheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liaquatali.netcheck.ui.NetCheckViewModel
import com.liaquatali.netcheck.ui.CheckUiState
import com.liaquatali.netcheck.ui.theme.NetCheckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NetCheckTheme { NetCheckScreen() } }
    }
}

@Composable
private fun NetCheckScreen(vm: NetCheckViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val bg = Brush.linearGradient(listOf(Color(0xFF071321), Color(0xFF101A35), Color(0xFF21163B)))
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF081321)) {
        Box(Modifier.fillMaxSize().background(bg)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 28.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).background(Color(0x3339D7FF), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.NetworkCheck, null, tint = Color(0xFF54D9FF))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("NETCHECK", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("BULK REACHABILITY", color = Color(0xFF91A9C5), fontSize = 11.sp, letterSpacing = 1.5.sp)
                        }
                        Text("v1.0", color = Color(0xFF91A9C5), fontSize = 12.sp)
                    }
                }
                item {
                    Column(
                        Modifier.fillMaxWidth().background(Color(0xAA14263B), RoundedCornerShape(24.dp))
                            .border(1.dp, Color(0x5549C9F5), RoundedCornerShape(24.dp)).padding(18.dp)
                    ) {
                        Text("Target workspace", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Enter domains, IPs or IP:port — one target per line.", color = Color(0xFF9DB3CC), fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        BasicTextField(
                            value = state.input,
                            onValueChange = vm::setInput,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 124.dp).background(Color(0xAA091727), RoundedCornerShape(16.dp)).padding(14.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 21.sp),
                            decorationBox = { inner ->
                                Box {
                                    if (state.input.isEmpty()) Text("example.com\nhttps://google.com\n1.1.1.1:443", color = Color(0xFF637D99), fontSize = 14.sp)
                                    inner()
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = vm::clearInput, modifier = Modifier.weight(1f)) { Text("Clear") }
                            Button(
                                onClick = { if (state.running) vm.stop() else vm.start() },
                                modifier = Modifier.weight(1.5f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (state.running) Color(0xFFB84D68) else Color(0xFF16A9D2))
                            ) {
                                Icon(if (state.running) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.running) "Stop checks" else "Start checks")
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MetricCard("TOTAL", state.total.toString(), Modifier.weight(1f))
                        MetricCard("REACHABLE", state.reachable.toString(), Modifier.weight(1f), Color(0xFF42D6A4))
                        MetricCard("FAILED", state.failed.toString(), Modifier.weight(1f), Color(0xFFFF7891))
                    }
                    if (state.total > 0) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = Color(0xFF43D5F4),
                            trackColor = Color(0x334D6680)
                        )
                        Text("${state.completed} / ${state.total} completed", color = Color(0xFF9DB3CC), fontSize = 11.sp)
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Results", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Text("ALL", color = Color(0xFF56D9F7), fontSize = 11.sp, modifier = Modifier.clickable { vm.setFilter("ALL") }.padding(6.dp))
                        Text("UP", color = Color(0xFF42D6A4), fontSize = 11.sp, modifier = Modifier.clickable { vm.setFilter("UP") }.padding(6.dp))
                        Text("DOWN", color = Color(0xFFFF7891), fontSize = 11.sp, modifier = Modifier.clickable { vm.setFilter("DOWN") }.padding(6.dp))
                    }
                }
                if (state.visibleResults.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().background(Color(0x6614263B), RoundedCornerShape(18.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(if (state.running) "Checking targets…" else "Your results will appear here.", color = Color(0xFF9DB3CC))
                        }
                    }
                } else {
                    items(state.visibleResults, key = { it.target }) { result ->
                        ResultCard(result)
                    }
                }
                item {
                    Text("Checks are limited to targets you explicitly provide. No port scanning, CIDR expansion or network discovery.", color = Color(0xFF7189A5), fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier, tint: Color = Color(0xFF63CFF0)) {
    Column(modifier.background(Color(0x99182B42), RoundedCornerShape(17.dp)).border(1.dp, Color(0x334FC7E8), RoundedCornerShape(17.dp)).padding(12.dp)) {
        Text(label, color = Color(0xFF91A9C5), fontSize = 9.sp, letterSpacing = 1.sp)
        Text(value, color = tint, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ResultCard(result: com.liaquatali.netcheck.core.CheckResult) {
    val good = result.reachable
    Column(Modifier.fillMaxWidth().background(Color(0xAA15283E), RoundedCornerShape(17.dp)).border(1.dp, if (good) Color(0x5542D6A4) else Color(0x55FF7891), RoundedCornerShape(17.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(if (good) Color(0xFF42D6A4) else Color(0xFFFF7891), RoundedCornerShape(50)))
            Spacer(Modifier.width(9.dp))
            Text(result.target, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (good) "REACHABLE" else "FAILED", color = if (good) Color(0xFF42D6A4) else Color(0xFFFF7891), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(result.summary, color = Color(0xFFB5C7DB), fontSize = 12.sp)
        Text("DNS ${result.dnsMs ?: "—"} ms  •  TCP ${result.tcpMs ?: "—"} ms  •  TLS ${result.tlsMs ?: "—"} ms  •  HTTP ${result.httpCode ?: "—"}  •  Total ${result.totalMs} ms", color = Color(0xFF7FA1BF), fontSize = 10.sp)
    }
}
