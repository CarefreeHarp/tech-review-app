package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.firestore.*
import com.google.firebase.firestore.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Implementa las operaciones de artículos con las rutas y campos de Firestore v9. */
class ProductRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : ProductRemoteDataSource {
    private val articles get() = firestore.collection("articles")

    /** Documento que guarda las secuencias de IDs numéricos de todas las entidades. */
    private val sequence get() = firestore.collection("counters").document("next_id")
    override suspend fun getProducts(): List<ProductInfo> =
        articles.get(Source.SERVER).await().documents.map { it.toProductFirestoreDto().toProductInfo() }

    override suspend fun getProductsPage(beforeId: Int?): List<ProductInfo> {
        var query: Query = articles.orderBy(
            "id",
            Query.Direction.DESCENDING
        )
        if (beforeId != null) query = query.startAfter(beforeId)
        return query.limit(10).get(Source.SERVER).await().documents.map {
            it.toProductFirestoreDto().toProductInfo()
        }
    }

    override fun listenRecentProducts(): Flow<List<ProductInfo>> = callbackFlow {
        val listener = articles.orderBy(
            "id",
            Query.Direction.DESCENDING
        ).limit(10).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null && !snapshot.metadata.isFromCache) {
                runCatching {
                    snapshot.documents.map { it.toProductFirestoreDto().toProductInfo() }
                }.onSuccess { trySend(it) }.onFailure { close(it) }
            }
        }
        awaitClose { listener.remove() }
    }

    /**
     * Convierte el listener de la colección de artículos en un Flow: emite el catálogo al suscribirse
     * y otra vez cada vez que Firestore detecta un artículo agregado, modificado o eliminado.
     */
    override fun listenProducts(): Flow<List<ProductInfo>> = callbackFlow {
        val listener = articles.addSnapshotListener {
            snapshot,
            error ->
            // Un error del listener cierra el flujo; el ViewModel lo recibe en su catch.
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                // Un documento corrupto también cierra el flujo en vez de lanzar la excepción en el hilo principal.
                runCatching { snapshot.documents.map { it.toProductFirestoreDto().toProductInfo() } }
                    .onSuccess { products -> trySend(products) }
                    .onFailure { close(it) }
            }
        }
        // Cuando nadie recolecta el flujo (pantalla destruida o búsqueda reemplazada), se retira el listener.
        awaitClose { listener.remove() }
    }

    override suspend fun getProductById(productId: Int): ProductInfo {
        require(productId > 0)
        return articles.document(productId.toString()).get(Source.SERVER).await().also { snapshot ->
            if (!snapshot.exists()) throw NoSuchElementException("No existe ${snapshot.reference.path}")
        }.toProductFirestoreDto().toProductInfo()
            .copy(stores = getStores(productId))
    }

    override suspend fun getStores(productId: Int): List<ArticleStoreInfo> {
        require(productId > 0)
        return articles.document(productId.toString()).collection("stores").get(Source.SERVER).await().documents
            .map { it.toArticleStoreDto().toArticleStoreInfo() }
    }

    /**
     * Crea el artículo con el siguiente ID numérico, igual que los usuarios y las reseñas. Si viene de una
     * solicitud, también la marca como aprobada: o se guardan el artículo, la solicitud y el contador, o
     * no se guarda ninguno, y una solicitud ya resuelta no puede aprobarse dos veces.
     */
    override suspend fun createProduct(
        draft: ProductDraft,
        approvedRequestId: String?
    ): ProductInfo {
        require(draft.name.isNotBlank() && draft.brandName.isNotBlank())
        require(draft.categoryId > 0 && draft.categoryName.isNotBlank())
        approvedRequestId?.let { require(it.isNotBlank() && '/' !in it) }
        val categoryRef = firestore.collection("categories").document(draft.categoryId.toString())
        val requestRef = approvedRequestId?.let { firestore.collection("product_requests").document(it) }
        val firstProductId = productIdSeed()
        val id = firestore.runTransaction { transaction ->
            // Firestore exige completar todas las lecturas de la transacción antes de la primera escritura.
            check(transaction.get(categoryRef).exists()) { "La categoría no existe." }
            requestRef?.let { reference ->
                val request = transaction.get(reference)
                check(request.exists() && request.getString("status") == ProductRequestStatus.PENDING) {
                    "La solicitud ya fue resuelta."
                }
            }
            var next = transaction.get(sequence).getLong("next_article_id")?.toInt() ?: firstProductId
            check(next > 0)
            while (transaction.get(articles.document(next.toString())).exists()) {
                check(next < Int.MAX_VALUE) { "Se agotaron los IDs de producto." }
                next++
            }
            transaction.set(
                articles.document(next.toString()),
                draft.toProductFirestoreWriteDto().fields(next)
            )
            requestRef?.let { transaction.update(it, "status", ProductRequestStatus.APPROVED) }
            // merge conserva las secuencias de usuarios, reseñas y demás guardadas en este mismo documento.
            transaction.set(
                sequence,
                mapOf("next_article_id" to next.toLong() + 1),
                SetOptions.merge()
            )
            next
        }.await()
        return getProductById(id)
    }

    /** Primer ID disponible cuando counters/next_id aún no tiene la secuencia de artículos. */
    private suspend fun productIdSeed(): Int {
        sequence.get(Source.SERVER).await().getLong("next_article_id")?.let { return it.toInt() }
        val existingIds = articles.get(Source.SERVER).await().documents.mapNotNull { it.getLong("id")?.toInt() }
        return (existingIds.maxOrNull() ?: 0) + 1
    }

    /** Reemplaza los campos editables; no toca el ID, las tiendas, el estado ni la fecha de creación. */
    override suspend fun updateProduct(
        productId: Int,
        draft: ProductDraft
    ): ProductInfo {
        require(productId > 0 && draft.name.isNotBlank() && draft.brandName.isNotBlank())
        require(draft.categoryId > 0 && draft.categoryName.isNotBlank())
        val reference = articles.document(productId.toString())
        val categoryRef = firestore.collection("categories").document(draft.categoryId.toString())
        firestore.runTransaction { transaction ->
            check(transaction.get(reference).exists()) { "El producto no existe." }
            check(transaction.get(categoryRef).exists()) { "La categoría no existe." }
            transaction.update(
                reference,
                draft.toProductFirestoreWriteDto().updateFields()
            )
        }.await()
        return getProductById(productId)
    }

    override suspend fun setProductActive(
        productId: Int,
        isActive: Boolean
    ) {
        require(productId > 0)
        val reference = articles.document(productId.toString())
        firestore.runTransaction { transaction ->
            check(transaction.get(reference).exists()) { "El producto no existe." }
            transaction.update(
                reference,
                mapOf(
                    "is_active" to isActive,
                    "updated_at" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }
}
