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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daanidev.catchtheball.ui.theme.GameBackground
import com.daanidev.catchtheball.ui.theme.NeonBlue
import com.daanidev.catchtheball.ui.theme.NeonBlueGlow
import com.daanidev.catchtheball.ui.theme.NeonGreen
import com.daanidev.catchtheball.ui.theme.NeonGreenGlow
import com.daanidev.catchtheball.ui.theme.Padding12
import com.daanidev.catchtheball.ui.theme.Padding16
import com.daanidev.catchtheball.ui.theme.Padding24
import com.daanidev.catchtheball.ui.theme.Padding40
import com.daanidev.catchtheball.ui.theme.Padding48
import com.daanidev.catchtheball.ui.theme.Padding56
import com.daanidev.catchtheball.ui.theme.Padding8
import kotlinx.coroutines.delay
import kotlin.math.abs

enum class GameState { IDLE, PLAYING, GAME_OVER }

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
        ballY = topInsetPx + 80f
        paddleX = screenW / 2 - paddleWidth / 2
    }

    fun startGame() {
        initPositions()
        velX = 4f
        velY = 5f
        score = 0
        bounceCount = 0
        gameState = GameState.PLAYING
    }

    // Game Loop
    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING) {
            while (gameState == GameState.PLAYING) {
                delay(16L)

                val paddleY = screenH - paddleYOffset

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

                // Bounce off top wall — respect top safe area
                if (ballY - ballRadius <= topInsetPx) {
                    ballY = topInsetPx + ballRadius
                    velY = abs(velY)
                }

                // Paddle collision
                val ballBottom = ballY + ballRadius
                val hitPaddle = ballBottom >= paddleY &&
                        ballBottom <= paddleY + paddleHeight + 12f &&
                        ballX >= paddleX &&
                        ballX <= paddleX + paddleWidth &&
                        velY > 0

                if (hitPaddle) {
                    ballY = paddleY - ballRadius
                    velY = -abs(velY)
                    val hitPos = (ballX - paddleX) / paddleWidth
                    velX = (hitPos - 0.5f) * 12f
                    score++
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
        // ── Canvas (always rendered so screen size is captured) ──
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (screenW == 0f || screenH == 0f) {
                screenW = size.width
                screenH = size.height
                initPositions()
            }

            val paddleY = screenH - paddleYOffset

            // Only draw game elements when playing or game over preview
            if (gameState == GameState.PLAYING) {
                // Ball glow
                drawCircle(
                    color = NeonBlueGlow,
                    radius = ballRadius + 15f,
                    center = Offset(ballX, ballY)
                )
                // Ball body
                drawCircle(
                    color = NeonBlue,
                    radius = ballRadius,
                    center = Offset(ballX, ballY)
                )
                // Ball shine
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = ballRadius * 0.35f,
                    center = Offset(ballX - ballRadius * 0.3f, ballY - ballRadius * 0.3f)
                )

                // Paddle glow
                drawRoundRect(
                    color = NeonGreenGlow,
                    topLeft = Offset(paddleX - 6f, paddleY - 6f),
                    size = Size(paddleWidth + 12f, paddleHeight + 12f),
                    cornerRadius = CornerRadius(16f)
                )
                // Paddle body
                drawRoundRect(
                    color = NeonGreen,
                    topLeft = Offset(paddleX, paddleY),
                    size = Size(paddleWidth, paddleHeight),
                    cornerRadius = CornerRadius(10f)
                )
                // Paddle shine
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(paddleX + 12f, paddleY + 3f),
                    size = Size(paddleWidth - 24f, 5f),
                    cornerRadius = CornerRadius(4f)
                )
                // Paddle grip dots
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

        // ── IDLE: Start Screen ──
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
                    "Don't let the ball fall!",
                    color = Color.Gray,
                    fontSize = 16.sp
                )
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
                    modifier = Modifier
                        .padding(horizontal = Padding40)
                        .fillMaxWidth()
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
                Text(
                    "← Slide anywhere to move the paddle →",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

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
                        "BOUNCES",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "$score",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "🏓 Catch the Ball",
                    color = NeonBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "← Slide to move paddle →",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + Padding8)
            )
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
                Text(
                    "GAME OVER",
                    color = Color.Red,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding8))
                Text("You bounced the ball", color = Color.Gray, fontSize = 16.sp)
                Text(
                    "$score ${if (score == 1) "time" else "times"}!",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Padding40))
                Button(
                    onClick = { startGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    modifier = Modifier
                        .padding(horizontal = Padding40)
                        .fillMaxWidth()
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
                    Text(
                        "Back to Menu",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}