package com.camiguinmarket.data.media

import com.camiguinmarket.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Product photos.
 *
 * Flow (no photo is stored twice):
 *   1. The phone sends the original bytes to the media Worker with the Firebase ID token.
 *   2. The Worker checks the token and writes the original to Cloudflare R2 only.
 *   3. The app stores the R2 URL in the listing.
 *   4. Every screen asks Cloudinary for a sized, optimized copy of that R2 URL.
 *      Cloudinary caches the result at its edge; it does not keep a second original.
 *
 * Max 5 photos per listing, enforced here and in the Realtime Database rules.
 */
object PhotoStore {

    const val MAX_BYTES = 10 * 1024 * 1024

    val maxPhotos: Int get() = BuildConfig.MAX_PHOTOS_PER_LISTING

    val isConfigured: Boolean get() = BuildConfig.MEDIA_WORKER_URL.isNotBlank()

    suspend fun upload(bytes: ByteArray, contentType: String, idToken: String): String =
        withContext(Dispatchers.IO) {
            if (!isConfigured) throw IllegalStateException("Photo upload is not set up yet.")
            if (bytes.isEmpty()) throw IllegalArgumentException("The photo is empty.")
            if (bytes.size > MAX_BYTES) throw IllegalArgumentException("Each photo must be 10 MB or smaller.")

            val endpoint = URL("${BuildConfig.MEDIA_WORKER_URL.trimEnd('/')}/photos")
            val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", contentType)
                setFixedLengthStreamingMode(bytes.size)
            }

            try {
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    throw IllegalStateException("Photo upload failed (code $code).")
                }
                JSONObject(body).optString("url").ifBlank {
                    throw IllegalStateException("The server did not return a photo URL.")
                }
            } finally {
                connection.disconnect()
            }
        }

    /** Cloudinary delivery URL: auto format, auto quality, width capped, cached at the edge. */
    fun deliveryUrl(originalUrl: String, width: Int): String {
        val cloud = BuildConfig.CLOUDINARY_CLOUD_NAME
        if (originalUrl.isBlank() || cloud.isBlank()) return originalUrl
        val encoded = URLEncoder.encode(originalUrl, "UTF-8").replace("+", "%20")
        return "https://res.cloudinary.com/$cloud/image/fetch/f_auto,q_auto,c_limit,w_$width/$encoded"
    }

    fun thumbnailUrl(originalUrl: String): String = deliveryUrl(originalUrl, 320)

    fun cardUrl(originalUrl: String): String = deliveryUrl(originalUrl, 640)

    fun fullUrl(originalUrl: String): String = deliveryUrl(originalUrl, 1280)
}
