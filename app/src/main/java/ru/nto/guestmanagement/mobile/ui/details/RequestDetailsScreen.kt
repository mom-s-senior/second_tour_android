package ru.nto.guestmanagement.mobile.ui.details

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.formatDateTime
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.statusColor
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@Composable
fun RequestDetailsScreen(
    container: AppContainer,
    requestId: Long,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { DetailsViewModel(container, requestId) }
    val state by vm.state

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    ResumeEffect { vm.refresh() }

    if (state.showCancelDialog) {
        AlertDialog(
            onDismissRequest = vm::onCancelDismiss,
            title = { Text(stringResource(R.string.details_cancel_title)) },
            text = { Text(stringResource(R.string.details_cancel_text)) },
            confirmButton = {
                TextButton(
                    onClick = vm::confirmCancel,
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_CONFIRM),
                ) {
                    Text(stringResource(R.string.details_cancel))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::onCancelDismiss,
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_DISMISS),
                ) {
                    Text(stringResource(R.string.action_back))
                }
            },
        )
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Surface(color = Color.White, contentColor = Ink) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderAction("back", stringResource(R.string.action_back), TestIds.DETAILS_BACK, onBack)
                    Text(
                        text = stringResource(R.string.details_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    HeaderAction("refresh", stringResource(R.string.action_refresh), TestIds.DETAILS_REFRESH) { vm.refresh() }
                }
            }
        },
        bottomBar = {
            val load = state.load
            if (load is LoadState.Content) {
                val canCancel = load.data.status == RequestStatus.PENDING
                if (canCancel || state.cancelErrorRes != null) {
                    DetailsActions(
                        canCancel = canCancel,
                        cancelErrorRes = state.cancelErrorRes,
                        isCancelling = state.isCancelling,
                        onCancelClick = vm::onCancelClick,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isRefreshing && state.load !is LoadState.Loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Обновление данных" },
                    color = Accent,
                    trackColor = Soft,
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (val load = state.load) {
                    is LoadState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = Accent,
                        )
                    }

                    is LoadState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(load.messageRes),
                                color = Danger,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.testTag(TestIds.DETAILS_ERROR),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { vm.refresh() },
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag(TestIds.DETAILS_RETRY),
                            ) {
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }

                    is LoadState.Content -> {
                        DetailsContent(
                            request = load.data,
                            offline = load.offline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsContent(
    request: RequestDetails,
    offline: Boolean,
) {
    val context = LocalContext.current
    var copyCount by remember(request.id, request.phone) { mutableIntStateOf(0) }
    LaunchedEffect(copyCount) {
        if (copyCount > 0) {
            delay(3000)
            copyCount = 0
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (offline) {
            Text(
                text = stringResource(R.string.offline),
                color = Danger,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFFFF2F2), RoundedCornerShape(8.dp))
                    .padding(8.dp).testTag(TestIds.DETAILS_OFFLINE),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DetailField(
                label = stringResource(R.string.details_label_id),
                value = request.id.toString(),
                tag = TestIds.DETAILS_ID,
                modifier = Modifier.weight(1f),
                emphasized = true,
            )
            DetailsStatusBadge(request.status)
        }

        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Soft, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailField(
                label = stringResource(R.string.details_label_name),
                value = request.fullName,
                tag = TestIds.DETAILS_NAME,
                emphasized = true,
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.details_label_phone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = request.phone,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Ink,
                        modifier = Modifier.weight(1f).testTag(TestIds.DETAILS_PHONE),
                    )
                    CopyPhoneButton(copied = copyCount > 0) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.details_label_phone), request.phone))
                        copyCount++
                    }
                }
            }
            if (request.organization != null) {
                DetailField(
                    label = stringResource(R.string.details_label_organization),
                    value = request.organization,
                    tag = TestIds.DETAILS_ORGANIZATION,
                )
            }
            DetailField(
                label = stringResource(R.string.details_label_purpose),
                value = request.purpose,
                tag = TestIds.DETAILS_PURPOSE,
            )
            HorizontalDivider(color = Line)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                DetailField(
                    label = stringResource(R.string.details_label_from),
                    value = formatDateTime(request.validFrom),
                    tag = TestIds.DETAILS_VALID_FROM,
                    modifier = Modifier.weight(1f),
                    compact = true,
                )
                DetailField(
                    label = stringResource(R.string.details_label_to),
                    value = formatDateTime(request.validTo),
                    tag = TestIds.DETAILS_VALID_TO,
                    modifier = Modifier.weight(1f),
                    compact = true,
                )
            }
            if (request.status == RequestStatus.REJECTED && !request.comment.isNullOrEmpty()) {
                HorizontalDivider(color = Line)
                DetailField(
                    label = stringResource(R.string.details_label_comment),
                    value = request.comment,
                    tag = TestIds.DETAILS_COMMENT,
                )
            }
            HorizontalDivider(color = Line)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                DetailField(
                    label = stringResource(R.string.details_label_created),
                    value = formatDateTime(request.createdAt),
                    tag = TestIds.DETAILS_CREATED_AT,
                    modifier = Modifier.weight(1f),
                    compact = true,
                    secondary = true,
                )
                DetailField(
                    label = stringResource(R.string.details_label_updated),
                    value = formatDateTime(request.updatedAt),
                    tag = TestIds.DETAILS_UPDATED_AT,
                    modifier = Modifier.weight(1f),
                    compact = true,
                    secondary = true,
                )
            }
        }
    }
}

