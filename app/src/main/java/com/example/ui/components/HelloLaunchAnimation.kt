package com.example.ui.components

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgMagenta
import com.example.ui.theme.IgOrange
import com.example.ui.theme.IgPurple
import kotlinx.coroutines.delay

private data class GlyphContour(
    val leftX: Float,
    val length: Float,
    val androidPath: android.graphics.Path,
    val measure: android.graphics.PathMeasure
)

private data class PacificoWordmarkPaths(
    val width: Float,
    val height: Float,
    val fullPath: Path,
    val minX: Float,
    val maxX: Float,
    val contours: List<GlyphContour>
)

@Composable
fun MidogramHelloSplashOverlay(
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    var subtitleVisible by remember { mutableStateOf(false) }
    val drawProgress = remember { Animatable(0f) }

    val appleEase = remember { CubicBezierEasing(0.36f, 0.0f, 0.22f, 1.0f) }

    LaunchedEffect(Unit) {
        delay(120L)
        subtitleVisible = true
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2350, easing = appleEase)
        )
        delay(450L)
        visible = false
        delay(420L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.04f, animationSpec = tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    visible = false
                    onFinished()
                }
                .testTag("midogram_hello_splash"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MidogramCursiveStrokeWordmark(
                    progress = drawProgress.value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.85f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(
                    visible = subtitleVisible,
                    enter = fadeIn(tween(600, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(250))
                ) {
                    Text(
                        text = "مرحباً بك في مجتمعك",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MidogramCursiveStrokeWordmark(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.pacifico) ?: Typeface.SERIF
    }

    val strokeColors = remember {
        listOf(
            IgOrange,
            IgMagenta,
            IgPurple,
            IgBlue,
            Color(0xFF00C6FF)
        )
    }

    val layoutCache = remember { object { var value: PacificoWordmarkPaths? = null } }
    val reusableSegment = remember { android.graphics.Path() }
    val nibPosition = remember { FloatArray(2) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val layout = layoutCache.value?.takeIf { it.width == w && it.height == h }
                ?: buildPacificoPaths(word = "midogram", width = w, height = h, typeface = typeface)
                    .also { layoutCache.value = it }

            val p = progress.coerceIn(0f, 1f)
            val brush = Brush.linearGradient(
                colors = strokeColors,
                start = Offset(layout.minX, h * 0.5f),
                end = Offset(layout.maxX, h * 0.5f)
            )
            val spanX = (layout.maxX - layout.minX).coerceAtLeast(1f)
            val outlineStrokeWidth = (w * 0.0085f).coerceIn(2.2.dp.toPx(), 4.dp.toPx())

            // 1. Progressive cursive fill sweeping smoothly behind the drawn outline
            val fillSweep = ((p - 0.16f) / 0.84f).coerceIn(0f, 1f)
            if (fillSweep > 0f) {
                val clipEndX = layout.minX + spanX * fillSweep + outlineStrokeWidth * 2f
                clipRect(right = clipEndX.coerceAtMost(w)) {
                    drawPath(
                        path = layout.fullPath,
                        brush = brush,
                        alpha = (fillSweep * 1.15f).coerceIn(0.18f, 1f),
                        style = Fill
                    )
                }
            }

            // 2. Contour-by-contour Apple "hello"-style cursive stroke tracing
            layout.contours.forEach { contour ->
                val normStart = ((contour.leftX - layout.minX) / spanX).coerceIn(0f, 1f)
                val tStart = normStart * 0.58f
                val tEnd = (tStart + 0.28f).coerceAtMost(0.92f)
                val localP = ((p - tStart) / (tEnd - tStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)

                if (localP > 0f) {
                    val stopDist = contour.length * localP
                    reusableSegment.reset()
                    contour.measure.getSegment(0f, stopDist, reusableSegment, true)
                    val composeSeg = reusableSegment.asComposePath()

                    // Soft glow around the drawn ink
                    drawPath(
                        path = composeSeg,
                        brush = brush,
                        alpha = if (p < 0.96f) 0.26f else 0.12f,
                        style = Stroke(
                            width = outlineStrokeWidth * 2.2f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Crisp main cursive contour line
                    drawPath(
                        path = composeSeg,
                        brush = brush,
                        alpha = if (fillSweep >= 0.95f) 0.35f else 0.95f,
                        style = Stroke(
                            width = outlineStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Glowing pen nib moving along active stroke tip
                    if (localP in 0.04f..0.94f && p < 0.94f) {
                        contour.measure.getPosTan(stopDist, nibPosition, null)
                        val tip = Offset(nibPosition[0], nibPosition[1])
                        drawCircle(
                            color = IgMagenta.copy(alpha = 0.28f),
                            radius = outlineStrokeWidth * 2.6f,
                            center = tip
                        )
                        drawCircle(
                            color = Color.White,
                            radius = outlineStrokeWidth * 0.85f,
                            center = tip
                        )
                    }
                }
            }
        }
    }
}

private fun buildPacificoPaths(
    word: String,
    width: Float,
    height: Float,
    typeface: Typeface
): PacificoWordmarkPaths {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = 100f
    }
    val rawWidthAt100 = paint.measureText(word).coerceAtLeast(1f)
    val targetTextSize = ((width * 0.86f) / rawWidthAt100 * 100f).coerceIn(24f, height * 0.72f)
    paint.textSize = targetTextSize

    val rawAndroidPath = android.graphics.Path()
    paint.getTextPath(word, 0, word.length, 0f, 0f, rawAndroidPath)

    val rawBounds = RectF()
    rawAndroidPath.computeBounds(rawBounds, true)
    val dx = (width - rawBounds.width()) / 2f - rawBounds.left
    val dy = (height - rawBounds.height()) / 2f - rawBounds.top
    rawAndroidPath.offset(dx, dy)

    val alignedBounds = RectF()
    rawAndroidPath.computeBounds(alignedBounds, true)

    val contours = mutableListOf<GlyphContour>()
    val pm = android.graphics.PathMeasure(rawAndroidPath, false)
    do {
        val len = pm.length
        if (len > 0f) {
            val contourPath = android.graphics.Path()
            pm.getSegment(0f, len, contourPath, true)
            val rect = RectF()
            contourPath.computeBounds(rect, true)
            contours.add(
                GlyphContour(
                    leftX = rect.left,
                    length = len,
                    androidPath = contourPath,
                    measure = android.graphics.PathMeasure(contourPath, false)
                )
            )
        }
    } while (pm.nextContour())

    contours.sortBy { it.leftX }

    return PacificoWordmarkPaths(
        width = width,
        height = height,
        fullPath = rawAndroidPath.asComposePath(),
        minX = alignedBounds.left,
        maxX = alignedBounds.right,
        contours = contours
    )
}
