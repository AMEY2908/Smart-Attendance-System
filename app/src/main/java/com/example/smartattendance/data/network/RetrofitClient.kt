package com.example.smartattendance.data.network
import com.example.smartattendance.OfflineStore

import com.example.smartattendance.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Only a definite refusal ends the login. A busy server or lost connection may recover. */
internal fun refusesLogin(code: Int): Boolean = code in 400..499 && code != 408 && code != 429

object RetrofitClient {
    // Tokens live only for this process. Never place them in saved state or preferences.
    private class Session(val login: Any, val access: String, val refresh: String)
    private val session = AtomicReference<Session?>()
    private val refreshLock = Any()
    private val signedIn = MutableStateFlow(false)
    val authenticated = signedIn.asStateFlow()

    private val transport = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        // The server closes idle connections after a minute. Drop ours sooner, so none is reused after that.
        .connectionPool(okhttp3.ConnectionPool(5, 10, TimeUnit.SECONDS))
        .build()

    private fun api(client: OkHttpClient): ApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.API_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(ApiService::class.java)

    // A separate, synchronous transport keeps refresh out of the auth interceptor.
    private val auth by lazy { api(transport) }

    @Synchronized
    fun signIn(response: LoginResponse) {
        OfflineStore.clear()
        com.example.smartattendance.PushState.reset()
        session.set(Session(Any(), response.token, response.refreshToken))
        signedIn.value = true
    }

    @Synchronized
    fun logout() {
        val old = session.getAndSet(null) ?: return
        OfflineStore.clear()
        com.example.smartattendance.PushState.reset()
        signedIn.value = false
        auth.logout(RefreshRequest(old.refresh)).enqueue(object : Callback<Void> {
            override fun onResponse(call: Call<Void>, response: Response<Void>) {
                response.errorBody()?.close()
            }
            override fun onFailure(call: Call<Void>, t: Throwable) = Unit
        })
    }

    private fun renew(old: Session): Session? = synchronized(refreshLock) {
        val current = session.get() ?: return null
        if (old.login !== current.login) return null
        if (current !== old) return current
        val response = try {
            val result = auth.refresh(RefreshRequest(old.refresh)).execute()
            result.errorBody()?.close()
            if (!result.isSuccessful && !refusesLogin(result.code())) return null
            result.body()
        } catch (_: java.io.IOException) {
            // Keep the login. If the server did rotate this token, it refuses the next attempt and signs out then.
            return null
        } catch (_: Exception) {
            null
        }
        synchronized(this) {
            if (session.get() !== old) return null
            if (response == null || response.token.isNullOrBlank() || response.refreshToken.isNullOrBlank()) {
                logout()
                return null
            }
            Session(old.login, response.token, response.refreshToken).also { session.set(it) }
        }
    }

    private val credentials = Interceptor { chain ->
        val request = chain.request()
        val original = session.get()
        if (original == null || request.url.encodedPath.startsWith("/api/auth/")) {
            return@Interceptor chain.proceed(request)
        }
        fun authorized(value: Session) = request.newBuilder()
            .header("Authorization", "Bearer " + value.access).build()

        val first = chain.proceed(authorized(original))
        if (first.code != 401) return@Interceptor first
        val rotated = renew(original) ?: return@Interceptor first
        first.close()
        val retry = chain.proceed(authorized(rotated))
        if (retry.code == 401) synchronized(this) {
            if (session.get() === rotated) logout()
        }
        retry
    }

    val apiService: ApiService by lazy { api(transport.newBuilder().addInterceptor(credentials).build()) }
}
