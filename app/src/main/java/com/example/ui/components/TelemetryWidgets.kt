package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActionDispatchResult
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DeepAmberContainer
import com.example.ui.theme.DeepCoralContainer
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.DiagnosticCoral
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald

@Composable
fun StatusPill(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    onClick: (() -> Unit)? = null,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val containerColor = tint.copy(alpha = 0.12f)
    val border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    val baseMod = modifier
        .heightIn(min = 48.dp)
        .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.small,
            color = containerColor,
            border = border,
            modifier = baseMod
        ) {
            StatusPillContent(label = label, value = value, icon = icon, tint = tint)
        }
    } else {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = containerColor,
            border = border,
            modifier = baseMod
        ) {
            StatusPillContent(label = label, value = value, icon = icon, tint = tint)
        }
    }
}

@Composable
private fun StatusPillContent(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = ElevatedSlate,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DispatchResultBanner(
    result: ActionDispatchResult,
    modifier: Modifier = Modifier
) {
    val (bg, tint, icon, statusTitle, message) = when (result) {
        is ActionDispatchResult.Executed -> Quintuple(
            DeepEmeraldContainer,
            TelemetryEmerald,
            Icons.Rounded.CheckCircle,
            "EXECUTED • ${result.action.shortLabel}",
            result.detail
        )
        is ActionDispatchResult.Unavailable -> Quintuple(
            DeepAmberContainer,
            SignalAmber,
            Icons.Rounded.WarningAmber,
            "UNAVAILABLE • ${result.action.shortLabel}",
            result.reason
        )
        is ActionDispatchResult.Failed -> Quintuple(
            DeepCoralContainer,
            DiagnosticCoral,
            Icons.Rounded.ErrorOutline,
            "FAILED • ${result.action.shortLabel}",
            result.error
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = statusTitle,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = tint
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
