package ru.mirea.module6.nobel.data

import kotlinx.serialization.json.*

fun JsonObject.obj(key: String) = this[key] as? JsonObject ?: JsonObject(emptyMap())
fun JsonObject.arr(key: String) = this[key] as? JsonArray ?: JsonArray(emptyList())
fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
fun JsonObject.en(key: String) = obj(key).str("en").ifBlank { str(key) }
fun categoryCode(name: String): String = when {
    name.contains("Physics", true) -> "phy"
    name.contains("Chemistry", true) -> "che"
    name.contains("Literature", true) -> "lit"
    name.contains("Peace", true) -> "pea"
    name.contains("Medicine", true) -> "med"
    name.contains("Economic", true) -> "eco"
    else -> name.lowercase()
}
