package ru.mirea.module6.task05

import io.ktor.server.engine.*
import io.ktor.server.netty.*
import ru.mirea.module6.server.data.NobelSource
import ru.mirea.module6.server.presentation.nobelModule
import ru.mirea.module6.server.security.jwtSecret
import ru.mirea.module6.task05.data.DatabaseFactory
import ru.mirea.module6.task05.data.PostgresRepository

fun main() {
    val db = DatabaseFactory.init()
    val repo = PostgresRepository(db, NobelSource())
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8081
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        nobelModule(repo, jwtSecret(), true)
    }.start(wait = true)
}
