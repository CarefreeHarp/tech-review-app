package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.SuperlikeRemoteDataSource
import com.example.devicersapp.ui.models.SuperlikePackage
import com.example.devicersapp.ui.models.SuperlikeCheckout
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Expone las operaciones de paquetes y super likes a la capa de presentación. */
class SuperlikeRepository @Inject constructor(
    private val source: SuperlikeRemoteDataSource
) {
    suspend fun packages(): List<SuperlikePackage> = source.packages()
    fun observeBalance(): Flow<Int> = source.observeBalance()
    suspend fun superlikeCount(reviewId: Int): Int = source.superlikeCount(reviewId)
    suspend fun hasSuperlike(reviewId: Int): Boolean = source.hasSuperlike(reviewId)
    fun observePayment(reference: String): Flow<String> = source.observePayment(reference)
    suspend fun prepare(packageId: String): SuperlikeCheckout = source.prepare(packageId)
    suspend fun give(reviewId: Int) = source.give(reviewId)
}
