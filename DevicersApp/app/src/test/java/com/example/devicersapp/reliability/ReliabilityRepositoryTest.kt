package com.example.devicersapp.reliability

import com.example.devicersapp.data.datasource.ReliabilityRemoteDataSource
import com.example.devicersapp.data.repository.ReliabilityRepository
import com.example.devicersapp.ui.models.ReliabilityLevel
import com.example.devicersapp.ui.models.UserReliabilityInfo
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReliabilityRepositoryTest {

    @Test
    fun fromStored_translatesFirestoreLevels() {
        assertEquals(ReliabilityLevel.HIGH, ReliabilityLevel.fromStored("alta"))
        assertEquals(ReliabilityLevel.MEDIUM, ReliabilityLevel.fromStored("media"))
        assertEquals(ReliabilityLevel.LOW, ReliabilityLevel.fromStored("baja"))
        assertEquals(ReliabilityLevel.LOW, ReliabilityLevel.fromStored(null))
    }

    @Test
    fun getUserReliability_returnsSourceValue() = runBlocking {
        val info = UserReliabilityInfo(72, ReliabilityLevel.HIGH, 80, 45, 81)
        val source = mockk<ReliabilityRemoteDataSource> {
            coEvery { getUserReliability(7) } returns info
        }

        val result = ReliabilityRepository(source).getUserReliability(7)

        assertEquals(info, result.getOrNull())
    }

    @Test
    fun getUserReliability_notCalculated_returnsNull() = runBlocking {
        val source = mockk<ReliabilityRemoteDataSource> {
            coEvery { getUserReliability(7) } returns null
        }

        val result = ReliabilityRepository(source).getUserReliability(7)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun getUserReliability_sourceFails_returnsFailure() = runBlocking {
        val source = mockk<ReliabilityRemoteDataSource> {
            coEvery { getUserReliability(7) } throws IllegalStateException()
        }

        assertTrue(ReliabilityRepository(source).getUserReliability(7).isFailure)
    }
}
