package ui

import data.Priority
import repository.TaskRepository
import util.Logger
import java.util.InputMismatchException
import java.util.Scanner


class MenuController {
    private val repository = TaskRepository()
    private val scanner = Scanner(System.`in`)
    private val logger = Logger

    fun start() {
        logger.info("Application started")

        println("\n" + "=".repeat(60))
        println("        ДОБРО ПОЖАЛОВАТЬ В TASK MANAGER")
        println("=".repeat(60))

        var running = true
        while (running) {
            try {
                showMenu()
                val choice = readIntChoice(0, 9)

                when (choice) {
                    1 -> createTask()
                    2 -> showAllTasks()
                    3 -> searchTasks()
                    4 -> editTask()
                    5 -> deleteTask()
                    6 -> sortTasks()
                    7 -> saveToFile()
                    8 -> loadFromFile()
                    0 -> {
                        println("\nСпасибо за использование Task Manager. До свидания!")
                        running = false
                    }
                }
            } catch (e: Exception) {
                logger.error("Menu error: ${e.message}")
                println("\nПроизошла ошибка. Попробуйте снова.")
                scanner.nextLine()
            }
        }
    }
    private fun showMenu() {
        println("\n" + "-".repeat(60))
        println("ГЛАВНОЕ МЕНЮ")
        println("-".repeat(60))
        println("  1 - Создать задачу")
        println("  2 - Показать все задачи")
        println("  3 - Найти задачу")
        println("  4 - Редактировать задачу")
        println("  5 - Удалить задачу")
        println("  6 - Сортировка")
        println("  7 - Сохранить в файл")
        println("  8 - Загрузить из файла")
        println("  0 - Выход")
        println("-".repeat(60))
        print("Выберите пункт меню: ")
    }

    private fun createTask() {
        println("\n" + "=".repeat(60))
        println("СОЗДАНИЕ НОВОЙ ЗАДАЧИ")
        println("=".repeat(60))

        print("Введите название задачи: ")
        val title = scanner.nextLine().trim()
        if (title.isEmpty()) {
            println("Название задачи не может быть пустым!")
            return
        }

        print("Введите описание: ")
        val description = scanner.nextLine().trim()

        println("\nПриоритет задачи:")
        Priority.entries.forEachIndexed { index, priority ->
            println("  ${index + 1} - ${priority.displayName} (${priority.value})")
        }

        val priorityChoice = readIntChoice(1, 5)
        val priority = Priority.entries[priorityChoice - 1]

        try {
            val task = repository.addTask(title, description, priority)
            println("\nзадача успешно создана!")
            println("   ID: ${task.id}")
            println("   Название: ${task.title}")
            println("   Приоритет: ${priority.displayName}")
        } catch (e: Exception) {
            println("Ошибка при создании задачи: ${e.message}")
        }
    }

    private fun showAllTasks() {
        println("\n" + "=".repeat(60))
        println("ВСЕ ЗАДАЧИ")
        println("=".repeat(60))

        val tasks = repository.getAllTasks()

        if (tasks.isEmpty()) {
            println("\nСписок задач пуст")
            return
        }

        printTasksTable(tasks)
    }

    private fun searchTasks() {
        println("\n" + "=".repeat(60))
        println("ПОИСК ЗАДАЧ")
        println("=".repeat(60))

        print("\nПоиск по названию/описанию (Enter - пропустить): ")
        val titleQuery = scanner.nextLine().trim().ifEmpty { null }

        var priorities: List<Priority>? = null
        println("\nФильтр по приоритету (0 - все, 1-5 - конкретный): ")
        println("  0 - Все приоритеты")
        Priority.entries.forEachIndexed { index, priority ->
            println("  ${index + 1} - ${priority.displayName}")
        }
        print("Выбор: ")
        val priorityChoice = readIntChoice(0, 5)

        if (priorityChoice > 0) {
            priorities = listOf(Priority.entries[priorityChoice - 1])
        }

        var isDone: Boolean? = null
        println("\nФильтр по статусу:")
        println("  0 - Все")
        println("  1 - Выполненные")
        println("  2 - Невыполненные")
        print("Выбор: ")
        val statusChoice = readIntChoice(0, 2)

        isDone = when (statusChoice) {
            1 -> true
            2 -> false
            else -> null
        }

        val results = repository.searchTasks(titleQuery, priorities, isDone)

        if (results.isEmpty()) {
            println("\nЗадачи не найдены")
        } else {
            println("\nНайдено задач: ${results.size}")
            printTasksTable(results)
        }
    }

    private fun editTask() {
        println("\n" + "=".repeat(60))
        println("РЕДАКТИРОВАНИЕ ЗАДАЧИ")
        println("=".repeat(60))

        print("Введите ID задачи для редактирования: ")
        val id = readInt()

        val task = repository.getTaskById(id)
        if (task == null) {
            println("Задача с ID $id не найдена!")
            return
        }

        println("\nТекущие данные:")
        printTasksTable(listOf(task))
        println("\nНовые значения (Enter - оставить без изменений)")

        print("Название (${task.title}): ")
        val title = scanner.nextLine().trim().ifEmpty { null }

        print("Описание (${task.description}): ")
        val description = scanner.nextLine().trim().ifEmpty { null }

        print("Приоритет (${task.priority.displayName}, 1-5 или Enter): ")
        val priorityInput = scanner.nextLine().trim()
        val priority = priorityInput.toIntOrNull()?.let { Priority.fromInt(it) }

        print("Статус (выполнено: y/n или Enter): ")
        val statusInput = scanner.nextLine().trim().lowercase()
        val isDone = when (statusInput) {
            "y", "yes", "да" -> true
            "n", "no", "нет" -> false
            else -> null
        }

        val updates = TaskRepository.TaskUpdates(
            title = title,
            description = description,
            priority = priority,
            isDone = isDone
        )

        if (repository.updateTask(id, updates)) {
            println("\nЗадача успешно обновлена!")
        } else {
            println("Ошибка при обновлении задачи")
        }
    }

