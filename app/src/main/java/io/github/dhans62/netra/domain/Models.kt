package io.github.dhans62.netra.domain

data class NetInfo(
    val ip: String,
    val prefix: Int,
    val gateway: String?,
    val dns: List<String>,
)

data class Device(
    val octet: Int,
    val ip: String,
    val hostname: String?,
    val latencyMs: Long,
    val isSelf: Boolean,
)
