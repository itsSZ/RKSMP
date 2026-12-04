import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis
import kotlin.random.Random

fun main() = runBlocking {
    suspend fun <T> load(ms: Long, name: String, data: () -> T): T? {
        return try {
            delay(ms)
            if (Random.nextInt(10) == 0) error("Случайный сбой")
            data()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Ошибка загрузки: $name")
            null
        }
    }
    val time = measureTimeMillis {
        val users = async { load(1800, "пользователи") {
            listOf("Alice", "Bob", "Ivan", "Olga")
        } }
        val sales = async { load(1200, "продажи") {
            mapOf("Coffee" to 42, "Tea" to 19)
        } }
        val weather = async { load(2500, "погода") {
            listOf("Москва: -18°C", "Нью-Йорк: -5°C", "Токио: 11°C")
        } }
        val u = users.await()
        val s = sales.await()
        val w = weather.await()
        println("Пользователи: ${u ?: "нет данных"}")
        println("Продажи: ${s ?: "нет данных"}")
        println("Погода: ${w ?: "нет данных"}")
    }
    println("Время: ${time / 1000.0} с")
}
