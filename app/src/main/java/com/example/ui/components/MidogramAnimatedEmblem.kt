package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import com.example.ui.theme.IgOrange
import com.example.ui.theme.IgPurple
import com.example.ui.theme.StoryRingColors
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MidogramAnimatedEmblem(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "midogram_emblem")
    val tapBounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )

    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_progress"
    )

    val heartBeat by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_beat"
    )

    val floatY = sin(floatPhase) * 6f
    val floatTilt = cos(floatPhase) * 2.2f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(192.dp)
            .testTag("auth_animated_emblem"),
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial aura + rotating gradient rings + twinkling particles
        Canvas(
            modifier = Modifier
                .size(210.dp)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Soft glowing gradient aura behind the app face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IgMagenta.copy(alpha = 0.24f),
                        IgPurple.copy(alpha = 0.14f),
                        IgBlue.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * glowPulse
                ),
                radius = maxRadius * glowPulse,
                center = center
            )

            // Outer dashed rotating story-gradient arc
            rotate(degrees = ringRotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(StoryRingColors + StoryRingColors.first()),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxRadius * 0.72f, center.y - maxRadius * 0.72f),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 1.44f, maxRadius * 1.44f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating subtle inner blue-orange accent arc
            rotate(degrees = -ringRotation * 0.75f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            IgBlue.copy(alpha = 0.65f),
                            Color.Transparent,
                            IgOrange.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 35f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxRadius * 0.61f, center.y - maxRadius * 0.61f),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 1.22f, maxRadius * 1.22f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Twinkling orbit sparks
            val sparkAngles = listOf(0.4f, 2.0f, 3.6f, 5.1f)
            val sparkColors = listOf(IgOrange, IgMagenta, IgBlue, Color(0xFFFEDA75))
            sparkAngles.forEachIndexed { index, baseAngle ->
                val angle = baseAngle + Math.toRadians(ringRotation.toDouble()).toFloat() * 0.35f
                val dist = maxRadius * (0.78f + 0.08f * sin(floatPhase + index))
                val pos = Offset(
                    x = center.x + cos(angle) * dist,
                    y = center.y + sin(angle) * dist
                )
                val pulse = 0.55f + 0.45f * sin(floatPhase * 1.5f + index * 1.3f)
                drawCircle(
                    color = sparkColors[index].copy(alpha = 0.45f + 0.45f * pulse),
                    radius = (2.5.dp.toPx() + 1.5.dp.toPx() * pulse),
                    center = pos
                )
            }
        }

        // Main levitating midogram app face icon with shimmering glass reflection (no outer border)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationY = floatY.dp.toPx() * 0.75f
                    rotationZ = floatTilt
                    scaleX = tapBounce.value
                    scaleY = tapBounce.value
                }
                .size(116.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = IgMagenta.copy(alpha = 0.5f),
                    spotColor = IgPurple.copy(alpha = 0.5f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF091AEF),
                            Color(0xFFD706E7),
                            Color(0xFFE81174),
                            Color(0xFFFC8F25),
                            Color(0xFFFEA617)
                        ),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    scope.launch {
                        tapBounce.snapTo(0.88f)
                        tapBounce.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.midogram_icon_fg),
                contentDescription = "شعار تطبيق midogram المتحرك",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            )

            // Diagonal light sheen sweep over the app face
            Canvas(modifier = Modifier.fillMaxSize()) {
                val xStart = size.width * sheenProgress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        start = Offset(xStart - size.width * 0.4f, 0f),
                        end = Offset(xStart + size.width * 0.2f, size.height)
                    )
                )
            }
        }

        // Floating Midogram identity badges orbiting softly around the emblem
        OrbitBadgePill(
            icon = Icons.Filled.Favorite,
            tint = IgHeartRed,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (-82).dp.roundToPx(),
                        y = ((-32f + sin(floatPhase + 0.8f) * 6f).dp.roundToPx())
                    )
                }
                .graphicsLayer {
                    scaleX = heartBeat
                    scaleY = heartBeat
                }
        )

        OrbitBadgePill(
            icon = Icons.Filled.Verified,
            tint = IgBlue,
            modifier = Modifier.offset {
                IntOffset(
                    x = 84.dp.roundToPx(),
                    y = ((-36f + cos(floatPhase) * 6f).dp.roundToPx())
                )
            }
        )

        OrbitBadgePill(
            icon = Icons.Filled.PhotoCamera,
            tint = IgMagenta,
            modifier = Modifier.offset {
                IntOffset(
                    x = 78.dp.roundToPx(),
                    y = ((42f + sin(floatPhase + 2.1f) * 6f).dp.roundToPx())
                )
            }
        )

        OrbitBadgePill(
            icon = Icons.AutoMirrored.Filled.Send,
            tint = IgOrange,
            modifier = Modifier.offset {
                IntOffset(
                    x = (-78).dp.roundToPx(),
                    y = ((40f + cos(floatPhase + 1.4f) * 6f).dp.roundToPx())
                )
            }
        )
    }
}

@Composable
private fun OrbitBadgePill(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(38.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        tonalElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tint.copy(alpha = 0.08f))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
