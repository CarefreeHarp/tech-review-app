package com.example.devicersapp.e2etests

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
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
 * Prueba el registro de un usuario nuevo: contraseña inválida, registro correcto,
 * consulta del producto y comprobación del like de un comentario después de reabrir la reseña.
 *
 * Arrange: [setup] crea una cuenta autora y el contenido mínimo en los emuladores locales de Firebase.
 * Act y Assert: el test realiza las acciones desde la interfaz y comprueba sus resultados visibles.
 * Limpieza: [tearDown] elimina únicamente las cuentas y documentos preparados por esta ejecución.
 */
@HiltAndroidTest
class NewUserRegistrationAndCommentLikeE2ETest {

    // Hilt debe preparar el contenedor de dependencias antes de que Compose abra MainActivity.
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // La regla abre y cierra la actividad automáticamente; JUnit ejecuta @Before después de abrirla.
    // HiltTestRunner ya conecta Firebase al entorno local antes de que la actividad pueda usarlo.
    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var authRepository: AuthRepository

    // Los correos cambian en cada ejecución para no chocar con cuentas que dejó un intento interrumpido.
    private val testUserEmail = "e2e.${System.currentTimeMillis()}@example.com"
    private val authorEmail = "author.${System.currentTimeMillis()}@example.com"

    // Las colecciones tienen IDs independientes: autor, categoría, producto, reseña y comentario usan 1000.
    // El perfil de la cuenta registrada por la interfaz recibe un ID asignado por la aplicación.
    private val testDataId = 1000

    // Cada marca se activa después de confirmar la creación correspondiente. Así @After puede limpiar
    // una preparación incompleta sin borrar documentos ajenos si, por ejemplo, el ID 1000 estaba ocupado.
    private var authorAccountCreated = false
    private var flowDataCreated = false
    private lateinit var authorAuth: FirebaseAuth

