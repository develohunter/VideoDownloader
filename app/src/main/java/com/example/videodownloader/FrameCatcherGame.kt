package com.example.videodownloader

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.videodownloader.ui.theme.AppPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val FRAME_CATCHER_PREFERENCES = "frame_catcher_game"
private const val FRAME_CATCHER_BEST_SCORE = "mini_game_best_score"
private const val CATCHER_Y = 0.875f

private const val DIFFICULTY_STEP_SECONDS = 7f
private const val MAX_DIFFICULTY = 8
private const val FIRST_LARGE_OBSTACLE_SECONDS = 20f
private const val CATCHER_WIDTH_DP = 66f
private const val NORMAL_ITEM_WIDTH_DP = 27f
private const val LARGE_OBSTACLE_WIDTH_DP = 72f
private const val LARGE_OBSTACLE_HEIGHT_DP = 42f

private enum class FrameCatcherPhase {
    READY,
    PLAYING,
    FINISHED
}

private enum class FrameCatcherItemKind(val points: Int) {
    FRAME(10),
    SILVER_STAR(25),
    GOLDEN_FRAME(50),
    CORRUPTED_FRAME(0),
    LARGE_OBSTACLE(0)
}

private data class FrameCatcherItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val speed: Float,
    val kind: FrameCatcherItemKind
)

private enum class FrameCatcherGlyph {
    PLAY,
    REPLAY,
    CLOSE
}

