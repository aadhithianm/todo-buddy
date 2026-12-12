package io.github.aadhithianm.taskbuddy.data.backup

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

internal inline fun <reified T : Enum<T>> JSONObject.requireEnum(key: String): T {
    val raw = requireString(key)
    return runCatching { enumValueOf<T>(raw) }.getOrElse {
        throw BackupValidationException("Invalid enum value '$raw' for $key.")
    }
}

internal inline fun <reified T : Enum<T>> JSONObject.optionalEnum(key: String): T? {
    val raw = optionalString(key) ?: return null
    return runCatching { enumValueOf<T>(raw) }.getOrElse {
        throw BackupValidationException("Invalid enum value '$raw' for $key.")
    }
}

internal fun JSONObject.requireInstant(key: String): Instant {
    val raw = requireString(key)
    return runCatching { Instant.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid timestamp '$raw' for $key.", it)
    }
}

internal fun JSONObject.optionalInstant(key: String): Instant? {
    val raw = optionalString(key) ?: return null
    return runCatching { Instant.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid timestamp '$raw' for $key.", it)
    }
}

internal fun JSONObject.requireLocalDate(key: String): LocalDate {
    val raw = requireString(key)
    return runCatching { LocalDate.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid date '$raw' for $key.", it)
    }
}

internal fun JSONObject.optionalLocalDate(key: String): LocalDate? {
    val raw = optionalString(key) ?: return null
    return runCatching { LocalDate.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid date '$raw' for $key.", it)
    }
}

internal fun JSONObject.requireLocalTime(key: String): LocalTime {
    val raw = requireString(key)
    return runCatching { LocalTime.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid time '$raw' for $key.", it)
    }
}

internal fun JSONObject.optionalLocalTime(key: String): LocalTime? {
    val raw = optionalString(key) ?: return null
    return runCatching { LocalTime.parse(raw) }.getOrElse {
        throw BackupValidationException("Invalid time '$raw' for $key.", it)
    }
}
