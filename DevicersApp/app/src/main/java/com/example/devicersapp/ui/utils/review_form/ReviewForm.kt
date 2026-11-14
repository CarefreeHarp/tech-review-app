package com.example.devicersapp.ui.utils.review_form

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.form.FormError

/**
 * Muestra el formulario de una calificación y comunica cada cambio a su propietario.
 *
 * @param title Título de la reseña.
 * @param onTitleChange Acción al cambiar el título.
 * @param experience Texto de la experiencia.
 * @param onExperienceChange Acción al cambiar la experiencia.
 * @param advantage Ventaja escrita por la persona usuaria.
 * @param onAdvantageChange Acción al cambiar la ventaja.
 * @param disadvantage Desventaja escrita por la persona usuaria.
 * @param onDisadvantageChange Acción al cambiar la desventaja.
 * @param onPublishClick Acción solicitada al publicar.
 * @param enabled Deshabilita los campos y el envío mientras hay una operación pendiente.
 * @param submitLabelResId Texto del botón para publicar o guardar cambios.
 * @param experienceMaxLength Límite opcional; la edición conserva cuerpos existentes completos.
 * @param onImproveClick Pide mejorar la redacción con IA; si es nulo, el botón no se muestra.
 * @param improving Indica que la mejora está en curso.
 * @param onUndoImproveClick Devuelve el texto anterior a la mejora; si es nulo, no se ofrece.
 * @param submissionErrorResId Aviso que se muestra inmediatamente encima del botón de envío.
 * @param useSharedSubmissionError Indica si el aviso usa el estilo compartido de errores.
 * @param modifier Modificador aplicado al formulario.
 */
@Composable
fun ReviewForm(
    title: String,
    onTitleChange: (String) -> Unit,
    experience: String,
    onExperienceChange: (String) -> Unit,
    advantage: String,
    onAdvantageChange: (String) -> Unit,
    disadvantage: String,
    onDisadvantageChange: (String) -> Unit,
    onPublishClick: () -> Unit,
    enabled: Boolean = true,
    @StringRes submitLabelResId: Int = R.string.rate_product_publish,
    experienceMaxLength: Int? = 500,
    onImproveClick: (() -> Unit)? = null,
    improving: Boolean = false,
    onUndoImproveClick: (() -> Unit)? = null,
    @StringRes submissionErrorResId: Int? = null,
    useSharedSubmissionError: Boolean = false,
    validationRatingMissing: Boolean = false,
    validationExperienceMissing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier.fillMaxWidth()
    ) {

        Text(
            text = stringResource(R.string.rate_product_review_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        ReviewInputField(
            value = title,
            enabled = enabled,
            onValueChange = onTitleChange,
            placeholder = stringResource(R.string.rate_product_review_title_placeholder)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.rate_product_experience),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        ReviewInputField(
            value = experience,
            enabled = enabled,
            isError = validationExperienceMissing,
            onValueChange = onExperienceChange,
            placeholder = stringResource(R.string.rate_product_experience_placeholder),
            singleLine = false,
            minLines = 4,
            maxLength = experienceMaxLength
        )

        if (onImproveClick != null) {
            ImproveWritingRow(
                improving = improving,
                enabled = enabled,
                onImproveClick = onImproveClick,
                onUndoImproveClick = onUndoImproveClick
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = stringResource(R.string.rate_product_advantages),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                ReviewInputField(
                    value = advantage,
                    enabled = enabled,
                    onValueChange = onAdvantageChange,
                    placeholder = stringResource(R.string.rate_product_advantage_placeholder)
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = stringResource(R.string.rate_product_disadvantages),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                ReviewInputField(
                    value = disadvantage,
                    enabled = enabled,
                    onValueChange = onDisadvantageChange,
                    placeholder = stringResource(R.string.rate_product_disadvantage_placeholder)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // El rechazo de moderación permanece junto a la acción que la persona acaba de pulsar.
        submissionErrorResId?.let { messageResId ->
            val messages = if (messageResId == R.string.edit_review_validation_error) {
                buildList {
                    if (validationRatingMissing) add(stringResource(R.string.review_rating_required))
                    if (validationExperienceMissing) add(stringResource(R.string.review_experience_required))
                }
            } else {
                listOf(stringResource(messageResId))
            }
            if (messages.isNotEmpty()) {
                FormError(messages = messages)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        Button(
            onClick = onPublishClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .errorShake(submissionErrorResId != null),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.textOnPrimary
            )
        ) {
            Text(
                text = stringResource(submitLabelResId),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Botón para mejorar la redacción con IA y, después de usarlo, la opción de deshacer.
 *
 * @param improving Muestra un indicador mientras Gemini responde.
 * @param enabled Deshabilita el botón mientras el formulario está ocupado.
 * @param onImproveClick Pide mejorar la redacción.
 * @param onUndoImproveClick Devuelve el texto anterior; si es nulo, no se muestra.
 */
@Composable
private fun ImproveWritingRow(
    improving: Boolean,
    enabled: Boolean,
    onImproveClick: () -> Unit,
    onUndoImproveClick: (() -> Unit)?
) {
    val colors = LocalDevicersColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onImproveClick,
            enabled = enabled && !improving,
            modifier = Modifier.testTag("review_improve_button")
        ) {
            if (improving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = colors.primary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = stringResource(
                    if (improving) R.string.review_improve_loading else R.string.review_improve_action
                ),
                color = colors.primaryText,
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (onUndoImproveClick != null && !improving) {
            TextButton(
                onClick = onUndoImproveClick,
                enabled = enabled,
                modifier = Modifier.testTag("review_improve_undo")
            ) {
                Text(
                    text = stringResource(R.string.review_improve_undo),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ReviewFormPreview() {
    DevicersAppTheme {
        ReviewForm(
            title = "",
            onTitleChange = {},
            experience = "",
            onExperienceChange = {},
            advantage = "",
            onAdvantageChange = {},
            disadvantage = "",
            onDisadvantageChange = {},
            onPublishClick = {},
            onImproveClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
