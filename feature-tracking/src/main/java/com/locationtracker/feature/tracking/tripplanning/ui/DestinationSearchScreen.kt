package com.locationtracker.feature.tracking.tripplanning.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.locationtracker.feature.tracking.R
import com.locationtracker.feature.tracking.mappls.DestinationSuggestion
import com.locationtracker.feature.tracking.mappls.MapplsDestinationSearch
import com.locationtracker.feature.tracking.tripplanning.model.Destination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Hosts search separately while keeping the underlying map mounted. */
@Composable
internal fun DestinationSearchScreen(
    onDismiss: () -> Unit,
    onSelected: (Destination) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var attempt by remember { mutableIntStateOf(0) }
    val normalizedQuery = query.trim()
    var state by remember(normalizedQuery, attempt) { mutableStateOf<SearchState>(SearchState.Loading) }
    val search = remember { MapplsDestinationSearch() }

    LaunchedEffect(normalizedQuery, attempt) {
        if (normalizedQuery.length < MIN_QUERY_LENGTH) return@LaunchedEffect
        delay(SEARCH_DELAY_MS)
        state = try {
            withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                SearchState.Results(search.search(normalizedQuery))
            } ?: SearchState.Failed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SearchState.Failed
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        val lightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        val keyboard = LocalSoftwareKeyboardController.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightSurface
                    isAppearanceLightNavigationBars = lightSurface
                }
            }
        }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
            ) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(R.string.search_destination),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.destination_search_cancel)) }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
                        .focusRequester(focus),
                    label = { Text(stringResource(R.string.destination_search_label)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { TextButton(onClick = { query = "" }) { Text(stringResource(R.string.destination_search_clear)) } }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    shape = MaterialTheme.shapes.large,
                )
                HorizontalDivider()
                if (normalizedQuery.length < MIN_QUERY_LENGTH) {
                    SearchFeedback(R.string.destination_search_hint)
                } else {
                    when (val current = state) {
                        SearchState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        SearchState.Failed -> SearchFeedback(R.string.destination_search_error, onRetry = { attempt++ })
                        is SearchState.Results -> {
                            if (current.places.isEmpty()) {
                                SearchFeedback(R.string.destination_search_empty)
                            } else {
                                LazyColumn {
                                    items(current.places, key = { it.destination.mapplsPin }) { place ->
                                        Column(
                                            modifier = Modifier.fillMaxWidth().clickable { onSelected(place.destination) }
                                                .padding(horizontal = 20.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(place.destination.name, style = MaterialTheme.typography.titleMedium)
                                            place.address?.let {
                                                Text(it, style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFeedback(message: Int, onRetry: (() -> Unit)? = null) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
        onRetry?.let {
            TextButton(onClick = it) { Text(stringResource(R.string.trip_history_retry)) }
        }
    }
}

private sealed interface SearchState {
    data object Loading : SearchState
    data object Failed : SearchState
    data class Results(val places: List<DestinationSuggestion>) : SearchState
}

private const val MIN_QUERY_LENGTH = 3
private const val SEARCH_DELAY_MS = 300L
private const val SEARCH_TIMEOUT_MS = 10_000L
