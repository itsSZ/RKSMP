package ru.mirea.module6.task03.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import ru.mirea.module6.task03.domain.*

private val Context.session by preferencesDataStore("session")
data class LoginBody(val username: String, val password: String)
data class LoginResult(val accessToken: String? = null, val token: String? = null)
data class UserDto(val id: Int, val firstName: String, val lastName: String,
    val username: String, val email: String, val image: String) {
    fun toDomain() = User(id, "$firstName $lastName", username, email, image)
}
data class UsersDto(val users: List<UserDto>)
interface DummyApi {
    @POST("auth/login")
    suspend fun login(@Body data: LoginBody): LoginResult
    @GET("users")
    suspend fun users(@Header("Authorization") auth: String): UsersDto
    @GET("users/{id}")
    suspend fun user(@Path("id") id: Int,
        @Header("Authorization") auth: String): UserDto
}
class DummyRepository(context: Context) : UsersRepository {
    private val store = context.applicationContext.session
    private val key = stringPreferencesKey("token")
    private val api = Retrofit.Builder().baseUrl("https://dummyjson.com/")
        .addConverterFactory(GsonConverterFactory.create()).build()
        .create(DummyApi::class.java)
    override suspend fun token() = store.data.first()[key]
    override suspend fun login(username: String, password: String) {
        val response = api.login(LoginBody(username, password))
        val token = requireNotNull(response.accessToken ?: response.token)
        store.edit { it[key] = token }
    }
    private suspend fun auth() = "Bearer " + requireNotNull(token())
    override suspend fun users() = api.users(auth()).users.map { it.toDomain() }
    override suspend fun user(id: Int) = api.user(id, auth()).toDomain()
    override suspend fun logout() { store.edit { it.remove(key) } }
}
