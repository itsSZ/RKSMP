package ru.mirea.module6.task04

import io.ktor.server.engine.*
import io.ktor.server.netty.*
import ru.mirea.module6.server.data.NobelSource
import ru.mirea.module6.server.presentation.nobelModule
import ru.mirea.module6.server.security.jwtSecret
import ru.mirea.module6.task04.data.MemoryRepository

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        nobelModule(MemoryRepository(NobelSource()), jwtSecret(), false)
    }.start(wait = true)
}
