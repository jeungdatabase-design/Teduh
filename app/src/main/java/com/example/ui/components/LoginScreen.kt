package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.Newsreader

@Composable
fun LoginScreen(
    isBusy: Boolean,
    errorMessage: String,
    onGoogleSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val transition = rememberInfiniteTransition(label = "orbs")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18_000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Whisper-soft atmospheric glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val alpha = if (teduh.isDark) 0.24f else 0.44f
            val r1 = size.maxDimension * 0.50f
            val c1 = Offset(
                x = size.width * (0.05f + 0.06f * drift),
                y = size.height * (0.04f + 0.05f * drift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb1.copy(alpha = alpha), Color.Transparent),
                    center = c1,
                    radius = r1
                ),
                center = c1,
                radius = r1
            )

            val r2 = size.maxDimension * 0.46f
            val c2 = Offset(
                x = size.width * (0.94f - 0.06f * drift),
                y = size.height * (0.94f - 0.05f * drift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb2.copy(alpha = alpha), Color.Transparent),
                    center = c2,
                    radius = r2
                ),
                center = c2,
                radius = r2
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 720.dp
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(480)) + slideInVertically(
                    initialOffsetY = { it / 22 },
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 240f)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = palette.surface.copy(alpha = if (teduh.isDark) 0.96f else 0.99f),
                    border = BorderStroke(1.dp, palette.hairline),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .widthIn(max = if (isWide) 920.dp else 408.dp)
                        .fillMaxWidth()
                ) {
                    if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(540.dp)
                        ) {
                            TabletHeroPane(
                                modifier = Modifier
                                    .weight(1.08f)
                                    .fillMaxHeight()
                            )
                            SignInActionPane(
                                showBrandHeader = true,
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                onGoogleSignIn = onGoogleSignIn,
                                modifier = Modifier
                                    .weight(1f)
                                    .align(Alignment.CenterVertically)
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PhoneHeroArtwork()
                            SignInActionPane(
                                showBrandHeader = false,
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                onGoogleSignIn = onGoogleSignIn,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneHeroArtwork() {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette
    val cardBase = palette.surface.copy(alpha = if (teduh.isDark) 0.96f else 0.99f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(272.dp)
            .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_teduh_login_hero_1797754065697),
            contentDescription = "Suasana tenang Teduh",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Silky editorial fade merging artwork seamlessly into the card surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.48f to cardBase.copy(alpha = 0.12f),
                        0.82f to cardBase.copy(alpha = 0.78f),
                        1.0f to cardBase
                    )
                )
        )
        // Delicate floating brand emblem centered near the bottom fade
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, palette.hairline),
                shadowElevation = 8.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(7.dp)
                ) {
                    TeduhLeafBadge(
                        containerColor = palette.accent,
                        iconColor = palette.accentInk,
                        size = 40.dp
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = Newsreader,
                fontWeight = FontWeight.SemiBold,
                fontSize = 36.sp,
                lineHeight = 40.sp,
                letterSpacing = (-0.6).sp,
                color = palette.ink
            )
        }
    }
}

