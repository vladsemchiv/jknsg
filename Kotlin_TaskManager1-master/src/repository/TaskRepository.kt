package repository

import data.Priority
import data.Task
import util.Logger
import java.io.File
import java.time.LocalDateTime
import kotlin.math.max

class TaskRepository {
    private val tasks = mutableListOf<Task>()
    private var nextId = 1
    private val logger = Logger

    init {
        logger.info("TaskRepository initialized")
    }

    fun addTask(title: String, description: String, priority: Priority): Task {
        return try {
            val task = Task(
                id = nextId++,
                title = title.trim(),
                description = description.trim(),
                priority = priority,
                isDone = false,
                createdAt = LocalDateTime.now()
            )
            tasks.add(task)
            logger.info("Task added: ID=${task.id}, Title=${task.title}")
            task
        } catch (e: Exception) {
            logger.error("Error adding task: ${e.message}")
            throw e
        }
    }

    fun getAllTasks(): List<Task> = tasks.toList()

    fun getTaskById(id: Int): Task? {
        return tasks.find { it.id == id }
    }

    fun updateTask(id: Int, updates: TaskUpdates): Boolean {
        return try {
            val task = tasks.find { it.id == id } ?: return false

            updates.title?.let { task.title = it.trim() }
            updates.description?.let { task.description = it.trim() }
            updates.priority?.let { task.priority = it }
            updates.isDone?.let { task.isDone = it }

            logger.info("Task updated: ID=$id")
            true
        } catch (e: Exception) {
            logger.error("Error updating task $id: ${e.message}")
            false
        }
    }

    fun deleteTask(id: Int): Boolean {
        return try {
            val removed = tasks.removeIf { it.id == id }
            if (removed) {
                logger.info("Task deleted: ID=$id")
            }
            removed
        } catch (e: Exception) {
            logger.error("Error deleting task $id: ${e.message}")
            false
        }
    }

    fun searchTasks(
        titleQuery: String? = null,
        priorities: List<Priority>? = null,
        isDone: Boolean? = null
    ): List<Task> {
        return try {
            tasks.filter { task ->
                val titleMatch = titleQuery?.isNullOrBlank() != false ||
                        task.title.contains(titleQuery, ignoreCase = true) ||
                        task.description.contains(titleQuery, ignoreCase = true)
                val priorityMatch = priorities.isNullOrEmpty() || task.priority in priorities
                val statusMatch = isDone == null || task.isDone == isDone
                titleMatch && priorityMatch && statusMatch
            }
        } catch (e: Exception) {
            logger.error("Error searching tasks: ${e.message}")
            emptyList()
        }
    }

    fun sortTasks(
        sortBy: SortField = SortField.CREATED_AT,
        ascending: Boolean = true
    ): List<Task> {
        return try {
            when (sortBy) {
                SortField.CREATED_AT -> {
                    if (ascending) tasks.sortedBy { it.createdAt }
                    else tasks.sortedByDescending { it.createdAt }
                }
                SortField.PRIORITY -> {
                    if (ascending) tasks.sortedBy { it.priority.value }
                    else tasks.sortedByDescending { it.priority.value }
                }
                SortField.TITLE -> {
                    if (ascending) tasks.sortedBy { it.title.lowercase() }
                    else tasks.sortedByDescending { it.title.lowercase() }
                }
            }
        } catch (e: Exception) {
            logger.error("Error sorting tasks: ${e.message}")
            tasks.toList()
        }
    }

    fun markTasksAsDone(ids: List<Int>): Int {
        var count = 0
        ids.forEach { id ->
            if (updateTask(id, TaskUpdates(isDone = true))) {
                count++
            }
        }
        logger.info("Marked $count tasks as done")
        return count
    }

    fun saveToFile(filename: String): Boolean {
        return try {
            // Преобразуем каждую задачу в JSON-строку
            val jsonTasks = tasks.map { task ->
                """
                {
                  "id": ${task.id},
                  "title": "${escapeJson(task.title)}",
                  "description": "${escapeJson(task.description)}",
                  "priority": ${task.priority.value},
                  "isDone": ${task.isDone},
                  "createdAt": "${task.createdAt}"
                }
                """.trimIndent()
            }.joinToString(",\n")

            val content = "[\n$jsonTasks\n]"

            File(filename).writeText(content)
            logger.info("Tasks saved to $filename")
            true
        } catch (e: Exception) {
            logger.error("Error saving to file: ${e.message}")
            false
        }
    }

    fun loadFromFile(filename: String): Boolean {
        return try {
            val content = File(filename).readText()
            val taskMaps = parseJsonArray(content)
            tasks.clear()
            var maxId = 0

            taskMaps.forEach { map ->
                Task.fromMap(map)?.let { task ->
                    tasks.add(task)
                    maxId = max(maxId, task.id)
                }
            }

            nextId = maxId + 1
            logger.info("Loaded ${tasks.size} tasks from $filename")
            true
        } catch (e: Exception) {
            logger.error("Error loading from file: ${e.message}")
            false
        }
    }

    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    private fun parseJsonArray(content: String): List<Map<String, Any>> {
        val result = mutableListOf<Map<String, Any>>()
        val trimmed = content.trim()

        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw IllegalArgumentException("Invalid JSON array format")
        }

        val innerContent = trimmed.substring(1, trimmed.length - 1).trim()
        if (innerContent.isEmpty()) return result

        var depth = 0
        var start = 0

        for (i in innerContent.indices) {
            when (innerContent[i]) {
                '{' -> {
                    if (depth == 0) start = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0) {
                        val objStr = innerContent.substring(start, i + 1)
                        parseJsonObject(objStr)?.let { result.add(it) }
                    }
                }
            }
        }

        return result
    }
    private fun parseJsonObject(str: String): Map<String, Any>? {
        val map = mutableMapOf<String, Any>()
        val trimmed = str.trim().removeSurrounding("{", "}").trim()

        if (trimmed.isEmpty()) return map

        var currentKey: String? = null
        var currentValue = StringBuilder()
        var inString = false
        var inKey = true
        var escape = false

        for (char in trimmed) {
            when {
                char == '"' && !escape -> {
                    inString = !inString
                    if (!inString && inKey && currentKey == null) {
                        currentKey = currentValue.toString().trim()
                        currentValue.clear()
                        inKey = false
                    }
                }
                char == ':' && !inString -> {
                    inKey = false
                }
                char == ',' && !inString -> {
                    if (currentKey != null) {
                        parseValue(currentValue.toString().trim())?.let {
                            map[currentKey!!] = it
                        }
                        currentKey = null
                        currentValue.clear()
                    }
                }
                else -> {
                    if (!Character.isWhitespace(char) || inString) {
                        currentValue.append(char)
                    }
                }
            }
            escape = char == '\\' && !escape
        }

        if (currentKey != null && currentValue.isNotEmpty()) {
            parseValue(currentValue.toString().trim())?.let {
                map[currentKey!!] = it
            }
        }

        return map
    }

    private fun parseValue(str: String): Any? {
        return when {
            str.equals("true", ignoreCase = true) -> true
            str.equals("false", ignoreCase = true) -> false
            str.startsWith("\"") && str.endsWith("\"") -> str.removeSurrounding("\"")
            str.toIntOrNull() != null -> str.toInt()
            else -> str
        }
    }

    data class TaskUpdates(
        val title: String? = null,
        val description: String? = null,
        val priority: Priority? = null,
        val isDone: Boolean? = null
    )

    enum class SortField {
        CREATED_AT, PRIORITY, TITLE
    }
}