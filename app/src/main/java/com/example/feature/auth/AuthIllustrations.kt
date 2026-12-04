package com.example.feature.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.LocalReduceMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Educational hero illustration matching Screen A of the reference mockup:
 * open glowing book, mortarboard graduation cap, lit lightbulb, golden trophy,
 * colorful A/B/C/D tiles, and twinkling stars on deep cosmic hills.
 */
@Composable
fun LoginHeroIllustration(
    modifier: Modifier = Modifier,
    illustrationHeight: androidx.compose.ui.unit.Dp = 136.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "loginHeroAnim")
    val floatOffset by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val deltaY = if (reduceMotion) 0f else floatOffset
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(illustrationHeight)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.56f

        // Radial glow behind book and cap
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF7B4DFF).copy(alpha = 0.55f),
                    Color(0xFF3E249D).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = h * 0.72f
            ),
            radius = h * 0.72f,
            center = Offset(cx, cy)
        )

        // Subtle purple rolling hills at base
        val hillPath = Path().apply {
            moveTo(0f, h * 0.85f)
            quadraticTo(w * 0.25f, h * 0.66f, w * 0.52f, h * 0.82f)
            quadraticTo(w * 0.78f, h * 0.64f, w, h * 0.82f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = hillPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3D228D).copy(alpha = 0.65f), Color(0xFF1A104B).copy(alpha = 0.9f))
            )
        )

        // Open Book (center)
        val bookWidth = h * 1.10f
        val bookHeight = h * 0.44f
        val bookTop = cy - bookHeight * 0.15f
        val bookLeft = cx - bookWidth * 0.48f

        // Blue/violet book cover beneath pages
        drawRoundRect(
            color = Color(0xFF4F46E5),
            topLeft = Offset(bookLeft - 5f, bookTop + bookHeight * 0.16f),
            size = Size(bookWidth + 10f, bookHeight * 0.86f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Left curved page
        val leftPage = Path().apply {
            moveTo(cx, bookTop + bookHeight * 0.12f)
            quadraticTo(cx - bookWidth * 0.26f, bookTop - 12f, bookLeft, bookTop + bookHeight * 0.08f)
            lineTo(bookLeft, bookTop + bookHeight * 0.86f)
            quadraticTo(cx - bookWidth * 0.24f, bookTop + bookHeight * 0.72f, cx, bookTop + bookHeight * 0.92f)
            close()
        }
        drawPath(
            path = leftPage,
            brush = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6ECFF)))
        )
        // Right curved page
        val rightPage = Path().apply {
            moveTo(cx, bookTop + bookHeight * 0.12f)
            quadraticTo(cx + bookWidth * 0.26f, bookTop - 12f, bookLeft + bookWidth, bookTop + bookHeight * 0.08f)
            lineTo(bookLeft + bookWidth, bookTop + bookHeight * 0.86f)
            quadraticTo(cx + bookWidth * 0.24f, bookTop + bookHeight * 0.72f, cx, bookTop + bookHeight * 0.92f)
            close()
        }
        drawPath(
            path = rightPage,
            brush = Brush.linearGradient(listOf(Color(0xFFF8FAFF), Color(0xFFDDE7FF)))
        )
        // Spine shadow
        drawLine(
            color = Color(0xFFA5B4FC),
            start = Offset(cx, bookTop + bookHeight * 0.12f),
            end = Offset(cx, bookTop + bookHeight * 0.92f),
            strokeWidth = 3f
        )

        // Graduation Cap floating above book
        val capY = cy - h * 0.24f + deltaY
        val capBase = Path().apply {
            moveTo(cx - h * 0.19f, capY + 8f)
            lineTo(cx + h * 0.19f, capY + 8f)
            lineTo(cx + h * 0.16f, capY + h * 0.17f)
            quadraticTo(cx, capY + h * 0.23f, cx - h * 0.16f, capY + h * 0.17f)
            close()
        }
        drawPath(capBase, color = Color(0xFF1B1B4B))
        val capDiamond = Path().apply {
            moveTo(cx, capY - h * 0.13f)
            lineTo(cx + h * 0.30f, capY + 2f)
            lineTo(cx, capY + h * 0.14f)
            lineTo(cx - h * 0.30f, capY + 2f)
            close()
        }
        drawPath(
            capDiamond,
            brush = Brush.linearGradient(listOf(Color(0xFF282C6A), Color(0xFF15173E)))
        )
        drawPath(capDiamond, color = Color(0xFF6470B8), style = Stroke(width = 2f))
        // Tassel
        drawLine(
            color = Color(0xFFFFD147),
            start = Offset(cx + 4f, capY + 2f),
            end = Offset(cx + h * 0.20f, capY + h * 0.13f),
            strokeWidth = 3f
        )
        drawLine(
            color = Color(0xFFFFD147),
            start = Offset(cx + h * 0.20f, capY + h * 0.13f),
            end = Offset(cx + h * 0.20f, capY + h * 0.24f),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )

        // Glowing Lightbulb (top-right)
        val bulbCenter = Offset(cx + h * 0.42f, h * 0.22f - deltaY * 0.6f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFEA61).copy(alpha = 0.6f), Color.Transparent),
                center = bulbCenter,
                radius = h * 0.22f
            ),
            radius = h * 0.22f,
            center = bulbCenter
        )
        for (angle in listOf(-60f, -20f, 20f, 60f, -120f, -155f, 155f)) {
            val rad = Math.toRadians(angle.toDouble())
            drawLine(
                color = Color(0xFFFFE57F),
                start = Offset(bulbCenter.x + (cos(rad) * h * 0.13f).toFloat(), bulbCenter.y + (sin(rad) * h * 0.13f).toFloat()),
                end = Offset(bulbCenter.x + (cos(rad) * h * 0.18f).toFloat(), bulbCenter.y + (sin(rad) * h * 0.18f).toFloat()),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFC107))),
            radius = h * 0.10f,
            center = bulbCenter
        )
        drawRoundRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(bulbCenter.x - h * 0.045f, bulbCenter.y + h * 0.085f),
            size = Size(h * 0.09f, h * 0.055f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Golden Trophy (right)
        val trophyX = cx + h * 0.65f
        val trophyY = h * 0.58f
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(trophyX - h * 0.20f, trophyY - h * 0.14f),
            size = Size(h * 0.12f, h * 0.16f),
            style = Stroke(width = 4.5f)
        )
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(trophyX + h * 0.08f, trophyY - h * 0.14f),
            size = Size(h * 0.12f, h * 0.16f),
            style = Stroke(width = 4.5f)
        )
        val cupPath = Path().apply {
            moveTo(trophyX - h * 0.14f, trophyY - h * 0.18f)
            lineTo(trophyX + h * 0.14f, trophyY - h * 0.18f)
            quadraticTo(trophyX + h * 0.12f, trophyY + h * 0.08f, trophyX, trophyY + h * 0.10f)
            quadraticTo(trophyX - h * 0.12f, trophyY + h * 0.08f, trophyX - h * 0.14f, trophyY - h * 0.18f)
            close()
        }
        drawPath(
            cupPath,
            brush = Brush.linearGradient(listOf(Color(0xFFFFE066), Color(0xFFF59E0B)))
        )
        drawRect(
            color = Color(0xFFD97706),
            topLeft = Offset(trophyX - h * 0.03f, trophyY + h * 0.09f),
            size = Size(h * 0.06f, h * 0.11f)
        )
        drawRoundRect(
            color = Color(0xFFFFCA28),
            topLeft = Offset(trophyX - h * 0.11f, trophyY + h * 0.19f),
            size = Size(h * 0.22f, h * 0.06f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Colorful A B / C D quiz tiles (left)
        val tileAnchor = Offset(cx - h * 0.65f, h * 0.64f)
        rotate(degrees = -12f, pivot = tileAnchor) {
            val boardW = h * 0.54f
            val boardH = h * 0.44f
            drawRoundRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(tileAnchor.x - boardW / 2f - 4f, tileAnchor.y - boardH / 2f - 10f),
                size = Size(boardW + 8f, boardH + 14f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            val tiles = listOf(
                Triple("A", Color(0xFF0EA5E9), Offset(tileAnchor.x - boardW * 0.47f, tileAnchor.y - boardH * 0.44f)),
                Triple("B", Color(0xFF22C55E), Offset(tileAnchor.x + boardW * 0.03f, tileAnchor.y - boardH * 0.44f)),
                Triple("C", Color(0xFF2563EB), Offset(tileAnchor.x - boardW * 0.47f, tileAnchor.y + boardH * 0.04f)),
                Triple("D", Color(0xFF10B981), Offset(tileAnchor.x + boardW * 0.03f, tileAnchor.y + boardH * 0.04f))
            )
            val tileSize = Size(boardW * 0.44f, boardH * 0.42f)
            tiles.forEach { (letter, tileColor, topLeft) ->
                drawRoundRect(
                    color = tileColor,
                    topLeft = topLeft,
                    size = tileSize,
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.7f),
                    topLeft = topLeft,
                    size = tileSize,
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 1.6f)
                )
                val measured = textMeasurer.measure(
                    text = letter,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        topLeft.x + (tileSize.width - measured.size.width) / 2f,
                        topLeft.y + (tileSize.height - measured.size.height) / 2f
                    )
                )
            }
        }

        // Twinkling 4-point yellow stars & sparkles
        drawFourPointStar(Offset(cx - h * 0.76f, h * 0.28f), h * 0.065f, Color(0xFFFFD147))
        drawFourPointStar(Offset(cx + h * 0.82f, h * 0.28f), h * 0.045f, Color(0xFFFFD147))
        drawFourPointStar(Offset(cx - h * 0.48f, h * 0.18f), h * 0.035f, Color(0xFF93C5FD))
        drawCircle(Color(0xFFFFD147), radius = 3.5f, center = Offset(cx + h * 0.30f, h * 0.14f))
        drawCircle(Color(0xFFFFD147), radius = 3f, center = Offset(cx - h * 0.34f, h * 0.34f))
    }
}

