package ru.mirea.module6.task02.data

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.serialization.json.*
import ru.mirea.module6.nobel.data.*
import ru.mirea.module6.nobel.domain.*

class PublicNobelRepository : NobelRepository {
    private val client = HttpClient(OkHttp) {
        expectSuccess = true
        install(HttpTimeout) { requestTimeoutMillis = 20000 }
    }
    override suspend fun list(year: String, category: String): List<Winner> {
        val result = mutableListOf<Winner>()
        var offset = 0
        do {
            val root = Json.parseToJsonElement(client.get(
                "https://api.nobelprize.org/2.1/nobelPrizes") {
                parameter("limit", 25)
                parameter("offset", offset)
                if (year.isNotBlank()) parameter("nobelPrizeYear", year)
            }.bodyAsText()).jsonObject
            val prizes = root.arr("nobelPrizes")
            for (p in prizes) {
                val prize = p.jsonObject
                val name = prize.en("category")
                val code = categoryCode(name)
                val y = prize.str("awardYear")
                if (category.isNotBlank() && category != code) continue
                for (l in prize.arr("laureates")) {
                    val a = l.jsonObject
                    result += Winner(a.str("id"),
                        a.en("fullName").ifBlank { a.en("orgName").ifBlank { a.en("knownName") } },
                        a.en("motivation"), y, code, name, "$y-$code")
                }
            }
            offset += prizes.size
            if (prizes.size < 25 || offset >= 1000) break
        } while (result.size < 100 && category.isNotBlank())
        return result
    }
    override suspend fun detail(winner: Winner): Winner {
        val root = Json.parseToJsonElement(client.get(
            "https://api.nobelprize.org/2.1/laureate/${winner.id}").bodyAsText())
        val person = when (root) {
            is JsonArray -> root.firstOrNull()?.jsonObject
            is JsonObject -> root.arr("laureates").firstOrNull()?.jsonObject ?: root
            else -> null
        } ?: return winner
        val country = person.obj("birth").obj("place").en("country")
            .ifBlank { person.obj("founded").obj("place").en("country") }
        val portrait = person.str("portraitUrl").ifBlank { person.str("image") }
        return winner.copy(country = country, portrait = portrait)
    }
}
