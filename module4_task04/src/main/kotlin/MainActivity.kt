package ru.mirea.module4.task04

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import org.json.JSONArray
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import kotlin.random.Random


data class Post(val id: Int, val title: String, val body: String, val avatar: String)
data class CardState(val post: Post, val color: Color? = null, val comments: List<String>? = null,
                     val status: String = "Loading")

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val scope = rememberCoroutineScope()
        val cards = remember { mutableStateListOf<CardState>() }
        var job by remember { mutableStateOf<Job?>(null) }
        var error by remember { mutableStateOf("") }
        fun load() {
            job?.cancel()
            cards.clear()
            error = ""
            job = scope.launch {
                try {
                    val (posts, comments) = withContext(Dispatchers.IO) {
                        fun json(name: String) = JSONArray(assets.open(name).bufferedReader().use { it.readText() })
                        val p = json("social_posts.json")
                        val c = json("comments.json")
                        (0 until p.length()).map { i -> p.getJSONObject(i).let {
                            Post(it.getInt("id"), it.getString("title"), it.getString("body"), it.optString("avatarUrl"))
                        } } to (0 until c.length()).map { c.getJSONObject(it) }
                    }
                    cards.addAll(posts.map { CardState(it) })
                    supervisorScope {
                        posts.forEachIndexed { i, post -> launch {
                            supervisorScope {
                                val avatar = async {
                                    try {
                                        delay(Random.nextLong(300, 1800))
                                        if (Random.nextInt(12) == 0) error("avatar")
                                        Color(0xff000000 or (post.avatar.hashCode().toLong() and 0xffffff))
                                    } catch (e: CancellationException) { throw e }
                                    catch (e: Exception) { null }
                                }
                                val replies = async {
                                    try {
                                        delay(Random.nextLong(400, 2200))
                                        if (Random.nextInt(12) == 0) error("comments")
                                        comments.filter { it.getInt("postId") == post.id }
                                            .map { "${it.getString("name")}: ${it.getString("body")}" }
                                    } catch (e: CancellationException) { throw e }
                                    catch (e: Exception) { null }
                                }
                                val a = avatar.await()
                                val c = replies.await()
                                cards[i] = CardState(post, a, c, if (a == null || c == null) "Error" else "Ready")
                            }
                        } }
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { error = "Не удалось загрузить ленту" }
            }
        }
        LaunchedEffect(Unit) { load() }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Лента", fontSize = 26.sp)
            Button(onClick = { load() }) { Text("Обновить") }
            if (error.isNotEmpty()) Text(error)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cards, key = { it.post.id }) { card ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(40.dp).background(card.color ?: Color.Gray, CircleShape))
                                Spacer(Modifier.width(10.dp))
                                Text(card.post.title)
                            }
                            Text(card.post.body)
                            Text(card.status)
                            if (card.status == "Loading") LinearProgressIndicator()
                            else {
                                if (card.color == null) Text("Аватар недоступен")
                                card.comments?.forEach { Text(it) } ?: Text("Комментарии недоступны")
                            }
                        }
                    }
                }
            }
        }
    }
}
