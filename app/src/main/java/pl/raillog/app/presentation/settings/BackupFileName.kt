package pl.raillog.app.presentation.settings

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val backupFileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

fun backupFileName(date: LocalDate): String =
    "raillog-kopia-${date.format(backupFileDateFormatter)}.json"
