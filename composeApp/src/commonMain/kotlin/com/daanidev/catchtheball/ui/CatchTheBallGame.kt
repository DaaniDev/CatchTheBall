package com.daanidev.catchtheball.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daanidev.catchtheball.ui.theme.Blue
import com.daanidev.catchtheball.ui.theme.GameBackground
import com.daanidev.catchtheball.ui.theme.NeonBlue
import com.daanidev.catchtheball.ui.theme.NeonBlueGlow
import com.daanidev.catchtheball.ui.theme.NeonGreen
import com.daanidev.catchtheball.ui.theme.NeonGreenGlow
import com.daanidev.catchtheball.ui.theme.Padding12
import com.daanidev.catchtheball.ui.theme.Padding16
import com.daanidev.catchtheball.ui.theme.Padding24
import com.daanidev.catchtheball.ui.theme.Padding4
import com.daanidev.catchtheball.ui.theme.Padding40
import com.daanidev.catchtheball.ui.theme.Padding48
import com.daanidev.catchtheball.ui.theme.Padding56
import com.daanidev.catchtheball.ui.theme.Padding8
import com.daanidev.catchtheball.ui.theme.Purple
import com.daanidev.catchtheball.ui.theme.Red
import com.daanidev.catchtheball.utils.CommonUtils
import kotlinx.coroutines.delay
import kotlin.math.abs

enum class GameState { IDLE, PLAYING, GAME_OVER, LEVEL_COMPLETE }

// ── Brick Data ──
data class Brick(
    val col: Int,
    val row: Int,
    var health: Int,
    val maxHealth: Int
) {
    val isAlive get() = health > 0
}

// Brick grid constants
private const val BRICK_COLS = 7
private const val BRICK_ROWS = 4
private const val BRICK_MARGIN = 10f
private const val BRICK_HEIGHT = 30f
private const val BRICK_TOP_OFFSET = 160f

fun buildBricks(rows: Int = BRICK_ROWS, cols: Int = BRICK_COLS): List<Brick> {
    return buildList {
        for (row in 0 until rows) {
            // Bottom rows are weaker, top rows are tougher
            val health = when (row) {
                0 -> 3
                1 -> 2
                else -> 1
            }
            for (col in 0 until cols) {
                add(Brick(col = col, row = row, health = health, maxHealth = health))
            }
        }
    }
}

