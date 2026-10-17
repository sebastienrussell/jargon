package io.github.sebastienrussell.jargon.showcase

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sebastienrussell.jargon.LocaleTag

@Composable
fun ShowcaseRoot(viewModel: ShowcaseViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ShowcaseScreen(
        state = state,
        onAction = viewModel::onAction,
    )
}

/**
 * Every text comes from the generated Jargon Accessors: that is what the Showcase demonstrates.
 *
 * The Accessors are read here, in the scope that receives [state], so that forcing a Locale recomposes
 * every text: JargonLocale itself is not observable by Compose.
 */
@Composable
fun ShowcaseScreen(
    state: ShowcaseState,
    onAction: (ShowcaseAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fr = Jargon.Locales.FR
    val frCA = Jargon.Locales.FR_CA
    val systemLabel = Jargon.localePicker.system

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = Jargon.welcomeText,
                style = MaterialTheme.typography.headlineSmall,
            )
            ShowcaseSection(title = Jargon.sections.locale) {
                LocalePicker(
                    options = listOf(null, Jargon.Locales.EN, fr, frCA),
                    selected = state.forcedLocale,
                    systemLabel = systemLabel,
                    onLocaleSelect = { onAction(ShowcaseAction.OnLocaleSelect(it)) },
                )
            }
            ShowcaseSection(title = Jargon.sections.simple) {
                Text(text = Jargon.welcomeText)
            }
            ShowcaseSection(title = Jargon.sections.placeholder) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { onAction(ShowcaseAction.OnNameChange(it)) },
                    label = { Text(text = Jargon.nameField.label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(text = Jargon.greeting(name = state.name))
            }
            ShowcaseSection(title = Jargon.sections.fallback) {
                FallbackDemo(
                    caption = Jargon.fallback.regionCaption,
                    resolutions = listOf(
                        frCA.value to Jargon.fallback.color(frCA),
                        fr.value to Jargon.fallback.color(fr),
                    ),
                )
                FallbackDemo(
                    caption = Jargon.fallback.defaultCaption,
                    resolutions = listOf(
                        frCA.value to Jargon.fallback.beta(frCA),
                        fr.value to Jargon.fallback.beta(fr),
                    ),
                )
            }
            ShowcaseSection(title = Jargon.sections.group) {
                Text(text = Jargon.onboarding.welcomeTitle)
            }
        }
    }
}

@Composable
private fun ShowcaseSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun LocalePicker(
    options: List<LocaleTag?>,
    selected: LocaleTag?,
    systemLabel: String,
    onLocaleSelect: (LocaleTag?) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onLocaleSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(text = option?.value ?: systemLabel)
            }
        }
    }
}

/** A Key resolved with explicit Locales, to show where the Fallback chain lands. */
@Composable
private fun FallbackDemo(
    caption: String,
    resolutions: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = caption, style = MaterialTheme.typography.bodySmall)
        for ((locale, translation) in resolutions) {
            Text(text = "$locale → $translation")
        }
    }
}

@Preview(name = "System")
@Preview(name = "System, dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ShowcaseScreenPreview() {
    ShowcaseTheme {
        ShowcaseScreen(state = ShowcaseState(name = "Seb"), onAction = {})
    }
}

@Preview(name = "Forced fr-CA, empty name")
@Composable
private fun ShowcaseScreenForcedPreview() {
    ShowcaseTheme {
        ShowcaseScreen(state = ShowcaseState(forcedLocale = Jargon.Locales.FR_CA), onAction = {})
    }
}

@Preview(name = "Large font", fontScale = 2f)
@Composable
private fun ShowcaseScreenLargeFontPreview() {
    ShowcaseTheme {
        ShowcaseScreen(state = ShowcaseState(name = "Seb"), onAction = {})
    }
}
