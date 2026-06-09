package util

import java.io.File
import java.io.FileWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object Logger {
    private const val LOG_FILE = "task_manager.log"
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun info(message: String) {
        log("INFO", message)
    }

    fun error(message: String) {
        log("ERROR", message)
    }

    private fun log(level: String, message: String) {
        val timestamp = LocalDateTime.now().format(formatter)
        val logEntry = "[$timestamp] $level: $message"

        println(logEntry)

        try {
            FileWriter(LOG_FILE, true).use { writer ->
                writer.appendLine(logEntry)
            }
        } catch (e: Exception) {
            println("[WARNING] Failed to write to log file: ${e.message}")
        }
    }
    fun clearLog() {
        try {
            File(LOG_FILE).writeText("")
        } catch (e: Exception) {
            println("[WARNING] Failed to clear log file: ${e.message}")
        }
    }
}