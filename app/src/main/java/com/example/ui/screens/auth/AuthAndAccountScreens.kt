package com.example.ui.screens.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppPreferences
import com.example.data.model.HashAccount
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.TalqentAvatar
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape
import java.util.Locale

private data class IntroSlide(
    val icon: ImageVector,
    val eyebrow: String,
    val title: String,
    val desc: String
)

private val introSlides = listOf(
    IntroSlide(
        Icons.Rounded.Lock,
        "End-to-end encrypted",
        "Private conversations, calm by design",
        "Chats, voice notes, and calls stay on your terms with App Lock, hidden vaults, and zero noise."
    ),
    IntroSlide(
        Icons.Rounded.VideoCall,
        "Crystal-clear rooms",
        "Voice & video calls without clutter",
        "Start 1-on-1 calls or scheduled video rooms in one tap with low-latency audio."
    ),
    IntroSlide(
        Icons.Rounded.AutoAwesome,
        "Built-in intelligence",
        "Summarize, draft, and stay organized",
        "Catch up on unread threads, schedule messages, and manage channels effortlessly."
    )
)

private val CleanWhiteBg = Color(0xFFFFFFFF)
private val CleanSurfaceSoft = Color(0xFFF6F6F9)
private val CleanBorder = Color(0xFFE7E7EE)
private val CleanInk = Color(0xFF0B0B0D)
private val CleanMuted = Color(0xFF6A6A74)

