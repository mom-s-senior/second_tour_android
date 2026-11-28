package ru.nto.guestmanagement.mobile.ui.login

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

@Composable
fun LoginScreen(
    container: AppContainer,
    sessionExpired: Boolean,
    onLoggedIn: () -> Unit,
) {
    val vm = containerViewModel { LoginViewModel(container) }
    val state by vm.state
    val focusManager = LocalFocusManager.current
    var codeFocused by remember { mutableStateOf(false) }

    LaunchedEffect(sessionExpired) {
        vm.checkSavedSession(sessionExpired, onLoggedIn)
    }

    if (state.checkingSession) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
        }
        return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(56.dp)
                    .background(Color(0xFFFFF1C2), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                KeyIcon(modifier = Modifier.size(30.dp), tint = Ink)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.login_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Введите 4-символьный код сотрудника",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(28.dp))

            if (state.sessionExpired) {
                Text(
                    text = stringResource(R.string.login_session_expired),
                    color = Danger,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TestIds.AUTH_SESSION_EXPIRED),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            val codeLabel = stringResource(R.string.login_code_label)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = codeLabel,
                    color = Ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = "${state.code.length}/4",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.code.length > 4) Danger else Muted,
                )
            }
            OutlinedTextField(
                value = state.code,
                onValueChange = vm::onCodeChanged,
                placeholder = { Text("Введите код", color = Muted) },
                leadingIcon = { KeyIcon() },
                trailingIcon = if (state.code.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { vm.onCodeChanged("") },
                            enabled = !state.isLoading,
                            modifier = Modifier.semantics { contentDescription = "Очистить код" },
                        ) {
                            ClearIcon()
                        }
                    }
                } else null,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, letterSpacing = 0.8.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    disabledTextColor = Muted,
                    errorTextColor = Ink,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Soft,
                    disabledContainerColor = Soft,
                    errorContainerColor = Soft,
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent,
                    errorBorderColor = Danger,
                    cursorColor = Ink,
                    errorCursorColor = Danger,
                ),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (state.isSubmitEnabled) {
                        focusManager.clearFocus()
                        vm.submit(onLoggedIn)
                    }
                }),
                enabled = !state.isLoading,
                isError = state.errorRes != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .onFocusChanged { codeFocused = it.isFocused }
                    .drawBehind {
                        if (codeFocused && !state.isLoading && state.errorRes == null) {
                            val spread = 2.dp.toPx()
                            val radius = 16.dp.toPx()
                            drawRoundRect(
                                color = Accent.copy(alpha = 0.15f),
                                topLeft = Offset(-spread, -spread),
                                size = Size(size.width + 2 * spread, size.height + 2 * spread),
                                cornerRadius = CornerRadius(radius, radius),
                                style = Stroke(width = 4.dp.toPx()),
                            )
                        }
                    }
                    .testTag(TestIds.AUTH_CODE)
                    .semantics { contentDescription = codeLabel },
            )

            if (state.errorRes != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(state.errorRes!!),
                    color = Danger,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF2F2), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .testTag(TestIds.AUTH_ERROR),
                )
            }

            if (state.isLoading) {
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(
                    modifier = Modifier.testTag(TestIds.AUTH_LOADING),
                    color = Accent,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { vm.submit(onLoggedIn) },
                enabled = state.isSubmitEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Ink,
                    disabledContainerColor = Soft,
                    disabledContentColor = Muted,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag(TestIds.AUTH_SUBMIT),
            ) {
                Text(text = stringResource(R.string.login_submit), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private val Accent = Color(0xFFFFCC00)
private val Ink = Color(0xFF18181B)
private val Muted = Color(0xFF565B65)
private val Soft = Color(0xFFF4F5F7)
private val Danger = Color(0xFFB42335)

@Composable
private fun KeyIcon(modifier: Modifier = Modifier.size(20.dp), tint: Color = Muted) {
    Canvas(modifier = modifier) {
        val u = size.width / 24f
        val w = 1.7f * u
        fun pt(x: Float, y: Float) = Offset(x * u, y * u)
        drawCircle(tint, 4.5f * u, pt(15f, 8f), style = Stroke(w))
        drawLine(tint, pt(12f, 11.5f), pt(4f, 20f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, pt(6f, 18f), pt(9f, 20f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, pt(9f, 15f), pt(12f, 17f), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
private fun ClearIcon() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val u = size.width / 24f
        drawCircle(Color(0xFF777780))
        drawLine(Color.White, Offset(8f * u, 8f * u), Offset(16f * u, 16f * u),
            strokeWidth = 1.8f * u, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(16f * u, 8f * u), Offset(8f * u, 16f * u),
            strokeWidth = 1.8f * u, cap = StrokeCap.Round)
    }
}
