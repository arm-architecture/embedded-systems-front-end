package com.example.master_esp32_app.data_layer.network

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente de red Singleton para la comunicación con el ESP32.
 *
 * Arquitectura de sockets LwIP del ESP32:
 * - El firmware del ESP32 configura max_open_sockets = 5 en el Puerto 80 y max_open_sockets = 2 en el Puerto 81.
 * - La transmisión MJPEG en WebView del Puerto 81 ocupa 1 socket persistente.
 * - Limitar el Dispatcher de OkHttp a (maxRequests = 2, maxRequestsPerHost = 2) garantiza que como máximo 2 sockets
 *   estén activos en el Puerto 80 (1 para el control de motor/ventilador y 1 para el sondeo del sensor de gas).
 */
object Esp32NetworkClient {

    private val okHttpDispatcher by lazy {
        Dispatcher().apply {
            maxRequests = 2
            maxRequestsPerHost = 2
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dispatcher(okHttpDispatcher)
            .connectionPool(ConnectionPool(0, 1, TimeUnit.MILLISECONDS))
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .writeTimeout(2, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("Connection", "close")
                    .header("User-Agent", "MasterESP32AndroidApp/1.0")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val lenientGson: Gson by lazy {
        GsonBuilder()
            .setLenient()
            .create()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("http://127.0.0.1/") // Marcador de posición de URL base para solicitudes dinámicas con @Url
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(lenientGson))
            .build()
    }

    val apiService: Esp32ApiService by lazy {
        retrofit.create(Esp32ApiService::class.java)
    }
}
