package com.liaquatali.netcheck.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.coroutines.coroutineContext

/** Checks one explicitly supplied endpoint. It never enumerates ports or networks. */
class ReachabilityChecker {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun check(raw: String): CheckResult = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        val target = TargetParser.parse(raw)
            ?: return@withContext CheckResult(raw, false, "Invalid target format", totalMs = elapsed(started))
        var dnsMs: Long? = null
        var tcpMs: Long? = null
        var tlsMs: Long? = null
        var httpCode: Int? = null
        var tlsFailure: String? = null
        try {
            coroutineContext.ensureActive()
            val dnsStart = System.nanoTime()
            val addresses = InetAddress.getAllByName(target.host)
            dnsMs = elapsed(dnsStart)
            if (addresses.isEmpty()) {
                return@withContext CheckResult(raw, false, "DNS returned no addresses", dnsMs = dnsMs, totalMs = elapsed(started))
            }

            coroutineContext.ensureActive()
            val tcpStart = System.nanoTime()
            Socket().use { it.connect(InetSocketAddress(target.host, target.port), CONNECT_TIMEOUT_MS) }
            tcpMs = elapsed(tcpStart)

            if (target.scheme == "https") {
                coroutineContext.ensureActive()
                val tlsStart = System.nanoTime()
                try {
                    tlsHandshake(target.host, target.port)
                    tlsMs = elapsed(tlsStart)
                } catch (e: Exception) {
                    coroutineContext.ensureActive()
                    tlsFailure = e.message?.take(90) ?: "TLS handshake failed"
                }
            }

            if (target.httpUrl != null && tlsFailure == null) {
                coroutineContext.ensureActive()
                try {
                    val request = Request.Builder().url(target.httpUrl).get().build()
                    http.newCall(request).execute().use { httpCode = it.code }
                } catch (_: Exception) {
                    // TCP/TLS success remains a positive reachability result.
                }
            }

            val summary = when {
                httpCode != null -> "HTTP response received"
                tlsFailure != null -> "TCP reachable; TLS failed: " + tlsFailure
                target.scheme == "https" -> "DNS, TCP and verified TLS successful"
                else -> "DNS and TCP successful"
            }
            CheckResult(raw, true, summary, dnsMs, tcpMs, tlsMs, httpCode, elapsed(started))
        } catch (e: Exception) {
            coroutineContext.ensureActive()
            CheckResult(
                raw, false, e.message?.take(110)?.ifBlank { "Connection failed" } ?: "Connection failed",
                dnsMs, tcpMs, tlsMs, httpCode, elapsed(started)
            )
        }
    }

    private fun tlsHandshake(host: String, port: Int) {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        (factory.createSocket() as SSLSocket).use { socket ->
            socket.soTimeout = CONNECT_TIMEOUT_MS
            socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            val parameters: SSLParameters = socket.sslParameters
            parameters.endpointIdentificationAlgorithm = "HTTPS"
            if (!isIpAddress(host)) parameters.serverNames = listOf(SNIHostName(host))
            socket.sslParameters = parameters
            socket.startHandshake()
        }
    }

    private fun isIpAddress(host: String): Boolean =
        host.contains(':') || host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))

    private fun elapsed(start: Long): Long = (System.nanoTime() - start) / 1_000_000

    private companion object { const val CONNECT_TIMEOUT_MS = 5_000 }
}

internal data class ParsedTarget(
    val host: String,
    val port: Int,
    val scheme: String,
    val httpUrl: String?
)

internal object TargetParser {
    fun parse(raw: String): ParsedTarget? {
        val value = raw.trim()
        if (value.isEmpty() || value.any { it.isWhitespace() } || value.contains('*')) return null
        return try {
            val hasHttpScheme = value.startsWith("https://", true) || value.startsWith("http://", true)
            val explicitTcp = value.startsWith("tcp://", true)
            val uri = when {
                hasHttpScheme || explicitTcp -> URI(value)
                else -> URI("tcp://$value")
            }
            val host = uri.host?.removePrefix("[")?.removeSuffix("]")?.takeIf { it.isNotBlank() } ?: return null
            if (host.equals("localhost", true) || host.endsWith(".local", true)) return null
            if (uri.rawUserInfo != null || uri.rawFragment != null) return null
            if (!hasHttpScheme && (!uri.rawPath.isNullOrEmpty() || uri.rawQuery != null)) return null

            val scheme = when {
                uri.scheme.equals("http", true) -> "http"
                uri.scheme.equals("https", true) -> "https"
                explicitTcp -> "tcp"
                uri.port == -1 -> "https"
                else -> "tcp"
            }
            val port = when {
                uri.port in 1..65535 -> uri.port
                uri.port != -1 -> return null
                scheme == "https" -> 443
                scheme == "http" -> 80
                else -> 443
            }
            val httpUrl = if (scheme == "http" || scheme == "https") {
                when {
                    hasHttpScheme && uri.rawPath.isNullOrEmpty() -> "$value/"
                    hasHttpScheme -> value
                    else -> "https://$value/"
                }
            } else null
            ParsedTarget(host, port, scheme, httpUrl)
        } catch (_: Exception) {
            null
        }
    }
}
