package com.brohit.truecalc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.LanguagePromptTracker
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.utils.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LanguagePromptViewModel @Inject constructor(
    private val tracker: LanguagePromptTracker,
) : ViewModel() {
    suspend fun shouldShow(launchedViaLink: Boolean): Boolean = tracker.shouldShow(launchedViaLink)

    /** Records the offer first, then applies the language (which recreates the activity). */
    fun finish(language: AppLanguage) {
        viewModelScope.launch {
            tracker.markShown()
            if (language != AppLanguage.System) AppLanguage.apply(language)
        }
    }
}

/**
 * One-time, non-blocking language choice shown over Home on the first normal launch. "System
 * default" is preselected, so just continuing keeps the system language. [launchedViaLink] skips it
 * for launches from a shared link or the Search shortcut (the next normal launch shows it).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePromptSheet(
    launchedViaLink: Boolean,
    viewModel: LanguagePromptViewModel = hiltViewModel(),
) {
    // Survives the activity recreation that applying a language causes, so it can't loop.
    var show by rememberSaveable { mutableStateOf(false) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(AppLanguage.System) }

    LaunchedEffect(Unit) {
        if (checked) return@LaunchedEffect
        checked = true
        show = viewModel.shouldShow(launchedViaLink)
    }
    if (!show) return

    val dismiss = {
        show = false
        viewModel.finish(AppLanguage.System)
    }
    ModalBottomSheet(onDismissRequest = dismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.l)
                .padding(bottom = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Text(stringResource(R.string.language_prompt_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.language_prompt_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected == language, role = Role.RadioButton) { selected = language }
                            .padding(vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == language, onClick = null)
                        Text(
                            text = stringResource(
                                when (language) {
                                    AppLanguage.System -> R.string.language_system
                                    AppLanguage.English -> R.string.language_english
                                    AppLanguage.Hindi -> R.string.language_hindi
                                }
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Spacing.m),
                        )
                    }
                }
            }
            TcButton(
                text = stringResource(R.string.language_prompt_continue),
                onClick = {
                    show = false
                    viewModel.finish(selected)
                },
                style = TcButtonStyle.Ink,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
