package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.engine.UnityEngineBridgeContract
import com.example.core.i18n.txt
import com.example.data.local.GameScoreEntity
import com.example.data.local.UserEntity
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

private enum class ActiveGame {
    HUB,
    RUNNER_3D,
    PARKOUR_3D,
    MERGE_PUZZLE
}

@Composable
fun GameCenterScreen(
    user: UserEntity,
    recentScores: List<GameScoreEntity>,
    onRecordGame: (gameType: String, mapOrMode: String, score: Int, coins: Int, stage: Int, durationSec: Int) -> Unit,
    onBuyUpgrade: (cost: Long, labelBn: String, labelEn: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeGame by remember { mutableStateOf(ActiveGame.HUB) }
    var runnerShieldUnlocked by remember { mutableStateOf(false) }
    var runnerSelectedMap by remember { mutableStateOf("Dhaka Neon") }

    if (activeGame != ActiveGame.HUB) {
        BackHandler { activeGame = ActiveGame.HUB }
    }

    when (activeGame) {
        ActiveGame.HUB -> {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(txt("গেম সেন্টার", "Game Center"), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                txt("খেলুন ও XP + ভার্চুয়াল কয়েন জিতুন", "Play & earn XP + Virtual Coins"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = GoldCoin.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldCoin)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(16.dp))
                                Text("${user.virtualCoins}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                            }
                        }
                    }
                }

                // Game A: 3D Endless Runner
                item {
                    GameBannerCard(
                        title = txt("নিয়ন মেট্রো রানার (৩ডি)", "Neon Metro Runner 3D"),
                        desc = txt(
                            "৩-লেন ৩ডি পার্সপেক্টিভ এন্ডলেস রানার • ম্যাপ, কয়েন, ডজ ও মিশন",
                            "3-lane 3D perspective endless runner • multiple maps, coins & obstacles"
                        ),
                        imageRes = R.drawable.img_game_runner,
                        badgeText = "3D PERSPECTIVE",
                        accent = CyanBright,
                        onPlay = { activeGame = ActiveGame.RUNNER_3D },
                        testTag = "play_runner_3d"
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Dhaka Neon", "Padma Twilight", "Sundarbans Cyber").forEach { mapName ->
                                FilterChip(
                                    selected = runnerSelectedMap == mapName,
                                    onClick = { runnerSelectedMap = mapName },
                                    label = { Text(mapName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        if (!runnerShieldUnlocked) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    onBuyUpgrade(
                                        80L,
                                        "রানার শিল্ড বুস্টার",
                                        "Runner Shield Booster"
                                    ) { runnerShieldUnlocked = true }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(txt("৮০ কয়েনে শিল্ড আপগ্রেড কিনুন", "Unlock Shield Booster (80 Coins)"))
                            }
                        } else {
                            Text(
                                txt("✓ শিল্ড আপগ্রেড সক্রিয় (১টি ধাক্কা সুরক্ষিত)", "✓ Shield Booster Active (1 extra hit)"),
                                color = EmeraldReward,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Game B: 3D Parkour Challenge
                item {
                    GameBannerCard(
                        title = txt("স্কাই টাওয়ার পার্কুর (৩ডি)", "Sky Tower Parkour 3D"),
                        desc = txt(
                            "চলমান ৩ডি প্ল্যাটফর্ম, চেকপয়েন্ট ও টাইমড স্টেজ জয় করুন",
                            "Conquer moving 3D sky platforms, checkpoints, and timed obstacle stages"
                        ),
                        imageRes = R.drawable.img_game_parkour,
                        badgeText = "CHECKPOINTS",
                        accent = EmeraldReward,
                        onPlay = { activeGame = ActiveGame.PARKOUR_3D },
                        testTag = "play_parkour_3d"
                    )
                }

                // Game C: Merge Puzzle
                item {
                    GameBannerCard(
                        title = txt("বাংলা জেম মার্জ ২০৪৮+", "Bangla Gem Merge 2048+"),
                        desc = txt(
                            "ক্লাসিক ও টাইমড ব্লিটজ মোডে রত্ন মার্জ করে হাই স্কোর গড়ুন",
                            "Merge glowing gems in Classic & Timed Blitz modes for high scores"
                        ),
                        imageRes = R.drawable.img_game_merge,
                        badgeText = "PUZZLE",
                        accent = VioletBright,
                        onPlay = { activeGame = ActiveGame.MERGE_PUZZLE },
                        testTag = "play_merge_puzzle"
                    )
                }

                // Engine Bridge Architecture Info
                item {
                    GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text(UnityEngineBridgeContract.engineName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    UnityEngineBridgeContract.launchContractInfo(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Recent Game Scores
                if (recentScores.isNotEmpty()) {
                    item {
                        Text(txt("সাম্প্রতিক গেম রেকর্ড", "Recent Game Sessions"), style = MaterialTheme.typography.titleMedium)
                    }
                    items(recentScores.take(5)) { g ->
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${g.gameType} • ${g.mapOrMode}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        txt("স্টেজ ${g.stageReached} • +${g.xpEarned} XP", "Stage ${g.stageReached} • +${g.xpEarned} XP"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${g.score} pts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldCoin
                                )
                            }
                        }
                    }
                }
            }
        }

        ActiveGame.RUNNER_3D -> {
            NeonMetroRunnerGame(
                mapName = runnerSelectedMap,
                hasShield = runnerShieldUnlocked,
                onExit = { activeGame = ActiveGame.HUB },
                onGameOver = { score, coins, sec ->
                    onRecordGame("RUNNER_3D", runnerSelectedMap, score, coins, max(1, score / 200), sec)
                }
            )
        }

        ActiveGame.PARKOUR_3D -> {
            SkyTowerParkourGame(
                onExit = { activeGame = ActiveGame.HUB },
                onCompleted = { score, coins, stage, sec ->
                    onRecordGame("PARKOUR_3D", "Sky Tower Stage $stage", score, coins, stage, sec)
                }
            )
        }

        ActiveGame.MERGE_PUZZLE -> {
            BanglaGemMergeGame(
                onExit = { activeGame = ActiveGame.HUB },
                onFinish = { mode, score, coins, sec ->
                    onRecordGame("MERGE_PUZZLE", mode, score, coins, max(1, score / 300), sec)
                }
            )
        }
    }
}

@Composable
private fun GameBannerCard(
    title: String,
    desc: String,
    imageRes: Int,
    badgeText: String,
    accent: Color,
    onPlay: () -> Unit,
    testTag: String,
    extraContent: @Composable ColumnScope.() -> Unit = {}
) {
    GlassStatCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = CircleShape,
                color = NavyDeep.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        extraContent()
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(testTag)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(txt("এখনই খেলুন", "Play Now"))
        }
    }
}

// =====================================================================
// GAME 1: 3D-Perspective Neon Metro Runner BD
// =====================================================================
private data class RunnerEntity(
    val lane: Int, // 0, 1, 2
    val zDepth: Float, // 0f (horizon) -> 1f (player)
    val isCoin: Boolean
)

@Composable
private fun NeonMetroRunnerGame(
    mapName: String,
    hasShield: Boolean,
    onExit: () -> Unit,
    onGameOver: (score: Int, coins: Int, durationSec: Int) -> Unit
) {
    var lane by remember { mutableIntStateOf(1) }
    var jumpHeight by remember { mutableFloatStateOf(0f) }
    var jumpVelocity by remember { mutableFloatStateOf(0f) }
    var shieldRemaining by remember { mutableIntStateOf(if (hasShield) 1 else 0) }
    var score by remember { mutableIntStateOf(0) }
    var coinsCollected by remember { mutableIntStateOf(0) }
    var elapsedTicks by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var recorded by remember { mutableStateOf(false) }
    var entities by remember { mutableStateOf(listOf<RunnerEntity>()) }
    var roadOffset by remember { mutableFloatStateOf(0f) }

    val themeAccent = when (mapName) {
        "Padma Twilight" -> GoldCoin
        "Sundarbans Cyber" -> EmeraldReward
        else -> CyanBright
    }

    LaunchedEffect(gameOver) {
        if (!gameOver) {
            while (!gameOver) {
                delay(32L) // ~30fps smooth deterministic loop
                elapsedTicks++
                val speed = 0.022f + (elapsedTicks / 1800f).coerceAtMost(0.025f)
                roadOffset = (roadOffset + speed * 4f) % 1f

                // Jump physics
                if (jumpHeight > 0f || jumpVelocity != 0f) {
                    jumpHeight = (jumpHeight + jumpVelocity).coerceAtLeast(0f)
                    jumpVelocity -= 0.028f
                    if (jumpHeight <= 0f) {
                        jumpHeight = 0f
                        jumpVelocity = 0f
                    }
                }

                // Move entities toward player
                val updated = mutableListOf<RunnerEntity>()
                var hitObstacle = false
                for (e in entities) {
                    val nextZ = e.zDepth + speed
                    if (nextZ >= 0.88f && nextZ <= 0.98f && e.lane == lane) {
                        if (e.isCoin) {
                            coinsCollected += 5
                            score += 25
                            continue
                        } else if (jumpHeight < 0.25f) {
                            if (shieldRemaining > 0) {
                                shieldRemaining--
                                continue
                            } else {
                                hitObstacle = true
                            }
                        }
                    }
                    if (nextZ < 1.08f) {
                        updated += e.copy(zDepth = nextZ)
                    }
                }

                if (elapsedTicks % 18 == 0) {
                    val spawnLane = Random.nextInt(3)
                    val isCoin = Random.nextFloat() < 0.55f
                    updated += RunnerEntity(lane = spawnLane, zDepth = 0.05f, isCoin = isCoin)
                }

                entities = updated
                score += 2
                if (hitObstacle) {
                    gameOver = true
                    if (!recorded) {
                        recorded = true
                        onGameOver(score, coinsCollected.coerceAtLeast(5), max(1, elapsedTicks / 30))
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = "$mapName • Runner 3D",
                onBack = onExit
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(txt("স্কোর: $score", "Score: $score"), style = MaterialTheme.typography.titleMedium, color = themeAccent)
                Text(txt("কয়েন: $coinsCollected", "Coins: $coinsCollected"), style = MaterialTheme.typography.titleMedium, color = GoldCoin)
                Text(txt("শিল্ড: $shieldRemaining", "Shield: $shieldRemaining"), style = MaterialTheme.typography.titleMedium, color = EmeraldReward)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(NavyDeep, Color(0xFF19123C), NavyCard)))
                    .pointerInput(Unit) {
                        var totalDragX = 0f
                        var totalDragY = 0f
                        detectDragGestures(
                            onDragStart = { totalDragX = 0f; totalDragY = 0f },
                            onDrag = { _, dragAmount ->
                                totalDragX += dragAmount.x
                                totalDragY += dragAmount.y
                            },
                            onDragEnd = {
                                if (abs(totalDragX) > abs(totalDragY)) {
                                    if (totalDragX > 40f && lane < 2) lane++
                                    else if (totalDragX < -40f && lane > 0) lane--
                                } else if (totalDragY < -40f && jumpHeight == 0f) {
                                    jumpVelocity = 0.19f
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val horizonY = h * 0.24f
                    val vanishX = w * 0.5f

                    // 3D Perspective Road Trapezoid
                    val roadPath = Path().apply {
                        moveTo(vanishX - w * 0.08f, horizonY)
                        lineTo(vanishX + w * 0.08f, horizonY)
                        lineTo(w * 0.94f, h)
                        lineTo(w * 0.06f, h)
                        close()
                    }
                    drawPath(roadPath, color = Color(0xFF0E1636))

                    // Perspective Lane Lines
                    for (i in 0..3) {
                        val t = i / 3f
                        val topX = (vanishX - w * 0.08f) + (w * 0.16f * t)
                        val botX = (w * 0.06f) + (w * 0.88f * t)
                        drawLine(
                            color = themeAccent.copy(alpha = if (i == 0 || i == 3) 0.9f else 0.4f),
                            start = Offset(topX, horizonY),
                            end = Offset(botX, h),
                            strokeWidth = if (i == 0 || i == 3) 5f else 3f
                        )
                    }

                    // Moving Horizontal Depth Ribs
                    for (r in 0..7) {
                        val p = ((r / 8f) + roadOffset * 0.125f) % 1f
                        val depth = p * p
                        val y = horizonY + (h - horizonY) * depth
                        val halfW = (w * 0.08f) + (w * 0.36f * depth)
                        drawLine(
                            color = VioletBright.copy(alpha = 0.22f),
                            start = Offset(vanishX - halfW, y),
                            end = Offset(vanishX + halfW, y),
                            strokeWidth = 2f + depth * 3f
                        )
                    }

                    // Entities (Coins & Barriers)
                    entities.sortedBy { it.zDepth }.forEach { e ->
                        val d = e.zDepth * e.zDepth
                        val y = horizonY + (h - horizonY) * d
                        val roadHalfW = (w * 0.08f) + (w * 0.36f * d)
                        val laneOffset = (e.lane - 1) * (roadHalfW * 0.64f)
                        val x = vanishX + laneOffset
                        val sz = 14f + 44f * d
                        if (e.isCoin) {
                            drawCircle(color = GoldCoin, radius = sz * 0.45f, center = Offset(x, y - sz * 0.4f))
                            drawCircle(color = GoldLight, radius = sz * 0.22f, center = Offset(x, y - sz * 0.4f))
                        } else {
                            drawRoundRect(
                                color = RoseAlert,
                                topLeft = Offset(x - sz * 0.65f, y - sz * 0.9f),
                                size = Size(sz * 1.3f, sz * 0.9f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }

                    // Player Avatar (3D Capsule/Cyber Runner)
                    val playerY = h * 0.87f - (jumpHeight * h * 0.28f)
                    val playerRoadHalfW = w * 0.38f
                    val playerX = vanishX + (lane - 1) * (playerRoadHalfW * 0.64f)
                    // Shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(playerX - 28f, h * 0.89f),
                        size = Size(56f, 16f)
                    )
                    // Runner Body
                    drawRoundRect(
                        color = themeAccent,
                        topLeft = Offset(playerX - 24f, playerY - 62f),
                        size = Size(48f, 62f),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 16f,
                        center = Offset(playerX, playerY - 76f)
                    )
                }

                if (gameOver) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassStatCard(modifier = Modifier.padding(24.dp)) {
                            Text(txt("গেম ওভার!", "Run Complete!"), style = MaterialTheme.typography.headlineMedium, color = RoseAlert)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(txt("স্কোর: $score • কয়েন: +$coinsCollected", "Score: $score • Coins: +$coinsCollected"))
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onExit) {
                                    Text(txt("ফিরে যান", "Back"))
                                }
                                Button(onClick = {
                                    score = 0
                                    coinsCollected = 0
                                    elapsedTicks = 0
                                    entities = emptyList()
                                    lane = 1
                                    shieldRemaining = if (hasShield) 1 else 0
                                    recorded = false
                                    gameOver = false
                                }) {
                                    Text(txt("আবার খেলুন", "Play Again"))
                                }
                            }
                        }
                    }
                }
            }

            // Accessible Tap Controls (plus swipe support above)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { if (lane > 0) lane-- },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("runner_left")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Left")
                }
                Button(
                    onClick = { if (jumpHeight == 0f) jumpVelocity = 0.19f },
                    modifier = Modifier.weight(1.3f).height(52.dp).testTag("runner_jump")
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Jump")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(txt("জাম্প", "JUMP"))
                }
                FilledTonalButton(
                    onClick = { if (lane < 2) lane++ },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("runner_right")
                ) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Right")
                }
            }
        }
    }
}

