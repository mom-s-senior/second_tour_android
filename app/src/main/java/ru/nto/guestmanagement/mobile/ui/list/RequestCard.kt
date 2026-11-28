package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.statusColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestCard(
    index: Int,
    item: RequestSummary,
    onClick: () -> Unit,
) {
    val currentOnClick = rememberUpdatedState(onClick)
    var pressed by remember(item.id) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (pressed) Color(0xFFFFF0C2) else Soft,
        ),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (pressed) 1.5.dp else 1.dp,
            color = if (pressed) Accent else Color.Transparent,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (pressed) 2.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag(TestIds.requestsPos(index))
            .pointerInput(item.id) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        try { tryAwaitRelease() } finally { pressed = false }
                    },
                    onTap = { currentOnClick.value() },
                )
            }
            .semantics(mergeDescendants = false) {
                onClick {
                    currentOnClick.value()
                    true
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).testTag(TestIds.REQUEST_NAME),
                )
                ChevronRight(pressed = pressed)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ClockIcon()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = formatDate(item.validFrom),
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            modifier = Modifier.testTag(TestIds.REQUEST_DATE),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("·", style = MaterialTheme.typography.bodySmall, color = Muted)
                            Text(
                                text = formatInterval(item.validFrom, item.validTo),
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                                modifier = Modifier.testTag(TestIds.REQUEST_TIME),
                            )
                        }
                    }
                }
                StatusBadge(item.status, Modifier.padding(start = 6.dp))
            }
        }
    }
}


@Composable
private fun StatusBadge(status: RequestStatus, modifier: Modifier = Modifier) {
    val dotColor = colorResource(status.color)
    val (background, foreground) = when (status) {
        RequestStatus.PENDING -> Color(0xFFFFEEC2) to Color(0xFF80530C)
        RequestStatus.APPROVED -> Color(0xFFD9F4E0) to Color(0xFF235D35)
        RequestStatus.REJECTED -> Color(0xFFFBE0E2) to Color(0xFF9A2632)
        RequestStatus.CANCELLED -> Color(0xFFE3E5E7) to Color(0xFF545860)
    }
    Row(
        modifier = modifier.background(background, RoundedCornerShape(50))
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
            modifier = Modifier.testTag(TestIds.REQUEST_STATUS).statusColor(dotColor),
        )
    }
}

@Composable
private fun ClockIcon() {
    Canvas(Modifier.size(14.dp)) {
        val stroke = 1.15.dp.toPx()
        drawCircle(Muted, radius = size.minDimension / 2f - stroke, style = Stroke(stroke))
        drawLine(Muted, Offset(center.x, size.height * 0.26f), center,
            strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Muted, center, Offset(size.width * 0.70f, size.height * 0.62f),
            strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun ChevronRight(pressed: Boolean) {
    Canvas(
        modifier = Modifier
            .size(18.dp)
            .padding(end = 2.dp),
    ) {
        val color = if (pressed) Ink else Muted
        val stroke = 1.8.dp.toPx()
        fun pt(x: Float, y: Float) = Offset(x, y)
        drawLine(color, pt(size.width * 0.35f, size.height * 0.2f), pt(size.width * 0.68f, size.height * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, pt(size.width * 0.68f, size.height * 0.5f), pt(size.width * 0.35f, size.height * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
