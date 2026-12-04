package ru.mirea.module6.task05.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import ru.mirea.module6.server.data.NobelSource
import ru.mirea.module6.server.domain.*
import java.time.Instant

class PostgresRepository(private val db: Database,
    private val source: NobelSource) : PrizeRepository {
    private val mutex = Mutex()
    private suspend fun <T> query(block: Transaction.() -> T): T =
        newSuspendedTransaction(Dispatchers.IO, db) { block() }

    private fun readPrizes(): List<NobelPrize> {
        val laureates = Laureates.selectAll().groupBy { it[Laureates.prizeId] }
        return Prizes.selectAll().orderBy(Prizes.year to SortOrder.DESC).map { row ->
            val id = row[Prizes.id]
            NobelPrize(id, row[Prizes.year], row[Prizes.category],
                row[Prizes.categoryName], laureates[id].orEmpty().map {
                    Laureate(it[Laureates.id], it[Laureates.fullName],
                        it[Laureates.portion], it[Laureates.motivation],
                        it[Laureates.country], it[Laureates.portrait])
                }, row[Prizes.detailLink])
        }
    }
    private suspend fun sync(refresh: Boolean) = mutex.withLock {
        val last = query {
            CacheInfo.selectAll().where { CacheInfo.id eq 1 }.firstOrNull()
                ?.get(CacheInfo.updatedAt) ?: 0L
        }
        if (!refresh && System.currentTimeMillis() - last < 86400000L) return@withLock
        val items = try { source.all() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            if (!refresh && query { !Prizes.selectAll().empty() }) return@withLock
            throw e
        }
        query {
            for (p in items) {
                Prizes.upsert(Prizes.id) {
                    it[id] = p.id
                    it[year] = p.year
                    it[category] = p.category
                    it[categoryName] = p.categoryName
                    it[fullName] = p.laureates.joinToString { l -> l.name }
                    it[motivation] = p.laureates.joinToString("; ") { l -> l.motivation }
                    it[detailLink] = p.detailLink
                }
                for (l in p.laureates) {
                    Laureates.insertIgnore {
                        it[prizeId] = p.id
                        it[id] = l.id
                        it[fullName] = l.name
                        it[portion] = l.portion
                        it[motivation] = l.motivation
                        it[country] = l.country
                        it[portrait] = l.portrait
                    }
                    Laureates.update({
                        (Laureates.prizeId eq p.id) and (Laureates.id eq l.id)
                    }) {
                        it[fullName] = l.name
                        it[portion] = l.portion
                        it[motivation] = l.motivation
                    }
                }
            }
            CacheInfo.upsert(CacheInfo.id) {
                it[id] = 1
                it[updatedAt] = System.currentTimeMillis()
            }
        }
    }
    override suspend fun all(refresh: Boolean): List<NobelPrize> {
        sync(refresh)
        return query { readPrizes() }
    }
    override suspend fun find(year: String, category: String): NobelPrize? {
        val prize = all().firstOrNull { it.year == year && it.category == category }
            ?: return null
        val detail = source.enrich(prize)
        query {
            for (l in detail.laureates) {
                Laureates.update({
                    (Laureates.prizeId eq prize.id) and (Laureates.id eq l.id)
                }) {
                    it[country] = l.country
                    it[portrait] = l.portrait
                }
            }
        }
        return detail
    }
    override suspend fun user(username: String): User? = query {
        Users.selectAll().where { Users.username eq username }.firstOrNull()?.let {
            User(it[Users.id], it[Users.username], it[Users.passwordHash], it[Users.role])
        }
    }
    override suspend fun favorites(userId: Int): List<NobelPrize> {
        sync(false)
        return query {
            val ids = UserPrizes.selectAll().where { UserPrizes.userId eq userId }
                .map { it[UserPrizes.prizeId] }.toSet()
            readPrizes().filter { it.id in ids }
        }
    }
    override suspend fun addFavorite(userId: Int, prizeId: String): Boolean {
        sync(false)
        return query {
            if (Prizes.selectAll().where { Prizes.id eq prizeId }.empty()) false
            else {
                UserPrizes.insertIgnore {
                    it[UserPrizes.userId] = userId
                    it[UserPrizes.prizeId] = prizeId
                    it[addedAt] = Instant.now()
                }
                true
            }
        }
    }
    override suspend fun removeFavorite(userId: Int, prizeId: String) {
        query {
            UserPrizes.deleteWhere {
                (UserPrizes.userId eq userId) and (UserPrizes.prizeId eq prizeId)
            }
        }
    }
}
