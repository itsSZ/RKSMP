package ru.mirea.module6.task04.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.mirea.module6.server.data.NobelSource
import ru.mirea.module6.server.domain.*
import ru.mirea.module6.server.security.PasswordHasher

class MemoryRepository(private val source: NobelSource) : PrizeRepository {
    private val mutex = Mutex()
    private var prizes = emptyList<NobelPrize>()
    private val account = User(1, System.getenv("NOBEL_USER") ?: "student",
        PasswordHasher.encode(System.getenv("NOBEL_PASSWORD") ?: "student123"))
    override suspend fun all(refresh: Boolean): List<NobelPrize> = mutex.withLock {
        if (prizes.isEmpty() || refresh) prizes = source.all()
        prizes
    }
    override suspend fun find(year: String, category: String): NobelPrize? =
        all().firstOrNull { it.year == year && it.category == category }?.let {
            source.enrich(it)
        }
    override suspend fun user(username: String) = account.takeIf { it.username == username }
    override suspend fun favorites(userId: Int) = emptyList<NobelPrize>()
    override suspend fun addFavorite(userId: Int, prizeId: String) = false
    override suspend fun removeFavorite(userId: Int, prizeId: String) {}
}
