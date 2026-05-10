package com.autocaretracker.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun Int.toMileageString(): String = NumberFormat.getIntegerInstance(Locale.US).format(this)

fun Double.toCurrencyString(): String = NumberFormat.getCurrencyInstance(Locale.US).format(this)

fun LocalDate.toDisplayDate(): String = format(dateFormatter)

fun String.asLabel(): String = replaceFirstChar {
    if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
}

