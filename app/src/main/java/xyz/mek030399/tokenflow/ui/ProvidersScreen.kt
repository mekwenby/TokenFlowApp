package xyz.mek030399.tokenflow.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.MAX_MODEL_OUTPUT_TOKENS
import xyz.mek030399.tokenflow.data.ModelProfile
import xyz.mek030399.tokenflow.data.ProviderHeaderPolicy
import xyz.mek030399.tokenflow.data.ProviderProtocol
import xyz.mek030399.tokenflow.data.ProviderValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProvidersScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    importFileBusy: Boolean,
    onImport: () -> Unit,
) {
    val canBack = state.models.isNotEmpty()
    BackHandler(enabled = canBack || state.providerEditor != null) {
        if (state.providerEditor != null) viewModel.closeProviderEditor()
        else viewModel.openScreen(AppScreen.CHAT)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.providerEditor == null) stringResource(R.string.providers_models) else stringResource(R.string.edit_provider)) },
                navigationIcon = {
                    if (state.providerEditor != null) IconButton(onClick = viewModel::closeProviderEditor) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
                    } else if (canBack) IconButton(onClick = { viewModel.openScreen(AppScreen.CHAT) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.providerEditor == null && state.providers.isNotEmpty() && state.models.isNotEmpty()) FloatingActionButton(onClick = viewModel::beginNewProvider, modifier = Modifier.testTag(UiTestTags.ADD_PROVIDER)) {
                Icon(Icons.Outlined.Add, stringResource(R.string.add_provider))
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        if (state.providerEditor != null) ProviderEditor(state, viewModel, Modifier.padding(padding).consumeWindowInsets(padding))
        else ProviderList(
            state = state,
            viewModel = viewModel,
            importFileBusy = importFileBusy,
            onImport = onImport,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun ProviderList(
    state: AppUiState,
    viewModel: AppViewModel,
    importFileBusy: Boolean,
    onImport: () -> Unit,
    modifier: Modifier,
) {
    val importBusy = importFileBusy || state.transfer.busy
    LazyColumn(
        modifier.fillMaxSize().wrapContentWidth().widthIn(max = 760.dp).fillMaxWidth(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.models.isEmpty()) item {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag(UiTestTags.PROVIDER_GUIDE)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLogo(44.dp)
                    Text(stringResource(R.string.first_provider_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.first_provider_detail))
                }
            }
        }
        items(state.providers, key = { it.id }) { provider ->
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(provider.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        val count = state.models.count { it.providerId == provider.id }
                        Column {
                            Text(protocolLabel(provider.protocol), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.model_count, count), color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    leadingContent = { Icon(Icons.Outlined.Hub, null) },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { viewModel.editProvider(provider.id) }) { Icon(Icons.Outlined.Edit, stringResource(R.string.edit)) }
                            IconButton(onClick = { viewModel.deleteProvider(provider.id) }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete)) }
                        }
                    },
                )
            }
        }
        if (state.models.isEmpty()) item {
            Button(onClick = viewModel::beginNewProvider, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().testTag(UiTestTags.ADD_PROVIDER)) {
                Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_provider))
            }
        }
        if (state.models.isEmpty()) item {
            OutlinedButton(
                onClick = onImport,
                enabled = !importBusy,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag(UiTestTags.INITIAL_IMPORT),
            ) {
                Icon(Icons.Outlined.FileUpload, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.import_configuration))
            }
        }
        if (state.models.isEmpty()) {
            state.transfer.error?.let { error ->
                item {
                    Text(
                        text = error.resolve(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth().testTag(UiTestTags.INITIAL_IMPORT_ERROR),
                    )
                }
            }
            if (importBusy) item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.testTag(UiTestTags.INITIAL_IMPORT_PROGRESS))
                }
            }
        }
    }
}

