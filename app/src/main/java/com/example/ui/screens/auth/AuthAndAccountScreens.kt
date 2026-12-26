package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppPreferences
import com.example.data.model.HashAccount
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.MascotMood
import com.example.ui.components.TalqentAnimatedMascot
import com.example.ui.components.TalqentAvatar
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape
import com.example.ui.viewmodel.TalqentValidation
import com.example.ui.viewmodel.UsernameCheckState
import java.util.Locale

@Composable
private fun clearGlassFieldColors(): TextFieldColors {
    val g = LocalTalqentGlass.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (g.isDark) Color(0x38FFFFFF) else Color(0x280B0B0D)
    val focusFill = if (g.isDark) Color(0x28FFFFFF) else Color.White.copy(alpha = 0.36f)
    val idleFill = if (g.isDark) Color(0x16FFFFFF) else Color.White.copy(alpha = 0.16f)
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = focusFill,
        unfocusedContainerColor = idleFill,
        focusedBorderColor = g.brand,
        unfocusedBorderColor = hairline,
        cursorColor = g.brand,
        focusedTextColor = ink,
        unfocusedTextColor = ink,
        focusedLabelColor = ink,
        unfocusedLabelColor = muted,
        focusedLeadingIconColor = ink,
        unfocusedLeadingIconColor = muted,
        focusedTrailingIconColor = ink,
        unfocusedTrailingIconColor = muted
    )
}

