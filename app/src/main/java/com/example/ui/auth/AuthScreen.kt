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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.viewmodel.TournamentViewModel

fun getDeviceGoogleAccounts(context: Context): List<Pair<String, String>> {
    val accountsList = mutableListOf<Pair<String, String>>()
    try {
        val am = AccountManager.get(context)
        val googleAccounts = am.getAccountsByType("com.google")
        for (acc in googleAccounts) {
            val email = acc.name?.trim() ?: ""
            if (email.isNotBlank() && email.contains("@")) {
                val displayName = email.substringBefore("@")
                    .replace(".", " ")
                    .replace("_", " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                accountsList.add(displayName to email)
            }
        }
    } catch (e: Exception) {
        Log.e("AuthScreen", "Error querying device Google accounts", e)
    }

    return accountsList.distinctBy { it.second.lowercase() }
}

// -------------------------------------------------------------
// Dark Cyber & Esports Palette matching requested UI mockup
// -------------------------------------------------------------
private val DarkBg = Color(0xFF0A0F1D)           // Deep Midnight Navy / Black
private val DarkSurface = Color(0xFF111726)      // Dark Card Background
private val DarkInputBg = Color(0xFF161E31)      // Input Box Background
private val DarkInputBorder = Color(0xFF222F49)  // Subtle Input Border
private val DarkInputBorderFocused = Color(0xFF2DD4BF) // Mint Turquoise Neon Accent

private val MintCyan = Color(0xFF2DD4BF)         // Neon Mint / Cyan Accent (#2DD4BF)
private val MintCyanDark = Color(0xFF14B8A6)     // Deep Mint
private val TextWhite = Color(0xFFF8FAFC)        // Bright White
private val TextMutedDark = Color(0xFF94A3B8)    // Cool Slate
private val TextSubtle = Color(0xFF64748B)       // Dim Slate
private val PurpleLink = Color(0xFFA78BFA)       // Soft Lavender / Purple Link

enum class AuthMode {
    LOGIN,
    REGISTER
}

enum class RegisterChannel {
    EMAIL,
    PHONE
}

@Composable
fun AuthScreen(
    viewModel: TournamentViewModel,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    val isLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()

    var prefillEmailOrPhone by remember { mutableStateOf("") }
    var showGoogleAccountPicker by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    val accountChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val chosenEmail = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!chosenEmail.isNullOrBlank()) {
                val displayName = chosenEmail.substringBefore("@")
                    .replace(".", " ")
                    .replace("_", " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                viewModel.loginWithGoogle(displayName, chosenEmail, onSuccess = onAuthSuccess)
            }
        }
    }

    val openSystemGoogleChooser: () -> Unit = {
        try {
            val chooseIntent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
            accountChooserLauncher.launch(chooseIntent)
        } catch (e: Exception) {
            Log.e("AuthScreen", "System account chooser not available: ${e.message}")
            showGoogleAccountPicker = true
        }
    }

    val handleGoogleSignInClick: () -> Unit = {
        val currentAccounts = getDeviceGoogleAccounts(context)
        if (currentAccounts.isNotEmpty()) {
            showGoogleAccountPicker = true
        } else {
            openSystemGoogleChooser()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = DarkBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0D1426),
                            Color(0xFF090D18),
                            Color(0xFF05070D)
                        )
                    )
                )
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Help & Support Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkSurface,
                    border = BorderStroke(1.dp, DarkInputBorder),
                    modifier = Modifier.clickable { showHelpDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Help",
                            tint = TextMutedDark,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Help",
                            color = TextMutedDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Branding Section with Hexagon / Trophy Emblem
            AuthHeader(authMode = authMode)

            Spacer(modifier = Modifier.height(24.dp))

            // Main Auth Form
            when (authMode) {
                AuthMode.LOGIN -> {
                    DarkLoginForm(
                        initialIdentifier = prefillEmailOrPhone,
                        isLoading = isLoading,
                        authError = authError,
                        onLogin = { id, pass ->
                            prefillEmailOrPhone = id
                            viewModel.login(id, pass, onSuccess = onAuthSuccess)
                        },
                        onForgotPassword = { id ->
                            if (id.isNotBlank()) prefillEmailOrPhone = id
                            showForgotPasswordDialog = true
                        },
                        onGoogleClick = handleGoogleSignInClick,
                        onSwitchToRegister = { id ->
                            if (id.isNotBlank()) prefillEmailOrPhone = id
                            authMode = AuthMode.REGISTER
                            viewModel.clearAuthError()
                        }
                    )
                }
                AuthMode.REGISTER -> {
                    DarkCreateAccountForm(
                        initialIdentifier = prefillEmailOrPhone,
                        isLoading = isLoading,
                        authError = authError,
                        onGoogleClick = handleGoogleSignInClick,
                        onRegister = { name, email, phone, pass ->
                            if (email.isNotBlank()) prefillEmailOrPhone = email
                            else if (phone.isNotBlank()) prefillEmailOrPhone = phone
                            viewModel.registerWithEmailAndPhone(
                                name = name,
                                email = email,
                                phone = phone,
                                pass = pass,
                                onSuccess = onAuthSuccess
                            )
                        },
                        onSwitchToLogin = { id ->
                            if (id.isNotBlank()) prefillEmailOrPhone = id
                            authMode = AuthMode.LOGIN
                            viewModel.clearAuthError()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Footer Agreement
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "By continuing, you agree to ",
                    color = TextSubtle,
                    fontSize = 12.sp
                )
                Text(
                    text = "Terms",
                    color = MintCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showTermsDialog = true }
                )
                Text(
                    text = " & ",
                    color = TextSubtle,
                    fontSize = 12.sp
                )
                Text(
                    text = "Privacy Policy",
                    color = MintCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showTermsDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Interactive Google Account Chooser Dialog
    if (showGoogleAccountPicker) {
        GoogleAccountPickerDialog(
            deviceAccounts = getDeviceGoogleAccounts(context),
            onDismiss = { showGoogleAccountPicker = false },
            onSelectAccount = { name, email ->
                showGoogleAccountPicker = false
                viewModel.loginWithGoogle(name, email, onSuccess = onAuthSuccess)
            },
            onOpenSystemChooser = {
                showGoogleAccountPicker = false
                openSystemGoogleChooser()
            }
        )
    }

    // Help Dialog
    if (showHelpDialog) {
        HelpDialog(onDismiss = { showHelpDialog = false })
    }

    // Terms & Privacy Dialog
    if (showTermsDialog) {
        TermsAndPrivacyDialog(onDismiss = { showTermsDialog = false })
    }

    // Forgot Password Dialog
    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = prefillEmailOrPhone,
            onDismiss = { showForgotPasswordDialog = false },
            onSendReset = { resetEmail ->
                viewModel.sendPasswordReset(resetEmail)
            }
        )
    }
}

/**
 * Top Branding Header with Hexagonal Trophy Emblem
 */
@Composable
fun AuthHeader(authMode: AuthMode) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Hexagonal / Rounded Card with Glow Border and Trophy Emblem
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = DarkSurface,
            border = BorderStroke(1.5.dp, MintCyan.copy(alpha = 0.5f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .size(92.dp)
                .testTag("app_game_management_logo")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MintCyan.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_spartan_trophy_logo),
                    contentDescription = "Tournament Match Manager Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // App Name Label with subtle spacing
        Text(
            text = "TOURNAMENT MATCH MANAGER",
            color = MintCyan,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Large Bold Title
        Text(
            text = if (authMode == AuthMode.LOGIN) "Sign in" else "Create account",
            color = TextWhite,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Subtitle
        Text(
            text = if (authMode == AuthMode.LOGIN)
                "Welcome back! Log in to join tournaments"
            else
                "Start competing in daily tournaments & custom rooms",
            color = TextMutedDark,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * DARK LOGIN FORM DESIGN
 * Exact match to user UI mockup:
 * - Email or Phone Number input
 * - Password input with toggle
 * - Forgot password? link
 * - Neon Mint "Sign in" / "Login" Button
 * - "or continue with" divider
 * - Google Sign-in Pill + Facebook & X circles
 * - "Don't have an account? Sign up" switch
 */
@Composable
fun DarkLoginForm(
    initialIdentifier: String = "",
    isLoading: Boolean,
    authError: String?,
    onLogin: (String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onGoogleClick: () -> Unit,
    onSwitchToRegister: (String) -> Unit
) {
    var identifier by remember(initialIdentifier) { mutableStateOf(initialIdentifier) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Identifier Label + Input Field
        Text(
            text = "Email or phone number",
            color = TextWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = identifier,
            onValueChange = { identifier = it },
            placeholder = {
                Text("Enter email or phone number", color = TextSubtle, fontSize = 14.sp)
            },
            leadingIcon = {
                val isDigits = identifier.isNotEmpty() && identifier.all { it.isDigit() || it == '+' || it == ' ' }
                Icon(
                    imageVector = if (isDigits) Icons.Default.Phone else Icons.Default.AlternateEmail,
                    contentDescription = null,
                    tint = MintCyan
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_login_identifier")
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Password Label + Input Field
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password",
                color = TextWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Forgot password?",
                color = PurpleLink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable { onForgotPassword(identifier) }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = {
                Text("Enter password", color = TextSubtle, fontSize = 14.sp)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MintCyan
                )
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password visibility",
                        tint = TextMutedDark
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                if (identifier.isNotBlank() && password.isNotBlank()) {
                    onLogin(identifier, password)
                }
            }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_login_password")
        )

        // Error message feedback
        if (authError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF3B1219),
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = authError,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val isGoogleSuggestion = authError.contains("Google", ignoreCase = true)
                    val isNotFoundSuggestion = authError.contains("Create Account", ignoreCase = true) || authError.contains("No account found", ignoreCase = true)

                    if (isGoogleSuggestion) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onGoogleClick,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1E88E5),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Continue with Google", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (isNotFoundSuggestion) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onSwitchToRegister(identifier) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintCyan,
                                contentColor = Color(0xFF0F172A)
                            ),
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Create Account", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val isValid = identifier.isNotBlank() && password.isNotBlank()

        // Primary Sign In Button (Mint Turquoise Gradient with Dark Text)
        Button(
            onClick = {
                focusManager.clearFocus()
                onLogin(identifier, password)
            },
            enabled = !isLoading && isValid,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF06221E),
                disabledContainerColor = MintCyan.copy(alpha = 0.25f),
                disabledContentColor = TextSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    if (!isLoading && isValid) {
                        Brush.horizontalGradient(listOf(MintCyan, MintCyanDark))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF1E293B)))
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("btn_submit_login")
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color(0xFF06221E), modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = "Sign in",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isValid) Color(0xFF06221E) else TextSubtle
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Divider: or continue with
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = DarkInputBorder)
            Text(
                text = "  or continue with  ",
                color = TextSubtle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = DarkInputBorder)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Google Sign in Pill Button (Dark style with white text)
        DarkGoogleSignInPillButton(
            text = "Continue with Google",
            onClick = onGoogleClick,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Social Icons Row (Facebook & X)
        DarkSocialIconsRow(onGoogleClick = onGoogleClick)

        Spacer(modifier = Modifier.height(24.dp))

        // Switch to Create Account link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Don't have an account? ", color = TextMutedDark, fontSize = 14.sp)
            Text(
                text = "Sign up",
                color = MintCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onSwitchToRegister(identifier) }
                    .padding(4.dp)
            )
        }
    }
}