    /**
     * Prepara el entorno local, las cuentas y los documentos necesarios para recorrer la interfaz.
     *
     * El autor publica la reseña y el comentario; el usuario nuevo se crea desde la interfaz y reacciona.
     * La cuenta nueva no se prepara aquí para que el recorrido compruebe el registro real.
     * La sesión principal permanece cerrada y la preparación termina con la espera solicitada de 3 segundos.
     */
    @Before
    fun setup() = runTest {
        hiltRule.inject()
        // 10.0.2.2 permite que el emulador Android acceda a los servicios del computador anfitrión.
        // Firestore puede estar inicializado por la actividad: solo se reconfigura si su host es distinto.
        try {
            Firebase.auth.useEmulator(
                "10.0.2.2",
                9099
            )
            if (Firebase.firestore.firestoreSettings.host != "10.0.2.2:8080") {
                Firebase.firestore.useEmulator(
                    "10.0.2.2",
                    8080
                )
            }
            Firebase.storage.useEmulator(
                "10.0.2.2",
                9199
            )
        } catch (exception: Exception) {
            // No se oculta un error de configuración: crear datos con un destino incierto debe fallar.
            throw AssertionError(
                "No se pudieron configurar los emuladores locales de Firebase.",
                exception
            )
        }
        // Detiene la preparación antes de crear la cuenta si el destino no es el entorno local.
        assertThat(BackendConfig.USE_FIRESTORE).isTrue()
        assertThat(Firebase.firestore.firestoreSettings.host).isEqualTo("10.0.2.2:8080")
        authRepository.signOut().getOrThrow()

        // Usuario 1: autor de la publicación y del comentario, con perfil 1000.
        // Usa un cliente secundario local: crear al autor no inicia sesión en la interfaz que se prueba.
        // Comparte el proyecto y sus datos, pero mantiene una sesión de Auth independiente de la app.
        // Se reutiliza si ya existe en el proceso, porque tearDown no lo elimina.
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val authorApp = FirebaseApp.getApps(targetContext).firstOrNull { it.name == "e2e-author" }
            ?: FirebaseApp.initializeApp(
                targetContext,
                FirebaseApp.getInstance().options,
                "e2e-author"
            )
        authorAuth = FirebaseAuth.getInstance(authorApp)
        authorAuth.useEmulator(
            "10.0.2.2",
            9099
        )
        val authorAccount = authorAuth.createUserWithEmailAndPassword(
            authorEmail,
            "123456"
        ).await()
        authorAccountCreated = true

        // Este Firestore usa la sesión del cliente secundario para cumplir las reglas locales.
        // Se comprueba también su host, porque es una instancia distinta de Firebase.firestore.
        val db = FirebaseFirestore.getInstance(authorApp)
        // Una instancia reutilizada ya apunta al emulador y no admite configurarse otra vez.
        if (db.firestoreSettings.host != "10.0.2.2:8080") {
            db.useEmulator(
                "10.0.2.2",
                8080
            )
        }
        assertThat(db.firestoreSettings.host).isEqualTo("10.0.2.2:8080")
        // Definir referencias todavía no crea documentos: todas las escrituras se harán en la transacción.
        val author = db.collection("users").document(testDataId.toString())
        val category = db.collection("categories").document(testDataId.toString())
        val product = db.collection("articles").document(testDataId.toString())
        val review = db.collection("reviews").document(testDataId.toString())
        val comment = review.collection("comments").document(testDataId.toString())

        // El feed ordena por fecha descendente: esta reseña será la primera entre los datos existentes.
        val latestReview = db.collection("reviews").orderBy(
            "created_at",
            Query.Direction.DESCENDING
        )
            .limit(1).get().await().documents.firstOrNull()?.getTimestamp("created_at")
        val now = Timestamp(
            Date(
                maxOf(
                    System.currentTimeMillis(),
                    (latestReview?.toDate()?.time ?: 0) + 1
                )
            )
        )
        // Los generadores de E2ETestData solo construyen los campos; aquí se asignan los UID reales de Auth.
        // El perfil de Firestore es necesario para que la app resuelva el usuario después del acceso.
        val authorData = generateUser(
            testDataId,
            checkNotNull(authorAccount.user).uid,
            authorEmail,
            "Autor E2E",
            now
        )
        // Categoría y producto: proporcionan los datos que se comprobarán en la pantalla de detalle.
        val categoryData = generateCategory(
            testDataId,
            now
        )
        val productData = generateProduct(
            testDataId,
            testDataId,
            now
        )
        // La reseña pertenece al autor 1000 y al producto 1000; el único comentario también es del autor.
        val reviewData = generateReview(
            testDataId,
            testDataId,
            testDataId,
            now
        )
        val commentData = generateComment(
            testDataId,
            testDataId,
            now
        )

        db.runTransaction { transaction ->
            // Verifica todos los IDs antes de escribir: nunca reemplaza datos previos del emulador.
            listOf(
                author,
                category,
                product,
                review,
                comment
            ).forEach { reference ->
                check(!transaction.get(reference).exists()) { "El ID de prueba ya está ocupado: ${reference.path}" }
            }
            transaction.set(
                author,
                authorData
            )
            transaction.set(
                category,
                categoryData
            )
            transaction.set(
                product,
                productData
            )
            transaction.set(
                review,
                reviewData
            )
            transaction.set(
                comment,
                commentData
            )
        }.await()
        // La transacción confirma todos los documentos juntos; solo entonces pueden borrarse en la limpieza.
        flowDataCreated = true

        // El usuario nuevo todavía no ha dado like al comentario: el recorrido esperado es 0 → 1 → 0.
        // Evita que el diálogo del sistema interrumpa la interacción con el formulario.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
        // Espera fija solicitada para dar tiempo a que termine la bienvenida antes de comenzar las acciones.
        Thread.sleep(3_000)
    }