/**
 * Circular graduate hero illustration matching Screen B of the reference mockup:
 * curved top purple-violet header wave, yellow stars, circular lavender badge with
 * graduate student holding diploma scroll + blue verified checkmark seal.
 */
@Composable
fun RegisterHeroHeader(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Curved purple gradient header backdrop with white convex arch at bottom
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        AuthPalette.MidnightPurple,
                        AuthPalette.RoyalViolet,
                        AuthPalette.BrightViolet
                    )
                ),
                size = Size(w, h)
            )

            // Soft translucent wave overlays inside header
            val midWave = Path().apply {
                moveTo(0f, h * 0.62f)
                quadraticTo(w * 0.25f, h * 0.45f, w * 0.55f, h * 0.64f)
                quadraticTo(w * 0.80f, h * 0.78f, w, h * 0.52f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = midWave,
                color = Color.White.copy(alpha = 0.14f)
            )

            // Crisp white convex arch rising into the bottom of the header
            val whiteArch = Path().apply {
                moveTo(0f, h * 0.88f)
                quadraticTo(w * 0.5f, h * 0.58f, w, h * 0.88f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = whiteArch, color = AuthPalette.SheetWhite)

            // Decorative yellow stars flanking the central circle
            drawFourPointStar(Offset(w * 0.16f, h * 0.45f), 11.dp.toPx(), Color(0xFFFFD147))
            drawFourPointStar(Offset(w * 0.84f, h * 0.44f), 9.dp.toPx(), Color(0xFFFFD147))
            drawFourPointStar(Offset(w * 0.24f, h * 0.30f), 6.dp.toPx(), Color(0xFFFFE58F))
            drawCircle(Color(0xFFFFD147), radius = 3.dp.toPx(), center = Offset(w * 0.77f, h * 0.31f))
        }

        // Circular Graduate Avatar Badge
        Canvas(
            modifier = Modifier
                .size(132.dp)
        ) {
            val s = size.minDimension
            val c = Offset(s / 2f, s / 2f)
            val r = s * 0.46f

            // Outer white ring
            drawCircle(color = Color.White, radius = r + 4.dp.toPx(), center = c)
            // Soft lavender sky gradient inside badge
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF3ECFF), Color(0xFFD6BFFF)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )

            // Purple Academic Gown shoulders
            val gownPath = Path().apply {
                moveTo(c.x - r * 0.66f, c.y + r * 0.76f)
                quadraticTo(c.x - r * 0.48f, c.y + r * 0.18f, c.x, c.y + r * 0.16f)
                quadraticTo(c.x + r * 0.48f, c.y + r * 0.18f, c.x + r * 0.66f, c.y + r * 0.76f)
                quadraticTo(c.x, c.y + r * 0.98f, c.x - r * 0.66f, c.y + r * 0.76f)
                close()
            }
            drawPath(
                gownPath,
                brush = Brush.verticalGradient(listOf(Color(0xFF4338CA), Color(0xFF2E1065)))
            )
            // White collar V
            val collarPath = Path().apply {
                moveTo(c.x - r * 0.14f, c.y + r * 0.20f)
                lineTo(c.x, c.y + r * 0.42f)
                lineTo(c.x + r * 0.14f, c.y + r * 0.20f)
                close()
            }
            drawPath(collarPath, color = Color.White)

            // Neck & Head
            drawRoundRect(
                color = Color(0xFFF7C9A6),
                topLeft = Offset(c.x - r * 0.10f, c.y + r * 0.05f),
                size = Size(r * 0.20f, r * 0.18f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawCircle(
                color = Color(0xFFFFD8BA),
                radius = r * 0.26f,
                center = Offset(c.x, c.y - r * 0.12f)
            )
            // Hair bangs
            val hairPath = Path().apply {
                moveTo(c.x - r * 0.26f, c.y - r * 0.16f)
                quadraticTo(c.x - r * 0.10f, c.y - r * 0.34f, c.x + r * 0.26f, c.y - r * 0.16f)
                quadraticTo(c.x + r * 0.10f, c.y - r * 0.24f, c.x - r * 0.26f, c.y - r * 0.16f)
                close()
            }
            drawPath(hairPath, color = Color(0xFF1E1B4B))
            // Friendly eyes & smile
            drawCircle(Color(0xFF1E1B4B), radius = r * 0.028f, center = Offset(c.x - r * 0.09f, c.y - r * 0.12f))
            drawCircle(Color(0xFF1E1B4B), radius = r * 0.028f, center = Offset(c.x + r * 0.09f, c.y - r * 0.12f))
            drawArc(
                color = Color(0xFFBE185D),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.08f, c.y - r * 0.07f),
                size = Size(r * 0.16f, r * 0.09f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Graduation Mortarboard Cap on head
            val capY = c.y - r * 0.36f
            val capBoard = Path().apply {
                moveTo(c.x, capY - r * 0.16f)
                lineTo(c.x + r * 0.40f, capY)
                lineTo(c.x, capY + r * 0.13f)
                lineTo(c.x - r * 0.40f, capY)
                close()
            }
            drawPath(capBoard, color = Color(0xFF1E1B4B))
            // Coral/gold tassel
            drawLine(
                color = Color(0xFFF97316),
                start = Offset(c.x + r * 0.32f, capY + 2f),
                end = Offset(c.x + r * 0.34f, capY + r * 0.24f),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Diploma Scroll held in hand (right side)
            rotate(degrees = 26f, pivot = Offset(c.x + r * 0.36f, c.y + r * 0.48f)) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(c.x + r * 0.24f, c.y + r * 0.30f),
                    size = Size(r * 0.15f, r * 0.40f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRect(
                    color = Color(0xFFEF4444),
                    topLeft = Offset(c.x + r * 0.24f, c.y + r * 0.47f),
                    size = Size(r * 0.15f, r * 0.06f)
                )
            }

            // Friendly raised hand / thumbs-up on left
            drawCircle(
                color = Color(0xFFFFD8BA),
                radius = r * 0.09f,
                center = Offset(c.x - r * 0.44f, c.y + r * 0.32f)
            )

            // Blue Verified Checkmark Seal (bottom-right rim)
            val sealCenter = Offset(c.x + r * 0.68f, c.y + r * 0.68f)
            val sealRadius = r * 0.24f
            drawCircle(color = Color.White, radius = sealRadius + 2.dp.toPx(), center = sealCenter)
            drawCircle(color = Color(0xFF2563EB), radius = sealRadius, center = sealCenter)
            val checkPath = Path().apply {
                moveTo(sealCenter.x - sealRadius * 0.42f, sealCenter.y)
                lineTo(sealCenter.x - sealRadius * 0.10f, sealCenter.y + sealRadius * 0.32f)
                lineTo(sealCenter.x + sealRadius * 0.45f, sealCenter.y - sealRadius * 0.30f)
            }
            drawPath(
                path = checkPath,
                color = Color.White,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.30f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
