package com.example.lostandfound.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val DATE_PATTERN = "yyyy-MM-dd"
private const val TIME_PATTERN = "HH:mm"

private fun utcDateFormat() = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}

private fun localDateFormat() = SimpleDateFormat(DATE_PATTERN, Locale.US)
private fun localTimeFormat() = SimpleDateFormat(TIME_PATTERN, Locale.US)

/** Today's date as "yyyy-MM-dd" in the device's local time zone, used as the Add Item default. */
fun todayDateString(): String = localDateFormat().format(Calendar.getInstance().time)

/**
 * Material3's DatePicker reports selections as UTC millis at midnight, so this must format
 * with a UTC calendar or the stored date can be off by one day near midnight.
 */
fun dateMillisToDateString(utcMillis: Long): String = utcDateFormat().format(utcMillis)

/** Converts a stored "yyyy-MM-dd" string into UTC millis to preselect the DatePicker. */
fun dateStringToPickerMillis(dateString: String): Long? =
    runCatching { utcDateFormat().parse(dateString)?.time }.getOrNull()

/** "yyyy-MM-dd" -> "Aug 7, 2026". Returns null if [dateString] is blank or unparseable. */
fun formatDateForDisplay(dateString: String): String? {
    if (dateString.isBlank()) return null
    val date = runCatching { localDateFormat().parse(dateString) }.getOrNull() ?: return null
    return SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
}

/** "HH:mm" -> "2:30 PM". Returns null if [timeString] is blank or unparseable. */
fun formatTimeForDisplay(timeString: String): String? {
    if (timeString.isBlank()) return null
    val time = runCatching { localTimeFormat().parse(timeString) }.getOrNull() ?: return null
    return SimpleDateFormat("h:mm a", Locale.US).format(time)
}

/** Combines date + optional time into e.g. "Aug 7, 2026 at 2:30 PM", or just the date. */
fun formatDateTimeForDisplay(dateString: String, timeString: String): String? {
    val datePart = formatDateForDisplay(dateString) ?: return null
    val timePart = formatTimeForDisplay(timeString) ?: return datePart
    return "$datePart at $timePart"
}
