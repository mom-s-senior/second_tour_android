package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { FormViewModel(container) }
    val state by vm.state
    val focusManager = LocalFocusManager.current
    val fields = remember {
        listOf(
            FormFields.FULL_NAME, FormFields.PHONE, FormFields.ORGANIZATION,
            FormFields.PURPOSE, FormFields.DATE, FormFields.VALID_FROM, FormFields.VALID_TO,
        )
            .associateWith { BringIntoViewRequester() }
    }
    var submitCount by remember { mutableIntStateOf(0) }

    // Scroll once after submission (including a server-side field error), not
    // on every keystroke while a user is correcting the form.
    LaunchedEffect(submitCount, state.isLoading) {
        if (submitCount > 0 && !state.isLoading) {
            val firstError = fields.keys.firstOrNull {
                it in state.clientErrors || it in state.serverErrors
            }
            if (firstError != null) {
                withFrameNanos { }
                fields.getValue(firstError).bringIntoView()
            }
        }
    }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Surface(
                color = Color.White,
                contentColor = Ink,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeaderAction("back", stringResource(R.string.action_back), TestIds.FORM_BACK, onBack)
                    Text(
                        text = stringResource(R.string.form_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FormField(
                value = state.fullName,
                onValueChange = vm::onFullNameChanged,
                label = stringResource(R.string.form_full_name),
                fieldTag = TestIds.FORM_FULL_NAME,
                icon = "person",
                required = true,
                keyboardType = KeyboardType.Text,
                errorText = resolveError(state, FormFields.FULL_NAME),
                errorTag = TestIds.FORM_ERROR_FULL_NAME,
                enabled = !state.isLoading,
                placeholder = "Иванов Иван Иванович",
                requester = fields.getValue(FormFields.FULL_NAME),
                capitalization = KeyboardCapitalization.Words,
            )

            FormField(
                value = state.phone,
                onValueChange = vm::onPhoneChanged,
                label = stringResource(R.string.form_phone),
                visibleLabel = stringResource(R.string.details_label_phone),
                fieldTag = TestIds.FORM_PHONE,
                icon = "phone",
                required = true,
                keyboardType = KeyboardType.Phone,
                errorText = resolveError(state, FormFields.PHONE),
                errorTag = TestIds.FORM_ERROR_PHONE,
                enabled = !state.isLoading,
                placeholder = "+7 (999) 123-45-67",
                requester = fields.getValue(FormFields.PHONE),
                mask = InputMask.PHONE,
            )

            FormField(
                value = state.organization,
                onValueChange = vm::onOrganizationChanged,
                label = stringResource(R.string.form_organization),
                visibleLabel = stringResource(R.string.details_label_organization),
                fieldTag = TestIds.FORM_ORGANIZATION,
                icon = "organization",
                required = false,
                keyboardType = KeyboardType.Text,
                errorText = resolveError(state, FormFields.ORGANIZATION),
                errorTag = TestIds.FORM_ERROR_ORGANIZATION,
                enabled = !state.isLoading,
                placeholder = "Название организации",
                requester = fields.getValue(FormFields.ORGANIZATION),
                capitalization = KeyboardCapitalization.Sentences,
            )

            FormField(
                value = state.purpose,
                onValueChange = vm::onPurposeChanged,
                label = stringResource(R.string.form_purpose),
                fieldTag = TestIds.FORM_PURPOSE,
                icon = "document",
                required = true,
                keyboardType = KeyboardType.Text,
                singleLine = false,
                errorText = resolveError(state, FormFields.PURPOSE),
                errorTag = TestIds.FORM_ERROR_PURPOSE,
                enabled = !state.isLoading,
                placeholder = "Опишите цель визита",
                requester = fields.getValue(FormFields.PURPOSE),
                capitalization = KeyboardCapitalization.Sentences,
            )

            FormField(
                value = state.date,
                onValueChange = vm::onDateChanged,
                label = stringResource(R.string.form_date),
                fieldTag = TestIds.FORM_DATE,
                icon = "calendar",
                required = true,
                keyboardType = KeyboardType.Number,
                errorText = if (state.submitAttempted) {
                    state.clientErrors[FormFields.DATE]?.let { stringResource(it) }
                } else {
                    null
                },
                errorTag = TestIds.FORM_ERROR_DATE,
                enabled = !state.isLoading,
                placeholder = "ДД.ММ.ГГГГ",
                requester = fields.getValue(FormFields.DATE),
                mask = InputMask.DATE,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                FormField(
                    value = state.timeFrom,
                    onValueChange = vm::onTimeFromChanged,
                    label = stringResource(R.string.form_time_from),
                    fieldTag = TestIds.FORM_TIME_FROM,
                    icon = "clock",
                    required = true,
                    keyboardType = KeyboardType.Number,
                    errorText = resolveError(state, FormFields.VALID_FROM),
                    errorTag = TestIds.FORM_ERROR_VALID_FROM,
                    enabled = !state.isLoading,
                    placeholder = "ЧЧ:ММ",
                    requester = fields.getValue(FormFields.VALID_FROM),
                    mask = InputMask.TIME,
                    modifier = Modifier.weight(1f),
                )
                FormField(
                    value = state.timeTo,
                    onValueChange = vm::onTimeToChanged,
                    label = stringResource(R.string.form_time_to),
                    fieldTag = TestIds.FORM_TIME_TO,
                    icon = "clock",
                    required = true,
                    keyboardType = KeyboardType.Number,
                    errorText = resolveError(state, FormFields.VALID_TO),
                    errorTag = TestIds.FORM_ERROR_VALID_TO,
                    enabled = !state.isLoading,
                    placeholder = "ЧЧ:ММ",
                    requester = fields.getValue(FormFields.VALID_TO),
                    mask = InputMask.TIME,
                    last = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                DesignIcon("info", modifier = Modifier.padding(top = 1.dp))
                Text(
                    text = "Дата и время визита — по Москве (UTC+3).",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.commonErrorRes != null) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFFFFF2F2), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(state.commonErrorRes!!),
                        color = Danger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(TestIds.FORM_ERROR_COMMON),
                    )
                    if (state.commonErrorRes == R.string.form_error_network) {
                        Text("Введённые данные сохранены. Повторите отправку после восстановления связи.",
                            style = MaterialTheme.typography.bodySmall, color = Ink)
                    }
                }
            }

            if (state.isLoading) {
                CircularProgressIndicator(
                    color = Accent,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag(TestIds.FORM_LOADING),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    vm.submit(onCreated)
                    submitCount++
                },
                enabled = !state.isLoading,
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
                    .testTag(TestIds.FORM_SUBMIT),
            ) {
                Text(stringResource(R.string.form_submit), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun resolveError(state: FormState, key: String): String? {
    val server = state.serverErrors[key]
    if (server != null) return server
    if (!state.submitAttempted) return null
    val resId = state.clientErrors[key] ?: return null
    return stringResource(resId)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    fieldTag: String,
    errorText: String?,
    errorTag: String,
    enabled: Boolean,
    icon: String,
    required: Boolean,
    keyboardType: KeyboardType,
    placeholder: String,
    requester: BringIntoViewRequester,
    mask: InputMask? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    last: Boolean = false,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier,
    visibleLabel: String = label,
) {
    val focusManager = LocalFocusManager.current
    var editor by remember { mutableStateOf(TextFieldValue(value)) }
    val displayValue = if (editor.text == value) editor else TextFieldValue(value, TextRange(value.length))
    Column(modifier = modifier.fillMaxWidth().bringIntoViewRequester(requester)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(visibleLabel, style = MaterialTheme.typography.labelLarge, color = Ink, modifier = Modifier.weight(1f, fill = !required))
            if (required) {
                Text(" *", color = Danger, style = MaterialTheme.typography.labelLarge)
            } else {
                Text("Необязательно", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = displayValue,
                onValueChange = { input ->
                    val formatted = mask?.apply(value, input.text) ?: input.text
                    editor = if (formatted == input.text) input else {
                        TextFieldValue(formatted, TextRange(formatted.length))
                    }
                    if (formatted != value) onValueChange(formatted)
                },
                placeholder = { Text(placeholder, color = Muted, maxLines = 1) },
                leadingIcon = {
                    if (singleLine) DesignIcon(icon) else Spacer(Modifier.size(20.dp))
                },
                visualTransformation = if (mask == InputMask.PHONE) PhoneVisualTransformation else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    capitalization = capitalization,
                    imeAction = if (last) ImeAction.Done else ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Next) },
                    onDone = { focusManager.clearFocus() },
                ),
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 2,
                maxLines = if (singleLine) 1 else 4,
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
                shape = RoundedCornerShape(12.dp),
                enabled = enabled,
                isError = errorText != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(fieldTag)
                    .semantics { contentDescription = label },
            )
            if (!singleLine) {
                DesignIcon(icon, modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 18.dp))
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                color = Danger,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .padding(top = 2.dp, start = 4.dp)
                    .testTag(errorTag),
            )
        }
    }
}

