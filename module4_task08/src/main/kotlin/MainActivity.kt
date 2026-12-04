package ru.mirea.module4.task08

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.work.*
import java.io.File
import java.util.UUID


abstract class PhotoWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    suspend fun progress() {
        for (i in 0..100 step 20) {
            setProgress(workDataOf("progress" to i))
            delay(150)
        }
    }
    fun save(bitmap: Bitmap, name: String): String {
        val file = File(applicationContext.filesDir, name)
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 75, it)) }
        return file.absolutePath
    }
}

class CompressWorker(c: Context, p: WorkerParameters) : PhotoWorker(c, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            progress()
            val source = inputData.getString("path") ?: error("Нет фото")
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source, options)
            var sample = 1
            while (maxOf(options.outWidth, options.outHeight) / sample > 1600) sample *= 2
            val bitmap = BitmapFactory.decodeFile(source, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: error("Не удалось открыть фото")
            val path = save(bitmap, "compressed-${id}.jpg")
            bitmap.recycle()
            Result.success(workDataOf("path" to path))
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.failure() }
    }
}

class WatermarkWorker(c: Context, p: WorkerParameters) : PhotoWorker(c, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            progress()
            val source = BitmapFactory.decodeFile(inputData.getString("path")) ?: error("Нет фото")
            val bitmap = source.copy(Bitmap.Config.ARGB_8888, true)
            source.recycle()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = bitmap.width * 0.06f
                setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
            }
            Canvas(bitmap).drawText("Module 4", 20f, bitmap.height - 24f, paint)
            val path = save(bitmap, "watermark-${id}.jpg")
            bitmap.recycle()
            Result.success(workDataOf("path" to path))
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.failure() }
    }
}

class UploadWorker(c: Context, p: WorkerParameters) : PhotoWorker(c, p) {
    override suspend fun doWork(): Result {
        val path = inputData.getString("path") ?: return Result.failure()
        if (!File(path).isFile) return Result.failure()
        progress()
        return Result.success(workDataOf("path" to path))
    }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        var path by remember { mutableStateOf<String?>(null) }
        var status by remember { mutableStateOf("Выберите фото") }
        var percent by remember { mutableIntStateOf(0) }
        var running by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val manager = remember { WorkManager.getInstance(this) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) scope.launch {
                try {
                    path = withContext(Dispatchers.IO) {
                        val file = File(filesDir, "input-${UUID.randomUUID()}.jpg")
                        contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
                        file.absolutePath
                    }
                    status = "Фото выбрано"
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { status = "Ошибка открытия фото" }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Обработка фотографии", fontSize = 26.sp)
            Button(enabled = !running, onClick = { picker.launch("image/*") }) { Text("Выбрать фото") }
            Button(enabled = path != null && !running, onClick = {
                val a = OneTimeWorkRequestBuilder<CompressWorker>().setInputData(workDataOf("path" to path)).build()
                val b = OneTimeWorkRequestBuilder<WatermarkWorker>().build()
                val c = OneTimeWorkRequestBuilder<UploadWorker>().build()
                val steps = listOf(a, b, c)
                val names = listOf("Сжимаем фото…", "Добавляем водяной знак…", "Загружаем…")
                running = true
                manager.beginWith(a).then(b).then(c).enqueue()
                scope.launch {
                    try {
                        while (isActive) {
                            val infos = withContext(Dispatchers.IO) { steps.map { manager.getWorkInfoById(it.id).get() } }
                            if (infos.any { it?.state == WorkInfo.State.FAILED || it?.state == WorkInfo.State.CANCELLED }) {
                                steps.forEach { manager.cancelWorkById(it.id) }
                                status = "Ошибка обработки"; break
                            }
                            if (infos.last()?.state == WorkInfo.State.SUCCEEDED) {
                                status = "Готово! Фото загружено (имитация)\n${infos.last()?.outputData?.getString("path")}"; break
                            }
                            val i = infos.indexOfFirst { it?.state != WorkInfo.State.SUCCEEDED }.coerceAtLeast(0)
                            status = names[i]
                            percent = infos[i]?.progress?.getInt("progress", 0) ?: 0
                            delay(200)
                        }
                    } finally { running = false }
                }
            }) { Text("Начать обработку и загрузку") }
            Text(status, fontSize = 22.sp)
            if (running) { LinearProgressIndicator(progress = { percent / 100f }); Text("$percent%") }
        }
    }
}