/**
 * DARK CREATE ACCOUNT FORM DESIGN
 * Exact match to user UI mockup:
 * - Segmented Tabs capsule: "Email" / "Phone"
 * - Full Name input
 * - Email or Phone Number input (switches based on tab)
 * - Create Password input
 * - Confirm Password input
 * - "Create account" Neon Mint button
 * - "or continue with" Google / Social
 * - "Already have an account? Sign in" switch
 */
@Composable
fun DarkCreateAccountForm(
    initialIdentifier: String = "",
    isLoading: Boolean,
    authError: String?,
    onGoogleClick: () -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onSwitchToLogin: (String) -> Unit
) {
    var registerChannel by remember {
        mutableStateOf(
            if (initialIdentifier.isNotEmpty() && initialIdentifier.all { it.isDigit() || it == '+' || it == ' ' })
                RegisterChannel.PHONE
            else
                RegisterChannel.EMAIL
        )
    }

    var name by remember { mutableStateOf("") }
    var emailOrPhone by remember(initialIdentifier) { mutableStateOf(initialIdentifier) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // Top Recommended Bonus Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MintCyan.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "✨  INSTANT ₹100 BONUS ON SIGN UP",
                    color = MintCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 1. Channel Segmented Toggle Capsule (Email / Phone)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DarkInputBg,
            border = BorderStroke(1.dp, DarkInputBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                // Email Tab
                val isEmailSelected = registerChannel == RegisterChannel.EMAIL
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isEmailSelected) MintCyan else Color.Transparent
                        )
                        .clickable { registerChannel = RegisterChannel.EMAIL },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Email",
                        color = if (isEmailSelected) Color(0xFF06221E) else TextMutedDark,
                        fontSize = 14.sp,
                        fontWeight = if (isEmailSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }

                // Phone Tab
                val isPhoneSelected = registerChannel == RegisterChannel.PHONE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isPhoneSelected) MintCyan else Color.Transparent
                        )
                        .clickable { registerChannel = RegisterChannel.PHONE },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Phone",
                        color = if (isPhoneSelected) Color(0xFF06221E) else TextMutedDark,
                        fontSize = 14.sp,
                        fontWeight = if (isPhoneSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Full Name
        Text(
            text = "Full name",
            color = TextWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("Enter your full name", color = TextSubtle, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MintCyan) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_register_name")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Email or Phone depending on active tab
        val labelText = if (registerChannel == RegisterChannel.EMAIL) "Email address" else "Phone number"
        val placeholderText = if (registerChannel == RegisterChannel.EMAIL) "Enter your email" else "Enter 10-digit mobile number"
        Text(
            text = labelText,
            color = TextWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = emailOrPhone,
            onValueChange = { emailOrPhone = it },
            placeholder = { Text(placeholderText, color = TextSubtle, fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = if (registerChannel == RegisterChannel.PHONE) Icons.Default.Phone else Icons.Default.AlternateEmail,
                    contentDescription = null,
                    tint = MintCyan
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (registerChannel == RegisterChannel.PHONE) KeyboardType.Phone else KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_register_identifier")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Password
        Text(
            text = "Password",
            color = TextWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("Minimum 6 characters", color = TextSubtle, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MintCyan) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password",
                        tint = TextMutedDark
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_register_password")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Confirm Password
        Text(
            text = "Confirm password",
            color = TextWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = { Text("Re-type password", color = TextSubtle, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MintCyan) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                if (name.isNotBlank() && emailOrPhone.isNotBlank() && password.length >= 6 && password == confirmPassword) {
                    val trimmed = emailOrPhone.trim()
                    val isEmail = registerChannel == RegisterChannel.EMAIL || trimmed.contains("@")
                    val email = if (isEmail) trimmed else ""
                    val phone = if (!isEmail) trimmed else ""
                    onRegister(name, email, phone, password)
                }
            }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkInputBg,
                unfocusedContainerColor = DarkInputBg,
                focusedBorderColor = DarkInputBorderFocused,
                unfocusedBorderColor = DarkInputBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                cursorColor = MintCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_register_confirm_password")
        )

        if (confirmPassword.isNotEmpty() && password != confirmPassword) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "Passwords do not match", color = Color(0xFFF87171), fontSize = 12.sp)
        }

        if (authError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = authError, color = Color(0xFFF87171), fontSize = 12.sp, fontWeight = FontWeight.Medium)

            val isAlreadyExists = authError.contains("already", ignoreCase = true) ||
                authError.contains("exists", ignoreCase = true) ||
                authError.contains("use", ignoreCase = true) ||
                authError.contains("registered", ignoreCase = true)

            if (isAlreadyExists) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { onSwitchToLogin(emailOrPhone) },
                    shape = RoundedCornerShape(12.dp),
                    color = MintCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Account already exists • Tap to Sign In",
                            color = MintCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val isValid = name.isNotBlank() && emailOrPhone.isNotBlank() &&
                password.length >= 6 && password == confirmPassword

        // Create Account Button (Neon Mint)
        Button(
            onClick = {
                focusManager.clearFocus()
                val trimmed = emailOrPhone.trim()
                val isEmail = registerChannel == RegisterChannel.EMAIL || trimmed.contains("@")
                val email = if (isEmail) trimmed else ""
                val phone = if (!isEmail) trimmed else ""
                onRegister(name, email, phone, password)
            },
            enabled = !isLoading && isValid,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF06221E),
                disabledContainerColor = MintCyan.copy(alpha = 0.25f),
                disabledContentColor = TextSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    if (!isLoading && isValid) {
                        Brush.horizontalGradient(listOf(MintCyan, MintCyanDark))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF1E293B)))
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("btn_submit_register")
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color(0xFF06221E), modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = "Create account",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isValid) Color(0xFF06221E) else TextSubtle
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Divider: or continue with
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = DarkInputBorder)
            Text(
                text = "  or continue with  ",
                color = TextSubtle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = DarkInputBorder)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Google Sign in Pill Button
        DarkGoogleSignInPillButton(
            text = "Continue with Google",
            onClick = onGoogleClick,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Social Icons Row
        DarkSocialIconsRow(onGoogleClick = onGoogleClick)

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Already have an account? ", color = TextMutedDark, fontSize = 14.sp)
            Text(
                text = "Sign in",
                color = MintCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onSwitchToLogin(emailOrPhone) }
                    .padding(4.dp)
            )
        }
    }
}

