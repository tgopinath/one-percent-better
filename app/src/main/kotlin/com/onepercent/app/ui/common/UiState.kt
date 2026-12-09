package com.onepercent.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.designsystem.component.ErrorState
import com.onepercent.designsystem.component.LoadingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Loading / error / content. Empty and success states are drawn by each screen. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Ready<T>(val data: T) : UiState<T>
}

fun <T> Flow<T>.asUiState(): Flow<UiState<T>> =
    map<T, UiState<T>> { UiState.Ready(it) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.friendlyMessage())) }

@Composable
fun <T> StateContent(state: UiState<T>, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    when (state) {
        UiState.Loading -> LoadingState(modifier)
        is UiState.Error -> ErrorState(state.message, onRetry, modifier)
        is UiState.Ready -> content(state.data)
    }
}
