package com.example.devicersapp.ui.utils.profile

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProfileStatContent
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Muestra una estadística individual dentro del resumen de un perfil.
 *
 * @param stat Valor y etiqueta de la estadística.
 * @param modifier Modificador aplicado a la estadística.
 * @param onClick Acción opcional para abrir la lista correspondiente.
 */
@Composable
fun ProfileStat(
    stat: ProfileStatContent,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.then(onClick?.let {
            Modifier.clickable(
                role = Role.Button,
                onClick = it
            )
        } ?: Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // El número va en negrita porque es el dato que se compara entre perfiles.
        Text(
            text = stat.number ?: stringResource(stat.numberResId),
            modifier = Modifier.testTag(stat.testTag()),
            style = MaterialTheme.typography.titleMedium,
            color = LocalDevicersColors.current.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(stat.labelResId),
            style = CardMetadataText,
            color = LocalDevicersColors.current.textSecondary
        )
    }
}

/** Identifica el número de cada estadística para las pruebas de interfaz, p. ej. profile_followers_count. */
private fun ProfileStatContent.testTag(): String = when (labelResId) {
    R.string.profile_reviews -> "profile_reviews_count"
    R.string.profile_followers -> "profile_followers_count"
    R.string.profile_following -> "profile_following_count"
    else -> "profile_stat_count"
}

/** Muestra una vista previa de una estadística individual de perfil. */
@Composable
@Preview(showBackground = true)
fun ProfileStatPreview() {
    DevicersAppTheme {
        ProfileStat(
            ProfileStatContent(
                R.string.profile_followers_count,
                R.string.profile_followers
            )
        )
    }
}