/** Screen 31: Talqent — Intro (Pure Clean White) */
@Composable
fun AuthIntroScreen(
    onOpenHashSignup: () -> Unit,
    onOpenHashLogin: () -> Unit,
    onQuickDemoLogin: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    var slideIndex by remember { mutableIntStateOf(0) }
    val slide = introSlides[slideIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CleanWhiteBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Clean Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TalqentMascotImage(size = 34.dp, contentDescription = "Talqent")
                    Text(
                        text = "Talqent",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = CleanInk
                    )
                }
                TextButton(
                    onClick = {
                        when {
                            onBack != null -> onBack()
                            onQuickDemoLogin != null -> onQuickDemoLogin()
                            else -> onOpenHashLogin()
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(if (onBack != null) "intro_back_button" else "demo_hash_login_button")
                ) {
                    Text(
                        text = if (onBack != null) "Back" else "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = CleanMuted
                    )
                }
            }

            // Center Hero Mascot + Clean Editorial Copy
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                TalqentMascotImage(
                    size = 168.dp,
                    contentDescription = "Talqent message mascot"
                )

                Surface(
                    color = CleanSurfaceSoft,
                    shape = PillShape,
                    border = BorderStroke(1.dp, CleanBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = null,
                            tint = CleanInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = slide.eyebrow,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = CleanInk
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp
                        ),
                        color = CleanInk,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = slide.desc,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        color = CleanMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // Slide Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    introSlides.indices.forEach { i ->
                        val active = i == slideIndex
                        val w by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = tween(180),
                            label = "dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(w)
                                .clip(PillShape)
                                .background(if (active) CleanInk else Color(0xFFDADAE3))
                                .clickable { slideIndex = i }
                        )
                    }
                }
            }

            // Bottom Clean CTAs
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenHashSignup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_hash_signup"),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CleanInk,
                        contentColor = CleanWhiteBg
                    )
                ) {
                    Text(
                        "Get started",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { slideIndex = (slideIndex + 1) % introSlides.size },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("intro_next_btn"),
                        shape = PillShape,
                        border = BorderStroke(1.dp, CleanBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CleanWhiteBg,
                            contentColor = CleanInk
                        )
                    ) {
                        Text(
                            "Next",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenHashLogin,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("open_hash_login"),
                        shape = PillShape,
                        border = BorderStroke(1.dp, CleanBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CleanSurfaceSoft,
                            contentColor = CleanInk
                        )
                    ) {
                        Text(
                            "Sign in with hash",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}

/** Screen 28: Talqent — Hash Login (Pure Clean White) */
@Composable
fun HashLoginScreen(
    currentHash: String = "",
    savedAccounts: List<HashAccount>,
    onLoginWithHash: (String) -> Boolean,
    onOpenSignup: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var hashInput by remember(currentHash) { mutableStateOf(currentHash) }
    var masked by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CleanWhiteBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Back Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = CleanInk
                    )
                }
                Text(
                    "Talqent",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CleanInk
                )
                Spacer(Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TalqentMascotImage(size = 96.dp, contentDescription = "Talqent")
                Spacer(Modifier.height(14.dp))
                Text(
                    "Welcome back",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = CleanInk,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Enter your private login hash to continue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(28.dp))

                // Clean White Form Card
                Surface(
                    color = CleanWhiteBg,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CleanBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Login hash",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = CleanInk
                            )
                            Text(
                                text = if (masked) "Show" else "Hide",
                                style = MaterialTheme.typography.labelLarge,
                                color = CleanMuted,
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { masked = !masked }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        OutlinedTextField(
                            value = if (masked && hashInput.isNotEmpty()) "••••-••••-••••-••••" else hashInput,
                            onValueChange = {
                                if (!masked) {
                                    hashInput = it.uppercase(Locale.US)
                                    errorMsg = null
                                }
                            },
                            placeholder = {
                                Text(
                                    "TQ-8F3A-91C2-E4B7",
                                    style = MonoLabelStyle,
                                    color = Color(0xFFA2A2AD)
                                )
                            },
                            textStyle = MonoLabelStyle.copy(fontSize = 14.sp, color = CleanInk),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CleanSurfaceSoft,
                                unfocusedContainerColor = CleanSurfaceSoft,
                                focusedBorderColor = CleanInk,
                                unfocusedBorderColor = CleanBorder,
                                cursorColor = CleanInk,
                                focusedTextColor = CleanInk,
                                unfocusedTextColor = CleanInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hash_login_input"),
                            shape = RoundedCornerShape(16.dp)
                        )

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text?.trim()
                                    masked = false
                                    hashInput = if (!pasted.isNullOrBlank()) pasted.uppercase(Locale.US)
                                    else "TQ-8F3A-91C2-E4B7"
                                    errorMsg = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hash_paste_btn"),
                                shape = PillShape,
                                border = BorderStroke(1.dp, CleanBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CleanWhiteBg,
                                    contentColor = CleanInk
                                )
                            ) {
                                Text("Paste", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = {
                                    masked = false
                                    hashInput = "TQ-8F3A-91C2-E4B7"
                                    errorMsg = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hash_qr_btn"),
                                shape = PillShape,
                                border = BorderStroke(1.dp, CleanBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CleanWhiteBg,
                                    contentColor = CleanInk
                                )
                            ) {
                                Text("Scan QR", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Button(
                            onClick = {
                                val clean = hashInput.trim()
                                if (clean.length < 6) {
                                    errorMsg = "Please enter a valid hash (e.g. TQ-8F3A-91C2-E4B7)."
                                } else if (!onLoginWithHash(clean)) {
                                    errorMsg = "Hash not found on this device. Tap Create account or choose a saved hash below."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("verify_hash_button"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanInk,
                                contentColor = CleanWhiteBg
                            )
                        ) {
                            Text(
                                "Sign in",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                if (savedAccounts.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = CleanSurfaceSoft,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, CleanBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = CleanInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Saved on this device",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = CleanInk
                                )
                            }
                            savedAccounts.forEachIndexed { idx, acc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            hashInput = acc.hashId
                                            onLoginWithHash(acc.hashId)
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                        .testTag("saved_hash_${acc.hashId}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TalqentAvatar(acc.displayName.take(2), "teal", 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            acc.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CleanInk
                                        )
                                        Text(
                                            acc.hashId,
                                            style = MonoLabelStyle.copy(fontSize = 11.sp),
                                            color = CleanMuted
                                        )
                                    }
                                    Text(
                                        "Tap",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CleanInk
                                    )
                                }
                                if (idx < savedAccounts.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(CleanBorder)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (onOpenSignup != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = onOpenSignup,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("login_to_signup_btn")
                    ) {
                        Text(
                            "New here? Create account",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = CleanInk
                        )
                    }
                }
            }
        }
    }
}

/** Screen 29: Talqent — Hash Signup (Pure Clean White) */
@Composable
fun HashSignupScreen(
    initialHash: String,
    initialDisplayName: String = "",
    isSignedInRotate: Boolean = false,
    onGenerateHash: () -> String,
    onCreateOrSave: (displayName: String, hashId: String) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var handle by remember { mutableStateOf("@rohan_s") }
    var generatedHash by remember(initialHash) { mutableStateOf(initialHash.ifBlank { onGenerateHash() }) }
    var copied by remember { mutableStateOf(false) }
    var savedAck by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CleanWhiteBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = CleanInk
                    )
                }
                Text(
                    "Talqent",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CleanInk
                )
                Spacer(Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TalqentMascotImage(size = 88.dp, contentDescription = "Talqent")
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isSignedInRotate) "Rotate your hash" else "Create your account",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 27.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = CleanInk,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isSignedInRotate) {
                        "Generate a fresh private hash for this device."
                    } else {
                        "No phone number required — just your private hash."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                Surface(
                    color = CleanWhiteBg,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CleanBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!isSignedInRotate) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Name") },
                                placeholder = { Text("Rohan Sharma", color = Color(0xFFA2A2AD)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CleanSurfaceSoft,
                                    unfocusedContainerColor = CleanSurfaceSoft,
                                    focusedBorderColor = CleanInk,
                                    unfocusedBorderColor = CleanBorder,
                                    cursorColor = CleanInk,
                                    focusedTextColor = CleanInk,
                                    unfocusedTextColor = CleanInk,
                                    focusedLabelColor = CleanInk,
                                    unfocusedLabelColor = CleanMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hash_signup_name_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                            OutlinedTextField(
                                value = handle,
                                onValueChange = { handle = it },
                                label = { Text("Handle") },
                                placeholder = { Text("@rohan_s", color = Color(0xFFA2A2AD)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CleanSurfaceSoft,
                                    unfocusedContainerColor = CleanSurfaceSoft,
                                    focusedBorderColor = CleanInk,
                                    unfocusedBorderColor = CleanBorder,
                                    cursorColor = CleanInk,
                                    focusedTextColor = CleanInk,
                                    unfocusedTextColor = CleanInk,
                                    focusedLabelColor = CleanInk,
                                    unfocusedLabelColor = CleanMuted
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }

                        // Crisp Hash Display Tile
                        Surface(
                            color = CleanSurfaceSoft,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, CleanBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Your hash",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                        color = CleanInk
                                    )
                                    Text(
                                        text = "Regenerate",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CleanMuted,
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .clickable {
                                                generatedHash = onGenerateHash()
                                                copied = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("rotate_hash_button")
                                    )
                                }
                                Text(
                                    text = generatedHash,
                                    style = MonoLabelStyle.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = CleanInk
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(generatedHash))
                                        copied = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("copy_hash_button"),
                                    shape = PillShape,
                                    border = BorderStroke(1.dp, CleanBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CleanWhiteBg,
                                        contentColor = CleanInk
                                    )
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = CleanInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (copied) "Copied!" else "Copy hash",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { savedAck = !savedAck }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = savedAck,
                                onCheckedChange = { savedAck = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = CleanInk,
                                    checkmarkColor = CleanWhiteBg,
                                    uncheckedColor = Color(0xFFB5B5C0)
                                )
                            )
                            Text(
                                "I saved my hash safely",
                                style = MaterialTheme.typography.bodySmall,
                                color = CleanMuted
                            )
                        }

                        Button(
                            onClick = {
                                val nameToUse = displayName.trim().ifBlank { "Talqent User" }
                                onCreateOrSave(nameToUse, generatedHash)
                            },
                            enabled = savedAck,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_hash_button"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanInk,
                                contentColor = CleanWhiteBg,
                                disabledContainerColor = Color(0xFFE3E3EA),
                                disabledContentColor = Color(0xFF9A9AA6)
                            )
                        ) {
                            Text(
                                if (isSignedInRotate) "Save new hash" else "Create account",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (isSignedInRotate) "Back to accounts" else "Already have a hash? Sign in",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = CleanInk
                    )
                }
            }
        }
    }
}

/** Screen 34: App Lock PIN Gate */
@Composable
fun AppLockScreen(
    expectedHash: String,
    hashPinFn: (String) -> String,
    onUnlocked: () -> Unit,
    biometricEnabled: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val g = LocalTalqentGlass.current
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        if (com.example.util.BiometricHelper.canAuthenticate(context)) {
            com.example.util.BiometricHelper.authenticate(
                context = context,
                onSuccess = onUnlocked,
                onFallback = { msg -> error = msg }
            )
        } else {
            error = "Use your 4-digit PIN on this device."
        }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && com.example.util.BiometricHelper.canAuthenticate(context)) {
            triggerBiometric()
        }
    }

    fun pressDigit(d: String) {
        error = null
        if (pin.length < 4) {
            val next = pin + d
            pin = next
            if (next.length == 4) {
                if (expectedHash.isBlank() || hashPinFn(next) == expectedHash) {
                    onUnlocked()
                } else {
                    error = "Incorrect PIN. Try again."
                    pin = ""
                }
            }
        }
    }

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                if (onBack != null) {
                    TextButton(onClick = onBack) { Text("Back", color = g.brand) }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(g.brand.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = g.brand, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Talqent Locked", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text("Enter your 4-digit passcode to continue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) g.brand else Color.Transparent)
                                .border(2.dp, if (filled) g.brand else MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { d ->
                            Surface(
                                onClick = { pressDigit(d) },
                                shape = CircleShape,
                                color = g.glassPill,
                                modifier = Modifier.size(72.dp).testTag("lock_key_$d")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d, style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { triggerBiometric() },
                        shape = CircleShape,
                        color = g.brand.copy(alpha = 0.14f),
                        modifier = Modifier.size(72.dp).testTag("lock_bio_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = "Unlock", tint = g.brand, modifier = Modifier.size(28.dp))
                        }
                    }
                    Surface(
                        onClick = { pressDigit("0") },
                        shape = CircleShape,
                        color = g.glassPill,
                        modifier = Modifier.size(72.dp).testTag("lock_key_0")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("0", style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Surface(
                        onClick = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.size(72.dp).testTag("lock_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** Screen 35: Lock Setup */
@Composable
fun LockSetupScreen(
    preferences: AppPreferences,
    hashPinFn: (String) -> String,
    onUpdatePrefs: (Map<String, Any>, String) -> Unit,
    onPreviewLock: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var newPin by remember { mutableStateOf("") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Lock Setup", "Passcode & biometrics", onBack = onBack)
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassPanel(contentPadding = PaddingValues(8.dp)) {
                    GlassToggleRow(
                        icon = Icons.Rounded.Lock,
                        title = "Enable App Lock",
                        subtitle = "Require PIN when opening Talqent",
                        checked = preferences.appLockEnabled,
                        onCheckedChange = { enabled ->
                            onUpdatePrefs(mapOf("appLockEnabled" to enabled), if (enabled) "App lock enabled" else "App lock disabled")
                        },
                        testTag = "toggle_app_lock"
                    )
                    GlassDivider()
                    GlassToggleRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric Unlock",
                        subtitle = "Allow quick face or fingerprint check",
                        checked = preferences.biometricEnabled,
                        onCheckedChange = { onUpdatePrefs(mapOf("biometricEnabled" to it), "Biometrics updated") },
                        testTag = "toggle_biometrics"
                    )
                }

                GlassPanel {
                    Text("Set 4-digit passcode", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_pin_input"),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (newPin.length == 4) {
                                onUpdatePrefs(
                                    mapOf("appLockEnabled" to true, "appLockPinHash" to hashPinFn(newPin)),
                                    "PIN saved & app lock enabled"
                                )
                                newPin = ""
                            }
                        },
                        enabled = newPin.length == 4,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_pin_button"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) {
                        Text("Save Passcode")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onPreviewLock,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_lock_button"),
                        shape = PillShape
                    ) {
                        Text("Test Lock Screen", color = g.brand)
                    }
                }
            }
        }
    }
}

/** Screen 1: Accounts */
@Composable
fun AccountsScreen(
    profile: UserProfile,
    savedCount: Int,
    onOpenSwitchAccount: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenHashLogin: () -> Unit,
    onOpenHashSignup: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Accounts", "Hash identity & active session", onBack = onBack)
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TalqentAvatar(profile.avatarInitials, "teal", 56.dp, online = true, frameStyle = profile.frameStyle)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(profile.handle, style = MaterialTheme.typography.bodySmall, color = g.brand)
                            Text("Hash-only local account", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = g.onlineGreen)
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(color = g.avatarTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Hash: ${profile.hashCodeId}",
                            style = MonoLabelStyle,
                            color = g.avatarInk,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                GlassPanel(contentPadding = PaddingValues(8.dp)) {
                    GlassRowItem(
                        Icons.Rounded.SwitchAccount,
                        "Switch Account",
                        "$savedCount hash account${if (savedCount == 1) "" else "s"} on this device",
                        onClick = onOpenSwitchAccount,
                        testTag = "accounts_switch"
                    )
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Devices, "Linked Devices", "Manage authorized phones & laptops", onClick = onOpenDevices, testTag = "accounts_devices")
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Key, "Hash Login", "Open another saved hash ID", onClick = onOpenHashLogin, testTag = "accounts_hash_login")
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.PersonAdd, "Rotate Identity Hash", "Generate a fresh login hash", onClick = onOpenHashSignup, testTag = "accounts_hash_signup")
                }
            }
        }
    }
}

