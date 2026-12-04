package ru.mirea.module6.server.data

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import ru.mirea.module6.server.domain.*

class NobelSource {
    private val http = HttpClient(CIO) {
        expectSuccess = true
        install(HttpTimeout) { requestTimeoutMillis = 30000 }
    }
    private fun JsonObject.obj(key: String) =
        this[key] as? JsonObject ?: JsonObject(emptyMap())
    private fun JsonObject.arr(key: String) =
        this[key] as? JsonArray ?: JsonArray(emptyList())
    private fun JsonObject.str(key: String) =
        (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun JsonObject.en(key: String) = obj(key).str("en").ifBlank { str(key) }
    suspend fun all(): List<NobelPrize> {
        val result = mutableListOf<NobelPrize>()
        var offset = 0
        while (true) {
            val root = Json.parseToJsonElement(http.get(
                "https://api.nobelprize.org/2.1/nobelPrizes") {
                parameter("limit", 100)
                parameter("offset", offset)
            }.bodyAsText()).jsonObject
            val rows = root.arr("nobelPrizes")
            if (rows.isEmpty()) break
            for (p in rows) {
                val prize = p.jsonObject
                val year = prize.str("awardYear")
                val name = prize.en("category")
                val category = normalizeCategory(name)
                val winners = prize.arr("laureates").map {
                    val l = it.jsonObject
                    Laureate(l.str("id"), l.en("fullName").ifBlank {
                        l.en("orgName").ifBlank { l.en("knownName") }
                    }, l.str("portion"), l.en("motivation"))
                }
                val id = "$year-$category"
                result += NobelPrize(id, year, category, name, winners,
                    "https://api.nobelprize.org/2.1/nobelPrize/$category/$year")
            }
            offset += rows.size
            val count = root.obj("meta").str("count").toIntOrNull()
            if (rows.size < 100 || (count != null && offset >= count)) break
            check(offset < 3000) { "Слишком много страниц API" }
        }
        check(result.isNotEmpty()) { "API не вернул данные" }
        return result.distinctBy { it.id }
    }
    suspend fun enrich(prize: NobelPrize): NobelPrize {
        val winners = prize.laureates.map { l ->
            try {
                val root = Json.parseToJsonElement(http.get(
                    "https://api.nobelprize.org/2.1/laureate/${l.id}").bodyAsText())
                val person = when (root) {
                    is JsonArray -> root.firstOrNull()?.jsonObject
                    is JsonObject -> root.arr("laureates").firstOrNull()?.jsonObject ?: root
                    else -> null
                } ?: return@map l
                val country = person.obj("birth").obj("place").en("country")
                    .ifBlank { person.obj("founded").obj("place").en("country") }
                l.copy(country = country, portrait = person.str("portraitUrl")
                    .ifBlank { person.str("image") })
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { l }
        }
        return prize.copy(laureates = winners)
    }
}
