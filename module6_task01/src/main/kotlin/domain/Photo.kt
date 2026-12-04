package ru.mirea.module6.task01.domain

import java.io.InputStream

data class Photo(val id: String, val author: String, val width: Int,
    val height: Int, val url: String, val downloadUrl: String) {
    val thumbnailUrl get() = "https://picsum.photos/id/$id/360/240"
}
interface PhotoRepository {
    suspend fun photos(): List<Photo>
    suspend fun download(photo: Photo, save: (InputStream) -> Unit)
}
class GetPhotos(private val repo: PhotoRepository) {
    suspend operator fun invoke() = repo.photos()
}
class DownloadPhoto(private val repo: PhotoRepository) {
    suspend operator fun invoke(photo: Photo, save: (InputStream) -> Unit) =
        repo.download(photo, save)
}
