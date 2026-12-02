package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.background
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm = containerViewModel { ListViewModel(container) }
    val state by vm.state

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    ResumeEffect { vm.refresh() }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Surface(color = Color.White, contentColor = Ink) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.list_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    HeaderAction("refresh", stringResource(R.string.action_refresh), TestIds.REQUESTS_REFRESH) { vm.refresh() }
                    HeaderAction("logout", stringResource(R.string.action_logout), TestIds.REQUESTS_LOGOUT) { vm.logout(onLogout) }
                }
            }
        },
        bottomBar = {
            Surface(color = Color.White) {
                Button(
                    onClick = onAddRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .heightIn(min = 56.dp).testTag(TestIds.REQUESTS_ADD),
                ) {
                    DesignIcon("add", tint = Ink)
                    Text(stringResource(R.string.action_add), fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp))
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            FilterRow(
                selected = state.filter,
                onSelect = vm::setFilter,
            )

            if (state.isRefreshing && state.load !is LoadState.Loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Обновление данных" },
                    color = Accent,
                    trackColor = Soft,
                )
            }
            when (val load = state.load) {
                is LoadState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Accent)
                    }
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
                            modifier = Modifier.testTag(TestIds.REQUESTS_ERROR),
                        )
                        TextButton(onClick = { vm.refresh() }, enabled = !state.isRefreshing) {
                            Text(stringResource(R.string.action_retry), color = Ink)
                        }
                    }
                }

                is LoadState.Content -> {
                    if (load.offline) {
                        Text(
                            text = stringResource(R.string.offline),
                            color = Danger,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .background(Color(0xFFFFF2F2), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                                .testTag(TestIds.REQUESTS_OFFLINE),
                        )
                    }

                    if (load.data.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DesignIcon("add", tint = Muted)
                                Text(
                                    text = stringResource(R.string.list_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Ink,
                                    modifier = Modifier.testTag(TestIds.REQUESTS_EMPTY),
                                )
                                Text(
                                    if (state.filter == StatusFilter.ALL) "Создайте новую заявку."
                                    else "Выберите другой статус.",
                                    color = Muted,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 8.dp),
                        ) {
                            itemsIndexed(
                                items = load.data,
                                key = { _, item -> item.id },
                            ) { index, item ->
                                RequestCard(
                                    index = index,
                                    item = item,
                                    onClick = { onOpenDetails(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal val Accent = Color(0xFFFFCC00)
internal val Ink = Color(0xFF18181B)
internal val Muted = Color(0xFF565B65)
internal val Soft = Color(0xFFF4F5F7)
private val Danger = Color(0xFFB42335)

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

            "refresh" -> {
                drawArc(tint, 35f, 300f, false, pt(4f, 4f), Size(16f*u, 16f*u), style = Stroke(w, cap = StrokeCap.Round))
                line(20f, 4f, 20f, 11f); line(20f, 11f, 13f, 11f)
            }
            "logout" -> {
                line(11f, 4f, 5f, 4f)
                line(5f, 4f, 5f, 20f)
                line(5f, 20f, 11f, 20f)
                line(10f, 12f, 21f, 12f)
                line(21f, 12f, 16f, 7f)
                line(21f, 12f, 16f, 17f)
            }
            "add" -> {
                line(5f, 12f, 19f, 12f)
                line(12f, 5f, 12f, 19f)
            }

        }
    }
}
