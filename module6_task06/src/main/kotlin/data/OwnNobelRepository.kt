package ru.mirea.module6.task06.data

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*
import ru.mirea.module6.nobel.data.*
import ru.mirea.module6.nobel.domain.*

class OwnNobelRepository(private val base: String) : NobelRepository, AccountRepository {
    private val client = HttpClient(OkHttp) {
        expectSuccess = true
        install(HttpTimeout) { requestTimeoutMillis = 60000 }
    }
    private var token = ""
    override suspend fun login(username: String, password: String) {
        val response = client.post("$base/login") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("username", username); put("password", password)
            }.toString())
        }.bodyAsText()
        token = Json.parseToJsonElement(response).jsonObject.str("token")
        require(token.isNotBlank()) { "Нет токена" }
    }
    private fun parsePrize(p: JsonObject): List<Winner> {
        val year = p.str("year")
        val category = p.str("category")
        return p.arr("laureates").map {
            val a = it.jsonObject
            Winner(a.str("id"), a.str("name"), a.str("motivation"), year,
                category, p.str("categoryName"), p.str("id"),
                a.str("country"), a.str("portrait"))
        }
    }
    override suspend fun list(year: String, category: String): List<Winner> {
        val response = client.get("$base/prizes") {
            if (year.isNotBlank()) parameter("year", year)
            if (category.isNotBlank()) parameter("category", category)
        }.bodyAsText()
        return Json.parseToJsonElement(response).jsonArray.flatMap {
            parsePrize(it.jsonObject)
        }
    }
    override suspend fun detail(winner: Winner): Winner {
        val response = client.get("$base/prizes/${winner.year}/${winner.category}") {
            bearerAuth(token)
        }.bodyAsText()
        return parsePrize(Json.parseToJsonElement(response).jsonObject)
            .firstOrNull { it.id == winner.id } ?: winner
    }
    override suspend fun favorites(): Set<String> =
        Json.parseToJsonElement(client.get("$base/users/me/prizes") {
            bearerAuth(token)
        }.bodyAsText()).jsonArray.map { it.jsonObject.str("id") }.toSet()
    override suspend fun favorite(id: String, add: Boolean) {
        val url = "$base/users/me/prizes/$id"
        if (add) client.post(url) { bearerAuth(token) }
        else client.delete(url) { bearerAuth(token) }
    }
    override fun logout() { token = "" }
}
