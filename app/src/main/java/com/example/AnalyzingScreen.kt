package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun AnalyzingScreen(
    state: MainUiState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRawDialog by remember { mutableStateOf(false) }

    AuroraBackground(modifier = modifier) {
        val error = state.analysisError
        if (error != null) {
            ErrorContent(
                error = error,
                onRetry = onRetry,
                onBack = onBack,
                onShowRaw = { showRawDialog = true },
            )
        } else {
            LoadingContent(
                model = state.modelName,
                thinkingLevel = state.thinkingLevel,
                elapsedSeconds = state.elapsedSeconds,
                statusMessage = state.analysisStatusMessage,
                onCancel = onCancel,
            )
        }
    }

    if (showRawDialog && state.analysisError?.rawResponse != null) {
        AlertDialog(
            onDismissRequest = { showRawDialog = false },
            containerColor = ObsidianSurfaceHigh,
            title = {
                Text(
                    text = "Ham Sunucu Yanıtı",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = state.analysisError.rawResponse.orEmpty().take(12000),
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = TextSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRawDialog = false }) {
                    Text("Kapat", color = AuroraEmerald)
                }
            },
        )
    }
}

@Composable
private fun LoadingContent(
    model: String,
    thinkingLevel: ThinkingLevel,
    elapsedSeconds: Int,
    statusMessage: String,
    onCancel: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "aurora_spin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "angle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val mm = elapsedSeconds / 60
    val ss = elapsedSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", mm, ss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = AuroraViolet.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "$model  •  ${thinkingLevel.apiValue}",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.42f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AuroraEmerald.copy(alpha = 0.25f),
                                AuroraViolet.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = baseRadius * 1.25f * pulse,
                        ),
                        radius = baseRadius * 1.25f * pulse,
                        center = center,
                    )

                    rotate(angle, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(AuroraEmerald, AuroraViolet, AuroraIndigo, Color.Transparent, AuroraEmerald)
                            ),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    rotate(-angle * 0.65f, pivot = center) {
                        drawCircle(
                            color = AuroraViolet.copy(alpha = 0.35f),
                            radius = baseRadius * 0.78f,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AuroraEmerald,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = timerText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = TextPrimary,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Derin Analiz Sürüyor",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                AnimatedContent(targetState = statusMessage, label = "status_msg") { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AuroraEmerald,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = "XHIGH muhakeme seviyesi büyük sohbetlerde birkaç dakika sürebilir. Uygulamayı kapatmadan bekle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_analysis_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Text(
                    text = stringResource(R.string.cancel_analysis_button),
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ErrorContent(
    error: AnalysisError,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onShowRaw: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            borderColor = AuroraCoral.copy(alpha = 0.5f),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Hata",
                    tint = AuroraCoral,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = error.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = error.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("retry_analysis_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuroraEmerald,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.retry_button))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("error_back_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                    ) {
                        Text("Geri Dön", color = TextPrimary)
                    }
                    if (!error.rawResponse.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onShowRaw,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("view_raw_response_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.6f)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = AuroraViolet,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ham Yanıt",
                                color = Color(0xFFDCC6FF),
                            )
                        }
                    }
                }
            }
        }
    }
}
