package com.aethryon.launcher.domain

import org.json.JSONObject
import java.security.MessageDigest

/** Outer envelope of a backup: format, version, checksum and the payload as a string. */
object BackupCodec {
    const val FORMAT = "aethryon-backup"
    const val VERSION = 1

    class BackupException(message: String) : Exception(message)

    fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun wrap(payload: String, now: Long, appVersion: String): String =
        JSONObject().put("format", FORMAT).put("version", VERSION).put("created", now)
            .put("app", appVersion).put("checksum", sha256(payload)).put("payload", payload).toString()

    /** Returns (version, payload). Throws [BackupException] with a user-readable reason. */
    fun unwrap(text: String): Pair<Int, String> {
        val o = try { JSONObject(text) } catch (e: Exception) { throw BackupException("This file is not an Aethryon backup (unreadable).") }
        if (o.optString("format") != FORMAT) throw BackupException("This file is not an Aethryon backup.")
        val v = o.optInt("version", -1)
        if (v < 1) throw BackupException("Backup version is missing or invalid.")
        if (v > VERSION) throw BackupException("This backup was made by a newer Aethryon (backup version $v). Update Aethryon first.")
        val payload = o.optString("payload", "")
        if (payload.isEmpty()) throw BackupException("Backup is empty or damaged.")
        if (sha256(payload) != o.optString("checksum")) throw BackupException("Backup is damaged (integrity check failed).")
        return v to payload
    }

    /** Upgrades an older payload to the current structure. Version 1 is current, so this is the identity for now. */
    fun upgrade(from: Int, payload: JSONObject): JSONObject = payload
}