    /**
     * Recorre Acceso → Registro → Home → Reseña → Producto → Mejores reseñas → Comentario.
     *
     * Comprueba el aviso por contraseña corta y los valores conocidos del producto preparado.
     * El comentario empieza con 0 likes, sube a 1 y debe conservar ese 1 al volver a abrir la reseña.
     * El segundo clic retira el like y deja nuevamente el contador en 0.
     * Las esperas consultan los nodos de Compose y fallan si la condición no se cumple en 5 segundos.
     * Después de las acciones se pausa medio segundo para observar el recorrido en el dispositivo.
     */
    @Test
    fun newUser_registersAfterCorrectingPassword_checksProduct_andAddsAndRemovesCommentLike() {
        // La cuenta todavía no existe: la navegación comienza en Acceso y abre el formulario de registro.
        composeRule.onNodeWithTag("access_create_account").performScrollTo().performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("register_username").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("register_username").performTextInput("Usuario E2E")
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_email").performScrollTo().performTextInput(testUserEmail)
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_email").assertTextContains(
            testUserEmail,
            substring = true
        )
        composeRule.onNodeWithTag("register_password").performScrollTo().performTextInput("1234")
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_confirmation").performScrollTo().performTextInput("1234")
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_submit").performScrollTo().performClick()
        Thread.sleep(500)
        // La validación local rechaza cuatro caracteres antes de crear la cuenta en Firebase Auth.
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("register_password_error").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("register_password_error").performScrollTo().assertIsDisplayed()
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_password_error")
            .assertTextEquals(composeRule.activity.getString(R.string.register_validation_password))


