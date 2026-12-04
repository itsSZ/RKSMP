package ru.mirea.module6.server.presentation

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.plugins.swagger.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import ru.mirea.module6.server.domain.*
import ru.mirea.module6.server.security.*

fun Application.nobelModule(repository: PrizeRepository, secret: String,
    databaseMode: Boolean) {
    val service = NobelService(repository)
    val tokens = JwtTokens(secret)
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(CallLogging)
    install(StatusPages) {
        exception<Throwable> { call, error ->
            if (error is CancellationException) throw error
            call.application.log.error("Ошибка запроса", error)
            call.respond(HttpStatusCode.InternalServerError, ApiError("Ошибка сервера"))
        }
    }
    install(Authentication) {
        jwt("jwt") {
            realm = "Nobel API"
            verifier(tokens.verifier)
            validate { if (!it.payload.subject.isNullOrBlank()) JWTPrincipal(it.payload) else null }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ApiError("Требуется авторизация"))
            }
        }
    }
    suspend fun ApplicationCall.login() {
        val body = try { receive<Credentials>() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            respond(HttpStatusCode.BadRequest, ApiError("Некорректный JSON"))
            return
        }
        val user = service.user(body.username)
        if (user == null || !PasswordHasher.matches(body.password, user.passwordHash)) {
            respond(HttpStatusCode.Unauthorized, ApiError("Неверный логин или пароль"))
        } else respond(TokenResponse(tokens.issue(user.username)))
    }
    suspend fun ApplicationCall.currentUser(): User? {
        val name = principal<JWTPrincipal>()?.payload?.subject.orEmpty()
        val user = service.user(name)
        if (user == null) respond(HttpStatusCode.Unauthorized, ApiError("Нет пользователя"))
        return user
    }
    suspend fun ApplicationCall.prizeList() {
        respond(service.list(request.queryParameters["year"],
            request.queryParameters["category"]))
    }
    routing {
        get("/") { call.respondText("Nobel Prize API") }
        post("/auth/login") { call.login() }
        if (databaseMode) {
            post("/login") { call.login() }
            get("/prizes") { call.prizeList() }
            swaggerUI(path = "swagger", swaggerFile = "openapi/documentation.yaml")
        }
        authenticate("jwt") {
            if (!databaseMode) get("/prizes") { call.prizeList() }
            get("/prizes/{year}/{category}") {
                val item = service.find(call.parameters["year"].orEmpty(),
                    call.parameters["category"].orEmpty())
                if (item == null) call.respond(HttpStatusCode.NotFound, ApiError("Премия не найдена"))
                else call.respond(item)
            }
            get("/prizes/{year}/{category}/laureates") {
                val items = service.laureates(call.parameters["year"].orEmpty(),
                    call.parameters["category"].orEmpty())
                if (items == null) call.respond(HttpStatusCode.NotFound, ApiError("Премия не найдена"))
                else call.respond(items)
            }
            if (databaseMode) {
                get("/users/me") {
                    val user = call.currentUser() ?: return@get
                    call.respond(UserProfile(user.id, user.username, user.role))
                }
                get("/users/me/prizes") {
                    val user = call.currentUser() ?: return@get
                    call.respond(service.favorites(user))
                }
                post("/users/me/prizes/{prizeId}") {
                    val user = call.currentUser() ?: return@post
                    val ok = service.favorite(user,
                        call.parameters["prizeId"].orEmpty(), true)
                    if (ok) call.respond(HttpStatusCode.NoContent)
                    else call.respond(HttpStatusCode.NotFound, ApiError("Премия не найдена"))
                }
                delete("/users/me/prizes/{prizeId}") {
                    val user = call.currentUser() ?: return@delete
                    service.favorite(user, call.parameters["prizeId"].orEmpty(), false)
                    call.respond(HttpStatusCode.NoContent)
                }
                post("/prizes/refresh") {
                    val user = call.currentUser() ?: return@post
                    if (user.role != "admin") call.respond(HttpStatusCode.Forbidden)
                    else call.respond(service.list(null, null, true))
                }
            }
        }
    }
}
