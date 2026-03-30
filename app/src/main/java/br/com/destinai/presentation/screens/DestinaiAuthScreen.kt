package br.com.destinai.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.destinai.presentation.main.DestinaiUiState
import br.com.destinai.presentation.theme.DestinaiBackground
import br.com.destinai.presentation.theme.DestinaiBlue
import br.com.destinai.presentation.theme.DestinaiBlueDark
import br.com.destinai.presentation.theme.DestinaiBlueLight
import br.com.destinai.presentation.theme.DestinaiBlueSurface
import br.com.destinai.presentation.theme.DestinaiBorder
import br.com.destinai.presentation.theme.DestinaiEmerald
import br.com.destinai.presentation.theme.DestinaiEmeraldSurface
import br.com.destinai.presentation.theme.DestinaiEmeraldText
import br.com.destinai.presentation.theme.DestinaiIcons
import br.com.destinai.presentation.theme.DestinaiSkyBlue
import br.com.destinai.presentation.theme.DestinaiTextPrimary
import br.com.destinai.presentation.theme.DestinaiTextSecondary

@Composable
fun DestinaiModernAuthScreen(
    uiState: DestinaiUiState,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (fullName: String, email: String, password: String, preferredCurrency: String) -> Unit,
    onQuickDemoLogin: (email: String, password: String) -> Unit,
    onContinueOfflineOrClose: () -> Unit,
    onLogout: () -> Unit
) {
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var fullName by rememberSaveable { mutableStateOf(if (uiState.userName != "Marina") uiState.userName else "Marina Oliveira") }
    var email by rememberSaveable { mutableStateOf(uiState.userEmail ?: "marina@destinai.com.br") }
    var password by rememberSaveable { mutableStateOf("Destinai@2027") }
    var confirmPassword by rememberSaveable { mutableStateOf("Destinai@2027") }
    var preferredCurrency by rememberSaveable { mutableStateOf("BRL") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var lgpdChecked by rememberSaveable { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "auth_bg_orbit")
    val orbitPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbit_pulse"
    )

    val passwordStrength = remember(password) {
        var score = 0
        if (password.length >= 8) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        score.coerceIn(1, 4)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DestinaiBackground)
    ) {
        // Modern Hero Gradient Header with Animated Decorative Orbs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A325C),
                            DestinaiBlueDark,
                            DestinaiBlue
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = 180f + orbitPulse,
                    center = Offset(size.width * 0.88f, size.height * 0.22f)
                )
                drawCircle(
                    color = DestinaiEmerald.copy(alpha = 0.16f),
                    radius = 140f - (orbitPulse * 0.6f),
                    center = Offset(size.width * 0.14f, size.height * 0.65f)
                )
                drawCircle(
                    color = DestinaiSkyBlue.copy(alpha = 0.12f),
                    radius = 95f + (orbitPulse * 0.4f),
                    center = Offset(size.width * 0.52f, size.height * 0.15f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Back / Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onContinueOfflineOrClose),
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DestinaiIcons.Back,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }
                }

                Surface(
                    color = if (uiState.backendOnline) DestinaiEmerald.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (uiState.backendOnline) Color(0xFF69F0AE) else Color(0xFFFFD54F))
                        )
                        Text(
                            text = if (uiState.backendOnline) "Docker Ktor + PostGIS Online" else "Modo Local Offline",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Brand Logo Badge
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, DestinaiBlueSurface)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DestinaiIcons.Compass,
                    contentDescription = "Destinaí Logo",
                    tint = DestinaiBlue,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Destinaí",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Roteiros inteligentes, mapas offline e divisão de despesas em grupo",
                color = DestinaiBlueLight,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(18.dp))

            // Main Elevated Auth Card
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    // Modern Segmented Tab Switcher (Entrar / Criar Conta)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DestinaiBackground)
                            .border(1.dp, DestinaiBorder, RoundedCornerShape(14.dp))
                            .padding(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            val tabs = listOf(false to "Entrar na Conta", true to "Criar Conta")
                            tabs.forEach { (registerTab, title) ->
                                val selected = isRegisterMode == registerTab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) DestinaiBlue else Color.Transparent)
                                        .clickable {
                                            isRegisterMode = registerTab
                                            validationError = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        color = if (selected) Color.White else DestinaiTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Current active session banner if already authenticated
                    AnimatedVisibility(visible = uiState.isAuthenticated) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = DestinaiEmeraldSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = DestinaiIcons.ShieldCheck,
                                        contentDescription = null,
                                        tint = DestinaiEmerald
                                    )
                                    Column {
                                        Text(
                                            text = "Sessão JWT Ativa · ${uiState.userName}",
                                            color = DestinaiEmeraldText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = uiState.userEmail ?: "",
                                            color = DestinaiEmeraldText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                TextButton(onClick = onLogout) {
                                    Text("Sair", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = isRegisterMode,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "auth_form_mode"
                    ) { registerMode ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (registerMode) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = {
                                        fullName = it
                                        validationError = null
                                    },
                                    label = { Text("Nome completo") },
                                    placeholder = { Text("Ex: Marina Oliveira") },
                                    leadingIcon = {
                                        Icon(DestinaiIcons.User, contentDescription = null, tint = DestinaiBlue)
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = DestinaiBlue,
                                        unfocusedBorderColor = DestinaiBorder
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    validationError = null
                                },
                                label = { Text("E-mail") },
                                placeholder = { Text("voce@destinai.com.br") },
                                leadingIcon = {
                                    Icon(DestinaiIcons.Mail, contentDescription = null, tint = DestinaiBlue)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DestinaiBlue,
                                    unfocusedBorderColor = DestinaiBorder
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    validationError = null
                                },
                                label = { Text("Senha") },
                                leadingIcon = {
                                    Icon(DestinaiIcons.Lock, contentDescription = null, tint = DestinaiBlue)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) DestinaiIcons.EyeOff else DestinaiIcons.Eye,
                                            contentDescription = "Mostrar senha",
                                            tint = DestinaiTextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DestinaiBlue,
                                    unfocusedBorderColor = DestinaiBorder
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (registerMode) ImeAction.Next else ImeAction.Done
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (registerMode) {
                                // Password strength bar
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val strengthLabel = when (passwordStrength) {
                                        1 -> "Fraca (mín. 8 caracteres)"
                                        2 -> "Razoável"
                                        3 -> "Forte"
                                        else -> "Excelente (Argon2id Ready)"
                                    }
                                    val strengthColor = when (passwordStrength) {
                                        1 -> Color(0xFFD32F2F)
                                        2 -> Color(0xFFF57C00)
                                        3 -> DestinaiSkyBlue
                                        else -> DestinaiEmerald
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Segurança da senha", fontSize = 11.sp, color = DestinaiTextSecondary)
                                        Text(strengthLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = strengthColor)
                                    }
                                    LinearProgressIndicator(
                                        progress = { passwordStrength / 4f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = strengthColor,
                                        trackColor = DestinaiBorder,
                                        strokeCap = StrokeCap.Round
                                    )
                                }

                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = {
                                        confirmPassword = it
                                        validationError = null
                                    },
                                    label = { Text("Confirmar senha") },
                                    leadingIcon = {
                                        Icon(DestinaiIcons.Lock, contentDescription = null, tint = DestinaiBlue)
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = DestinaiBlue,
                                        unfocusedBorderColor = DestinaiBorder
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Preferred Currency Selector
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Moeda padrão das viagens",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DestinaiTextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("BRL" to "R$ Real", "EUR" to "€ Euro", "USD" to "US$ Dólar").forEach { (code, label) ->
                                            val selected = preferredCurrency == code
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (selected) DestinaiBlue else DestinaiBorder,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable { preferredCurrency = code },
                                                color = if (selected) DestinaiBlueSurface else Color.White,
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (selected) DestinaiBlue else DestinaiTextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // LGPD Consent Checkbox
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { lgpdChecked = !lgpdChecked }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = lgpdChecked,
                                        onCheckedChange = { lgpdChecked = it },
                                        colors = CheckboxDefaults.colors(checkedColor = DestinaiEmerald)
                                    )
                                    Text(
                                        text = "Aceito o tratamento de dados de viagem conforme a LGPD (exportação e exclusão garantidas a qualquer momento).",
                                        fontSize = 11.sp,
                                        color = DestinaiTextSecondary,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = validationError != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            color = Color(0xFFFDECEA),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = validationError ?: "",
                                color = Color(0xFFB3261E),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Primary Action Button
                    Button(
                        onClick = {
                            val cleanEmail = email.trim()
                            when {
                                !cleanEmail.contains("@") -> {
                                    validationError = "Informe um endereço de e-mail válido."
                                }
                                password.length < 8 -> {
                                    validationError = "A senha deve ter pelo menos 8 caracteres."
                                }
                                isRegisterMode && fullName.trim().length < 2 -> {
                                    validationError = "Informe seu nome completo."
                                }
                                isRegisterMode && password != confirmPassword -> {
                                    validationError = "As senhas informadas não coincidem."
                                }
                                isRegisterMode && !lgpdChecked -> {
                                    validationError = "Confirme o consentimento LGPD para criar sua conta."
                                }
                                else -> {
                                    isSubmitting = true
                                    if (isRegisterMode) {
                                        onRegister(fullName.trim(), cleanEmail, password, preferredCurrency)
                                    } else {
                                        onLogin(cleanEmail, password)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DestinaiBlue,
                            contentColor = Color.White
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = if (isRegisterMode) "Criar Conta & Sincronizar" else "Entrar com JWT",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = DestinaiBorder)
                        Text("ACESSO RÁPIDO & OAUTH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DestinaiTextSecondary)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = DestinaiBorder)
                    }

                    Spacer(Modifier.height(14.dp))

                    // Quick Demo Accounts & Google Sign-In
                    OutlinedButton(
                        onClick = {
                            email = "marina@destinai.com.br"
                            password = "Destinai@2027"
                            onQuickDemoLogin("marina@destinai.com.br", "Destinai@2027")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4285F4)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Continuar com Google (Marina Oliveira)",
                            color = DestinaiTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, DestinaiBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    email = "marina@destinai.com.br"
                                    password = "Destinai@2027"
                                    onQuickDemoLogin("marina@destinai.com.br", "Destinai@2027")
                                },
                            color = DestinaiBackground,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Demo 1 · Marina", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DestinaiBlue)
                                Text("Organizadora (Lisboa)", fontSize = 11.sp, color = DestinaiTextSecondary)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, DestinaiBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    email = "rafael@destinai.com.br"
                                    password = "Destinai@2027"
                                    onQuickDemoLogin("rafael@destinai.com.br", "Destinai@2027")
                                },
                            color = DestinaiBackground,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Demo 2 · Rafael", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DestinaiEmerald)
                                Text("Co-editor do Grupo", fontSize = 11.sp, color = DestinaiTextSecondary)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Security & Offline Guarantee Footer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DestinaiEmeraldSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.ShieldCheck,
                            contentDescription = null,
                            tint = DestinaiEmerald
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Arquitetura Offline-First & Criptografia Argon2id",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = DestinaiTextPrimary
                        )
                        Text(
                            text = "Tokens JWT com rotação automática e reservas protegidas com AES-256-GCM no Android Keystore.",
                            fontSize = 11.sp,
                            color = DestinaiTextSecondary,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            TextButton(
                onClick = onContinueOfflineOrClose,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "Continuar para os meus roteiros →",
                    color = DestinaiBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