    private fun deleteTask() {
        println("\n" + "=".repeat(60))
        println("УДАЛЕНИЕ ЗАДАЧИ")
        println("=".repeat(60))

        print("Введите ID задачи для удаления: ")
        val id = readInt()

        val task = repository.getTaskById(id)
        if (task == null) {
            println("Задача с ID $id не найдена!")
            return
        }

        println("\nЗадача для удаления:")
        printTasksTable(listOf(task))

        print("\nВы уверены, что хотите удалить задачу? (y/n): ")
        val confirm = scanner.nextLine().trim().lowercase()

        if (confirm == "y" || confirm == "yes" || confirm == "да") {
            if (repository.deleteTask(id)) {
                println("Задача успешно удалена!")
            } else {
                println("Ошибка при удалении задачи")
            }
        } else {
            println("Удаление отменено")
        }
    }

    private fun sortTasks() {
        println("\n" + "=".repeat(60))
        println("СОРТИРОВКА ЗАДАЧ")
        println("=".repeat(60))

        println("\nПоле для сортировки:")
        println("  1 - Дата создания")
        println("  2 - Приоритет")
        println("  3 - Название")
        print("Выбор: ")
        val fieldChoice = readIntChoice(1, 3)

        println("\nПорядок сортировки:")
        println("  1 - По возрастанию")
        println("  2 - По убыванию")
        print("Выбор: ")
        val orderChoice = readIntChoice(1, 2)

        val sortField = when (fieldChoice) {
            1 -> TaskRepository.SortField.CREATED_AT
            2 -> TaskRepository.SortField.PRIORITY
            else -> TaskRepository.SortField.TITLE
        }

        val ascending = orderChoice == 1
        val sortedTasks = repository.sortTasks(sortField, ascending)

        if (sortedTasks.isEmpty()) {
            println("\nСписок задач пуст")
        } else {
            println("\nОтсортированные задачи:")
            printTasksTable(sortedTasks)
        }
    }

    private fun saveToFile() {
        println("\n" + "=".repeat(60))
        println("СОХРАНЕНИЕ В ФАЙЛ")
        println("=".repeat(60))

        print("Введите имя файла (по умолчанию tasks.json): ")
        val filename = scanner.nextLine().trim().ifEmpty { "tasks.json" }

        if (repository.saveToFile(filename)) {
            println("\nДанные успешно сохранены в файл: $filename")
        } else {
            println("Ошибка при сохранении файла")
        }
    }

    private fun loadFromFile() {
        println("\n" + "=".repeat(60))
        println("ЗАГРУЗКА ИЗ ФАЙЛА")
        println("=".repeat(60))

        print("Введите имя файла (по умолчанию tasks.json): ")
        val filename = scanner.nextLine().trim().ifEmpty { "tasks.json" }

        if (repository.loadFromFile(filename)) {
            println("\nДанные успешно загружены из файла: $filename")
            println("Загружено задач: ${repository.getAllTasks().size}")
        } else {
            println("Ошибка при загрузке файла. Убедитесь, что файл существует.")
        }
    }

    private fun printTasksTable(tasks: List<data.Task>) {
        println()

        val idWidth = 4
        val titleWidth = 25
        val priorityWidth = 15
        val doneWidth = 6
        val dateWidth = 19

        val separator = "+".repeat(idWidth + 2) +
                "+".repeat(titleWidth + 2) +
                "+".repeat(priorityWidth + 2) +
                "+".repeat(doneWidth + 2) +
                "+".repeat(dateWidth + 2) + "+"

        println(separator)
        println("| ID | Title".padEnd(titleWidth + 4) +
                "| Priority".padEnd(priorityWidth + 2) +
                "| Done | CreatedAt".padEnd(dateWidth + 2) + "|")
        println(separator)

        tasks.forEach { task ->
            val id = task.id.toString().padEnd(idWidth)
            val title = task.title.take(titleWidth).padEnd(titleWidth)
            val priority = task.priority.displayName.padEnd(priorityWidth)
            val done = if (task.isDone) "Yes" else "No"
            val date = task.createdAt.toString().take(dateWidth).padEnd(dateWidth)

            println("| $id | $title | $priority | ${done.padEnd(4)} | $date |")
        }

        println(separator)
        println("Всего задач: ${tasks.size}")
    }

    private fun readInt(): Int {
        return try {
            scanner.nextInt()
        } catch (e: InputMismatchException) {
            scanner.nextLine()
            throw IllegalArgumentException("Введите корректное число")
        }
    }

    private fun readIntChoice(min: Int, max: Int): Int {
        while (true) {
            try {
                val choice = readInt()
                scanner.nextLine()
                if (choice in min..max) {
                    return choice
                } else {
                    print("Введите число от $min до $max: ")
                }
            } catch (e: Exception) {
                scanner.nextLine()
                print("Некорректный ввод. Попробуйте снова: ")
            }
        }
    }
}