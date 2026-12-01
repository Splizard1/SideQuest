package com.example.sidequest.community

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun submissionDate(value: Long): String = SimpleDateFormat("EEE, d MMM yyyy 'at' HH:mm", Locale.UK).apply {
    timeZone = TimeZone.getTimeZone("Europe/London")
}.format(Date(value))
