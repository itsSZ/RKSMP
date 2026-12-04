package ru.mirea.module6.task01

import android.content.Context
import android.content.Intent
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.mirea.module4.common.PracticeActivity
import ru.mirea.module6.task01.data.RetrofitPhotos
import ru.mirea.module6.task01.domain.*

class PhotoViewModel : ViewModel() {
    private val repo = RetrofitPhotos()
    private val getPhotos = GetPhotos(repo)
    val download = DownloadPhoto(repo)
    var photos by mutableStateOf<List<Photo>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    init { load() }
    fun load() {
        if (loading) return
        viewModelScope.launch {
            loading = true
            error = ""
            try { photos = getPhotos() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Ошибка загрузки" }
            finally { loading = false }
        }
    }
}
class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: PhotoViewModel = viewModel()
        val context = LocalContext.current
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        val photo = vm.photos.firstOrNull { it.id == selected }
        val scope = rememberCoroutineScope()
        val snack = remember { SnackbarHostState() }
        var saving by remember { mutableStateOf(false) }
        val contract = remember {
            object : ActivityResultContracts.CreateDocument("image/jpeg") {
                override fun createIntent(context: Context, input: String): Intent =
                    super.createIntent(context, input).apply {
                        putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                            DocumentsContract.buildDocumentUri(
                                "com.android.externalstorage.documents", "primary:Download"))
                    }
            }
        }
        val create = rememberLauncherForActivityResult(contract) { uri ->
            if (uri != null && photo != null) scope.launch {
                saving = true
                try {
                    vm.download(photo) { input ->
                        requireNotNull(context.contentResolver.openOutputStream(uri))
                            .use { input.copyTo(it) }
                    }
                    snack.showSnackbar("Фото сохранено")
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { snack.showSnackbar("Ошибка сохранения") }
                finally { saving = false }
            }
        }
        BackHandler(selected != null && !saving) { selected = null }
        Scaffold(snackbarHost = { SnackbarHost(snack) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (photo != null) {
                    TextButton(onClick = { selected = null }, enabled = !saving) {
                        Text("Назад")
                    }
                    AsyncImage(photo.downloadUrl, photo.author,
                        Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit)
                    Text(photo.author)
                    Text("${photo.width} × ${photo.height}")
                    Text(photo.url)
                    Button(onClick = { create.launch("photo_${photo.id}.jpg") },
                        enabled = !saving) { Text("Скачать фото") }
                    if (saving) LinearProgressIndicator()
                } else {
                    Text("Фотокаталог", style = MaterialTheme.typography.headlineSmall)
                    when {
                        vm.loading -> CircularProgressIndicator()
                        vm.error.isNotEmpty() -> {
                            Text(vm.error)
                            Button(onClick = vm::load) { Text("Повторить") }
                        }
                        else -> LazyVerticalGrid(GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(vm.photos, key = { it.id }) { item ->
                                Card(Modifier.clickable { selected = item.id }) {
                                    AsyncImage(item.thumbnailUrl, item.author,
                                        Modifier.fillMaxWidth().aspectRatio(1.5f),
                                        contentScale = ContentScale.Crop)
                                    Text(item.author, Modifier.padding(4.dp))
                                    Text("${item.width} × ${item.height}", Modifier.padding(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