// =====================================================================
// GAME 2: 3D-Perspective Sky Tower Parkour Challenge
// =====================================================================
@Composable
private fun SkyTowerParkourGame(
    onExit: () -> Unit,
    onCompleted: (score: Int, coins: Int, stage: Int, durationSec: Int) -> Unit
) {
    var stage by remember { mutableIntStateOf(1) }
    var progress by remember { mutableFloatStateOf(0.05f) }
    var checkpointProgress by remember { mutableFloatStateOf(0.05f) }
    var playerAlt by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var timeLeft by remember { mutableIntStateOf(35) }
    var score by remember { mutableIntStateOf(0) }
    var movingHazardPhase by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var stageCleared by remember { mutableStateOf(false) }

    val gapPositions = remember(stage) {
        listOf(0.28f, 0.52f, 0.76f).map { it + (stage * 0.02f).coerceAtMost(0.06f) }
    }

    LaunchedEffect(stage, stageCleared) {
        if (!stageCleared) {
            while (!stageCleared && timeLeft > 0) {
                delay(35L)
                movingHazardPhase += 0.09f + (stage * 0.02f)
                if (playerAlt > 0f || velY != 0f) {
                    playerAlt = (playerAlt + velY).coerceAtLeast(0f)
                    velY -= 0.026f
                    if (playerAlt <= 0f) {
                        playerAlt = 0f
                        velY = 0f
                    }
                }
                // Check gap hazard when grounded
                val inGap = gapPositions.any { abs(progress - it) < 0.045f }
                if (inGap && playerAlt < 0.18f) {
                    progress = checkpointProgress
                    statusText = "Checkpoint Respawn!"
                }
                if (progress >= 0.50f && checkpointProgress < 0.50f) {
                    checkpointProgress = 0.50f
                    score += 80
                    statusText = "Checkpoint Reached!"
                }
                if (progress >= 0.94f) {
                    stageCleared = true
                    val stageScore = 180 * stage + timeLeft * 5
                    score += stageScore
                    onCompleted(score, 20 + stage * 8, stage, (35 - timeLeft).coerceAtLeast(1))
                }
            }
        }
    }

    LaunchedEffect(stage, stageCleared) {
        if (!stageCleared) {
            while (timeLeft > 0 && !stageCleared) {
                delay(1000L)
                timeLeft--
            }
        }
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("স্কাই টাওয়ার পার্কুর • স্টেজ $stage", "Sky Tower Parkour • Stage $stage"),
                onBack = onExit
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(txt("স্টেজ: $stage / 5", "Stage: $stage / 5"), style = MaterialTheme.typography.titleMedium, color = EmeraldReward)
                Text(txt("সময়: ${timeLeft}s", "Time: ${timeLeft}s"), style = MaterialTheme.typography.titleMedium, color = CyanBright)
                Text(txt("স্কোর: $score", "Score: $score"), style = MaterialTheme.typography.titleMedium, color = GoldCoin)
            }
            if (statusText.isNotEmpty()) {
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = VioletBright)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A103F), NavyDeep)))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val baseY = h * 0.68f

                    // Isometric 3D Sky Platforms
                    val segments = 20
                    for (i in 0 until segments) {
                        val pStart = i / segments.toFloat()
                        val pEnd = (i + 1) / segments.toFloat()
                        val mid = (pStart + pEnd) * 0.5f
                        val isGap = gapPositions.any { abs(mid - it) < 0.045f }
                        if (!isGap) {
                            val x1 = w * 0.06f + pStart * w * 0.88f
                            val segW = (w * 0.88f / segments) - 4f
                            val isCheckpoint = abs(mid - 0.5f) < 0.03f
                            val isGoal = mid >= 0.90f
                            val color = when {
                                isGoal -> GoldCoin
                                isCheckpoint -> CyanBright
                                else -> EmeraldReward
                            }
                            drawRoundRect(
                                color = color.copy(alpha = 0.85f),
                                topLeft = Offset(x1, baseY),
                                size = Size(segW, 24f),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            drawRoundRect(
                                color = color.copy(alpha = 0.35f),
                                topLeft = Offset(x1 + 4f, baseY + 24f),
                                size = Size(segW, 18f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    // Player
                    val px = w * 0.06f + progress * w * 0.88f
                    val py = baseY - (playerAlt * h * 0.35f)
                    drawRoundRect(
                        color = VioletBright,
                        topLeft = Offset(px - 16f, py - 46f),
                        size = Size(32f, 46f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawCircle(Color.White, radius = 11f, center = Offset(px, py - 56f))
                }

                if (stageCleared || timeLeft <= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassStatCard(modifier = Modifier.padding(24.dp)) {
                            Text(
                                if (stageCleared) txt("স্টেজ $stage সম্পন্ন!", "Stage $stage Cleared!")
                                else txt("সময় শেষ!", "Time Up!"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (stageCleared) EmeraldReward else RoseAlert
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onExit) { Text(txt("ফিরে যান", "Exit")) }
                                Button(onClick = {
                                    if (stageCleared && stage < 5) stage++
                                    progress = 0.05f
                                    checkpointProgress = 0.05f
                                    timeLeft = 35
                                    stageCleared = false
                                }) {
                                    Text(if (stageCleared && stage < 5) txt("পরবর্তী স্টেজ", "Next Stage") else txt("পুনরায়", "Retry"))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { progress = (progress + 0.06f).coerceAtMost(1f) },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("parkour_dash")
                ) {
                    Icon(Icons.Default.DirectionsRun, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(txt("এগিয়ে যান", "RUN FORWARD"))
                }
                FilledTonalButton(
                    onClick = {
                        if (playerAlt == 0f) {
                            velY = 0.18f
                            progress = (progress + 0.05f).coerceAtMost(1f)
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("parkour_jump")
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(txt("জাম্প + ড্যাশ", "LEAP"))
                }
            }
        }
    }
}

// =====================================================================
// GAME 3: Bangla Gem Merge 2048+ Puzzle
// =====================================================================
@Composable
private fun BanglaGemMergeGame(
    onExit: () -> Unit,
    onFinish: (mode: String, score: Int, coins: Int, durationSec: Int) -> Unit
) {
    var mode by remember { mutableStateOf("Classic") }
    var grid by remember { mutableStateOf(spawnInitialGrid()) }
    var score by remember { mutableIntStateOf(0) }
    var moves by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    fun applyMove(dir: Int) {
        if (finished) return
        val (newGrid, gained, moved) = slideGrid(grid, dir)
        if (moved) {
            score += gained
            moves++
            grid = addRandomTile(newGrid)
        }
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("বাংলা জেম মার্জ ২০৪৮+", "Bangla Gem Merge 2048+"),
                onBack = onExit
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Classic", "Daily Grid", "Blitz").forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = {
                            mode = m
                            grid = spawnInitialGrid()
                            score = 0
                            moves = 0
                            finished = false
                        },
                        label = { Text(m) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(txt("স্কোর: $score", "Score: $score"), style = MaterialTheme.typography.titleLarge, color = GoldCoin)
                Text(txt("চাল: $moves", "Moves: $moves"), style = MaterialTheme.typography.titleMedium)
            }

            // 4x4 Merge Board with Swipe
            Surface(
                modifier = Modifier
                    .size(320.dp)
                    .pointerInput(Unit) {
                        var dx = 0f
                        var dy = 0f
                        detectDragGestures(
                            onDragStart = { dx = 0f; dy = 0f },
                            onDrag = { _, drag -> dx += drag.x; dy += drag.y },
                            onDragEnd = {
                                if (abs(dx) > abs(dy)) {
                                    if (dx > 30f) applyMove(1) else if (dx < -30f) applyMove(3)
                                } else {
                                    if (dy > 30f) applyMove(2) else if (dy < -30f) applyMove(0)
                                }
                            }
                        )
                    },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(2.dp, VioletPrimary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0..3) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0..3) {
                                val v = grid[r][c]
                                val tileColor = gemColor(v)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tileColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (v > 0) {
                                        Text(
                                            text = v.toString(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (v >= 1024) 16.sp else 20.sp,
                                            color = Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Directional Pad Buttons for Accessibility
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { applyMove(3) }, modifier = Modifier.testTag("merge_left")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Left")
                }
                FilledTonalButton(onClick = { applyMove(0) }, modifier = Modifier.testTag("merge_up")) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Up")
                }
                FilledTonalButton(onClick = { applyMove(2) }, modifier = Modifier.testTag("merge_down")) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Down")
                }
                FilledTonalButton(onClick = { applyMove(1) }, modifier = Modifier.testTag("merge_right")) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Right")
                }
            }

            Button(
                onClick = {
                    if (!finished) {
                        finished = true
                        onFinish(mode, score.coerceAtLeast(20), (score / 25).coerceIn(5, 120), max(5, moves * 2))
                        onExit()
                    }
                },
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(48.dp).testTag("merge_save_exit")
            ) {
                Text(txt("স্কোর সেভ করে শেষ করুন", "Save Score & Collect XP"))
            }
        }
    }
}

private fun gemColor(v: Int): Color = when (v) {
    0 -> Color(0xFF1A234A)
    2 -> Color(0xFF334155)
    4 -> Color(0xFF0E7490)
    8 -> Color(0xFF0284C7)
    16 -> Color(0xFF6D28D9)
    32 -> Color(0xFF7C3AED)
    64 -> Color(0xFFBE185D)
    128 -> Color(0xFFD97706)
    256 -> Color(0xFF059669)
    else -> Color(0xFFF59E0B)
}

private fun spawnInitialGrid(): List<List<Int>> {
    var g = List(4) { List(4) { 0 } }
    g = addRandomTile(g)
    return addRandomTile(g)
}

private fun addRandomTile(grid: List<List<Int>>): List<List<Int>> {
    val empties = mutableListOf<Pair<Int, Int>>()
    for (r in 0..3) for (c in 0..3) if (grid[r][c] == 0) empties += r to c
    if (empties.isEmpty()) return grid
    val (rr, cc) = empties.random()
    val mutable = grid.map { it.toMutableList() }
    mutable[rr][cc] = if (Random.nextFloat() < 0.85f) 2 else 4
    return mutable
}

// dir: 0=UP, 1=RIGHT, 2=DOWN, 3=LEFT
private fun slideGrid(grid: List<List<Int>>, dir: Int): Triple<List<List<Int>>, Int, Boolean> {
    val mut = grid.map { it.toMutableList() }.toMutableList()
    var gained = 0
    var moved = false

    fun mergeLine(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }.toMutableList()
        val res = mutableListOf<Int>()
        var pts = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val merged = nonZero[i] * 2
                res += merged
                pts += merged
                i += 2
            } else {
                res += nonZero[i]
                i += 1
            }
        }
        while (res.size < 4) res += 0
        return res to pts
    }

    when (dir) {
        3 -> { // LEFT
            for (r in 0..3) {
                val (m, p) = mergeLine(mut[r])
                if (m != mut[r]) moved = true
                gained += p
                mut[r] = m.toMutableList()
            }
        }
        1 -> { // RIGHT
            for (r in 0..3) {
                val rev = mut[r].reversed()
                val (m, p) = mergeLine(rev)
                val finalRow = m.reversed()
                if (finalRow != mut[r]) moved = true
                gained += p
                mut[r] = finalRow.toMutableList()
            }
        }
        0 -> { // UP
            for (c in 0..3) {
                val col = (0..3).map { mut[it][c] }
                val (m, p) = mergeLine(col)
                if (m != col) moved = true
                gained += p
                for (r in 0..3) mut[r][c] = m[r]
            }
        }
        2 -> { // DOWN
            for (c in 0..3) {
                val col = (3 downTo 0).map { mut[it][c] }
                val (m, p) = mergeLine(col)
                val finalCol = m.reversed()
                val orig = (0..3).map { mut[it][c] }
                if (finalCol != orig) moved = true
                gained += p
                for (r in 0..3) mut[r][c] = finalCol[r]
            }
        }
    }
    return Triple(mut, gained, moved)
}