@Composable
private fun TabletHeroPane(modifier: Modifier = Modifier) {
    val palette = LocalTeduhColors.current.palette
    Box(
        modifier = modifier.clip(RoundedCornerShape(topStart = 36.dp, bottomStart = 36.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_teduh_login_hero_1797754065697),
            contentDescription = "Suasana tenang Teduh",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.heroStart.copy(alpha = 0.28f),
                            palette.heroEnd.copy(alpha = 0.78f)
                        )
                    )
                )
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(44.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .padding(start = 6.dp, end = 16.dp, top = 5.dp, bottom = 5.dp)
            ) {
                TeduhLeafBadge(
                    containerColor = Color.White.copy(alpha = 0.24f),
                    iconColor = Color.White,
                    size = 28.dp
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        letterSpacing = 0.4.sp
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = buildAnnotatedString {
                        append("Tempat menulis yang ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = Color(0xFFD6F3F6))) {
                            append("pelan")
                        }
                        append(" dan ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = Color(0xFFD6F3F6))) {
                            append("rapi")
                        }
                        append(".")
                    },
                    fontFamily = Newsreader,
                    fontSize = 38.sp,
                    lineHeight = 44.sp,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.White.copy(alpha = 0.84f),
                        lineHeight = 24.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun SignInActionPane(
    showBrandHeader: Boolean,
    isBusy: Boolean,
    errorMessage: String,
    onGoogleSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val teduh = LocalTeduhColors.current
    val palette = teduh.palette

    Column(
        modifier = modifier.padding(
            start = 30.dp,
            end = 30.dp,
            top = if (showBrandHeader) 40.dp else 10.dp,
            bottom = 34.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showBrandHeader) {
            TeduhLeafBadge(
                containerColor = palette.accent,
                iconColor = palette.accentInk,
                size = 44.dp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = Newsreader,
                fontWeight = FontWeight.SemiBold,
                fontSize = 34.sp,
                letterSpacing = (-0.5).sp,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Text(
            text = buildAnnotatedString {
                append("Ruang menulis yang ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = palette.accent)) {
                    append("pelan")
                }
                append(" dan ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = palette.accent)) {
                    append("rapi")
                }
                append(".")
            },
            fontFamily = Newsreader,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            color = palette.ink2,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Masuk untuk membuka catatan di semua perangkatmu.",
            style = MaterialTheme.typography.bodySmall.copy(
                color = palette.ink2,
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 260.dp)
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Signature Elevated Pill Google Sign-In CTA with ambient shimmer while connecting
        val btnBg = if (teduh.isDark) Color.White else palette.ink
        val btnFg = if (teduh.isDark) Color(0xFF141818) else Color.White
        val shimmerTransition = rememberInfiniteTransition(label = "loginShimmer")
        val shimmerProgress by shimmerTransition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "loginShimmerOffset"
        )

        Button(
            onClick = onGoogleSignIn,
            enabled = !isBusy,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = btnBg,
                contentColor = btnFg,
                disabledContainerColor = if (teduh.isDark) Color.White.copy(alpha = 0.90f) else palette.ink.copy(alpha = 0.92f),
                disabledContentColor = btnFg
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 6.dp,
                pressedElevation = 2.dp,
                disabledElevation = 4.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .drawWithContent {
                    drawContent()
                    if (isBusy) {
                        val sheenWidth = size.width * 0.42f
                        val x = size.width * shimmerProgress
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    (if (teduh.isDark) palette.accent else Color.White).copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                start = Offset(x - sheenWidth, 0f),
                                end = Offset(x + sheenWidth, size.height)
                            )
                        )
                    }
                }
                .testTag("login_google_button")
        ) {
            AnimatedContent(
                targetState = isBusy,
                transitionSpec = {
                    (fadeIn(tween(220)) togetherWith fadeOut(tween(180)))
                },
                label = "loginBtnState"
            ) { busy ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (busy) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(btnFg.copy(alpha = 0.10f))
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 1.9.dp,
                                color = if (teduh.isDark) palette.accent else Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Menghubungkan ke Google…",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            letterSpacing = 0.1.sp,
                            color = btnFg
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                GoogleLogoMark(modifier = Modifier.size(17.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.login_google),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            letterSpacing = 0.1.sp,
                            color = btnFg
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isBusy && errorMessage.isBlank(),
            enter = fadeIn(tween(240)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(160))
        ) {
            Text(
                text = "Membuka verifikasi aman Google…",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = palette.accent,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 0.1.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        if (errorMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.danger.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(color = palette.danger),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = palette.ink2.copy(alpha = 0.85f),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.login_privacy_note),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = palette.ink2.copy(alpha = 0.90f),
                    fontSize = 12.sp
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
