package ru.mirea.module5.task03

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mirea.module4.common.PracticeActivity

class MainActivity : PracticeActivity() {
    @Composable
    override fun Screen() {
        val context = LocalContext.current
        val dir = remember {
            requireNotNull(context.getExternalFilesDir(
                Environment.DIRECTORY_PICTURES))
        }
        fun scan() = dir.listFiles().orEmpty()
            .filter { it.extension == "jpg" && it.length() > 0 }
            .sortedByDescending { it.name }

        var photos by remember { mutableStateOf(scan()) }
        var pending by rememberSaveable { mutableStateOf<String?>(null) }
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        var menu by remember { mutableStateOf<String?>(null) }
        val snack = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        fun message(text: String) {
            scope.launch { snack.showSnackbar(text) }
        }
        val camera = rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { ok ->
            val file = pending?.let { File(it) }
            if (!ok) file?.delete()
            else if (file == null || file.length() == 0L) {
                file?.delete()
                message("Не удалось сохранить фото")
            }
            pending = null
            photos = scan()
        }

        fun takePhoto() {
            if (pending != null) return
            val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                .format(Date())
            val file = File(dir, "IMG_${date}.jpg")
            if (!file.createNewFile()) {
                message("Попробуйте сделать фото через секунду")
                return
            }
            pending = file.absolutePath
            runCatching {
                camera.launch(FileProvider.getUriForFile(context,
                    "${context.packageName}.provider", file))
            }.onFailure {
                file.delete()
                pending = null
                message("Камера недоступна")
            }
        }

        val permission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) takePhoto() else message("Нет доступа к камере")
        }
        fun startCamera() {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) takePhoto()
            else permission.launch(Manifest.permission.CAMERA)
        }

        fun export(file: File) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val resolver = context.contentResolver
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyGallery")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val uri = requireNotNull(resolver.insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
                        try {
                            requireNotNull(resolver.openOutputStream(uri)).use { output ->
                                file.inputStream().use { it.copyTo(output) }
                            }
                            values.clear()
                            values.put(MediaStore.Images.Media.IS_PENDING, 0)
                            resolver.update(uri, values, null, null)
                        } catch (e: Exception) {
                            resolver.delete(uri, null, null)
                            throw e
                        }
                    }
                }
                snack.showSnackbar(if (result.isSuccess)
                    "Фото добавлено в галерею" else "Ошибка экспорта")
            }
        }

        BackHandler(selected != null) { selected = null }
        Scaffold(snackbarHost = { SnackbarHost(snack) },
            floatingActionButton = {
                if (selected == null && photos.isNotEmpty())
                    FloatingActionButton(onClick = { startCamera() }) { Text("+") }
            }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val file = selected?.let { File(it) }
                if (file != null) {
                    Button(onClick = { selected = null }) { Text("Назад") }
                    AsyncImage(file, "Фото", Modifier.weight(1f).fillMaxWidth(),
                        contentScale = ContentScale.Fit)
                    Button(onClick = { export(file) }) { Text("Экспорт в галерею") }
                } else {
                    Text("MyGallery", style = MaterialTheme.typography.headlineMedium)
                    if (photos.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("У вас пока нет фото")
                                Button(onClick = { startCamera() }) {
                                    Text("Сделать первое фото")
                                }
                            }
                        }
                    } else LazyVerticalGrid(columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(photos, key = { it.name }) { photo ->
                            Box {
                                AsyncImage(photo, photo.name, Modifier
                                    .aspectRatio(1f).clickable { selected = photo.absolutePath },
                                    contentScale = ContentScale.Crop)
                                Box(Modifier.align(Alignment.TopEnd)) {
                                    IconButton(onClick = { menu = photo.name }) { Text("⋮") }
                                    DropdownMenu(menu == photo.name, { menu = null }) {
                                        DropdownMenuItem(
                                            text = { Text("Экспорт в галерею") },
                                            onClick = { menu = null; export(photo) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
