package com.liaquatali.netcheck.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class ReachabilityChecker {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun check(raw: String): CheckResult = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        val parsed = parse(raw) ?: return@withContext CheckResult(raw, false, "Invalid target")
        var dnsMs: Long? = null
        var tcpMs: Long? = null
        var tlsMs: Long? = null
        var code: Int? = null
        try {
            val dnsStart = System.nanoTime()
            val addresses = java.net.InetAddress.getAllByName(parsed.host)
            dnsMs = elapsed(dnsStart)
            if (addresses.isEmpty()) return@withContext CheckResult(raw, false, "DNS returned no addresses", dnsMs = dnsMs, totalMs = elapsed(started))

            val tcpStart = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(parsed.host, parsed.port), 5000)
            }
            tcpMs = elapsed(tcpStart)

            if (parsed.scheme == "https") {
                val tlsStart = System.nanoTime()
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                (factory.createSocket(parsed.host, parsed.port) as SSLSocket).use { ssl ->
                    ssl.soTimeout = 5000
                    ssl.startHandshake()
                }
                tlsMs = elapsed(tlsStart)
            }

            if (parsed.httpUrl != null) {
                try {
                    val request = Request.Builder().url(parsed.httpUrl).head().build()
                    http.newCall(request).execute().use { response -> code = response.code }
                } catch (_: Exception) {
                    // TCP/TLS already succeeded: an HTTP-layer error does not erase reachability.
                }
            }
            val summary = when {
                code != null -> "HTTP response received"
                parsed.scheme == "https" -> "DNS, TCP and TLS successful"
                else -> "DNS and TCP successful"
            }
            CheckResult(raw, true, summary, dnsMs, tcpMs, tlsMs, code, elapsed(started))
        } catch (e: Exception) {
            CheckResult(raw, false, e.message?.take(110) ?: "Connection failed", dnsMs, tcpMs, tlsMs, code, elapsed(started))
        }
    }

    private data class Target(val host: String, val port: Int, val scheme: String, val httpUrl: String?)

    private fun parse(raw: String): Target? {
        val value = raw.trim()
        if (value.isBlank() || value.contains("/") && !value.startsWith("http://") && !value.startsWith("https://")) return null
        return try {
            val uri = if (value.startsWith("http://") || value.startsWith("https://")) URI(value) else URI("tcp://$value")
            val host = uri.host ?: return null
            if (host.contains("*") || host.equals("localhost", true)) return null
            val scheme = if (uri.scheme == "https") "https" else if (uri.scheme == "http") "http" else "tcp"
            val port = when {
                uri.port > 0 -> uri.port
                scheme == "https" -> 443
                scheme == "http" -> 80
                else -> 443
            }
            val url = if (scheme == "http" || scheme == "https") value else null
            Target(host, port, scheme, url)
        } catch (_: Exception) { null }
    }

    private fun elapsed(start: Long) = (System.nanoTime() - start) / 1_000_000
}