private val Accent = Color(0xFFFFCC00)
private val Ink = Color(0xFF18181B)
private val Muted = Color(0xFF565B65)
private val Soft = Color(0xFFF4F5F7)
private val Danger = Color(0xFFB42335)

@Composable
private fun HeaderAction(kind: String, description: String, tag: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = Ink),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(Soft, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            DesignIcon(kind, modifier = Modifier.semantics { contentDescription = description }, tint = Ink)
        }
    }
}

@Composable
private fun DesignIcon(kind: String, modifier: Modifier = Modifier, tint: Color = Muted) {
    Canvas(modifier = modifier.size(20.dp)) {
        val u = size.width / 24f
        val w = 1.7f * u
        fun pt(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, pt(x1, y1), pt(x2, y2), strokeWidth = w, cap = StrokeCap.Round)
        }
        fun circle(x: Float, y: Float, r: Float) {
            drawCircle(tint, r * u, pt(x, y), style = Stroke(w))
        }
        fun rect(x: Float, y: Float, width: Float, height: Float) {
            drawRect(tint, pt(x, y), Size(width * u, height * u), style = Stroke(w))
        }
        when (kind) {
            "back" -> {
                line(19f, 12f, 5f, 12f)
                line(5f, 12f, 11f, 6f)
                line(5f, 12f, 11f, 18f)
            }

            "person" -> {
                circle(12f, 7f, 3.5f)
                drawArc(tint, 180f, 180f, false, pt(4f, 13f), Size(16f*u, 14f*u), style = Stroke(w, cap = StrokeCap.Round))
            }
            "phone" -> {
                line(6f, 4f, 10f, 8f)
                line(10f, 8f, 8f, 11f)
                line(8f, 11f, 13f, 16f)
                line(13f, 16f, 16f, 14f)
                line(16f, 14f, 20f, 18f)
                line(20f, 18f, 17f, 21f)
                line(17f, 21f, 11f, 19f)
                line(11f, 19f, 5f, 13f)
                line(5f, 13f, 3f, 7f)
                line(3f, 7f, 6f, 4f)
            }
            "organization" -> {
                rect(4f, 4f, 11f, 16f)
                rect(15f, 10f, 5f, 10f)
                line(8f, 8f, 11f, 8f)
                line(8f, 12f, 11f, 12f)
                line(8f, 16f, 11f, 16f)
            }
            "document" -> {
                rect(5f, 3f, 14f, 18f)
                line(9f, 8f, 15f, 8f)
                line(9f, 12f, 15f, 12f)
                line(9f, 16f, 13f, 16f)
            }
            "calendar" -> {
                rect(3f, 5f, 18f, 16f)
                line(3f, 10f, 21f, 10f)
                line(8f, 3f, 8f, 7f)
                line(16f, 3f, 16f, 7f)
            }
            "info" -> {
                circle(12f, 12f, 9f)
                drawCircle(tint, 1.0f * u, pt(12f, 8f))
                line(12f, 11f, 12f, 16f)
            }
            "clock" -> {
                circle(12f, 12f, 9f)
                line(12f, 7f, 12f, 12f)
                line(12f, 12f, 16f, 14f)
            }
        }
    }
}

private object PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val presentation = phonePresentation(text.text)
        return TransformedText(AnnotatedString(presentation.text), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = presentation.originalOffsets[offset]
            override fun transformedToOriginal(offset: Int): Int = presentation.displayedOffsets[offset]
        })
    }
}