        // Se reemplazan ambos campos para que la confirmación coincida con la contraseña válida.
        composeRule.onNodeWithTag("register_password").performScrollTo().performTextReplacement("123456")
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_confirmation").performScrollTo().performTextReplacement("123456")
        Thread.sleep(500)
        composeRule.onNodeWithTag("register_submit").performScrollTo().performClick()
        Thread.sleep(500)
        // Se espera al contenido del feed, no solo al contenedor de Home, que puede seguir cargando.
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("feed_review_more").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        // [0] selecciona el primer Ver más. La fecha preparada en setup sitúa nuestra reseña primero.
        composeRule.onAllNodesWithTag("feed_review_more")[0].performScrollTo().performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("review_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("review_screen").assertIsDisplayed()


        // 3. Producto. La foto se encuentra por su descripción de accesibilidad, sin añadirle un testTag.
        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.rate_product_image_description)
        ).performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("product_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("product_screen").assertIsDisplayed()
        // Se verifica información real del producto E2E, no solamente que se haya abierto una pantalla.
        // Los valores esperados coinciden con los generados en E2ETestData.
        composeRule.onNodeWithTag("product_name").assertTextEquals("Teléfono E2E")
        composeRule.onNodeWithTag("product_model").assertTextEquals("E2E-01")
        composeRule.onNodeWithTag("product_description").performScrollTo()
            .assertTextEquals("Teléfono preparado para comprobar el detalle del producto.")
        Thread.sleep(500)


        // 4. Primer like. Mejores reseñas está dentro de una lista perezosa: se desplaza el contenedor
        // hasta que componga el botón, incluso si ese elemento todavía no existe en el árbol visible.
        composeRule.onNodeWithTag("product_reviews").performScrollToNode(hasTestTag("product_review_more"))
        Thread.sleep(500)
        composeRule.onAllNodesWithTag("product_review_more")[0].performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("review_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("review_comments").performScrollToNode(hasTestTag("comment_like_1000"))
        Thread.sleep(500)
        // El sufijo 1000 identifica el comentario preparado, evitando confundir su contador con el de la reseña.
        // La comprobación inicial de 0 permite detectar datos residuales antes de dar el like.
        composeRule.onNodeWithTag("comment_likes_1000").assertIsDisplayed().assertTextEquals("0")
        composeRule.onNodeWithTag("comment_like_1000").performClick()
        Thread.sleep(500)
        // La UI cambia el contador de forma optimista. Se espera además a que el botón vuelva a estar
        // habilitado: así la operación terminó antes de navegar. El assert detectará si falló y se revirtió.
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("comment_like_1000").filter(isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("comment_likes_1000").assertTextEquals("1")


        // 5. Persistencia. Volver lleva al producto que está justo debajo de esta reseña en la navegación.
        // Se usa la descripción de accesibilidad del botón de regreso, como lo identifica un lector de pantalla.
        composeRule.onNodeWithContentDescription(composeRule.activity.getString(R.string.top_bar_back)).performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("product_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("product_reviews").performScrollToNode(hasTestTag("product_review_more"))
        Thread.sleep(500)
        composeRule.onAllNodesWithTag("product_review_more")[0].performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("review_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("review_comments").performScrollToNode(hasTestTag("comment_like_1000"))
        Thread.sleep(500)
        // Este 1 se comprueba después de reabrir y recargar la reseña: no basta con el cambio visual inicial.
        composeRule.onNodeWithTag("comment_likes_1000").assertTextEquals("1")


        // 6. Retirar el like. Se pulsa el mismo corazón y se espera que termine la operación remota.
        composeRule.onNodeWithTag("comment_like_1000").performClick()
        Thread.sleep(500)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("comment_like_1000").filter(isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("comment_likes_1000").assertTextEquals("0")
    }

    /**
     * Limpia solo los datos pertenecientes a esta ejecución, aunque haya fallado una acción o un assert.
     *
     * Verifica de nuevo ambos destinos de Firestore antes de operar. Las marcas de creación impiden
     * eliminar cuentas o documentos que setup no haya creado. Las cuentas de Auth y los perfiles de
     * Firestore se borran por separado porque eliminar uno no elimina automáticamente el otro.
     */
    @After
    fun tearDown() = runTest {
        // JUnit también ejecuta @After cuando falla @Before: se vuelve a verificar el destino local.
        if (Firebase.firestore.firestoreSettings.host != "10.0.2.2:8080" || !authorAccountCreated) {
            return@runTest
        }
        val db = FirebaseFirestore.getInstance(authorAuth.app)
        // También se protege la instancia secundaria, que es la utilizada para borrar los documentos.
        if (db.firestoreSettings.host != "10.0.2.2:8080") return@runTest
        try {
            // La cuenta solo se elimina si la sesión de la app corresponde al correo único de esta ejecución.
            // Esto también cubre un fallo después de crear Auth y antes de terminar de crear el perfil.
            val registeredUser = Firebase.auth.currentUser?.takeIf { it.email == testUserEmail }
            val registeredUid = registeredUser?.uid
            // Recupera la sesión del autor para limpiar los documentos y eliminar después su cuenta.
            val authorAccount = authorAuth.signInWithEmailAndPassword(
                authorEmail,
                "123456"
            ).await()
            if (flowDataCreated) {
                val review = db.collection("reviews").document(testDataId.toString())
                val comment = review.collection("comments").document(testDataId.toString())
                val likes = comment.collection("likes").get().await()
                // Un like a contenido ajeno puede crear una notificación; se buscan solo las de esta reseña.
                val notifications = db.collection("notifications").whereEqualTo(
                    "review_id",
                    testDataId
                ).get().await()
                // Borrar un padre no borra sus subcolecciones: se incluyen explícitamente los likes.
                db.runBatch { batch ->
                    likes.documents.forEach { batch.delete(it.reference) }
                    notifications.documents.forEach { batch.delete(it.reference) }
                    batch.delete(comment)
                    batch.delete(review)
                    batch.delete(db.collection("articles").document(testDataId.toString()))
                    batch.delete(db.collection("categories").document(testDataId.toString()))
                    batch.delete(db.collection("users").document(testDataId.toString()))
                }.await()
            }
            if (registeredUser != null && registeredUid != null) {
                // El perfil se busca por UID, ya que la aplicación asigna el ID numérico al registrarse.
                // Solo se elimina el documento vinculado a la cuenta creada por este recorrido.
                val profiles = Firebase.firestore.collection("users").whereEqualTo(
                    "firebase_uid",
                    registeredUid
                ).get().await()
                profiles.documents.forEach { profile -> profile.reference.delete().await() }
                registeredUser.delete().await()
            }
            checkNotNull(authorAccount.user).delete().await()
        } finally {
            // Se ejecuta incluso si falla la limpieza. Cierra la sesión del cliente secundario y de la app para
            // no dejar al siguiente test autenticado con una cuenta que acaba de eliminarse. El cliente no se
            // elimina: borrar una app que usó el emulador de Auth hace fallar los useEmulator posteriores
            // del mismo proceso con "FirebaseApp was deleted".
            authorAuth.signOut()
            authRepository.signOut().getOrThrow()
        }
    }
}
