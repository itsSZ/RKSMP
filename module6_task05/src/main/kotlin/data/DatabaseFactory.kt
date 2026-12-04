package ru.mirea.module6.task05.data

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import ru.mirea.module6.server.security.PasswordHasher

object DatabaseFactory {
    fun init(): Database {
        val url = requireNotNull(System.getenv("DB_JDBC_URL")) {
            "Укажите DB_JDBC_URL"
        }
        val username = requireNotNull(System.getenv("DB_USER"))
        val password = requireNotNull(System.getenv("DB_PASSWORD"))
        val source = HikariDataSource(HikariConfig().apply {
            jdbcUrl = url
            driverClassName = "org.postgresql.Driver"
            this.username = username
            this.password = password
            maximumPoolSize = 5
            minimumIdle = 1
        })
        val db = Database.connect(source)
        transaction(db) {
            SchemaUtils.create(Users, Prizes, Laureates, UserPrizes, CacheInfo)
            val login = System.getenv("NOBEL_USER") ?: "student"
            if (Users.selectAll().where { Users.username eq login }.empty()) {
                val pass = requireNotNull(System.getenv("NOBEL_PASSWORD")) {
                    "Укажите NOBEL_PASSWORD при первом запуске"
                }
                Users.insert {
                    it[Users.username] = login
                    it[passwordHash] = PasswordHasher.encode(pass)
                    it[role] = "admin"
                }
            }
        }
        return db
    }
}
