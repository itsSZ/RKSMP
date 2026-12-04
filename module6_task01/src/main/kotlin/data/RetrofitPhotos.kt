package ru.mirea.module6.task01.data

import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import ru.mirea.module6.task01.domain.*
import java.io.InputStream
import kotlin.random.Random

data class PhotoDto(val id: String, val author: String, val width: Int,
    val height: Int, val url: String,
    @SerializedName("download_url") val downloadUrl: String) {
    fun toDomain() = Photo(id, author, width, height, url, downloadUrl)
}
interface PhotoApi {
    @GET("v2/list")
    suspend fun list(@Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30): List<PhotoDto>
    @Streaming @GET
    suspend fun file(@Url url: String): ResponseBody
}
class RetrofitPhotos : PhotoRepository {
    private val api = Retrofit.Builder().baseUrl("https://picsum.photos/")
        .addConverterFactory(GsonConverterFactory.create()).build()
        .create(PhotoApi::class.java)
    override suspend fun photos() = api.list(page = Random.nextInt(1, 21)).map { it.toDomain() }
    override suspend fun download(photo: Photo, save: (InputStream) -> Unit) {
        withContext(Dispatchers.IO) {
            api.file(photo.downloadUrl).use { body -> body.byteStream().use(save) }
        }
    }
}