/** Screen 52: Switch Account (Local Hash Switcher + Sign Out) */
@Composable
fun SwitchAccountScreen(
    profile: UserProfile,
    savedAccounts: List<HashAccount>,
    onSwitchAccount: (String) -> Unit,
    onAddHashAccount: () -> Unit,
    onSignedOut: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Switch Account", "Local hash session manager", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassPanel {
                    Text("Currently signed in", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TalqentAvatar(profile.avatarInitials, "teal", 48.dp, online = true)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(profile.hashCodeId, style = MonoLabelStyle.copy(fontSize = 11.sp), color = g.brand)
                        }
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = g.onlineGreen)
                    }
                }

                val otherAccounts = savedAccounts.filterNot { it.hashId.equals(profile.hashCodeId, ignoreCase = true) }
                if (otherAccounts.isNotEmpty()) {
                    GlassPanel(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            "Switch to another hash",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                        otherAccounts.forEachIndexed { idx, acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSwitchAccount(acc.hashId)
                                        onBack()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("switch_to_${acc.hashId}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TalqentAvatar(acc.displayName.take(2), "sage", 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(acc.hashId, style = MonoLabelStyle.copy(fontSize = 11.sp), color = g.brand)
                                }
                                Text("Switch", style = MaterialTheme.typography.labelLarge, color = g.brand)
                            }
                            if (idx < otherAccounts.lastIndex) GlassDivider()
                        }
                    }
                }

                GlassPanel {
                    Button(
                        onClick = onAddHashAccount,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_hash_account_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create New Hash Account")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignedOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_btn"),
                        shape = PillShape
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = g.danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = g.danger)
                    }
                }
            }
        }
    }
}
