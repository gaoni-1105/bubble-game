package com.example.w06

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BubbleGameScreen()
        }
    }
}

// GameState 클래스 정의
class GameState {
    var score by mutableStateOf(0)
    var timeLeft by mutableStateOf(60)
    var isGameOver by mutableStateOf(false)
    var bubbles by mutableStateOf(listOf<Bubble>())
    private var bubbleIdCounter = 0

    fun getNextBubbleId(): Int {
        return bubbleIdCounter++
    }
}

// 버블 데이터 클래스
data class Bubble(
    val id: Int,
    val position: Offset,
    val velocity: Offset,
    val radius: Float,
    val color: Color,
    val creationTime: Long = System.currentTimeMillis()
)

@Composable
fun BubbleGameScreen() {
    val gameState = remember { GameState() }
    val density = LocalDensity.current
    var showDialog by remember { mutableStateOf(false) }

    // 타이머 로직
    LaunchedEffect(gameState.isGameOver) {
        while (gameState.timeLeft > 0 && !gameState.isGameOver) {
            delay(1000L)
            gameState.timeLeft--

            // 3초가 지난 버블 제거
            val currentTime = System.currentTimeMillis()
            gameState.bubbles = gameState.bubbles.filter {
                currentTime - it.creationTime < 3000
            }

            // 게임 종료 처리
            if (gameState.timeLeft <= 0) {
                gameState.isGameOver = true
                showDialog = true
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameStatusRow(score = gameState.score, timeLeft = gameState.timeLeft)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val screenWidthValue = this.maxWidth
            val screenHeightValue = this.maxHeight
            val canvasWidthPx = with(density) { screenWidthValue.toPx() }
            val canvasHeightPx = with(density) { screenHeightValue.toPx() }

            // 버블 물리 엔진
            LaunchedEffect(gameState.isGameOver) {
                while (!gameState.isGameOver) {
                    delay(16)

                    // 버블이 없으면 새로 3개 생성
                    if (gameState.bubbles.isEmpty()) {
                        val newBubbles = List(3) {
                            createBubble(screenWidthValue, screenHeightValue, gameState)
                        }
                        gameState.bubbles = newBubbles
                    }

                    // 새 버블 생성 (랜덤)
                    if (Random.nextFloat() < 0.05f && gameState.bubbles.size < 15) {
                        val newBubble = createBubble(screenWidthValue, screenHeightValue, gameState)
                        gameState.bubbles = gameState.bubbles + newBubble
                    }

                    // 버블 이동
                    gameState.bubbles = gameState.bubbles.map { bubble ->
                        updateBubblePosition(bubble, canvasWidthPx, canvasHeightPx, density)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (!gameState.isGameOver) {
                    gameState.bubbles.forEach { bubble ->
                        BubbleComposable(bubble = bubble) {
                            gameState.score++
                            gameState.bubbles = gameState.bubbles.filterNot { it.id == bubble.id }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Game Over!\nScore: ${gameState.score}",
                            color = Color.White,
                            fontSize = 28.sp
                        )
                    }
                }
            }
        }
    }

    // 게임 종료 다이얼로그 표시
    if (showDialog) {
        GameOverDialog(
            score = gameState.score,
            onRestart = {
                restartGame(gameState)
                showDialog = false
            },
            onExit = { showDialog = false }
        )
    }
}

// 새 버블 생성 함수
fun createBubble(maxWidth: Dp, maxHeight: Dp, gameState: GameState): Bubble {
    val radius = Random.nextFloat() * 20 + 30
    return Bubble(
        id = gameState.getNextBubbleId(),
        position = Offset(
            x = Random.nextFloat() * (maxWidth.value - radius * 2) + radius,
            y = Random.nextFloat() * (maxHeight.value - radius * 2) + radius
        ),
        velocity = Offset(
            x = (Random.nextFloat() - 0.5f) * 2f,
            y = (Random.nextFloat() - 0.5f) * 2f
        ),
        radius = radius,
        color = Color(
            red = Random.nextInt(256) / 255f,
            green = Random.nextInt(256) / 255f,
            blue = Random.nextInt(256) / 255f,
            alpha = 0.8f
        )
    )
}

// 버블 위치 업데이트 함수
fun updateBubblePosition(
    bubble: Bubble,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    density: androidx.compose.ui.unit.Density
): Bubble {
    var newX = bubble.position.x + bubble.velocity.x
    var newY = bubble.position.y + bubble.velocity.y
    var newVelocityX = bubble.velocity.x
    var newVelocityY = bubble.velocity.y

    val canvasWidthDp = canvasWidthPx / density.density
    val canvasHeightDp = canvasHeightPx / density.density

    // 벽 충돌 검사
    if (newX - bubble.radius < 0 || newX + bubble.radius > canvasWidthDp) {
        newVelocityX = -newVelocityX
        newX = bubble.position.x
    }
    if (newY - bubble.radius < 0 || newY + bubble.radius > canvasHeightDp) {
        newVelocityY = -newVelocityY
        newY = bubble.position.y
    }

    return bubble.copy(
        position = Offset(newX, newY),
        velocity = Offset(newVelocityX, newVelocityY)
    )
}

// 버블 하나를 화면에 표시하는 Composable
@Composable
fun BubbleComposable(bubble: Bubble, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .offset(bubble.position.x.dp, bubble.position.y.dp)
            .size(bubble.radius.dp * 2)
            .background(bubble.color, shape = CircleShape)
            .clickable { onClick() }
    )
}

// 점수/시간 표시 행
@Composable
fun GameStatusRow(score: Int, timeLeft: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = "Score: $score", color = Color.White, fontSize = 18.sp)
        Text(text = "Time: ${timeLeft}s", color = Color.White, fontSize = 18.sp)
    }
}

// 게임 오버 다이얼로그
@Composable
fun GameOverDialog(score: Int, onRestart: () -> Unit, onExit: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("게임 오버") },
        text = { Text("당신의 점수는 $score 점입니다.") },
        confirmButton = {
            TextButton(onClick = onRestart) {
                Text("다시 시작")
            }
        },
        dismissButton = {
            TextButton(onClick = onExit) {
                Text("종료")
            }
        }
    )
}

// 게임 재시작 함수
fun restartGame(gameState: GameState) {
    gameState.score = 0
    gameState.timeLeft = 60
    gameState.isGameOver = false
    gameState.bubbles = emptyList()
}

@Preview(showBackground = true)
@Composable
fun BubbleGameScreenPreview() {
    BubbleGameScreen()
}