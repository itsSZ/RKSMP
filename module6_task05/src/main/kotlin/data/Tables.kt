package ru.mirea.module6.task05.data

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.timestamp

object Users : Table("users") {
    val id = integer("id").autoIncrement()
    val username = varchar("username", 100).uniqueIndex()
    val passwordHash = text("password_hash")
    val role = varchar("role", 32)
    override val primaryKey = PrimaryKey(id)
}
object Prizes : Table("prizes") {
    val id = varchar("id", 100)
    val year = varchar("award_year", 4)
    val category = varchar("category", 32)
    val categoryName = varchar("category_name", 100)
    val fullName = text("full_name")
    val motivation = text("motivation")
    val detailLink = text("detail_link")
    override val primaryKey = PrimaryKey(id)
}
object Laureates : Table("laureates") {
    val prizeId = reference("prize_id", Prizes.id)
    val id = varchar("id", 32)
    val fullName = text("full_name")
    val portion = varchar("portion", 20)
    val motivation = text("motivation")
    val country = text("country")
    val portrait = text("portrait_url")
    override val primaryKey = PrimaryKey(prizeId, id)
}
object UserPrizes : Table("user_prizes") {
    val userId = reference("user_id", Users.id)
    val prizeId = reference("prize_id", Prizes.id)
    val addedAt = timestamp("added_at")
    override val primaryKey = PrimaryKey(userId, prizeId)
}
object CacheInfo : Table("cache_info") {
    val id = integer("id")
    val updatedAt = long("updated_at")
    override val primaryKey = PrimaryKey(id)
}
