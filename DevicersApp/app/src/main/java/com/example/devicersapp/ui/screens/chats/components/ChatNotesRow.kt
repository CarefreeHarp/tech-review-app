package com.example.devicersapp.ui.screens.chats.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.UserNoteInfo
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import java.time.Instant

/**
 * Fila horizontal de notas sobre la lista de chats: primero la del usuario, para escribirla o
 * cambiarla, y luego las de sus amigos mutuos.
 *
 * @param ownNote Nota vigente del usuario; nula si no tiene.
 * @param ownProfileImageUrl Foto del usuario.
 * @param friendNotes Notas vigentes de los amigos mutuos.
 * @param onOwnNoteClick Abre el diálogo para escribir o cambiar la nota propia.
 * @param modifier Modificador aplicado a la fila.
 */
@Composable
fun ChatNotesRow(
    ownNote: UserNoteInfo?,
    ownProfileImageUrl: String?,
    friendNotes: List<UserNoteInfo>,
    onOwnNoteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.testTag("chat_notes_row"),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "own_note") {
            NoteItem(
                text = ownNote?.text ?: stringResource(R.string.note_add),
                label = stringResource(R.string.note_own_label),
                imageUrl = ownProfileImageUrl,
                isPlaceholder = ownNote == null,
                modifier = Modifier
                    .testTag("chat_own_note")
                    .clickable(onClick = onOwnNoteClick)
            )
        }
        items(friendNotes, key = { "note_${it.userId}" }) { note ->
            NoteItem(
                text = note.text,
                label = note.username,
                imageUrl = note.profileImageUrl
            )
        }
    }
}

/**
 * Foto de una persona con su nota en una burbuja encima y su nombre debajo.
 *
 * @param isPlaceholder Muestra la burbuja atenuada cuando el usuario aún no tiene nota.
 */
@Composable
private fun NoteItem(
    text: String,
    label: String,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    isPlaceholder: Boolean = false
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier = modifier.width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.heightIn(min = 40.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = text,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    color = if (isPlaceholder) colors.textSecondary else colors.textPrimary,
                    style = CardMetadataText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        ProfileAvatar(
            avatarResId = R.drawable.no_pfp_icon,
            imageUrl = imageUrl,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Vista previa con la nota propia vacía y dos notas de amigos. */
@Preview(showBackground = true)
@Composable
fun ChatNotesRowPreview() {
    DevicersAppTheme {
        ChatNotesRow(
            ownNote = null,
            ownProfileImageUrl = null,
            friendNotes = listOf(
                UserNoteInfo(2, "tech_guru", null, "Probando los audífonos nuevos 🎧", Instant.now()),
                UserNoteInfo(3, "gamer_dev", null, "¿Alguien recomienda un portátil?", Instant.now())
            ),
            onOwnNoteClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
