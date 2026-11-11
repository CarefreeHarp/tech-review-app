package com.example.devicersapp.repositoryintegrationtests

import com.example.devicersapp.data.repository.CommentRepository
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.datasource.AuthRemoteDataSource
import com.example.devicersapp.data.datasource.MessagingRemoteDataSource
import com.google.firebase.auth.FirebaseAuth
import com.example.devicersapp.data.datasource.StorageRemoteDataSource
import com.example.devicersapp.data.datasource.implementations.firestore.CommentLikeRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.CommentRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.FollowRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.ProductRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.ReviewLikeRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.ReviewRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.data.datasource.implementations.firestore.UserRemoteDataSourceFirestoreImplementation
import com.example.devicersapp.ui.models.UserChanges
import com.google.common.truth.Truth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Pruebas de integración de [UserRepository] contra Firestore del emulador local. */
class UserRepositoryIntegrationTest {
    private val db = getRepositoryTestFirestore()
    private lateinit var userRepository: UserRepository

    @Before
    fun setUp() = runTest {
        // Si Firestore no apunta al emulador local, la prueba se detiene aquí, antes de escribir o borrar datos.
        Truth.assertThat(db.firestoreSettings.host).isEqualTo("10.0.2.2:8080")
        signInToRepositoryTestAuth(db)

        // El repositorio recibe las mismas dependencias que le entrega RepositoryModule en la app.
        val userDataSource = UserRemoteDataSourceFirestoreImplementation(db)
        val productRepository = ProductRepository(ProductRemoteDataSourceFirestoreImplementation(db))
        val commentRepository = CommentRepository(
            CommentRemoteDataSourceFirestoreImplementation(db),
            userDataSource,
            CommentLikeRemoteDataSourceFirestoreImplementation(db)
        )
        val reviewRepository = ReviewRepository(
            ReviewRemoteDataSourceFirestoreImplementation(db),
            productRepository,
            userDataSource,
            commentRepository,
            ReviewLikeRemoteDataSourceFirestoreImplementation(db)
        )
        val followRepository = FollowRepository(
            FollowRemoteDataSourceFirestoreImplementation(db),
            userDataSource
        )
        userRepository = UserRepository(
            userDataSource,
            reviewRepository,
            StorageRemoteDataSource(FirebaseStorage.getInstance(db.app)),
            MessagingRemoteDataSource(FirebaseMessaging.getInstance()),
            followRepository,
            AuthRemoteDataSource(FirebaseAuth.getInstance(db.app))
        )

        // Datos replicables y autónomos: cada prueba empieza con los mismos 10 usuarios (IDs 1000 a 1009).
        val batch = db.batch()
        repeat(10) { i ->
            val user = generateUser(i)
            // El ID del documento es el mismo valor de su campo id.
            batch.set(
                db.collection("users").document(user["id"].toString()),
                user
            )
        }
        batch.commit().await()
    }

    @Test
    fun getById_validId_correctUser() = runTest {
        // Arrange
        val id = 1009
        val expectedUsername = "username_9"
        // Act
        val result = userRepository.getById(id)
        // Assert
        Truth.assertThat(result).isNotNull()
        Truth.assertThat(result.username).isEqualTo(expectedUsername)
        Truth.assertThat(result.id).isEqualTo(id)
    }

    @Test
    fun updateProfile_newBiography_biographySaved() = runTest {
        // Arrange
        val id = 1001
        val newBiography = "Biografía actualizada desde la prueba"
        // Act
        userRepository.updateProfile(
            id,
            UserChanges(biography = newBiography)
        )
        // Assert
        val result = userRepository.getById(id)
        Truth.assertThat(result.biography).isEqualTo(newBiography)
    }

    @Test
    fun getSummaries_inactiveUser_onlyActiveUsers() = runTest {
        // Arrange
        db.collection("users").document("1002").update(
            "is_active",
            false
        ).await()
        val ids = setOf(
            1000,
            1001,
            1002
        )
        // Act
        val result = userRepository.getSummaries(ids)
        // Assert
        // map obtiene solo los IDs de los perfiles devueltos.
        val resultIds = result.map { it.id }
        Truth.assertThat(resultIds).containsExactly(
            1000,
            1001
        )
    }

    @After
    fun tearDown() = runTest {
        // JUnit ejecuta @After aunque falle @Before; nunca limpiar un destino distinto al emulador.
        if (db.firestoreSettings.host != "10.0.2.2:8080") {
            return@runTest
        }

        // Solo se borran los usuarios de prueba; los datos cargados con faker se conservan.
        repeat(10) { i ->
            db.collection("users").document((1000 + i).toString()).delete().await()
        }
    }
}
