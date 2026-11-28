package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterRow(
    selected: StatusFilter,
    onSelect: (StatusFilter) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        StatusFilter.entries.forEach { filter ->
            CompactFilterChip(
                filter = filter,
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun CompactFilterChip(
    filter: StatusFilter,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // Full 48 dp touch area, with a 40 dp pill to reduce the visible gap.
    Box(
        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(50))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag(filter.testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.heightIn(min = 40.dp)
                .background(if (selected) Accent else Soft, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(filter.labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Ink else Muted,
                maxLines = 1,
            )
        }
    }
}
