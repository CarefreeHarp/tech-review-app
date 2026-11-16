package com.example.devicersapp.ui.utils.review

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.devicersapp.ui.utils.animation.bounceClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.CardHighlightText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Muestra la fila de interacciones de una reseña: reacción, comentarios, compartir y guardar.
 *
 * Las tres primeras acciones se agrupan a la izquierda y la de guardar se separa al extremo
 * derecho, tal como aparece en el feed y en el detalle de una reseña.
 *
 * @param likes Cantidad de reacciones recibidas.
 * @param comments Cantidad de comentarios recibidos.
 * @param modifier Modificador aplicado a la fila.
 * @param isLiked Indica si el usuario autenticado ya dio like; resalta el corazón con el color de like.
 * @param iconSize Tamaño visual de los íconos de interacción.
 * @param countTextStyle Estilo de los conteos de reacciones y comentarios.
 * @param onLikeClick Acción solicitada al dar o quitar el like de la reseña.
 * @param onCommentClick Acción solicitada al comentar la reseña.
 * @param onSendClick Acción solicitada al compartir la reseña.
 * @param onSaveClick Acción solicitada al guardar la reseña.
 * @param dislikes Cantidad de dislikes; si es nula, el botón de dislike no se muestra.
 * @param isDisliked Indica si el usuario autenticado ya dio dislike.
 * @param onDislikeClick Acción solicitada al dar o quitar el dislike de la reseña.
 */
@Composable
fun ReviewActionsRow(
    likes: Int,
    comments: Int,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    isSaved: Boolean = false, // <- NUEVO: para saber si está guardada
    iconSize: Dp = 19.dp,
    countTextStyle: TextStyle = CardHighlightText,
    onLikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onSendClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    // La acción aparece cuando la pantalla dispone del estado de dislikes.
    dislikes: Int? = null,
    isDisliked: Boolean = false,
    onDislikeClick: () -> Unit = {},
    hideLikeCounts: Boolean = false,
    onSuperlikeClick: (() -> Unit)? = null,
    superlikeCount: Int = 0,
    isSuperliked: Boolean = false
) {
    val colors = LocalDevicersColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onSuperlikeClick != null) {
            ReviewAction(
                iconResId = R.drawable.rating_star,
                contentDescriptionResId = R.string.superlike_title,
                count = superlikeCount,
                // El PNG de la estrella tiene margen transparente; lo compensamos visualmente.
                iconSize = iconSize * (80f / 68f),
                countTextStyle = countTextStyle,
                tint = if (isSuperliked) colors.likeBadge else colors.textSecondary,
                onClick = onSuperlikeClick
            )
            Spacer(modifier = Modifier.width(22.dp))
        }
        ReviewAction(
            iconResId = R.drawable.like_icon,
            contentDescriptionResId =
                if (isLiked) R.string.review_action_unlike
                else R.string.review_action_like,

            // Oculta únicamente el contador.
            // El número real de likes se conserva.
            count = if (hideLikeCounts) null else likes,

            iconSize = iconSize,
            countTextStyle = countTextStyle,
            tint = if (isLiked) colors.likeBadge
            else colors.textSecondary,
            onClick = onLikeClick
        )
        if (dislikes != null) {
            Spacer(modifier = Modifier.width(22.dp))
            ReviewAction(
                iconResId = R.drawable.dislike_icon,
                contentDescriptionResId = if (isDisliked) R.string.review_action_undislike else R.string.review_action_dislike,
                count = dislikes,
                iconSize = iconSize,
                countTextStyle = countTextStyle,
                tint = if (isDisliked) colors.primaryText else colors.textSecondary,
                onClick = onDislikeClick
            )
        }

        Spacer(modifier = Modifier.width(22.dp))
        ReviewAction(
            iconResId = R.drawable.comment_icon,
            contentDescriptionResId = R.string.review_action_comment,
            count = comments,
            iconSize = iconSize,
            countTextStyle = countTextStyle,
            // Comentar abre el detalle de la reseña: se espera a que el rebote se vea.
            waitForBounce = true,
            onClick = onCommentClick
        )
        Spacer(modifier = Modifier.width(22.dp))
        ReviewAction(
            iconResId = R.drawable.send_icon,
            contentDescriptionResId = R.string.review_action_send,
            iconSize = iconSize,
            onClick = onSendClick
        )

        // Empuja la acción de guardar al extremo derecho
        Spacer(modifier = Modifier.weight(1f))

        ReviewAction(
            iconResId = R.drawable.bookmark_icon,
            contentDescriptionResId = R.string.review_action_save, // Si no existe en strings.xml, usa R.string.review_action_send temporalmente
            iconSize = iconSize,
            tint = if (isSaved) colors.primary else colors.textSecondary,
            onClick = onSaveClick
        )
    }
}

/**
 * Muestra una acción de la reseña con su ícono y, cuando corresponde, su conteo.
 *
 * @param iconResId Recurso del ícono de la acción.
 * @param contentDescriptionResId Recurso de texto usado como descripción accesible.
 * @param modifier Modificador aplicado a la acción.
 * @param count Cantidad acumulada de la acción, o `null` cuando la acción no acumula.
 * @param iconSize Tamaño visual del ícono de la acción.
 * @param countTextStyle Estilo del conteo cuando la acción lo muestra.
 * @param tint Color del ícono; por defecto usa el color secundario de la paleta activa.
 * @param waitForBounce Retrasa la acción hasta que se vea el rebote; para acciones que cambian de pantalla.
 * @param onClick Acción solicitada al pulsar el ícono.
 */
@Composable
fun ReviewAction(
    @DrawableRes iconResId: Int,
    @StringRes contentDescriptionResId: Int,
    modifier: Modifier = Modifier,
    count: Int? = null,
    iconSize: Dp = 19.dp,
    countTextStyle: TextStyle = CardHighlightText,
    tint: Color = LocalDevicersColors.current.textSecondary,
    waitForBounce: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    Row(
        // El rebote sustituye al resaltado gris: el ícono y su conteo se hunden y regresan al tocarlos.
        modifier = modifier.bounceClickable(waitForBounce = waitForBounce, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = stringResource(contentDescriptionResId),
            modifier = Modifier.size(iconSize),
            tint = tint
        )
        if (count != null) {
            // Los conteos van en negrita porque son el dato que el lector compara entre reseñas.
            Text(
                text = count.toString(),
                color = colors.textPrimary,
                style = countTextStyle
            )
        }
    }
}

/** Muestra una vista previa de la fila completa de interacciones. */
@Composable
@Preview(showBackground = true)
fun ReviewActionsRowPreview() {
    DevicersAppTheme {
        ReviewActionsRow(
            likes = 128,
            comments = 18,
            isLiked = true
        )
    }
}

/** Muestra una vista previa de una acción de reseña con conteo. */
@Composable
@Preview(showBackground = true)
fun ReviewActionPreview() {
    DevicersAppTheme {
        ReviewAction(
            iconResId = R.drawable.like_icon,
            contentDescriptionResId = R.string.review_action_like,
            count = 128
        )
    }
}
