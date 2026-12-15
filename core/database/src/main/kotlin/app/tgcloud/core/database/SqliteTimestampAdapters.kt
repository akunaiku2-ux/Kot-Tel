package app.tgcloud.core.database

import android.content.ContentValues
import android.database.Cursor
import java.time.Instant

internal fun ContentValues.putInstant(secondsColumn: String, nanosColumn: String, instant: Instant) {
    put(secondsColumn, instant.epochSecond)
    put(nanosColumn, instant.nano)
}

internal fun Cursor.readRequiredInstant(secondsColumn: String, nanosColumn: String): Instant {
    return checkNotNull(readNullableInstant(secondsColumn, nanosColumn)) {
        "Required timestamp columns $secondsColumn and $nanosColumn are null."
    }
}

internal fun Cursor.readNullableInstant(secondsColumn: String, nanosColumn: String): Instant? {
    val secondsIndex = getColumnIndexOrThrow(secondsColumn)
    val nanosIndex = getColumnIndexOrThrow(nanosColumn)
    val secondsAreNull = isNull(secondsIndex)
    val nanosAreNull = isNull(nanosIndex)
    check(secondsAreNull == nanosAreNull) {
        "Timestamp columns $secondsColumn and $nanosColumn disagree on nullability."
    }
    if (secondsAreNull) return null
    return Instant.ofEpochSecond(getLong(secondsIndex), getLong(nanosIndex))
}
