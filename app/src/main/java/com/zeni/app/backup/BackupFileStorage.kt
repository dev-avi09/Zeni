package com.zeni.app.backup

/**
 * File access boundary for manual backups. Locations are opaque strings so the domain
 * layer is independent of Android URIs and can be tested without a device.
 */
interface BackupFileStorage {

    suspend fun write(location: String, content: String)

    suspend fun read(location: String): String

    fun displayName(location: String): String?
}
