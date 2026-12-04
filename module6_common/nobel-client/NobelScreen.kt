package ru.mirea.module6.nobel.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.mirea.module6.nobel.domain.*

class NobelViewModel(private val repo: NobelRepository,
    private val account: AccountRepository? = null) : ViewModel() {
    private val getWinners = GetWinners(repo)
    private val getWinner = GetWinner(repo)
    var year by mutableStateOf("")
    var category by mutableStateOf("")
    var items by mutableStateOf<List<Winner>>(emptyList())
        private set
    var selected by mutableStateOf<Winner?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var signedIn by mutableStateOf(account == null)
        private set
    var favorites by mutableStateOf<Set<String>>(emptySet())
        private set
    var onlyFavorites by mutableStateOf(false)
    private var job: Job? = null
    init { if (account == null) load() }
    private fun run(action: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            error = ""
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Ошибка запроса" }
            finally { loading = false }
        }
    }
    fun load() = run {
        selected = null
        require(year.isBlank() || year.toIntOrNull() in 1901..java.util.Calendar.getInstance()
            .get(java.util.Calendar.YEAR)) { "Введите корректный год" }
        items = getWinners(year.trim(), category)
        account?.let { favorites = it.favorites() }
    }
    fun open(item: Winner) {
        selected = item
        run { selected = getWinner(item) }
    }
    fun back() {
        job?.cancel()
        selected = null
        error = ""
        loading = false
    }
    fun login(username: String, password: String) = run {
        account?.login(username, password)
        signedIn = true
        items = getWinners(year, category)
        favorites = account?.favorites().orEmpty()
    }
    fun logout() {
        job?.cancel()
        account?.logout()
        signedIn = false
        selected = null
        items = emptyList()
        favorites = emptySet()
        onlyFavorites = false
        error = ""
        loading = false
    }
    fun toggle(item: Winner) = run {
        val add = item.prizeId !in favorites
        account?.favorite(item.prizeId, add)
        favorites = account?.favorites().orEmpty()
    }
}
@Composable
fun NobelScreen(vm: NobelViewModel, hasAccount: Boolean = false) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val selected = vm.selected
    BackHandler(selected != null) { vm.back() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!vm.signedIn) {
            Text("Вход", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(username, { username = it }, label = { Text("Логин") })
            OutlinedTextField(password, { password = it }, label = { Text("Пароль") },
                visualTransformation = PasswordVisualTransformation())
            Button(onClick = { vm.login(username, password) }, enabled = !vm.loading) {
                Text("Войти")
            }
            if (vm.loading) CircularProgressIndicator()
            Text(vm.error)
        } else if (selected != null) {
            TextButton(onClick = vm::back) { Text("Назад") }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (vm.loading) CircularProgressIndicator()
                if (selected.portrait.startsWith("https://"))
                    AsyncImage(selected.portrait, selected.name, Modifier.height(200.dp))
                Text(selected.name, style = MaterialTheme.typography.headlineSmall)
                Text("${selected.year} — ${selected.categoryName}")
                Text("Страна: " + selected.country.ifBlank { "Нет данных" })
                Text(selected.motivation)
                if (hasAccount) Button(onClick = { vm.toggle(selected) },
                    enabled = !vm.loading) {
                    Text(if (selected.prizeId in vm.favorites) "Удалить из избранного"
                        else "В избранное")
                }
                if (vm.error.isNotEmpty()) {
                    Text(vm.error)
                    Button(onClick = { vm.open(selected) }) { Text("Повторить") }
                }
            }
        } else {
            Text("Нобелевские лауреаты", style = MaterialTheme.typography.headlineSmall)
            if (hasAccount) {
                Row {
                    TextButton(onClick = vm::logout) { Text("Выйти") }
                    TextButton(onClick = { vm.onlyFavorites = !vm.onlyFavorites }) {
                        Text(if (vm.onlyFavorites) "Все" else "Избранное")
                    }
                }
            }
            OutlinedTextField(vm.year, { vm.year = it }, label = { Text("Год") },
                singleLine = true)
            Box {
                OutlinedButton(onClick = { menu = true }) {
                    Text(categories[vm.category].orEmpty())
                }
                DropdownMenu(menu, { menu = false }) {
                    categories.forEach { (key, name) ->
                        DropdownMenuItem(text = { Text(name) },
                            onClick = { vm.category = key; menu = false })
                    }
                }
            }
            Button(onClick = vm::load, enabled = !vm.loading) { Text("Найти") }
            when {
                vm.loading -> CircularProgressIndicator()
                vm.error.isNotEmpty() -> {
                    Text(vm.error)
                    Button(onClick = vm::load) { Text("Повторить") }
                }
                else -> {
                    val list = vm.items.filter {
                        !vm.onlyFavorites || it.prizeId in vm.favorites
                    }
                    if (list.isEmpty()) Text("Ничего не найдено")
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list, key = { it.prizeId + "/" + it.id }) { item ->
                            Card(Modifier.fillMaxWidth().clickable { vm.open(item) }) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${item.year} — ${item.categoryName}")
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    Text(item.motivation.take(100))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
