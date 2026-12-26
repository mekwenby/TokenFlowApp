package xyz.mek030399.tokenflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.KnowledgeScope
import xyz.mek030399.tokenflow.data.KnowledgeScopeMode

@Composable
internal fun KnowledgeRetrievalPanel(state: AppUiState, viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val scope = state.config.knowledgeScope
    val selectedCount = state.knowledgeDocuments.count { it.status == "ready" && scope.includes(it.id) }
    TokenFlowSelectField(
        label = stringResource(R.string.knowledge_scope_title),
        value = if (scope.mode == KnowledgeScopeMode.ALL) stringResource(R.string.knowledge_scope_all_short)
            else stringResource(R.string.knowledge_scope_selected_short, selectedCount),
        modifier = modifier.testTag("knowledge_scope_open"), onClick = viewModel::openKnowledgeScope,
    )
}

@Composable
internal fun WorkspaceRadioRow(label: String, checked: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fill by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        tween(160), label = "Single selection",
    )
    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(fill)
            .selectable(checked, enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(checked, onClick = null, enabled = enabled)
        Text(
            label, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
            color = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                checked -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
internal fun KnowledgeScopeDialog(state: AppUiState, viewModel: AppViewModel) {
    val current = state.config.knowledgeScope
    val documents = state.knowledgeDocuments.filter { it.status == "ready" }
    var mode by rememberSaveable(state.activeConversationId, current.mode) { mutableStateOf(current.mode) }
    var ids by rememberSaveable(state.activeConversationId, current, stateSaver = listSaver<Set<String>, String>(
        save = { it.toList() }, restore = { it.toSet() },
    )) { mutableStateOf(current.documentIds.toSet()) }
    val blocked = state.activeGeneration?.active == true || state.contextBusy || state.activeConversation?.activeOperation?.isNotBlank() == true
    var query by rememberSaveable(state.activeConversationId) { mutableStateOf("") }
    val filtered = if (query.isBlank()) documents else documents.filter { it.name.contains(query.trim(), ignoreCase = true) }
    Dialog(
        onDismissRequest = viewModel::closeKnowledgeScope,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.Center) {
            Surface(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = 740.dp).fillMaxHeight(),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(16.dp).testTag("knowledge_scope_dialog")) {
                    Text(stringResource(R.string.knowledge_scope_title), style = MaterialTheme.typography.titleLarge)
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item {
                            Text(stringResource(R.string.knowledge_scope_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        item {
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                KnowledgeScopeMode.entries.forEach { option ->
                                    WorkspaceRadioRow(
                                        stringResource(if (option == KnowledgeScopeMode.ALL) R.string.knowledge_scope_all else R.string.knowledge_scope_selected),
                                        checked = mode == option, enabled = !blocked,
                                        modifier = Modifier.testTag(if (option == KnowledgeScopeMode.ALL) "knowledge_scope_all" else "knowledge_scope_selected"),
                                    ) { mode = option }
                                }
                            }
                        }
                        if (blocked) item {
                            Text(stringResource(R.string.knowledge_scope_busy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (mode == KnowledgeScopeMode.SELECTED && documents.none { it.id in ids }) item {
                            Text(stringResource(R.string.knowledge_scope_empty_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        item { HorizontalDivider() }
                        if (documents.size > 6 || query.isNotEmpty()) item {
                            TokenFlowSearchField(query, { query = it }, stringResource(R.string.workspace_filter_documents), Modifier.fillMaxWidth())
                        }
                        if (filtered.isEmpty()) item {
                            Text(
                                stringResource(if (documents.isEmpty()) R.string.knowledge_scope_no_documents else R.string.workspace_no_matches),
                                Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(filtered, key = { it.id }) { document ->
                            val checked = mode == KnowledgeScopeMode.ALL || document.id in ids
                            val selectable = mode == KnowledgeScopeMode.SELECTED && !blocked
                            Row(
                                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                                    .testTag("knowledge_scope_document_${document.id}")
                                    .toggleable(checked, enabled = selectable, role = Role.Checkbox) {
                                        ids = if (it) ids + document.id else ids - document.id
                                    }
                                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Checkbox(checked, onCheckedChange = null, enabled = selectable)
                                Text(document.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = viewModel::closeKnowledgeScope) { Text(stringResource(R.string.cancel)) }
                        FilledTonalButton(onClick = {
                            val available = documents.mapTo(mutableSetOf()) { it.id }
                            viewModel.saveKnowledgeScope(KnowledgeScope(mode, ids.filter { it in available }))
                        }, enabled = !blocked, modifier = Modifier.testTag("knowledge_scope_save")) { Text(stringResource(R.string.save)) }
                    }
                }
            }
        }
    }
}
