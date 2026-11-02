package com.example.devicersapp.viewmodelintegrationtests

import com.google.common.truth.Truth.assertThat
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

// Datos y preparación compartidos por las clases *ViewModelIntegrationTest.
// Los ViewModels se construyen con los repositorios reales que entrega Hilt, conectados por
// HiltTestRunner a los emuladores locales de Firebase. Ninguna dependencia es un mock.
// Los IDs empiezan en 2000 para no chocar con los datos de faker (1..n), los de los tests de
// repositorio (1000+) ni los de la prueba e2e (1000 y 1001).

/** Host del emulador de Firestore visto desde el emulador de Android. */
const val EMULATOR_FIRESTORE_HOST = "10.0.2.2:8080"

/** Usuario que inicia sesión y realiza las acciones: es el usuario autenticado para los ViewModels. */
const val VIEWER_ID = 2000

/** Usuario visitado y seguido; es el autor de la reseña que debe aparecer en Siguiendo. */
const val AUTHOR_ID = 2001

/** ID compartido por la categoría, el producto y la reseña del escenario (colecciones distintas). */
const val CONTENT_ID = 2000

const val AUTHOR_USERNAME = "autor.vm"
const val AUTHOR_BIOGRAPHY = "Autor preparado para las pruebas de ViewModel."
const val REVIEW_TITLE = "Reseña de integración"

