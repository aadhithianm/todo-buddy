package io.github.aadhithianm.taskbuddy.data.backup

import io.github.aadhithianm.taskbuddy.data.backup.BackupJsonReaders.requireBackup
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.requireObject(key: String): JSONObject {
    val value = requireKey(key)
    requireBackup(value is JSONObject) { "Field $key must be an object." }
    return value as JSONObject
}

internal fun JSONObject.optionalObject(key: String): JSONObject? =
    if (!has(key) || isNull(key)) null else requireObject(key)

internal fun JSONArray.requireObjectAt(index: Int, parentKey: String): JSONObject {
    val value = opt(index)
    requireBackup(value is JSONObject) { "Element $index in $parentKey must be an object." }
    return value as JSONObject
}
