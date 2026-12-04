package ru.mirea.module6.task03

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException
import ru.mirea.module4.common.PracticeActivity
import ru.mirea.module6.task03.data.DummyRepository
import ru.mirea.module6.task03.domain.*

class UsersViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DummyRepository(app)
    private val login = Login(repo)
    private val getUsers = GetUsers(repo)
    var signedIn by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var users by mutableStateOf<List<User>>(emptyList())
        private set
    var selected by mutableStateOf<User?>(null)
        private set
    private var job: Job? = null
    init { run { signedIn = repo.token() != null; if (signedIn) users = getUsers() } }
    private fun run(action: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            error = ""
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) {
                if (e.code() == 401) {
                    repo.logout()
                    signedIn = false
                    selected = null
                    users = emptyList()
                }
                error = if (e.code() in listOf(400, 401)) "Неверные данные или токен истёк"
                    else "Ошибка сервера: ${e.code()}"
            } catch (e: Exception) { error = "Нет соединения или ошибка данных" }
            finally { loading = false }
        }
    }
    fun enter(username: String, password: String) = run {
        login(username, password)
        signedIn = true
        users = getUsers()
    }
    fun load() = run { users = getUsers() }
    fun open(item: User) { selected = item; run { selected = repo.user(item.id) } }
    fun back() { job?.cancel(); loading = false; error = ""; selected = null }
    fun logout() = run {
        repo.logout()
        signedIn = false
        selected = null
        users = emptyList()
    }
}
class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: UsersViewModel = viewModel()
        var username by rememberSaveable { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        val selected = vm.selected
        BackHandler(selected != null) { vm.back() }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!vm.signedIn) {
                Text("Авторизация", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(username, { username = it }, label = { Text("Username") })
                OutlinedTextField(password, { password = it }, label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation())
                Button(onClick = { vm.enter(username, password) },
                    enabled = !vm.loading && username.isNotBlank() && password.isNotBlank()) {
                    Text(if (vm.error.isEmpty()) "Войти" else "Повторить")
                }
            } else if (selected != null) {
                TextButton(onClick = vm::back) { Text("Назад") }
                AsyncImage(selected.image, selected.name, Modifier.size(200.dp))
                Text(selected.name, style = MaterialTheme.typography.headlineSmall)
                Text(selected.username)
                Text(selected.email)
                Button(onClick = vm::logout) { Text("Выйти") }
                if (vm.error.isNotEmpty())
                    Button(onClick = { vm.open(selected) }) { Text("Повторить") }
            } else {
                Row {
                    Text("Пользователи", Modifier.weight(1f))
                    TextButton(onClick = vm::logout) { Text("Выйти") }
                }
                if (vm.error.isNotEmpty()) Button(onClick = vm::load) { Text("Повторить") }
                LazyColumn(Modifier.weight(1f)) {
                    items(vm.users, key = { it.id }) { user ->
                        Row(Modifier.fillMaxWidth().clickable { vm.open(user) }
                            .padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AsyncImage(user.image, user.name, Modifier.size(56.dp))
                            Column { Text(user.name); Text(user.username); Text(user.email) }
                        }
                    }
                }
            }
            if (vm.loading) CircularProgressIndicator()
            if (vm.error.isNotEmpty()) Text(vm.error)
        }
    }
}
