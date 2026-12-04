package ru.mirea.module6.nobel.domain

data class Winner(val id: String, val name: String, val motivation: String,
    val year: String, val category: String, val categoryName: String,
    val prizeId: String, val country: String = "", val portrait: String = "")
interface NobelRepository {
    suspend fun list(year: String, category: String): List<Winner>
    suspend fun detail(winner: Winner): Winner
}
interface AccountRepository {
    suspend fun login(username: String, password: String)
    suspend fun favorites(): Set<String>
    suspend fun favorite(id: String, add: Boolean)
    fun logout()
}
class GetWinners(private val repo: NobelRepository) {
    suspend operator fun invoke(year: String, category: String) =
        repo.list(year, category)
}
class GetWinner(private val repo: NobelRepository) {
    suspend operator fun invoke(winner: Winner) = repo.detail(winner)
}
val categories = linkedMapOf("" to "Все", "phy" to "Physics",
    "che" to "Chemistry", "lit" to "Literature", "pea" to "Peace",
    "med" to "Medicine", "eco" to "Economics")
