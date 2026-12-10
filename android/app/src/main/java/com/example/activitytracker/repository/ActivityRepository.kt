package com.example.activitytracker.repository

import android.content.Context
import com.example.activitytracker.api.RetrofitClient
import com.example.activitytracker.data.ActivityDatabase
import com.example.activitytracker.data.SessionDataStore
import com.example.activitytracker.model.Activity
import com.example.activitytracker.model.LoginRequest
import com.example.activitytracker.model.User
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import com.example.activitytracker.services.PhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.MultipartBody
import java.io.File
import kotlin.compareTo
import kotlin.text.insert

class ActivityRepository(context: Context) {

    private val api = RetrofitClient.api

    private val dao = ActivityDatabase
        .getDatabase(context)
        .activityDao()

    private val session = SessionDataStore(
        context.applicationContext
    )

    private val photoStorage = PhotoStorage(
        context.applicationContext
    )

    companion object {
        private val mutex = Mutex()
    }

    fun observeActivities() = dao.observeAll()

    suspend fun login(
        username: String,
        password: String
    ): User = mutex.withLock {

        val response = api.login(
            LoginRequest(username, password)
        )

        dao.deleteAll()

        session.saveSession(
            response.token,
            response.user
        )

        response.user
    }

    suspend fun restoreSession(): User? {
        if (session.getToken() == null) return null

        return session.getUser()
    }

    suspend fun logout() = mutex.withLock {
        session.clearSession()
        dao.deleteAll()
    }

    private suspend fun authorization(): String {
        val token = session.getToken()
            ?: throw IllegalStateException(
                "User is not authenticated"
            )

        return "Bearer $token"
    }

    suspend fun syncActivities(): List<Activity> =
        mutex.withLock {

            val activities = api.getActivities(
                authorization()
            )

            dao.replaceAll(activities)

            activities
        }

    suspend fun getActivities(): List<Activity> {
        return try {
            syncActivities()
        } catch (e: IOException) {
            dao.getAll()
        }
    }

    suspend fun getActivity(id: Int): Activity =
        mutex.withLock {

            try {
                val activity = api.getActivity(
                    authorization(),
                    id
                )

                dao.insert(activity)

                activity
            } catch (e: IOException) {
                dao.getById(id) ?: throw e
            }
        }

    suspend fun createActivity(
        activity: Activity
    ): Activity = mutex.withLock {

        val saved = api.createActivity(
            authorization(),
            activity
        )

        dao.insert(saved)

        saved
    }

    suspend fun updateActivity(
        activity: Activity
    ): Activity = mutex.withLock {

        val saved = api.updateActivity(
            authorization(),
            activity.id,
            activity
        )

        dao.insert(saved)

        saved
    }

    suspend fun uploadPhoto(
        id: Int,
        file: File
    ): Activity = mutex.withLock {

        val preparedFile =
            photoStorage.prepareForUpload(file)

        try {

            val requestBody = RequestBody.create(
                MediaType.parse("image/jpeg"),
                preparedFile
            )

            val part = MultipartBody.Part.createFormData(
                "photo",
                preparedFile.name,
                requestBody
            )

            val updatedActivity = api.uploadPhoto(
                authorization(),
                id,
                part
            )

            updatedActivity.photo?.let { filename ->

                withContext(Dispatchers.IO) {
                    preparedFile.copyTo(
                        photoStorage.getCachedPhoto(filename),
                        overwrite = true
                    )
                }
            }

            dao.insert(updatedActivity)

            updatedActivity

        } finally {
            preparedFile.delete()
        }
    }

    suspend fun getPhoto(
        activity: Activity
    ): File? = mutex.withLock {

        val filename = activity.photo
            ?: return@withLock null

        val cachedFile =
            photoStorage.getCachedPhoto(filename)

        if (cachedFile.exists() &&
            cachedFile.length() > 0
        ) {
            return@withLock cachedFile
        }

        val response = api.downloadPhoto(
            authorization(),
            activity.id
        )

        withContext(Dispatchers.IO) {

            val temporaryFile =
                photoStorage.createPhotoFile()

            try {
                response.use { body ->
                    temporaryFile.outputStream().use { output ->
                        body.byteStream().copyTo(output)
                    }
                }

                temporaryFile.copyTo(
                    cachedFile,
                    overwrite = true
                )

                cachedFile

            } finally {
                temporaryFile.delete()
            }
        }
    }
}