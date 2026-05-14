package com.example.grama.ui.route

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grama.core.util.UiState
import com.example.grama.domain.model.Alert
import com.example.grama.domain.model.Confidence
import com.example.grama.domain.model.PingType
import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.StopEta
import com.example.grama.domain.model.StopStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteScreen(
    viewModel: RouteViewModel,
    routeId: String,
    userId: String,
    userName: String,
    authReady: Boolean,
    authMessage: String?
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val canSubmitPing = userId.isNotBlank()

    LaunchedEffect(routeId) {
        viewModel.loadRoute(routeId)
    }

    LaunchedEffect(Unit) {
        launch {
            viewModel.pingResult.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
        launch {
            viewModel.alertResult.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Grama-Yatri", fontWeight = FontWeight.SemiBold)
                        Text("Community bus tracker", style = MaterialTheme.typography.labelMedium)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (val state = uiState) {
                is UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> Text(
                    state.message,
                    Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    color = MaterialTheme.colorScheme.error
                )
                is UiState.Success -> {
                    val resolvedRouteId = state.data.route.id.ifBlank { routeId }
                    var selectedStopId by remember(state.data.route.id) {
                        mutableStateOf(state.data.stopEtas.firstOrNull { it.status != StopStatus.PAST }?.stopId.orEmpty())
                    }
                    var alertText by rememberSaveable(state.data.route.id) { mutableStateOf("") }
                    var showAlert by remember(state.data.latestAlert?.id) { mutableStateOf(state.data.latestAlert != null) }

                    Column(modifier = Modifier.fillMaxSize()) {
                        RouteSummaryHeader(
                            routeName = state.data.route.name.ifBlank { "Village route" },
                            stopCount = state.data.stopEtas.size,
                            latestPing = state.data.latestPing
                        )

                        if (!authReady || authMessage != null) {
                            AuthStatusBanner(authReady = authReady, authMessage = authMessage)
                        }

                        if (showAlert) {
                            state.data.latestAlert?.let { alert ->
                                AlertBanner(
                                    alert = alert,
                                    onDismiss = { showAlert = false }
                                )
                            }
                        }

                        AlertInput(
                            value = alertText,
                            onValueChange = { alertText = it },
                            onSubmit = {
                                viewModel.submitAlert(resolvedRouteId, alertText, userName)
                                alertText = ""
                            }
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            itemsIndexed(state.data.stopEtas) { index, stopEta ->
                                StopItem(
                                    stopEta = stopEta,
                                    latestPing = state.data.latestPing,
                                    isSelected = selectedStopId == stopEta.stopId,
                                    isLast = index == state.data.stopEtas.size - 1,
                                    canSubmitPing = canSubmitPing,
                                    onSelect = { selectedStopId = stopEta.stopId },
                                    onPing = { type ->
                                        viewModel.submitPing(resolvedRouteId, stopEta.stopId, type, userName, userId)
                                    }
                                )
                            }
                        }
                        
                        PingActions(
                            enabled = selectedStopId.isNotBlank() && canSubmitPing,
                            onPing = { type ->
                                viewModel.submitPing(resolvedRouteId, selectedStopId, type, userName, userId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RouteSummaryHeader(routeName: String, stopCount: Int, latestPing: Ping?) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(routeName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "$stopCount stops on this route",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
            )
            latestPing?.let { ping ->
                val warning = if (ping.confidence == Confidence.LOW) "Low confidence ping. " else ""
                Text(
                    "${warning}Last update: Reported by ${ping.reporterName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ping.confidence == Confidence.LOW) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun StopItem(
    stopEta: StopEta,
    latestPing: Ping?,
    isSelected: Boolean,
    isLast: Boolean,
    canSubmitPing: Boolean,
    onSelect: () -> Unit,
    onPing: (PingType) -> Unit
) {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Stepper Visual
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val color = when (stopEta.status) {
                StopStatus.PAST -> MaterialTheme.colorScheme.outline
                StopStatus.CURRENT -> MaterialTheme.colorScheme.tertiary
                StopStatus.FUTURE -> MaterialTheme.colorScheme.secondary
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(color, CircleShape)
            )

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Stop Info
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isSelected) 2.dp else 0.dp,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .weight(1f)
                .clickable(onClick = onSelect)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stopEta.stopName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (stopEta.status == StopStatus.PAST) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                stopEta.estimatedArrivalTime?.let { timestamp ->
                    val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
                    Text("ETA: $time", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f))
                } ?: Text(
                    "ETA: waiting for community ping",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                )

                if (latestPing != null && stopEta.status == StopStatus.CURRENT) {
                    val warning = if (latestPing.confidence == Confidence.LOW) "Low confidence - " else ""
                    Text(
                        "${warning}Reported by ${latestPing.reporterName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (latestPing.confidence == Confidence.LOW) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                if (stopEta.status == StopStatus.CURRENT || stopEta.status == StopStatus.FUTURE) {
                    Row(modifier = Modifier.padding(top = 8.dp)) {
                        Button(
                            onClick = { onPing(PingType.ON_BUS) },
                            enabled = canSubmitPing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("I'm on bus", fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onPing(PingType.PASSED) },
                            enabled = canSubmitPing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Bus passed", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthStatusBanner(authReady: Boolean, authMessage: String?) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (authReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = when {
                    authReady -> "Signed in successfully. Live ping actions are enabled."
                    authMessage != null -> "Firebase sign-in needs setup."
                    else -> "Connecting to Firebase, please wait..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            authMessage?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onError
                )
            }
        }
    }
}

@Composable
fun AlertBanner(alert: Alert, onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Reported by ${alert.reporterName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.74f)
                )
            }
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
fun AlertInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text("Community alert") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onSubmit,
            enabled = value.isNotBlank(),
            modifier = Modifier.height(56.dp)
        ) {
            Text("Send")
        }
    }
}

@Composable
fun PingActions(enabled: Boolean, onPing: (PingType) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = { onPing(PingType.ON_BUS) },
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
        ) {
            Text("I am on the bus")
        }
        OutlinedButton(
            onClick = { onPing(PingType.PASSED) },
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
        ) {
            Text("Bus just passed me")
        }
    }
}
