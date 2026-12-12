package io.github.aadhithianm.taskbuddy.data.backup

import io.github.aadhithianm.taskbuddy.data.backup.BackupJsonReaders.requireBackup
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.requireKey(key: String): Any {
    requireBackup(has(key) && !isNull(key)) { "Missing required field: $key" }
    return get(key)
}

internal fun JSONObject.requireString(key: String): String {
    val value = requireKey(key)
    requireBackup(value is String) { "Field $key must be a string." }
    val str = value as String
    requireBackup(!str.contains('\u0000')) { "Field $key contains invalid null byte." }
    return str
}

internal fun JSONObject.requireNonBlankString(key: String): String {
    val value = requireString(key)
    requireBackup(value.isNotBlank()) { "Field $key must not be blank." }
    return value
}

internal fun JSONObject.optionalString(key: String): String? =
    if (!has(key) || isNull(key)) null else requireString(key)

internal fun JSONObject.requireBoolean(key: String): Boolean {
    val value = requireKey(key)
    requireBackup(value is Boolean) { "Field $key must be a boolean." }
    return value as Boolean
}

internal fun JSONObject.requireInt(key: String): Int {
    val longVal = requireLong(key)
    requireBackup(longVal in Int.MIN_VALUE..Int.MAX_VALUE) { "Field $key is out of integer range." }
    return longVal.toInt()
}

internal fun JSONObject.requireLong(key: String): Long {
    val value = requireKey(key)
    requireBackup(value is Number && value !is Double && value !is Float) {
        "Field $key must be an integer."
    }
    return (value as Number).toLong()
}

internal fun JSONObject.requirePositiveLong(key: String): Long {
    val value = requireLong(key)
    requireBackup(value > 0L) { "Field $key must be positive." }
    return value
}

internal fun JSONObject.optionalLong(key: String): Long? =
    if (!has(key) || isNull(key)) null else requireLong(key)

internal fun JSONObject.requireArray(key: String): JSONArray {
    val value = requireKey(key)
    requireBackup(value is JSONArray) { "Field $key must be an array." }
    return value as JSONArray
}
