package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.appTypography
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.CurrencyFormatter

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onSkip: () -> Unit = {},
    viewModel: MainViewModel? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    // Optional ViewModel integration for persistent language switching
    val mainViewModel = viewModel ?: runCatching {
        androidx.lifecycle.viewmodel.compose.viewModel<MainViewModel>()
    }.getOrNull()

    val settings by mainViewModel?.settings?.collectAsState() ?: remember { mutableStateOf(null) }

    var currentLanguage by remember(settings?.language) {
        mutableStateOf(settings?.language ?: CurrencyFormatter.currentLanguage)
    }

    val isBangla = currentLanguage == AppLanguage.BANGLA

    val isManagerSigningIn by AuthManager.isSigningInFlow.collectAsState()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    val showSigningIn = isLoading || isManagerSigningIn

    LaunchedEffect(isManagerSigningIn) {
        if (!isManagerSigningIn && isLoading) {
            isLoading = false
        }
    }

    val handleSelectLanguage: (AppLanguage) -> Unit = { selected ->
        currentLanguage = selected
        CurrencyFormatter.currentLanguage = selected
        mainViewModel?.setLanguage(selected)
        showLanguageMenu = false
    }

    val handleGoogleSignIn: () -> Unit = {
        if (!showSigningIn) {
            isLoading = true
            errorMessage = null
            AuthManager.onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { error ->
                    isLoading = false
                    errorMessage = error
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                }
            )
        }
    }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = appTypography(currentLanguage)
    ) {
        // Full-screen root container extending edge-to-edge behind system bars
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE8F1FD))
                .testTag("auth_screen")
        ) {
            val isLandscape = maxWidth > maxHeight
            val backgroundResId = if (isLandscape) {
                R.drawable.bg_welcome_screen_landscape
            } else {
                R.drawable.bg_welcome_screen_portrait
            }

            // 1. Orientation-aware full-bleed background image
            Image(
                painter = painterResource(id = backgroundResId),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )

            // 2. Responsive, safe-area-aware, scrollable overlay UI
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val safeHeight = maxHeight

                if (isLandscape) {
                    // Landscape split layout: left pane keeps the 3D wallet artwork unobstructed;
                    // right pane hosts scrollable branding, buttons, and footer without overlap.
                    Row(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Unobstructed showcase for the landscape 3D wallet & coin artwork on the left
                        Spacer(
                            modifier = Modifier
                                .weight(0.47f)
                                .fillMaxHeight()
                        )

                        // Scrollable right column for all interactive controls & branding
                        Column(
                            modifier = Modifier
                                .weight(0.53f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 420.dp)
                                    .heightIn(min = safeHeight)
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Upper-right language switcher
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    AuthLanguageSelector(
                                        isBangla = isBangla,
                                        expanded = showLanguageMenu,
                                        onOpen = { showLanguageMenu = true },
                                        onDismiss = { showLanguageMenu = false },
                                        onSelectLanguage = handleSelectLanguage
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Center stack: Title, Tagline, and Action Buttons
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AuthBrandingHeader(
                                        isBangla = isBangla,
                                        compact = true
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    AuthActionButtons(
                                        isBangla = isBangla,
                                        showSigningIn = showSigningIn,
                                        errorMessage = errorMessage,
                                        compact = true,
                                        onGoogleSignInClick = handleGoogleSignIn,
                                        onSkipClick = onSkip
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                AuthFooter(compact = true)
                            }
                        }
                    }
                } else {
                    // Portrait layout: scrollable vertical column preserving centered wallet space
                    val portraitArtworkGap = (safeHeight * 0.34f).coerceIn(190.dp, 310.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 480.dp)
                                .heightIn(min = safeHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top group: Language selector + Branding above the centered wallet
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp, end = 20.dp, start = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    AuthLanguageSelector(
                                        isBangla = isBangla,
                                        expanded = showLanguageMenu,
                                        onOpen = { showLanguageMenu = true },
                                        onDismiss = { showLanguageMenu = false },
                                        onSelectLanguage = handleSelectLanguage
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                AuthBrandingHeader(
                                    isBangla = isBangla,
                                    compact = false
                                )
                            }

                            // Open unobstructed showcase space for the portrait 3D wallet & coins
                            Spacer(modifier = Modifier.height(portraitArtworkGap))

                            // Bottom group: Action buttons + Developer & Bangladesh footer
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AuthActionButtons(
                                    isBangla = isBangla,
                                    showSigningIn = showSigningIn,
                                    errorMessage = errorMessage,
                                    compact = false,
                                    onGoogleSignInClick = handleGoogleSignIn,
                                    onSkipClick = onSkip
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                AuthFooter(compact = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthLanguageSelector(
    isBangla: Boolean,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    // Anchor Box strictly wrapping the pill so DropdownMenu opens directly underneath it
    Box(
        modifier = Modifier.wrapContentSize(Alignment.TopEnd)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 1.5.dp,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpen)
                .testTag("language_selector_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = "Language",
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val languageLabel = if (isBangla) "বাংলা" else "English"
                Text(
                    text = languageLabel,
                    fontFamily = bilingualFontFamily(languageLabel, fallback = OutfitFontFamily),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier
                .background(Color.White)
                .testTag("language_dropdown_menu")
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "English",
                        fontFamily = OutfitFontFamily,
                        fontWeight = if (!isBangla) FontWeight.Bold else FontWeight.Normal,
                        color = if (!isBangla) Color(0xFF0075FF) else Color(0xFF0F172A)
                    )
                },
                onClick = { onSelectLanguage(AppLanguage.ENGLISH) }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "বাংলা (Bangla)",
                        fontFamily = NotoSansBengaliFontFamily,
                        fontWeight = if (isBangla) FontWeight.Bold else FontWeight.Normal,
                        color = if (isBangla) Color(0xFF0075FF) else Color(0xFF0F172A)
                    )
                },
                onClick = { onSelectLanguage(AppLanguage.BANGLA) }
            )
        }
    }
}

@Composable
private fun AuthBrandingHeader(
    isBangla: Boolean,
    compact: Boolean
) {
    val taglineText = if (isBangla) "আপনার অর্থ, আপনার নিয়ন্ত্রণ।" else "Your Money, Your Control."

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = if (compact) 8.dp else 24.dp)
    ) {
        Text(
            text = "Hishab Pati",
            fontFamily = OutfitFontFamily,
            fontSize = if (compact) 28.sp else 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0F172A),
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))

        Text(
            text = taglineText,
            fontFamily = bilingualFontFamily(taglineText, fallback = OutfitFontFamily),
            fontSize = if (compact) 14.sp else 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthActionButtons(
    isBangla: Boolean,
    showSigningIn: Boolean,
    errorMessage: String?,
    compact: Boolean,
    onGoogleSignInClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val buttonHeight = if (compact) 48.dp else 58.dp
    val buttonShape = RoundedCornerShape(if (compact) 24.dp else 30.dp)
    val signInText = if (isBangla) "গুগল দিয়ে সাইন ইন করুন" else "Sign in with Google"
    val signingInText = if (isBangla) "সাইন ইন হচ্ছে..." else "Signing in..."
    val skipText = if (isBangla) "এখনই এড়িয়ে যান • লগইন ছাড়াই ব্যবহার করুন" else "Skip for now • Use without login"

    Column(
        modifier = if (compact) {
            Modifier
                .widthIn(max = 292.dp)
                .fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Error message banner if authentication encounters an issue
        AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            errorMessage?.let { errorText ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (compact) 8.dp else 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEE2E2),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                ) {
                    Text(
                        text = errorText,
                        fontFamily = bilingualFontFamily(errorText, fallback = OutfitFontFamily),
                        color = Color(0xFF991B1B),
                        fontSize = if (compact) 12.sp else 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Primary Blue Button: Google G logo + "Sign in with Google" + right arrow
        Surface(
            shape = buttonShape,
            shadowElevation = if (compact) 2.5.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonHeight)
                .testTag("google_sign_in_button"),
            onClick = onGoogleSignInClick
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF007DFE),
                                Color(0xFF005BF5)
                            )
                        )
                    )
                    .padding(horizontal = if (compact) 9.dp else 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // White circular badge containing official Google G logo
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(if (compact) 30.dp else 38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_google_g),
                                contentDescription = "Google Logo",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(end = if (compact) 5.dp else 6.dp)
                            .size(if (compact) 17.dp else 22.dp)
                    )
                }

                // Centered label padded safely inside the left badge & right arrow
                if (showSigningIn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = if (compact) 36.dp else 44.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                            color = Color.White,
                            strokeWidth = if (compact) 2.dp else 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = signingInText,
                            fontFamily = bilingualFontFamily(signingInText, fallback = OutfitFontFamily),
                            fontSize = if (compact) 13.5.sp else 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = signInText,
                        fontFamily = bilingualFontFamily(signInText, fallback = OutfitFontFamily),
                        fontSize = if (compact) 13.5.sp else 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = if (compact) 36.dp else 44.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 9.dp else 13.dp))

        // Secondary White Outlined Button: "Skip for now • Use without login" + right arrow
        Surface(
            shape = buttonShape,
            color = Color.White,
            shadowElevation = 0.5.dp,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonHeight)
                .testTag("skip_login_button"),
            onClick = onSkipClick
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compact) 14.dp else 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(if (compact) 17.dp else 22.dp)
                    )
                }

                Text(
                    text = skipText,
                    fontFamily = bilingualFontFamily(skipText, fallback = OutfitFontFamily),
                    fontSize = if (compact) 12.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        end = if (compact) 22.dp else 28.dp,
                        start = if (compact) 4.dp else 8.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun AuthFooter(
    compact: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (compact) 4.dp else 18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Developed by",
                fontFamily = OutfitFontFamily,
                fontSize = if (compact) 11.sp else 11.5.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF64748B),
                lineHeight = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Khan Istiak Shahabuddin",
                fontFamily = OutfitFontFamily,
                fontSize = if (compact) 13.5.sp else 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                letterSpacing = (-0.2).sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(if (compact) 10.dp else 20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 32.dp else 44.dp)
                    .height(1.dp)
                    .background(Color(0xFF94A3B8).copy(alpha = 0.75f))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Made with ❤️ in Bangladesh",
                fontFamily = OutfitFontFamily,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(if (compact) 32.dp else 44.dp)
                    .height(1.dp)
                    .background(Color(0xFF94A3B8).copy(alpha = 0.75f))
            )
        }
    }
}
