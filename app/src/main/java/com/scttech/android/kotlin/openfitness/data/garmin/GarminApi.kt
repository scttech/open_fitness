package com.scttech.android.kotlin.openfitness.data.garmin

import android.util.Log
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import com.scttech.android.kotlin.openfitness.di.DefaultDispatcher
import com.scttech.android.kotlin.openfitness.di.IoDispatcher

/** An activity as listed by Garmin; everything else is read from its file. */
data class GarminListing(val id: Long, val name: String)

/** What was being asked of Garmin. */
enum class GarminStep { SIGN_IN, LIST, DOWNLOAD }

/** Garmin answered, but not with what was asked for. */
class GarminHttpException(val status: Int, val step: GarminStep) : IOException("HTTP $status")

/**
 * Garmin's Personal API, used only to download the runner's own activities: nothing from the app is
 * sent beyond the key and which page or activity is wanted.
 * See https://developer.garmin.com/gc-developer-program/personal/personal-api/
 */
class GarminApi @Inject constructor(
    @param:IoDispatcher private val io: CoroutineDispatcher,
    @param:DefaultDispatcher private val computation: CoroutineDispatcher,
) {

    /** Exchanges the personal API key for a day-long access token. */
    suspend fun accessToken(apiKey: String): String =
        request(
            GarminStep.SIGN_IN,
            "personalapitoken-service/personal-api/personal-api-key/token",
            "ApiKey $apiKey",
            method = "POST",
        )
            .decodeToString().trim()

    /** A page of running activities, empty past the last one. */
    suspend fun runs(token: String, start: Int, limit: Int): List<GarminListing> {
        val body = request(
            GarminStep.LIST,
            "activitylist-service/activities/search/activities?start=$start&limit=$limit&activityType=running",
            "Bearer $token",
        ).decodeToString()
        return try {
            Json.parseToJsonElement(body).jsonArray.mapNotNull { element ->
                val activity = element as? JsonObject ?: return@mapNotNull null
                val id = activity["activityId"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                GarminListing(id, activity["activityName"]?.jsonPrimitive?.contentOrNull.orEmpty())
            }
        } catch (e: IllegalArgumentException) {
            throw IOException("Unreadable activity list", e)
        }
    }

    /** The activity's FIT file, or null if the download holds none. */
    suspend fun fitFile(token: String, id: Long): ByteArray? {
        val zip = request(GarminStep.DOWNLOAD, "download-service/files/activity/$id", "Bearer $token")
        return withContext(computation) {
            ZipInputStream(ByteArrayInputStream(zip)).use { entries ->
                generateSequence { entries.nextEntry }
                    .firstOrNull { it.name.endsWith(".fit", ignoreCase = true) }
                    ?.let { entries.readNBytes(MAX_FILE_BYTES) }
            }
        }
    }

    private suspend fun request(
        step: GarminStep,
        path: String,
        authorization: String,
        method: String = "GET",
    ): ByteArray = withContext(io) {
        val connection = URL(BASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("Authorization", authorization)
            // Any type: Garmin answers 406 to a download asked for as application/zip.
            connection.setRequestProperty("Accept", "*/*")
            val status = connection.responseCode
            if (status !in 200..299) {
                // Garmin's explanation, if it gives one. The request's key and token are not logged.
                val reason = connection.errorStream?.use { it.readNBytes(MAX_LOGGED_BYTES).decodeToString() }
                Log.w("GarminApi", "$step failed with HTTP $status: ${reason.orEmpty()}")
                throw GarminHttpException(status, step)
            }
            connection.inputStream.use { it.readNBytes(MAX_FILE_BYTES) }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val BASE_URL = "https://personal.connectapi.garmin.com/"
        const val TIMEOUT_MILLIS = 30_000
        const val MAX_LOGGED_BYTES = 500
        const val MAX_FILE_BYTES = 32 * 1024 * 1024
    }
}
