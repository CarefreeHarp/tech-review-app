package com.example.devicersapp.e2etests

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.example.devicersapp.MainActivity
import com.example.devicersapp.R
import com.example.devicersapp.data.config.BackendConfig
import com.example.devicersapp.data.repository.AuthRepository
import com.google.common.truth.Truth.assertThat
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Prueba el recorrido de un usuario registrado que sigue a otro: inicia sesión, abre el perfil del
 * autor, comprueba sus datos, lo sigue, comprueba que aumentan sus seguidores y encuentra su
 * publicación en la pestaña Siguiendo de Home.
 *
 * Arrange: [setup] crea la cuenta del usuario, su perfil, el perfil del autor y una reseña del autor
 * en los emuladores locales de Firebase. El usuario no sigue a nadie al empezar.
 * Act y Assert: el test realiza las acciones desde la interfaz y comprueba sus resultados visibles.
 * Limpieza: [tearDown] elimina solo la cuenta y los documentos de esta ejecución, incluido el
 * seguimiento y su notificación, y restaura el contador de IDs.
 */
@HiltAndroidTest
class ExistingUserFollowsAuthorE2ETest {

    // Hilt debe preparar el contenedor de dependencias antes de que Compose abra MainActivity.
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // HiltTestRunner ya conectó Firebase al entorno local antes de abrir la actividad.
    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var authRepository: AuthRepository

    // El correo cambia en cada ejecución para no chocar con una cuenta de un intento interrumpido.
    private val testUserEmail = "follow.e2e.${System.currentTimeMillis()}@example.com"
    private val password = "123456"
    // IDs 3000+: no chocan con faker, con los tests de repositorio (1000+), con la otra e2e
    // (1000 y 1001) ni con los tests de integración de ViewModel (2000+).
    // El autor, la categoría, el producto y la reseña usan 3000 (colecciones distintas).
    private val authorId = 3000
    private val testUserId = 3001
    private val authorUsername = "autor.seguido.e2e"
    private val authorBiography = "Autor preparado para la prueba de seguimiento."
    private var accountCreated = false
    private var flowDataCreated = false
    private var originalCounters: Map<String, Any>? = null
    private lateinit var setupAuth: FirebaseAuth

