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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.txt
import com.example.ui.components.EarnVerseLogoMark
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    isReady: Boolean,
    hasCompletedOnboarding: Boolean,
    isLoggedIn: Boolean,
    onNavigateNext: (String) -> Unit
) {
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(isReady) {
        scale.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, tween(450))
        if (isReady) {
            delay(650)
            val route = when {
                !hasCompletedOnboarding -> "onboarding"
                isLoggedIn -> "home"
                else -> "login"
            }
            onNavigateNext(route)
        }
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
            Spacer(modifier = Modifier.height(16.dp))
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
            txt("স্বচ্ছ পুরস্কার ও রেফারেল ওয়ালেট", "Transparent Sponsor Wallet"),
            txt(
                "XP ও ভার্চুয়াল কয়েন গেম অগ্রগতির জন্য। রিয়েল ক্যাশ কেবল যাচাইকৃত স্পন্সর ফান্ড থেকে প্রদান করা হয়।",
                "XP and Virtual Coins power progression. Withdrawable cash comes strictly from verified sponsor budgets."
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
fun LoginScreen(
    isBangla: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onLogin: (String, String) -> Unit,
    onResetPassword: (String, String) -> Unit,
    onNavigateRegister: () -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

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
            EarnVerseLogoMark(size = 72.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = txt("EarnVerse BD-তে লগইন", "Sign In to EarnVerse BD"),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = txt(
                    "আপনার গেমিং, কুইজ ও ওয়ালেট অ্যাকাউন্টে প্রবেশ করুন",
                    "Access your games, quizzes, exams, and reward wallet"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = txt(
                            "ক্লাউড সিঙ্ক ও গুগল সাইন-ইন অনুপস্থিত থাকায় বর্তমানে নিরাপদ অন-ডিভাইস অ্যাকাউন্ট স্টোরেজ সক্রিয় আছে।",
                            "Cloud sync & Google Sign-In are disabled; secure on-device account storage is active."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(txt("ইমেইল বা ইউজারনেম", "Email or Username")) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_identifier_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(txt("পাসওয়ার্ড", "Password")) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = txt("পাসওয়ার্ড দেখুন", "Toggle password")
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showResetDialog = true }) {
                    Text(txt("পাসওয়ার্ড ভুলে গেছেন?", "Forgot password?"))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onLogin(identifier, password) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_submit_button")
            ) {
                Icon(Icons.Default.Login, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(txt("লগইন করুন", "Sign In"))
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onNavigateRegister,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("go_to_register_button")
            ) {
                Text(txt("নতুন অ্যাকাউন্ট তৈরি করুন", "Create New Account"))
            }
        }
    }

    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(txt("পাসওয়ার্ড রিসেট", "Reset Password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(txt("নিবন্ধিত ইমেইল", "Registered Email")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(txt("নতুন পাসওয়ার্ড (৬+ অক্ষর)", "New Password (6+ chars)")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onResetPassword(resetEmail, newPass)
                    showResetDialog = false
                }) {
                    Text(txt("আপডেট করুন", "Update"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(txt("বাতিল", "Cancel"))
                }
            }
        )
    }
}

@Composable
fun RegisterScreen(
    onRegister: (username: String, email: String, password: String, referralCode: String?) -> Unit,
    onNavigateLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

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
            EarnVerseLogoMark(size = 64.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = txt("নতুন অ্যাকাউন্ট নিবন্ধন", "Create EarnVerse BD Account"),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(txt("ইউজারনেম (সর্বনিম্ন ৩ অক্ষর)", "Username (min 3 chars)")) },
                    leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_username_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(txt("ইমেইল ঠিকানা", "Email Address")) },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_email_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(txt("পাসওয়ার্ড (৬+ অক্ষর)", "Password (6+ chars)")) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_password_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = referralCode,
                    onValueChange = { referralCode = it },
                    label = { Text(txt("রেফারেল কোড (ঐচ্ছিক)", "Referral Code (Optional)")) },
                    leadingIcon = { Icon(Icons.Default.CardGiftcard, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_referral_input")
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { onRegister(username, email, password, referralCode.ifBlank { null }) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("register_submit_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(txt("অ্যাকাউন্ট তৈরি করুন", "Register Now"))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            TextButton(
                onClick = onNavigateLogin,
                modifier = Modifier.testTag("back_to_login_button")
            ) {
                Text(txt("আগে থেকেই অ্যাকাউন্ট আছে? লগইন করুন", "Already registered? Sign In"))
            }
        }
    }
}
