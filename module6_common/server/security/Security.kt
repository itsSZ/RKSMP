package ru.mirea.module6.server.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Date
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private val random = SecureRandom()
    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
    fun encode(password: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        val encoder = Base64.getEncoder()
        return encoder.encodeToString(salt) + ":" +
            encoder.encodeToString(hash(password, salt))
    }
    fun matches(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val decoder = Base64.getDecoder()
            MessageDigest.isEqual(hash(password, decoder.decode(parts[0])),
                decoder.decode(parts[1]))
        } catch (e: IllegalArgumentException) { false }
    }
}
class JwtTokens(secret: String) {
    init { require(secret.length >= 32) }
    private val algorithm = Algorithm.HMAC256(secret)
    val verifier = JWT.require(algorithm).withIssuer("nobel-api")
        .withAudience("nobel-client").build()
    fun issue(username: String): String = JWT.create()
        .withIssuer("nobel-api").withAudience("nobel-client")
        .withSubject(username).withIssuedAt(Date())
        .withExpiresAt(Date(System.currentTimeMillis() + 30 * 60 * 1000L))
        .sign(algorithm)
}
fun jwtSecret(): String = System.getenv("JWT_SECRET") ?: Base64.getEncoder()
    .encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
