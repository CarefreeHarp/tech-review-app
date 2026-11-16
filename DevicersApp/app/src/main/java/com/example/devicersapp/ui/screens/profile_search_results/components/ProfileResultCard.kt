package com.example.devicersapp.ui.screens.profile_search_results.components


import com.example.devicersapp.ui.utils.profile.asUserHandle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProfileSearchResultContent
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import androidx.compose.foundation.clickable
import com.example.devicersapp.ui.models.FollowRelationshipState

/**
 * Muestra un perfil encontrado con su avatar, sus intereses, sus reseñas y la acción de seguirlo.
 *
 * @param result Perfil devuelto por la búsqueda.
 * @param isFollowed Indica si el perfil ya ha sido seguido.
 * @param onFollow Solicita cambiar el estado de seguimiento del perfil.
 * @param modifier Modificador aplicado a la tarjeta.
 */

@Composable
fun ProfileResultCard(
    result: ProfileSearchResultContent,
    isFollowed: Boolean,
    onFollow: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    followEnabled: Boolean = true,
    relationshipState: FollowRelationshipState =
        if (isFollowed) {
            FollowRelationshipState.FOLLOWING
        } else {
            FollowRelationshipState.NOT_FOLLOWING
        }
) {
    val colors = LocalDevicersColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            // La sombra suave despega la tarjeta del fondo, como en el diseño editorial.
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(18.dp)
            )
            .background(
                colors.surface,
                RoundedCornerShape(18.dp)
            )
            .clickable {
                onProfileClick()
            }
            .padding(
                horizontal = 16.dp,
                vertical = 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(
            onProfileClick = { onProfileClick() },
            avatarResId = result.avatarResId,
            imageUrl = result.imageUrl,
            userId = result.id.toIntOrNull(),
            profileId = result.id,
            modifier = Modifier.size(52.dp),
            isVerified = result.isVerified,
            isBirthday = result.isBirthday
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                modifier = Modifier.clickable(onClick = onProfileClick),
                text = (result.username ?: stringResource(result.handleResId)).asUserHandle(),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = result.biography ?: stringResource(result.interestsResId),
                color = colors.textSecondary,
                style = CardMetadataText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = result.reviewCount?.let {
                    stringResource(
                        R.string.remote_review_count,
                        it
                    )
                } ?: stringResource(result.reviewCountResId),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Button(
            onClick = onFollow,
            enabled = followEnabled,
            modifier = Modifier.height(40.dp),
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.buttonColors(
                // La acción se presenta delineada para no competir con el contenido de la tarjeta.
                containerColor = colors.background,
                contentColor = colors.primaryText
            ),
            border = BorderStroke(
                1.dp,
                colors.primaryText
            ),
            contentPadding = PaddingValues(horizontal = 18.dp)
        ) {
            Text(
                text = stringResource(
                    when (relationshipState) {
                        FollowRelationshipState.FOLLOWING ->
                            R.string.activity_following

                        FollowRelationshipState.REQUESTED ->
                            R.string.profile_follow_requested

                        FollowRelationshipState.NOT_FOLLOWING ->
                            R.string.profile_follow
                    }
                ),
                style = SearchControlText,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** Muestra una vista previa de un perfil encontrado. */
@Composable
@Preview(showBackground = true)
fun ProfileResultCardPreview() {
    DevicersAppTheme {
        ProfileResultCard(
            result = ProfileSearchResultContent(
                id = "preview",
                avatarResId = R.drawable.no_pfp_icon,
                handleResId = R.string.profile_result_first_handle,
                interestsResId = R.string.profile_result_first_interests,
                reviewCountResId = R.string.profile_result_first_reviews
            ),
            isFollowed = false,
            onFollow = {},
            onProfileClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
