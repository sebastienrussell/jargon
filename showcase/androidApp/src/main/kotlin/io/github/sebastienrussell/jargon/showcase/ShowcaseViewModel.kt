package io.github.sebastienrussell.jargon.showcase

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import io.github.sebastienrussell.jargon.JargonLocale
import io.github.sebastienrussell.jargon.LocaleTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ShowcaseState(
    /** The Locale forced through [JargonLocale], or `null` to follow the system. */
    val forcedLocale: LocaleTag? = null,
    val name: String = "",
)

sealed interface ShowcaseAction {
    data class OnLocaleSelect(val locale: LocaleTag?) : ShowcaseAction
    data class OnNameChange(val name: String) : ShowcaseAction
}

class ShowcaseViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val _state = MutableStateFlow(
        ShowcaseState(
            forcedLocale = savedStateHandle.get<String>(FORCED_LOCALE)?.let(LocaleTag::parse),
            name = savedStateHandle[NAME] ?: "",
        ),
    )
    val state = _state.asStateFlow()

    init {
        // JargonLocale lives in memory only: restore it after process death.
        JargonLocale.current = _state.value.forcedLocale
    }

    fun onAction(action: ShowcaseAction) {
        when (action) {
            is ShowcaseAction.OnLocaleSelect -> {
                JargonLocale.current = action.locale
                savedStateHandle[FORCED_LOCALE] = action.locale?.value
                _state.update { it.copy(forcedLocale = action.locale) }
            }
            is ShowcaseAction.OnNameChange -> {
                savedStateHandle[NAME] = action.name
                _state.update { it.copy(name = action.name) }
            }
        }
    }

    private companion object {
        const val FORCED_LOCALE = "forcedLocale"
        const val NAME = "name"
    }
}
