package ru.mirea.module4.task03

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


data class Repo(val name: String, val desc: String, val stars: Int, val lang: String)

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val scope = rememberCoroutineScope()
        var query by remember { mutableStateOf("") }
        var repos by remember { mutableStateOf(emptyList<Repo>()) }
        var loading by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf("") }
        var job by remember { mutableStateOf<Job?>(null) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Поиск GitHub", fontSize = 26.sp)
            OutlinedTextField(query, { value ->
                query = value
                job?.cancel()
                error = ""
                repos = emptyList()
                loading = value.isNotBlank()
                if (loading) job = scope.launch {
                    delay(500)
                    try {
                        repos = withContext(Dispatchers.IO) {
                            delay(300)
                            val json = assets.open("github_repos.json").bufferedReader().use { it.readText() }
                            val arr = JSONArray(json)
                            (0 until arr.length()).map { i ->
                                val obj = arr.getJSONObject(i)
                                Repo(obj.getString("full_name"), obj.optString("description"),
                                    obj.optInt("stargazers_count"), obj.optString("language"))
                            }.filter { it.name.contains(value, true) || it.desc.contains(value, true) }
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = "Ошибка чтения данных" }
                    loading = false
                }
            }, label = { Text("Название репозитория") }, modifier = Modifier.fillMaxWidth())
            if (loading) CircularProgressIndicator()
            if (error.isNotEmpty()) Text(error)
            if (!loading && query.isNotBlank() && repos.isEmpty() && error.isEmpty()) Text("Ничего не найдено")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(repos) { repo ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(repo.name, style = MaterialTheme.typography.titleMedium)
                            Text(repo.desc)
                            Text("${repo.lang} · ★ ${repo.stars}")
                        }
                    }
                }
            }
        }
    }
}
