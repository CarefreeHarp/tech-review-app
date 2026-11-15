package com.example.devicersapp.ui.screens.product_form

import android.net.Uri
import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.CategoryInfo
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Borrador y validaciones del formulario de producto del administrador, que sirve para agregar un
 * producto, aprobar una solicitud o editar uno existente.
 *
 * @param isEditing Indica que se edita un producto ya guardado en lugar de crear uno.
 * @param releaseDate Fecha escrita en el formato DD / MM / AAAA del campo de fecha.
 * @param suggestedCategory Categoría que escribió el usuario en la solicitud; es solo una pista, porque
 * el catálogo exige elegir una categoría existente.
 * @param imageUrl Foto remota que ya tenía el producto o la solicitud.
 * @param selectedPhoto Foto local elegida ahora; tiene prioridad sobre [imageUrl] y se sube al guardar.
 * @param loadErrorResId Error que impide mostrar el formulario, como no ser administrador.
 * @param saveErrorResId Error del último intento de guardar; el borrador se conserva para reintentar.
 */
data class ProductFormState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val loading: Boolean = true,
    val loaded: Boolean = false,
    val isEditing: Boolean = false,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val description: String = "",
    val releaseDate: String = "",
    val showReleaseDateError: Boolean = false,
    val categories: List<CategoryInfo> = emptyList(),
    val selectedCategoryId: Int? = null,
    val suggestedCategory: String = "",
    val imageUrl: String? = null,
    val selectedPhoto: Uri? = null,
    val canSave: Boolean = false,
    val saving: Boolean = false,
    @param:StringRes val loadErrorResId: Int? = null,
    @param:StringRes val saveErrorResId: Int? = null
)
