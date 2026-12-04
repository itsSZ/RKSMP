package ru.mirea.module6.task03.domain

data class User(val id: Int, val name: String, val username: String,
    val email: String, val image: String)
interface UsersRepository {
    suspend fun token(): String?
    suspend fun login(username: String, password: String)
    suspend fun users(): List<User>
    suspend fun user(id: Int): User
    suspend fun logout()
}
class Login(private val repo: UsersRepository) {
    suspend operator fun invoke(username: String, password: String) =
        repo.login(username, password)
}
class GetUsers(private val repo: UsersRepository) {
    suspend operator fun invoke() = repo.users()
}
