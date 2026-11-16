package com.example.devicersapp.ui.utils.superlike

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.SuperlikePackage
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import java.text.NumberFormat
import java.util.Locale

/** Permite revisar el saldo, usar un super like o elegir una recarga. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperlikeDialog(
    balance: Int,
    purchaseOnly: Boolean,
    reviewCount: Int,
    packages: List<SuperlikePackage>,
    alreadyGiven: Boolean,
    paymentStatus: String?,
    inProgress: Boolean,
    error: Boolean,
    onGive: () -> Unit,
    onPurchase: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    ModalBottomSheet(
        modifier = modifier,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismissRequest = { if (!inProgress) onDismiss() }
    ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.superlike_balance, balance),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                if (inProgress) {
                    Text(stringResource(R.string.superlike_loading))
                } else if (alreadyGiven && !purchaseOnly) {
                    Text(stringResource(R.string.superlike_already_given), color = colors.textSecondary)
                } else if (!purchaseOnly && balance > 0) {
                    Text(
                        text = stringResource(R.string.superlike_confirm_permanent),
                        color = colors.textPrimary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.superlike_payment_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    when (paymentStatus) {
                        "approved" -> Text(stringResource(R.string.superlike_payment_approved), color = colors.textPrimary)
                        "declined", "error", "voided" -> Text(stringResource(R.string.superlike_payment_declined), color = colors.error)
                    }
                    packages.forEach { pack ->
                        val price = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"))
                            .format(pack.amountInCents / 100)
                        TextButton(
                            onClick = { onPurchase(pack.id) },
                            enabled = !inProgress,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.superlike_package, pack.quantity, price),
                                color = colors.primaryText
                            )
                        }
                    }
                }
                if (error) Text(stringResource(R.string.superlike_error), color = colors.error)
            if (!purchaseOnly && balance > 0 && !alreadyGiven) Button(
                onClick = onGive,
                enabled = !inProgress,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.textOnPrimary
                )
            ) {
                Text(stringResource(R.string.superlike_confirm_yes))
            }
            TextButton(onClick = onDismiss, enabled = !inProgress) {
                Text(
                    text = stringResource(R.string.superlike_close),
                    color = colors.primaryText
                )
            }
        }
    }
}

/** Muestra el diálogo con un paquete de ejemplo sin iniciar pagos. */
@Preview
@Composable
private fun SuperlikeDialogPreview() {
    DevicersAppTheme {
        SuperlikeDialog(
            balance = 1,
            purchaseOnly = false,
            reviewCount = 3,
            packages = listOf(SuperlikePackage("1", 1, 100000)),
            alreadyGiven = false,
            paymentStatus = null,
            inProgress = false,
            error = false,
            onGive = {},
            onPurchase = {},
            onDismiss = {}
        )
    }
}