    /**
     * Prepara el escenario con un cliente secundario de Firebase, para que la interfaz siga sin
     * sesión y el test pueda comprobar el inicio de sesión real.
     */
    @Before
    fun setup() = runTest {
        hiltRule.inject()
        // Detiene la preparación antes de crear datos si el destino no es el entorno local.
        try {
            Firebase.auth.useEmulator("10.0.2.2", 9099)
            if (Firebase.firestore.firestoreSettings.host != "10.0.2.2:8080") {
                Firebase.firestore.useEmulator("10.0.2.2", 8080)
            }
            Firebase.storage.useEmulator("10.0.2.2", 9199)
        } catch (exception: Exception) {
            throw AssertionError("No se pudieron configurar los emuladores locales de Firebase.", exception)
        }
        assertThat(BackendConfig.USE_FIRESTORE).isTrue()
        assertThat(Firebase.firestore.firestoreSettings.host).isEqualTo("10.0.2.2:8080")
        authRepository.signOut().getOrThrow()

        // Cliente secundario: crear la cuenta aquí no inicia sesión en la app que se prueba.
        // Se reutiliza si ya existe en el proceso, porque tearDown no lo elimina.
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val setupApp = FirebaseApp.getApps(targetContext).firstOrNull { it.name == "e2e-follow-setup" }
            ?: FirebaseApp.initializeApp(targetContext, FirebaseApp.getInstance().options, "e2e-follow-setup")
        setupAuth = FirebaseAuth.getInstance(setupApp)
        setupAuth.useEmulator("10.0.2.2", 9099)
        val testAccount = setupAuth.createUserWithEmailAndPassword(testUserEmail, password).await()
        accountCreated = true

        val db = FirebaseFirestore.getInstance(setupApp)
        // Una instancia reutilizada ya apunta al emulador y no admite configurarse otra vez.
        if (db.firestoreSettings.host != "10.0.2.2:8080") db.useEmulator("10.0.2.2", 8080)
        assertThat(db.firestoreSettings.host).isEqualTo("10.0.2.2:8080")
        // Seguir a alguien crea una notificación y avanza este contador; tearDown lo restaura.
        val counters = db.collection("counters").document("next_id")
        originalCounters = counters.get().await().data

        val author = db.collection("users").document(authorId.toString())
        val testUser = db.collection("users").document(testUserId.toString())
        val category = db.collection("categories").document(authorId.toString())
        val product = db.collection("articles").document(authorId.toString())
        val review = db.collection("reviews").document(authorId.toString())

        // Para ti ordena por fecha descendente: esta reseña queda primera entre los datos existentes.
        val latestReview = db.collection("reviews").orderBy("created_at", Query.Direction.DESCENDING)
            .limit(1).get().await().documents.firstOrNull()?.getTimestamp("created_at")
        val now = Timestamp(Date(maxOf(System.currentTimeMillis(), (latestReview?.toDate()?.time ?: 0) + 1)))

        // El autor no inicia sesión: no necesita cuenta de Auth, solo un UID único en su perfil.
        // Se añade una biografía conocida para comprobar la información del perfil.
        val authorData = generateUser(authorId, "uid_follow_e2e_author", "$authorUsername@example.com", authorUsername, now) +
            ("biography" to authorBiography)
        val testUserData = generateUser(testUserId, checkNotNull(testAccount.user).uid, testUserEmail, "Seguidor E2E", now)
        val categoryData = generateCategory(authorId, now)
        val productData = generateProduct(authorId, authorId, now)
        // La reseña es del autor; no tiene comentarios en este escenario.
        val reviewData = generateReview(authorId, authorId, authorId, now) + ("comments_count" to 0)

        db.runTransaction { transaction ->
            // Verifica todos los IDs antes de escribir: nunca reemplaza datos previos del emulador.
            listOf(author, testUser, category, product, review).forEach { reference ->
                check(!transaction.get(reference).exists()) { "El ID de prueba ya está ocupado: ${reference.path}" }
            }
            transaction.set(author, authorData)
            transaction.set(testUser, testUserData)
            transaction.set(category, categoryData)
            transaction.set(product, productData)
            transaction.set(review, reviewData)
        }.await()
        flowDataCreated = true

        // Evita que el diálogo de notificaciones interrumpa el formulario.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
        // Igual que la primera e2e: da tiempo a que termine la bienvenida antes de actuar.
        Thread.sleep(3_000)
    }

