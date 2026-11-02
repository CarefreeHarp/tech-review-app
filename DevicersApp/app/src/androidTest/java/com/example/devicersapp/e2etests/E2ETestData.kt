package com.example.devicersapp.e2etests

import com.google.firebase.Timestamp

// Datos del flujo e2e: campos de Firestore y valores conocidos para las comprobaciones de la interfaz.
// Estas funciones solo generan datos; setup los escribe y tearDown elimina los documentos creados.
// Los nombres y las descripciones son deliberadamente fijos: el test los compara con assertTextEquals.
// La fecha se recibe desde setup para que todos los documentos compartan el orden temporal del escenario.

/**
 * Genera un perfil de Firestore para una cuenta que setup ya creó en Firebase Auth local.
 *
 * Usuario 1: ID 1000 y nombre Autor E2E; publica la reseña y el comentario.
 * Usuario 2: ID 1001 y nombre Usuario E2E; inicia sesión y da o retira el like del comentario ajeno.
 * Esta función no crea cuentas de Auth ni guarda contraseñas en Firestore.
 *
 * @param id ID numérico del perfil; debe coincidir con el nombre de su documento en users.
 * @param firebaseUid UID asignado por Auth; permite localizar este perfil después del inicio de sesión.
 * @param email Correo de la cuenta creada para esta ejecución.
 * @param username Nombre visible del usuario dentro de la app.
 * @param createdAt Fecha compartida por los documentos del escenario.
 */
fun generateUser(
    id: Int,
    firebaseUid: String,
    email: String,
    username: String,
    createdAt: Timestamp
): Map<String, Any?> = mapOf(
    "id" to id,
    "firebase_uid" to firebaseUid,
    "email" to email,
    "username" to username,
    // El recorrido no necesita biografía ni foto; el avatar usa el comportamiento compartido de la app.
    "biography" to null,
    "profile_image_url" to null,
    "notifications_last_viewed_at" to null,
    // No se preparan seguidores, seguidos ni reseñas guardadas: no intervienen en este flujo.
    "followers_count" to 0,
    "follows_count" to 0,
    "review_bookmarks_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/**
 * Genera la categoría referenciada por el producto 1, sin categorías adicionales ni jerarquía.
 *
 * @param id ID que el producto recibirá en category_id.
 * @param createdAt Fecha compartida por los documentos del escenario.
 */
fun generateCategory(
    id: Int,
    createdAt: Timestamp
): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to "Celulares E2E",
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/**
 * Genera el producto 1 asociado a la reseña, con nombre, modelo y descripción conocidos.
 *
 * El test abre este producto desde la foto de la reseña y compara esos tres textos en el detalle.
 * No se crean imágenes remotas, tiendas ni especificaciones adicionales porque no forman parte
 * de las verificaciones solicitadas.
 *
 * @param id ID del artículo; debe coincidir con el nombre del documento en articles.
 * @param categoryId ID de la categoría creada para este producto.
 * @param createdAt Fecha compartida por los documentos del escenario.
 */
fun generateProduct(
    id: Int,
    categoryId: Int,
    createdAt: Timestamp
): Map<String, Any?> = mapOf(
    "id" to id,
    "category_id" to categoryId,
    // La app también lee el nombre desnormalizado de la categoría al construir las tarjetas del feed.
    "category_name" to "Celulares E2E",
    "brand_name" to "Marca E2E",
    "name" to "Teléfono E2E",
    "model" to "E2E-01",
    "description" to "Teléfono preparado para comprobar el detalle del producto.",
    "image_url" to null,
    "release_date" to "2026-01-01",
    "specifications" to "{}",
    "stores_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/**
 * Genera la publicación 1 que aparecerá en Home y en Mejores reseñas del producto.
 *
 * Pertenece al usuario 1, por lo que el usuario 2 interactúa con contenido ajeno. setup le asigna
 * una fecha posterior a las reseñas existentes para poder seleccionar el primer botón Ver más.
 *
 * @param id ID de la reseña; debe coincidir con el nombre del documento en reviews.
 * @param userId ID numérico del autor, no su UID de Firebase Auth.
 * @param productId ID del artículo que se abrirá desde la reseña.
 * @param createdAt Fecha que determina la posición de la reseña en el feed.
 */
fun generateReview(
    id: Int,
    userId: Int,
    productId: Int,
    createdAt: Timestamp
): Map<String, Any?> = mapOf(
    "id" to id,
    "user_id" to userId,
    "article_id" to productId,
    "rating" to 4,
    "title" to "Reseña E2E",
    "body" to "Contenido de la publicación E2E.",
    "likes_count" to 0,
    // Este contador corresponde al único comentario que setup creará bajo reviews/{id}/comments.
    "comments_count" to 1,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)

/**
 * Genera el único comentario de la reseña, escrito por el usuario 1 y sin respuestas anidadas.
 *
 * El usuario 2 no tiene un like previo: el contador debe pasar de 0 a 1 al pulsar el corazón,
 * conservar el 1 cuando se reabra la reseña y volver a 0 después del segundo clic.
 * No se generan documentos en la subcolección likes; esos los crea la acción real de la interfaz.
 *
 * @param id ID del comentario; el test lo usa en los tags comment_like_1000 y comment_likes_1000.
 * @param userId ID numérico del autor del comentario.
 * @param createdAt Fecha compartida por los documentos del escenario.
 */
fun generateComment(
    id: Int,
    userId: Int,
    createdAt: Timestamp
): Map<String, Any?> = mapOf(
    "id" to id,
    "user_id" to userId,
    // Estos campos permiten mostrar al autor sin depender de una consulta adicional para su nombre.
    "user_username" to "Autor E2E",
    "user_profile_image_url" to null,
    // Sin padre, aparece como comentario raíz y no requiere expandir respuestas para encontrarlo.
    "parent_comment_id" to null,
    "body" to "Comentario E2E para dar y quitar like.",
    "likes_count" to 0,
    "is_active" to true,
    "created_at" to createdAt,
    "updated_at" to createdAt
)
