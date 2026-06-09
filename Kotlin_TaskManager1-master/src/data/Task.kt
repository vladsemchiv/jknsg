package data

import java.time.LocalDateTime

enum class Priority(val value: Int, val displayName: String) {
    LOW(1, "Низкий"),
    MEDIUM(2, "Средний"),
    HIGH(3, "Высокий"),
    VERY_HIGH(4, "Очень высокий"),
    CRITICAL(5, "Критический");

    companion object {
        fun fromInt(value: Int): Priority? = entries.find { it.value == value }
    }
}

data class Task(
    val id: Int,
    var title: String,
    var description: String,
    var priority: Priority,
    var isDone: Boolean,
    val createdAt: LocalDateTime
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "description" to description,
        "priority" to priority.value,
        "isDone" to isDone,
        "createdAt" to createdAt.toString()
    )

    companion object {
        fun fromMap(map: Map<String, Any>): Task? {
            return try {
                Task(
                    id = (map["id"] as? Number)?.toInt() ?: return null,
                    title = map["title"] as? String ?: return null,
                    description = map["description"] as? String ?: "",
                    priority = Priority.fromInt((map["priority"] as? Number)?.toInt() ?: 2)
                        ?: Priority.MEDIUM,
                    isDone = map["isDone"] as? Boolean ?: false,
                    createdAt = if (map["createdAt"] is LocalDateTime) {
                        map["createdAt"] as LocalDateTime
                    } else {
                        LocalDateTime.parse(map["createdAt"] as? String ?: LocalDateTime.now().toString())
                    }
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}