/** Genera un perfil de Firestore con el mismo esquema que SEED_DATA/seed.js, sin relaciones. */
fun generateUser(id: Int, firebaseUid: String, username: String, biography: String?, createdAt: Timestamp): Map<String, Any?> = mapOf(
    "id" to id,
    "firebase_uid" to firebaseUid,
    "email" to "$username@example.com",
    "username" to username,
    "biography" to biography,
    "profile_image_url" to null,
    "notifications_last_viewed_at" to null,
    // Nadie sigue a nadie al empezar: el test de perfil espera el paso de 0 a 1 seguidores.
    "followers_count" to 0,
    "follows_count" to 0,
    "review_bookmarks_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/** Genera la categoría del producto del escenario. */
fun generateCategory(createdAt: Timestamp): Map<String, Any?> = mapOf(
    "id" to CONTENT_ID,
    "name" to "Categoría VM",
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/** Genera el producto reseñado; el feed necesita su marca y categoría para construir la tarjeta. */
fun generateProduct(createdAt: Timestamp): Map<String, Any?> = mapOf(
    "id" to CONTENT_ID,
    "category_id" to CONTENT_ID,
    "category_name" to "Categoría VM",
    "brand_name" to "Marca VM",
    "name" to "Producto VM",
    "model" to "VM-01",
    "description" to "Producto preparado para las pruebas de ViewModel.",
    "image_url" to null,
    "release_date" to "2026-01-01",
    "specifications" to "{}",
    "stores_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/** Genera la única reseña del autor, activa y sin likes ni comentarios. */
fun generateReview(createdAt: Timestamp): Map<String, Any?> = mapOf(
    "id" to CONTENT_ID,
    "user_id" to AUTHOR_ID,
    "article_id" to CONTENT_ID,
    "rating" to 5,
    "title" to REVIEW_TITLE,
    "body" to "Cuerpo de la reseña de integración.",
    "likes_count" to 0,
    "comments_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/**
 * Espera a que el estado del ViewModel cumpla [predicate] y lo devuelve.
 *
 * Los ViewModels trabajan en Dispatchers.Main con llamadas reales a Firestore, así que se espera
 * tiempo real. Por eso los tests usan runBlocking: runTest usa tiempo virtual y su withTimeout
 * vencería sin esperar la respuesta del emulador.
 */
suspend fun <T> StateFlow<T>.awaitState(timeoutMillis: Long = 10_000, predicate: (T) -> Boolean): T =
    withTimeout(timeoutMillis) { first(predicate) }

/**
 * Prepara y limpia el escenario: el usuario 2000 inicia sesión y el usuario 2001 tiene una reseña.
 *
 * Arrange: [create] crea la cuenta en Auth (queda con sesión iniciada, porque los ViewModels
 * resuelven al usuario actual con Firebase.auth) y escribe los documentos en una transacción que
 * falla si algún ID ya está ocupado. Limpieza: [cleanUp] borra solo lo que [create] llegó a crear,
 * incluidos los seguimientos y notificaciones que produzca el test, y restaura el contador de IDs.
 */
class ViewModelTestScenario {
    private val db: FirebaseFirestore = Firebase.firestore
    private val email = "viewer.vm.${System.currentTimeMillis()}@example.com"
    private val password = "123456"
    private val counters = db.collection("counters").document("next_id")
    private var originalCounters: Map<String, Any>? = null
    private var accountCreated = false
    private var dataCreated = false

    suspend fun create() {
        // Detiene la prueba antes de escribir si Firestore no apunta al emulador local.
        assertThat(db.firestoreSettings.host).isEqualTo(EMULATOR_FIRESTORE_HOST)
        Firebase.auth.signOut()
        val account = Firebase.auth.createUserWithEmailAndPassword(email, password).await()
        accountCreated = true
        // Seguir a alguien crea una notificación y avanza este contador; se restaura en cleanUp.
        originalCounters = counters.get().await().data

        val now = Timestamp.now()
        val viewer = db.collection("users").document(VIEWER_ID.toString())
        val author = db.collection("users").document(AUTHOR_ID.toString())
        val category = db.collection("categories").document(CONTENT_ID.toString())
        val product = db.collection("articles").document(CONTENT_ID.toString())
        val review = db.collection("reviews").document(CONTENT_ID.toString())
        val viewerData = generateUser(VIEWER_ID, checkNotNull(account.user).uid, "viewer.vm", null, now)
        // El autor no inicia sesión: su UID solo tiene que ser único.
        val authorData = generateUser(AUTHOR_ID, "uid_vm_author", AUTHOR_USERNAME, AUTHOR_BIOGRAPHY, now)

        db.runTransaction { transaction ->
            listOf(viewer, author, category, product, review).forEach { reference ->
                check(!transaction.get(reference).exists()) { "El ID de prueba ya está ocupado: ${reference.path}" }
            }
            transaction.set(viewer, viewerData)
            transaction.set(author, authorData)
            transaction.set(category, generateCategory(now))
            transaction.set(product, generateProduct(now))
            transaction.set(review, generateReview(now))
        }.await()
        dataCreated = true
    }

    suspend fun cleanUp() {
        // JUnit ejecuta @After aunque falle @Before: nunca se borra fuera del emulador.
        if (db.firestoreSettings.host != EMULATOR_FIRESTORE_HOST) return
        try {
            if (dataCreated) {
                val users = db.collection("users")
                val viewer = users.document(VIEWER_ID.toString())
                val author = users.document(AUTHOR_ID.toString())
                // Borrar un documento no borra sus subcolecciones: se eliminan primero.
                val follows = viewer.collection("follows").get().await().documents
                val followers = author.collection("followers").get().await().documents
                val notifications = db.collection("notifications")
                    .whereIn("user_id", listOf(VIEWER_ID, AUTHOR_ID)).get().await().documents
                db.runBatch { batch ->
                    (follows + followers + notifications).forEach { batch.delete(it.reference) }
                    batch.delete(db.collection("reviews").document(CONTENT_ID.toString()))
                    batch.delete(db.collection("articles").document(CONTENT_ID.toString()))
                    batch.delete(db.collection("categories").document(CONTENT_ID.toString()))
                    batch.delete(viewer)
                    batch.delete(author)
                }.await()
                // Deja el contador como estaba, o lo elimina si no existía antes de la prueba.
                val original = originalCounters
                if (original == null) counters.delete().await() else counters.set(original).await()
            }
            if (accountCreated) Firebase.auth.currentUser?.delete()?.await()
        } finally {
            Firebase.auth.signOut()
        }
    }
}
