package com.liaquatali.netcheck.core

data class CheckResult(
    val target: String,
    val reachable: Boolean,
    val summary: String,
    val dnsMs: Long? = null,
    val tcpMs: Long? = null,
    val tlsMs: Long? = null,
    val httpCode: Int? = null,
    val totalMs: Long = 0L
)
