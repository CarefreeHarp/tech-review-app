package com.example.devicersapp.data.ai

import com.example.devicersapp.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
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
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(GeminiService::class.java)

    @Provides
    @Named(ReviewSummaryRepository.GEMINI_API_KEY)
    fun provideGeminiApiKey(): String = BuildConfig.GEMINI_API_KEY
}