/** Screen 31: Talqent — Clean Open Auth Gate (no white box behind buttons, elevated CTAs) */
@Composable
fun AuthIntroScreen(
    onOpenHashSignup: () -> Unit,
    onOpenHashLogin: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onQuickDemoLogin: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    val g = LocalTalqentGlass.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (g.isDark) Color(0x40FFFFFF) else Color(0x300B0B0D)

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Optional Back Bar (only when opened from Settings -> Accounts)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("intro_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ink
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1.05f))

            // Character seated on Telegram paper plane with waves behind the plane + Brand Wordmark
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TalqentPaperPlaneHero(
                    enableTakeoffLoop = true,
                    initialDelayMs = 600L,
                    repeatPauseMs = 2000L,
                    showGroundShadow = true
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Talqent",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.9).sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Simple, private messaging.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        letterSpacing = 0.1.sp
                    ),
                    color = muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }

            Spacer(Modifier.height(44.dp))

            // Elevated Frameless Buttons — Zero white card behind them
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onOpenHashSignup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_hash_signup"),
                    shape = PillShape,
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = g.brand,
                        contentColor = g.onBrand
                    )
                ) {
                    Text(
                        text = "Sign up",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                OutlinedButton(
                    onClick = onOpenHashLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_hash_login"),
                    shape = PillShape,
                    border = BorderStroke(1.2.dp, hairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = ink
                    )
                ) {
                    Text(
                        text = "Log in",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(Modifier.weight(0.75f))
        }
    }
}

/** Screen 28: Talqent — Hash Login (Clean Open Modern Glass, zero white card) */
@Composable
fun HashLoginScreen(
    currentHash: String = "",
    savedAccounts: List<HashAccount>,
    onLoginWithHash: (String) -> Boolean,
    onLoginWithHashAsync: ((String, (Boolean, String?) -> Unit) -> Unit)? = null,
    onLoginWith2faAsync: ((hash: String, totpCode: String?, backupCode: String?, (Boolean, Boolean, String?) -> Unit) -> Unit)? = null,
    onOpenSignup: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (g.isDark) Color(0x38FFFFFF) else Color(0x280B0B0D)
    val clipboard = LocalClipboardManager.current
    var hashInput by remember(currentHash) { mutableStateOf(currentHash) }
    var masked by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var requires2fa by remember { mutableStateOf(false) }
    var useBackupCode by remember { mutableStateOf(false) }
    var twoFaInput by remember { mutableStateOf("") }

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ink
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val loginMood = when {
                    verifying -> MascotMood.SEND_DASH
                    errorMsg != null -> MascotMood.ERROR
                    masked || requires2fa -> MascotMood.SHY
                    else -> MascotMood.IDLE
                }
                val loginGazeX = if (hashInput.isNotEmpty() && !masked && !verifying && errorMsg == null) {
                    (-0.055f + (hashInput.length.coerceAtMost(24) / 24f) * 0.12f)
                } else 0f
                val loginGazeY = if (hashInput.isNotEmpty() && !masked && !verifying && errorMsg == null) 0.042f else 0f
                TalqentAnimatedMascot(
                    size = 94.dp,
                    mood = loginMood,
                    showGroundShadow = true,
                    enableTapBounce = true,
                    externalEyeLookX = loginGazeX,
                    externalEyeLookY = loginGazeY,
                    contentDescription = "Talqent"
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (requires2fa) "Two-factor check" else "Log in",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (requires2fa) {
                        if (useBackupCode) "Enter one single-use backup code."
                        else "Enter the 6-digit code from your authenticator app."
                    } else {
                        "Enter your hash to open your chats."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(28.dp))

                if (requires2fa) {
                    OutlinedTextField(
                        value = twoFaInput,
                        onValueChange = { raw ->
                            twoFaInput = if (useBackupCode) raw.take(32) else raw.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text(if (useBackupCode) "Backup code" else "6-digit code") },
                        placeholder = {
                            Text(
                                text = if (useBackupCode) "Enter backup code" else "123456",
                                style = MonoLabelStyle,
                                color = muted.copy(alpha = 0.65f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (useBackupCode) KeyboardType.Text else KeyboardType.NumberPassword
                        ),
                        textStyle = MonoLabelStyle.copy(fontSize = 18.sp, color = ink),
                        singleLine = true,
                        colors = clearGlassFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("two_factor_login_input"),
                        shape = RoundedCornerShape(18.dp)
                    )

                    if (errorMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errorMsg ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val cleanHash = hashInput.trim()
                            val cleanCode = twoFaInput.trim()
                            if ((!useBackupCode && cleanCode.length != 6) || (useBackupCode && cleanCode.length < 6)) {
                                errorMsg = if (useBackupCode) "Enter a valid backup code." else "Enter the 6-digit authenticator code."
                            } else if (onLoginWith2faAsync != null) {
                                verifying = true
                                errorMsg = null
                                onLoginWith2faAsync(
                                    cleanHash,
                                    if (useBackupCode) null else cleanCode,
                                    if (useBackupCode) cleanCode else null
                                ) { ok, stillNeeds2fa, err ->
                                    verifying = false
                                    if (!ok) {
                                        requires2fa = stillNeeds2fa || true
                                        errorMsg = err ?: "Invalid code."
                                    }
                                }
                            }
                        },
                        enabled = !verifying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("verify_two_factor_button"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = g.brand,
                            contentColor = g.onBrand
                        )
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = g.onBrand
                            )
                        } else {
                            Text(
                                text = "Verify & log in",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                useBackupCode = !useBackupCode
                                twoFaInput = ""
                                errorMsg = null
                            },
                            modifier = Modifier.testTag("toggle_backup_code_button")
                        ) {
                            Text(
                                text = if (useBackupCode) "Use 6-digit code" else "Use backup code",
                                color = g.brand
                            )
                        }
                        TextButton(
                            onClick = {
                                requires2fa = false
                                useBackupCode = false
                                twoFaInput = ""
                                errorMsg = null
                            },
                            modifier = Modifier.testTag("back_to_hash_button")
                        ) {
                            Text("Change hash", color = muted)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = if (masked && hashInput.isNotEmpty()) "••••-••••-••••-••••" else hashInput,
                        onValueChange = {
                            if (!masked) {
                                hashInput = it.uppercase(Locale.US)
                                errorMsg = null
                            }
                        },
                        label = { Text("Login hash") },
                        placeholder = {
                            Text(
                                text = "Paste or enter hash",
                                style = MonoLabelStyle,
                                color = muted.copy(alpha = 0.65f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { masked = !masked }) {
                                Icon(
                                    imageVector = if (masked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (masked) "Show hash" else "Hide hash",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        textStyle = MonoLabelStyle.copy(fontSize = 14.sp, color = ink),
                        singleLine = true,
                        colors = clearGlassFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hash_login_input"),
                        shape = RoundedCornerShape(18.dp)
                    )

                    if (errorMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errorMsg ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val clean = hashInput.trim()
                            if (clean.length < 6) {
                                errorMsg = "Enter a valid login hash."
                            } else if (onLoginWith2faAsync != null) {
                                verifying = true
                                errorMsg = null
                                onLoginWith2faAsync(clean, null, null) { ok, needs2fa, err ->
                                    verifying = false
                                    if (!ok) {
                                        if (needs2fa) {
                                            requires2fa = true
                                            useBackupCode = false
                                            twoFaInput = ""
                                            errorMsg = null
                                        } else {
                                            errorMsg = err ?: "Hash not found."
                                        }
                                    }
                                }
                            } else if (onLoginWithHashAsync != null) {
                                verifying = true
                                errorMsg = null
                                onLoginWithHashAsync(clean) { ok, err ->
                                    verifying = false
                                    if (!ok) {
                                        errorMsg = err ?: "Hash not found."
                                    }
                                }
                            } else if (!onLoginWithHash(clean)) {
                                errorMsg = "Hash not found."
                            }
                        },
                        enabled = !verifying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("verify_hash_button"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = g.brand,
                            contentColor = g.onBrand
                        )
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = g.onBrand
                            )
                        } else {
                            Text(
                                text = "Log in",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            val pasted = clipboard.getText()?.text?.trim().orEmpty()
                            masked = false
                            if (pasted.isNotBlank()) {
                                hashInput = pasted
                                errorMsg = null
                            } else {
                                errorMsg = "Clipboard empty."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hash_paste_btn"),
                        shape = PillShape,
                        border = BorderStroke(1.dp, hairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = ink
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Paste hash", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (savedAccounts.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, hairline, RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = if (g.isDark) 0.06f else 0.16f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Saved accounts",
                            style = MaterialTheme.typography.labelMedium,
                            color = muted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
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
                                        text = acc.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ink
                                    )
                                    Text(
                                        text = acc.hashId,
                                        style = MonoLabelStyle.copy(fontSize = 11.sp),
                                        color = muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Use",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.brand
                                )
                            }
                            if (idx < savedAccounts.lastIndex) {
                                GlassDivider()
                            }
                        }
                    }
                }
            }

            if (onOpenSignup != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "New to Talqent?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted
                    )
                    TextButton(
                        onClick = onOpenSignup,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("login_to_signup_btn")
                    ) {
                        Text(
                            text = "Sign up",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ink
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** Screen 29: Talqent — Hash Signup (Clean Open Modern Glass, matching Login, zero white card) */
@Composable
fun HashSignupScreen(
    initialHash: String,
    initialDisplayName: String = "",
    isSignedInRotate: Boolean = false,
    usernameCheckState: UsernameCheckState = UsernameCheckState.Idle,
    onCheckUsername: (String) -> Unit = {},
    onResetUsernameCheck: () -> Unit = {},
    onGenerateHash: () -> String,
    onCreateOrSave: (displayName: String, hashId: String) -> Unit,
    onRegisterLive: ((displayName: String, username: String, fallbackHash: String, onDone: (Boolean, String?) -> Unit) -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (g.isDark) Color(0x38FFFFFF) else Color(0x280B0B0D)
    val stripFill = if (g.isDark) Color(0x14FFFFFF) else Color.White.copy(alpha = 0.16f)
    val clipboard = LocalClipboardManager.current
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var nameTouched by remember { mutableStateOf(false) }
    var handle by remember { mutableStateOf("") }
    var generatedHash by remember(initialHash) { mutableStateOf(initialHash.ifBlank { onGenerateHash() }) }
    var copied by remember { mutableStateOf(false) }
    var savedAck by remember { mutableStateOf(true) }
    var creating by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(handle, isSignedInRotate) {
        if (!isSignedInRotate) {
            onCheckUsername(handle)
        }
    }
    DisposableEffect(Unit) {
        onDispose { onResetUsernameCheck() }
    }

    val cleanHandle = remember(handle) { TalqentValidation.normalizeUsername(handle) }
    val nameValidationError = remember(displayName, nameTouched) {
        if (nameTouched) TalqentValidation.validateDisplayName(displayName) else null
    }
    val handleFormatError = remember(handle) {
        TalqentValidation.validateUsernameFormat(handle, allowEmpty = true)
    }
    val handleInvalidOrTaken = handleFormatError != null ||
        usernameCheckState is UsernameCheckState.Invalid ||
        usernameCheckState is UsernameCheckState.Taken
    val isCheckingUsername = cleanHandle.isNotEmpty() && usernameCheckState is UsernameCheckState.Checking

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ink
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val signupMood = when {
                    creating -> MascotMood.SEND_DASH
                    nameValidationError != null || handleInvalidOrTaken || submitError != null -> MascotMood.ERROR
                    copied || usernameCheckState is UsernameCheckState.Available -> MascotMood.HAPPY
                    else -> MascotMood.IDLE
                }
                val activeTextLen = if (handle.isNotEmpty()) handle.length else displayName.length
                val signupGazeX = if (activeTextLen > 0 && !creating && !copied) {
                    (-0.055f + (activeTextLen.coerceAtMost(18) / 18f) * 0.12f)
                } else 0f
                val signupGazeY = if (activeTextLen > 0 && !creating && !copied) 0.040f else 0f
                TalqentAnimatedMascot(
                    size = 90.dp,
                    mood = signupMood,
                    showGroundShadow = true,
                    enableTapBounce = true,
                    externalEyeLookX = signupGazeX,
                    externalEyeLookY = signupGazeY,
                    contentDescription = "Talqent"
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isSignedInRotate) "Rotate hash" else "Sign up",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isSignedInRotate) {
                        "Generate a new private login hash."
                    } else {
                        "Create your private chat identity."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                if (!isSignedInRotate) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            nameTouched = true
                            submitError = null
                        },
                        label = { Text("Name") },
                        placeholder = {
                            Text("Your name", color = muted.copy(alpha = 0.65f))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        isError = nameValidationError != null,
                        supportingText = nameValidationError?.let { err ->
                            {
                                Text(
                                    text = err,
                                    color = g.danger,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        singleLine = true,
                        colors = clearGlassFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hash_signup_name_input"),
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = handle,
                        onValueChange = {
                            handle = it
                            submitError = null
                        },
                        label = { Text("Username (optional)") },
                        placeholder = {
                            Text("@username", color = muted.copy(alpha = 0.65f))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = when {
                            cleanHandle.isEmpty() -> null
                            handleFormatError != null || usernameCheckState is UsernameCheckState.Invalid || usernameCheckState is UsernameCheckState.Taken -> {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "Invalid or taken username",
                                        tint = g.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            usernameCheckState is UsernameCheckState.Checking -> {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = g.brand
                                    )
                                }
                            }
                            usernameCheckState is UsernameCheckState.Available -> {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Username available",
                                        tint = g.onlineGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            else -> null
                        },
                        isError = handleInvalidOrTaken,
                        supportingText = if (cleanHandle.isNotEmpty()) {
                            {
                                val msg = when {
                                    handleFormatError != null -> handleFormatError
                                    usernameCheckState is UsernameCheckState.Invalid -> usernameCheckState.reason
                                    usernameCheckState is UsernameCheckState.Taken -> usernameCheckState.reason
                                    usernameCheckState is UsernameCheckState.Checking -> "Checking @$cleanHandle..."
                                    usernameCheckState is UsernameCheckState.Available ->
                                        if (usernameCheckState.verifiedRemote) "@${usernameCheckState.username} is available"
                                        else "@${usernameCheckState.username} looks good (verified on signup)"
                                    else -> "Letters, numbers, or _ (3–24 chars)"
                                }
                                val msgColor = when {
                                    handleInvalidOrTaken -> g.danger
                                    usernameCheckState is UsernameCheckState.Available -> g.onlineGreen
                                    else -> muted
                                }
                                Text(
                                    text = msg,
                                    color = msgColor,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.testTag("signup_username_status")
                                )
                            }
                        } else null,
                        singleLine = true,
                        colors = clearGlassFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hash_signup_username_input"),
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Minimal Translucent Hairline Hash Strip (zero heavy white box)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, hairline, RoundedCornerShape(18.dp))
                        .background(stripFill)
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Private login hash",
                                style = MaterialTheme.typography.labelMedium,
                                color = muted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    generatedHash = onGenerateHash()
                                    copied = false
                                },
                                modifier = Modifier.testTag("rotate_hash_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Regenerate hash",
                                    tint = ink,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(generatedHash))
                                    copied = true
                                },
                                modifier = Modifier.testTag("copy_hash_button")
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = if (copied) "Copied" else "Copy hash",
                                    tint = ink,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = generatedHash,
                        style = MonoLabelStyle.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.7.sp
                        ),
                        color = ink,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { savedAck = !savedAck }
                        .padding(vertical = 2.dp)
                ) {
                    Checkbox(
                        checked = savedAck,
                        onCheckedChange = { savedAck = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = g.brand,
                            checkmarkColor = g.onBrand,
                            uncheckedColor = hairline
                        )
                    )
                    Text(
                        text = if (copied) "Hash copied — keep it safe" else "I saved my hash",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                }

                if (submitError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = submitError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = g.danger,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (!isSignedInRotate) {
                            nameTouched = true
                            val nameErr = TalqentValidation.validateDisplayName(displayName)
                            if (nameErr != null) {
                                submitError = nameErr
                                return@Button
                            }
                            if (handleInvalidOrTaken) {
                                submitError = handleFormatError
                                    ?: (usernameCheckState as? UsernameCheckState.Taken)?.reason
                                    ?: (usernameCheckState as? UsernameCheckState.Invalid)?.reason
                                return@Button
                            }
                        }
                        val nameToUse = displayName.trim().ifBlank { "Talqent User" }
                        if (!isSignedInRotate && onRegisterLive != null) {
                            creating = true
                            submitError = null
                            onRegisterLive(nameToUse, cleanHandle, generatedHash) { ok, err ->
                                creating = false
                                if (!ok && !err.isNullOrBlank()) {
                                    submitError = err
                                }
                            }
                        } else {
                            onCreateOrSave(nameToUse, generatedHash)
                        }
                    },
                    enabled = savedAck && !creating && (isSignedInRotate || (!handleInvalidOrTaken && !isCheckingUsername)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_hash_button"),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = g.brand,
                        contentColor = g.onBrand
                    )
                ) {
                    if (creating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = g.onBrand
                        )
                    } else {
                        Text(
                            text = if (isSignedInRotate) "Save hash" else "Sign up",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            if (!isSignedInRotate && onOpenLogin != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "Already have a hash?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted
                    )
                    TextButton(
                        onClick = onOpenLogin,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Log in",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ink
                        )
                    }
                }
            } else {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .height(48.dp)
                ) {
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ink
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
                val lockMood = when {
                    error != null -> MascotMood.ERROR
                    pin.isNotEmpty() -> MascotMood.SHY
                    else -> MascotMood.IDLE
                }
                TalqentAnimatedMascot(
                    size = 98.dp,
                    mood = lockMood,
                    showGroundShadow = true,
                    enableTapBounce = true,
                    contentDescription = "Talqent lock status"
                )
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
                        onClick = onOpenSwitchAccount,
                        testTag = "accounts_switch"
                    )
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Devices, "Linked Devices", onClick = onOpenDevices, testTag = "accounts_devices")
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Key, "Hash Login", onClick = onOpenHashLogin, testTag = "accounts_hash_login")
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.PersonAdd, "Rotate Identity Hash", onClick = onOpenHashSignup, testTag = "accounts_hash_signup")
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
