package com.example.devicersapp.data.ai

import com.example.devicersapp.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Provee el cliente de Gemini con su propio Retrofit, separado del Retrofit del backend Express:
 * así no cambia ni compite con las dependencias que ya existen en ServiceModule.
 */
@Module
@InstallIn(SingletonComponent::class)
object GeminiModule {
    @Provides
    @Singleton
    fun provideGeminiService(): GeminiService = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        // Resumir muchas reseñas puede tardar más que los 10 s por defecto de OkHttp.
        .client(
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
        )
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(GeminiService::class.java)

    @Provides
    @Named(ReviewSummaryRepository.GEMINI_API_KEY)
    fun provideGeminiApiKey(): String = BuildConfig.GEMINI_API_KEY
}
