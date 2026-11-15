package com.example.devicersapp.ui.utils.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReliabilityLevel
import com.example.devicersapp.ui.models.UserReliabilityInfo
import com.example.devicersapp.ui.models.labelResId
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Medidor de confiabilidad de un usuario: puntaje general y los tres parámetros que lo forman.
 *
 * @param reliability Confiabilidad calculada por las Cloud Functions; nula si aún no existe.
 * @param modifier Modificador aplicado a la tarjeta.
 */
@Composable
fun ReliabilityMeter(
    reliability: UserReliabilityInfo?,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Surface(
        modifier = modifier.fillMaxWidth().testTag("reliability_meter"),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSecondary
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.reliability_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                if (reliability != null) Text(
                    text = stringResource(R.string.reliability_score, reliability.score) +
                        " · " + stringResource(reliability.level.labelResId()),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText
                )
            }
            if (reliability == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.reliability_pending),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                return@Column
            }
            Spacer(modifier = Modifier.height(10.dp))
            ReliabilityBar(reliability.score, height = 8)
            Spacer(modifier = Modifier.height(12.dp))
            ReliabilityParameter(R.string.reliability_recency, reliability.recency)
            ReliabilityParameter(R.string.reliability_seniority, reliability.seniority)
            ReliabilityParameter(R.string.reliability_approval, reliability.approval)
        }
    }
}

@Composable
private fun ReliabilityParameter(labelResId: Int, value: Int) {
    val colors = LocalDevicersColors.current
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(labelResId),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Text(
                text = stringResource(R.string.reliability_score, value),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        ReliabilityBar(value, height = 4)
    }
}

@Composable
private fun ReliabilityBar(value: Int, height: Int) {
    val colors = LocalDevicersColors.current
    LinearProgressIndicator(
        progress = { value.coerceIn(0, 100) / 100f },
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50)),
        color = colors.primary,
        trackColor = colors.border,
        drawStopIndicator = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun ReliabilityMeterPreview() {
    DevicersAppTheme {
        ReliabilityMeter(
            UserReliabilityInfo(
                score = 72,
                level = ReliabilityLevel.HIGH,
                recency = 80,
                seniority = 45,
                approval = 81
            )
        )
    }
}