/**
 * Prominent Google Sign-In Pill Button with Dark Theme Styling
 */
@Composable
fun DarkGoogleSignInPillButton(
    text: String = "Continue with Google",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = DarkInputBg,
        border = BorderStroke(1.dp, DarkInputBorder),
        modifier = modifier
            .height(50.dp)
            .testTag("btn_google_signin")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_google_logo),
                contentDescription = "Google Logo",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                color = TextWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Dark theme social quick sign-in icons row (Facebook & X)
 */
@Composable
fun DarkSocialIconsRow(
    onGoogleClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Facebook Circle
        Surface(
            onClick = onGoogleClick,
            shape = CircleShape,
            color = DarkInputBg,
            border = BorderStroke(1.dp, DarkInputBorder),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_facebook_logo),
                    contentDescription = "Facebook Sign In",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Twitter / X Circle
        Surface(
            onClick = onGoogleClick,
            shape = CircleShape,
            color = DarkInputBg,
            border = BorderStroke(1.dp, DarkInputBorder),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_twitter_x_logo),
                    contentDescription = "X Sign In",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Interactive Google Account Chooser Dialog (Dark Themed)
 */
@Composable
fun GoogleAccountPickerDialog(
    deviceAccounts: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSelectAccount: (name: String, email: String) -> Unit,
    onOpenSystemChooser: () -> Unit
) {
    var manualEmail by remember { mutableStateOf("") }
    var isManualInput by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_google_logo),
                    contentDescription = "Google",
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Sign in with Google",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (deviceAccounts.isNotEmpty()) {
                    Text(
                        text = "Choose from existing Google / Gmail accounts:",
                        color = TextMutedDark,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    deviceAccounts.forEach { (name, email) ->
                        Surface(
                            onClick = { onSelectAccount(name, email) },
                            shape = RoundedCornerShape(14.dp),
                            color = DarkInputBg,
                            border = BorderStroke(1.dp, DarkInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MintCyan.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = name.take(1).uppercase(),
                                            color = MintCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = name, color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(text = email, color = TextMutedDark, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        onClick = onOpenSystemChooser,
                        shape = RoundedCornerShape(14.dp),
                        color = DarkInputBg,
                        border = BorderStroke(1.dp, DarkInputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MintCyan,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Choose or Add another Google Account",
                                color = MintCyan,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No Google or Gmail accounts found registered on this device.",
                        color = TextMutedDark,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onOpenSystemChooser,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintCyan,
                            contentColor = Color(0xFF06221E)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Select via Google Account Manager", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (!isManualInput) {
                        TextButton(
                            onClick = { isManualInput = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Or enter your Gmail address", color = MintCyan)
                        }
                    } else {
                        OutlinedTextField(
                            value = manualEmail,
                            onValueChange = { manualEmail = it },
                            placeholder = { Text("your.email@gmail.com", color = TextSubtle) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkInputBg,
                                unfocusedContainerColor = DarkInputBg,
                                focusedBorderColor = DarkInputBorderFocused,
                                unfocusedBorderColor = DarkInputBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                cursorColor = MintCyan
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                val clean = manualEmail.trim()
                                if (clean.contains("@")) {
                                    val name = clean.substringBefore("@")
                                    .replace(".", " ")
                                    .replace("_", " ")
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                                    onSelectAccount(name, clean)
                                }
                            },
                            enabled = manualEmail.trim().contains("@"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintCyan,
                                contentColor = Color(0xFF06221E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Continue with this Gmail", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMutedDark)
            }
        }
    )
}

/**
 * Help Dialog (Dark Themed)
 */
@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Help & Support",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMutedDark)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DarkHelpItem("How to sign in?", "You can sign in using your email address or mobile number with your password, or use 1-tap 'Continue with Google'.")
                DarkHelpItem("Welcome Bonus", "Every new registered account automatically receives ₹100 starting bonus in their tournament wallet!")
                DarkHelpItem("Joining Matches", "Browse Daily and Weekly Free Fire tournaments or Custom Rooms, join your favorite lobby, and submit results to win cash prizes.")
                DarkHelpItem("Hosting Rooms", "You can host your own custom matches in the Custom tab, review candidates, broadcast Room ID and Password, and manage results.")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MintCyan, contentColor = Color(0xFF06221E))
            ) {
                Text("Got It", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun DarkHelpItem(question: String, answer: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkInputBg,
        border = BorderStroke(1.dp, DarkInputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = question, color = MintCyan, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = answer, color = TextMutedDark, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

/**
 * Terms & Privacy Dialog (Dark Themed)
 */
@Composable
fun TermsAndPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Terms & Privacy Policy",
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Fair Play Guarantee\nAll tournament participants must play fairly without hacks, teaming, or third-party modifications. Violations result in account disqualification.",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Text(
                    text = "2. Data Privacy\nYour phone number, email, and Free Fire Game UID are securely encrypted and used solely for tournament matchmaking, room credential distribution, and prize payouts.",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Text(
                    text = "3. Prize Settlements\nMatch results are verified through in-game screenshots and scorecards. Host disputes are promptly arbitrated by Admin support.",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MintCyan, contentColor = Color(0xFF06221E))
            ) {
                Text("I Understand", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Interactive Forgot Password Dialog (Dark Themed)
 */
@Composable
fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit
) {
    var email by remember { mutableStateOf(if (initialEmail.contains("@")) initialEmail.trim() else "") }
    var sentMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reset Password",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMutedDark)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enter your registered email address. We'll send you a secure link to reset your account password.",
                    color = TextMutedDark,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    placeholder = { Text("e.g. gamer@gmail.com", color = TextSubtle, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = MintCyan) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkInputBg,
                        unfocusedContainerColor = DarkInputBg,
                        focusedBorderColor = DarkInputBorderFocused,
                        unfocusedBorderColor = DarkInputBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = MintCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reset_password_email")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFF87171),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (sentMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MintCyan.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sentMessage ?: "",
                            color = MintCyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = email.trim()
                    if (clean.isBlank() || !clean.contains("@")) {
                        errorMessage = "Please enter a valid email address."
                    } else {
                        isSending = true
                        onSendReset(clean)
                        sentMessage = "Password reset instructions sent to $clean! Please check your inbox and spam folder."
                    }
                },
                enabled = !isSending && email.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintCyan,
                    contentColor = Color(0xFF06221E)
                ),
                modifier = Modifier.testTag("btn_send_reset_password")
            ) {
                Text("Send Reset Link", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMutedDark)
            }
        }
    )
}
