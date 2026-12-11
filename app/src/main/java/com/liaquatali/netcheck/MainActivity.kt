package com.liaquatali.netcheck

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liaquatali.netcheck.core.CheckResult
import com.liaquatali.netcheck.ui.NetCheckViewModel
import com.liaquatali.netcheck.ui.theme.NetCheckTheme

private val Ink = Color(0xFF07111F)
private val Glass = Color(0xCC14263B)
private val Line = Color(0x554DD9F5)
private val Muted = Color(0xFFA8BBD0)
private val Cyan = Color(0xFF5BE1FA)
private val Mint = Color(0xFF58E0B2)
private val Rose = Color(0xFFFF8299)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 17, 31)
        window.navigationBarColor = android.graphics.Color.rgb(7, 17, 31)
        setContent { NetCheckTheme { NetCheckScreen() } }
    }
}

@Composable
private fun NetCheckScreen(vm: NetCheckViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showHistory by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var selectedResult by remember { mutableStateOf<CheckResult?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not open selected file")
        }.onSuccess { vm.loadTargets(it); notice = "Targets imported" }
            .onFailure { notice = it.message ?: "Import failed" }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(vm.exportText()) }
                ?: error("Could not create report")
        }.onSuccess { notice = "Report exported" }
            .onFailure { notice = it.message ?: "Export failed" }
    }

    Box(Modifier.fillMaxSize().background(
        Brush.linearGradient(listOf(Color(0xFF07111F), Color(0xFF10253B), Color(0xFF211A3B)))
    )) {
        Box(Modifier.align(Alignment.TopEnd).size(260.dp).offset(x = 100.dp, y = (-80).dp)
            .background(Brush.radialGradient(listOf(Color(0x4436C9F5), Color.Transparent)), CircleShape))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1D8FB7), Color(0xFF6555B9)))),
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.netcheck_logo), null, tint = Color.Unspecified, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("NETCHECK", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                        Text("BULK REACHABILITY", color = Muted, fontSize = 10.sp, letterSpacing = 1.8.sp)
                        Text("Developed by Liaquat Ali", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    }
                    Surface(color = Color(0x3339D9F4), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                        Text("v1.0.0", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                    }
                }
            }
            item {
                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Target workspace", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("One explicit host per line · Up to 500 targets", color = Muted, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.Tune, null, tint = Cyan)
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = state.input,
                        onValueChange = vm::setInput,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp),
                        placeholder = { Text("example.com\nhttps://google.com\n1.1.1.1:443", color = Color(0xFF7890AA), lineHeight = 21.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 21.sp),
                        minLines = 5,
                        maxLines = 9,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Cyan, unfocusedBorderColor = Color(0x445D829D),
                            focusedContainerColor = Color(0x77202F45), unfocusedContainerColor = Color(0x77202F45),
                            cursorColor = Cyan
                        ),
                        shape = RoundedCornerShape(17.dp)
                    )
                    if (state.error != null) {
                        Spacer(Modifier.height(7.dp))
                        Text(state.error.orEmpty(), color = Rose, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/plain", "text/*")) },
                            modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Import", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            clipboard.getText()?.text?.let(vm::loadTargets)
                            notice = "Clipboard targets added"
                        }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Paste", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = vm::clearInput, modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Clear", fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { if (state.running) vm.stop() else vm.start() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (state.running) Color(0xFFB84764) else Color(0xFF168EB6)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (state.running) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.running) "STOP CHECKS" else "START REACHABILITY CHECK", fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    }
                    Text("DNS · TCP · verified TLS/SNI · HTTP status · latency", color = Color(0xFF9AB4CA), fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    MetricCard("TOTAL", state.total.toString(), Modifier.weight(1f), Cyan)
                    MetricCard("REACHABLE", state.reachable.toString(), Modifier.weight(1f), Mint)
                    MetricCard("FAILED", state.failed.toString(), Modifier.weight(1f), Rose)
                }
                if (state.total > 0) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = Cyan, trackColor = Color(0x445D7892))
                    Text(state.completed.toString() + " / " + state.total + " completed" +
                        if (state.running) "  ·  Checking" else "  ·  Finished",
                        color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showHistory) "Recent history" else "Check results", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showHistory = !showHistory }) {
                        Icon(if (showHistory) Icons.Default.NetworkCheck else Icons.Default.History, null, tint = Cyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text(if (showHistory) "Results" else "History", color = Cyan)
                    }
                }
                if (!showHistory) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("ALL", "UP", "DOWN").forEach { f ->
                            FilterChip(selected = state.filter == f, onClick = { vm.setFilter(f) },
                                label = { Text(when (f) { "UP" -> "Reachable"; "DOWN" -> "Failed"; else -> "All" }) })
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(vm.copyTargets(true))); notice = "Reachable targets copied"
                        }, enabled = state.reachable > 0) {
                            Icon(Icons.Default.CheckCircle, "Copy reachable", tint = Mint)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(vm.copyTargets(false))); notice = "All targets copied"
                        }, enabled = state.results.isNotEmpty()) {
                            Icon(Icons.Default.ContentCopy, "Copy all targets", tint = Cyan)
                        }
                        IconButton(onClick = { exportLauncher.launch("netcheck-report.txt") }, enabled = state.results.isNotEmpty()) {
                            Icon(Icons.Default.FileDownload, "Export report", tint = Cyan)
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(state.history.joinToString("\n") { it.target }))
                            notice = "History targets copied"
                        }, enabled = state.history.isNotEmpty()) { Text("Copy history") }
                        OutlinedButton(onClick = vm::clearHistory, enabled = state.history.isNotEmpty()) { Text("Clear history") }
                    }
                }
            }
            val list = if (showHistory) state.history else state.visibleResults
            if (list.isEmpty()) {
                item {
                    GlassPanel {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(if (showHistory) Icons.Default.History else Icons.Default.Search, null, tint = Color(0xFF7697B5), modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(if (showHistory) "No saved checks yet" else if (state.running) "Checking your targets…" else "Your results will appear here", color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                items(list, key = { (if (showHistory) "h-" else "r-") + it.target }) { result -> ResultCard(result) { selectedResult = result } }
            }
            item {
                Text("Safety boundary: only the hosts you enter are checked. No port scanning, CIDR expansion, subnet enumeration or network discovery.",
                    color = Color(0xFF8299B1), fontSize = 10.sp, lineHeight = 15.sp)
                Text("NetCheck Bulk · Developed by Liaquat Ali", color = Color(0xFF8DA8C0), fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        selectedResult?.let { result ->
            AlertDialog(
                onDismissRequest = { selectedResult = null },
                containerColor = Color(0xFF172B41),
                titleContentColor = Color.White,
                textContentColor = Color(0xFFD0DCE8),
                title = { Text("Host response", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(result.target, color = Cyan, fontWeight = FontWeight.SemiBold)
                        Text(if (result.reachable) "REACHABLE" else "FAILED",
                            color = if (result.reachable) Mint else Rose, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(result.summary, color = Color.White, fontSize = 13.sp)
                        Divider(color = Line)
                        ResponseLine("HTTP response", result.httpCode?.toString() ?: "No HTTP response")
                        ResponseLine("DNS resolution", result.dnsMs?.let { it.toString() + " ms" } ?: "Not completed")
                        ResponseLine("TCP connection", result.tcpMs?.let { it.toString() + " ms" } ?: "Not connected")
                        ResponseLine("TLS handshake", result.tlsMs?.let { it.toString() + " ms" } ?: "Not completed / not applicable")
                        ResponseLine("Total latency", result.totalMs.toString() + " ms")
                        Text("HTTP 301/302/403 responses still count as reachable when the connection succeeds.",
                            color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                    }
                },
                confirmButton = { TextButton(onClick = { selectedResult = null }) { Text("Close", color = Cyan) } }
            )
        }
        if (notice != null) {
            SnackbarHost(hostState = remember { SnackbarHostState() }, modifier = Modifier.align(Alignment.BottomCenter))
            LaunchedEffect(notice) { kotlinx.coroutines.delay(2200); notice = null }
            Surface(Modifier.align(Alignment.BottomCenter).padding(18.dp), color = Color(0xEE20364D), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                Text(notice.orEmpty(), color = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun GlassPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()
        .background(Brush.linearGradient(listOf(Color(0xDD1A3048), Color(0xAA15263E))), RoundedCornerShape(25.dp))
        .border(1.dp, Line, RoundedCornerShape(25.dp)).padding(17.dp), content = content)
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier, tint: Color) {
    Column(modifier.background(Color(0xBB192D43), RoundedCornerShape(18.dp))
        .border(1.dp, Color(0x4454CDEB), RoundedCornerShape(18.dp)).padding(12.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = tint, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ResultCard(result: CheckResult, onClick: () -> Unit) {
    val tint = if (result.reachable) Mint else Rose
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
        .background(Color(0xCC172B41), RoundedCornerShape(19.dp))
        .border(1.dp, tint.copy(alpha = .35f), RoundedCornerShape(19.dp))
        .clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).background(tint, CircleShape))
            Spacer(Modifier.width(9.dp))
            Text(result.target, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontSize = 14.sp)
            Text(if (result.reachable) "REACHABLE" else "FAILED", color = tint, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(7.dp))
        Text(result.summary, color = Color(0xFFD0DCE8), fontSize = 12.sp)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DetailPill("DNS", result.dnsMs?.let { it.toString() + "ms" } ?: "—", Modifier.weight(1f))
            DetailPill("TCP", result.tcpMs?.let { it.toString() + "ms" } ?: "—", Modifier.weight(1f))
            DetailPill("TLS", result.tlsMs?.let { it.toString() + "ms" } ?: "—", Modifier.weight(1f))
            DetailPill("HTTP", result.httpCode?.toString() ?: "—", Modifier.weight(1f))
        }
        Text("TOTAL  " + result.totalMs + " ms", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ResponseLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DetailPill(label: String, value: String, modifier: Modifier) {
    Column(modifier.background(Color(0x55243C55), RoundedCornerShape(10.dp)).padding(horizontal = 7.dp, vertical = 7.dp)) {
        Text(label, color = Color(0xFF8DA8C0), fontSize = 8.sp, letterSpacing = .5.sp)
        Text(value, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
