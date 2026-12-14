package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.auth.GoogleSignInButton
import com.example.core.auth.attemptAutoSignIn
import com.example.core.i18n.txt
import com.example.ui.components.EarnVerseLogoMark
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val scale = remember { Animatable(0.88f) }
    val alpha = remember { Animatable(0.2f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(220))
        delay(120)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NavyDeep, Color(0xFF16133B), NavyDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .scale(scale.value)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EarnVerseLogoMark(size = 96.dp)
            Text(
                text = "EarnVerse BD",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = txt(
                    "বাংলাদেশের আধুনিক গেমিং, বাংলা কুইজ ও স্বচ্ছ পুরস্কার প্ল্যাটফর্ম",
                    "Bangladesh Gaming, Bangla Quiz & Transparent Reward Ecosystem"
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = VioletBright,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(6.dp)
                    .clip(CircleShape),
                color = CyanBright,
                trackColor = NavyElevated
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    isBangla: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    val pages = listOf(
        Triple(
            txt("৩ডি ও ক্যাজুয়াল গেম খেলুন", "Play 3D & Casual Games"),
            txt(
                "নিয়ন মেট্রো রানার, স্কাই টাওয়ার পার্কুর ও বাংলা জেম মার্জ খেলে XP এবং ভার্চুয়াল কয়েন অর্জন করুন।",
                "Play Neon Metro Runner, Sky Tower Parkour, and Bangla Gem Merge to earn XP and virtual coins."
            ),
            R.drawable.img_game_runner
        ),
        Triple(
            txt("১৪+ বিষয়ে বাংলা কুইজ ও পরীক্ষা", "Bangla Quizzes & Online Exams"),
            txt(
                "মুক্তিযুদ্ধ, বিজ্ঞান, প্রযুক্তি, সাহিত্য ও গণিতসহ ১৪টি বিভাগে কুইজ ও সার্টিফিকেটসহ পরীক্ষা দিন।",
                "Take quizzes across 14 categories and timed online exams with automated evaluation and certificates."
            ),
            R.drawable.img_hero_banner
        ),
        Triple(
            txt("ক্লাউড সিঙ্ক ও স্বচ্ছ ওয়ালেট", "Cloud Sync & Transparent Wallet"),
            txt(
                "Google Sign-In ও Cloud Firestore-এ আপনার সব তথ্য নিরাপদ। রিয়েল ক্যাশ কেবল যাচাইকৃত স্পন্সর ফান্ড থেকে প্রদান করা হয়।",
                "All progress syncs via Google Sign-In & Cloud Firestore. Withdrawable cash comes strictly from verified sponsor funds."
            ),
            R.drawable.img_game_merge
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EarnVerseLogoMark(size = 34.dp)
                Text("EarnVerse BD", style = MaterialTheme.typography.titleMedium)
            }
            FilterChip(
                selected = isBangla,
                onClick = { onToggleLanguage(!isBangla) },
                label = { Text(if (isBangla) "বাংলা / EN" else "EN / বাংলা") },
                modifier = Modifier.testTag("onboarding_lang_toggle")
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val (title, desc, imageRes) = pages[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .height(250.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 460.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            repeat(3) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 28.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onFinish,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text(txt("এড়িয়ে যান", "Skip"))
            }
            Button(
                onClick = {
                    if (pagerState.currentPage < 2) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                },
                modifier = Modifier
                    .weight(2f)
                    .height(52.dp)
                    .testTag("onboarding_next_button")
            ) {
                Text(
                    if (pagerState.currentPage < 2) txt("পরবর্তী", "Next")
                    else txt("শুরু করুন", "Get Started")
                )
            }
        }
    }
}

@Composable
fun GoogleAuthScreen(
    isBangla: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isAttemptingAuto by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAttemptingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAttemptingAuto = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilterChip(
                    selected = isBangla,
                    onClick = { onToggleLanguage(!isBangla) },
                    label = { Text(if (isBangla) "বাংলা" else "English") }
                )
            }

            EarnVerseLogoMark(size = 82.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = txt("EarnVerse BD-তে প্রবেশ করুন", "Sign In to EarnVerse BD"),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = txt(
                    "আপনার গেম স্কোর, বাংলা কুইজ, ওয়ালেট ও অ্যাডমিন কন্ট্রোল ক্লাউডে সিঙ্ক রাখতে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।",
                    "Sign in with Google to sync your games, quizzes, wallet & cloud admin controls."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            GlassStatCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CyanBright.copy(alpha = 0.45f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldReward)
                    Text(
                        text = txt(
                            "নিরাপদ ক্লাউড ফায়ারস্টোর ও জিরো-ট্রাস্ট সুরক্ষা সক্রিয়। মালিক অ্যাকাউন্ট (dg12345678wq@gmail.com) স্বয়ংক্রিয়ভাবে সুপার অ্যাডমিন অ্যাক্সেস পাবে।",
                            "Cloud Firestore & zero-trust protection active. Verified owner email automatically receives Super Admin governance."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (isAttemptingAuto) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(txt("সেশন যাচাই হচ্ছে...", "Checking saved Google session..."), style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> errorMessage = msg }
                )

                errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoseAlert.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = RoseAlert,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
