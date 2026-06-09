import ui.MenuController
import util.Logger


fun main() {
    try {
        Logger.clearLog()
        val controller = MenuController()
        controller.start()

    } catch (e: Exception) {
        Logger.error("Fatal error in main: ${e.message}")
        println("\nПроизошла критическая ошибка.")
        println("Проверьте файл task_manager.log")
        e.printStackTrace()
    }
}