@Composable
private fun ProviderEditor(state: AppUiState, viewModel: AppViewModel, modifier: Modifier) {
    val editor = state.providerEditor ?: return
    val draft = editor.draft
    var manual by rememberSaveable(editor.sessionId) { mutableStateOf("") }
    var picking by rememberSaveable(editor.sessionId) { mutableStateOf(false) }
    var attempted by remember(editor.sessionId) { mutableStateOf(false) }
    var editingId by rememberSaveable(editor.sessionId) { mutableStateOf<String?>(null) }
    val (nameFocus, urlFocus, keyFocus, modelFocus) = remember { FocusRequester.createRefs() }
    val invalidName = draft.name.isBlank()
    val invalidUrl = remember(draft.baseUrl) { runCatching { ProviderValidator.normalizeBaseUrl(draft.baseUrl) }.isFailure }
    val invalidKey = remember(draft.apiKey, draft.requestHeaders, editor.initialDraft) {
        // Match the repository's empty-key semantics without copying a stored secret into the draft.
        val key = if (ProviderHeaderPolicy.hasCustomAuthentication(draft.requestHeaders)) draft.apiKey.trim()
            else draft.apiKey.trim().ifBlank { editor.initialDraft?.apiKey.orEmpty() }
        runCatching { ProviderHeaderPolicy.validateAuthentication(key, draft.requestHeaders) }.isFailure
    }
    fun submit(fetch: Boolean) {
        attempted = true
        when {
            invalidName -> nameFocus.requestFocus()
            invalidUrl -> urlFocus.requestFocus()
            invalidKey -> keyFocus.requestFocus()
            fetch -> viewModel.fetchProviderModels()
            editor.selectedModels.isEmpty() -> modelFocus.requestFocus()
            else -> viewModel.saveProvider()
        }
    }
    TokenFlowScreen(
        modifier = modifier,
        footer = {
            TokenFlowPrimaryButton(stringResource(R.string.save_provider), { submit(false) },
                Modifier.testTag(UiTestTags.PROVIDER_SAVE), enabled = !editor.busy)
        },
    ) {
        TokenFlowSection(stringResource(R.string.tf_connection)) {
            TokenFlowTextField(
                draft.name, { viewModel.updateProviderDraft(draft.copy(name = it)) },
                Modifier.fillMaxWidth().focusRequester(nameFocus).testTag(UiTestTags.PROVIDER_NAME),
                enabled = !editor.busy, label = { Text(stringResource(R.string.provider_name)) },
                isError = attempted && invalidName,
                supportingText = if (attempted && invalidName) { { Text(stringResource(R.string.tf_name_required)) } } else null,
                singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Text(stringResource(R.string.protocol), style = MaterialTheme.typography.labelLarge)
            TokenFlowSegmentedControl(
                ProviderProtocol.entries.map(::protocolShortLabel), draft.protocol.ordinal, enabled = !editor.busy,
            ) { viewModel.updateProviderDraft(draft.copy(protocol = ProviderProtocol.entries[it])) }
            TokenFlowTextField(
                draft.baseUrl, { viewModel.updateProviderDraft(draft.copy(baseUrl = it)) },
                Modifier.fillMaxWidth().focusRequester(urlFocus).testTag(UiTestTags.PROVIDER_BASE_URL),
                enabled = !editor.busy, label = { Text(stringResource(R.string.api_base_url)) },
                isError = attempted && invalidUrl,
                supportingText = { Text(stringResource(if (attempted && invalidUrl) R.string.tf_url_required else R.string.api_base_url_hint)) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            )
            TokenFlowSecretField(
                draft.apiKey, { viewModel.updateProviderDraft(draft.copy(apiKey = it)) },
                stringResource(R.string.api_key), Modifier.fillMaxWidth().focusRequester(keyFocus).testTag(UiTestTags.PROVIDER_API_KEY),
                enabled = !editor.busy, isError = attempted && invalidKey,
                supportingText = when {
                    attempted && invalidKey -> stringResource(R.string.tf_auth_required)
                    ProviderHeaderPolicy.hasCustomAuthentication(draft.requestHeaders) -> stringResource(R.string.provider_headers_api_key_optional)
                    draft.apiKey.isBlank() && !editor.initialDraft?.apiKey.isNullOrBlank() -> stringResource(R.string.tf_keep_secret)
                    else -> null
                },
            )
            ProviderHeadersEditor(draft.requestHeaders, editor.sessionId, !editor.busy, viewModel::updateProviderRequestHeaders)
            OutlinedButton(onClick = { submit(true) }, enabled = !editor.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                if (editor.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Outlined.Refresh, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.test_and_fetch_models))
            }
            editor.error?.let { Text(it.resolve(), color = MaterialTheme.colorScheme.error) }
        }
        TokenFlowSection(stringResource(R.string.tf_models)) {
            if (editor.remoteModels.isNotEmpty()) {
                TokenFlowSelectField(
                    stringResource(R.string.available_models),
                    stringResource(R.string.tf_choose_models) + " · " + editor.remoteModels.size,
                    enabled = !editor.busy,
                ) { picking = true }
            }
            val addManual = {
                if (!editor.busy && manual.isNotBlank()) {
                    viewModel.addManualModel(manual)
                    manual = ""
                }
            }
            TokenFlowTextField(
                manual, { manual = it }, Modifier.fillMaxWidth().focusRequester(modelFocus),
                enabled = !editor.busy, singleLine = true, label = { Text(stringResource(R.string.manual_model)) },
                placeholder = { Text(stringResource(R.string.model_id)) },
                keyboardActions = KeyboardActions(onDone = { addManual() }),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                trailingIcon = {
                    IconButton(onClick = addManual, enabled = !editor.busy && manual.isNotBlank()) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.add))
                    }
                },
            )
            if (editor.selectedModels.isEmpty()) {
                Text(stringResource(R.string.tf_add_models), style = MaterialTheme.typography.bodySmall,
                    color = if (attempted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.added_models) + " · " + editor.selectedModels.size, style = MaterialTheme.typography.labelLarge)
                if (editor.hasUnsavedRequestChanges && state.models.any { saved -> editor.selectedModels.any { it.id == saved.id } }) {
                    Text(stringResource(R.string.provider_headers_save_before_vision), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val defaultModelLabel = stringResource(R.string.default_model)
            editor.selectedModels.forEach { model ->
                key(model.id) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = model.isDefault, enabled = !editor.busy, onClick = {
                            viewModel.updateSelectedModel(model.id, model.displayName, model.maxOutputTokens, true)
                        }, modifier = Modifier.semantics { contentDescription = defaultModelLabel })
                        Column(Modifier.weight(1f).clickable(enabled = !editor.busy) { editingId = model.id }.padding(vertical = 8.dp)) {
                            Text(model.displayName, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(
                                listOfNotNull(stringResource(R.string.default_model).takeIf { model.isDefault },
                                    model.remoteId.takeIf { it != model.displayName }, visionStatusLabel(model.visionStatus)).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { editingId = model.id }, enabled = !editor.busy) {
                            Icon(Icons.Outlined.Edit, stringResource(R.string.tf_model_details))
                        }
                        IconButton(onClick = { viewModel.removeSelectedModel(model.id) }, enabled = !editor.busy) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.remove))
                        }
                    }
                }
            }
        }
    }
    if (picking) {
        val options = remember(editor.remoteModels) {
            editor.remoteModels.distinctBy { it.id }.map { PickerOption(it.id, it.displayName, it.id.takeIf { id -> id != it.displayName }) }
        }
        val remoteIds = remember(options) { options.mapTo(mutableSetOf()) { it.id } }
        TokenFlowMultiPicker(
            stringResource(R.string.available_models), options,
            editor.selectedModels.map { it.remoteId }.intersect(remoteIds),
            onDismiss = { picking = false },
        ) { ids ->
            viewModel.applyProviderModelSelection(ids)
            picking = false
        }
    }
    editor.selectedModels.firstOrNull { it.id == editingId }?.let { model ->
        SelectedModelEditor(
            model, state.visionTestingModelId == model.id,
            state.models.any { it.id == model.id } && !editor.hasUnsavedRequestChanges,
            viewModel, onClose = { editingId = null },
        )
    }
}