    /**
     * Recorre Acceso → Home (Para ti) → Perfil del autor → Seguir → Home (Siguiendo).
     *
     * Las esperas consultan los nodos de Compose y fallan si la condición no se cumple en 5 segundos.
     * Las pausas de 500 ms solo permiten observar el recorrido en el dispositivo.
     */
    @Test
    fun existingUser_followsAuthor_followersIncrease_andAuthorAppearsInFollowingFeed() {
        val authorHandle = "@$authorUsername"

        // 1. Inicio de sesión con la cuenta existente.
        composeRule.onNodeWithTag("access_email_field").performTextInput(testUserEmail)
        composeRule.onNodeWithTag("access_email_field").assertTextContains(testUserEmail, substring = true)
        composeRule.onNodeWithTag("access_password_field").performTextInput(password)
        Thread.sleep(500)
        composeRule.onNodeWithTag("access_sign_in").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("feed_review_author").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        Thread.sleep(500)


        // 2. Perfil del autor. La fecha preparada en setup pone su reseña primera en Para ti.
        val firstAuthor = composeRule.onAllNodesWithTag("feed_review_author")[0]
        firstAuthor.assertTextEquals(authorHandle)
        firstAuthor.performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("profile_followers_count", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("profile_screen").assertIsDisplayed()
        // La información corresponde al usuario sembrado, no solo a que se abrió una pantalla.
        // Las estadísticas de seguidores son clicables y fusionan su número con la etiqueta; con
        // useUnmergedTree se lee solo el número del nodo etiquetado.
        composeRule.onNodeWithTag("profile_username").assertTextEquals(authorHandle)
        composeRule.onNodeWithTag("profile_biography").assertTextEquals(authorBiography)
        composeRule.onNodeWithTag("profile_reviews_count", useUnmergedTree = true).assertTextEquals("1")
        // El usuario no sigue a nadie: el autor empieza con 0 seguidores y el botón ofrece Seguir.
        composeRule.onNodeWithTag("profile_followers_count", useUnmergedTree = true).assertTextEquals("0")
        composeRule.onNodeWithTag("profile_action_button")
            .assertTextEquals(composeRule.activity.getString(R.string.profile_follow))
        Thread.sleep(500)


        // 3. Seguir. El botón se deshabilita mientras se guarda; se espera a que vuelva a habilitarse
        // para comprobar el valor confirmado por Firestore y no solo el cambio optimista.
        composeRule.onNodeWithTag("profile_action_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("profile_action_button").filter(isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("profile_followers_count", useUnmergedTree = true).assertTextEquals("1")
        composeRule.onNodeWithTag("profile_action_button").assertIsEnabled()
            .assertTextEquals(composeRule.activity.getString(R.string.activity_following))
        Thread.sleep(500)


        // 4. Volver a Home: el perfil se abrió desde Home, así que Atrás regresa al feed.
        Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("home_tab_following").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        Thread.sleep(500)


        // 5. Siguiendo. Debe aparecer al menos una publicación del autor recién seguido.
        composeRule.onNodeWithTag("home_tab_following").performClick()
        composeRule.onNodeWithTag("home_tab_following").assertIsSelected()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("feed_review_author").filter(hasText(authorHandle))
                .fetchSemanticsNodes().isNotEmpty()
        }
        val authorPosts = composeRule.onAllNodesWithTag("feed_review_author").filter(hasText(authorHandle))
        assertThat(authorPosts.fetchSemanticsNodes()).isNotEmpty()
        authorPosts[0].assertIsDisplayed()
        Thread.sleep(500)
    }

    /**
     * Limpia solo los datos de esta ejecución, aunque haya fallado una acción o un assert.
     * Las marcas de creación impiden borrar documentos que setup no haya creado.
     */
    @After
    fun tearDown() = runTest {
        // JUnit también ejecuta @After cuando falla @Before: se vuelve a verificar el destino local.
        if (Firebase.firestore.firestoreSettings.host != "10.0.2.2:8080" || !accountCreated) {
            return@runTest
        }
        val db = FirebaseFirestore.getInstance(setupAuth.app)
        if (db.firestoreSettings.host != "10.0.2.2:8080") return@runTest
        try {
            // Recupera la sesión del cliente secundario para cumplir las reglas locales.
            val account = setupAuth.signInWithEmailAndPassword(testUserEmail, password).await()
            if (flowDataCreated) {
                val users = db.collection("users")
                val author = users.document(authorId.toString())
                val testUser = users.document(testUserId.toString())
                // Borrar un documento no borra sus subcolecciones: se incluyen los dos lados del
                // seguimiento y la notificación que recibió el autor.
                val follows = testUser.collection("follows").get().await().documents
                val followers = author.collection("followers").get().await().documents
                val notifications = db.collection("notifications")
                    .whereIn("user_id", listOf(authorId, testUserId)).get().await().documents
                db.runBatch { batch ->
                    (follows + followers + notifications).forEach { batch.delete(it.reference) }
                    batch.delete(db.collection("reviews").document(authorId.toString()))
                    batch.delete(db.collection("articles").document(authorId.toString()))
                    batch.delete(db.collection("categories").document(authorId.toString()))
                    batch.delete(author)
                    batch.delete(testUser)
                }.await()
                // Deja el contador de IDs como estaba, o lo elimina si no existía.
                val counters = db.collection("counters").document("next_id")
                val original = originalCounters
                if (original == null) counters.delete().await() else counters.set(original).await()
            }
            checkNotNull(account.user).delete().await()
        } finally {
            // Cierra la sesión del cliente secundario y de la app para el siguiente test. El cliente no se
            // elimina: borrar una app que usó el emulador de Auth hace fallar los useEmulator posteriores
            // del mismo proceso con "FirebaseApp was deleted".
            setupAuth.signOut()
            authRepository.signOut().getOrThrow()
        }
    }
}
