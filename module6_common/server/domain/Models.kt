package ru.mirea.module6.server.domain

import kotlinx.serialization.Serializable

@Serializable
data class Laureate(val id: String, val name: String, val portion: String = "",
    val motivation: String = "", val country: String = "", val portrait: String = "")

@Serializable
data class NobelPrize(val id: String, val year: String, val category: String,
    val categoryName: String, val laureates: List<Laureate>,
    val detailLink: String = "")

data class User(val id: Int, val username: String,
    val passwordHash: String, val role: String = "user")

@Serializable
data class UserProfile(val id: Int, val username: String, val role: String)

@Serializable
data class Credentials(val username: String, val password: String)

@Serializable
data class TokenResponse(val token: String, val expiresIn: Int = 1800)

@Serializable
data class ApiError(val error: String)

interface PrizeRepository {
    suspend fun all(refresh: Boolean = false): List<NobelPrize>
    suspend fun find(year: String, category: String): NobelPrize?
    suspend fun user(username: String): User?
    suspend fun favorites(userId: Int): List<NobelPrize>
    suspend fun addFavorite(userId: Int, prizeId: String): Boolean
    suspend fun removeFavorite(userId: Int, prizeId: String)
}

class NobelService(private val repo: PrizeRepository) {
    suspend fun list(year: String?, category: String?, refresh: Boolean = false) =
        repo.all(refresh).filter {
            (year.isNullOrBlank() || it.year == year) &&
                (category.isNullOrBlank() || it.category == normalizeCategory(category))
        }
    suspend fun find(year: String, category: String) =
        repo.find(year, normalizeCategory(category))
    suspend fun laureates(year: String, category: String) =
        find(year, category)?.laureates
    suspend fun user(username: String) = repo.user(username)
    suspend fun favorites(user: User) = repo.favorites(user.id)
    suspend fun favorite(user: User, id: String, add: Boolean): Boolean {
        if (add) return repo.addFavorite(user.id, id)
        repo.removeFavorite(user.id, id)
        return true
    }
}
fun normalizeCategory(value: String) = when (value.lowercase()) {
    "physics", "phy" -> "phy"
    "chemistry", "chem", "che" -> "che"
    "medicine", "physiology or medicine", "med" -> "med"
    "literature", "lit" -> "lit"
    "peace", "pea" -> "pea"
    "economics", "economic sciences", "eco" -> "eco"
    else -> value.lowercase()
}