@Composable
private fun DetailsActions(
    canCancel: Boolean,
    cancelErrorRes: Int?,
    isCancelling: Boolean,
    onCancelClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (cancelErrorRes != null) {
            Text(
                text = stringResource(cancelErrorRes),
                color = Danger,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.DETAILS_CANCEL_ERROR),
            )
        }

        if (canCancel) {
            Button(
                onClick = onCancelClick,
                enabled = !isCancelling,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Danger,
                    contentColor = Color.White,
                    disabledContainerColor = Soft,
                    disabledContentColor = Muted,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag(TestIds.DETAILS_CANCEL),
            ) {
                Text(stringResource(R.string.details_cancel), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DetailField(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    compact: Boolean = false,
    secondary: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        Text(
            text = value,
            style = when {
                compact -> MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp)
                emphasized -> MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp)
                else -> MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp)
            },
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (secondary) Muted else Ink,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun CopyPhoneButton(copied: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = Ink),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(50),
        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Копировать телефон" },
    ) {
        Row(
            modifier = Modifier.background(Color.White, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DesignIcon(if (copied) "check" else "copy", modifier = Modifier.size(16.dp), tint = Ink)
            Text(if (copied) "Скопировано" else "Копировать", style = MaterialTheme.typography.labelSmall)
        }
    }
}

private val Accent = Color(0xFFFFCC00)
private val Ink = Color(0xFF18181B)
private val Muted = Color(0xFF565B65)
private val Soft = Color(0xFFF4F5F7)
private val Danger = Color(0xFFB42335)
private val Line = Color(0xFFD9DCE1)

@Composable
private fun HeaderAction(kind: String, description: String, tag: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = Ink),
        contentPadding = PaddingValues(0.dp),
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
        when (kind) {
            "back" -> {
                line(19f, 12f, 5f, 12f)
                line(5f, 12f, 11f, 6f)
                line(5f, 12f, 11f, 18f)
            }
            "check" -> {
                line(5f, 12f, 10f, 17f)
                line(10f, 17f, 19f, 7f)
            }
            "copy" -> {
                drawRoundRect(tint, topLeft = pt(8f, 6f), size = Size(12f*u, 15f*u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f*u), style = Stroke(w))
                line(4f, 17f, 4f, 4f)
                line(4f, 4f, 15f, 4f)
            }
            "refresh" -> {
                drawArc(tint, 35f, 300f, false, pt(4f, 4f), Size(16f*u, 16f*u), style = Stroke(w, cap = StrokeCap.Round))
                line(20f, 4f, 20f, 11f); line(20f, 11f, 13f, 11f)
            }

        }
    }
}

@Composable
private fun DetailsStatusBadge(status: RequestStatus) {
    val dotColor = colorResource(status.color)
    val (background, foreground) = when (status) {
        RequestStatus.PENDING -> Color(0xFFFFEEC2) to Color(0xFF80530C)
        RequestStatus.APPROVED -> Color(0xFFD9F4E0) to Color(0xFF235D35)
        RequestStatus.REJECTED -> Color(0xFFFBE0E2) to Color(0xFF9A2632)
        RequestStatus.CANCELLED -> Color(0xFFE3E5E7) to Color(0xFF545860)
    }
    Row(
        modifier = Modifier.background(background, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(Modifier.size(7.dp)) { drawCircle(dotColor) }
        Text(
            text = stringResource(status.label),
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.testTag(TestIds.DETAILS_STATUS).statusColor(dotColor),
        )
    }
}

