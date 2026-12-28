package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusAccepted
import com.example.ui.theme.StatusCanceledByMe
import com.example.ui.theme.StatusEmployerOrRescheduled
import com.example.ui.theme.StatusUnanswered

/**
 * Full-screen deep obsidian (#09090F) background with soft radial aurora blobs.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraEmerald.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.maxDimension * 0.45f,
                ),
                center = Offset(size.width * 0.12f, size.height * 0.08f),
                radius = size.maxDimension * 0.45f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraViolet.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.30f),
                    radius = size.maxDimension * 0.48f,
                ),
                center = Offset(size.width * 0.90f, size.height * 0.30f),
                radius = size.maxDimension * 0.48f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraIndigo.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.88f),
                    radius = size.maxDimension * 0.44f,
                ),
                center = Offset(size.width * 0.25f, size.height * 0.88f),
                radius = size.maxDimension * 0.44f,
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    fillColor: Color = GlassFill,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .border(width = borderWidth, color = borderColor, shape = shape),
        content = content,
    )
}

fun ShiftStatus.accentColor(): Color = when (this) {
    ShiftStatus.COMPLETED_OR_ACCEPTED -> StatusAccepted
    ShiftStatus.CANCELED_BY_ME -> StatusCanceledByMe
    ShiftStatus.CANCELED_BY_EMPLOYER -> StatusEmployerOrRescheduled
    ShiftStatus.RESCHEDULED -> StatusEmployerOrRescheduled
    ShiftStatus.UNANSWERED -> StatusUnanswered
}

fun ConfidenceLevel.accentColor(): Color = when (this) {
    ConfidenceLevel.HIGH -> AuroraEmerald
    ConfidenceLevel.MEDIUM -> Color(0xFFFBBF24)
    ConfidenceLevel.LOW -> AuroraCoral
}

@Composable
fun StatusPill(
    status: ShiftStatus,
    modifier: Modifier = Modifier,
) {
    val color = status.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.18f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Text(
            text = status.labelTr,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun ConfidenceBadge(
    confidence: ConfidenceLevel,
    modifier: Modifier = Modifier,
) {
    val color = confidence.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text = confidence.labelTr,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PenaltyRiskBadge(
    ruleStatus: CancelRuleStatus,
    modifier: Modifier = Modifier,
) {
    val label = when (ruleStatus) {
        CancelRuleStatus.NO_SHOW -> "Gelmedi / Riskli"
        else -> "14:00 Sonrası / Riskli"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = StatusCanceledByMe.copy(alpha = 0.22f),
        border = androidx.compose.foundation.BorderStroke(1.dp, StatusCanceledByMe.copy(alpha = 0.7f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StatusCanceledByMe,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun HotelTag(
    hotelName: String,
    modifier: Modifier = Modifier,
) {
    val display = hotelName.trim().ifBlank { "Belirtilmemiş" }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = AuroraViolet.copy(alpha = 0.18f),
        border = androidx.compose.foundation.BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.45f)),
    ) {
        Text(
            text = display,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFDDD6FE),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