@Composable
internal fun FrameCatcherGame(
    context: Context,
    onGameOpenChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val preferences = remember(context) {
        context.getSharedPreferences(
            FRAME_CATCHER_PREFERENCES,
            Context.MODE_PRIVATE
        )
    }
    val density = LocalDensity.current.density

    var phase by remember { mutableStateOf(FrameCatcherPhase.READY) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember {
        mutableIntStateOf(preferences.getInt(FRAME_CATCHER_BEST_SCORE, 0))
    }
    var lives by remember { mutableIntStateOf(3) }
    var combo by remember { mutableIntStateOf(0) }
    var catcherX by remember { mutableFloatStateOf(0.5f) }
    var gameWidthPx by remember { mutableFloatStateOf(0f) }
    val fallingItems = remember { mutableStateListOf<FrameCatcherItem>() }

    fun startGame() {
        fallingItems.clear()
        score = 0
        lives = 3
        combo = 0
        catcherX = 0.5f
        phase = FrameCatcherPhase.PLAYING
        onGameOpenChanged(true)
    }

    fun closeGame() {
        fallingItems.clear()
        score = 0
        lives = 3
        combo = 0
        catcherX = 0.5f
        phase = FrameCatcherPhase.READY
        onGameOpenChanged(false)
    }

    LaunchedEffect(phase) {
        if (phase != FrameCatcherPhase.PLAYING) return@LaunchedEffect

        var previousFrameNanos = 0L
        var elapsedSeconds = 0f
        var spawnAccumulatorMs = 0f
        var nextItemId = 0L
        var nextLargeObstacleAtSeconds = FIRST_LARGE_OBSTACLE_SECONDS

        while (phase == FrameCatcherPhase.PLAYING) {
            val frameTimeNanos = withFrameNanos { it }
            val deltaSeconds = if (previousFrameNanos == 0L) {
                0f
            } else {
                ((frameTimeNanos - previousFrameNanos) / 1_000_000_000f)
                    .coerceIn(0f, 0.05f)
            }
            previousFrameNanos = frameTimeNanos
            elapsedSeconds += deltaSeconds

            // Difficulty rises every 20 seconds and has a fair upper limit.
            val difficulty = (elapsedSeconds / DIFFICULTY_STEP_SECONDS)
                .toInt()
                .coerceIn(0, MAX_DIFFICULTY)

            // Spawn one large obstacle every 20 seconds.
            if (elapsedSeconds >= nextLargeObstacleAtSeconds) {
                fallingItems.add(
                    FrameCatcherItem(
                        id = nextItemId++,
                        x = Random.nextFloat().coerceIn(0.18f, 0.82f),
                        y = -0.17f,
                        speed = (0.34f + difficulty * 0.015f)
                            .coerceAtMost(0.46f) *
                                Random.nextFloat().coerceIn(0.95f, 1.05f),
                        kind = FrameCatcherItemKind.LARGE_OBSTACLE
                    )
                )

                nextLargeObstacleAtSeconds += DIFFICULTY_STEP_SECONDS
            }

// Normal items keep spawning alongside the large obstacle.
            val spawnIntervalMs = (960f - difficulty * 46f).coerceAtLeast(592f)
            spawnAccumulatorMs += deltaSeconds * 1000f

            if (spawnAccumulatorMs >= spawnIntervalMs) {
                spawnAccumulatorMs -= spawnIntervalMs

                val corruptedChance =
                    (0.12f + difficulty * 0.0125f).coerceAtMost(0.22f)
                val roll = Random.nextFloat()
                val kind = when {
                    roll < corruptedChance -> FrameCatcherItemKind.CORRUPTED_FRAME
                    roll < corruptedChance + 0.055f -> FrameCatcherItemKind.GOLDEN_FRAME
                    roll < corruptedChance + 0.175f -> FrameCatcherItemKind.SILVER_STAR
                    else -> FrameCatcherItemKind.FRAME
                }

                fallingItems.add(
                    FrameCatcherItem(
                        id = nextItemId++,
                        x = Random.nextFloat().coerceIn(0.09f, 0.91f),
                        y = -0.06f,
                        speed = (0.43f + difficulty * 0.045f) *
                                Random.nextFloat().coerceIn(0.90f, 1.10f),
                        kind = kind
                    )
                )
            }

            for (index in fallingItems.lastIndex downTo 0) {
                val item = fallingItems[index]
                val nextY = item.y + item.speed * deltaSeconds
                val isLargeObstacle =
                    item.kind == FrameCatcherItemKind.LARGE_OBSTACLE

                val itemHalfWidthDp = if (isLargeObstacle) {
                    LARGE_OBSTACLE_WIDTH_DP / 2f
                } else {
                    NORMAL_ITEM_WIDTH_DP / 2f
                }
                val horizontalReachDp = CATCHER_WIDTH_DP / 2f +
                        itemHalfWidthDp + 4f
                val horizontalReach = if (gameWidthPx > 0f) {
                    (horizontalReachDp * density / gameWidthPx).coerceAtMost(0.45f)
                } else if (isLargeObstacle) {
                    0.23f
                } else {
                    0.145f
                }

                val verticalCollision = if (isLargeObstacle) {
                    nextY in (CATCHER_Y - 0.105f)..(CATCHER_Y + 0.16f)
                } else {
                    nextY in 0.83f..0.94f
                }
                val reachedCatcher = verticalCollision &&
                        abs(item.x - catcherX) <= horizontalReach

                when {
                    reachedCatcher -> {
                        fallingItems.removeAt(index)

                        if (
                            item.kind == FrameCatcherItemKind.CORRUPTED_FRAME ||
                            isLargeObstacle
                        ) {
                            lives = (lives - 1).coerceAtLeast(0)
                            combo = 0

                            if (lives == 0) {
                                phase = FrameCatcherPhase.FINISHED
                                break
                            }
                        } else {
                            combo += 1
                            val comboBonus = if (combo % 4 == 0) 10 else 0
                            score += item.kind.points + comboBonus

                            if (score > bestScore) {
                                bestScore = score
                                preferences.edit {
                                    putInt(FRAME_CATCHER_BEST_SCORE, bestScore)
                                }
                            }
                        }
                    }

                    nextY > 1.08f -> fallingItems.removeAt(index)
                    else -> fallingItems[index] = item.copy(y = nextY)
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppPalette.Card),
        border = BorderStroke(1.dp, AppPalette.Border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "لقّاط الإطارات",
                        color = AppPalette.Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "جولة خفيفة أثناء الانتظار",
                        color = AppPalette.Muted,
                        fontSize = 11.sp
                    )
                }

                if (phase != FrameCatcherPhase.READY) {
                    FrameCatcherGlyphButton(
                        glyph = FrameCatcherGlyph.CLOSE,
                        contentDescription = "إغلاق اللعبة",
                        size = 36.dp,
                        onClick = ::closeGame
                    )
                } else {
                    Text(
                        text = "BEST  $bestScore",
                        color = AppPalette.Secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            when (phase) {
                FrameCatcherPhase.READY -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(184.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF080808)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(
                                text = "اجمع الإطارات وتجنّب التالف والكتلة الضخمة",
                                color = AppPalette.Secondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )

                            FrameCatcherGlyphButton(
                                glyph = FrameCatcherGlyph.PLAY,
                                contentDescription = "ابدأ اللعب",
                                size = 62.dp,
                                onClick = ::startGame
                            )

                            Text(
                                text = "اضغط للبدء",
                                color = AppPalette.Muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                FrameCatcherPhase.PLAYING -> {
                    FrameCatcherScoreboard(
                        score = score,
                        bestScore = bestScore,
                        lives = lives,
                        combo = combo
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(264.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF080808))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged {
                                    gameWidthPx = it.width.toFloat().coerceAtLeast(1f)
                                }
                                .pointerInput(phase) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)

                                        var previousPosition = down.position
                                        var totalDrag = Offset.Zero

                                        // 0 = لم نحدد الاتجاه، 1 = أفقي، 2 = رأسي
                                        var dragMode = 0

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull {
                                                it.id == down.id
                                            } ?: break

                                            if (!change.pressed) break

                                            val delta = change.position - previousPosition
                                            previousPosition = change.position
                                            totalDrag += delta

                                            val wasUndecided = dragMode == 0

                                            if (wasUndecided) {
                                                val horizontal = abs(totalDrag.x)
                                                val vertical = abs(totalDrag.y)
                                                val touchSlop = viewConfiguration.touchSlop

                                                if (horizontal >= touchSlop || vertical >= touchSlop) {
                                                    dragMode = if (
                                                        vertical >= touchSlop &&
                                                        vertical > horizontal * 1.25f
                                                    ) {
                                                        2
                                                    } else {
                                                        1
                                                    }
                                                }
                                            }

                                            if (dragMode == 1) {
                                                val width = size.width.toFloat().coerceAtLeast(1f)

                                                val movementX = if (wasUndecided) {
                                                    totalDrag.x
                                                } else {
                                                    delta.x
                                                }

                                                catcherX = (catcherX + movementX / width)
                                                    .coerceIn(0.12f, 0.88f)

                                                // منع الصفحة من التقاط حركة السحب الأفقي.
                                                change.consume()
                                            }

                                            // في حالة السحب الرأسي نترك الحركة للصفحة.
                                        }
                                    }
                                }
                        ) {
                            drawFrameCatcherScene(
                                items = fallingItems,
                                catcherX = catcherX
                            )
                        }
                    }

                    Text(
                        text = "اسحب يمينًا ويسارًا لتحريك السلة",
                        modifier = Modifier.fillMaxWidth(),
                        color = AppPalette.Muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }

                FrameCatcherPhase.FINISHED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(236.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF080808)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawFrameCatcherScene(
                                items = fallingItems,
                                catcherX = catcherX,
                                dimmed = true
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "انتهت الجولة",
                                color = AppPalette.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "نتيجتك: $score  •  الأفضل: $bestScore",
                                color = AppPalette.Secondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            FrameCatcherGlyphButton(
                                glyph = FrameCatcherGlyph.REPLAY,
                                contentDescription = "إعادة اللعب",
                                size = 58.dp,
                                onClick = ::startGame
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameCatcherScoreboard(
    score: Int,
    bestScore: Int,
    lives: Int,
    combo: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        FrameCatcherScoreChip(
            label = "النقاط",
            value = score.toString(),
            modifier = Modifier.weight(1f)
        )
        FrameCatcherScoreChip(
            label = "الأفضل",
            value = bestScore.toString(),
            modifier = Modifier.weight(1f)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("المحاولات", color = AppPalette.Muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < lives) AppPalette.Secondary
                                else AppPalette.Track
                            )
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (combo >= 2) {
            Text(
                text = "COMBO  ×$combo",
                color = AppPalette.Secondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun FrameCatcherScoreChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF151515))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = AppPalette.Muted, fontSize = 9.sp)
        Text(
            value,
            color = AppPalette.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
private fun FrameCatcherGlyphButton(
    glyph: FrameCatcherGlyph,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF242424))
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(
                this.size.width / 2f,
                this.size.height / 2f
            )
            val radius = this.size.minDimension * 0.22f
            val stroke = this.size.minDimension * 0.055f

            when (glyph) {
                FrameCatcherGlyph.PLAY -> {
                    val path = Path().apply {
                        moveTo(center.x - radius * 0.62f, center.y - radius)
                        lineTo(center.x + radius, center.y)
                        lineTo(center.x - radius * 0.62f, center.y + radius)
                        close()
                    }
                    drawPath(path, color = AppPalette.Primary)
                }

                FrameCatcherGlyph.REPLAY -> {
                    val diagonal = 0.70710677f

                    // Smooth circular arrow.
                    drawArc(
                        color = AppPalette.Primary,
                        startAngle = 45f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(
                            center.x - radius,
                            center.y - radius
                        ),
                        size = Size(
                            radius * 2f,
                            radius * 2f
                        ),
                        style = Stroke(
                            width = stroke,
                            cap = StrokeCap.Round
                        )
                    )

                    // Exact endpoint of the circular arc.
                    val endX = center.x + radius * diagonal
                    val endY = center.y - radius * diagonal

                    // Arrow direction follows the arc tangent.
                    val tip = Offset(
                        endX + radius * 0.18f * diagonal,
                        endY + radius * 0.18f * diagonal
                    )

                    val baseCenter = Offset(
                        endX - radius * 0.24f * diagonal,
                        endY - radius * 0.24f * diagonal
                    )

                    val halfWidth = radius * 0.28f

                    val arrow = Path().apply {
                        moveTo(tip.x, tip.y)

                        lineTo(
                            baseCenter.x - diagonal * halfWidth,
                            baseCenter.y + diagonal * halfWidth
                        )

                        lineTo(
                            baseCenter.x + diagonal * halfWidth,
                            baseCenter.y - diagonal * halfWidth
                        )

                        close()
                    }

                    drawPath(
                        path = arrow,
                        color = AppPalette.Primary
                    )
                }

                FrameCatcherGlyph.CLOSE -> {
                    drawLine(
                        color = AppPalette.Muted,
                        start = Offset(
                            center.x - radius * 0.72f,
                            center.y - radius * 0.72f
                        ),
                        end = Offset(
                            center.x + radius * 0.72f,
                            center.y + radius * 0.72f
                        ),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )

                    drawLine(
                        color = AppPalette.Muted,
                        start = Offset(
                            center.x + radius * 0.72f,
                            center.y - radius * 0.72f
                        ),
                        end = Offset(
                            center.x - radius * 0.72f,
                            center.y + radius * 0.72f
                        ),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}


private fun DrawScope.drawFrameCatcherScene(
    items: List<FrameCatcherItem>,
    catcherX: Float,
    dimmed: Boolean = false
) {
    drawRect(Color(0xFF080808))

    val lineColor = AppPalette.Secondary.copy(alpha = if (dimmed) 0.035f else 0.065f)
    for (line in 1..5) {
        val y = size.height * line / 6f
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx()
        )
    }

    items.forEach { item -> drawFrameCatcherItem(item) }
    drawFrameCatcherBasket(catcherX)

    if (dimmed) {
        drawRect(Color.Black.copy(alpha = 0.48f))
    }
}

private fun DrawScope.drawFrameCatcherBasket(centerXRatio: Float) {
    val centerX = size.width * centerXRatio
    val basketWidth = CATCHER_WIDTH_DP.dp.toPx()
    val basketHeight = 22.dp.toPx()
    val top = size.height * CATCHER_Y
    val left = centerX - basketWidth / 2f
    val strokeWidth = 3.dp.toPx()

    val basketPath = Path().apply {
        moveTo(left, top)
        lineTo(left + 5.dp.toPx(), top + basketHeight * 0.78f)
        quadraticTo(
            centerX,
            top + basketHeight * 1.18f,
            left + basketWidth - 5.dp.toPx(),
            top + basketHeight * 0.78f
        )
        lineTo(left + basketWidth, top)
    }

    drawLine(
        color = AppPalette.Primary,
        start = Offset(left - 2.dp.toPx(), top),
        end = Offset(left + basketWidth + 2.dp.toPx(), top),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawPath(
        path = basketPath,
        color = AppPalette.Secondary,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawFrameCatcherItem(item: FrameCatcherItem) {
    val center = Offset(size.width * item.x, size.height * item.y)
    val isLargeObstacle = item.kind == FrameCatcherItemKind.LARGE_OBSTACLE
    val width = if (isLargeObstacle) {
        LARGE_OBSTACLE_WIDTH_DP.dp.toPx()
    } else {
        NORMAL_ITEM_WIDTH_DP.dp.toPx()
    }
    val height = if (isLargeObstacle) {
        LARGE_OBSTACLE_HEIGHT_DP.dp.toPx()
    } else {
        22.dp.toPx()
    }
    val left = center.x - width / 2f
    val top = center.y - height / 2f
    val stroke = 2.2.dp.toPx()

    when (item.kind) {
        FrameCatcherItemKind.FRAME -> {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = AppPalette.Primary,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(width = stroke)
            )
            val play = Path().apply {
                moveTo(center.x - width * 0.10f, center.y - height * 0.25f)
                lineTo(center.x + width * 0.23f, center.y)
                lineTo(center.x - width * 0.10f, center.y + height * 0.25f)
                close()
            }
            drawPath(play, color = AppPalette.Primary)
        }

        FrameCatcherItemKind.SILVER_STAR -> {
            drawPath(
                path = createStarPath(center, 14.dp.toPx(), 6.dp.toPx()),
                color = Color(0xFFC7C7C7)
            )
        }

        FrameCatcherItemKind.GOLDEN_FRAME -> {
            val gold = Color(0xFFD8B66D)
            drawRoundRect(
                color = gold.copy(alpha = 0.10f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = gold,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(width = stroke * 1.25f)
            )
            drawLine(
                color = gold.copy(alpha = 0.72f),
                start = Offset(left + 5.dp.toPx(), top + 5.dp.toPx()),
                end = Offset(left + width - 5.dp.toPx(), top + height - 5.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }

        FrameCatcherItemKind.CORRUPTED_FRAME -> {
            drawRoundRect(
                color = Color(0xFF292929),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF9A9A9A),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(width = stroke)
            )
            drawLine(
                color = Color(0xFFB7B7B7),
                start = Offset(left + 7.dp.toPx(), top + 5.dp.toPx()),
                end = Offset(left + width - 7.dp.toPx(), top + height - 5.dp.toPx()),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFB7B7B7),
                start = Offset(left + width - 7.dp.toPx(), top + 5.dp.toPx()),
                end = Offset(left + 7.dp.toPx(), top + height - 5.dp.toPx()),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        FrameCatcherItemKind.LARGE_OBSTACLE -> {
            val bodyColor = Color(0xFF171717)
            val borderColor = AppPalette.Secondary
            val detailColor = AppPalette.Muted
            val iconColor = AppPalette.Text

            val cornerRadius = CornerRadius(8.dp.toPx())

            // Subtle outer frame.
            drawRoundRect(
                color = borderColor.copy(alpha = 0.08f),
                topLeft = Offset(left - 2.dp.toPx(), top - 2.dp.toPx()),
                size = Size(
                    width + 4.dp.toPx(),
                    height + 4.dp.toPx()
                ),
                cornerRadius = CornerRadius(10.dp.toPx())
            )

            // Main dark body.
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = cornerRadius
            )

            // Monochrome outer border.
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = cornerRadius,
                style = Stroke(width = 2.dp.toPx())
            )

            // Film-frame details.
            val sideInset = 10.dp.toPx()

            drawLine(
                color = detailColor.copy(alpha = 0.7f),
                start = Offset(left + sideInset, top + 7.dp.toPx()),
                end = Offset(left + width - sideInset, top + 7.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawLine(
                color = detailColor.copy(alpha = 0.7f),
                start = Offset(left + sideInset, top + height - 7.dp.toPx()),
                end = Offset(left + width - sideInset, top + height - 7.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Small film perforations on both sides.
            for (row in 0..1) {
                val holeY = center.y + (row - 0.5f) * 12.dp.toPx()

                drawRoundRect(
                    color = detailColor.copy(alpha = 0.8f),
                    topLeft = Offset(left + 4.dp.toPx(), holeY - 2.dp.toPx()),
                    size = Size(2.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )

                drawRoundRect(
                    color = detailColor.copy(alpha = 0.8f),
                    topLeft = Offset(
                        left + width - 6.dp.toPx(),
                        holeY - 2.dp.toPx()
                    ),
                    size = Size(2.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )
            }

            // Central warning frame.
            val iconWidth = 22.dp.toPx()
            val iconHeight = 17.dp.toPx()

            drawRoundRect(
                color = borderColor.copy(alpha = 0.10f),
                topLeft = Offset(
                    center.x - iconWidth / 2f,
                    center.y - iconHeight / 2f
                ),
                size = Size(iconWidth, iconHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )

            drawRoundRect(
                color = borderColor.copy(alpha = 0.8f),
                topLeft = Offset(
                    center.x - iconWidth / 2f,
                    center.y - iconHeight / 2f
                ),
                size = Size(iconWidth, iconHeight),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.3.dp.toPx())
            )

            // X symbol identifies it as an obstacle.
            val crossSize = 4.5.dp.toPx()

            drawLine(
                color = iconColor,
                start = Offset(center.x - crossSize, center.y - crossSize),
                end = Offset(center.x + crossSize, center.y + crossSize),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawLine(
                color = iconColor,
                start = Offset(center.x + crossSize, center.y - crossSize),
                end = Offset(center.x - crossSize, center.y + crossSize),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun createStarPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float
): Path {
    val path = Path()
    for (point in 0 until 10) {
        val angle = -PI.toFloat() / 2f + point * PI.toFloat() / 5f
        val radius = if (point % 2 == 0) outerRadius else innerRadius
        val x = center.x + cos(angle.toDouble()).toFloat() * radius
        val y = center.y + sin(angle.toDouble()).toFloat() * radius

        if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