@Composable
private fun SelectedModelEditor(
    model: ModelProfile, visionTesting: Boolean, canTestVision: Boolean, viewModel: AppViewModel, onClose: () -> Unit,
) {
    var alias by rememberSaveable(model.id) { mutableStateOf(model.displayName) }
    var limit by rememberSaveable(model.id) { mutableStateOf(model.maxOutputTokens.toString()) }
    var capacity by rememberSaveable(model.id) { mutableStateOf(model.contextWindowTokens?.toString().orEmpty()) }
    val maximum = limit.toIntOrNull()
    val contextSize = capacity.toIntOrNull()
    val validLimit = maximum != null && maximum in 1..MAX_MODEL_OUTPUT_TOKENS
    val validContext = capacity.isEmpty() || (contextSize != null && contextSize > (maximum ?: 0))
    TokenFlowEditor(stringResource(R.string.tf_model_details), onClose, actions = {
        TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        Button(onClick = {
            viewModel.updateSelectedModel(model.id, alias, maximum ?: return@Button, model.isDefault)
            viewModel.updateModelContextCapacity(model.id, contextSize)
            onClose()
        }, enabled = validLimit && validContext) { Text(stringResource(R.string.tf_done)) }
    }) {
        Text(model.remoteId, fontWeight = FontWeight.SemiBold)
        TokenFlowTextField(alias, { alias = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(R.string.model_alias)) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        TokenFlowTextField(
            limit, { limit = it.filter(Char::isDigit).take(10) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.max_output_tokens)) }, singleLine = true, isError = !validLimit,
            supportingText = if (!validLimit) { { Text(stringResource(R.string.tf_tokens_invalid, MAX_MODEL_OUTPUT_TOKENS)) } } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
        TokenFlowTextField(
            capacity, { capacity = it.filter(Char::isDigit).take(10) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.context_capacity)) }, singleLine = true, isError = !validContext,
            supportingText = { Text(stringResource(if (!validContext) R.string.context_capacity_invalid else R.string.context_capacity_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedButton(onClick = { viewModel.testModelVision(model.id) }, enabled = !visionTesting && canTestVision,
            modifier = Modifier.fillMaxWidth()) {
            if (visionTesting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Icon(Icons.Outlined.Visibility, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("${stringResource(R.string.vision_test)} · ${visionStatusLabel(model.visionStatus)}")
        }
    }
}