@Composable
fun CatchTheBallGame(modifier: Modifier) {

    val ballRadius = 28f
    val paddleWidth = 220f
    val paddleHeight = 18f

    var screenW by remember { mutableStateOf(0f) }
    var screenH by remember { mutableStateOf(0f) }

    // Ball state
    var ballX by remember { mutableStateOf(0f) }
    var ballY by remember { mutableStateOf(100f) }
    var velX by remember { mutableStateOf(4f) }
    var velY by remember { mutableStateOf(5f) }

    // Paddle
    var paddleX by remember { mutableStateOf(0f) }

    // Score & Game
    var score by remember { mutableStateOf(0) }
    var bounceCount by remember { mutableStateOf(0) }
    var gameState by remember { mutableStateOf(GameState.IDLE) }
    var level by remember { mutableStateOf(1) }

    // Bricks
    var bricks by remember { mutableStateOf(buildBricks()) }

    // Safe Area Insets
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val topInset = insets.calculateTopPadding()
    val bottomInset = insets.calculateBottomPadding()
    val density = LocalDensity.current
    val bottomInsetPx = with(density) { bottomInset.toPx() }
    val topInsetPx = with(density) { topInset.toPx() }
    val paddleYOffset = bottomInsetPx + 120f

    fun initPositions() {
        ballX = screenW / 2
        ballY = topInsetPx + BRICK_TOP_OFFSET + (BRICK_ROWS * (BRICK_HEIGHT + BRICK_MARGIN)) + 60f
        paddleX = screenW / 2 - paddleWidth / 2
    }

    fun startGame(resetLevel: Boolean = true) {
        initPositions()
        velX = 4f
        velY = 5f
        score = 0
        bounceCount = 0
        if (resetLevel) level = 1
        bricks = buildBricks()
        gameState = GameState.PLAYING
    }

    fun nextLevel() {
        level++
        initPositions()
        // Speed increases each level
        velX = 4f + level * 0.5f
        velY = 5f + level * 0.5f
        // More rows as level increases
        bricks = buildBricks(rows = (BRICK_ROWS + level - 1).coerceAtMost(7))
        gameState = GameState.PLAYING
    }

    val playingTitleTextStyle = TextStyle(
        color = Color.Gray,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )

    // ── Game Loop ──
    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING) {
            while (gameState == GameState.PLAYING) {
                delay(16L)

                ballX += velX
                ballY += velY

                // Bounce off left/right walls
                if (ballX - ballRadius <= 0f) {
                    ballX = ballRadius
                    velX = abs(velX)
                }
                if (ballX + ballRadius >= screenW) {
                    ballX = screenW - ballRadius
                    velX = -abs(velX)
                }

                // Bounce off top wall
                if (ballY - ballRadius <= topInsetPx) {
                    ballY = topInsetPx + ballRadius
                    velY = abs(velY)
                }

                // ── Brick collision ──
                if (screenW > 0f) {
                    val brickW = (screenW - BRICK_MARGIN * (BRICK_COLS + 1)) / BRICK_COLS
                    val brickTopBase = topInsetPx + BRICK_TOP_OFFSET

                    val updatedBricks = bricks.toMutableList()
                    var hitAny = false

                    for (i in updatedBricks.indices) {
                        val brick = updatedBricks[i]
                        if (!brick.isAlive) continue

                        val bx = BRICK_MARGIN + brick.col * (brickW + BRICK_MARGIN)
                        val by = brickTopBase + brick.row * (BRICK_HEIGHT + BRICK_MARGIN)

                        val closestX = ballX.coerceIn(bx, bx + brickW)
                        val closestY = ballY.coerceIn(by, by + BRICK_HEIGHT)
                        val dx = ballX - closestX
                        val dy = ballY - closestY

                        if (dx * dx + dy * dy <= ballRadius * ballRadius && !hitAny) {
                            hitAny = true
                            updatedBricks[i] = brick.copy(health = brick.health - 1)
                            score += brick.maxHealth * 10

                            // Reflect based on which side was hit
                            val overlapX = if (ballX < bx + brickW / 2) bx - ballX - ballRadius
                            else bx + brickW - ballX + ballRadius
                            val overlapY =
                                if (ballY < by + BRICK_HEIGHT / 2) by - ballY - ballRadius
                                else by + BRICK_HEIGHT - ballY + ballRadius

                            if (abs(overlapX) < abs(overlapY)) {
                                velX = -velX
                            } else {
                                velY = -velY
                            }
                        }
                    }

                    if (hitAny) {
                        bricks = updatedBricks
                        // Check if all bricks are cleared
                        if (updatedBricks.none { it.isAlive }) {
                            gameState = GameState.LEVEL_COMPLETE
                        }
                    }
                }

                // ── Paddle collision ──
                val ballBottom = ballY + ballRadius
                val paddleY2 = screenH - paddleYOffset
                val hitPaddle = ballBottom >= paddleY2 &&
                        ballBottom <= paddleY2 + paddleHeight + 12f &&
                        ballX >= paddleX &&
                        ballX <= paddleX + paddleWidth &&
                        velY > 0

                if (hitPaddle) {
                    ballY = paddleY2 - ballRadius
                    velY = -abs(velY)
                    val hitPos = (ballX - paddleX) / paddleWidth
                    velX = (hitPos - 0.5f) * 12f
                    bounceCount++
                    if (bounceCount % 5 == 0) {
                        velY = (velY * 1.1f).coerceAtMost(-16f)
                    }
                }

                // Ball fell below screen
                if (ballY - ballRadius > screenH) {
                    gameState = GameState.GAME_OVER
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GameBackground)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    if (screenW > 0f && gameState == GameState.PLAYING) {
                        paddleX = (change.position.x - paddleWidth / 2)
                            .coerceIn(0f, screenW - paddleWidth)
                    }
                }
            }
    ) {
        // ── Canvas ──
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (screenW == 0f || screenH == 0f) {
                screenW = size.width
                screenH = size.height
                initPositions()
            }

            val paddleY = screenH - paddleYOffset

            if (gameState == GameState.PLAYING || gameState == GameState.LEVEL_COMPLETE) {

                // ── Draw Bricks ──
                val brickW = (screenW - BRICK_MARGIN * (BRICK_COLS + 1)) / BRICK_COLS
                val brickTopBase = topInsetPx + BRICK_TOP_OFFSET

                bricks.forEach { brick ->
                    if (!brick.isAlive) return@forEach

                    val bx = BRICK_MARGIN + brick.col * (brickW + BRICK_MARGIN)
                    val by = brickTopBase + brick.row * (BRICK_HEIGHT + BRICK_MARGIN)
                    val color = CommonUtils.brickColor(brick.health, brick.maxHealth)
                    val glowColor = CommonUtils.brickGlowColor(brick.health, brick.maxHealth)

                    // Glow
                    drawRoundRect(
                        color = glowColor,
                        topLeft = Offset(bx - 4f, by - 4f),
                        size = Size(brickW + 8f, BRICK_HEIGHT + 8f),
                        cornerRadius = CornerRadius(10f)
                    )
                    // Body
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(bx, by),
                        size = Size(brickW, BRICK_HEIGHT),
                        cornerRadius = CornerRadius(6f)
                    )
                    // Shine
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.2f),
                        topLeft = Offset(bx + 6f, by + 4f),
                        size = Size(brickW - 12f, 5f),
                        cornerRadius = CornerRadius(3f)
                    )
                    // Health pip dots
                    for (pip in 0 until brick.health) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = 3.5f,
                            center = Offset(
                                bx + brickW / 2 - (brick.maxHealth - 1) * 10f / 2 + pip * 10f,
                                by + BRICK_HEIGHT / 2
                            )
                        )
                    }
                }

                // ── Ball ──
                drawCircle(
                    color = NeonBlueGlow,
                    radius = ballRadius + 15f,
                    center = Offset(ballX, ballY)
                )
                drawCircle(color = NeonBlue, radius = ballRadius, center = Offset(ballX, ballY))
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = ballRadius * 0.35f,
                    center = Offset(ballX - ballRadius * 0.3f, ballY - ballRadius * 0.3f)
                )

                // ── Paddle ──
                drawRoundRect(
                    color = NeonGreenGlow,
                    topLeft = Offset(paddleX - 6f, paddleY - 6f),
                    size = Size(paddleWidth + 12f, paddleHeight + 12f),
                    cornerRadius = CornerRadius(16f)
                )
                drawRoundRect(
                    color = NeonGreen,
                    topLeft = Offset(paddleX, paddleY),
                    size = Size(paddleWidth, paddleHeight),
                    cornerRadius = CornerRadius(10f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(paddleX + 12f, paddleY + 3f),
                    size = Size(paddleWidth - 24f, 5f),
                    cornerRadius = CornerRadius(4f)
                )
                for (i in 0..2) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f),
                        radius = 3f,
                        center = Offset(
                            paddleX + paddleWidth / 2 - 10f + i * 10f,
                            paddleY + paddleHeight / 2
                        )
                    )
                }
            }
        }

        // ── IDLE: START MENU ──
        if (gameState == GameState.IDLE) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = bottomInset),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🏓", fontSize = 80.sp)
                Spacer(Modifier.height(Padding16))
                Text(
                    "Catch the Ball",
                    color = NeonBlue,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding8))
                Text(
                    "Break all bricks, don't let the ball fall!",
                    color = Color.Gray,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(Padding8))
                // Brick legend
                Row(horizontalArrangement = Arrangement.spacedBy(Padding12)) {
                    listOf(
                        "3HP" to Red,
                        "2HP" to Purple,
                        "1HP" to Blue
                    ).forEach { (label, color) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(modifier = Modifier.size(Padding12)) {
                                drawRoundRect(color = color, cornerRadius = CornerRadius(4f))
                            }
                            Spacer(Modifier.width(Padding4))
                            Text(
                                label,
                                color = color,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Padding8))
                Text(
                    "Ball speeds up every 5 bounces 🔥",
                    color = NeonGreen.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(Padding48))
                Button(
                    onClick = { startGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                    modifier = Modifier.padding(horizontal = Padding40).fillMaxWidth()
                        .height(Padding56)
                ) {
                    Text(
                        "START GAME",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                Spacer(Modifier.height(Padding16))
                Text("← Slide anywhere to move the paddle →", color = Color.Gray, fontSize = 12.sp)
            }
        }

        // ── PLAYING: GAME ──
        if (gameState == GameState.PLAYING) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topInset + Padding8, start = Padding24, end = Padding24),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "SCORE",
                       style = playingTitleTextStyle
                    )
                    Text(
                        "$score",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "LEVEL",
                        style = playingTitleTextStyle
                    )
                    Text(
                        "$level",
                        color = NeonGreen,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "BRICKS",
                        style = playingTitleTextStyle
                    )
                    Text(
                        "${bricks.count { it.isAlive }}",
                        color = NeonBlue,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "← Slide to move paddle →",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + Padding8)
            )
        }

        // ── LEVEL COMPLETE ──
        if (gameState == GameState.LEVEL_COMPLETE) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = bottomInset),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🎉", fontSize = 72.sp)
                Spacer(Modifier.height(Padding12))
                Text(
                    "LEVEL $level CLEAR!",
                    color = NeonGreen,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding8))
                Text(
                    "Score: $score",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding8))
                Text(
                    "Next level is faster with more bricks 👀",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(Padding40))
                Button(
                    onClick = { nextLevel() },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    modifier = Modifier.padding(horizontal = Padding40).fillMaxWidth()
                        .height(Padding56)
                ) {
                    Text(
                        "NEXT LEVEL →",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }

        // ── GAME OVER ──
        if (gameState == GameState.GAME_OVER) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = bottomInset),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("😢", fontSize = 64.sp)
                Spacer(Modifier.height(Padding12))
                Text("GAME OVER", color = Color.Red, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(Padding8))
                Text("Level reached: $level", color = Color.Gray, fontSize = 16.sp)
                Text(
                    "Final score: $score",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding40))
                Button(
                    onClick = { startGame(resetLevel = true) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    modifier = Modifier.padding(horizontal = Padding40).fillMaxWidth()
                        .height(Padding56)
                ) {
                    Text(
                        "PLAY AGAIN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                Spacer(Modifier.height(Padding12))
                TextButton(onClick = { gameState = GameState.IDLE }) {
                    Text("Back to Menu", color = Color.Gray, fontSize = 14.sp)
                }
            }
        }
    }
}