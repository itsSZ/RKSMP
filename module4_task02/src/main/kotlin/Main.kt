import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.*

suspend fun sha256(file: File): String = withContext(Dispatchers.IO) {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(65536)
        while (true) {
            ensureActive()
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
}

fun main(args: Array<String>) = runBlocking {
    val dir = File(args.getOrNull(0) ?: "samples")
    val seconds = args.getOrNull(1)?.toLongOrNull() ?: 10L
    if (!dir.isDirectory || seconds <= 0) {
        println("Укажите существующую папку и положительный таймаут")
        return@runBlocking
    }
    val groups = withTimeoutOrNull(seconds * 1000) {
        val files = withContext(Dispatchers.IO) {
            dir.walkTopDown().filter {
                ensureActive()
                it.isFile && it.extension.equals("json", true)
            }.toList()
        }
        files.map { file -> async { sha256(file) to file } }.awaitAll()
            .groupBy({ it.first }, { it.second })
            .values.filter { it.size > 1 }
    }
    when {
        groups == null -> println("Поиск прерван по таймауту")
        groups.isEmpty() -> println("Дубликаты не найдены")
        else -> groups.forEachIndexed { i, group ->
            println("Группа ${i + 1}:")
            group.forEach { println(it.path) }
        }
    }
}
